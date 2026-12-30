import { CanActivate, ExecutionContext, Injectable } from '@nestjs/common';
import { WsException } from '@nestjs/websockets';
import { Socket } from 'socket.io';
import { FirebaseService } from '../../firebase/firebase.service';
import {
  AuthenticatedUser,
  COLLECTIONS,
  UserRole,
  toDate,
} from '../../firebase/firestore-types';

@Injectable()
export class WsJwtGuard implements CanActivate {
  constructor(private readonly firebase: FirebaseService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    try {
      const client = context
        .switchToWs()
        .getClient<Socket & { user?: AuthenticatedUser }>();
      const rawAuth = client.handshake.auth?.token;
      const rawHeader = client.handshake.headers?.authorization;
      const token =
        typeof rawAuth === 'string' && rawAuth.trim()
          ? rawAuth.trim()
          : typeof rawHeader === 'string' && rawHeader.startsWith('Bearer ')
            ? rawHeader.slice(7).trim()
            : '';

      if (!token) {
        throw new WsException('Unauthorized');
      }

      const decoded = await this.firebase.verifyIdToken(token);
      const userSnap = await this.firebase.db
        .collection(COLLECTIONS.USERS)
        .doc(decoded.uid)
        .get();
      const userData = userSnap.data() ?? {};
      const blockDate = toDate(userData.blockDate);
      if (blockDate && blockDate > new Date()) {
        throw new WsException('Account is blocked');
      }

      client.user = {
        uid: decoded.uid,
        sub: decoded.uid,
        email: decoded.email,
        emailVerified: Boolean(decoded.email_verified),
        name: decoded.name,
        picture: decoded.picture,
        role:
          userData.role === UserRole.ADMIN ? UserRole.ADMIN : UserRole.USER,
      };
      return true;
    } catch (err) {
      if (err instanceof WsException) throw err;
      throw new WsException('Unauthorized');
    }
  }
}
