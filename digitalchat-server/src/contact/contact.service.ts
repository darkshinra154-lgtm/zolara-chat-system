import { Injectable } from '@nestjs/common';
import { FieldValue } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase/firebase.service';
import { COLLECTIONS, sanitizeDocId } from '../firebase/firestore-types';

export interface SyncContactItem {
  displayName: string;
  phoneNumber: string;
}

@Injectable()
export class ContactService {
  constructor(private readonly firebase: FirebaseService) {}

  async syncContacts(userId: string, contacts: SyncContactItem[]) {
    const colRef = this.firebase.db
      .collection(COLLECTIONS.USERS)
      .doc(userId)
      .collection(COLLECTIONS.CONTACTS);

    const normalized = (contacts ?? [])
      .map((c) => ({
        displayName: String(c.displayName ?? '').trim().slice(0, 80),
        phoneNumber: String(c.phoneNumber ?? '').replace(/\s+/g, '').slice(0, 30),
      }))
      .filter((c) => c.phoneNumber.length >= 3);

    const batch = this.firebase.db.batch();
    for (const c of normalized.slice(0, 200)) {
      const id = sanitizeDocId(c.phoneNumber.replace(/[^a-zA-Z0-9]/g, '_'));
      if (!id) continue;
      batch.set(
        colRef.doc(id),
        {
          ...c,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true },
      );
    }
    await batch.commit();
    return this.getContacts(userId);
  }

  async getContacts(userId: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.USERS)
      .doc(userId)
      .collection(COLLECTIONS.CONTACTS)
      .get();

    const phoneNumbers = snap.docs
      .map((d) => String(d.data().phoneNumber ?? ''))
      .filter(Boolean);

    const matchedUsers = new Map<string, { uid: string; fullName: string; profilePictureUrl: string | null }>();
    for (let i = 0; i < phoneNumbers.length; i += 30) {
      const chunk = phoneNumbers.slice(i, i + 30);
      if (chunk.length === 0) continue;
      const usersSnap = await this.firebase.db
        .collection(COLLECTIONS.USERS)
        .where('phoneNumber', 'in', chunk)
        .get();
      for (const userDoc of usersSnap.docs) {
        const phone = String(userDoc.data().phoneNumber ?? '');
        const pubSnap = await this.firebase.db
          .collection(COLLECTIONS.PUBLIC_PROFILES)
          .doc(userDoc.id)
          .get();
        const pub = pubSnap.data() ?? {};
        matchedUsers.set(phone, {
          uid: userDoc.id,
          fullName: String(pub.fullName ?? 'Digital Chat User'),
          profilePictureUrl: (pub.profilePictureUrl as string) ?? null,
        });
      }
    }

    return snap.docs.map((doc) => {
      const data = doc.data();
      const phone = String(data.phoneNumber ?? '');
      return {
        id: doc.id,
        displayName: String(data.displayName ?? ''),
        phoneNumber: phone,
        matchedUser: matchedUsers.get(phone) ?? null,
      };
    });
  }
}
