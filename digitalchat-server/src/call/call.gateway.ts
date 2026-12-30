import { Logger, UseGuards } from '@nestjs/common';
import { OnEvent } from '@nestjs/event-emitter';
import {
  ConnectedSocket,
  MessageBody,
  OnGatewayConnection,
  OnGatewayDisconnect,
  SubscribeMessage,
  WebSocketGateway,
  WebSocketServer,
} from '@nestjs/websockets';
import { Server, Socket } from 'socket.io';
import { WsJwtGuard } from '../auth/guards/ws-jwt.guard';
import { FirebaseService } from '../firebase/firebase.service';

interface SignalPayload {
  roomId: string;
  targetUserId?: string;
  sdp?: unknown;
  candidate?: unknown;
}

@UseGuards(WsJwtGuard)
@WebSocketGateway({
  namespace: '/call',
  cors: { origin: true, credentials: true },
})
export class CallGateway implements OnGatewayConnection, OnGatewayDisconnect {
  private readonly logger = new Logger(CallGateway.name);

  @WebSocketServer()
  server!: Server;

  constructor(private readonly firebase: FirebaseService) {}

  async handleConnection(client: Socket) {
    try {
      const token =
        typeof client.handshake.auth?.token === 'string'
          ? client.handshake.auth.token
          : '';
      if (!token) {
        client.disconnect(true);
        return;
      }
      const decoded = await this.firebase.verifyIdToken(token);
      client['user'] = { uid: decoded.uid, sub: decoded.uid };
      client.join(`user:${decoded.uid}`);
      this.logger.debug(`Call socket connected: ${client.id}`);
    } catch {
      client.disconnect(true);
    }
  }

  handleDisconnect(client: Socket) {
    this.logger.debug(`Call socket disconnected: ${client.id}`);
  }

  @SubscribeMessage('call:join')
  handleJoinRoom(
    @ConnectedSocket() client: Socket,
    @MessageBody() payload: { roomId: string },
  ) {
    if (!payload?.roomId) return { ok: false };
    client.join(payload.roomId);
    const userId = client['user']?.uid;
    client.to(payload.roomId).emit('call:peer-joined', {
      roomId: payload.roomId,
      userId,
    });
    return { ok: true, roomId: payload.roomId };
  }

  @SubscribeMessage('call:leave')
  handleLeaveRoom(
    @ConnectedSocket() client: Socket,
    @MessageBody() payload: { roomId: string },
  ) {
    if (!payload?.roomId) return { ok: false };
    client.leave(payload.roomId);
    const userId = client['user']?.uid;
    client.to(payload.roomId).emit('call:peer-left', {
      roomId: payload.roomId,
      userId,
    });
    return { ok: true };
  }

  @SubscribeMessage('call:offer')
  handleOffer(
    @ConnectedSocket() client: Socket,
    @MessageBody() payload: SignalPayload,
  ) {
    if (!payload?.roomId || !payload?.sdp) return;
    const senderId = client['user']?.uid;
    client.to(payload.roomId).emit('call:offer', {
      roomId: payload.roomId,
      senderId,
      sdp: payload.sdp,
    });
  }

  @SubscribeMessage('call:answer')
  handleAnswer(
    @ConnectedSocket() client: Socket,
    @MessageBody() payload: SignalPayload,
  ) {
    if (!payload?.roomId || !payload?.sdp) return;
    const senderId = client['user']?.uid;
    client.to(payload.roomId).emit('call:answer', {
      roomId: payload.roomId,
      senderId,
      sdp: payload.sdp,
    });
  }

  @SubscribeMessage('call:ice-candidate')
  handleIceCandidate(
    @ConnectedSocket() client: Socket,
    @MessageBody() payload: SignalPayload,
  ) {
    if (!payload?.roomId || !payload?.candidate) return;
    const senderId = client['user']?.uid;
    client.to(payload.roomId).emit('call:ice-candidate', {
      roomId: payload.roomId,
      senderId,
      candidate: payload.candidate,
    });
  }

  @OnEvent('call.incoming')
  onCallIncoming(event: Record<string, unknown>) {
    this.server
      .to(`user:${String(event.receiverId ?? '')}`)
      .emit('call.incoming', event);
  }

  @OnEvent('call.rejected')
  onCallRejected(event: Record<string, unknown>) {
    const roomId = String(event.roomId ?? '');
    this.server.to(roomId).emit('call.rejected', event);
    this.server
      .to(`user:${String(event.initiatorId ?? '')}`)
      .emit('call.rejected', event);
  }

  @OnEvent('call.ended')
  onCallEnded(event: Record<string, unknown>) {
    this.server.to(String(event.roomId ?? '')).emit('call.ended', event);
  }

  @OnEvent('call.participant.joined')
  onParticipantJoined(event: Record<string, unknown>) {
    this.server
      .to(String(event.roomId ?? ''))
      .emit('call.participant.joined', event);
  }
}
