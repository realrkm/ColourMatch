package com.colourmatch.app.ui.scan

import android.Manifest
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.ui.components.ColorDetailBottomSheet
import com.colourmatch.app.ui.components.DeltaEBadge
import com.colourmatch.app.ui.theme.StudioMonoTypography
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.util.Locale
import java.util.concurrent.Executors

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScanScreen(
    onVisualizeColor: (RgbColor) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScanViewModel = hiltViewModel()
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val moodBoards by viewModel.moodBoards.collectAsStateWithLifecycle()
    var showDetailSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1014))
    ) {
        if (cameraPermissionState.status.isGranted) {
            CameraSpectrophotometerPreview(
                isTorchEnabled = uiState.isTorchEnabled,
                onFrameRgbSampled = viewModel::onFrameRgbSampled,
                modifier = Modifier.fillMaxSize()
            )

            // Center Spectrophotometer Reticle Overlay
            SpectrophotometerReticle(
                sampledColor = Color(uiState.sampledColor.toArgb()),
                isFrozen = uiState.isFrozen,
                modifier = Modifier.fillMaxSize()
            )

            // Top Floating Studio HUD
            TopStudioHud(
                isTorchEnabled = uiState.isTorchEnabled,
                isFrozen = uiState.isFrozen,
                isCalibrated = uiState.calibration.isCalibrated,
                onToggleTorch = viewModel::toggleTorch,
                onCalibrateWhite = viewModel::calibrateWhitePaper,
                onResetCalibration = viewModel::resetCalibration,
                onToggleFreeze = viewModel::toggleFreeze,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )

            // Bottom Floating Glassmorphic Studio Readout Card
            BottomSpectrophotometerCard(
                uiState = uiState,
                onInspectClick = { showDetailSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            )
        } else {
            CameraPermissionCard(
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        }
    }

    if (showDetailSheet) {
        ColorDetailBottomSheet(
            rgb = uiState.sampledColor,
            matches = uiState.topMatches,
            boards = moodBoards,
            onDismiss = { showDetailSheet = false },
            onVisualizeColor = onVisualizeColor,
            onSaveToBoard = viewModel::saveCurrentToBoard,
            onCreateBoardAndSave = viewModel::createBoardAndSaveCurrent,
            onExportPng = viewModel::exportPng,
            onExportPdf = viewModel::exportPdf,
            onExportAse = viewModel::exportAse
        )
    }
}

@Composable
private fun CameraSpectrophotometerPreview(
    isTorchEnabled: Boolean,
    onFrameRgbSampled: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(boundCamera, isTorchEnabled) {
        boundCamera?.cameraControl?.enableTorch(isTorchEnabled)
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val analyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { imageAnalysis ->
                    var lastSampleTimeMs = 0L
                    imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        try {
                            val now = System.currentTimeMillis()
                            if (now - lastSampleTimeMs >= 33L) {
                                lastSampleTimeMs = now
                                val rgb = sampleCenter16x16Rgb(imageProxy)
                                if (rgb != null) {
                                    onFrameRgbSampled(rgb.first, rgb.second, rgb.third)
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }
                }

            try {
                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analyzer
                )
            } catch (_: Exception) {
                // Camera unavailable (e.g. emulator without back camera)
            }
        }
        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (_: Exception) {
            }
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

@Composable
private fun SpectrophotometerReticle(
    sampledColor: Color,
    isFrozen: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = 38.dp.toPx()
        val ringStroke = 5.dp.toPx()
        val innerBoxHalf = 10.dp.toPx()
        val crossLength = 12.dp.toPx()
        val crossGap = 6.dp.toPx()

        // Subtle dark halo behind the live color ring for contrast on bright surfaces
        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = outerRadius + 3.dp.toPx(),
            center = center,
            style = Stroke(width = ringStroke + 4.dp.toPx())
        )

        // Live sampled color ring
        drawCircle(
            color = sampledColor,
            radius = outerRadius,
            center = center,
            style = Stroke(width = ringStroke)
        )

        // Crisp neutral white/silver inner border
        drawCircle(
            color = if (isFrozen) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.9f),
            radius = outerRadius - ringStroke / 2f,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )

        // Center 16x16 sampling target crosshair
        val reticleColor = Color.White.copy(alpha = 0.92f)
        val strokePx = 1.5.dp.toPx()

        // Horizontal ticks
        drawLine(
            color = reticleColor,
            start = Offset(center.x - crossGap - crossLength, center.y),
            end = Offset(center.x - crossGap, center.y),
            strokeWidth = strokePx
        )
        drawLine(
            color = reticleColor,
            start = Offset(center.x + crossGap, center.y),
            end = Offset(center.x + crossGap + crossLength, center.y),
            strokeWidth = strokePx
        )

        // Vertical ticks
        drawLine(
            color = reticleColor,
            start = Offset(center.x, center.y - crossGap - crossLength),
            end = Offset(center.x, center.y - crossGap),
            strokeWidth = strokePx
        )
        drawLine(
            color = reticleColor,
            start = Offset(center.x, center.y + crossGap),
            end = Offset(center.x, center.y + crossGap + crossLength),
            strokeWidth = strokePx
        )

        // Tiny center dot
        drawCircle(
            color = reticleColor,
            radius = 2.dp.toPx(),
            center = center
        )

        // Subtle square frame indicating sampling window
        drawRect(
            color = reticleColor.copy(alpha = 0.4f),
            topLeft = Offset(center.x - innerBoxHalf, center.y - innerBoxHalf),
            size = androidx.compose.ui.geometry.Size(innerBoxHalf * 2, innerBoxHalf * 2),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun TopStudioHud(
    isTorchEnabled: Boolean,
    isFrozen: Boolean,
    isCalibrated: Boolean,
    onToggleTorch: () -> Unit,
    onCalibrateWhite: () -> Unit,
    onResetCalibration: () -> Unit,
    onToggleFreeze: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Torch Toggle
        Surface(
            shape = CircleShape,
            color = Color(0xCC161920),
            border = BorderStroke(1.dp, Color(0xFF2D3340))
        ) {
            IconButton(
                onClick = onToggleTorch,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    imageVector = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = if (isTorchEnabled) "Turn off torch" else "Turn on torch",
                    tint = if (isTorchEnabled) Color(0xFFFBBF24) else Color(0xFFF3F4F6),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // White Balance Calibration Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onCalibrateWhite,
                shape = RoundedCornerShape(50),
                color = Color(0xCC161920),
                border = BorderStroke(
                    1.dp,
                    if (isCalibrated) Color(0xFF34D399) else Color(0xFF2D3340)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isCalibrated) Icons.Rounded.CheckCircle else Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (isCalibrated) Color(0xFF34D399) else Color(0xFFF3F4F6),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isCalibrated) "Calibrated" else "Calibrate White",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF3F4F6)
                    )
                }
            }

            AnimatedVisibility(
                visible = isCalibrated,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    onClick = onResetCalibration,
                    shape = CircleShape,
                    color = Color(0xCC161920),
                    border = BorderStroke(1.dp, Color(0xFF2D3340))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Reset white calibration",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier
                            .padding(9.dp)
                            .size(16.dp)
                    )
                }
            }
        }

        // Freeze / Hold Toggle
        Surface(
            onClick = onToggleFreeze,
            shape = RoundedCornerShape(50),
            color = if (isFrozen) Color(0xFFF3F4F6) else Color(0xCC161920),
            border = BorderStroke(1.dp, Color(0xFF2D3340))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (isFrozen) "Resume sampling" else "Freeze sample",
                    tint = if (isFrozen) Color(0xFF0E1014) else Color(0xFFF3F4F6),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isFrozen) "Held" else "Freeze",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isFrozen) Color(0xFF0E1014) else Color(0xFFF3F4F6)
                )
            }
        }
    }
}

