package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiMessage
import com.example.data.model.CallRecord
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.Friendship
import com.example.data.model.MediaType
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PrivacyLevel
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.model.UserPrivate
import com.example.data.repository.ZolaraAiRepository
import com.example.data.repository.ZolaraRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiSendState {
    data object Idle : AiSendState
    data object Loading : AiSendState
    data class Streaming(val partialText: String) : AiSendState
    data class Error(val message: String) : AiSendState
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ZolaraViewModel(
    val currentUserId: String,
    private val repository: ZolaraRepository,
    private val aiRepository: ZolaraAiRepository
) : ViewModel() {

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(root.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles().toUiState("Unable to load profiles")

    val privateUserState: StateFlow<UiState<UserPrivate?>> =
        repository.observePrivateUser().toUiState("Unable to load account settings")

    val friendshipsState: StateFlow<UiState<List<Friendship>>> =
        repository.observeFriendships().toUiState("Unable to load friendships")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations().toUiState("Unable to load conversations")

    val feedPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeFeedPosts().toUiState("Unable to load newsfeed")

    val myPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeMyPosts().toUiState("Unable to load your posts")

    val aiMessagesState: StateFlow<UiState<List<AiMessage>>> =
        repository.observeAiMessages().toUiState("Unable to load AI chat history")

    val callsState: StateFlow<UiState<List<CallRecord>>> =
        repository.observeCalls().toUiState("Unable to load calls")

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId)
        }.toUiState("Unable to load messages")

    private val _activePost = MutableStateFlow<Post?>(null)
    val activeCommentsState: StateFlow<UiState<List<PostComment>>> =
        _activePost.flatMapLatest { post ->
            if (post == null) flowOf(emptyList())
            else repository.observeComments(post)
        }.toUiState("Unable to load comments")

    private val _aiSendState = MutableStateFlow<AiSendState>(AiSendState.Idle)
    val aiSendState: StateFlow<AiSendState> = _aiSendState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { e ->
                _toast.tryEmit(e.message ?: "Failed to sync profile")
            }
        }
    }

    fun setActiveConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun setActivePostForComments(post: Post?) {
        _activePost.value = post
    }

    fun currentProfile(): PublicProfile? =
        (profilesState.value as? UiState.Success)?.data?.firstOrNull { it.userId == currentUserId }

    fun profileFor(uid: String): PublicProfile? =
        (profilesState.value as? UiState.Success)?.data?.firstOrNull { it.userId == uid }

    fun updateProfile(
        fullName: String,
        bio: String,
        statusMessage: String,
        gender: String,
        dateOfBirth: String,
        phoneNumber: String,
        blockStrangers: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                fullName, bio, statusMessage, gender, dateOfBirth, phoneNumber, blockStrangers
            ).onSuccess {
                _toast.tryEmit("Profile updated")
                onDone()
            }.onFailure {
                _toast.tryEmit(it.message ?: "Failed to update profile")
            }
        }
    }

    fun sendFriendRequest(targetUid: String, intro: String = "Hi! Let's connect on Zolara.") {
        viewModelScope.launch {
            repository.sendFriendRequest(targetUid, intro)
                .onSuccess { _toast.tryEmit("Friend request sent") }
                .onFailure { _toast.tryEmit(it.message ?: "Could not send request") }
        }
    }

    fun respondFriendRequest(friendshipId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondFriendRequest(friendshipId, accept)
                .onSuccess { _toast.tryEmit(if (accept) "Friend request accepted" else "Request declined") }
                .onFailure { _toast.tryEmit(it.message ?: "Action failed") }
        }
    }

    fun removeFriendship(friendshipId: String) {
        viewModelScope.launch {
            repository.removeFriendship(friendshipId)
                .onSuccess { _toast.tryEmit("Removed") }
                .onFailure { _toast.tryEmit(it.message ?: "Action failed") }
        }
    }

    fun openDirectChat(otherUid: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.openOrCreateDirectConversation(otherUid)
                .onSuccess { convId -> onReady(convId) }
                .onFailure { _toast.tryEmit(it.message ?: "Could not open chat") }
        }
    }

    fun createGroup(
        name: String,
        memberIds: List<String>,
        description: String? = null,
        qrJoinEnabled: Boolean = true,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.createGroupConversation(name, memberIds, description, qrJoinEnabled)
                .onSuccess { convId ->
                    _toast.tryEmit("Group created")
                    onReady(convId)
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not create group") }
        }
    }

    fun updateGroupDetails(
        conversationId: String,
        name: String,
        description: String?,
        qrJoinEnabled: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateGroupDetails(conversationId, name, description, qrJoinEnabled)
                .onSuccess {
                    _toast.tryEmit("Group updated")
                    onDone()
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not update group") }
        }
    }

    fun updateGroupMembersAndAdmins(
        conversationId: String,
        memberUids: List<String>,
        adminUids: List<String>
    ) {
        viewModelScope.launch {
            repository.updateGroupMembersAndAdmins(conversationId, memberUids, adminUids)
                .onSuccess { _toast.tryEmit("Members updated") }
                .onFailure { _toast.tryEmit(it.message ?: "Could not update members") }
        }
    }

    fun joinGroupByQr(groupId: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            repository.joinGroupByQr(groupId)
                .onSuccess {
                    _toast.tryEmit("Joined group")
                    onDone(groupId)
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not join group") }
        }
    }

    fun deleteGroup(conversationId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteGroup(conversationId)
                .onSuccess {
                    _toast.tryEmit("Group deleted")
                    onDone()
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not delete group") }
        }
    }

    fun setOnlineStatus(online: Boolean) {
        viewModelScope.launch {
            repository.setOnlineStatus(online)
        }
    }

    fun setTyping(conversationId: String, isTyping: Boolean) {
        viewModelScope.launch {
            repository.setTyping(conversationId, isTyping)
        }
    }

    fun markMessagesRead(conversationId: String, messages: List<ChatMessage>) {
        viewModelScope.launch {
            repository.markConversationMessagesRead(conversationId, messages)
        }
    }

    fun startCall(
        receiverId: String,
        callType: CallType,
        conversationId: String? = null,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.startCall(receiverId, callType, conversationId)
                .onSuccess { callId -> onReady(callId) }
                .onFailure { _toast.tryEmit(it.message ?: "Could not start call") }
        }
    }

    fun updateCallStatus(callId: String, status: CallStatus, durationSec: Long? = null) {
        viewModelScope.launch {
            repository.updateCallStatus(callId, status, durationSec)
        }
    }

    fun leaveGroup(conversation: Conversation, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.leaveGroup(conversation)
                .onSuccess {
                    _toast.tryEmit("Left group")
                    onDone()
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not leave group") }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        text: String,
        mediaType: MediaType = MediaType.NONE,
        mediaLabel: String? = null,
        replyToId: String? = null,
        replyToText: String? = null,
        forwarded: Boolean = false
    ) {
        viewModelScope.launch {
            repository.sendMessage(
                conversationId = conversation.id,
                memberUids = conversation.memberUids,
                text = text,
                mediaType = mediaType,
                mediaLabel = mediaLabel,
                replyToId = replyToId,
                replyToText = replyToText,
                forwarded = forwarded
            ).onFailure {
                _toast.tryEmit(it.message ?: "Failed to send message")
            }
        }
    }

    fun toggleReaction(conversationId: String, message: ChatMessage, reactionWire: String) {
        viewModelScope.launch {
            repository.toggleMessageReaction(conversationId, message, reactionWire)
                .onFailure { _toast.tryEmit(it.message ?: "Could not react") }
        }
    }

    fun recallMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.recallMessage(conversationId, messageId)
                .onSuccess { _toast.tryEmit("Message recalled") }
                .onFailure { _toast.tryEmit(it.message ?: "Could not recall message") }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(conversationId, messageId)
                .onFailure { _toast.tryEmit(it.message ?: "Could not delete message") }
        }
    }

    fun createPost(content: String, privacy: PrivacyLevel, onDone: () -> Unit) {
        val me = currentProfile()
        viewModelScope.launch {
            repository.createPost(
                content = content,
                privacy = privacy,
                authorName = me?.fullName ?: "Zolara User",
                authorAvatarUrl = me?.profilePictureUrl
            ).onSuccess {
                _toast.tryEmit("Post published")
                onDone()
            }.onFailure {
                _toast.tryEmit(it.message ?: "Could not publish post")
            }
        }
    }

    fun updatePost(postId: String, content: String, privacy: PrivacyLevel, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.updatePost(postId, content, privacy)
                .onSuccess {
                    _toast.tryEmit("Post updated")
                    onDone()
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not update post") }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _toast.tryEmit("Post deleted") }
                .onFailure { _toast.tryEmit(it.message ?: "Could not delete post") }
        }
    }

    fun toggleLike(post: Post) {
        viewModelScope.launch {
            repository.toggleLikePost(post)
                .onFailure { _toast.tryEmit(it.message ?: "Could not update like") }
        }
    }

    fun addComment(post: Post, content: String) {
        val me = currentProfile()
        viewModelScope.launch {
            repository.addComment(
                post = post,
                content = content,
                authorName = me?.fullName ?: "Zolara User",
                authorAvatarUrl = me?.profilePictureUrl
            ).onFailure {
                _toast.tryEmit(it.message ?: "Could not add comment")
            }
        }
    }

    fun sendAiPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        if (_aiSendState.value is AiSendState.Loading || _aiSendState.value is AiSendState.Streaming) return

        val historySnapshot = (aiMessagesState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _aiSendState.value = AiSendState.Loading
            repository.saveAiMessage("user", clean)
            try {
                val reply = aiRepository.streamReply(
                    history = historySnapshot,
                    userPrompt = clean,
                    onChunk = { accumulated ->
                        _aiSendState.value = AiSendState.Streaming(accumulated)
                    }
                )
                if (reply.isNotBlank()) {
                    repository.saveAiMessage("model", reply)
                    _aiSendState.value = AiSendState.Idle
                } else {
                    _aiSendState.value = AiSendState.Error("Zolara Assistant returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("ZolaraViewModel", "AI generation timed out", e)
                _aiSendState.value = AiSendState.Error("Response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ZolaraViewModel", "AI generation failed", e)
                _aiSendState.value = AiSendState.Error(
                    e.localizedMessage ?: "Unable to reach Zolara Assistant right now."
                )
            }
        }
    }

    fun dismissAiError() {
        if (_aiSendState.value is AiSendState.Error) {
            _aiSendState.value = AiSendState.Idle
        }
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            repository.clearAiMessages()
                .onSuccess {
                    _aiSendState.value = AiSendState.Idle
                    _toast.tryEmit("Chat cleared")
                }
                .onFailure { _toast.tryEmit(it.message ?: "Could not clear chat") }
        }
    }
}
