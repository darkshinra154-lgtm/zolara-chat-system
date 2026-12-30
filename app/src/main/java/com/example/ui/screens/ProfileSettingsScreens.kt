package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Gender
import com.example.data.model.UiState
import com.example.data.preferences.AppLanguageMode
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.UserPreferences
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.viewmodel.ZolaraViewModel

@Composable
fun EditProfileScreen(
    vm: ZolaraViewModel,
    onBack: () -> Unit
) {
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val privateState by vm.privateUserState.collectAsStateWithLifecycle()
    val me = (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == vm.currentUserId }
    val priv = (privateState as? UiState.Success)?.data

    var fullName by remember(me) { mutableStateOf(me?.fullName.orEmpty()) }
    var bio by remember(me) { mutableStateOf(me?.bio.orEmpty()) }
    var statusMessage by remember(me) { mutableStateOf(me?.statusMessage.orEmpty()) }
    var gender by remember(me) { mutableStateOf(Gender.fromWire(me?.gender)) }
    var dateOfBirth by remember(me) { mutableStateOf(me?.dateOfBirth.orEmpty()) }
    var phone by remember(priv) { mutableStateOf(priv?.phoneNumber.orEmpty()) }
    var blockStrangers by remember(priv) { mutableStateOf(priv?.blockStrangers ?: false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(title = stringResource(R.string.edit_profile_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { if (it.length <= 80) fullName = it },
                label = { Text(stringResource(R.string.edit_profile_name)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_name_input")
            )
            OutlinedTextField(
                value = statusMessage,
                onValueChange = { if (it.length <= 120) statusMessage = it },
                label = { Text(stringResource(R.string.edit_profile_status)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 300) bio = it },
                label = { Text(stringResource(R.string.edit_profile_bio)) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.edit_profile_gender),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Gender.entries.forEach { g ->
                    val label = when (g) {
                        Gender.MALE -> stringResource(R.string.gender_male)
                        Gender.FEMALE -> stringResource(R.string.gender_female)
                        Gender.OTHER -> stringResource(R.string.gender_other)
                    }
                    FilterChip(
                        selected = gender == g,
                        onClick = { gender = g },
                        label = { Text(label) }
                    )
                }
            }
            OutlinedTextField(
                value = dateOfBirth,
                onValueChange = { if (it.length <= 20) dateOfBirth = it },
                label = { Text(stringResource(R.string.edit_profile_dob)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 24) phone = it },
                label = { Text(stringResource(R.string.edit_profile_phone)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.edit_profile_block_strangers),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = stringResource(R.string.edit_profile_block_strangers_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = blockStrangers,
                        onCheckedChange = { blockStrangers = it }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    vm.updateProfile(
                        fullName = fullName.trim().ifBlank { "Digital Chat User" },
                        bio = bio.trim(),
                        statusMessage = statusMessage.trim(),
                        gender = gender.wireValue,
                        dateOfBirth = dateOfBirth.trim(),
                        phoneNumber = phone.trim(),
                        blockStrangers = blockStrangers,
                        onDone = onBack
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("edit_profile_save_button")
            ) {
                Text(stringResource(R.string.edit_profile_save))
            }
        }
    }
}

@Composable
fun QrCodeScreen(
    vm: ZolaraViewModel,
    onBack: () -> Unit,
    onOpenScanner: () -> Unit
) {
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val me = (profilesState as? UiState.Success)?.data?.firstOrNull { it.userId == vm.currentUserId }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.qr_my_title),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UserAvatar(
                        name = me?.fullName ?: "Digital Chat",
                        imageUrl = me?.profilePictureUrl,
                        size = 64.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = me?.fullName ?: "Digital Chat",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(18.dp))
                    QrCodeCanvas(
                        payload = "digitalchat:user:${vm.currentUserId}",
                        modifier = Modifier
                            .size(210.dp)
                            .testTag("user_qr_canvas")
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "ID: ${vm.currentUserId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(vm.currentUserId))
                                copied = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("qr_copy_id_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(if (copied) R.string.action_id_copied else R.string.action_copy_id))
                        }
                        Button(
                            onClick = onOpenScanner,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("qr_open_scanner_button")
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.qr_open_scanner))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    vm: ZolaraViewModel,
    preferences: UserPreferences,
    onLanguageChange: (AppLanguageMode) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val privateState by vm.privateUserState.collectAsStateWithLifecycle()
    val priv = (privateState as? UiState.Success)?.data
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotificationsChange(granted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(title = stringResource(R.string.settings_title), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            SectionLabel(stringResource(R.string.settings_section_preferences))
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = ZolaraPrimaryDark)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = preferences.languageMode == AppLanguageMode.SYSTEM,
                            onClick = { onLanguageChange(AppLanguageMode.SYSTEM) },
                            label = { Text(stringResource(R.string.settings_lang_system)) },
                            modifier = Modifier.testTag("lang_system_chip")
                        )
                        FilterChip(
                            selected = preferences.languageMode == AppLanguageMode.ENGLISH,
                            onClick = { onLanguageChange(AppLanguageMode.ENGLISH) },
                            label = { Text(stringResource(R.string.settings_lang_en)) },
                            modifier = Modifier.testTag("lang_en_chip")
                        )
                        FilterChip(
                            selected = preferences.languageMode == AppLanguageMode.ARABIC,
                            onClick = { onLanguageChange(AppLanguageMode.ARABIC) },
                            label = { Text(stringResource(R.string.settings_lang_ar)) },
                            modifier = Modifier.testTag("lang_ar_chip")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = ZolaraPrimaryDark)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_theme),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = preferences.themeMode == AppThemeMode.SYSTEM,
                            onClick = { onThemeChange(AppThemeMode.SYSTEM) },
                            label = { Text(stringResource(R.string.settings_theme_system)) },
                            modifier = Modifier.testTag("theme_system_chip")
                        )
                        FilterChip(
                            selected = preferences.themeMode == AppThemeMode.LIGHT,
                            onClick = { onThemeChange(AppThemeMode.LIGHT) },
                            label = { Text(stringResource(R.string.settings_theme_light)) },
                            modifier = Modifier.testTag("theme_light_chip")
                        )
                        FilterChip(
                            selected = preferences.themeMode == AppThemeMode.DARK,
                            onClick = { onThemeChange(AppThemeMode.DARK) },
                            label = { Text(stringResource(R.string.settings_theme_dark)) },
                            modifier = Modifier.testTag("theme_dark_chip")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_notifications)) },
                        supportingContent = { Text(stringResource(R.string.settings_notifications_sub)) },
                        leadingContent = { Icon(Icons.Rounded.Notifications, contentDescription = null, tint = ZolaraPrimaryDark) },
                        trailingContent = {
                            Switch(
                                checked = preferences.notificationsEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onNotificationsChange(enable)
                                    }
                                }
                            )
                        }
                    )
                }
            }

            SectionLabel(stringResource(R.string.settings_section_account))
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_email)) },
                        supportingContent = { Text(priv?.email ?: "Google") },
                        leadingContent = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = ZolaraPrimaryDark) }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_privacy_profile)) },
                        supportingContent = { Text(stringResource(R.string.settings_privacy_profile_sub)) },
                        leadingContent = { Icon(Icons.Rounded.Security, contentDescription = null, tint = ZolaraPrimaryDark) },
                        trailingContent = {
                            OutlinedButton(onClick = onEditProfile) { Text(stringResource(R.string.action_open)) }
                        },
                        modifier = Modifier.clickable(onClick = onEditProfile)
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_qr)) },
                        supportingContent = { Text(stringResource(R.string.settings_qr_sub)) },
                        leadingContent = { Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = ZolaraPrimaryDark) },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = onOpenQr) { Text(stringResource(R.string.action_view)) }
                                Button(onClick = onOpenQrScanner) { Text(stringResource(R.string.qr_open_scanner)) }
                            }
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.settings_security_session)) },
                        leadingContent = { Icon(Icons.Rounded.Security, contentDescription = null, tint = ZolaraPrimaryDark) }
                    )
                }
            }

            SectionLabel(stringResource(R.string.settings_section_about))
            Surface(color = MaterialTheme.colorScheme.surface) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_about_title)) },
                    supportingContent = { Text(stringResource(R.string.settings_about_sub)) },
                    leadingContent = { Icon(Icons.Rounded.Info, contentDescription = null, tint = ZolaraPrimaryDark) }
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(52.dp)
                    .testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_sign_out_btn))
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text(stringResource(R.string.settings_sign_out_confirm_title)) },
            text = { Text(stringResource(R.string.settings_sign_out_confirm_msg)) },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirm = false
                    onSignOut()
                }) {
                    Text(stringResource(R.string.profile_sign_out), color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = ZolaraPrimaryDark,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}
