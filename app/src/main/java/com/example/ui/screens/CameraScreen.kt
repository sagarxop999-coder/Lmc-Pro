package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.ZoomType
import com.example.data.LutEntity
import com.example.data.VideoQualityMode
import com.example.ui.CaptureMode
import com.example.ui.LmcCameraViewModel
import com.example.ui.components.ProcessingHudCard
import com.example.ui.components.TelemetryBadge
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldHdr
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OpticalGreen
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.RecordRed
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    viewModel: LmcCameraViewModel,
    onOpenStudiosHub: () -> Unit,
    onOpenLutImport: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGallery: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
    val allLuts by viewModel.allLuts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val activeLut by viewModel.activeLut.collectAsStateWithLifecycle()
    val activeLutIntensity by viewModel.activeLutIntensity.collectAsStateWithLifecycle()
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasCameraPermission = perms[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = perms[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    LaunchedEffect(cameraState.statusMessage) {
        if (cameraState.statusMessage != null) {
            delay(3200)
            viewModel.clearStatusMessage()
        }
    }

    var showZoomSlider by remember { mutableStateOf(false) }
    var showLutPickerSheet by remember { mutableStateOf(false) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(1200)
            focusTapOffset = null
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val isVideoMode = cameraState.captureMode == CaptureMode.VIDEO
    // Bind CameraX whenever lensFacing, photo/video mode switch, video quality, stabilization, or permission changes
    LaunchedEffect(
        hasCameraPermission,
        cameraState.lensFacing,
        isVideoMode,
        exportSettings.videoQualityMode,
        exportSettings.enableStabilization
    ) {
        if (hasCameraPermission) {
            viewModel.cameraController.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                lensFacing = cameraState.lensFacing,
                flashMode = cameraState.flashMode,
                videoMode = isVideoMode,
                videoQualityMode = exportSettings.videoQualityMode,
                enableStabilization = exportSettings.enableStabilization,
                onCapabilitiesReady = { caps -> viewModel.onCapabilitiesUpdated(caps) },
                onError = { /* Handled gracefully via UI state if needed */ }
            )
        }
    }

    // Apply real-time LUT ColorMatrix preview on GPU TextureView (API 31+)
    LaunchedEffect(cameraState.previewColorMatrix, activeLut) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (activeLut != null) {
                val cm = android.graphics.ColorMatrix(cameraState.previewColorMatrix.values)
                previewView.setRenderEffect(
                    RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
                )
            } else {
                previewView.setRenderEffect(null)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cameraController.unbind()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        if (!hasCameraPermission) {
            // Permission Prompt State
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .windowInsetsPadding(WindowInsets.statusBars),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(PixelBlue.copy(alpha = 0.15f))
                        .border(1.5.dp, PixelBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = PixelBlue,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.camera_permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.camera_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                    modifier = Modifier.testTag("grant_camera_permission_button")
                ) {
                    Text(stringResource(R.string.grant_permission))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenStudiosHub,
                    colors = ButtonDefaults.buttonColors(containerColor = SlateCard, contentColor = TextPrimary),
                    modifier = Modifier.testTag("open_studios_no_cam_button")
                ) {
                    Text("Open AI & LUT Studios")
                }
            }
        } else {
            // Live Viewfinder with Digital-Crop scaling (up to 26x) + tap to focus
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            focusTapOffset = offset
                            viewModel.cameraController.tapToFocus(previewView, offset.x, offset.y)
                        }
                    }
            ) {
                val digitalScale = cameraState.zoomTelemetry.digitalCropFactor.coerceIn(1f, 6.5f)
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = digitalScale
                            scaleY = digitalScale
                        }
                )

                // Subtle LUT color atmosphere fallback for Android 10-11 (API 29-30) where RenderEffect is unavailable
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && activeLut != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(activeLut!!.accentHex).copy(alpha = 0.11f * activeLutIntensity))
                    )
                }

                // 3x3 Rule-of-Thirds Grid Overlay
                if (cameraState.showGrid) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineColor = Color.White.copy(alpha = 0.22f)
                        val w = size.width
                        val h = size.height
                        drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), 1.5f)
                        drawLine(lineColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), 1.5f)
                        drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), 1.5f)
                        drawLine(lineColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), 1.5f)
                    }
                }

                // Focus Reticle
                focusTapOffset?.let { tap ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = PixelBlue,
                            radius = 34.dp.toPx(),
                            center = tap,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // TOP CONTROLS BAR (Status bar safe)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.cycleFlashMode() },
                            modifier = Modifier.testTag("flash_toggle_button")
                        ) {
                            val flashIcon = when (cameraState.flashMode) {
                                ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
                                ImageCapture.FLASH_MODE_AUTO -> Icons.Default.FlashAuto
                                else -> Icons.Default.FlashOff
                            }
                            Icon(
                                imageVector = flashIcon,
                                contentDescription = stringResource(R.string.cd_flash_toggle),
                                tint = if (cameraState.flashMode == ImageCapture.FLASH_MODE_OFF) TextPrimary else GoldHdr
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleGrid() },
                            modifier = Modifier.testTag("grid_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (cameraState.showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                                contentDescription = "Toggle viewfinder grid",
                                tint = if (cameraState.showGrid) PixelBlue else TextSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeLut != null) {
                            TelemetryBadge(
                                text = "${activeLut!!.name} ${(activeLutIntensity * 100).toInt()}%",
                                color = Color(activeLut!!.accentHex),
                                containerColor = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .clickable { showLutPickerSheet = true }
                                    .testTag("top_active_lut_badge")
                            )
                        } else if (exportSettings.enableUltraHdr) {
                            TelemetryBadge(
                                text = "HDR+",
                                color = GoldHdr,
                                containerColor = Color.Black.copy(alpha = 0.65f)
                            )
                        }
                        val resTag = if (cameraState.captureMode == CaptureMode.VIDEO) {
                            exportSettings.videoQualityMode.shortLabel
                        } else {
                            when (exportSettings.exportResolution) {
                                com.example.data.ExportResolution.ORIGINAL -> "NATIVE"
                                com.example.data.ExportResolution.UPSCALE_4K -> "4K SR"
                                com.example.data.ExportResolution.UPSCALE_8K -> "8K SR"
                            }
                        }
                        TelemetryBadge(
                            text = resTag,
                            color = PixelBlue,
                            containerColor = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.clickable { onOpenSettings() }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenStudiosHub,
                            modifier = Modifier.testTag("studios_hub_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Open Pro AI and LUT Studios",
                                tint = CyanAccent
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("export_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Export Quality Settings",
                                tint = TextPrimary
                            )
                        }
                    }
                }

                // Live Zoom & Sensor Identification Pill (or Video Recording Status)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (cameraState.isRecordingVideo) {
                        val mb = cameraState.recordingBytes / (1024f * 1024f)
                        val mins = cameraState.recordingDurationSec / 60
                        val secs = cameraState.recordingDurationSec % 60
                        TelemetryBadge(
                            text = String.format(
                                Locale.US,
                                "● REC %02d:%02d · %.1f MB · %s",
                                mins,
                                secs,
                                mb,
                                exportSettings.videoQualityMode.shortLabel
                            ),
                            color = RecordRed,
                            containerColor = Color.Black.copy(alpha = 0.85f)
                        )
                    } else {
                        val zoomColor = when (cameraState.zoomTelemetry.zoomType) {
                            ZoomType.OPTICAL -> OpticalGreen
                            ZoomType.HYBRID -> PixelBlue
                            ZoomType.DIGITAL_AI_SR -> GoldHdr
                        }
                        TelemetryBadge(
                            text = String.format(
                                Locale.US,
                                "%.1fx %s · %s",
                                cameraState.requestedZoom,
                                cameraState.zoomTelemetry.zoomType.badge,
                                cameraState.zoomTelemetry.explanation
                            ),
                            color = zoomColor,
                            containerColor = Color.Black.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            // Center Sparkling Diamond VFX Processing HUD
            AnimatedVisibility(
                visible = cameraState.isCapturingOrProcessing && cameraState.captureProgress != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    cameraState.captureProgress?.let { prog ->
                        ProcessingHudCard(
                            progress = prog,
                            onCancel = { viewModel.cancelCaptureProcessing() }
                        )
                    }
                }
            }

            // Toast / Status Banner above bottom controls
            AnimatedVisibility(
                visible = cameraState.statusMessage != null && !cameraState.isCapturingOrProcessing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 265.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface.copy(alpha = 0.92f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PixelBlue)
                ) {
                    Text(
                        text = cameraState.statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // BOTTOM CONTROLS DOCK (Navigation bar safe)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 8.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dedicated Luts Manu Mode Panel (select category/LUT + intensity, then tap Shutter right below)
                AnimatedVisibility(visible = cameraState.captureMode == CaptureMode.LUTS_MANU) {
                    LutsManuModePanel(
                        allLuts = allLuts,
                        categories = categories,
                        activeLut = activeLut,
                        intensity = activeLutIntensity,
                        onSelectLut = { viewModel.selectLut(it) },
                        onIntensityChange = { viewModel.setLutIntensity(it) },
                        onOpenFullSheet = { showLutPickerSheet = true },
                        onOpenImport = onOpenLutImport
                    )
                }

                // Video quality quick switcher when in Video mode
                if (cameraState.captureMode == CaptureMode.VIDEO && !cameraState.isRecordingVideo) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        VideoQualityMode.entries.forEach { mode ->
                            val selected = exportSettings.videoQualityMode == mode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) PixelBlue else SlateCard,
                                modifier = Modifier
                                    .clickable { viewModel.setVideoQualityMode(mode) }
                                    .testTag("video_quality_${mode.name}")
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) AmoledBlack else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Expandable Smooth 0.6x..26x Zoom Slider
                AnimatedVisibility(visible = showZoomSlider) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("0.6x", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Slider(
                            value = cameraState.requestedZoom,
                            onValueChange = { viewModel.applyZoom(it) },
                            valueRange = 0.6f..26.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = PixelBlue,
                                activeTrackColor = PixelBlue,
                                inactiveTrackColor = SubtleOutline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("smooth_zoom_slider")
                        )
                        Text("26x", style = MaterialTheme.typography.labelSmall, color = GoldHdr)
                    }
                }

                // Zoom Quick Pills: 0.6x, 1x, 2x, 5x, 10x, 26x
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val zoomPresets = listOf(0.6f, 1.0f, 2.0f, 5.0f, 10.0f, 26.0f)
                    zoomPresets.forEach { z ->
                        val isSelected = kotlin.math.abs(cameraState.requestedZoom - z) < 0.25f
                        val label = if (z == 0.6f) ".6x" else "${z.toInt()}x"
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) PixelBlue else Color.Black.copy(alpha = 0.6f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) PixelBlue else SubtleOutline
                            ),
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(38.dp)
                                .clickable { viewModel.applyZoom(z) }
                                .testTag("zoom_pill_$label")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) AmoledBlack else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { showZoomSlider = !showZoomSlider },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("toggle_zoom_slider_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Smooth zoom slider",
                            tint = if (showZoomSlider) PixelBlue else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Quick LUT Carousel Strip (shown outside Luts Manu mode since Luts Manu shows the expanded panel)
                if (cameraState.captureMode != CaptureMode.LUTS_MANU) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PixelBlue.copy(alpha = 0.18f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, PixelBlue),
                                modifier = Modifier
                                    .clickable { showLutPickerSheet = true }
                                    .testTag("camera_open_lut_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Collections,
                                        contentDescription = "Select LUT or XML preset",
                                        tint = PixelBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("LUTs (${allLuts.size})", style = MaterialTheme.typography.labelSmall, color = PixelBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        item {
                            LutQuickChip(
                                name = "Natural Off",
                                selected = activeLut == null,
                                accent = TextSecondary,
                                onClick = { viewModel.selectLut(null) },
                                testTag = "lut_chip_none"
                            )
                        }
                        items(allLuts, key = { it.id }) { lut ->
                            LutQuickChip(
                                name = lut.name,
                                selected = activeLut?.id == lut.id,
                                accent = Color(lut.accentHex),
                                onClick = { viewModel.selectLut(lut) },
                                testTag = "lut_chip_${lut.id}"
                            )
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SlateCard,
                                border = androidx.compose.foundation.BorderStroke(1.dp, PixelBlue.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .clickable { onOpenLutImport() }
                                    .testTag("lut_chip_import")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ColorLens,
                                        contentDescription = null,
                                        tint = PixelBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+ LUT/XML", style = MaterialTheme.typography.labelSmall, color = PixelBlue)
                                }
                            }
                        }
                    }
                }

                // Mode Switcher Row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    items(CaptureMode.entries, key = { it.name }) { mode ->
                        val active = cameraState.captureMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) PixelBlue.copy(alpha = 0.20f) else Color.Transparent,
                            border = if (active) androidx.compose.foundation.BorderStroke(1.dp, PixelBlue.copy(alpha = 0.6f)) else null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.setCaptureMode(mode) }
                                .testTag("mode_${mode.name}")
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) PixelBlue else TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Main Shutter Bar: Gallery Thumbnail - Shutter / Record - Camera Flip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gallery Preview Button
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(SlateCard)
                            .border(1.5.dp, SubtleOutline, CircleShape)
                            .clickable { onOpenGallery() }
                            .testTag("camera_gallery_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cameraState.lastSavedUri != null) {
                            AsyncImage(
                                model = cameraState.lastSavedUri,
                                contentDescription = stringResource(R.string.cd_open_gallery),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_open_gallery),
                                tint = TextPrimary
                            )
                        }
                    }

                    // Hero Capture / Record Shutter
                    val isVideoMode = cameraState.captureMode == CaptureMode.VIDEO
                    val isRec = cameraState.isRecordingVideo
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .border(
                                3.dp,
                                if (isVideoMode) RecordRed else Color.White,
                                CircleShape
                            )
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isRec -> RecordRed
                                    isVideoMode -> RecordRed.copy(alpha = 0.9f)
                                    else -> Color.White
                                }
                            )
                            .clickable(enabled = !cameraState.isCapturingOrProcessing) {
                                if (isVideoMode) {
                                    if (!hasAudioPermission) {
                                        permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    }
                                    viewModel.toggleVideoRecording(hasAudioPermission)
                                } else {
                                    viewModel.capturePhoto()
                                }
                            }
                            .testTag("shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRec) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = stringResource(R.string.cd_record_video),
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        } else if (isVideoMode) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = stringResource(R.string.cd_record_video),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Switch Camera Lens
                    IconButton(
                        onClick = { viewModel.toggleLensFacing() },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(SlateCard)
                            .border(1.dp, SubtleOutline, CircleShape)
                            .testTag("switch_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = stringResource(R.string.cd_switch_camera),
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // Full In-Camera LUT & XML Selector Modal Sheet
        if (showLutPickerSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            var selectedCatFilter by remember { mutableStateOf("All") }
            val prioritizedCategories = remember(categories) {
                val priorityOrder = listOf("LMC XML Configs", "Rural HDR", "Imported")
                categories.sortedBy { cat ->
                    val idx = priorityOrder.indexOf(cat.name)
                    if (idx >= 0) idx else 100
                }
            }
            val filteredSheetLuts = remember(allLuts, selectedCatFilter) {
                val base = when (selectedCatFilter) {
                    "All" -> allLuts
                    "My Pack" -> allLuts.filter {
                        it.category == "LMC XML Configs" || it.category == "Rural HDR" || !it.isBuiltIn
                    }
                    "Favorites" -> allLuts.filter { it.isFavorite }
                    else -> allLuts.filter { it.category == selectedCatFilter }
                }
                base.sortedByDescending { lut ->
                    val packBoost = if (lut.category == "LMC XML Configs" || lut.category == "Rural HDR" || !lut.isBuiltIn) 10_000L else 0L
                    packBoost + lut.createdAt
                }
            }
            ModalBottomSheet(
                onDismissRequest = { showLutPickerSheet = false },
                sheetState = sheetState,
                containerColor = ObsidianSurface,
                contentColor = TextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Select LUT / XML & Shoot", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = activeLut?.let { "Active: ${it.name} (${(activeLutIntensity * 100).toInt()}%)" } ?: "No LUT selected (Natural sensor)",
                                style = MaterialTheme.typography.labelSmall,
                                color = PixelBlue
                            )
                        }
                        Button(
                            onClick = {
                                showLutPickerSheet = false
                                onOpenLutImport()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("sheet_import_lut_button")
                        ) {
                            Text("+ Import .CUBE/.XML", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (activeLut != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Intensity", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Slider(
                                value = activeLutIntensity,
                                onValueChange = { viewModel.setLutIntensity(it) },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PixelBlue,
                                    activeTrackColor = PixelBlue,
                                    inactiveTrackColor = SubtleOutline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text("${(activeLutIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = PixelBlue, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCatFilter == "All",
                                onClick = { selectedCatFilter = "All" },
                                label = { Text("All (${allLuts.size})") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedCatFilter == "My Pack",
                                onClick = { selectedCatFilter = "My Pack" },
                                label = { Text("My File Pack") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedCatFilter == "Favorites",
                                onClick = { selectedCatFilter = "Favorites" },
                                label = { Text("Favorites") }
                            )
                        }
                        items(prioritizedCategories, key = { it.name }) { cat ->
                            FilterChip(
                                selected = selectedCatFilter == cat.name,
                                onClick = { selectedCatFilter = cat.name },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PixelBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = PixelBlue
                                )
                            )
                        }
                    }

                    androidx.compose.foundation.lazy.LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (activeLut == null) PixelBlue.copy(alpha = 0.16f) else SlateCard,
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (activeLut == null) PixelBlue else SubtleOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectLut(null)
                                        showLutPickerSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Natural Off (No LUT)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    if (activeLut == null) {
                                        TelemetryBadge(text = "ACTIVE", color = PixelBlue, containerColor = AmoledBlack)
                                    }
                                }
                            }
                        }
                        items(filteredSheetLuts, key = { it.id }) { lut ->
                            val selected = activeLut?.id == lut.id
                            val accent = Color(lut.accentHex)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) accent.copy(alpha = 0.16f) else SlateCard,
                                border = androidx.compose.foundation.BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else SubtleOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectLut(lut)
                                        showLutPickerSheet = false
                                    }
                                    .testTag("sheet_lut_item_${lut.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(lut.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            Text(lut.category, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    }
                                    TelemetryBadge(
                                        text = if (selected) "READY TO SHOOT" else "SELECT",
                                        color = if (selected) OpticalGreen else accent,
                                        containerColor = AmoledBlack
                                    )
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
private fun LutsManuModePanel(
    allLuts: List<LutEntity>,
    categories: List<com.example.data.LutCategoryEntity>,
    activeLut: LutEntity?,
    intensity: Float,
    onSelectLut: (LutEntity?) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onOpenFullSheet: () -> Unit,
    onOpenImport: () -> Unit
) {
    val myPackLuts = remember(allLuts) {
        allLuts.filter {
            it.category == "LMC XML Configs" || it.category == "Rural HDR" || !it.isBuiltIn
        }.sortedByDescending { it.createdAt }
    }
    val orderedCategories = remember(categories) {
        val priorityOrder = listOf("LMC XML Configs", "Rural HDR", "Imported")
        categories.sortedBy { cat ->
            val idx = priorityOrder.indexOf(cat.name)
            if (idx >= 0) idx else 100
        }
    }

    var selectedCategory by remember { mutableStateOf("My Pack") }
    val visibleLuts = remember(allLuts, myPackLuts, selectedCategory) {
        when (selectedCategory) {
            "My Pack" -> myPackLuts.ifEmpty { allLuts }
            "All" -> allLuts.sortedByDescending { lut ->
                val packBoost = if (lut.category == "LMC XML Configs" || lut.category == "Rural HDR" || !lut.isBuiltIn) 10_000L else 0L
                packBoost + lut.createdAt
            }
            "Favorites" -> allLuts.filter { it.isFavorite }
            else -> allLuts.filter { it.category == selectedCategory }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface.copy(alpha = 0.94f),
        border = androidx.compose.foundation.BorderStroke(1.dp, PixelBlue.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("luts_manu_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = null,
                        tint = PixelBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Luts Manu",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (activeLut == null) PixelBlue else SlateCard,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (activeLut == null) PixelBlue else SubtleOutline
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectLut(null) }
                            .testTag("luts_manu_none")
                    ) {
                        Text(
                            text = "Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeLut == null) AmoledBlack else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SlateCard,
                        border = androidx.compose.foundation.BorderStroke(1.dp, SubtleOutline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenFullSheet() }
                            .testTag("luts_manu_browse_all")
                    ) {
                        Text(
                            text = "All (${allLuts.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PixelBlue.copy(alpha = 0.20f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PixelBlue),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenImport() }
                            .testTag("luts_manu_import_button")
                    ) {
                        Text(
                            text = "+ Import",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelBlue,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Category Filter Strip (My Pack 16 first so user-uploaded XML & Rural HDR files are front & center)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    LutsManuFilterChip(
                        label = "My Pack (${myPackLuts.size})",
                        selected = selectedCategory == "My Pack",
                        onClick = { selectedCategory = "My Pack" }
                    )
                }
                item {
                    LutsManuFilterChip(
                        label = "All (${allLuts.size})",
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" }
                    )
                }
                item {
                    LutsManuFilterChip(
                        label = "Favorites",
                        selected = selectedCategory == "Favorites",
                        onClick = { selectedCategory = "Favorites" }
                    )
                }
                items(orderedCategories, key = { it.name }) { cat ->
                    LutsManuFilterChip(
                        label = cat.name,
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name }
                    )
                }
            }

            // 2-Row Selectable LUT Cards Grid for instant side-by-side browsing above the shutter
            LazyHorizontalGrid(
                rows = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                gridItems(visibleLuts, key = { it.id }) { lut ->
                    val isSelected = activeLut?.id == lut.id
                    val accent = Color(lut.accentHex)
                    val tagLabel = when (lut.category) {
                        "LMC XML Configs" -> "XML LUT"
                        "Rural HDR" -> "Rural HDR"
                        else -> lut.category
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) accent.copy(alpha = 0.28f) else SlateCard,
                        border = androidx.compose.foundation.BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) accent else SubtleOutline
                        ),
                        modifier = Modifier
                            .width(142.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectLut(lut) }
                            .testTag("luts_manu_item_${lut.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lut.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = tagLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) accent else TextSecondary.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Inline Intensity Slider when a LUT is active
            if (activeLut != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Strength",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Slider(
                        value = intensity,
                        onValueChange = onIntensityChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = PixelBlue,
                            activeTrackColor = PixelBlue,
                            inactiveTrackColor = SubtleOutline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .padding(horizontal = 8.dp)
                            .testTag("luts_manu_intensity_slider")
                    )
                    Text(
                        text = "${(intensity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LutsManuFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) PixelBlue else SlateCard,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) AmoledBlack else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun LutQuickChip(
    name: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else SlateCard.copy(alpha = 0.85f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) accent else SubtleOutline
        ),
        modifier = Modifier
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
