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
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.ConversationType
import com.example.data.model.FriendshipStatus
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingCenter
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.theme.ZolaraErrorRed
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel
import java.util.Locale

@Composable
fun ContactsTab(
    vm: ZolaraViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFriendRequests: () -> Unit,
    onOpenCreateGroup: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    val friendshipsState by vm.friendshipsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()

    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }

    val friendships = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val pendingIncomingCount = remember(friendships, vm.currentUserId) {
        friendships.count {
            it.status == FriendshipStatus.PENDING.wireValue && it.receiverId == vm.currentUserId
        }
    }
    val acceptedFriends = remember(friendships, profilesById, vm.currentUserId) {
        friendships
            .filter { it.status == FriendshipStatus.ACCEPTED.wireValue }
            .mapNotNull { fs -> profilesById[fs.otherUserId(vm.currentUserId)] }
            .sortedBy { it.fullName.lowercase(Locale.getDefault()) }
    }
    val groupedFriends = remember(acceptedFriends) {
        acceptedFriends.groupBy { profile ->
            profile.fullName.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
        }
    }
    val groups = remember(conversationsState) {
        (conversationsState as? UiState.Success)?.data
            ?.filter { it.type == ConversationType.GROUP.wireValue }
            .orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.contacts_title),
            actions = {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("contacts_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.contacts_search_people),
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenCreateGroup,
                    modifier = Modifier.testTag("contacts_create_group_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GroupAdd,
                        contentDescription = stringResource(R.string.create_group_title),
                        tint = Color.White
                    )
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text(stringResource(R.string.contacts_friends_tab, acceptedFriends.size)) },
                modifier = Modifier.testTag("contacts_tab_friends")
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text(stringResource(R.string.contacts_groups_tab, groups.size)) },
                modifier = Modifier.testTag("contacts_tab_groups")
            )
        }

        if (selectedSubTab == 0) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFriendRequests)
                    .testTag("contacts_friend_requests_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZolaraPrimary100),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = stringResource(R.string.contacts_friend_requests),
                            tint = ZolaraPrimaryDark
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.contacts_friend_requests),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (pendingIncomingCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ZolaraErrorRed)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = pendingIncomingCount.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (friendshipsState) {
                UiState.Loading -> LoadingCenter(stringResource(R.string.loading_default))
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Rounded.PeopleOutline,
                    title = stringResource(R.string.contacts_friends_empty_title),
                    subtitle = (friendshipsState as UiState.Error).message
                )
                is UiState.Success -> {
                    if (acceptedFriends.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.PeopleOutline,
                            title = stringResource(R.string.contacts_friends_empty_title),
                            subtitle = stringResource(R.string.contacts_friends_empty_subtitle),
                            actionLabel = stringResource(R.string.contacts_search_people),
                            onAction = onOpenSearch
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            groupedFriends.forEach { (letter, people) ->
                                item(key = "header_$letter") {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ZolaraPrimaryDark,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.background)
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                                items(people, key = { it.userId }) { friend ->
                                    FriendRow(
                                        profile = friend,
                                        onClick = { onOpenUserProfile(friend.userId) },
                                        onMessageClick = {
                                            vm.openDirectChat(friend.userId) { convId ->
                                                onOpenChat(convId)
                                            }
                                        }
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 74.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCreateGroup)
                    .testTag("contacts_new_group_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZolaraPrimary100),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = stringResource(R.string.contacts_new_group),
                            tint = ZolaraPrimaryDark
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.contacts_new_group),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (groups.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Groups,
                    title = stringResource(R.string.contacts_groups_empty_title),
                    subtitle = stringResource(R.string.contacts_groups_empty_subtitle),
                    actionLabel = stringResource(R.string.create_group_title),
                    onAction = onOpenCreateGroup
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(groups, key = { it.id }) { group ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(group.id) }
                                .testTag("group_row_${group.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    name = group.name ?: "Group",
                                    imageUrl = group.avatarUrl,
                                    size = 46.dp,
                                    isGroup = true
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.name?.ifBlank { "Group chat" } ?: "Group chat",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.messages_members_count, group.memberUids.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 74.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendRow(
    profile: PublicProfile,
    onClick: () -> Unit,
    onMessageClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("friend_row_${profile.userId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = profile.fullName,
                imageUrl = profile.profilePictureUrl,
                size = 46.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                profile.statusMessage?.takeIf { it.isNotBlank() }?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onMessageClick,
                modifier = Modifier.testTag("friend_message_${profile.userId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = "Message ${profile.fullName}",
                    tint = ZolaraPrimaryDark
                )
            }
        }
    }
}
