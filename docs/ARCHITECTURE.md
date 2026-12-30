# Digital Chat Architecture

Digital Chat consists of three cleanly separated components in this repository:

```
.
├── app/                   # Native Android Kotlin + Jetpack Compose app (Firebase-backed live runtime)
├── digitalchat-server/    # Self-hosted NestJS + Prisma + Socket.IO backend API (with CallModule)
├── digitalchat-admin/     # Self-hosted React + Vite + Tailwind Admin Dashboard (EN/AR + RTL)
├── docs/                  # Architecture, API, Socket events, Android build, and deployment guides
├── firebase-blueprint.json
├── firestore.rules
└── firestore.test.js
```

## Android App Architecture (`app/`)

- **UI Layer**: Jetpack Compose + Material 3 with a centralized violet theme (`ui/theme/`) and automatic Arabic/English RTL mirroring (`Cairo` font for Arabic, `Outfit` / `Plus Jakarta Sans` for English).
- **Navigation**: Type-safe Navigation Compose routes (`@Serializable`) inside `ui/navigation/ZolaraApp.kt`, switching from `NavigationBar` on phones to `NavigationRail` on expanded screens (`>= 840.dp`).
- **State Layer**: `ZolaraViewModel` exposes reactive `StateFlow<UiState<T>>` streams collected with `collectAsStateWithLifecycle()`.
- **Preferences Layer**: Jetpack DataStore (`data/preferences/AppPreferences.kt`) persists language mode (`SYSTEM`/`ENGLISH`/`ARABIC`), theme mode (`SYSTEM`/`LIGHT`/`DARK`), and notifications preference.
- **Cloud Data Layer**: `ZolaraRepository` connects to the named Firestore database with strict zero-trust security rules (`firestore.rules`).
- **AI Layer**: `ZolaraAiRepository` streams replies via Firebase AI Logic (`Firebase.ai`) with no client-side API key.
- **QR & Media**: CameraX + ML Kit Barcode Scanning (`QrScannerScreen.kt`) and Android Photo Picker (`PickVisualMedia`).
- **Calls Signaling**: Real-time call invites, status updates, and history run through Firestore `/calls/{callId}` and the incoming-call top banner in `ZolaraApp.kt`. Note: full peer-to-peer WebRTC audio/video media transport requires deploying `digitalchat-server` with STUN/TURN infrastructure.

## Self-Hosted Backend Architecture (`digitalchat-server/`)

- **Framework**: NestJS 11 + Prisma ORM (PostgreSQL) + Redis + Socket.IO.
- **Global Prefix**: `/api/v1` (excluding `/` and `/health`). Swagger UI available at `/api`.
- **Modules**: `AuthModule`, `UserModule`, `FriendModule`, `ContactModule`, `GroupModule`, `MessageModule`, `PostModule`, `QrCodeModule`, `StorageModule`, `AgentModule`, `DashboardModule`, and **`CallModule`** (added for Digital Chat).

## Admin Dashboard (`digitalchat-admin/`)

- **Stack**: React 19 + Vite + TypeScript + Tailwind CSS v4 + Chart.js.
- **Internationalization**: `src/contexts/I18nContext.tsx` toggles English (`dir="ltr"`) and Arabic (`dir="rtl"`), defaulting from `navigator.language` and persisting to `localStorage`.
