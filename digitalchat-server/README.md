# Digital Chat Server (NestJS + Firebase)

Backend API & Socket.IO server migrated from PostgreSQL/Prisma/Redis/Supabase to **Firebase Admin SDK**:

- **Database**: Cloud Firestore (named database via `FIREBASE_DATABASE_ID`)
- **Authentication**: Firebase Auth ID token verification (REST + Socket.IO)
- **Admin Authorization**: Firestore `admins/{uid}`, `users/{uid}.role == "ADMIN"`, or verified `ADMIN_EMAILS`
- **File Storage**: Firebase Storage (`FIREBASE_STORAGE_BUCKET`) with owner-scoped paths and 10MB/MIME validation
- **Cache**: Built-in in-memory `@nestjs/cache-manager` (no Redis required)
- **AI**: Gemini (`GEMINI_API_KEY`)

## Setup

1. Copy `.env.example` to `.env` and fill in your Firebase project values and credentials (`FIREBASE_PROJECT_ID`, `FIREBASE_DATABASE_ID`, `FIREBASE_STORAGE_BUCKET`, `FIREBASE_SERVICE_ACCOUNT_JSON` or `GOOGLE_APPLICATION_CREDENTIALS`, `ADMIN_EMAILS`, `CORS_ORIGINS`, `GEMINI_API_KEY`).
2. Install dependencies: `npm install`
3. Run development server: `npm run start:dev`
4. Build production bundle: `npm run build && npm run start:prod`