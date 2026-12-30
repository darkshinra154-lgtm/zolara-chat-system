import { Logger } from '@nestjs/common';
import {
  OnGatewayConnection,
  OnGatewayDisconnect,
  WebSocketGateway,
  WebSocketServer,
} from '@nestjs/websockets';
import { FieldValue } from 'firebase-admin/firestore';
import { Server, Socket } from 'socket.io';
import { FirebaseService } from '../firebase/firebase.service';
import { AuthenticatedUser, COLLECTIONS } from '../firebase/firestore-types';

@WebSocketGateway({
  namespace: '/auth',
  cors: { origin: true, credentials: true },
})
export class AuthGateway implements OnGatewayConnection, OnGatewayDisconnect {
  private readonly logger = new Logger(AuthGateway.name);

  @WebSocketServer()
  server!: Server;

  constructor(private readonly firebase: FirebaseService) {}

  async handleConnection(client: Socket & { user?: AuthenticatedUser }) {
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
      client.join(`user:${decoded.uid}`);
      await this.firebase.db
        .collection(COLLECTIONS.PUBLIC_PROFILES)
        .doc(decoded.uid)
        .set(
          {
            isOnline: true,
            lastSeenAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true },
        );
      client.data.uid = decoded.uid;
      this.server.emit('user:presence', { uid: decoded.uid, isOnline: true });
    } catch {
      client.disconnect(true);
    }
  }

  async handleDisconnect(client: Socket) {
    const uid = client.data?.uid as string | undefined;
    if (!uid) return;
    try {
      await this.firebase.db
        .collection(COLLECTIONS.PUBLIC_PROFILES)
        .doc(uid)
        .set(
          {
            isOnline: false,
            lastSeenAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true },
        );
      this.server.emit('user:presence', { uid, isOnline: false });
    } catch (err) {
      this.logger.warn(
        `Failed to update offline presence for ${uid}: ${err instanceof Error ? err.message : String(err)}`,
      );
    }
  }
}
