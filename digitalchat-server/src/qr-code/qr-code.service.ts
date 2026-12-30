import { Injectable, NotFoundException, BadRequestException } from '@nestjs/common';
import { EventEmitter2 } from '@nestjs/event-emitter';
import { FieldValue, Timestamp } from 'firebase-admin/firestore';
import { v4 as uuidv4 } from 'uuid';
import { FirebaseService } from '../firebase/firebase.service';
import { COLLECTIONS, toDate, toIsoString } from '../firebase/firestore-types';

@Injectable()
export class QrCodeService {
  constructor(
    private readonly firebase: FirebaseService,
    private readonly eventEmitter: EventEmitter2,
  ) {}

  async generateQrToken(ownerUid?: string) {
    const token = uuidv4();
    const expiresAt = new Date(Date.now() + 5 * 60 * 1000);
    await this.firebase.db
      .collection(COLLECTIONS.QR_CODES)
      .doc(token)
      .set({
        token,
        ownerUid: ownerUid ?? null,
        status: 'PENDING',
        expiresAt: Timestamp.fromDate(expiresAt),
        createdAt: FieldValue.serverTimestamp(),
      });
    return {
      token,
      payload: ownerUid ? `digitalchat:user:${ownerUid}` : `digitalchat:qr:${token}`,
      expiresAt: expiresAt.toISOString(),
    };
  }

  async getQrStatus(token: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.QR_CODES)
      .doc(token)
      .get();
    if (!snap.exists) {
      throw new NotFoundException('QR token not found');
    }
    const data = snap.data() ?? {};
    const expiresAt = toDate(data.expiresAt);
    const expired = expiresAt !== null && expiresAt < new Date();
    return {
      token,
      status: expired ? 'EXPIRED' : (data.status ?? 'PENDING'),
      ownerUid: data.ownerUid ?? null,
      scannedByUid: data.scannedByUid ?? null,
      expiresAt: toIsoString(expiresAt),
    };
  }

  async confirmQrScan(token: string, scannerUid: string) {
    const ref = this.firebase.db.collection(COLLECTIONS.QR_CODES).doc(token);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('QR token not found');
    const data = snap.data() ?? {};
    const expiresAt = toDate(data.expiresAt);
    if (expiresAt && expiresAt < new Date()) {
      throw new BadRequestException('QR token expired');
    }
    await ref.update({
      status: 'CONFIRMED',
      scannedByUid: scannerUid,
      confirmedAt: FieldValue.serverTimestamp(),
    });
    this.eventEmitter.emit('qr.confirmed', { token, scannerUid });
    return { ok: true, token, status: 'CONFIRMED' };
  }

  async resolveFriendPayload(payload: string) {
    const trimmed = payload.trim();
    if (trimmed.startsWith('digitalchat:user:')) {
      const uid = trimmed.replace('digitalchat:user:', '').trim();
      const pubSnap = await this.firebase.db
        .collection(COLLECTIONS.PUBLIC_PROFILES)
        .doc(uid)
        .get();
      if (!pubSnap.exists) throw new NotFoundException('User not found');
      return { type: 'USER', userId: uid, profile: pubSnap.data() };
    }
    if (trimmed.startsWith('digitalchat:group:')) {
      const groupId = trimmed.replace('digitalchat:group:', '').trim();
      const convSnap = await this.firebase.db
        .collection(COLLECTIONS.CONVERSATIONS)
        .doc(groupId)
        .get();
      if (!convSnap.exists) throw new NotFoundException('Group not found');
      return { type: 'GROUP', groupId, group: convSnap.data() };
    }
    throw new BadRequestException('Unsupported QR payload');
  }
}
