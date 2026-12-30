package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class Gender(val wireValue: String, val label: String) {
    MALE("MALE", "Male"),
    FEMALE("FEMALE", "Female"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromWire(raw: String?): Gender =
            entries.firstOrNull { it.wireValue == raw } ?: OTHER
    }
}

enum class FriendshipStatus(val wireValue: String) {
    PENDING("PENDING"),
    ACCEPTED("ACCEPTED"),
    DECLINED("DECLINED"),
    BLOCKED("BLOCKED");

    companion object {
        fun fromWire(raw: String?): FriendshipStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class ConversationType(val wireValue: String) {
    USER("USER"),
    GROUP("GROUP");

    companion object {
        fun fromWire(raw: String?): ConversationType =
            entries.firstOrNull { it.wireValue == raw } ?: USER
    }
}

enum class MediaType(val wireValue: String) {
    NONE("NONE"),
    IMAGE("IMAGE"),
    VIDEO("VIDEO"),
    AUDIO("AUDIO"),
    DOCUMENT("DOCUMENT");

    companion object {
        fun fromWire(raw: String?): MediaType =
            entries.firstOrNull { it.wireValue == raw } ?: NONE
    }
}

enum class ReactionType(val wireValue: String, val emoji: String) {
    LIKE("LIKE", "\uD83D\uDC4D"),
    LOVE("LOVE", "\u2764\uFE0F"),
    HAHA("HAHA", "\uD83D\uDE02"),
    WOW("WOW", "\uD83D\uDE2E"),
    SAD("SAD", "\uD83D\uDE22"),
    ANGRY("ANGRY", "\uD83D\uDE21");

    companion object {
        fun fromWire(raw: String?): ReactionType? =
            entries.firstOrNull { it.wireValue == raw }
    }
}

enum class PrivacyLevel(val wireValue: String, val label: String) {
    PUBLIC("public", "Public"),
    FRIENDS("friends", "Friends"),
    PRIVATE("private", "Only me");

    companion object {
        fun fromWire(raw: String?): PrivacyLevel =
            entries.firstOrNull { it.wireValue == raw } ?: PUBLIC
    }
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val bio: String? = null,
    val statusMessage: String? = null,
    val profilePictureUrl: String? = null,
    val coverImgUrl: String? = null,
    val gender: String? = null,
    val dateOfBirth: String? = null,
    val searchName: String = "",
    val isOnline: Boolean = false,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val phoneNumber: String? = null,
    val blockStrangers: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = FriendshipStatus.PENDING.wireValue,
    val introduce: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUserId(currentUid: String): String =
        if (senderId == currentUid) receiverId else senderId
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val type: String = ConversationType.USER.wireValue,
    val name: String? = null,
    val description: String? = null,
    val avatarUrl: String? = null,
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val typingUids: List<String> = emptyList(),
    val readBy: Map<String, Long>? = null,
    val qrJoinEnabled: Boolean = false,
    val lastMessageText: String? = null,
    val lastMessageSenderId: String? = null,
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String? = null,
    val mediaType: String = MediaType.NONE.wireValue,
    val mediaLabel: String? = null,
    val recalled: Boolean = false,
    val reactions: Map<String, String>? = null,
    val deliveredToUids: List<String> = emptyList(),
    val readByUids: List<String> = emptyList(),
    val replyToId: String? = null,
    val replyToText: String? = null,
    val forwarded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String? = null,
    val content: String = "",
    val privacyLevel: String = PrivacyLevel.PUBLIC.wireValue,
    val likeCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val commentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postPrivacyLevel: String = PrivacyLevel.PUBLIC.wireValue,
    val postAuthorId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarUrl: String? = null,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class CallType(val wireValue: String) {
    AUDIO("AUDIO"),
    VIDEO("VIDEO");

    companion object {
        fun fromWire(raw: String?): CallType =
            entries.firstOrNull { it.wireValue == raw } ?: AUDIO
    }
}

enum class CallStatus(val wireValue: String) {
    RINGING("RINGING"),
    CONNECTED("CONNECTED"),
    DECLINED("DECLINED"),
    MISSED("MISSED"),
    ENDED("ENDED");

    companion object {
        fun fromWire(raw: String?): CallStatus =
            entries.firstOrNull { it.wireValue == raw } ?: ENDED
    }
}

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val receiverId: String = "",
    val participantUids: List<String> = emptyList(),
    val conversationId: String? = null,
    val callType: String = CallType.AUDIO.wireValue,
    val status: String = CallStatus.RINGING.wireValue,
    val durationSec: Long = 0L,
    @ServerTimestamp val startedAt: Timestamp? = null,
    @ServerTimestamp val endedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherUserId(currentUid: String): String =
        if (callerId == currentUid) receiverId else callerId
}

