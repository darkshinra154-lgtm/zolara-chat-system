import { Injectable, Logger } from '@nestjs/common';
import { Cron, CronExpression } from '@nestjs/schedule';
import { Timestamp } from 'firebase-admin/firestore';
import { FirebaseService } from '../firebase/firebase.service';
import { COLLECTIONS } from '../firebase/firestore-types';

@Injectable()
export class QrCodeCleanupService {
  private readonly logger = new Logger(QrCodeCleanupService.name);

  constructor(private readonly firebase: FirebaseService) {}

  @Cron(CronExpression.EVERY_10_MINUTES)
  async cleanupExpiredQrCodes() {
    const now = Timestamp.now();
    const expiredSnap = await this.firebase.db
      .collection(COLLECTIONS.QR_CODES)
      .where('expiresAt', '<', now)
      .limit(200)
      .get();
    if (expiredSnap.empty) return;
    const batch = this.firebase.db.batch();
    expiredSnap.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
    this.logger.debug(`Deleted ${expiredSnap.size} expired QR tokens`);
  }
}
