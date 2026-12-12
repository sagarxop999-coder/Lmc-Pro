package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "luts")
data class LutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val filePath: String, // Asset path (assets/luts/...) or internal file path (filesDir/luts/...)
    val isBuiltIn: Boolean,
    val isFavorite: Boolean = false,
    val gridSize: Int = 17,
    val defaultIntensity: Float = 0.85f,
    val description: String = "",
    val accentHex: Long = 0xFF4DA3FF,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "lut_categories")
data class LutCategoryEntity(
    @PrimaryKey val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class ExportResolution(val label: String, val longEdgePx: Int, val isUpscaled: Boolean) {
    ORIGINAL("Original Sensor", 0, false),
    UPSCALE_4K("4K Upscaled (3840px)", 3840, true),
    UPSCALE_8K("8K Upscaled (7680px)", 7680, true)
}

enum class SuperResScale(val multiplier: Int, val label: String) {
    X1(1, "1x Native"),
    X2(2, "2x AI SR"),
    X4(4, "4x AI SR"),
    X8(8, "8x AI SR")
}

enum class VideoQualityMode(val label: String, val shortLabel: String, val targetBitrateBps: Int) {
    FHD_1080P("1080p Full HD", "1080p", 20_000_000),
    UHD_4K("4K Ultra HD", "4K UHD", 48_000_000),
    ULTRA_8K("8K Ultra High-Bitrate", "8K PRO", 80_000_000)
}

data class PhotoAdjustmentSettings(
    val sharpness: Float = 0.45f,          // 0f..1f
    val clarity: Float = 0.35f,            // 0f..1f
    val texture: Float = 0.30f,            // 0f..1f
    val denoise: Float = 0.35f,            // 0f..1f
    val contrast: Float = 0.15f,           // -1f..1f
    val saturation: Float = 0.10f,         // -1f..1f
    val temperature: Float = 0.0f,         // -1f (cool) .. 1f (warm)
    val vibrance: Float = 0.25f,           // -1f..1f
    val detailEnhancement: Float = 0.45f,  // 0f..1f
    val highlightRecovery: Float = 0.40f,  // 0f..1f
    val shadowRecovery: Float = 0.35f,     // 0f..1f
    val deblur: Float = 0.25f,             // 0f..1f
    val faceDetailBoost: Boolean = true,
    val lowLightBoost: Boolean = false
)

data class ExportQualitySettings(
    val exportResolution: ExportResolution = ExportResolution.UPSCALE_4K,
    val jpegQuality: Int = 98,
    val enableUltraHdr: Boolean = true,
    val enableRawDng: Boolean = false,
    val keepOriginalOnCapture: Boolean = false,
    val lowMemoryMode: Boolean = false,
    val videoQualityMode: VideoQualityMode = VideoQualityMode.UHD_4K,
    val enableStabilization: Boolean = true
)

data class SavedMediaItem(
    val uriString: String,
    val displayName: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateAddedSec: Long
)
