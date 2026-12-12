package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.SuperResScale
import com.example.ui.CaptureMode
import com.example.ui.LmcCameraViewModel
import com.example.ui.components.BeforeAfterComparisonView
import com.example.ui.components.ProSliderRow
import com.example.ui.components.ProcessingHudCard
import com.example.ui.components.StudioScaffold
import com.example.ui.components.TelemetryBadge
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.GoldHdr
import com.example.ui.theme.OpticalGreen
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SuperZoomStudioScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit,
    onLaunchZoomCamera: () -> Unit
) {
    val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val adjustments by viewModel.adjustments.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.loadStudioPhoto(uri)
    }

    val caps = cameraState.capabilities

    StudioScaffold(
        title = "Super Zoom Studio",
        subtitle = "26x Hybrid Zoom • Optical Telemetry & AI SR",
        onBack = onBack
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hardware Lens Telemetry Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, PixelBlue.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Hardware Camera Telemetry", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        TelemetryBadge(
                            text = if (caps.supportsOpticalStabilization) "OIS ACTIVE" else "EIS / DIGITAL",
                            color = if (caps.supportsOpticalStabilization) OpticalGreen else GoldHdr,
                            containerColor = AmoledBlack
                        )
                    }
                    Text(
                        text = "Hardware Zoom Range: ${String.format(Locale.US, "%.1fx – %.1fx", caps.minZoomRatio, caps.hardwareMaxZoomRatio)} • Lenses: ${caps.focalLengthsText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "26x Mode uses physical telephoto lenses where available (${if (caps.hasTelephotoOptical) "detected" else "single main sensor"}), hardware Camera2 zoom up to ${String.format(Locale.US, "%.1fx", caps.hardwareMaxZoomRatio)}, and computational ROI crop + AI Super Resolution up to 26x.",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelBlue
                    )
                }
            }

            BeforeAfterComparisonView(
                beforeBitmap = studioState.beforePreview,
                afterBitmap = studioState.afterPreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ZoomIn, contentDescription = null, tint = OpticalGreen, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Select a zoomed photo or shoot at 26x", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                            modifier = Modifier.testTag("zoom_studio_pick_photo")
                        ) {
                            Text("Pick Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.setCaptureMode(CaptureMode.SUPER_ZOOM)
                                onLaunchZoomCamera()
                            },
                            border = BorderStroke(1.dp, OpticalGreen),
                            modifier = Modifier.testTag("zoom_studio_launch_camera")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = OpticalGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("26x Camera", color = OpticalGreen)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProSliderRow(
                        label = "Zoom ROI Crop Magnification",
                        value = studioState.zoomCropBoost,
                        valueRange = 1f..6f,
                        displayValue = String.format(Locale.US, "%.1fx Crop + AI SR", studioState.zoomCropBoost),
                        onValueChange = { viewModel.setStudioZoomCropBoost(it) },
                        testTag = "zoom_studio_crop_slider"
                    )
                    ProSliderRow(
                        label = "Noise Reduction",
                        value = adjustments.denoise,
                        displayValue = "${(adjustments.denoise * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(denoise = it)) },
                        testTag = "zoom_studio_denoise_slider"
                    )
                    ProSliderRow(
                        label = "Detail Preservation",
                        value = adjustments.detailEnhancement,
                        displayValue = "${(adjustments.detailEnhancement * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(detailEnhancement = it)) },
                        testTag = "zoom_studio_detail_slider"
                    )
                    ProSliderRow(
                        label = "Sharpening Intensity",
                        value = adjustments.sharpness,
                        displayValue = "${(adjustments.sharpness * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(sharpness = it)) },
                        testTag = "zoom_studio_sharpness_slider"
                    )
                }
            }

            if (studioState.isProcessing && studioState.progress != null) {
                ProcessingHudCard(progress = studioState.progress!!, onCancel = { viewModel.cancelStudioProcessing() })
            }

            studioState.statusMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall, color = OpticalGreen)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Photo", color = TextPrimary)
                }
                Button(
                    onClick = {
                        viewModel.exportStudioPhoto(
                            applyLut = true,
                            overrideScale = SuperResScale.X4,
                            overrideCropFactor = studioState.zoomCropBoost
                        )
                    },
                    enabled = studioState.selectedPhotoUri != null && !studioState.isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("zoom_studio_export_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Enhance & Save")
                }
            }
        }
    }
}

