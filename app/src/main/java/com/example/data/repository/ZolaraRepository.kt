package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.data.model.AiMessage
import com.example.data.model.CallRecord
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationType
import com.example.data.model.Friendship
import com.example.data.model.FriendshipStatus
import com.example.data.model.MediaType
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PrivacyLevel
import com.example.data.model.PublicProfile
import com.example.data.model.UserPrivate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ZolaraRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.guardListener(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exToLog = firestoreError ?: (error as? Exception)
        if (exToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exToLog, operation, path)
        }
        throw error
    }

    // ---- Profiles ----

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        return try {
            val publicRef = db.collection("public_profiles").document(uid)
            val existingPublic = publicRef.get().await()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Zolara User").take(80)
            if (!existingPublic.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to displayName,
                    "searchName" to displayName.lowercase(),
                    "profilePictureUrl" to user.photoUrl?.toString()?.take(1000),
                    "bio" to "Hey there! I am using Zolara.",
                    "statusMessage" to "Available",
                    "gender" to "OTHER",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                publicRef.set(payload).await()
            }

            val privateRef = db.collection("users").document(uid)
            val existingPrivate = privateRef.get().await()
            if (!existingPrivate.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "email" to user.email?.take(200),
                    "blockStrangers" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                privateRef.set(privatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("public_profiles")
                .whereGreaterThan("userId", "")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PublicProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.fullName.lowercase() }
                }
                .guardListener(uid, OperationType.LIST, "public_profiles")
        )
    }

    fun observePrivateUser(): Flow<UserPrivate?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserPrivate::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .guardListener(uid, OperationType.GET, "users/$uid")
        )
    }

    suspend fun updateProfile(
        fullName: String,
        bio: String,
        statusMessage: String,
        gender: String,
        dateOfBirth: String,
        phoneNumber: String,
        blockStrangers: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = fullName.trim().take(80)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty"))
        }
        return try {
            val publicUpdates = mapOf(
                "fullName" to cleanName,
                "searchName" to cleanName.lowercase(),
                "bio" to bio.trim().take(300),
                "statusMessage" to statusMessage.trim().take(160),
                "gender" to gender.takeIf { it in listOf("MALE", "FEMALE", "OTHER") },
                "dateOfBirth" to dateOfBirth.trim().take(20).takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("public_profiles").document(uid).update(publicUpdates).await()

            val privateUpdates = mapOf(
                "phoneNumber" to phoneNumber.trim().take(30).takeIf { it.isNotEmpty() },
                "blockStrangers" to blockStrangers,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).update(privateUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    // ---- Friendships ----

    private fun friendshipDocId(a: String, b: String): String =
        if (a <= b) "${a}_${b}" else "${b}_${a}"

    fun observeFriendships(): Flow<List<Friendship>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("friendships")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Friendship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .guardListener(uid, OperationType.LIST, "friendships")
        )
    }

    suspend fun sendFriendRequest(targetUid: String, intro: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (targetUid == uid) return Result.failure(IllegalArgumentException("Cannot add yourself"))
        val docId = friendshipDocId(uid, targetUid)
        return try {
            val docRef = db.collection("friendships").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val status = existing.getString("status")
                if (status == FriendshipStatus.DECLINED.wireValue && existing.getString("senderId") == uid) {
                    docRef.update(
                        mapOf(
                            "status" to FriendshipStatus.PENDING.wireValue,
                            "introduce" to intro.trim().take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val payload = mapOf(
                    "senderId" to uid,
                    "receiverId" to targetUid,
                    "participantUids" to listOf(uid, targetUid),
                    "status" to FriendshipStatus.PENDING.wireValue,
                    "introduce" to intro.trim().take(300).ifEmpty { "Hi! Let's connect on Zolara." },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "friendships/$docId")
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(friendshipId: String, accept: Boolean): Result<Unit> {
        return try {
            requireUserId()
            val newStatus = if (accept) FriendshipStatus.ACCEPTED.wireValue else FriendshipStatus.DECLINED.wireValue
            db.collection("friendships").document(friendshipId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friendships/$friendshipId")
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(friendshipId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friendships").document(friendshipId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "friendships/$friendshipId")
            Result.failure(e)
        }
    }

    // ---- Conversations & Messages ----

    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending {
                        it.lastMessageAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L
                    }
                }
                .guardListener(uid, OperationType.LIST, "conversations")
        )
    }

    suspend fun openOrCreateDirectConversation(otherUid: String): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (otherUid == uid) return Result.failure(IllegalArgumentException("Cannot chat with yourself"))
        val convId = if (uid <= otherUid) "dm_${uid}_${otherUid}" else "dm_${otherUid}_${uid}"
        return try {
            val docRef = db.collection("conversations").document(convId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "type" to ConversationType.USER.wireValue,
                    "creatorId" to uid,
                    "memberUids" to listOf(uid, otherUid),
                    "adminUids" to listOf(uid, otherUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        name: String,
        memberIds: List<String>,
        description: String? = null,
        qrJoinEnabled: Boolean = true
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Group name is required"))
        val members = (memberIds + uid).distinct().take(50)
        if (members.size < 2) return Result.failure(IllegalArgumentException("Select at least one member"))
        return try {
            val docRef = db.collection("conversations").document()
            val payload = mapOf(
                "type" to ConversationType.GROUP.wireValue,
                "name" to cleanName,
                "description" to description?.trim()?.take(240)?.takeIf { it.isNotEmpty() },
                "creatorId" to uid,
                "memberUids" to members,
                "adminUids" to listOf(uid),
                "qrJoinEnabled" to qrJoinEnabled,
                "lastMessageText" to "Group created",
                "lastMessageSenderId" to uid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val remaining = conversation.memberUids.filter { it != uid }
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "memberUids" to remaining,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardListener(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendMessage(
        conversationId: String,
        memberUids: List<String>,
        text: String,
        mediaType: MediaType = MediaType.NONE,
        mediaLabel: String? = null,
        replyToId: String? = null,
        replyToText: String? = null,
        forwarded: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanText = text.trim().take(4000)
        if (cleanText.isEmpty() && mediaType == MediaType.NONE) {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }
        val path = "conversations/$conversationId/messages"
        return try {
            val convRef = db.collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            val payload = mapOf(
                "senderId" to uid,
                "memberUids" to memberUids,
                "text" to cleanText.takeIf { it.isNotEmpty() },
                "mediaType" to mediaType.wireValue,
                "mediaLabel" to mediaLabel?.take(200),
                "recalled" to false,
                "replyToId" to replyToId?.take(128),
                "replyToText" to replyToText?.take(200),
                "forwarded" to forwarded,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val preview = when {
                cleanText.isNotEmpty() -> cleanText.take(500)
                mediaType == MediaType.IMAGE -> "[Photo] ${mediaLabel.orEmpty()}".trim()
                mediaType == MediaType.VIDEO -> "[Video] ${mediaLabel.orEmpty()}".trim()
                mediaType == MediaType.AUDIO -> "[Voice message]"
                else -> "[Attachment]"
            }
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to preview.take(500),
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMessageReaction(
        conversationId: String,
        message: ChatMessage,
        reactionWire: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/$conversationId/messages/${message.id}"
        return try {
            val updated = (message.reactions ?: emptyMap()).toMutableMap()
            if (updated[uid] == reactionWire) updated.remove(uid) else updated[uid] = reactionWire
            db.document(path).update(
                mapOf(
                    "reactions" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recallMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "recalled" to true,
                    "text" to "Message recalled",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Posts & Comments ----

    fun observeFeedPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereIn("privacyLevel", listOf(PrivacyLevel.PUBLIC.wireValue, PrivacyLevel.FRIENDS.wireValue))
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Post::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardListener(uid, OperationType.LIST, "posts")
        )
    }

    fun observeMyPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Post::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardListener(uid, OperationType.LIST, "posts")
        )
    }

    suspend fun createPost(
        content: String,
        privacy: PrivacyLevel,
        authorName: String,
        authorAvatarUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanContent = content.trim().take(2000)
        if (cleanContent.isEmpty()) return Result.failure(IllegalArgumentException("Post content cannot be empty"))
        return try {
            val docRef = db.collection("posts").document()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Zolara User" }.take(80),
                "authorAvatarUrl" to authorAvatarUrl?.take(1000),
                "content" to cleanContent,
                "privacyLevel" to privacy.wireValue,
                "likeCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "commentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    suspend fun updatePost(postId: String, content: String, privacy: PrivacyLevel): Result<Unit> {
        val cleanContent = content.trim().take(2000)
        if (cleanContent.isEmpty()) return Result.failure(IllegalArgumentException("Post content cannot be empty"))
        return try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "content" to cleanContent,
                    "privacyLevel" to privacy.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(post: Post): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val liked = post.likedByUids.toMutableList()
            if (liked.contains(uid)) {
                liked.remove(uid)
            } else {
                if (liked.size < 500) liked.add(uid)
            }
            val newCount = liked.size.toLong()
            db.collection("posts").document(post.id).update(
                mapOf(
                    "likedByUids" to liked,
                    "likeCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "posts/${post.id}")
            Result.failure(e)
        }
    }

    fun observeComments(post: Post): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/${post.id}/comments"
        val base = db.collection("posts").document(post.id).collection("comments")
        val query = if (post.privacyLevel == PrivacyLevel.PRIVATE.wireValue) {
            base.whereEqualTo("postAuthorId", uid)
        } else {
            base.whereIn("postPrivacyLevel", listOf(PrivacyLevel.PUBLIC.wireValue, PrivacyLevel.FRIENDS.wireValue))
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        PostComment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardListener(uid, OperationType.LIST, path)
        )
    }

    suspend fun addComment(
        post: Post,
        content: String,
        authorName: String,
        authorAvatarUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = content.trim().take(1000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val path = "posts/${post.id}/comments"
        return try {
            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val payload = mapOf(
                "postId" to post.id,
                "postPrivacyLevel" to post.privacyLevel,
                "postAuthorId" to post.authorId,
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Zolara User" }.take(80),
                "authorAvatarUrl" to authorAvatarUrl?.take(1000),
                "content" to clean,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Zolara AI Chat History ----

    fun observeAiMessages(): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/ai_messages"
        emitAll(
            db.collection("users").document(uid).collection("ai_messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        AiMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .guardListener(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveAiMessage(role: String, text: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = text.trim().take(8000)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "users/$uid/ai_messages"
        return try {
            db.collection("users").document(uid).collection("ai_messages").add(
                mapOf(
                    "role" to if (role == "model") "model" else "user",
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAiMessages(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/ai_messages"
        return try {
            val snap = db.collection("users").document(uid).collection("ai_messages").get().await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Presence, Typing & Read Receipts ----

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "isOnline" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun setTyping(conversationId: String, isTyping: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "typingUids" to if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun markConversationMessagesRead(
        conversationId: String,
        messages: List<ChatMessage>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val unread = messages.filter { it.senderId != uid && !it.readByUids.contains(uid) }.takeLast(20)
        return try {
            val batch = db.batch()
            unread.forEach { msg ->
                val ref = db.collection("conversations").document(conversationId)
                    .collection("messages").document(msg.id)
                batch.update(
                    ref,
                    mapOf(
                        "deliveredToUids" to FieldValue.arrayUnion(uid),
                        "readByUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val convRef = db.collection("conversations").document(conversationId)
            batch.update(
                convRef,
                mapOf(
                    "readBy.$uid" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    // ---- Enhanced Group Management ----

    suspend fun updateGroupDetails(
        conversationId: String,
        name: String,
        description: String?,
        qrJoinEnabled: Boolean
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Group name is required"))
        return try {
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "name" to cleanName,
                    "description" to description?.trim()?.take(240),
                    "qrJoinEnabled" to qrJoinEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun updateGroupMembersAndAdmins(
        conversationId: String,
        memberUids: List<String>,
        adminUids: List<String>
    ): Result<Unit> = try {
        db.collection("conversations").document(conversationId).update(
            mapOf(
                "memberUids" to memberUids.distinct().take(50),
                "adminUids" to adminUids.distinct().take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
        Result.failure(e)
    }

    suspend fun joinGroupByQr(groupId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("conversations").document(groupId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$groupId")
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(conversationId: String): Result<Unit> = try {
        db.collection("conversations").document(conversationId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "conversations/$conversationId")
        Result.failure(e)
    }

    // ---- Calls Signaling & History ----

    fun observeCalls(): Flow<List<CallRecord>> = flow {
        val uid = requireUserId()
        val path = "calls"
        emitAll(
            db.collection("calls")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CallRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .guardListener(uid, OperationType.LIST, path)
        )
    }

    suspend fun startCall(
        receiverId: String,
        callType: CallType,
        conversationId: String? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (receiverId == uid) return Result.failure(IllegalArgumentException("Cannot call yourself"))
        return try {
            val docRef = db.collection("calls").document()
            val payload = mapOf(
                "callerId" to uid,
                "receiverId" to receiverId,
                "participantUids" to listOf(uid, receiverId),
                "conversationId" to conversationId,
                "callType" to callType.wireValue,
                "status" to CallStatus.RINGING.wireValue,
                "durationSec" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "calls")
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(
        callId: String,
        status: CallStatus,
        durationSec: Long? = null
    ): Result<Unit> = try {
        val updates = mutableMapOf<String, Any>(
            "status" to status.wireValue,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (status == CallStatus.CONNECTED) {
            updates["startedAt"] = FieldValue.serverTimestamp()
        }
        if (status == CallStatus.ENDED || status == CallStatus.DECLINED || status == CallStatus.MISSED) {
            updates["endedAt"] = FieldValue.serverTimestamp()
            if (durationSec != null) updates["durationSec"] = durationSec.coerceIn(0L, 86400L)
        }
        db.collection("calls").document(callId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
        Result.failure(e)
    }
}

