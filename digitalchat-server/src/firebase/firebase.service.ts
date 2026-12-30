import { Injectable, Logger, OnModuleInit } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import {
  App,
  ServiceAccount,
  applicationDefault,
  cert,
  getApps,
  initializeApp,
} from 'firebase-admin/app';
import { Auth, DecodedIdToken, getAuth } from 'firebase-admin/auth';
import { Firestore, getFirestore } from 'firebase-admin/firestore';
import { getStorage, Storage } from 'firebase-admin/storage';

@Injectable()
export class FirebaseService implements OnModuleInit {
  private readonly logger = new Logger(FirebaseService.name);
  private app!: App;
  private firestore!: Firestore;
  private firebaseAuth!: Auth;
  private firebaseStorage!: Storage;
  private storageBucketName = '';
  private databaseId = '';
  private projectId = '';

  constructor(private readonly configService: ConfigService) {}

  onModuleInit() {
    this.ensureInitialized();
  }

  private ensureInitialized() {
    if (this.app) return;

    this.projectId =
      this.configService.get<string>('FIREBASE_PROJECT_ID')?.trim() || '';
    this.databaseId =
      this.configService.get<string>('FIREBASE_DATABASE_ID')?.trim() || '';
    this.storageBucketName =
      this.configService.get<string>('FIREBASE_STORAGE_BUCKET')?.trim() || '';

    const serviceAccountRaw = this.configService
      .get<string>('FIREBASE_SERVICE_ACCOUNT_JSON')
      ?.trim();

    if (getApps().length > 0) {
      this.app = getApps()[0];
    } else {
      let credential = applicationDefault();
      if (serviceAccountRaw) {
        try {
          const parsed = JSON.parse(serviceAccountRaw) as ServiceAccount;
          credential = cert(parsed);
          if (!this.projectId && parsed.projectId) {
            this.projectId = parsed.projectId;
          }
        } catch (err) {
          this.logger.error(
            'Invalid FIREBASE_SERVICE_ACCOUNT_JSON; cannot initialize credential',
            err instanceof Error ? err.message : String(err),
          );
          throw err;
        }
      }

      this.app = initializeApp({
        credential,
        ...(this.projectId ? { projectId: this.projectId } : {}),
        ...(this.storageBucketName
          ? { storageBucket: this.storageBucketName }
          : {}),
      });
    }

    if (!this.databaseId) {
      throw new Error(
        'FIREBASE_DATABASE_ID must be set to the named Firestore database ID (never use the default unnamed database).',
      );
    }

    this.firestore = getFirestore(this.app, this.databaseId);
    this.firestore.settings({ ignoreUndefinedProperties: true });
    this.firebaseAuth = getAuth(this.app);
    this.firebaseStorage = getStorage(this.app);

    this.logger.log(
      `Firebase Admin initialized (project=${this.projectId || 'default'}, database=${this.databaseId})`,
    );
  }

  get db(): Firestore {
    this.ensureInitialized();
    return this.firestore;
  }

  get auth(): Auth {
    this.ensureInitialized();
    return this.firebaseAuth;
  }

  get storage(): Storage {
    this.ensureInitialized();
    return this.firebaseStorage;
  }

  get bucketName(): string {
    this.ensureInitialized();
    return this.storageBucketName;
  }

  getBucket(overrideBucket?: string) {
    this.ensureInitialized();
    const target = (overrideBucket || this.storageBucketName || '').trim();
    if (!target) {
      throw new Error('FIREBASE_STORAGE_BUCKET is not configured.');
    }
    return this.firebaseStorage.bucket(target);
  }

  async verifyIdToken(
    idToken: string,
    checkRevoked = false,
  ): Promise<DecodedIdToken> {
    this.ensureInitialized();
    return this.firebaseAuth.verifyIdToken(idToken, checkRevoked);
  }
}
