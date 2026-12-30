import {
  CanActivate,
  ExecutionContext,
  ForbiddenException,
  Injectable,
} from '@nestjs/common';
import { FirebaseService } from '../../firebase/firebase.service';
import {
  AuthenticatedUser,
  COLLECTIONS,
  UserRole,
  toDate,
} from '../../firebase/firestore-types';

@Injectable()
export class AdminGuard implements CanActivate {
  constructor(private readonly firebase: FirebaseService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context
      .switchToHttp()
      .getRequest<{ user?: AuthenticatedUser }>();
    const user = request.user;
    if (!user?.uid) {
      throw new ForbiddenException('Access denied');
    }

    const [userSnap, adminSnap] = await Promise.all([
      this.firebase.db.collection(COLLECTIONS.USERS).doc(user.uid).get(),
      this.firebase.db.collection(COLLECTIONS.ADMINS).doc(user.uid).get(),
    ]);

    const userData = userSnap.data() ?? {};
    const blockDate = toDate(userData.blockDate);
    if (blockDate && blockDate > new Date()) {
      throw new ForbiddenException('Account is blocked');
    }

    const allowlist = (process.env.ADMIN_EMAILS ?? '')
      .split(',')
      .map((e) => e.trim().toLowerCase())
      .filter(Boolean);
    const isAllowlisted =
      Boolean(user.email) &&
      user.emailVerified &&
      allowlist.includes(user.email!.toLowerCase());

    const isAdmin =
      adminSnap.exists ||
      userData.role === UserRole.ADMIN ||
      isAllowlisted;

    if (!isAdmin) {
      throw new ForbiddenException('Admin access required');
    }

    user.role = UserRole.ADMIN;
    return true;
  }
}
