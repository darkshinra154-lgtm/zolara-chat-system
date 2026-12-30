import {
  BadRequestException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { CallStatus, CallType } from '@prisma/client';
import { randomUUID } from 'crypto';
import { EventService } from '../event/event.service';
import { PrismaService } from '../prisma/prisma.service';
import { IceServerResponseDto, InitiateCallDto } from './dto/call.dto';

@Injectable()
export class CallService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly eventService: EventService,
  ) {}

  getIceServers(): IceServerResponseDto[] {
    const stunRaw = process.env.STUN_SERVER_URLS ?? '';
    const servers: IceServerResponseDto[] = [];

    const stunUrls = stunRaw
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
    if (stunUrls.length > 0) {
      servers.push({ urls: stunUrls });
    }

    const turnUrl = process.env.TURN_SERVER_URL?.trim();
    if (turnUrl) {
      servers.push({
        urls: turnUrl,
        username: process.env.TURN_USERNAME?.trim() || undefined,
        credential: process.env.TURN_CREDENTIAL?.trim() || undefined,
      });
    }

    return servers;
  }

  async initiateCall(initiatorId: string, dto: InitiateCallDto) {
    if (!dto.receiverId && !dto.groupId) {
      throw new BadRequestException(
        'Either receiverId or groupId must be provided',
      );
    }

    if (dto.receiverId === initiatorId) {
      throw new BadRequestException('Cannot start a call with yourself');
    }

    if (dto.groupId) {
      const membership = await this.prisma.groupMember.findFirst({
        where: { groupId: dto.groupId, userId: initiatorId },
      });
      if (!membership) {
        throw new ForbiddenException('You are not a member of this group');
      }
    }

    const roomId = `dc-call-${randomUUID()}`;
    const call = await this.prisma.call.create({
      data: {
        initiatorId,
        groupId: dto.groupId ?? null,
        type: dto.type ?? CallType.AUDIO,
        status: CallStatus.RINGING,
        roomId,
        participants: {
          create: {
            userId: initiatorId,
            status: 'connected',
          },
        },
      },
      include: {
        participants: {
          select: {
            userId: true,
            status: true,
            joinedAt: true,
            leftAt: true,
          },
        },
      },
    });

    if (dto.receiverId) {
      this.eventService.emitCallIncoming(
        call.id,
        initiatorId,
        dto.receiverId,
        call.type,
        call.roomId,
        call.groupId ?? undefined,
      );
    } else if (dto.groupId) {
      const members = await this.prisma.groupMember.findMany({
        where: { groupId: dto.groupId, userId: { not: initiatorId } },
        select: { userId: true },
      });
      for (const member of members) {
        this.eventService.emitCallIncoming(
          call.id,
          initiatorId,
          member.userId,
          call.type,
          call.roomId,
          dto.groupId,
        );
      }
    }

    return {
      call,
      iceServers: this.getIceServers(),
    };
  }

  async joinCall(userId: string, callId: string) {
    const call = await this.prisma.call.findUnique({
      where: { id: callId },
      include: { participants: true },
    });
    if (!call) {
      throw new NotFoundException('Call not found');
    }
    if (
      call.status === CallStatus.ENDED ||
      call.status === CallStatus.REJECTED ||
      call.status === CallStatus.MISSED
    ) {
      throw new BadRequestException('Call is no longer active');
    }

    if (call.groupId) {
      const membership = await this.prisma.groupMember.findFirst({
        where: { groupId: call.groupId, userId },
      });
      if (!membership) {
        throw new ForbiddenException('You are not a member of this group call');
      }
    }

    await this.prisma.callParticipant.upsert({
      where: { callId_userId: { callId, userId } },
      update: { status: 'connected', leftAt: null },
      create: { callId, userId, status: 'connected' },
    });

    const updated = await this.prisma.call.update({
      where: { id: callId },
      data: { status: CallStatus.ONGOING },
      include: { participants: true },
    });

    this.eventService.emitCallParticipantJoined(
      updated.id,
      userId,
      updated.roomId,
    );

    return {
      call: updated,
      iceServers: this.getIceServers(),
    };
  }

  async rejectCall(userId: string, callId: string) {
    const call = await this.prisma.call.findUnique({
      where: { id: callId },
      include: { participants: true },
    });
    if (!call) {
      throw new NotFoundException('Call not found');
    }

    const updated = await this.prisma.call.update({
      where: { id: callId },
      data: {
        status: CallStatus.REJECTED,
        endedAt: new Date(),
        duration: 0,
      },
    });

    this.eventService.emitCallRejected(
      updated.id,
      updated.initiatorId,
      userId,
      updated.roomId,
    );

    return updated;
  }

  async endCall(userId: string, callId: string) {
    const call = await this.prisma.call.findUnique({
      where: { id: callId },
      include: { participants: true },
    });
    if (!call) {
      throw new NotFoundException('Call not found');
    }

    const isParticipant =
      call.initiatorId === userId ||
      call.participants.some((p) => p.userId === userId);
    if (!isParticipant) {
      throw new ForbiddenException('You are not a participant of this call');
    }

    const now = new Date();
    const durationSec = Math.max(
      0,
      Math.floor((now.getTime() - call.startedAt.getTime()) / 1000),
    );
    const nextStatus =
      call.status === CallStatus.RINGING ? CallStatus.MISSED : CallStatus.ENDED;

    await this.prisma.callParticipant.updateMany({
      where: { callId, leftAt: null },
      data: { leftAt: now, status: 'disconnected' },
    });

    const updated = await this.prisma.call.update({
      where: { id: callId },
      data: {
        status: nextStatus,
        endedAt: now,
        duration: nextStatus === CallStatus.MISSED ? 0 : durationSec,
      },
      include: { participants: true },
    });

    this.eventService.emitCallEnded(
      updated.id,
      updated.initiatorId,
      updated.roomId,
      userId,
    );

    return updated;
  }

  async getCallHistory(userId: string, limit = 50) {
    const safeLimit = Math.min(Math.max(limit, 1), 100);
    return this.prisma.call.findMany({
      where: {
        OR: [
          { initiatorId: userId },
          { participants: { some: { userId } } },
        ],
      },
      include: {
        initiator: {
          select: {
            id: true,
            userInfo: {
              select: {
                fullName: true,
                profilePictureUrl: true,
              },
            },
          },
        },
        participants: {
          select: {
            userId: true,
            status: true,
            joinedAt: true,
            leftAt: true,
          },
        },
      },
      orderBy: { startedAt: 'desc' },
      take: safeLimit,
    });
  }
}
