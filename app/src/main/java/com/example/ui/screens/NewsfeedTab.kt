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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Post
import com.example.data.model.PrivacyLevel
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingCenter
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.components.relativeTimeText
import com.example.ui.theme.ZolaraHeartRose
import com.example.ui.theme.ZolaraPrimary
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsfeedTab(
    vm: ZolaraViewModel,
    onOpenUserProfile: (String) -> Unit
) {
    val feedState by vm.feedPostsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val me = remember(profilesState, vm.currentUserId) {
        (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == vm.currentUserId }
    }

    var composerOpen by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var commentsPost by remember { mutableStateOf<Post?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            ZolaraGradientHeader(
                title = stringResource(R.string.newsfeed_title),
                actions = {
                    IconButton(
                        onClick = {
                            editingPost = null
                            composerOpen = true
                        },
                        modifier = Modifier.testTag("newsfeed_compose_header_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.newsfeed_create_post),
                            tint = Color.White
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingPost = null
                    composerOpen = true
                },
                containerColor = ZolaraPrimaryDark,
                contentColor = Color.White,
                modifier = Modifier.testTag("newsfeed_fab_post")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.newsfeed_create_post))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = feedState) {
                UiState.Loading -> LoadingCenter(stringResource(R.string.loading_default))
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Rounded.DynamicFeed,
                    title = stringResource(R.string.newsfeed_empty_title),
                    subtitle = state.message
                )
                is UiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "composer_card") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingPost = null
                                        composerOpen = true
                                    }
                                    .testTag("newsfeed_composer_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        name = me?.fullName ?: "Digital Chat",
                                        imageUrl = me?.profilePictureUrl,
                                        size = 42.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.newsfeed_composer_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (state.data.isEmpty()) {
                            item(key = "empty_feed") {
                                EmptyStateView(
                                    icon = Icons.Rounded.DynamicFeed,
                                    title = stringResource(R.string.newsfeed_empty_title),
                                    subtitle = stringResource(R.string.newsfeed_empty_sub),
                                    actionLabel = stringResource(R.string.newsfeed_create_post),
                                    onAction = {
                                        editingPost = null
                                        composerOpen = true
                                    }
                                )
                            }
                        } else {
                            items(state.data, key = { it.id }) { post ->
                                PostCard(
                                    post = post,
                                    currentUid = vm.currentUserId,
                                    onAuthorClick = { onOpenUserProfile(post.authorId) },
                                    onLikeClick = { vm.toggleLike(post) },
                                    onCommentClick = { commentsPost = post },
                                    onEditClick = {
                                        editingPost = post
                                        composerOpen = true
                                    },
                                    onDeleteClick = { vm.deletePost(post.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (composerOpen) {
        PostComposerDialog(
            initialPost = editingPost,
            onDismiss = {
                composerOpen = false
                editingPost = null
            },
            onSave = { content, privacy ->
                val target = editingPost
                if (target == null) {
                    vm.createPost(content, privacy) { composerOpen = false }
                } else {
                    vm.updatePost(target.id, content, privacy) {
                        composerOpen = false
                        editingPost = null
                    }
                }
            }
        )
    }

    commentsPost?.let { post ->
        CommentsBottomSheet(
            vm = vm,
            post = post,
            onDismiss = { commentsPost = null }
        )
    }
}

@Composable
fun PostCard(
    post: Post,
    currentUid: String,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isMine = post.authorId == currentUid
    val isLiked = post.likedByUids.contains(currentUid)
    val privacy = remember(post.privacyLevel) { PrivacyLevel.fromWire(post.privacyLevel) }
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAuthorClick),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(
                        name = post.authorName,
                        imageUrl = post.authorAvatarUrl,
                        size = 42.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = post.authorName.ifBlank { "Digital Chat" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        val privacyLabel = when (privacy) {
                            PrivacyLevel.PUBLIC -> stringResource(R.string.privacy_public)
                            PrivacyLevel.FRIENDS -> stringResource(R.string.privacy_friends)
                            PrivacyLevel.PRIVATE -> stringResource(R.string.privacy_private)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = relativeTimeText(post.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = " • ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = when (privacy) {
                                    PrivacyLevel.PUBLIC -> Icons.Rounded.Public
                                    PrivacyLevel.FRIENDS -> Icons.Rounded.Group
                                    PrivacyLevel.PRIVATE -> Icons.Rounded.Lock
                                },
                                contentDescription = privacyLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = privacyLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (isMine) {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("post_menu_${post.id}")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Post options")
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_edit)) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val likeText = stringResource(R.string.newsfeed_like)
                val commentText = stringResource(R.string.newsfeed_comment)
                TextButton(
                    onClick = onLikeClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("post_like_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = likeText,
                        tint = if (isLiked) ZolaraHeartRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (post.likeCount > 0) "${post.likeCount} $likeText" else likeText,
                        color = if (isLiked) ZolaraHeartRose else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onCommentClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("post_comment_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = commentText,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (post.commentCount > 0) "${post.commentCount} $commentText" else commentText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PostComposerDialog(
    initialPost: Post?,
    onDismiss: () -> Unit,
    onSave: (String, PrivacyLevel) -> Unit
) {
    var content by remember(initialPost) { mutableStateOf(initialPost?.content.orEmpty()) }
    var privacy by remember(initialPost) {
        mutableStateOf(PrivacyLevel.fromWire(initialPost?.privacyLevel))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initialPost == null) R.string.newsfeed_create_post else R.string.newsfeed_edit_post)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 2000) content = it },
                    placeholder = { Text(stringResource(R.string.newsfeed_composer_hint)) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_composer_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrivacyLevel.entries.forEach { level ->
                        val label = when (level) {
                            PrivacyLevel.PUBLIC -> stringResource(R.string.privacy_public)
                            PrivacyLevel.FRIENDS -> stringResource(R.string.privacy_friends)
                            PrivacyLevel.PRIVATE -> stringResource(R.string.privacy_private)
                        }
                        FilterChip(
                            selected = privacy == level,
                            onClick = { privacy = level },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("post_privacy_${level.wireValue}")
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
        confirmButton = {
            Button(
                onClick = { onSave(content.trim(), privacy) },
                enabled = content.trim().isNotEmpty(),
                modifier = Modifier.testTag("post_submit_button")
            ) {
                Text(stringResource(if (initialPost == null) R.string.newsfeed_create_post else R.string.action_save))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    vm: ZolaraViewModel,
    post: Post,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val commentsState by vm.activeCommentsState.collectAsStateWithLifecycle()
    var commentText by remember { mutableStateOf("") }

    DisposableEffect(post.id) {
        vm.setActivePostForComments(post)
        onDispose { vm.setActivePostForComments(null) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.newsfeed_comments_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            when (val state = commentsState) {
                UiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingCenter(stringResource(R.string.loading_default))
                }
                is UiState.Error -> Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            text = stringResource(R.string.newsfeed_comments_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.data, key = { it.id }) { comment ->
                                Row(verticalAlignment = Alignment.Top) {
                                    UserAvatar(
                                        name = comment.authorName,
                                        imageUrl = comment.authorAvatarUrl,
                                        size = 34.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = comment.authorName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = relativeTimeText(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = comment.content,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 1000) commentText = it },
                    placeholder = { Text(stringResource(R.string.newsfeed_comment_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val trimmed = commentText.trim()
                        if (trimmed.isNotEmpty()) {
                            vm.addComment(post, trimmed)
                            commentText = ""
                        }
                    },
                    enabled = commentText.trim().isNotEmpty(),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (commentText.trim().isNotEmpty()) ZolaraPrimary else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.action_send),
                        tint = if (commentText.trim().isNotEmpty()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
