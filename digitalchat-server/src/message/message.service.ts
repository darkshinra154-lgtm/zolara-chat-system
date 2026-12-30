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
  ConversationType,
  MediaType,
  friendshipDocId,
  toIsoString,
} from '../firebase/firestore-types';

@Injectable()
export class MessageService {
  constructor(
    private readonly firebase: FirebaseService,
    private readonly eventEmitter: EventEmitter2,
  ) {}

  async listConversations(userId: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .where('memberUids', 'array-contains', userId)
      .get();

    return snap.docs
      .map((doc) => {
        const data = doc.data();
        return {
          id: doc.id,
          type: data.type,
          name: data.name ?? null,
          description: data.description ?? null,
          avatarUrl: data.avatarUrl ?? null,
          creatorId: data.creatorId,
          memberUids: data.memberUids ?? [],
          adminUids: data.adminUids ?? [],
          typingUids: data.typingUids ?? [],
          readBy: data.readBy ?? {},
          lastMessageText: data.lastMessageText ?? null,
          lastMessageSenderId: data.lastMessageSenderId ?? null,
          lastMessageAt: toIsoString(data.lastMessageAt),
          updatedAt: toIsoString(data.updatedAt),
        };
      })
      .sort((a, b) =>
        (b.lastMessageAt ?? b.updatedAt ?? '').localeCompare(
          a.lastMessageAt ?? a.updatedAt ?? '',
        ),
      );
  }