@Composable
fun AiEnhanceStudioScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit
) {
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val adjustments by viewModel.adjustments.collectAsStateWithLifecycle()
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.loadStudioPhoto(uri)
    }

    StudioScaffold(
        title = "AI Enhance Studio",
        subtitle = "Super Resolution 2x / 4x / 8x • Deblur & Low-Light",
        onBack = onBack
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Honest Computational Reconstruction Disclosure
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldHdr.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, GoldHdr.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = GoldHdr, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.upscale_disclosure),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            BeforeAfterComparisonView(
                beforeBitmap = studioState.beforePreview,
                afterBitmap = studioState.afterPreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = PixelBlue, modifier = Modifier.size(42.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Select a photo for Super Resolution", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                        modifier = Modifier.testTag("ai_enhance_pick_photo")
                    ) {
                        Text("Select Photo")
                    }
                }
            }

            // Enlargement Scale Selector (1x / 2x / 4x / 8x)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enlargement Factor", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        if (exportSettings.lowMemoryMode && studioState.superResScale == SuperResScale.X8) {
                            TelemetryBadge(text = "3GB RAM SAFE CAP", color = GoldHdr, containerColor = AmoledBlack)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SuperResScale.entries.forEach { scale ->
                            val selected = studioState.superResScale == scale
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setStudioSuperResScale(scale) },
                                label = { Text(scale.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PixelBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = PixelBlue
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_scale_${scale.name}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Face Detail Preservation", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Protects skin smoothness while sharpening eyes & hair", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = adjustments.faceDetailBoost,
                            onCheckedChange = { viewModel.updateAdjustments(adjustments.copy(faceDetailBoost = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = AmoledBlack, checkedTrackColor = PixelBlue),
                            modifier = Modifier.testTag("ai_face_detail_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Low-Light Enhancement", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text("Lifts dark shadows & suppresses chroma noise", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Switch(
                            checked = adjustments.lowLightBoost,
                            onCheckedChange = { viewModel.updateAdjustments(adjustments.copy(lowLightBoost = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = AmoledBlack, checkedTrackColor = PixelBlue),
                            modifier = Modifier.testTag("ai_low_light_switch")
                        )
                    }

                    ProSliderRow(
                        label = "Detail Enhancement",
                        value = adjustments.detailEnhancement,
                        displayValue = "${(adjustments.detailEnhancement * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(detailEnhancement = it)) },
                        testTag = "ai_detail_slider"
                    )
                    ProSliderRow(
                        label = "Image Deblurring",
                        value = adjustments.deblur,
                        displayValue = "${(adjustments.deblur * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(deblur = it)) },
                        testTag = "ai_deblur_slider"
                    )
                    ProSliderRow(
                        label = "Texture Preservation",
                        value = adjustments.texture,
                        displayValue = "${(adjustments.texture * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(texture = it)) },
                        testTag = "ai_texture_slider"
                    )
                    ProSliderRow(
                        label = "Noise Reduction",
                        value = adjustments.denoise,
                        displayValue = "${(adjustments.denoise * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(denoise = it)) },
                        testTag = "ai_denoise_slider"
                    )
                }
            }

            if (studioState.isProcessing && studioState.progress != null) {
                ProcessingHudCard(progress = studioState.progress!!, onCancel = { viewModel.cancelStudioProcessing() })
            }

            studioState.statusMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall, color = OpticalGreen)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Pick Photo", color = TextPrimary)
                }
                Button(
                    onClick = { viewModel.exportStudioPhoto(applyLut = false) },
                    enabled = studioState.selectedPhotoUri != null && !studioState.isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = PixelBlue, contentColor = AmoledBlack),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("ai_enhance_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save ${studioState.superResScale.label} Copy")
                }
            }
        }
    }
}

