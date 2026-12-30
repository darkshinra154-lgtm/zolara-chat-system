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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.CallType
import com.example.data.model.FriendshipStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingCenter
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel
import java.util.Locale

@Composable
fun SearchUsersScreen(
    vm: ZolaraViewModel,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val friendshipsState by vm.friendshipsState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
        .filter { it.userId != vm.currentUserId }
    val filtered = remember(profiles, query) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) profiles
        else profiles.filter {
            it.fullName.lowercase(Locale.getDefault()).contains(q) ||
                it.searchName.contains(q) ||
                it.userId.lowercase(Locale.getDefault()).contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(title = stringResource(R.string.search_users_title), onBack = onBack)

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_users_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("search_users_input")
        )

        when (profilesState) {
            UiState.Loading -> LoadingCenter(stringResource(R.string.loading_default))
            is UiState.Error -> EmptyStateView(
                icon = Icons.Rounded.PersonSearch,
                title = stringResource(R.string.search_users_empty_title),
                subtitle = (profilesState as UiState.Error).message
            )
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.PersonSearch,
                        title = stringResource(R.string.search_users_empty_title),
                        subtitle = stringResource(R.string.search_users_empty_subtitle)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(filtered, key = { it.userId }) { user ->
                            val relation = friendships.firstOrNull {
                                it.participantUids.contains(user.userId)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUserProfile(user.userId) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        name = user.fullName,
                                        imageUrl = user.profilePictureUrl,
                                        size = 46.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        user.bio?.takeIf { it.isNotBlank() }?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    when {
                                        relation?.status == FriendshipStatus.ACCEPTED.wireValue -> {
                                            Text(
                                                text = stringResource(R.string.friend_status_friends),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        relation?.status == FriendshipStatus.PENDING.wireValue -> {
                                            Text(
                                                text = stringResource(R.string.friend_status_pending),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        else -> {
                                            OutlinedButton(
                                                onClick = { vm.sendFriendRequest(user.userId) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.testTag("add_friend_${user.userId}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.PersonAdd,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.action_add))
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 74.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendRequestsScreen(
    vm: ZolaraViewModel,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val friendshipsState by vm.friendshipsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()

    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }
    val all = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val incoming = remember(all, vm.currentUserId) {
        all.filter { it.status == FriendshipStatus.PENDING.wireValue && it.receiverId == vm.currentUserId }
    }
    val sent = remember(all, vm.currentUserId) {
        all.filter { it.status == FriendshipStatus.PENDING.wireValue && it.senderId == vm.currentUserId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(title = stringResource(R.string.contacts_friend_requests), onBack = onBack)

        TabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text(stringResource(R.string.friend_requests_received, incoming.size)) }
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text(stringResource(R.string.friend_requests_sent, sent.size)) }
            )
        }

        val itemsList = if (tabIndex == 0) incoming else sent
        if (itemsList.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.PersonAdd,
                title = stringResource(if (tabIndex == 0) R.string.friend_requests_empty_in_title else R.string.friend_requests_empty_out_title),
                subtitle = stringResource(if (tabIndex == 0) R.string.friend_requests_empty_in_sub else R.string.friend_requests_empty_out_sub)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(itemsList, key = { it.id }) { req ->
                    val otherUid = req.otherUserId(vm.currentUserId)
                    val profile = profilesById[otherUid]
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUserProfile(otherUid) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UserAvatar(
                                    name = profile?.fullName ?: "Digital Chat",
                                    imageUrl = profile?.profilePictureUrl,
                                    size = 46.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile?.fullName ?: "Digital Chat",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    req.introduce?.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (tabIndex == 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.respondFriendRequest(req.id, accept = true) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.friend_action_accept))
                                    }
                                    OutlinedButton(
                                        onClick = { vm.respondFriendRequest(req.id, accept = false) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.friend_action_decline))
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = { vm.removeFriendship(req.id) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(stringResource(R.string.friend_action_cancel_request), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateGroupScreen(
    vm: ZolaraViewModel,
    onBack: () -> Unit,
    onGroupCreated: (String) -> Unit
) {
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val friendshipsState by vm.friendshipsState.collectAsStateWithLifecycle()

    var groupName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var qrJoinEnabled by remember { mutableStateOf(true) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }
    val candidates = remember(friendshipsState, profilesById, vm.currentUserId) {
        val friendIds = (friendshipsState as? UiState.Success)?.data
            ?.filter { it.status == FriendshipStatus.ACCEPTED.wireValue }
            ?.map { it.otherUserId(vm.currentUserId) }
            ?.toSet()
            .orEmpty()
        val fromFriends = friendIds.mapNotNull { profilesById[it] }
        if (fromFriends.isNotEmpty()) fromFriends
        else profilesById.values.filter { it.userId != vm.currentUserId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(title = stringResource(R.string.create_group_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = groupName,
                onValueChange = { if (it.length <= 60) groupName = it },
                label = { Text(stringResource(R.string.create_group_name_label)) },
                placeholder = { Text(stringResource(R.string.create_group_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_group_name_input")
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 200) description = it },
                label = { Text(stringResource(R.string.create_group_desc_label)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_group_desc_input")
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.group_info_qr),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = qrJoinEnabled,
                        onCheckedChange = { qrJoinEnabled = it }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.create_group_select_members, selectedIds.size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            if (candidates.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Rounded.Groups,
                        title = stringResource(R.string.create_group_empty_title),
                        subtitle = stringResource(R.string.create_group_empty_sub)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(candidates, key = { it.userId }) { user ->
                        val checked = selectedIds.contains(user.userId)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) ZolaraPrimary100 else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(user.userId)
                                    else selectedIds.add(user.userId)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    name = user.fullName,
                                    imageUrl = user.profilePictureUrl,
                                    size = 42.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = user.fullName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked && !selectedIds.contains(user.userId)) {
                                            selectedIds.add(user.userId)
                                        } else if (!isChecked) {
                                            selectedIds.remove(user.userId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    vm.createGroup(
                        name = groupName.trim(),
                        memberIds = selectedIds.toList(),
                        description = description.trim().ifBlank { null },
                        qrJoinEnabled = qrJoinEnabled,
                        onReady = onGroupCreated
                    )
                },
                enabled = groupName.trim().isNotEmpty(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_group_submit_button")
            ) {
                Text(stringResource(R.string.create_group_title))
            }
        }
    }
}

@Composable
fun UserProfileDetailScreen(
    vm: ZolaraViewModel,
    userId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onStartCall: (String) -> Unit
) {
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val friendshipsState by vm.friendshipsState.collectAsStateWithLifecycle()

    val profile = remember(profilesState, userId) {
        (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == userId }
    }
    val friendship = remember(friendshipsState, userId) {
        (friendshipsState as? UiState.Success)?.data?.firstOrNull {
            it.participantUids.contains(userId)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = profile?.fullName ?: "Digital Chat",
            onBack = onBack
        )

        if (profile == null) {
            LoadingCenter(stringResource(R.string.loading_default))
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                AsyncImage(
                    model = profile.coverImgUrl?.takeIf { it.isNotBlank() } ?: R.drawable.img_profile_cover,
                    contentDescription = profile.fullName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(16.dp))
            UserAvatar(
                name = profile.fullName,
                imageUrl = profile.profilePictureUrl,
                size = 86.dp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = profile.fullName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            profile.statusMessage?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = profile.bio?.takeIf { it.isNotBlank() } ?: stringResource(R.string.chat_offline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(Modifier.height(20.dp))
            if (userId != vm.currentUserId) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { vm.startCall(userId, CallType.AUDIO, onReady = onStartCall) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("user_detail_audio_call_button")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_audio_call))
                    }
                    OutlinedButton(
                        onClick = { vm.startCall(userId, CallType.VIDEO, onReady = onStartCall) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("user_detail_video_call_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_video_call))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { vm.openDirectChat(userId, onOpenChat) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("user_detail_message_button")
                    ) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.friend_action_message))
                    }
                    when (friendship?.status) {
                        FriendshipStatus.ACCEPTED.wireValue -> {
                            OutlinedButton(
                                onClick = { vm.removeFriendship(friendship.id) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.friend_action_unfriend))
                            }
                        }
                        FriendshipStatus.PENDING.wireValue -> {
                            if (friendship.receiverId == vm.currentUserId) {
                                Button(
                                    onClick = { vm.respondFriendRequest(friendship.id, true) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.friend_action_accept))
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { vm.removeFriendship(friendship.id) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.friend_status_pending))
                                }
                            }
                        }
                        else -> {
                            OutlinedButton(
                                onClick = { vm.sendFriendRequest(userId) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.messages_menu_add_friend))
                            }
                        }
                    }
                }
            }
        }
    }
}