@Composable
private fun BottomSpectrophotometerCard(
    uiState: ScanUiState,
    onInspectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rgb = uiState.sampledColor
    val lab = uiState.labColor
    val topMatch = uiState.topMatches.firstOrNull()
    val hex = rgb.toHex()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Color(0xE6161920),
        border = BorderStroke(1.dp, Color(0xFF2D3340))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live Swatch Tile
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(Color(rgb.toArgb()))
                        .border(1.dp, Color(0xFF2D3340), MaterialTheme.shapes.medium)
                )

                // Technical Color Readouts
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = hex,
                            style = StudioMonoTypography.readoutLarge,
                            color = Color(0xFFF3F4F6)
                        )
                        if (uiState.isFrozen) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF2D3340)
                            ) {
                                Text(
                                    text = "HELD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFBBF24),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "RGB ${rgb.r}, ${rgb.g}, ${rgb.b}",
                        style = StudioMonoTypography.readoutSmall,
                        color = Color(0xFF9CA3AF)
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Lab %.1f, %.1f, %.1f",
                            lab.l,
                            lab.a,
                            lab.b
                        ),
                        style = StudioMonoTypography.readoutSmall,
                        color = Color(0xFF9CA3AF)
                    )
                }
            }

            // Closest Paint Match Row
            if (topMatch != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = Color(0xFF1F242E),
                    border = BorderStroke(1.dp, Color(0xFF2D3340))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(topMatch.swatch.rgb.toArgb()))
                                .border(1.dp, Color(0xFF2D3340), RoundedCornerShape(6.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topMatch.swatch.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFF3F4F6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${topMatch.swatch.brand} · ${topMatch.swatch.code}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9CA3AF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DeltaEBadge(deltaE = topMatch.deltaE)
                    }
                }
            }

            // Inspect & Harmonies CTA
            Button(
                onClick = onInspectClick,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE5E7EB),
                    contentColor = Color(0xFF0E1014)
                ),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Inspect & Harmonies",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CameraPermissionCard(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = "Camera Spectrophotometer",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Grant camera access to sample real-world surfaces, calibrate against white paper, and match paints with CIEDE2000 precision.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small
            ) {
                Text("Enable Camera")
            }
        }
    }
}