@Composable
fun UltraHdrStudioScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit
) {
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val adjustments by viewModel.adjustments.collectAsStateWithLifecycle()
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.loadStudioPhoto(uri)
    }

    val gainmapSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    StudioScaffold(
        title = "Ultra HDR & Pro Studio",
        subtitle = if (gainmapSupported) "Android 14+ Gainmap Ultra HDR Supported" else "HDR Tone-Mapping Active (Android ${Build.VERSION.RELEASE})",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { viewModel.resetAdjustments() },
                modifier = Modifier.testTag("ultra_hdr_reset_button")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Reset adjustments", tint = TextPrimary)
            }
        }
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BeforeAfterComparisonView(
                beforeBitmap = studioState.beforePreview,
                afterBitmap = studioState.afterPreview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Pick a photo for Ultra HDR & 9 Pro Controls", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldHdr, contentColor = AmoledBlack),
                        modifier = Modifier.testTag("ultra_hdr_pick_photo")
                    ) {
                        Text("Select Photo")
                    }
                }
            }

            // Ultra HDR Recovery & Gainmap Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, GoldHdr.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ultra HDR Gainmap Export", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = if (gainmapSupported) "Embeds HDR Gainmap into JPEG" else "Applies wide dynamic range HDR tone curve",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = exportSettings.enableUltraHdr,
                            onCheckedChange = { viewModel.updateExportSettings(exportSettings.copy(enableUltraHdr = it)) },
                            colors = SwitchDefaults.colors(checkedThumbColor = AmoledBlack, checkedTrackColor = GoldHdr),
                            modifier = Modifier.testTag("ultra_hdr_toggle")
                        )
                    }

                    ProSliderRow(
                        label = "Highlight Recovery",
                        value = adjustments.highlightRecovery,
                        displayValue = "${(adjustments.highlightRecovery * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(highlightRecovery = it)) },
                        testTag = "hdr_highlight_recovery_slider"
                    )
                    ProSliderRow(
                        label = "Shadow Recovery",
                        value = adjustments.shadowRecovery,
                        displayValue = "${(adjustments.shadowRecovery * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(shadowRecovery = it)) },
                        testTag = "hdr_shadow_recovery_slider"
                    )
                }
            }

            // All 9 Advanced Photo Settings
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Advanced Photo Settings", style = MaterialTheme.typography.titleSmall, color = PixelBlue)

                    ProSliderRow(
                        label = "Sharpness",
                        value = adjustments.sharpness,
                        displayValue = "${(adjustments.sharpness * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(sharpness = it)) },
                        testTag = "adv_sharpness"
                    )
                    ProSliderRow(
                        label = "Clarity",
                        value = adjustments.clarity,
                        displayValue = "${(adjustments.clarity * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(clarity = it)) },
                        testTag = "adv_clarity"
                    )
                    ProSliderRow(
                        label = "Texture",
                        value = adjustments.texture,
                        displayValue = "${(adjustments.texture * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(texture = it)) },
                        testTag = "adv_texture"
                    )
                    ProSliderRow(
                        label = "Denoise",
                        value = adjustments.denoise,
                        displayValue = "${(adjustments.denoise * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(denoise = it)) },
                        testTag = "adv_denoise"
                    )
                    ProSliderRow(
                        label = "Contrast",
                        value = adjustments.contrast,
                        valueRange = -1f..1f,
                        displayValue = "${(adjustments.contrast * 100).roundToInt()}",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(contrast = it)) },
                        testTag = "adv_contrast"
                    )
                    ProSliderRow(
                        label = "Saturation",
                        value = adjustments.saturation,
                        valueRange = -1f..1f,
                        displayValue = "${(adjustments.saturation * 100).roundToInt()}",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(saturation = it)) },
                        testTag = "adv_saturation"
                    )
                    ProSliderRow(
                        label = "Color Temperature",
                        value = adjustments.temperature,
                        valueRange = -1f..1f,
                        displayValue = if (adjustments.temperature >= 0) "+${(adjustments.temperature * 100).roundToInt()} Warm" else "${(adjustments.temperature * 100).roundToInt()} Cool",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(temperature = it)) },
                        testTag = "adv_temperature"
                    )
                    ProSliderRow(
                        label = "Vibrance",
                        value = adjustments.vibrance,
                        valueRange = -1f..1f,
                        displayValue = "${(adjustments.vibrance * 100).roundToInt()}",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(vibrance = it)) },
                        testTag = "adv_vibrance"
                    )
                    ProSliderRow(
                        label = "Detail Enhancement",
                        value = adjustments.detailEnhancement,
                        displayValue = "${(adjustments.detailEnhancement * 100).roundToInt()}%",
                        onValueChange = { viewModel.updateAdjustments(adjustments.copy(detailEnhancement = it)) },
                        testTag = "adv_detail"
                    )
                }
            }

            if (studioState.isProcessing && studioState.progress != null) {
                ProcessingHudCard(progress = studioState.progress!!, onCancel = { viewModel.cancelStudioProcessing() })
            }

            studioState.statusMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall, color = OpticalGreen)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, SubtleOutline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Pick Photo", color = TextPrimary)
                }
                Button(
                    onClick = { viewModel.exportStudioPhoto(applyLut = true, overrideUltraHdr = exportSettings.enableUltraHdr) },
                    enabled = studioState.selectedPhotoUri != null && !studioState.isProcessing,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldHdr, contentColor = AmoledBlack),
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("ultra_hdr_save_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Ultra HDR Copy", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
