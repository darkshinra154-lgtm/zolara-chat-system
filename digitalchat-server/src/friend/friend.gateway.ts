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
  namespace: '/friend',
  cors: { origin: true, credentials: true },
})
export class FriendGateway implements OnGatewayConnection {
  private readonly logger = new Logger(FriendGateway.name);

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
      this.logger.debug(`Friend socket connected: ${decoded.uid}`);
    } catch {
      client.disconnect(true);
    }
  }

  @OnEvent('friend.request')
  onFriendRequest(event: {
    friendshipId: string;
    senderId: string;
    receiverId: string;
  }) {
    this.server.to(`user:${event.receiverId}`).emit('friend.request', event);
  }

  @OnEvent('friend.updated')
  onFriendUpdated(event: {
    friendshipId: string;
    status: string;
    participantUids: string[];
  }) {
    for (const uid of event.participantUids) {
      this.server.to(`user:${uid}`).emit('friend.updated', event);
    }
  }
}
