# Digital Chat Architecture (Unified Firebase Stack)

All three parts of **Digital Chat** share a single **Firebase** backend (no PostgreSQL, Prisma, Redis, or Supabase):

- **Android App (`app/`)**: Kotlin + Jetpack Compose + Material 3, using Firebase Auth (Google Sign-In via Credential Manager), Cloud Firestore (named database), and Firebase AI Logic (Gemini).
- **Backend Server (`digitalchat-server/`)**: NestJS + **Firebase Admin SDK** (`firebase-admin`) connecting to the same named Firestore database, verifying Firebase ID tokens on REST and Socket.IO gateways, storing uploads in **Firebase Storage**, caching in memory, and running Gemini AI via `GEMINI_API_KEY`.
- **Admin Dashboard (`digitalchat-admin/`)**: React + Vite + Tailwind + **Firebase Web SDK Auth** sending in-memory Firebase ID tokens (`Authorization: Bearer <idToken>`) to the NestJS server.

## Shared Firestore Collections

| Collection | Purpose | Access |
|---|---|---|
| `public_profiles/{userId}` | Public non-PII user directory, presence, bio, avatars | Client signed-in read (`userId > ""` filter); owner write; server admin full |
| `users/{userId}` | Private PII (`email`, `phoneNumber`, `blockStrangers`) + server-only `role`/`blockDate` | Client owner read/write (PII fields only); server admin full |
| `users/{userId}/ai_messages/{id}` | Personal AI chat history | Owner-only |
| `users/{userId}/contacts/{id}` | Synced phone contacts | Server-only / owner |
| `admins/{userId}` | Server-verified admin allowlist markers | Default-deny for clients; server admin SDK only |
| `friendships/{id}` | Friend requests, accepts, declines, blocks | Participants only |
| `conversations/{id}` | Direct (`USER`) and group (`GROUP`) chats, typing/read states, QR join toggle | Members only |
| `conversations/{id}/messages/{id}` | Chat messages, reactions, delivery/read receipts, recall | Members only |
| `posts/{id}` & `comments/{id}` | Social feed & comments with privacy levels | Author/public/friends rules |
| `calls/{id}` | Audio/video call history & signaling state | Call participants only |
| `qr_codes/{token}` | Expiring server-side QR login/session tokens | Default-deny for clients; server admin SDK only |
