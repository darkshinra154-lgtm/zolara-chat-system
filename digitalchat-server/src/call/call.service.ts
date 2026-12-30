import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { EventEmitter2 } from '@nestjs/event-emitter';
import { FieldValue } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase/firebase.service';
import {
  COLLECTIONS,
  CallStatus,
  toDate,
  toIsoString,
} from '../firebase/firestore-types';
import { IceServerResponseDto, InitiateCallDto } from './dto/call.dto';

@Injectable()
export class CallService {
  constructor(
    private readonly firebase: FirebaseService,
    private readonly eventEmitter: EventEmitter2,
  ) {}

  getIceServers(): IceServerResponseDto[] {
    const stunList = (
      process.env.STUN_SERVER_URLS ?? 'stun:stun.l.google.com:19302'
    )
      .split(',')
      .map((u) => u.trim())
      .filter(Boolean);

    const servers: IceServerResponseDto[] = stunList.map((urls) => ({ urls }));
    if (
      process.env.TURN_SERVER_URL &&
      process.env.TURN_USERNAME &&
      process.env.TURN_CREDENTIAL
    ) {
      servers.push({
        urls: process.env.TURN_SERVER_URL.trim(),
        username: process.env.TURN_USERNAME.trim(),
        credential: process.env.TURN_CREDENTIAL.trim(),
      });
    }
    return servers;
  }

  async initiateCall(callerId: string, dto: InitiateCallDto) {
    if (!dto.receiverId || dto.receiverId === callerId) {
      throw new BadRequestException('A valid receiverId is required');
    }

    const ref = this.firebase.db.collection(COLLECTIONS.CALLS).doc();
    await ref.set({
      callerId,
      receiverId: dto.receiverId,
      participantUids: [callerId, dto.receiverId],
      ...(dto.conversationId ? { conversationId: dto.conversationId } : {}),
      callType: dto.type,
      status: CallStatus.RINGING,
      durationSec: 0,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('call.incoming', {
      callId: ref.id,
      initiatorId: callerId,
      receiverId: dto.receiverId,
      type: dto.type,
      roomId: ref.id,
    });

    return {
      id: ref.id,
      callId: ref.id,
      roomId: ref.id,
      callerId,
      receiverId: dto.receiverId,
      callType: dto.type,
      status: CallStatus.RINGING,
    };
  }

  async acceptCall(callId: string, userId: string) {
    const ref = this.firebase.db.collection(COLLECTIONS.CALLS).doc(callId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Call not found');
    const data = snap.data() ?? {};
    if (!Array.isArray(data.participantUids) || !data.participantUids.includes(userId)) {
      throw new ForbiddenException('Not a participant in this call');
    }

    await ref.update({
      status: CallStatus.CONNECTED,
      startedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('call.participant.joined', {
      callId,
      userId,
      roomId: callId,
    });
    return { ok: true, callId, status: CallStatus.CONNECTED };
  }

  async rejectCall(callId: string, userId: string) {
    const ref = this.firebase.db.collection(COLLECTIONS.CALLS).doc(callId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Call not found');
    const data = snap.data() ?? {};
    if (!Array.isArray(data.participantUids) || !data.participantUids.includes(userId)) {
      throw new ForbiddenException('Not a participant in this call');
    }

    await ref.update({
      status: CallStatus.DECLINED,
      endedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('call.rejected', {
      callId,
      initiatorId: data.callerId,
      receiverId: data.receiverId,
      roomId: callId,
    });
    return { ok: true, callId, status: CallStatus.DECLINED };
  }

  async endCall(callId: string, userId: string) {
    const ref = this.firebase.db.collection(COLLECTIONS.CALLS).doc(callId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Call not found');
    const data = snap.data() ?? {};
    if (!Array.isArray(data.participantUids) || !data.participantUids.includes(userId)) {
      throw new ForbiddenException('Not a participant in this call');
    }

    const startedAt = toDate(data.startedAt);
    const durationSec = startedAt
      ? Math.max(0, Math.floor((Date.now() - startedAt.getTime()) / 1000))
      : 0;
    const status = startedAt ? CallStatus.ENDED : CallStatus.MISSED;

    await ref.update({
      status,
      durationSec,
      endedAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('call.ended', {
      callId,
      initiatorId: data.callerId,
      roomId: callId,
      endedBy: userId,
    });
    return { ok: true, callId, status, durationSec };
  }

  async getCallHistory(userId: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.CALLS)
      .where('participantUids', 'array-contains', userId)
      .get();

    return snap.docs
      .map((d) => {
        const data = d.data();
        return {
          id: d.id,
          callerId: data.callerId,
          receiverId: data.receiverId,
          conversationId: data.conversationId ?? null,
          callType: data.callType,
          status: data.status,
          durationSec: Number(data.durationSec ?? 0),
          startedAt: toIsoString(data.startedAt),
          endedAt: toIsoString(data.endedAt),
          createdAt: toIsoString(data.createdAt),
        };
      })
      .sort((a, b) => (b.createdAt ?? '').localeCompare(a.createdAt ?? ''));
  }
}
