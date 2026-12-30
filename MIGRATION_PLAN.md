# Migration Plan — Zolara to Digital Chat

This document maps the original imported repository (`zolara-mobile`, `zolara-server`, `zolara-admin`) to the upgraded **Digital Chat** native Android + NestJS + React Admin monorepo.

## Architecture Decisions

1. **Native Android App (root `app/`)**: Built exclusively in Kotlin + Jetpack Compose + Material 3 (no React Native, Expo, or WebView UI). Keeps `applicationId = "com.aistudio.zolarachat.vkpzrt"` and `namespace = "com.example"` unchanged so existing Firebase Auth SHA-1 and live emulator preview remain intact. Visible app name is **Digital Chat**.
2. **Live Cloud Backend (Android app)**: Connected directly to Firebase Auth (Google Sign-In via Credential Manager), App Check, named Cloud Firestore database (`ai-studio-android-zolarach-a3bc10b4-b115-4966-a717-19ea93d4ebd2`), and Firebase AI Logic (`Firebase.ai`).
3. **Self-Hosted Backend (`digitalchat-server/`)**: Restored from `zolara-server`, rebranded to `digitalchat-server`, upgraded with the missing `CallModule` (`POST /calls`, `POST /calls/join`, `POST /calls/end`, `POST /calls/:callId/reject`, `GET /calls/history`, `GET /calls/ice-servers` + `/call` Socket.IO WebRTC signaling gateway), env-driven CORS (`CORS_ORIGINS`), and `.env.example` placeholder config.
4. **Admin Dashboard (`digitalchat-admin/`)**: Restored from `zolara-admin`, rebranded to **Digital Chat Admin**, and upgraded with bilingual Arabic/English + RTL (`dir="rtl" | "ltr"`) support using CSS logical properties.

## Screen Migration Map (`zolara-mobile` → Kotlin Compose)

| Original React Native Screen | Native Kotlin Compose Screen | Data / Signaling Layer |
| --- | --- | --- |
| `(auth)/welcome`, `login.*`, `signup.*` | `ui/auth/AuthScreen.kt` | Google Sign-In (`CredentialManager`) + Firebase Auth |
| `(tabs)/index.tsx` (Messages) | `ui/screens/MessagesTab.kt` | Firestore `/conversations` live snapshot + search + unread + online/typing |
| `(user)/chat/[id].tsx` | `ui/screens/ChatScreen.kt` | Firestore `/conversations/{id}/messages`, replies, reactions, forward, recall, typing, read receipts, in-chat search |
| `(user)/group/*` | `ui/screens/SocialScreens.kt` (`CreateGroupScreen`), `ui/screens/GroupInfoScreen.kt` | Firestore `/conversations` (description, admins, add/remove members, QR join toggle, leave/delete) |
| `(tabs)/contacts/index.tsx` | `ui/screens/ContactsTab.kt` | Firestore `/friendships`, `/publicProfiles`, `/conversations` |
| `(user)/friend/request/*`, `search` | `ui/screens/SocialScreens.kt` (`SearchUsersScreen`, `FriendRequestsScreen`) | Firestore `/friendships` |
| `(user)/friend/qr/index.tsx` | `ui/screens/ProfileSettingsScreens.kt` (`QrCodeScreen`), `ui/screens/QrScannerScreen.kt` | CameraX + ML Kit Barcode Scanning (`digitalchat:user:<uid>`, `digitalchat:group:<id>`, legacy `zolara:<uid>`, manual ID fallback) |
| `(user)/calls/*` | `ui/screens/CallsScreens.kt` (`CallsScreen`, `ActiveCallScreen`) | Firestore `/calls` signaling & call history (All/Missed); NestJS `CallModule` + `/call` WebRTC signaling gateway for self-hosted deployments |
| `(tabs)/discover/index.tsx` | `ui/screens/DiscoverTab.kt` | Quick actions (Find Friends, New Group, Calls, Scan QR, My QR, Newsfeed) + Gemini AI hero |
| `(user)/chatbot/index.tsx` | `ui/screens/AiAssistantScreen.kt` | Firebase AI Logic (`Firebase.ai` streaming) + `/users/{uid}/aiMessages` |
| `(tabs)/news/index.tsx` | `ui/screens/NewsfeedTab.kt` | Firestore `/posts`, `/publicPosts`, `/comments` |
| `(tabs)/info/index.tsx`, `profile/*` | `ui/screens/ProfileTab.kt`, `ProfileSettingsScreens.kt` (`EditProfileScreen`) | Firestore `/publicProfiles`, `/users/{uid}` |
| `(user)/settings/*` | `ui/screens/ProfileSettingsScreens.kt` (`SettingsScreen`) | Jetpack DataStore (`AppPreferencesRepository`): Language (System/EN/AR), Theme (System/Light/Dark), Notifications (Android 13+ runtime permission), Security session info |

## Key Gaps Resolved

- **Missing NestJS `CallModule`**: Original `prisma/schema.prisma` defined `Call` and `CallParticipant`, and `event.service.ts` emitted call events, but no `call/` module existed in `app.module.ts`. Added `digitalchat-server/src/call/`.
- **JWT Verification on Call Socket**: `CallGateway.handleConnection` verifies `handshake.auth.token` via `JwtService` before joining `user:<subId>`, preventing room spoofing.
- **Bilingual RTL Across Stack**: Added `values-ar/strings.xml`, Cairo Arabic font (`res/font/cairo.ttf`), dynamic `LocalLayoutDirection` + `createLocalizedContext` on Android, and `I18nContext` + CSS logical classes on `digitalchat-admin`.
- **Activity Context Under Localized Compose**: `AuthScreen` receives the real `ComponentActivity` directly so `CredentialManager` continues working even when `LocalContext` is wrapped with `createConfigurationContext`.
