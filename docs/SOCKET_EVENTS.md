# Digital Chat Socket.IO Events (`digitalchat-server`)

All gateways enforce JWT authentication via `handshake.auth.token`.

## `message.gateway.ts`
- **Client → Server**: `heartbeat`, `typing`, `getUserStatus`
- **Server → Client**: `connectionEstablished`, `connectionError`, `connectionWarning`, `userStatus`, `newMessage`, `userTyping`, `userTypingStopped`, `messageRead`, `messageRecalled`, `messageReactionUpdated`, `messageDeleted`, `error`

## `group.gateway.ts`
- **Client → Server**: `joinGroup`, `joinUserRoom`
- **Server → Client**: `joinedGroup`, `joinedUserRoom`, `groupUpdated`, `memberAdded`, `memberRemoved`, `roleChanged`, `avatarUpdated`, `groupDissolved`, `groupDissolvedBroadcast`, `updateConversationList`, `addedToGroup`, `removedFromGroup`, `updateGroupList`

## `friend.gateway.ts`
- **Server → Client**: `reload`

## `auth.gateway.ts`
- **Server → Client**: `forceLogout`

## `agent.gateway.ts`
- **Client → Server**: `heartbeat`, `chat`, `getStatus`
- **Server → Client**: `connected`, `connectionError`, `connectionTimeout`, `chatStarted`, `chatChunk`, `chatError`, `broadcast`

## `call.gateway.ts` (Namespace: `/call`)
- **Authentication**: `handleConnection` verifies `handshake.auth.token` via `JwtService` and joins `user:<subId>`.
- **Client → Server**: `call:join` (`{ roomId }`), `call:leave` (`{ roomId }`), `call:offer` (`{ roomId, sdp }`), `call:answer` (`{ roomId, sdp }`), `call:ice-candidate` (`{ roomId, candidate }`)
- **Server → Client**: `call:peer-joined`, `call:peer-left`, `call:offer`, `call:answer`, `call:ice-candidate`, plus EventService forwards: `call.incoming`, `call.rejected`, `call.ended`, `call.participant.joined`, `call.participant.left`
