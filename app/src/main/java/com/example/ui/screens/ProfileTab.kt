package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.model.Post
import com.example.data.model.UiState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel

@Composable
fun ProfileTab(
    vm: ZolaraViewModel,
    onEditProfile: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val myPostsState by vm.myPostsState.collectAsStateWithLifecycle()
    val privateState by vm.privateUserState.collectAsStateWithLifecycle()

    val me = remember(profilesState, vm.currentUserId) {
        (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == vm.currentUserId }
    }
    val email = (privateState as? UiState.Success)?.data?.email
    val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()

    var editingPost by remember { mutableStateOf<Post?>(null) }
    var commentsPost by remember { mutableStateOf<Post?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "cover_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(bottom = 16.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        AsyncImage(
                            model = me?.coverImgUrl?.takeIf { it.isNotBlank() } ?: R.drawable.img_profile_cover,
                            contentDescription = "Profile cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent)
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 36.dp, end = 8.dp)
                        ) {
                            IconButton(
                                onClick = onOpenQr,
                                modifier = Modifier.testTag("profile_qr_button")
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = stringResource(R.string.qr_my_title), tint = Color.White)
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("profile_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings_title), tint = Color.White)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = (-36).dp)
                                .size(92.dp)
                                .clip(CircleShape)
                                .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            UserAvatar(
                                name = me?.fullName ?: "Digital Chat",
                                imageUrl = me?.profilePictureUrl,
                                size = 92.dp
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 8.dp)
                        ) {
                            Text(
                                text = me?.fullName?.ifBlank { "Digital Chat" } ?: "Digital Chat",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (!email.isNullOrBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .offset(y = (-18).dp)
                    ) {
                        me?.statusMessage?.takeIf { it.isNotBlank() }?.let { status ->
                            Surface(
                                color = ZolaraPrimary100,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ZolaraPrimaryDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = me?.bio?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.profile_default_bio),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onEditProfile,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_edit_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.profile_edit))
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.testTag("profile_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.profile_sign_out))
                            }
                        }
                    }
                }
            }
        }

        item(key = "posts_header") {
            Text(
                text = stringResource(R.string.profile_your_posts, myPosts.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }

        if (myPosts.isEmpty()) {
            item(key = "no_posts") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.profile_empty_posts),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(myPosts, key = { it.id }) { post ->
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    PostCard(
                        post = post,
                        currentUid = vm.currentUserId,
                        onAuthorClick = {},
                        onLikeClick = { vm.toggleLike(post) },
                        onCommentClick = { commentsPost = post },
                        onEditClick = { editingPost = post },
                        onDeleteClick = { vm.deletePost(post.id) }
                    )
                }
            }
        }
    }

    editingPost?.let { post ->
        PostComposerDialog(
            initialPost = post,
            onDismiss = { editingPost = null },
            onSave = { content, privacy ->
                vm.updatePost(post.id, content, privacy) { editingPost = null }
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
