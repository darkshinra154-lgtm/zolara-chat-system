package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.UiState
import com.example.ui.components.LoadingCenter
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.theme.ZolaraPrimary100
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel

@Composable
fun GroupInfoScreen(
    vm: ZolaraViewModel,
    conversationId: String,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onLeftOrDeleted: () -> Unit
) {
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()

    val conversation = (conversationsState as? UiState.Success)?.data
        ?.firstOrNull { it.id == conversationId }
    val profilesById = (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()

    var showEditDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.group_info_title),
            onBack = onBack,
            actions = {
                if (conversation != null && conversation.adminUids.contains(vm.currentUserId)) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("group_info_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.group_info_edit_title),
                            tint = Color.White
                        )
                    }
                }
            }
        )

        if (conversation == null) {
            LoadingCenter(stringResource(R.string.loading_default))
            return@Column
        }

        val isAdmin = conversation.adminUids.contains(vm.currentUserId)
        val isCreator = conversation.creatorId == vm.currentUserId

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        UserAvatar(
                            name = conversation.name ?: "Group",
                            imageUrl = conversation.avatarUrl,
                            size = 76.dp,
                            isGroup = true
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = conversation.name?.ifBlank { "Group" } ?: "Group",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        conversation.description?.takeIf { it.isNotBlank() }?.let { desc ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showQrDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("group_qr_button")
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.group_info_qr))
                            }
                            if (isAdmin) {
                                Button(
                                    onClick = { showAddMemberDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("group_add_member_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.group_info_add_member))
                                }
                            }
                        }
                    }
                }
            }

            if (isAdmin) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.group_info_qr),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = stringResource(R.string.group_join_prompt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = conversation.qrJoinEnabled,
                                onCheckedChange = { enabled ->
                                    vm.updateGroupDetails(
                                        conversationId = conversation.id,
                                        name = conversation.name.orEmpty(),
                                        description = conversation.description,
                                        qrJoinEnabled = enabled
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.group_info_members, conversation.memberUids.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(conversation.memberUids, key = { it }) { memberUid ->
                val profile = profilesById[memberUid]
                val memberIsCreator = memberUid == conversation.creatorId
                val memberIsAdmin = conversation.adminUids.contains(memberUid)
                var menuOpen by remember { mutableStateOf(false) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenUserProfile(memberUid) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            name = profile?.fullName ?: memberUid.take(6),
                            imageUrl = profile?.profilePictureUrl,
                            size = 44.dp,
                            showOnlineDot = profile?.isOnline == true
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.fullName ?: "Digital Chat User",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (memberIsCreator || memberIsAdmin) {
                                Surface(
                                    color = ZolaraPrimary100,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = if (memberIsCreator) stringResource(R.string.group_info_creator_badge)
                                        else stringResource(R.string.group_info_admin_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZolaraPrimaryDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (isAdmin && !memberIsCreator && memberUid != vm.currentUserId) {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = null)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (memberIsAdmin) stringResource(R.string.group_info_demote)
                                            else stringResource(R.string.group_info_promote)
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        val nextAdmins = if (memberIsAdmin) {
                                            conversation.adminUids.filter { it != memberUid }
                                        } else {
                                            conversation.adminUids + memberUid
                                        }
                                        vm.updateGroupMembersAndAdmins(
                                            conversation.id,
                                            conversation.memberUids,
                                            nextAdmins
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.group_info_remove_member),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    },
                                    onClick = {
                                        menuOpen = false
                                        vm.updateGroupMembersAndAdmins(
                                            conversation.id,
                                            conversation.memberUids.filter { it != memberUid },
                                            conversation.adminUids.filter { it != memberUid }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmLeave = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("group_info_leave_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.group_info_leave))
                }
                if (isCreator) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { confirmDelete = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("group_info_delete_button")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.group_info_delete))
                    }
                }
            }
        }
    }

    if (showEditDialog && conversation != null) {
        var name by remember { mutableStateOf(conversation.name.orEmpty()) }
        var desc by remember { mutableStateOf(conversation.description.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(stringResource(R.string.group_info_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 80) name = it },
                        label = { Text(stringResource(R.string.create_group_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { if (it.length <= 240) desc = it },
                        label = { Text(stringResource(R.string.create_group_desc_label)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.updateGroupDetails(conversation.id, name, desc, conversation.qrJoinEnabled) {
                            showEditDialog = false
                        }
                    },
                    enabled = name.trim().isNotEmpty()
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        )
    }

    if (showAddMemberDialog && conversation != null) {
        val candidates = profilesById.values.filter { !conversation.memberUids.contains(it.userId) }
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            title = { Text(stringResource(R.string.group_info_add_member)) },
            text = {
                if (candidates.isEmpty()) {
                    Text(stringResource(R.string.create_group_empty_sub))
                } else {
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        items(candidates, key = { it.userId }) { user ->
                            ListItem(
                                headlineContent = { Text(user.fullName) },
                                leadingContent = {
                                    UserAvatar(user.fullName, user.profilePictureUrl, size = 38.dp)
                                },
                                modifier = Modifier.clickable {
                                    vm.updateGroupMembersAndAdmins(
                                        conversation.id,
                                        conversation.memberUids + user.userId,
                                        conversation.adminUids
                                    )
                                    showAddMemberDialog = false
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddMemberDialog = false }) { Text(stringResource(R.string.action_close)) }
            }
        )
    }

    if (showQrDialog && conversation != null) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text(stringResource(R.string.group_info_qr)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    QrCodeCanvas(
                        payload = "digitalchat:group:${conversation.id}",
                        modifier = Modifier.size(200.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = conversation.name ?: conversation.id,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) { Text(stringResource(R.string.action_close)) }
            }
        )
    }

    if (confirmLeave && conversation != null) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(stringResource(R.string.leave_group_title)) },
            text = { Text(stringResource(R.string.leave_group_message, conversation.name ?: "group")) },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    vm.leaveGroup(conversation, onLeftOrDeleted)
                }) {
                    Text(stringResource(R.string.action_leave), color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    if (confirmDelete && conversation != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_group_title)) },
            text = { Text(stringResource(R.string.delete_group_message)) },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteGroup(conversation.id, onLeftOrDeleted)
                }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}
