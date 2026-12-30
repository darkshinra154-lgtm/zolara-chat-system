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
  namespace: '/qr-code',
  cors: { origin: true, credentials: true },
})
export class QrCodeGateway implements OnGatewayConnection {
  private readonly logger = new Logger(QrCodeGateway.name);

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
      this.logger.debug(`QR socket connected: ${decoded.uid}`);
    } catch {
      client.disconnect(true);
    }
  }

  @OnEvent('qr.confirmed')
  onQrConfirmed(event: { token: string; scannerUid: string }) {
    this.server.emit('qr.confirmed', event);
  }
}
