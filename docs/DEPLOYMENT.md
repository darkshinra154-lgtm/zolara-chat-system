# Deployment Guide (Digital Chat)

## 1. Android App (Firebase-backed live runtime)
- Deploy Firestore security rules whenever `firestore.rules` changes.
- Verify security rules locally against the Firestore emulator:
  ```bash
  FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
  ```
- Export a signed release APK/AAB from Android Studio or your CI pipeline.

## 2. Self-Hosted Server (`digitalchat-server/`)
1. Copy `digitalchat-server/.env.example` to `digitalchat-server/.env` and fill in PostgreSQL (`DATABASE_URL`), Redis (`REDIS_URL`), JWT secrets (`JWT_SECRET`, `JWT_REFRESH_SECRET`), allowed origins (`CORS_ORIGINS`), and STUN/TURN credentials.
2. Install dependencies and run Prisma migrations:
   ```bash
   cd digitalchat-server
   npm install
   npx prisma generate
   npm run db:migrate
   npm run build
   npm run start:prod
   ```
3. **WebRTC Media Note**: For full peer-to-peer audio/video streaming across NAT/firewalls, configure a TURN server (e.g., `coturn`) in `TURN_SERVER_URL`, `TURN_USERNAME`, and `TURN_CREDENTIAL`.

## 3. Admin Dashboard (`digitalchat-admin/`)
```bash
cd digitalchat-admin
npm install
npm run build
```
Serve `dist/` via Nginx or Docker (`digitalchat-admin/Dockerfile`) and point runtime API configuration to your deployed `digitalchat-server` URL.

> Note: Dependencies (`node_modules`) for `digitalchat-server` and `digitalchat-admin` are not pre-installed in the Android cloud build container, so run `npm install && npm run build` in your target Node.js environment.
