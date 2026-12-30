# Digital Chat

**Digital Chat** is a full-stack messaging platform upgraded from the Zolara repository. It features a native **Android Kotlin + Jetpack Compose** app at the repository root, paired with a restored and updated **NestJS backend (`digitalchat-server/`)** and **bilingual React Admin dashboard (`digitalchat-admin/`)**.

## Highlights
- **Native Android App (`app/`)**: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Coroutines/Flow, DataStore, CameraX + ML Kit QR scanning, Google Sign-In, Cloud Firestore live sync, and Gemini AI via Firebase AI Logic.
- **Arabic & English + Automatic RTL**: Follows device language by default with an in-app switcher (`Device default`, `English`, `العربية`), Cairo Arabic typography, and mirrored RTL layouts across Android and Admin.
- **Messaging & Groups**: Direct & group chats, online dots, typing indicators, Sent/Delivered/Read ticks, in-chat and conversation search, replies, reactions, forward, recall, group editing, admin roles, member management, QR join toggle, and leave/delete.
- **Calls Signaling & History**: Audio/video call UI, incoming-call banner, mute/speaker/camera controls, and All/Missed call history backed by Firestore `/calls/{callId}`, plus a complete NestJS `CallModule` & `/call` WebRTC signaling gateway in `digitalchat-server/`.
- **Appearance & Security**: Light/Dark/System theme switcher, notification alerts toggle (Android 13+ runtime permission), Google Sign-In + App Check protection, and sign-out confirmation.

## Documentation
- [Migration Plan](MIGRATION_PLAN.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Backend API](docs/API.md)
- [Socket.IO Events](docs/SOCKET_EVENTS.md)
- [Android Build Guide](docs/ANDROID_BUILD.md)
- [Deployment Guide](docs/DEPLOYMENT.md)

> **Media Transport Note**: Real-time call signaling and call history work live via Cloud Firestore. Full peer-to-peer WebRTC audio/video media requires deploying `digitalchat-server/` with STUN/TURN (`coturn`) credentials configured in `.env`.
