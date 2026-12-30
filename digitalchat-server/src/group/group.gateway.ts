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
  namespace: '/group',
  cors: { origin: true, credentials: true },
})
export class GroupGateway implements OnGatewayConnection {
  private readonly logger = new Logger(GroupGateway.name);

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
      this.logger.debug(`Group socket connected: ${decoded.uid}`);
    } catch {
      client.disconnect(true);
    }
  }

  @OnEvent('group.created')
  onGroupCreated(event: { groupId: string; memberUids: string[] }) {
    for (const uid of event.memberUids) {
      this.server.to(`user:${uid}`).emit('group.created', event);
    }
  }

  @OnEvent('group.updated')
  onGroupUpdated(event: { groupId: string; memberUids: string[] }) {
    for (const uid of event.memberUids) {
      this.server.to(`user:${uid}`).emit('group.updated', event);
    }
  }
}
