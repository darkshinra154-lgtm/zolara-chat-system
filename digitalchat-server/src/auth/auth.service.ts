import {
  Injectable,
  NotFoundException,
  UnauthorizedException,
} from '@nestjs/common';
import { FieldValue } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase/firebase.service';
import {
  AuthenticatedUser,
  COLLECTIONS,
  Gender,
  UserRole,
  toIsoString,
} from '../firebase/firestore-types';

@Injectable()
export class AuthService {
  constructor(private readonly firebase: FirebaseService) {}

  async syncSession(user: AuthenticatedUser) {
    const uid = user.uid;
    const publicRef = this.firebase.db
      .collection(COLLECTIONS.PUBLIC_PROFILES)
      .doc(uid);
    const privateRef = this.firebase.db.collection(COLLECTIONS.USERS).doc(uid);

    const [publicSnap, privateSnap] = await Promise.all([
      publicRef.get(),
      privateRef.get(),
    ]);

    const displayName = (user.name?.trim() || 'Digital Chat User').slice(0, 80);

    if (!publicSnap.exists) {
      await publicRef.set({
        userId: uid,
        fullName: displayName,
        searchName: displayName.toLowerCase(),
        bio: 'Hey there! I am using Digital Chat.',
        statusMessage: 'Available',
        ...(user.picture ? { profilePictureUrl: user.picture.slice(0, 1000) } : {}),
        gender: Gender.OTHER,
        isOnline: true,
        lastSeenAt: FieldValue.serverTimestamp(),
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    } else {
      await publicRef.update({
        isOnline: true,
        lastSeenAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    if (!privateSnap.exists) {
      await privateRef.set({
        userId: uid,
        ...(user.email ? { email: user.email.slice(0, 200) } : {}),
        blockStrangers: false,
        role: user.role,
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    } else if (user.email && !privateSnap.data()?.email) {
      await privateRef.update({
        email: user.email.slice(0, 200),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }

    return this.getMe(user);
  }

  async getMe(user: AuthenticatedUser) {
    const [publicSnap, privateSnap] = await Promise.all([
      this.firebase.db
        .collection(COLLECTIONS.PUBLIC_PROFILES)
        .doc(user.uid)
        .get(),
      this.firebase.db.collection(COLLECTIONS.USERS).doc(user.uid).get(),
    ]);

    const pub = publicSnap.data() ?? {};
    const priv = privateSnap.data() ?? {};

    return {
      id: user.uid,
      userId: user.uid,
      email: priv.email ?? user.email ?? null,
      phoneNumber: priv.phoneNumber ?? null,
      fullName: pub.fullName ?? user.name ?? 'Digital Chat User',
      bio: pub.bio ?? '',
      statusMessage: pub.statusMessage ?? '',
      profilePictureUrl: pub.profilePictureUrl ?? user.picture ?? null,
      coverImgUrl: pub.coverImgUrl ?? null,
      gender: pub.gender ?? Gender.OTHER,
      dateOfBirth: pub.dateOfBirth ?? null,
      blockStrangers: Boolean(priv.blockStrangers),
      isOnline: Boolean(pub.isOnline),
      role: user.role,
      isAdmin: user.role === UserRole.ADMIN,
      createdAt: toIsoString(pub.createdAt),
      updatedAt: toIsoString(pub.updatedAt),
    };
  }

  async verifyAdmin(user: AuthenticatedUser) {
    if (user.role !== UserRole.ADMIN) {
      throw new UnauthorizedException('Admin access required');
    }
    const profile = await this.getMe(user);
    return {
      isAdmin: true,
      userId: user.uid,
      role: UserRole.ADMIN,
      email: profile.email,
      fullName: profile.fullName,
      profilePictureUrl: profile.profilePictureUrl,
    };
  }

  async updateBasicInfo(
    uid: string,
    payload: {
      fullName?: string;
      bio?: string;
      statusMessage?: string;
      gender?: string;
      dateOfBirth?: string;
      profilePictureUrl?: string;
      coverImgUrl?: string;
      phoneNumber?: string;
      blockStrangers?: boolean;
    },
  ) {
    const publicUpdates: Record<string, unknown> = {
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (typeof payload.fullName === 'string' && payload.fullName.trim()) {
      const cleanName = payload.fullName.trim().slice(0, 80);
      publicUpdates.fullName = cleanName;
      publicUpdates.searchName = cleanName.toLowerCase();
    }
    if (typeof payload.bio === 'string') {
      publicUpdates.bio = payload.bio.trim().slice(0, 300);
    }
    if (typeof payload.statusMessage === 'string') {
      publicUpdates.statusMessage = payload.statusMessage.trim().slice(0, 160);
    }
    if (
      payload.gender &&
      Object.values(Gender).includes(payload.gender as Gender)
    ) {
      publicUpdates.gender = payload.gender;
    }
    if (typeof payload.dateOfBirth === 'string') {
      publicUpdates.dateOfBirth = payload.dateOfBirth.trim().slice(0, 20);
    }
    if (
      typeof payload.profilePictureUrl === 'string' &&
      /^https?:\/\//.test(payload.profilePictureUrl)
    ) {
      publicUpdates.profilePictureUrl = payload.profilePictureUrl.slice(
        0,
        1000,
      );
    }
    if (
      typeof payload.coverImgUrl === 'string' &&
      /^https?:\/\//.test(payload.coverImgUrl)
    ) {
      publicUpdates.coverImgUrl = payload.coverImgUrl.slice(0, 1000);
    }

    const privateUpdates: Record<string, unknown> = {
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (typeof payload.phoneNumber === 'string') {
      privateUpdates.phoneNumber = payload.phoneNumber.trim().slice(0, 30);
    }
    if (typeof payload.blockStrangers === 'boolean') {
      privateUpdates.blockStrangers = payload.blockStrangers;
    }

    await Promise.all([
      this.firebase.db
        .collection(COLLECTIONS.PUBLIC_PROFILES)
        .doc(uid)
        .set(publicUpdates, { merge: true }),
      this.firebase.db
        .collection(COLLECTIONS.USERS)
        .doc(uid)
        .set(privateUpdates, { merge: true }),
    ]);

    return { ok: true };
  }

  async revokeSession(uid: string) {
    await this.firebase.auth.revokeRefreshTokens(uid);
    await this.firebase.db
      .collection(COLLECTIONS.PUBLIC_PROFILES)
      .doc(uid)
      .set(
        {
          isOnline: false,
          lastSeenAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true },
      );
    return { ok: true, message: 'Firebase session revoked' };
  }

  async getPublicProfile(userId: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.PUBLIC_PROFILES)
      .doc(userId)
      .get();
    if (!snap.exists) {
      throw new NotFoundException('User not found');
    }
    const data = snap.data() ?? {};
    return {
      id: snap.id,
      userId: data.userId ?? snap.id,
      fullName: data.fullName ?? 'Digital Chat User',
      bio: data.bio ?? '',
      statusMessage: data.statusMessage ?? '',
      profilePictureUrl: data.profilePictureUrl ?? null,
      coverImgUrl: data.coverImgUrl ?? null,
      gender: data.gender ?? Gender.OTHER,
      isOnline: Boolean(data.isOnline),
      lastSeenAt: toIsoString(data.lastSeenAt),
    };
  }
}
