package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Conversation
import com.example.data.model.ConversationType
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingCenter
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.components.relativeTimeText
import com.example.ui.theme.ZolaraPrimary
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel
import java.util.Locale

@Composable
fun MessagesTab(
    vm: ZolaraViewModel,
    onOpenChat: (String) -> Unit,
    onOpenAiAssistant: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenCalls: () -> Unit
) {
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    var showPlusMenu by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.messages_title),
            actions = {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("messages_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_search),
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenQrScanner,
                    modifier = Modifier.testTag("messages_qr_scan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = stringResource(R.string.qr_scan_title),
                        tint = Color.White
                    )
                }
                Box {
                    IconButton(
                        onClick = { showPlusMenu = true },
                        modifier = Modifier.testTag("messages_plus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add),
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showPlusMenu,
                        onDismissRequest = { showPlusMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.messages_menu_add_friend)) },
                            leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                            onClick = { showPlusMenu = false; onOpenSearch() },
                            modifier = Modifier.testTag("menu_add_friend")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.messages_menu_create_group)) },
                            leadingIcon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                            onClick = { showPlusMenu = false; onOpenCreateGroup() },
                            modifier = Modifier.testTag("menu_create_group")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.messages_menu_calls)) },
                            leadingIcon = { Icon(Icons.Rounded.Call, contentDescription = null) },
                            onClick = { showPlusMenu = false; onOpenCalls() },
                            modifier = Modifier.testTag("menu_calls_history")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.messages_menu_scan_qr)) },
                            leadingIcon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) },
                            onClick = { showPlusMenu = false; onOpenQrScanner() },
                            modifier = Modifier.testTag("menu_scan_qr")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.messages_menu_my_qr)) },
                            leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
                            onClick = { showPlusMenu = false; onOpenQr() },
                            modifier = Modifier.testTag("menu_my_qr")
                        )
                    }
                }
            }
        )

        if (searchOpen) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.messages_search_placeholder)) },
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
                        .testTag("messages_filter_input")
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenAiAssistant(null) }
                .testTag("pinned_ai_chat_row")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(ZolaraPrimary100),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.pinned_ai_title),
                        tint = ZolaraPrimaryDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.pinned_ai_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(color = ZolaraPrimary100, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = stringResource(R.string.ai_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = ZolaraPrimaryDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.pinned_ai_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (val state = conversationsState) {
            UiState.Loading -> LoadingCenter(stringResource(R.string.messages_loading))
            is UiState.Error -> EmptyStateView(
                icon = Icons.Rounded.ChatBubbleOutline,
                title = stringResource(R.string.messages_load_error),
                subtitle = state.message
            )
            is UiState.Success -> {
                val filtered = remember(state.data, searchQuery, profilesById, vm.currentUserId) {
                    val q = searchQuery.trim().lowercase(Locale.getDefault())
                    if (q.isEmpty()) state.data
                    else state.data.filter { conv ->
                        val isGroup = conv.type == ConversationType.GROUP.wireValue
                        val title = if (isGroup) conv.name.orEmpty()
                        else {
                            val other = conv.memberUids.firstOrNull { it != vm.currentUserId }
                            profilesById[other]?.fullName.orEmpty()
                        }
                        title.lowercase(Locale.getDefault()).contains(q) ||
                            conv.lastMessageText.orEmpty().lowercase(Locale.getDefault()).contains(q)
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = stringResource(R.string.messages_empty_title),
                        subtitle = stringResource(R.string.messages_empty_subtitle),
                        actionLabel = stringResource(R.string.messages_find_friends),
                        onAction = onOpenSearch
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(filtered, key = { it.id }) { conversation ->
                            ConversationRow(
                                conversation = conversation,
                                currentUid = vm.currentUserId,
                                profilesById = profilesById,
                                onClick = { onOpenChat(conversation.id) }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationRow(
    conversation: Conversation,
    currentUid: String,
    profilesById: Map<String, PublicProfile>,
    onClick: () -> Unit
) {
    val isGroup = conversation.type == ConversationType.GROUP.wireValue
    val otherUid = if (!isGroup) {
        conversation.memberUids.firstOrNull { it != currentUid } ?: currentUid
    } else null
    val otherProfile = otherUid?.let { profilesById[it] }
    val othersTyping = conversation.typingUids.any { it != currentUid }
    val lastMsgMs = conversation.lastMessageAt?.toDate()?.time ?: 0L
    val myReadMs = conversation.readBy?.get(currentUid) ?: 0L
    val hasUnread = conversation.lastMessageSenderId != null &&
        conversation.lastMessageSenderId != currentUid &&
        lastMsgMs > myReadMs

    val displayName = when {
        isGroup -> conversation.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.messages_title)
        else -> otherProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Digital Chat"
    }
    val avatarUrl = if (isGroup) conversation.avatarUrl else otherProfile?.profilePictureUrl
    val preview = when {
        othersTyping -> stringResource(R.string.chat_typing_single)
        !conversation.lastMessageText.isNullOrBlank() -> {
            val prefix = if (conversation.lastMessageSenderId == currentUid) stringResource(R.string.messages_you_prefix) else ""
            "$prefix${conversation.lastMessageText}"
        }
        isGroup -> stringResource(R.string.messages_members_count, conversation.memberUids.size)
        else -> stringResource(R.string.messages_say_hello)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("conversation_row_${conversation.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = displayName,
                imageUrl = avatarUrl,
                size = 50.dp,
                showOnlineDot = !isGroup && otherProfile?.isOnline == true,
                isGroup = isGroup
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = relativeTimeText(conversation.lastMessageAt ?: conversation.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUnread) ZolaraPrimaryDark else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            othersTyping -> ZolaraPrimaryDark
                            hasUnread -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (hasUnread || othersTyping) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (hasUnread) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(ZolaraPrimary)
                        )
                    }
                }
            }
        }
    }
}
