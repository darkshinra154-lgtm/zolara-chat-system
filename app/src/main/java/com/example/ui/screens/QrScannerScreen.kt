package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.ZolaraGradientHeader
import com.example.ui.theme.ZolaraPrimary
import com.example.ui.viewmodel.ZolaraViewModel
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

sealed interface QrScanTarget {
    data class User(val userId: String) : QrScanTarget
    data class Group(val groupId: String) : QrScanTarget
}

fun parseDigitalChatQr(raw: String): QrScanTarget? {
    val clean = raw.trim()
    return when {
        clean.startsWith("digitalchat:user:") -> {
            clean.removePrefix("digitalchat:user:").takeIf { it.isNotBlank() }?.let { QrScanTarget.User(it) }
        }
        clean.startsWith("digitalchat:group:") -> {
            clean.removePrefix("digitalchat:group:").takeIf { it.isNotBlank() }?.let { QrScanTarget.Group(it) }
        }
        clean.startsWith("zolara:") -> {
            clean.removePrefix("zolara:").takeIf { it.isNotBlank() }?.let { QrScanTarget.User(it) }
        }
        clean.matches(Regex("^[a-zA-Z0-9_\\-]{6,128}$")) -> QrScanTarget.User(clean)
        else -> null
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerScreen(
    vm: ZolaraViewModel,
    onBack: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenChat: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var detectedTarget by remember { mutableStateOf<QrScanTarget?>(null) }
    var invalidMessage by remember { mutableStateOf<String?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            analyzerExecutor.shutdown()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ZolaraGradientHeader(
            title = stringResource(R.string.qr_scan_title),
            onBack = onBack
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            runCatching {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { imageAnalysis ->
                                        imageAnalysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                                            val mediaImage = imageProxy.image
                                            if (mediaImage != null && detectedTarget == null) {
                                                val img = InputImage.fromMediaImage(
                                                    mediaImage,
                                                    imageProxy.imageInfo.rotationDegrees
                                                )
                                                barcodeScanner.process(img)
                                                    .addOnSuccessListener { barcodes ->
                                                        val value = barcodes.firstOrNull {
                                                            it.format == Barcode.FORMAT_QR_CODE
                                                        }?.rawValue
                                                        if (!value.isNullOrBlank()) {
                                                            val parsed = parseDigitalChatQr(value)
                                                            if (parsed != null) {
                                                                detectedTarget = parsed
                                                                invalidMessage = null
                                                            } else {
                                                                invalidMessage = value
                                                            }
                                                        }
                                                    }
                                                    .addOnCompleteListener { imageProxy.close() }
                                            } else {
                                                imageProxy.close()
                                            }
                                        }
                                    }
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    analysis
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .border(3.dp, ZolaraPrimary, RoundedCornerShape(24.dp))
                )
            } else {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = stringResource(R.string.qr_scan_title),
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.qr_scan_camera_permission),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.testTag("qr_grant_camera_button")
                    ) {
                        Text(stringResource(R.string.qr_scan_grant_permission))
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (invalidMessage != null) stringResource(R.string.qr_scan_invalid)
                    else stringResource(R.string.qr_scan_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (invalidMessage != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showManualDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_manual_entry_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.padding(4.dp))
                    Text(stringResource(R.string.qr_scan_manual_button))
                }
            }
        }
    }

    detectedTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { detectedTarget = null },
            title = {
                Text(
                    text = when (target) {
                        is QrScanTarget.User -> stringResource(R.string.qr_scan_found_user)
                        is QrScanTarget.Group -> stringResource(R.string.group_join_title)
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    when (target) {
                        is QrScanTarget.User -> "ID: ${target.userId}"
                        is QrScanTarget.Group -> "${stringResource(R.string.group_join_prompt)}\n(${target.groupId})"
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { detectedTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detectedTarget = null
                        when (target) {
                            is QrScanTarget.User -> onOpenUserProfile(target.userId)
                            is QrScanTarget.Group -> vm.joinGroupByQr(target.groupId, onOpenChat)
                        }
                    },
                    modifier = Modifier.testTag("qr_confirm_connect_button")
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        )
    }

    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text(stringResource(R.string.qr_scan_manual_title)) },
            text = {
                OutlinedTextField(
                    value = manualInput,
                    onValueChange = { manualInput = it },
                    placeholder = { Text(stringResource(R.string.qr_scan_manual_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_manual_id_input")
                )
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = parseDigitalChatQr(manualInput)
                        showManualDialog = false
                        manualInput = ""
                        if (parsed != null) detectedTarget = parsed
                        else invalidMessage = "invalid"
                    }
                ) {
                    Text(stringResource(R.string.action_confirm))
                }
            }
        )
    }
}
