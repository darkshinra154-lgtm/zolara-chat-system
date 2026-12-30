import {
  BadRequestException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { FieldValue, Timestamp } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase/firebase.service';
import {
  COLLECTIONS,
  Gender,
  UserRole,
  toDate,
  toIsoString,
} from '../firebase/firestore-types';

@Injectable()
export class UserService {
  constructor(private readonly firebase: FirebaseService) {}

  async getAllUsers(search?: string, page = 1, limit = 50) {
    const safeLimit = Math.min(Math.max(Number(limit) || 50, 1), 200);
    const safePage = Math.max(Number(page) || 1, 1);

    const [pubSnap, privSnap] = await Promise.all([
      this.firebase.db.collection(COLLECTIONS.PUBLIC_PROFILES).get(),
      this.firebase.db.collection(COLLECTIONS.USERS).get(),
    ]);

    const privMap = new Map<string, FirebaseFirestore.DocumentData>();
    privSnap.forEach((doc) => privMap.set(doc.id, doc.data()));

    const q = (search ?? '').trim().toLowerCase();
    const users = pubSnap.docs
      .map((doc) => {
        const pub = doc.data();
        const priv = privMap.get(doc.id) ?? {};
        const blockDate = toDate(priv.blockDate);
        return {
          id: doc.id,
          userId: doc.id,
          fullName: pub.fullName ?? 'Digital Chat User',
          email: priv.email ?? null,
          phoneNumber: priv.phoneNumber ?? null,
          bio: pub.bio ?? '',
          statusMessage: pub.statusMessage ?? '',
          profilePictureUrl: pub.profilePictureUrl ?? null,
          gender: pub.gender ?? Gender.OTHER,
          role: priv.role ?? UserRole.USER,
          isOnline: Boolean(pub.isOnline),
          isBlocked: Boolean(blockDate && blockDate > new Date()),
          blockDate: toIsoString(blockDate),
          lastSeenAt: toIsoString(pub.lastSeenAt),
          createdAt: toIsoString(pub.createdAt),
          updatedAt: toIsoString(pub.updatedAt),
        };
      })
      .filter((u) => {
        if (!q) return true;
        return (
          u.fullName.toLowerCase().includes(q) ||
          (u.email ?? '').toLowerCase().includes(q) ||
          (u.phoneNumber ?? '').toLowerCase().includes(q)
        );
      })
      .sort((a, b) => a.fullName.localeCompare(b.fullName));

    const start = (safePage - 1) * safeLimit;
    return {
      data: users.slice(start, start + safeLimit),
      total: users.length,
      page: safePage,
      limit: safeLimit,
    };
  }

  async getUserBasicInfo(id: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.PUBLIC_PROFILES)
      .doc(id)
      .get();
    if (!snap.exists) return null;
    const pub = snap.data() ?? {};
    return {
      id: snap.id,
      userId: pub.userId ?? snap.id,
      fullName: pub.fullName ?? 'Digital Chat User',
      bio: pub.bio ?? '',
      statusMessage: pub.statusMessage ?? '',
      profilePictureUrl: pub.profilePictureUrl ?? null,
      coverImgUrl: pub.coverImgUrl ?? null,
      gender: pub.gender ?? Gender.OTHER,
      isOnline: Boolean(pub.isOnline),
      lastSeenAt: toIsoString(pub.lastSeenAt),
    };
  }

  async getUserById(id: string, requesterId: string, requesterIsAdmin = false) {
    const [pubSnap, privSnap] = await Promise.all([
      this.firebase.db.collection(COLLECTIONS.PUBLIC_PROFILES).doc(id).get(),
      this.firebase.db.collection(COLLECTIONS.USERS).doc(id).get(),
    ]);
    if (!pubSnap.exists) return null;
    const pub = pubSnap.data() ?? {};
    const priv = privSnap.data() ?? {};
    const includePrivate = id === requesterId || requesterIsAdmin;

    return {
      id: pubSnap.id,
      userId: pub.userId ?? pubSnap.id,
      fullName: pub.fullName ?? 'Digital Chat User',
      bio: pub.bio ?? '',
      statusMessage: pub.statusMessage ?? '',
      profilePictureUrl: pub.profilePictureUrl ?? null,
      coverImgUrl: pub.coverImgUrl ?? null,
      gender: pub.gender ?? Gender.OTHER,
      isOnline: Boolean(pub.isOnline),
      lastSeenAt: toIsoString(pub.lastSeenAt),
      createdAt: toIsoString(pub.createdAt),
      ...(includePrivate
        ? {
            email: priv.email ?? null,
            phoneNumber: priv.phoneNumber ?? null,
            blockStrangers: Boolean(priv.blockStrangers),
            role: priv.role ?? UserRole.USER,
            blockDate: toIsoString(priv.blockDate),
          }
        : {}),
    };
  }

  async searchUserByEmailOrPhone(email?: string, phoneNumber?: string) {
    const cleanEmail = email?.trim().toLowerCase();
    const cleanPhone = phoneNumber?.trim();
    if (!cleanEmail && !cleanPhone) {
      throw new BadRequestException('Provide email or phoneNumber');
    }

    let snap: FirebaseFirestore.QuerySnapshot;
    if (cleanEmail) {
      snap = await this.firebase.db
        .collection(COLLECTIONS.USERS)
        .where('email', '==', cleanEmail)
        .limit(1)
        .get();
    } else {
      snap = await this.firebase.db
        .collection(COLLECTIONS.USERS)
        .where('phoneNumber', '==', cleanPhone)
        .limit(1)
        .get();
    }

    if (snap.empty) {
      throw new NotFoundException('User not found');
    }

    const uid = snap.docs[0].id;
    const basic = await this.getUserBasicInfo(uid);
    if (!basic) {
      throw new NotFoundException('User profile not found');
    }
    return basic;
  }

  async getBlockedUsers() {
    const privSnap = await this.firebase.db.collection(COLLECTIONS.USERS).get();
    const now = new Date();
    const blockedDocs = privSnap.docs.filter((d) => {
      const bd = toDate(d.data().blockDate);
      return bd && bd > now;
    });

    const results = await Promise.all(
      blockedDocs.map(async (doc) => {
        const priv = doc.data();
        const basic = await this.getUserBasicInfo(doc.id);
        return {
          id: doc.id,
          userId: doc.id,
          email: priv.email ?? null,
          fullName: basic?.fullName ?? 'Digital Chat User',
          profilePictureUrl: basic?.profilePictureUrl ?? null,
          blockDate: toIsoString(priv.blockDate),
        };
      }),
    );

    return results;
  }

  async blockUser(userId: string, blockUntil: string) {
    const until = new Date(blockUntil);
    if (Number.isNaN(until.getTime())) {
      throw new BadRequestException('Invalid blockUntil date');
    }
    await this.firebase.db
      .collection(COLLECTIONS.USERS)
      .doc(userId)
      .set(
        {
          blockDate: Timestamp.fromDate(until),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true },
      );
    await this.firebase.auth.revokeRefreshTokens(userId).catch(() => undefined);
    return { ok: true, userId, blockDate: until.toISOString() };
  }

  async unblockUser(userId: string) {
    await this.firebase.db
      .collection(COLLECTIONS.USERS)
      .doc(userId)
      .set(
        {
          blockDate: FieldValue.delete(),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true },
      );
    return { ok: true, userId };
  }

  async deleteUser(userId: string) {
    await Promise.all([
      this.firebase.db.collection(COLLECTIONS.PUBLIC_PROFILES).doc(userId).delete(),
      this.firebase.db.collection(COLLECTIONS.USERS).doc(userId).delete(),
      this.firebase.auth.deleteUser(userId).catch(() => undefined),
    ]);
    return { ok: true, userId };
  }
}
