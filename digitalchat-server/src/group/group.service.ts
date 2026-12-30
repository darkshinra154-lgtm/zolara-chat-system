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
  toIsoString,
} from '../firebase/firestore-types';

@Injectable()
export class GroupService {
  constructor(
    private readonly firebase: FirebaseService,
    private readonly eventEmitter: EventEmitter2,
  ) {}

  private serializeGroup(id: string, data: FirebaseFirestore.DocumentData) {
    return {
      id,
      type: ConversationType.GROUP,
      name: data.name ?? 'Group',
      description: data.description ?? '',
      avatarUrl: data.avatarUrl ?? null,
      creatorId: data.creatorId,
      memberUids: data.memberUids ?? [],
      adminUids: data.adminUids ?? [],
      qrJoinEnabled: Boolean(data.qrJoinEnabled),
      lastMessageText: data.lastMessageText ?? null,
      lastMessageSenderId: data.lastMessageSenderId ?? null,
      lastMessageAt: toIsoString(data.lastMessageAt),
      createdAt: toIsoString(data.createdAt),
      updatedAt: toIsoString(data.updatedAt),
    };
  }

  async listGroups(userId: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .where('memberUids', 'array-contains', userId)
      .get();

    return snap.docs
      .filter((d) => d.data().type === ConversationType.GROUP)
      .map((d) => this.serializeGroup(d.id, d.data()));
  }

  async getGroup(groupId: string, userId: string) {
    const snap = await this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(groupId)
      .get();
    if (!snap.exists || snap.data()?.type !== ConversationType.GROUP) {
      throw new NotFoundException('Group not found');
    }
    const data = snap.data()!;
    if (!Array.isArray(data.memberUids) || !data.memberUids.includes(userId)) {
      throw new ForbiddenException('Not a member of this group');
    }
    return this.serializeGroup(snap.id, data);
  }

  async createGroup(
    creatorId: string,
    payload: {
      name: string;
      description?: string;
      memberUids?: string[];
      qrJoinEnabled?: boolean;
    },
  ) {
    const name = payload.name?.trim().slice(0, 80);
    if (!name) throw new BadRequestException('Group name is required');
    const members = Array.from(
      new Set([creatorId, ...(payload.memberUids ?? [])]),
    ).slice(0, 50);

    const ref = this.firebase.db.collection(COLLECTIONS.CONVERSATIONS).doc();
    await ref.set({
      type: ConversationType.GROUP,
      name,
      description: (payload.description ?? '').trim().slice(0, 240),
      creatorId,
      memberUids: members,
      adminUids: [creatorId],
      typingUids: [],
      readBy: {},
      qrJoinEnabled: Boolean(payload.qrJoinEnabled),
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });

    this.eventEmitter.emit('group.created', {
      groupId: ref.id,
      memberUids: members,
    });
    const created = await ref.get();
    return this.serializeGroup(ref.id, created.data() ?? {});
  }

  async updateGroup(
    groupId: string,
    actorId: string,
    payload: {
      name?: string;
      description?: string;
      avatarUrl?: string;
      qrJoinEnabled?: boolean;
    },
  ) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(groupId);
    const snap = await ref.get();
    if (!snap.exists || snap.data()?.type !== ConversationType.GROUP) {
      throw new NotFoundException('Group not found');
    }
    const data = snap.data()!;
    if (!Array.isArray(data.adminUids) || !data.adminUids.includes(actorId)) {
      throw new ForbiddenException('Admin role required');
    }

    const updates: Record<string, unknown> = {
      updatedAt: FieldValue.serverTimestamp(),
    };
    if (typeof payload.name === 'string' && payload.name.trim()) {
      updates.name = payload.name.trim().slice(0, 80);
    }
    if (typeof payload.description === 'string') {
      updates.description = payload.description.trim().slice(0, 240);
    }
    if (
      typeof payload.avatarUrl === 'string' &&
      /^https?:\/\//.test(payload.avatarUrl)
    ) {
      updates.avatarUrl = payload.avatarUrl.slice(0, 1000);
    }
    if (typeof payload.qrJoinEnabled === 'boolean') {
      updates.qrJoinEnabled = payload.qrJoinEnabled;
    }

    await ref.update(updates);
    this.eventEmitter.emit('group.updated', {
      groupId,
      memberUids: data.memberUids ?? [],
    });
    const updated = await ref.get();
    return this.serializeGroup(groupId, updated.data() ?? {});
  }

  async addMembers(groupId: string, actorId: string, userIds: string[]) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(groupId);
    const snap = await ref.get();
    if (!snap.exists || snap.data()?.type !== ConversationType.GROUP) {
      throw new NotFoundException('Group not found');
    }
    const data = snap.data()!;
    if (!Array.isArray(data.adminUids) || !data.adminUids.includes(actorId)) {
      throw new ForbiddenException('Admin role required');
    }
    const nextMembers = Array.from(
      new Set([...(data.memberUids ?? []), ...(userIds ?? [])]),
    ).slice(0, 50);

    await ref.update({
      memberUids: nextMembers,
      updatedAt: FieldValue.serverTimestamp(),
    });
    this.eventEmitter.emit('group.updated', {
      groupId,
      memberUids: nextMembers,
    });
    return { ok: true, groupId, memberUids: nextMembers };
  }

  async joinViaQr(groupId: string, userId: string) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(groupId);
    const snap = await ref.get();
    if (!snap.exists || snap.data()?.type !== ConversationType.GROUP) {
      throw new NotFoundException('Group not found');
    }
    const data = snap.data()!;
    if (!data.qrJoinEnabled) {
      throw new ForbiddenException('QR joining is disabled for this group');
    }
    const members: string[] = Array.isArray(data.memberUids)
      ? data.memberUids
      : [];
    if (!members.includes(userId)) {
      members.push(userId);
      await ref.update({
        memberUids: members.slice(0, 50),
        updatedAt: FieldValue.serverTimestamp(),
      });
    }
    this.eventEmitter.emit('group.updated', {
      groupId,
      memberUids: members,
    });
    return { ok: true, groupId };
  }

  async leaveGroup(groupId: string, userId: string) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(groupId);
    const snap = await ref.get();
    if (!snap.exists || snap.data()?.type !== ConversationType.GROUP) {
      throw new NotFoundException('Group not found');
    }
    const data = snap.data()!;
    const members = ((data.memberUids ?? []) as string[]).filter(
      (id) => id !== userId,
    );
    await ref.update({
      memberUids: members,
      updatedAt: FieldValue.serverTimestamp(),
    });
    this.eventEmitter.emit('group.updated', {
      groupId,
      memberUids: data.memberUids ?? [],
    });
    return { ok: true, groupId };
  }

  async deleteGroup(groupId: string, actorId: string) {
    const ref = this.firebase.db
      .collection(COLLECTIONS.CONVERSATIONS)
      .doc(groupId);
    const snap = await ref.get();
    if (!snap.exists || snap.data()?.type !== ConversationType.GROUP) {
      throw new NotFoundException('Group not found');
    }
    if (snap.data()?.creatorId !== actorId) {
      throw new ForbiddenException('Only group creator can delete group');
    }
    await ref.delete();
    return { ok: true, groupId };
  }
}
