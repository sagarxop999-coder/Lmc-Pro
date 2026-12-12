package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.LmcCameraViewModel
import com.example.ui.components.StudioScaffold
import com.example.ui.components.TelemetryBadge
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GoldHdr
import com.example.ui.theme.OpticalGreen
import com.example.ui.theme.PixelBlue
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SubtleOutline
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class StudioTile(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun StudiosHubScreen(
    viewModel: LmcCameraViewModel,
    onBack: () -> Unit,
    onOpenLutStudio: () -> Unit,
    onOpenLutImport: () -> Unit,
    onOpenLutLibrary: () -> Unit,
    onOpenSuperZoomStudio: () -> Unit,
    onOpenAiEnhanceStudio: () -> Unit,
    onOpenUltraHdrStudio: () -> Unit,
    onOpenExportSettings: () -> Unit,
    onOpenGallery: () -> Unit
) {
    val activeLut by viewModel.activeLut.collectAsStateWithLifecycle()
    val exportSettings by viewModel.exportSettings.collectAsStateWithLifecycle()
    val allLuts by viewModel.allLuts.collectAsStateWithLifecycle()

    val tiles = listOf(
        StudioTile(
            title = "LUT Studio",
            subtitle = "3D LUT grading, 0–100% intensity & split compare",
            badge = activeLut?.name ?: "None Active",
            icon = Icons.Default.ColorLens,
            accent = PixelBlue,
            testTag = "hub_lut_studio",
            onClick = onOpenLutStudio
        ),
        StudioTile(
            title = "LUT Import",
            subtitle = "Import .CUBE LUTs & LMC .XML configs to shoot with",
            badge = ".CUBE / .XML",
            icon = Icons.Default.FileUpload,
            accent = CyanAccent,
            testTag = "hub_lut_import",
            onClick = onOpenLutImport
        ),
        StudioTile(
            title = "LUT Library",
            subtitle = "iPhone 16 Pro, Color Grade, 8K, Cinematic & Favorites",
            badge = "${allLuts.size} LUTs",
            icon = Icons.Default.Collections,
            accent = Color(0xFFEC4899),
            testTag = "hub_lut_library",
            onClick = onOpenLutLibrary
        ),
        StudioTile(
            title = "Super Zoom Studio",
            subtitle = "26x hybrid zoom, denoise & distant detail boost",
            badge = "UP TO 26X",
            icon = Icons.Default.ZoomIn,
            accent = OpticalGreen,
            testTag = "hub_super_zoom_studio",
            onClick = onOpenSuperZoomStudio
        ),
        StudioTile(
            title = "AI Enhance Studio",
            subtitle = "2x / 4x / 8x Super Resolution, deblur & face detail",
            badge = "2X / 4X / 8X",
            icon = Icons.Default.AutoAwesome,
            accent = Color(0xFFA855F7),
            testTag = "hub_ai_enhance_studio",
            onClick = onOpenAiEnhanceStudio
        ),
        StudioTile(
            title = "Ultra HDR Studio",
            subtitle = "Gainmap HDR, highlight/shadow & 9 Pro sliders",
            badge = if (exportSettings.enableUltraHdr) "ULTRA HDR ON" else "SDR MODE",
            icon = Icons.Default.HdrOn,
            accent = GoldHdr,
            testTag = "hub_ultra_hdr_studio",
            onClick = onOpenUltraHdrStudio
        ),
        StudioTile(
            title = "Export Quality",
            subtitle = "Original, 4K/8K upscale, RAW/DNG & 3GB RAM mode",
            badge = exportSettings.exportResolution.label.substringBefore(" "),
            icon = Icons.Default.Tune,
            accent = PixelBlue,
            testTag = "hub_export_settings",
            onClick = onOpenExportSettings
        ),
        StudioTile(
            title = "Saved Gallery",
            subtitle = "Inspect 4K/HDR photos & high-bitrate 4K/8K videos",
            badge = "LMC8 MEDIA",
            icon = Icons.Default.PhotoLibrary,
            accent = CyanAccent,
            testTag = "hub_saved_gallery",
            onClick = onOpenGallery
        )
    )

    StudioScaffold(
        title = "LMC 8 Pro Studios",
        subtitle = "Computational Photography Engine",
        onBack = onBack
    ) { modifier ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, PixelBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PixelBlue.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = PixelBlue)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Pipeline: ${activeLut?.name ?: "Natural Sensor"}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "${exportSettings.exportResolution.label} • ${if (exportSettings.lowMemoryMode) "3GB RAM Safe Mode" else "Full Heap Mode"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 162.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(tiles) { tile ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, SubtleOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { tile.onClick() }
                            .testTag(tile.testTag)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tile.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = tile.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                TelemetryBadge(
                                    text = tile.badge,
                                    color = tile.accent,
                                    containerColor = tile.accent.copy(alpha = 0.12f)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                minLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}