  async openDirectConversation(userId: string, peerUserId: string) {
    if (!peerUserId || peerUserId === userId) {
      throw new BadRequestException('Invalid peerUserId');
    }
    const convId = `dm_${friendshipDocId(userId, peerUserId)}`;
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(convId);
    const snap = await ref.get();
    if (!snap.exists) {
      await ref.set({
        type: ConversationType.USER,
        creatorId: userId,
        memberUids: [userId, peerUserId],
        adminUids: [userId, peerUserId],
        typingUids: [],
        readBy: {},
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
    const updated = await ref.get();
    return { id: convId, ...updated.data() };
  }

  async listMessages(conversationId: string, userId: string, limit = 100) {
    const convSnap = await this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(conversationId)
      .get();
    if (!convSnap.exists) throw new NotFoundException('Conversation not found');
    const members: string[] = convSnap.data()?.memberUids ?? [];
    if (!members.includes(userId)) {
      throw new ForbiddenException('Not a member of this conversation');
    }

    const safeLimit = Math.min(Math.max(Number(limit) || 100, 1), 200);
    const snap = await convSnap.ref
      .collection(COLLECTIONS.MESSAGES)
      .where('memberUids', 'array-contains', userId)
      .get();

    return snap.docs
      .map((doc) => {
        const data = doc.data();
        return {
          id: doc.id,
          senderId: data.senderId,
          memberUids: data.memberUids ?? [],
          text: data.text ?? null,
          mediaType: data.mediaType ?? MediaType.NONE,
          mediaLabel: data.mediaLabel ?? null,
          recalled: Boolean(data.recalled),
          reactions: data.reactions ?? {},
          deliveredToUids: data.deliveredToUids ?? [],
          readByUids: data.readByUids ?? [],
          replyToId: data.replyToId ?? null,
          replyToText: data.replyToText ?? null,
          forwarded: Boolean(data.forwarded),
          createdAt: toIsoString(data.createdAt),
          updatedAt: toIsoString(data.updatedAt),
        };
      })
      .sort((a, b) => (a.createdAt ?? '').localeCompare(b.createdAt ?? ''))
      .slice(-safeLimit);
  }

  async sendMessage(
    conversationId: string,
    senderId: string,
    payload: {
      text?: string;
      mediaType?: MediaType;
      mediaLabel?: string;
      replyToId?: string;
      replyToText?: string;
      forwarded?: boolean;
    },
  ) {
    const convRef = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(conversationId);
    const convSnap = await convRef.get();
    if (!convSnap.exists) throw new NotFoundException('Conversation not found');
    const memberUids: string[] = convSnap.data()?.memberUids ?? [];
    if (!memberUids.includes(senderId)) {
      throw new ForbiddenException('Not a member of this conversation');
    }

    const text = (payload.text ?? '').trim().slice(0, 4000);
    const mediaType = Object.values(MediaType).includes(
      payload.mediaType as MediaType,
    )
      ? (payload.mediaType as MediaType)
      : MediaType.NONE;
    if (!text && mediaType === MediaType.NONE) {
      throw new BadRequestException('Message text or media is required');
    }

    const msgRef = convRef.collection(COLLECTIONS.MESSAGES).doc();
    const batch = this.firebase.db.batch();
    batch.set(msgRef, {
      senderId,
      memberUids,
      text: text || null,
      mediaType,
      mediaLabel: payload.mediaLabel?.slice(0, 200) ?? null,
      recalled: false,
      reactions: {},
      deliveredToUids: [senderId],
      readByUids: [senderId],
      replyToId: payload.replyToId ?? null,
      replyToText: payload.replyToText?.slice(0, 200) ?? null,
      forwarded: Boolean(payload.forwarded),
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    batch.update(convRef, {
      lastMessageText: (text || payload.mediaLabel || mediaType).slice(0, 500),
      lastMessageSenderId: senderId,
      lastMessageAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
    await batch.commit();

    const event = {
      conversationId,
      messageId: msgRef.id,
      senderId,
      memberUids,
      text,
      mediaType,
    };
    this.eventEmitter.emit('message.created', event);
    return { id: msgRef.id, ...event };
  }

  async recallMessage(
    conversationId: string,
    messageId: string,
    userId: string,
  ) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(conversationId)
      .collection(COLLECTIONS.MESSAGES)
      .doc(messageId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Message not found');
    if (snap.data()?.senderId !== userId) {
      throw new ForbiddenException('Only sender can recall a message');
    }
    await ref.update({
      recalled: true,
      text: 'Message recalled',
      updatedAt: FieldValue.serverTimestamp(),
    });
    this.eventEmitter.emit('message.recalled', {
      conversationId,
      messageId,
      memberUids: snap.data()?.memberUids ?? [],
    });
    return { ok: true, messageId };
  }

  async reactToMessage(
    conversationId: string,
    messageId: string,
    userId: string,
    reaction: string,
  ) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(conversationId)
      .collection(COLLECTIONS.MESSAGES)
      .doc(messageId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Message not found');
    const data = snap.data() ?? {};
    const members: string[] = data.memberUids ?? [];
    if (!members.includes(userId)) {
      throw new ForbiddenException('Not a member of this conversation');
    }
    const nextReactions = { ...(data.reactions ?? {}) } as Record<string, string>;
    if (!reaction) {
      delete nextReactions[userId];
    } else {
      nextReactions[userId] = reaction.slice(0, 16);
    }
    await ref.update({
      reactions: nextReactions,
      updatedAt: FieldValue.serverTimestamp(),
    });
    this.eventEmitter.emit('message.reacted', {
      conversationId,
      messageId,
      reactions: nextReactions,
      memberUids: members,
    });
    return { ok: true, reactions: nextReactions };
  }

  async setTyping(conversationId: string, userId: string, isTyping: boolean) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(conversationId);
    const snap = await ref.get();
    if (!snap.exists) throw new NotFoundException('Conversation not found');
    const members: string[] = snap.data()?.memberUids ?? [];
    if (!members.includes(userId)) {
      throw new ForbiddenException('Not a member of this conversation');
    }
    await ref.update({
      typingUids: isTyping
        ? FieldValue.arrayUnion(userId)
        : FieldValue.arrayRemove(userId),
      updatedAt: FieldValue.serverTimestamp(),
    });
    this.eventEmitter.emit('message.typing', {
      conversationId,
      userId,
      isTyping,
      memberUids: members,
    });
    return { ok: true };
  }
}
