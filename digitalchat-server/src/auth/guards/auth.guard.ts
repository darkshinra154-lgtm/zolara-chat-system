import {
  CanActivate,
  ExecutionContext,
  Injectable,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { Request } from 'express';
import { IS_PUBLIC_KEY } from '../public.decorator';
import { FirebaseService } from '../../firebase/firebase.service';
import {
  AuthenticatedUser,
  COLLECTIONS,
  UserRole,
  toDate,
} from '../../firebase/firestore-types';

function isEmailInAdminAllowlist(
  email: string | undefined,
  emailVerified: boolean,
): boolean {
  if (!email || !emailVerified) return false;
  const allowlist = (process.env.ADMIN_EMAILS ?? '')
    .split(',')
    .map((e) => e.trim().toLowerCase())
    .filter(Boolean);
  return allowlist.includes(email.toLowerCase());
}

@Injectable()
export class AuthGuard implements CanActivate {
  constructor(
    private readonly reflector: Reflector,
    private readonly firebase: FirebaseService,
  ) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const isPublic = this.reflector.getAllAndOverride<boolean>(IS_PUBLIC_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (isPublic) return true;

    const request = context
      .switchToHttp()
      .getRequest<Request & { user?: AuthenticatedUser }>();
    const token = this.extractBearerToken(request);
    if (!token) {
      throw new UnauthorizedException('Missing Firebase ID token');
    }

    try {
      const decoded = await this.firebase.verifyIdToken(token, true);
      const uid = decoded.uid;
      const [userSnap, adminSnap] = await Promise.all([
        this.firebase.db.collection(COLLECTIONS.USERS).doc(uid).get(),
        this.firebase.db.collection(COLLECTIONS.ADMINS).doc(uid).get(),
      ]);

      const userData = userSnap.data() ?? {};
      const blockDate = toDate(userData.blockDate);
      if (blockDate && blockDate > new Date()) {
        throw new UnauthorizedException('Account is blocked');
      }

      const isAdmin =
        adminSnap.exists ||
        userData.role === UserRole.ADMIN ||
        isEmailInAdminAllowlist(decoded.email, Boolean(decoded.email_verified));

      request.user = {
        uid,
        sub: uid,
        email: decoded.email,
        emailVerified: Boolean(decoded.email_verified),
        name: decoded.name,
        picture: decoded.picture,
        role: isAdmin ? UserRole.ADMIN : UserRole.USER,
      };
      return true;
    } catch (error) {
      if (error instanceof UnauthorizedException) throw error;
      throw new UnauthorizedException('Invalid or expired Firebase ID token');
    }
  }

  private extractBearerToken(request: Request): string | undefined {
    const [type, token] = request.headers.authorization?.split(' ') ?? [];
    return type === 'Bearer' && token ? token.trim() : undefined;
  }
}
