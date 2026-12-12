package com.example.data

import android.app.ActivityManager
import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lmc8_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SHARPNESS = floatPreferencesKey("sharpness")
        val CLARITY = floatPreferencesKey("clarity")
        val TEXTURE = floatPreferencesKey("texture")
        val DENOISE = floatPreferencesKey("denoise")
        val CONTRAST = floatPreferencesKey("contrast")
        val SATURATION = floatPreferencesKey("saturation")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val VIBRANCE = floatPreferencesKey("vibrance")
        val DETAIL = floatPreferencesKey("detail_enhancement")
        val HIGHLIGHT_REC = floatPreferencesKey("highlight_recovery")
        val SHADOW_REC = floatPreferencesKey("shadow_recovery")
        val DEBLUR = floatPreferencesKey("deblur")
        val FACE_DETAIL = booleanPreferencesKey("face_detail_boost")
        val LOW_LIGHT = booleanPreferencesKey("low_light_boost")

        val EXPORT_RES = stringPreferencesKey("export_resolution")
        val JPEG_QUALITY = intPreferencesKey("jpeg_quality")
        val ULTRA_HDR = booleanPreferencesKey("enable_ultra_hdr")
        val RAW_DNG = booleanPreferencesKey("enable_raw_dng")
        val KEEP_ORIG_ON_CAPTURE = booleanPreferencesKey("keep_original_on_capture")
        val LOW_MEM_MODE = booleanPreferencesKey("low_memory_mode")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val STABILIZATION = booleanPreferencesKey("enable_stabilization")
        val SELECTED_LUT_ID = stringPreferencesKey("selected_lut_id")
        val SELECTED_LUT_INTENSITY = floatPreferencesKey("selected_lut_intensity")
    }

    val isLowRamDevice: Boolean by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        totalGb <= 3.6 || (am?.isLowRamDevice == true)
    }

    val totalRamGb: Double by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        info.totalMem / (1024.0 * 1024.0 * 1024.0)
    }

    val adjustmentsFlow: Flow<PhotoAdjustmentSettings> = context.dataStore.data.map { prefs ->
        PhotoAdjustmentSettings(
            sharpness = prefs[Keys.SHARPNESS] ?: 0.45f,
            clarity = prefs[Keys.CLARITY] ?: 0.35f,
            texture = prefs[Keys.TEXTURE] ?: 0.30f,
            denoise = prefs[Keys.DENOISE] ?: 0.35f,
            contrast = prefs[Keys.CONTRAST] ?: 0.15f,
            saturation = prefs[Keys.SATURATION] ?: 0.10f,
            temperature = prefs[Keys.TEMPERATURE] ?: 0.0f,
            vibrance = prefs[Keys.VIBRANCE] ?: 0.25f,
            detailEnhancement = prefs[Keys.DETAIL] ?: 0.45f,
            highlightRecovery = prefs[Keys.HIGHLIGHT_REC] ?: 0.40f,
            shadowRecovery = prefs[Keys.SHADOW_REC] ?: 0.35f,
            deblur = prefs[Keys.DEBLUR] ?: 0.25f,
            faceDetailBoost = prefs[Keys.FACE_DETAIL] ?: true,
            lowLightBoost = prefs[Keys.LOW_LIGHT] ?: false
        )
    }

    val exportSettingsFlow: Flow<ExportQualitySettings> = context.dataStore.data.map { prefs ->
        val resName = prefs[Keys.EXPORT_RES] ?: ExportResolution.UPSCALE_4K.name
        val vidName = prefs[Keys.VIDEO_QUALITY] ?: VideoQualityMode.UHD_4K.name
        ExportQualitySettings(
            exportResolution = ExportResolution.entries.firstOrNull { it.name == resName }
                ?: ExportResolution.UPSCALE_4K,
            jpegQuality = prefs[Keys.JPEG_QUALITY] ?: 98,
            enableUltraHdr = prefs[Keys.ULTRA_HDR] ?: true,
            enableRawDng = prefs[Keys.RAW_DNG] ?: false,
            keepOriginalOnCapture = prefs[Keys.KEEP_ORIG_ON_CAPTURE] ?: false,
            lowMemoryMode = prefs[Keys.LOW_MEM_MODE] ?: isLowRamDevice,
            videoQualityMode = VideoQualityMode.entries.firstOrNull { it.name == vidName }
                ?: VideoQualityMode.UHD_4K,
            enableStabilization = prefs[Keys.STABILIZATION] ?: true
        )
    }

    val activeLutIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_LUT_ID]
    }

    val activeLutIntensityFlow: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_LUT_INTENSITY] ?: 0.85f
    }

    suspend fun saveAdjustments(settings: PhotoAdjustmentSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHARPNESS] = settings.sharpness
            prefs[Keys.CLARITY] = settings.clarity
            prefs[Keys.TEXTURE] = settings.texture
            prefs[Keys.DENOISE] = settings.denoise
            prefs[Keys.CONTRAST] = settings.contrast
            prefs[Keys.SATURATION] = settings.saturation
            prefs[Keys.TEMPERATURE] = settings.temperature
            prefs[Keys.VIBRANCE] = settings.vibrance
            prefs[Keys.DETAIL] = settings.detailEnhancement
            prefs[Keys.HIGHLIGHT_REC] = settings.highlightRecovery
            prefs[Keys.SHADOW_REC] = settings.shadowRecovery
            prefs[Keys.DEBLUR] = settings.deblur
            prefs[Keys.FACE_DETAIL] = settings.faceDetailBoost
            prefs[Keys.LOW_LIGHT] = settings.lowLightBoost
        }
    }

    suspend fun saveExportSettings(settings: ExportQualitySettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EXPORT_RES] = settings.exportResolution.name
            prefs[Keys.JPEG_QUALITY] = settings.jpegQuality.coerceIn(75, 100)
            prefs[Keys.ULTRA_HDR] = settings.enableUltraHdr
            prefs[Keys.RAW_DNG] = settings.enableRawDng
            prefs[Keys.KEEP_ORIG_ON_CAPTURE] = settings.keepOriginalOnCapture
            prefs[Keys.LOW_MEM_MODE] = settings.lowMemoryMode
            prefs[Keys.VIDEO_QUALITY] = settings.videoQualityMode.name
            prefs[Keys.STABILIZATION] = settings.enableStabilization
        }
    }

    suspend fun saveActiveLut(lutId: String?, intensity: Float) {
        context.dataStore.edit { prefs ->
            if (lutId == null) prefs.remove(Keys.SELECTED_LUT_ID)
            else prefs[Keys.SELECTED_LUT_ID] = lutId
            prefs[Keys.SELECTED_LUT_INTENSITY] = intensity.coerceIn(0f, 1f)
        }
    }
}
