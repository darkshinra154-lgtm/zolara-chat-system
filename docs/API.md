# Digital Chat Backend API (`digitalchat-server`)

Base URL: `http://localhost:3000/api/v1` (Swagger docs at `/api`).

## Controllers Overview

| Prefix | Module | Purpose |
| --- | --- | --- |
| `/` | `AppController` | Health check |
| `/auth` | `AuthModule` | Registration, login, token refresh, logout, password reset |
| `/users` | `UserModule` | Profile read/update, search, blocking |
| `/friends` | `FriendModule` | Friend requests, accept/decline, unfriend, list |
| `/contacts` | `ContactModule` | Contact syncing and lookup |
| `/groups` | `GroupModule` | Create/update/dissolve groups, members, roles, avatar |
| `/messages` | `MessageModule` | Direct/group messages, recall, read status, reactions |
| `/posts` | `PostModule` | Newsfeed posts, likes, comments |
| `/qrcode` | `QrCodeModule` | QR token generation and login/add verification |
| `/storage` | `StorageModule` | Media upload endpoints |
| `/agent` | `AgentModule` | AI assistant chat endpoints |
| `/dashboard` | `DashboardModule` | Admin analytics, statistics, user management |
| `/calls` | `CallModule` | Audio/video call initiation, join, end, reject, history, ICE servers |

## Calls API (`CallModule`, JWT `AuthGuard` protected)

| Method & Path | Body / Params | Description |
| --- | --- | --- |
| `POST /api/v1/calls` | `{ receiverId?, groupId?, type: "AUDIO" \| "VIDEO" }` | Creates a `RINGING` call record, emits `call.incoming`, returns `{ call, iceServers }`. |
| `POST /api/v1/calls/join` | `{ callId }` | Marks participant connected, transitions call to `ONGOING`, returns `{ call, iceServers }`. |
| `POST /api/v1/calls/end` | `{ callId }` | Ends call (`MISSED` if still `RINGING`, else `ENDED`), computes `duration`, emits `call.ended`. |
| `POST /api/v1/calls/:callId/reject` | Path `callId` (UUID) | Marks call `REJECTED` and emits `call.rejected`. |
| `GET /api/v1/calls/history?limit=50` | Query `limit` (1..100) | Returns calls initiated by or including the current user. |
| `GET /api/v1/calls/ice-servers` | — | Returns configured STUN/TURN servers from environment variables. |
