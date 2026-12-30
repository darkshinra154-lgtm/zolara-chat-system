package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CallRecord
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LoadingCenter
import com.example.ui.components.UserAvatar
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.components.relativeTimeText
import com.example.ui.theme.ZolaraErrorRed
import com.example.ui.theme.ZolaraOnlineGreen
import com.example.ui.theme.ZolaraPrimary
import com.example.ui.theme.ZolaraPrimaryDark
import com.example.ui.theme.ZolaraPrimaryDeep
import com.example.ui.viewmodel.ZolaraViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun CallsScreen(
    vm: ZolaraViewModel,
    onBack: (() -> Unit)? = null,
    onStartCall: (String) -> Unit
) {
    val callsState by vm.callsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    var tabIndex by remember { mutableIntStateOf(0) }

    val profilesById = remember(profilesState) {
        (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.calls_title),
            onBack = onBack
        )

        TabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                text = { Text(stringResource(R.string.calls_tab_all)) },
                modifier = Modifier.testTag("calls_tab_all")
            )
            Tab(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                text = { Text(stringResource(R.string.calls_tab_missed)) },
                modifier = Modifier.testTag("calls_tab_missed")
            )
        }

        when (val state = callsState) {
            UiState.Loading -> LoadingCenter(stringResource(R.string.loading_default))
            is UiState.Error -> EmptyStateView(
                icon = Icons.Rounded.Call,
                title = stringResource(R.string.calls_title),
                subtitle = state.message
            )
            is UiState.Success -> {
                val filtered = remember(state.data, tabIndex) {
                    if (tabIndex == 1) {
                        state.data.filter {
                            it.status == CallStatus.MISSED.wireValue ||
                                it.status == CallStatus.DECLINED.wireValue
                        }
                    } else state.data
                }

                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Call,
                        title = stringResource(R.string.calls_empty_title),
                        subtitle = stringResource(R.string.calls_empty_sub)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(filtered, key = { it.id }) { call ->
                            CallHistoryRow(
                                call = call,
                                currentUid = vm.currentUserId,
                                otherProfile = profilesById[call.otherUserId(vm.currentUserId)],
                                onCallback = {
                                    vm.startCall(
                                        receiverId = call.otherUserId(vm.currentUserId),
                                        callType = CallType.fromWire(call.callType),
                                        conversationId = call.conversationId,
                                        onReady = onStartCall
                                    )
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
}

@Composable
private fun CallHistoryRow(
    call: CallRecord,
    currentUid: String,
    otherProfile: PublicProfile?,
    onCallback: () -> Unit
) {
    val isOutgoing = call.callerId == currentUid
    val isMissed = call.status == CallStatus.MISSED.wireValue || call.status == CallStatus.DECLINED.wireValue
    val isVideo = call.callType == CallType.VIDEO.wireValue
    val name = otherProfile?.fullName ?: "Digital Chat User"

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCallback)
            .testTag("call_row_${call.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                name = name,
                imageUrl = otherProfile?.profilePictureUrl,
                size = 46.dp,
                showOnlineDot = otherProfile?.isOnline == true
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isMissed) ZolaraErrorRed else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when {
                            isMissed -> Icons.Rounded.CallMissed
                            isOutgoing -> Icons.Rounded.CallMade
                            else -> Icons.Rounded.CallReceived
                        },
                        contentDescription = null,
                        tint = if (isMissed) ZolaraErrorRed else ZolaraOnlineGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    val statusLabel = when (CallStatus.fromWire(call.status)) {
                        CallStatus.RINGING -> stringResource(R.string.calls_status_ringing)
                        CallStatus.CONNECTED -> stringResource(R.string.calls_status_connected)
                        CallStatus.DECLINED -> stringResource(R.string.calls_status_declined)
                        CallStatus.MISSED -> stringResource(R.string.calls_status_missed)
                        CallStatus.ENDED -> if (call.durationSec > 0) formatDuration(call.durationSec)
                        else stringResource(R.string.calls_status_ended)
                    }
                    Text(
                        text = "$statusLabel • ${relativeTimeText(call.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onCallback,
                modifier = Modifier.testTag("call_retry_${call.id}")
            ) {
                Icon(
                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                    contentDescription = if (isVideo) stringResource(R.string.chat_video_call) else stringResource(R.string.chat_audio_call),
                    tint = ZolaraPrimaryDark
                )
            }
        }
    }
}

@Composable
fun ActiveCallScreen(
    vm: ZolaraViewModel,
    callId: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val callsState by vm.callsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()

    val call = (callsState as? UiState.Success)?.data?.firstOrNull { it.id == callId }
    val profilesById = (profilesState as? UiState.Success)?.data?.associateBy { it.userId }.orEmpty()
    val otherUid = call?.otherUserId(vm.currentUserId)
    val otherProfile = otherUid?.let { profilesById[it] }

    val isIncoming = call != null && call.receiverId == vm.currentUserId
    val isVideo = call?.callType == CallType.VIDEO.wireValue
    val status = CallStatus.fromWire(call?.status)

    var muted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(isVideo) }
    var cameraEnabled by remember { mutableStateOf(isVideo) }
    var frontCamera by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* handled gracefully; UI stays interactive */ }

    LaunchedEffect(callId, isVideo) {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (isVideo && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.CAMERA)
            }
        }
        if (needed.isNotEmpty()) permissionsLauncher.launch(needed.toTypedArray())
    }

    LaunchedEffect(status) {
        if (status == CallStatus.CONNECTED) {
            while (true) {
                delay(1000L)
                elapsedSec += 1L
            }
        } else if (status == CallStatus.ENDED || status == CallStatus.DECLINED || status == CallStatus.MISSED) {
            delay(900L)
            onDismiss()
        }
    }

    val pulse = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ZolaraPrimaryDeep, Color(0xFF1F1638), Color(0xFF0E0B18))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = when (status) {
                            CallStatus.RINGING -> when {
                                isIncoming && isVideo -> stringResource(R.string.calls_incoming_video)
                                isIncoming -> stringResource(R.string.calls_incoming_audio)
                                isVideo -> stringResource(R.string.calls_outgoing_video)
                                else -> stringResource(R.string.calls_outgoing_audio)
                            }
                            CallStatus.CONNECTED -> formatDuration(elapsedSec)
                            CallStatus.DECLINED -> stringResource(R.string.calls_status_declined)
                            CallStatus.MISSED -> stringResource(R.string.calls_status_missed)
                            CallStatus.ENDED -> stringResource(R.string.calls_status_ended)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.height(48.dp))

                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(if (status == CallStatus.RINGING) pulseScale else 1f)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    UserAvatar(
                        name = otherProfile?.fullName ?: "Digital Chat",
                        imageUrl = otherProfile?.profilePictureUrl,
                        size = 122.dp
                    )
                }

                Spacer(Modifier.height(24.dp))
                Text(
                    text = otherProfile?.fullName ?: "Digital Chat",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.calls_signaling_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CallControlButton(
                        icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        label = stringResource(R.string.calls_mute),
                        active = muted,
                        onClick = { muted = !muted },
                        testTag = "call_mute_button"
                    )
                    CallControlButton(
                        icon = Icons.Rounded.VolumeUp,
                        label = stringResource(R.string.calls_speaker),
                        active = speakerOn,
                        onClick = { speakerOn = !speakerOn },
                        testTag = "call_speaker_button"
                    )
                    if (isVideo) {
                        CallControlButton(
                            icon = if (cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            label = stringResource(R.string.calls_camera),
                            active = !cameraEnabled,
                            onClick = { cameraEnabled = !cameraEnabled },
                            testTag = "call_camera_button"
                        )
                        CallControlButton(
                            icon = Icons.Rounded.Cameraswitch,
                            label = stringResource(R.string.calls_flip_camera),
                            active = false,
                            onClick = { frontCamera = !frontCamera },
                            testTag = "call_flip_button"
                        )
                    }
                }

                Spacer(Modifier.height(34.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isIncoming && status == CallStatus.RINGING) {
                        IconButton(
                            onClick = {
                                vm.updateCallStatus(callId, CallStatus.DECLINED, 0L)
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(ZolaraErrorRed)
                                .testTag("call_decline_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.calls_decline),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                vm.updateCallStatus(callId, CallStatus.CONNECTED)
                            },
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(ZolaraOnlineGreen)
                                .testTag("call_answer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = stringResource(R.string.calls_answer),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val nextStatus = if (status == CallStatus.RINGING) CallStatus.MISSED else CallStatus.ENDED
                                vm.updateCallStatus(callId, nextStatus, elapsedSec)
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(ZolaraErrorRed)
                                .testTag("call_end_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(R.string.calls_end),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) ZolaraPrimary else Color.White.copy(alpha = 0.16f))
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

private fun formatDuration(seconds: Long): String {
    val m = seconds / 60L
    val s = seconds % 60L
    return String.format(Locale.ROOT, "%02d:%02d", m, s)
}
