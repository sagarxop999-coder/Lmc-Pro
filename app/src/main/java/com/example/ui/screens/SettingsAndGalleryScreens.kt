package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.ExportResolution
import com.example.data.SavedMediaItem
import com.example.data.VideoQualityMode
import com.example.ui.LmcCameraViewModel
import com.example.ui.components.ProSliderRow
import com.example.ui.components.StudioScaffold
import com.example.ui.components.TelemetryBadge
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldHdr
import com.example.ui.theme.OpticalGreen
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun ExportSettingsScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.exportSettings.collectAsStateWithLifecycle()
    val cameraState by viewModel.cameraState.collectAsStateWithLifecycle()
    val caps = cameraState.capabilities
    val totalRamGb = viewModel.settingsRepo.totalRamGb
    val gainmapSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    StudioScaffold(
        title = "Export Quality Settings",
        subtitle = String.format(Locale.US, "Device RAM: %.1f GB • Android %s", totalRamGb, Build.VERSION.RELEASE),
        onBack = onBack
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo Output Resolution (Native vs AI-Upscaled clearly distinguished)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Photo Output Resolution", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = "Native sensor resolution captures exact sensor pixels; 4K/8K modes apply computational AI Super Resolution upscaling.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    ExportResolution.entries.forEach { res ->
                        val selected = settings.exportResolution == res
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.updateExportSettings(settings.copy(exportResolution = res)) }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("export_res_${res.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { viewModel.updateExportSettings(settings.copy(exportResolution = res)) },
                                colors = RadioButtonDefaults.colors(selectedColor = PixelBlue)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = if (res.isUpscaled) "AI-Upscaled computational reconstruction" else "Native hardware camera sensor pixels",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (res.isUpscaled) GoldHdr else OpticalGreen
                                )
                            }
                        }
                    }

                    ProSliderRow(
                        label = "Maximum Quality JPEG",
                        value = settings.jpegQuality.toFloat(),
                        valueRange = 75f..100f,
                        displayValue = "${settings.jpegQuality}%",
                        onValueChange = { viewModel.updateExportSettings(settings.copy(jpegQuality = it.toInt())) },
                        testTag = "export_jpeg_quality_slider"
                    )
                }
            }

            // Format & Gallery Behavior Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Formats & Gallery Output", style = MaterialTheme.typography.titleSmall, color = TextPrimary)

                    SettingsToggleRow(
                        title = "Ultra HDR Support",
                        subtitle = if (gainmapSupported) "Embeds Android 14+ Gainmap in JPEG" else "HDR tone mapping active (Gainmap requires Android 14+)",
                        checked = settings.enableUltraHdr,
                        onCheckedChange = { viewModel.updateExportSettings(settings.copy(enableUltraHdr = it)) },
                        testTag = "settings_ultra_hdr_switch"
                    )

                    SettingsToggleRow(
                        title = "RAW / DNG Sensor Capture",
                        subtitle = if (caps.supportsRawDng) "Hardware RAW_SENSOR supported by rear lens" else "Not supported by this device's camera sensor",
                        checked = settings.enableRawDng && caps.supportsRawDng,
                        enabled = caps.supportsRawDng,
                        onCheckedChange = { viewModel.updateExportSettings(settings.copy(enableRawDng = it)) },
                        testTag = "settings_raw_dng_switch"
                    )

                    SettingsToggleRow(
                        title = "Single Enhanced Photo in Gallery",
                        subtitle = "When ON, LUT shots save only 1 clean enhanced photo to Gallery (no duplicate raw clutter)",
                        checked = !settings.keepOriginalOnCapture,
                        onCheckedChange = { singleOnly ->
                            viewModel.updateExportSettings(settings.copy(keepOriginalOnCapture = !singleOnly))
                        },
                        testTag = "settings_single_photo_switch"
                    )
                }
            }

            // Video Resolution & Bitrate Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, SubtleOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Video Quality & Bitrate", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        TelemetryBadge(
                            text = if (caps.supports4kVideo) "4K HW SUPPORTED" else "1080P HW FALLBACK",
                            color = if (caps.supports4kVideo) OpticalGreen else GoldHdr,
                            containerColor = AmoledBlack
                        )
                    }
                    VideoQualityMode.entries.forEach { mode ->
                        val selected = settings.videoQualityMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.setVideoQualityMode(mode) }
                                .padding(vertical = 4.dp)
                                .testTag("settings_vid_${mode.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { viewModel.setVideoQualityMode(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = PixelBlue)
                            )
                            Column {
                                Text(mode.label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                Text(
                                    text = "${mode.targetBitrateBps / 1_000_000} Mbps high-bitrate encoding (auto-adapts cleanly on low-end encoders)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    SettingsToggleRow(
                        title = "Optical / Electronic Stabilization",
                        subtitle = if (caps.supportsVideoStabilization) "Hardware stabilization enabled for zoom & video" else "Standard camera stabilization",
                        checked = settings.enableStabilization,
                        onCheckedChange = { viewModel.updateExportSettings(settings.copy(enableStabilization = it)) },
                        testTag = "settings_stabilization_switch"
                    )
                }
            }

            // 3GB RAM Performance Protection Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("3GB RAM Low-Memory Engine", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
                    }
                    SettingsToggleRow(
                        title = "Low-Memory Safe Mode",
                        subtitle = "Uses smaller 192px tiled strips & caps buffers safely to prevent crashes on 3GB RAM devices.",
                        checked = settings.lowMemoryMode,
                        onCheckedChange = { viewModel.updateExportSettings(settings.copy(lowMemoryMode = it)) },
                        testTag = "settings_low_mem_switch"
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = if (enabled) TextPrimary else TextSecondary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = AmoledBlack, checkedTrackColor = PixelBlue),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun GalleryScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit,
    onOpenInLutStudio: () -> Unit,
    onOpenInAiEnhance: () -> Unit,
    onOpenInUltraHdr: () -> Unit
) {
    val context = LocalContext.current
    val mediaItems by viewModel.savedMedia.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshSavedMedia()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadStudioPhoto(uri)
            onOpenInLutStudio()
        }
    }

    StudioScaffold(
        title = "LMC 8 Saved Gallery",
        subtitle = "${mediaItems.size} saved in Pictures/LMC8Camera & Movies/LMC8Camera",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { viewModel.refreshSavedMedia() },
                modifier = Modifier.testTag("gallery_refresh_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh gallery", tint = TextPrimary)
            }
        }
    ) { modifier ->
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved Captures & Exports", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(1.dp, PixelBlue),
                    modifier = Modifier.testTag("gallery_pick_external_photo")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = PixelBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import From Device", color = PixelBlue)
                }
            }

            if (mediaItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = PixelBlue, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No LMC 8 Captures Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Take a photo with a LUT or record a 4K/8K video — it will save cleanly to your device Gallery and appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(mediaItems, key = { it.uriString }) { item ->
                        SavedMediaCard(
                            item = item,
                            onOpenExternal = {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(
                                        Uri.parse(item.uriString),
                                        if (item.isVideo) "video/mp4" else "image/jpeg"
                                    )
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            onSendToLutStudio = {
                                viewModel.loadStudioPhoto(Uri.parse(item.uriString))
                                onOpenInLutStudio()
                            },
                            onSendToAiEnhance = {
                                viewModel.loadStudioPhoto(Uri.parse(item.uriString))
                                onOpenInAiEnhance()
                            },
                            onSendToUltraHdr = {
                                viewModel.loadStudioPhoto(Uri.parse(item.uriString))
                                onOpenInUltraHdr()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMediaCard(
    item: SavedMediaItem,
    onOpenExternal: () -> Unit,
    onSendToLutStudio: () -> Unit,
    onSendToAiEnhance: () -> Unit,
    onSendToUltraHdr: () -> Unit
) {
    val mb = item.sizeBytes / (1024f * 1024f)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SubtleOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenExternal() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmoledBlack),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.isVideo) {
                        AsyncImage(
                            model = item.uriString,
                            contentDescription = item.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.Videocam, contentDescription = "Video", tint = PixelBlue, modifier = Modifier.size(34.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "%d×%d • %.2f MB", item.width, item.height, mb),
                        style = MaterialTheme.typography.labelMedium,
                        color = PixelBlue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TelemetryBadge(
                        text = if (item.isVideo) "VIDEO MP4" else "ENHANCED PHOTO",
                        color = if (item.isVideo) CyanAccent else OpticalGreen,
                        containerColor = AmoledBlack
                    )
                }
                IconButton(onClick = onOpenExternal) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "View in system player", tint = TextPrimary)
                }
            }

            if (!item.isVideo) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onSendToLutStudio,
                        colors = ButtonDefaults.buttonColors(containerColor = PixelBlue.copy(alpha = 0.2f), contentColor = PixelBlue),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("LUT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onSendToAiEnhance,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent.copy(alpha = 0.2f), contentColor = CyanAccent),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI SR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onSendToUltraHdr,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldHdr.copy(alpha = 0.2f), contentColor = GoldHdr),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.HdrOn, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("HDR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
