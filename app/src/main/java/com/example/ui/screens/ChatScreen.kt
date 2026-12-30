package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ConversationType
import com.example.data.model.MediaType
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.LoadingCenter
import com.example.ui.components.ReactionBadgeRow
import com.example.ui.components.ReactionPickerBar
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.components.messageClockText
import com.example.ui.theme.ZolaraBubbleMe
import com.example.ui.theme.ZolaraOnlineGreen
import com.example.ui.theme.ZolaraPrimary
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    vm: ZolaraViewModel,
    conversationId: String,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenGroupInfo: (String) -> Unit,
    onStartCall: (String) -> Unit
) {
    val context = LocalContext.current
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val messagesState by vm.activeMessagesState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val conversation = remember(conversations, conversationId) {
        conversations.firstOrNull { it.id == conversationId }
    }
    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }

    val isGroup = conversation?.type == ConversationType.GROUP.wireValue
    val otherUid = if (conversation != null && !isGroup) {
        conversation.memberUids.firstOrNull { it != vm.currentUserId }
    } else null
    val otherProfile = otherUid?.let { profilesById[it] }
    val othersTyping = conversation?.typingUids?.any { it != vm.currentUserId } == true

    val headerTitle = when {
        isGroup -> conversation?.name?.ifBlank { stringResource(R.string.messages_title) } ?: stringResource(R.string.messages_title)
        else -> otherProfile?.fullName ?: stringResource(R.string.messages_title)
    }
    val headerSubtitle = when {
        othersTyping -> stringResource(R.string.chat_typing_single)
        isGroup -> stringResource(R.string.messages_members_count, conversation?.memberUids?.size ?: 0)
        otherProfile?.isOnline == true -> stringResource(R.string.chat_online)
        else -> otherProfile?.statusMessage?.takeIf { it.isNotBlank() } ?: stringResource(R.string.chat_offline)
    }

    var inputText by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardingMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val conv = conversation ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val mediaType = if (mime.startsWith("video/")) MediaType.VIDEO else MediaType.IMAGE
            val fallback = if (mediaType == MediaType.VIDEO) "Video" else "Photo"
            val label = queryDisplayName(context, uri) ?: fallback
            vm.sendMessage(
                conversation = conv,
                text = if (mediaType == MediaType.VIDEO) context.getString(R.string.chat_shared_video)
                else context.getString(R.string.chat_shared_photo),
                mediaType = mediaType,
                mediaLabel = label
            )
        }
    }

    DisposableEffect(conversationId) {
        vm.setActiveConversation(conversationId)
        onDispose {
            vm.setTyping(conversationId, false)
            vm.setActiveConversation(null)
        }
    }

    // Debounced typing indicator
    LaunchedEffect(inputText) {
        if (inputText.isNotBlank()) {
            vm.setTyping(conversationId, true)
            delay(2500L)
            vm.setTyping(conversationId, false)
        } else {
            vm.setTyping(conversationId, false)
        }
    }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(allMessages.size) {
        if (allMessages.isNotEmpty()) {
            vm.markMessagesRead(conversationId, allMessages)
            if (searchQuery.isBlank()) {
                listState.animateScrollToItem(allMessages.size - 1)
            }
        }
    }

    val displayedMessages = remember(allMessages, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) allMessages
        else allMessages.filter {
            it.text.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                it.mediaLabel.orEmpty().lowercase(Locale.getDefault()).contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        ZolaraGradientHeader(
            title = headerTitle,
            subtitle = headerSubtitle,
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("chat_search_toggle_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search), tint = Color.White)
                }
                if (!isGroup && otherUid != null) {
                    IconButton(
                        onClick = {
                            vm.startCall(otherUid, CallType.AUDIO, conversationId, onStartCall)
                        },
                        modifier = Modifier.testTag("chat_audio_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.chat_audio_call), tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            vm.startCall(otherUid, CallType.VIDEO, conversationId, onStartCall)
                        },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.chat_video_call), tint = Color.White)
                    }
                } else if (isGroup) {
                    IconButton(
                        onClick = { onOpenGroupInfo(conversationId) },
                        modifier = Modifier.testTag("chat_group_info_button")
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.chat_group_info), tint = Color.White)
                    }
                }
            }
        )

        if (searchOpen) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.chat_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = {
                            searchQuery = ""
                            searchOpen = false
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("chat_search_input")
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (val state = messagesState) {
                UiState.Loading -> LoadingCenter(stringResource(R.string.messages_loading))
                is UiState.Error -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (displayedMessages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotBlank()) stringResource(R.string.chat_no_search_matches)
                                else stringResource(R.string.chat_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(displayedMessages, key = { it.id }) { msg ->
                                MessageBubble(
                                    message = msg,
                                    isMine = msg.senderId == vm.currentUserId,
                                    currentUid = vm.currentUserId,
                                    isGroup = isGroup,
                                    senderProfile = profilesById[msg.senderId],
                                    onLongPressOrClick = {
                                        if (!msg.recalled) selectedMessage = msg
                                    },
                                    onReactionBadgeClick = {
                                        if (!msg.recalled) selectedMessage = msg
                                    },
                                    onAvatarClick = {
                                        if (msg.senderId != vm.currentUserId) {
                                            onOpenUserProfile(msg.senderId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        replyTarget?.let { target ->
            Surface(color = ZolaraPrimary100, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = null,
                        tint = ZolaraPrimaryDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = target.text?.ifBlank { target.mediaLabel ?: "" }.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = ZolaraPrimaryDark,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { replyTarget = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel), tint = ZolaraPrimaryDark)
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier.testTag("chat_attach_media_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = stringResource(R.string.chat_attach_media),
                        tint = ZolaraPrimaryDark
                    )
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { if (it.length <= 2000) inputText = it },
                    placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(Modifier.width(6.dp))
                val canSend = inputText.trim().isNotEmpty() && conversation != null
                IconButton(
                    onClick = {
                        val conv = conversation ?: return@IconButton
                        val trimmed = inputText.trim()
                        if (trimmed.isNotEmpty()) {
                            vm.sendMessage(
                                conversation = conv,
                                text = trimmed,
                                replyToId = replyTarget?.id,
                                replyToText = replyTarget?.text?.take(120)
                            )
                            inputText = ""
                            replyTarget = null
                            vm.setTyping(conversationId, false)
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (canSend) ZolaraPrimary else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.action_send),
                        tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    selectedMessage?.let { msg ->
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ReactionPickerBar(
                    selectedWire = msg.reactions?.get(vm.currentUserId),
                    onSelect = { reaction ->
                        vm.toggleReaction(conversationId, msg, reaction.wireValue)
                        selectedMessage = null
                    },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.chat_reply)) },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    modifier = Modifier.clickable {
                        replyTarget = msg
                        selectedMessage = null
                    }
                )
                ListItem(
                    headlineContent = { Text(stringResource(R.string.chat_forward)) },
                    leadingContent = { Icon(Icons.AutoMirrored.Rounded.Forward, contentDescription = null) },
                    modifier = Modifier.clickable {
                        forwardingMessage = msg
                        selectedMessage = null
                    }
                )
                if (msg.senderId == vm.currentUserId) {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.chat_recall)) },
                        leadingContent = { Icon(Icons.Rounded.Undo, contentDescription = null) },
                        modifier = Modifier.clickable {
                            vm.recallMessage(conversationId, msg.id)
                            selectedMessage = null
                        }
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                        leadingContent = {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        modifier = Modifier.clickable {
                            vm.deleteMessage(conversationId, msg.id)
                            selectedMessage = null
                        }
                    )
                }
            }
        }
    }

    forwardingMessage?.let { msg ->
        val targets = conversations.filter { it.id != conversationId }
        AlertDialog(
            onDismissRequest = { forwardingMessage = null },
            title = { Text(stringResource(R.string.chat_forward_title)) },
            text = {
                if (targets.isEmpty()) {
                    Text(stringResource(R.string.chat_forward_empty))
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(targets, key = { it.id }) { target ->
                            val label = if (target.type == ConversationType.GROUP.wireValue) {
                                target.name ?: "Group"
                            } else {
                                val other = target.memberUids.firstOrNull { it != vm.currentUserId }
                                profilesById[other]?.fullName ?: "Chat"
                            }
                            ListItem(
                                headlineContent = { Text(label) },
                                modifier = Modifier.clickable {
                                    vm.sendMessage(
                                        conversation = target,
                                        text = msg.text.orEmpty(),
                                        mediaType = MediaType.fromWire(msg.mediaType),
                                        mediaLabel = msg.mediaLabel,
                                        forwarded = true
                                    )
                                    forwardingMessage = null
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardingMessage = null }) { Text(stringResource(R.string.action_close)) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    currentUid: String,
    isGroup: Boolean,
    senderProfile: PublicProfile?,
    onLongPressOrClick: () -> Unit,
    onReactionBadgeClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val bubbleColor = when {
        message.recalled -> MaterialTheme.colorScheme.surfaceVariant
        isMine -> ZolaraBubbleMe
        else -> MaterialTheme.colorScheme.surface
    }
    val textColor = when {
        message.recalled -> MaterialTheme.colorScheme.onSurfaceVariant
        isMine -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }
    val mediaType = MediaType.fromWire(message.mediaType)
    val othersRead = message.readByUids.any { it != currentUid }
    val othersDelivered = message.deliveredToUids.any { it != currentUid }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine && isGroup) {
            Box(modifier = Modifier.clickable(onClick = onAvatarClick)) {
                UserAvatar(
                    name = senderProfile?.fullName ?: "D",
                    imageUrl = senderProfile?.profilePictureUrl,
                    size = 30.dp
                )
            }
            Spacer(Modifier.width(6.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 285.dp)
        ) {
            if (!isMine && isGroup) {
                Text(
                    text = senderProfile?.fullName ?: "Member",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isMine) 18.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 18.dp
                ),
                color = bubbleColor,
                tonalElevation = if (isMine) 0.dp else 1.dp,
                modifier = Modifier
                    .combinedClickable(
                        onClick = onLongPressOrClick,
                        onLongClick = onLongPressOrClick
                    )
                    .testTag("message_bubble_${message.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (message.forwarded && !message.recalled) {
                        Text(
                            text = stringResource(R.string.chat_forwarded),
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = textColor.copy(alpha = 0.78f)
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    if (!message.replyToText.isNullOrBlank() && !message.recalled) {
                        Surface(
                            color = if (isMine) Color.White.copy(alpha = 0.16f) else ZolaraPrimary100,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = message.replyToText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) Color.White else ZolaraPrimaryDark,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (!message.recalled && mediaType != MediaType.NONE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (mediaType == MediaType.VIDEO) Icons.Rounded.Videocam else Icons.Rounded.Image,
                                contentDescription = mediaType.name,
                                tint = textColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = message.mediaLabel ?: mediaType.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = if (message.recalled) stringResource(R.string.chat_recalled) else message.text.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = if (message.recalled) FontStyle.Italic else FontStyle.Normal,
                        color = textColor
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = messageClockText(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.72f)
                        )
                        if (isMine && !message.recalled) {
                            Icon(
                                imageVector = if (othersRead || othersDelivered) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                contentDescription = when {
                                    othersRead -> stringResource(R.string.chat_status_read)
                                    othersDelivered -> stringResource(R.string.chat_status_delivered)
                                    else -> stringResource(R.string.chat_status_sent)
                                },
                                tint = if (othersRead) ZolaraOnlineGreen else Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            if (!message.recalled && !message.reactions.isNullOrEmpty()) {
                ReactionBadgeRow(
                    reactions = message.reactions,
                    onClick = onReactionBadgeClick,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()
