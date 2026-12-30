import { Logger } from '@nestjs/common';
import { OnEvent } from '@nestjs/event-emitter';
import {
  OnGatewayConnection,
  WebSocketGateway,
  WebSocketServer,
} from '@nestjs/websockets';
import { Server, Socket } from 'socket.io';
import { FirebaseService } from '../firebase/firebase.service';

@WebSocketGateway({
  namespace: '/message',
  cors: { origin: true, credentials: true },
})
export class MessageGateway implements OnGatewayConnection {
  private readonly logger = new Logger(MessageGateway.name);

  @WebSocketServer()
  server!: Server;

  constructor(private readonly firebase: FirebaseService) {}

  async handleConnection(client: Socket) {
    const token =
      typeof client.handshake.auth?.token === 'string'
        ? client.handshake.auth.token
        : '';
    if (!token) {
      client.disconnect(true);
      return;
    }
    try {
      const decoded = await this.firebase.verifyIdToken(token);
      client.join(`user:${decoded.uid}`);
      this.logger.debug(`Message socket connected: ${decoded.uid}`);
    } catch {
      client.disconnect(true);
    }
  }

  private emitToMembers(eventName: string, payload: Record<string, unknown>) {
    const members = Array.isArray(payload.memberUids)
      ? (payload.memberUids as string[])
      : [];
    for (const uid of members) {
      this.server.to(`user:${uid}`).emit(eventName, payload);
    }
  }

  @OnEvent('message.created')
  onMessageCreated(payload: Record<string, unknown>) {
    this.emitToMembers('message.created', payload);
  }

  @OnEvent('message.recalled')
  onMessageRecalled(payload: Record<string, unknown>) {
    this.emitToMembers('message.recalled', payload);
  }

  @OnEvent('message.reacted')
  onMessageReacted(payload: Record<string, unknown>) {
    this.emitToMembers('message.reacted', payload);
  }

  @OnEvent('message.typing')
  onTyping(payload: Record<string, unknown>) {
    this.emitToMembers('message.typing', payload);
  }
}