/**
 * Computes the average sRGB value over a 16x16 center region from a YUV_420_888 ImageProxy.
 */
private fun sampleCenter16x16Rgb(image: ImageProxy): Triple<Int, Int, Int>? {
    if (image.planes.size < 3) return null
    val width = image.width
    val height = image.height
    if (width <= 0 || height <= 0) return null

    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]

    val yBuffer = yPlane.buffer
    val uBuffer = uPlane.buffer
    val vBuffer = vPlane.buffer

    val yRowStride = yPlane.rowStride
    val yPixelStride = yPlane.pixelStride
    val uvRowStride = uPlane.rowStride
    val uvPixelStride = uPlane.pixelStride

    val startX = (width / 2 - 8).coerceAtLeast(0)
    val endX = (startX + 16).coerceAtMost(width)
    val startY = (height / 2 - 8).coerceAtLeast(0)
    val endY = (startY + 16).coerceAtMost(height)

    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    var count = 0

    for (y in startY until endY) {
        val uvRow = (y / 2) * uvRowStride
        val yRow = y * yRowStride
        for (x in startX until endX) {
            val yIndex = yRow + x * yPixelStride
            val uvIndex = uvRow + (x / 2) * uvPixelStride

            if (yIndex >= yBuffer.limit() || uvIndex >= uBuffer.limit() || uvIndex >= vBuffer.limit()) {
                continue
            }

            val yVal = (yBuffer.get(yIndex).toInt() and 0xFF)
            val uVal = (uBuffer.get(uvIndex).toInt() and 0xFF) - 128
            val vVal = (vBuffer.get(uvIndex).toInt() and 0xFF) - 128

            val r = (yVal + 1.370705f * vVal).toInt().coerceIn(0, 255)
            val g = (yVal - 0.337633f * uVal - 0.698001f * vVal).toInt().coerceIn(0, 255)
            val b = (yVal + 1.732446f * uVal).toInt().coerceIn(0, 255)

            sumR += r
            sumG += g
            sumB += b
            count++
        }
    }

    if (count == 0) return null
    return Triple(
        (sumR / count).toInt().coerceIn(0, 255),
        (sumG / count).toInt().coerceIn(0, 255),
        (sumB / count).toInt().coerceIn(0, 255)
    )
}
