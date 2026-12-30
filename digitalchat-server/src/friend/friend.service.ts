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
  FriendshipStatus,
  friendshipDocId,
  toIsoString,
} from '../firebase/firestore-types';

@Injectable()
export class FriendService {
  constructor(
    private readonly firebase: FirebaseService,
    private readonly eventEmitter: EventEmitter2,
  ) {}

  async listFriendships(userId: string, status?: FriendshipStatus) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.FRIENDSHIPS)
      .where('participantUids', 'array-contains', userId)
      .get();

    const items = snap.docs
      .map((doc) => {
        const data = doc.data();
        return {
          id: doc.id,
          senderId: data.senderId,
          receiverId: data.receiverId,
          participantUids: data.participantUids ?? [],
          status: data.status,
          introduce: data.introduce ?? null,
          createdAt: toIsoString(data.createdAt),
          updatedAt: toIsoString(data.updatedAt),
        };
      })
      .filter((f) => (!status ? true : f.status === status));

    return items;
  }

  async sendRequest(senderId: string, receiverId: string, introduce?: string) {
    if (!receiverId || senderId === receiverId) {
      throw new BadRequestException('Invalid receiverId');
    }
    const id = friendshipDocId(senderId, receiverId);
    const ref = this.firebase.db.collection(COLLECTIONS.FRIENDSHIPS).doc(id);
    const existing = await ref.get();

    if (existing.exists) {
      const data = existing.data() ?? {};
      if (data.status === FriendshipStatus.BLOCKED) {
        throw new ForbiddenException('Cannot send request to a blocked user');
      }
      if (data.status === FriendshipStatus.ACCEPTED) {
        return { id, status: FriendshipStatus.ACCEPTED };
      }
      if (
        data.status === FriendshipStatus.DECLINED &&
        data.senderId === senderId
      ) {
        await ref.update({
          status: FriendshipStatus.PENDING,
          introduce: (introduce ?? '').trim().slice(0, 300),
          updatedAt: FieldValue.serverTimestamp(),
        });
        this.eventEmitter.emit('friend.request', {
          friendshipId: id,
          senderId,
          receiverId,
        });
        return { id, status: FriendshipStatus.PENDING };
      }
      return { id, status: data.status };
    }

    await ref.set({
      senderId,
      receiverId,
      participantUids: [senderId, receiverId],
      status: FriendshipStatus.PENDING,
      introduce: (introduce ?? '').trim().slice(0, 300),
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('friend.request', {
      friendshipId: id,
      senderId,
      receiverId,
    });
    return { id, status: FriendshipStatus.PENDING };
  }

  async respondToRequest(
    friendshipId: string,
    userId: string,
    status: FriendshipStatus,
  ) {
    if (
      ![
        FriendshipStatus.ACCEPTED,
        FriendshipStatus.DECLINED,
        FriendshipStatus.BLOCKED,
      ].includes(status)
    ) {
      throw new BadRequestException('Invalid status');
    }

    const ref = this.firebase.db
      .collection(COLLECTIONS.FRIENDSHIPS)
      .doc(friendshipId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Friendship not found');
    const data = snap.data() ?? {};
    if (
      !Array.isArray(data.participantUids) ||
      !data.participantUids.includes(userId)
    ) {
      throw new ForbiddenException('Not part of this friendship');
    }

    if (
      (status === FriendshipStatus.ACCEPTED ||
        status === FriendshipStatus.DECLINED) &&
      data.receiverId !== userId
    ) {
      throw new ForbiddenException('Only receiver can accept or decline');
    }

    await ref.update({
      status,
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('friend.updated', {
      friendshipId,
      status,
      participantUids: data.participantUids,
    });
    return { id: friendshipId, status };
  }

  async removeFriendship(friendshipId: string, userId: string) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.FRIENDSHIPS)
      .doc(friendshipId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Friendship not found');
    const data = snap.data() ?? {};
    if (
      !Array.isArray(data.participantUids) ||
      !data.participantUids.includes(userId)
    ) {
      throw new ForbiddenException('Not part of this friendship');
    }
    await ref.delete();
    return { ok: true, id: friendshipId };
  }
}
