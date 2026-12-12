package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.compose.ui.graphics.ColorMatrix
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.CameraCapabilitiesInspector
import com.example.camera.CameraHardwareCapabilities
import com.example.camera.LmcCameraController
import com.example.camera.ZoomTelemetry
import com.example.data.ExportQualitySettings
import com.example.data.ExportResolution
import com.example.data.LmcDatabase
import com.example.data.LutCategoryEntity
import com.example.data.LutEntity
import com.example.data.LutRepository
import com.example.data.PhotoAdjustmentSettings
import com.example.data.SavedMediaItem
import com.example.data.SettingsRepository
import com.example.data.SuperResScale
import com.example.data.VideoQualityMode
import com.example.engine.ComputationalPhotoEngine
import com.example.engine.CubeLut3D
import com.example.engine.CubeLutParser
import com.example.engine.MediaStoreHelper
import com.example.engine.ProcessingProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class CaptureMode(val label: String) {
    PHOTO("Photo"),
    LUTS_MANU("Luts Manu"),
    VIDEO("Video"),
    NIGHT("Night"),
    SUPER_ZOOM("26x Zoom")
}

data class CameraUiState(
    val captureMode: CaptureMode = CaptureMode.PHOTO,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val flashMode: Int = ImageCapture.FLASH_MODE_OFF,
    val showGrid: Boolean = true,
    val requestedZoom: Float = 1.0f,
    val capabilities: CameraHardwareCapabilities = CameraHardwareCapabilities(),
    val zoomTelemetry: ZoomTelemetry = ZoomTelemetry(
        requestedZoom = 1.0f,
        hardwareAppliedZoom = 1.0f,
        digitalCropFactor = 1.0f,
        zoomType = com.example.camera.ZoomType.OPTICAL,
        explanation = "Native physical lens"
    ),
    val previewColorMatrix: ColorMatrix = ColorMatrix(),
    val isCapturingOrProcessing: Boolean = false,
    val captureProgress: ProcessingProgress? = null,
    val isRecordingVideo: Boolean = false,
    val recordingDurationSec: Long = 0L,
    val recordingBytes: Long = 0L,
    val lastSavedUri: String? = null,
    val statusMessage: String? = null
)

data class StudioUiState(
    val selectedPhotoUri: Uri? = null,
    val beforePreview: Bitmap? = null,
    val afterPreview: Bitmap? = null,
    val isProcessing: Boolean = false,
    val progress: ProcessingProgress? = null,
    val superResScale: SuperResScale = SuperResScale.X2,
    val zoomCropBoost: Float = 1.0f,
    val lastResultNote: String? = null,
    val statusMessage: String? = null
)

class LmcCameraViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val db = LmcDatabase.getInstance(context)
    private val lutRepo = LutRepository(context, db.lutDao())
    val settingsRepo = SettingsRepository(context)
    val cameraController = LmcCameraController(context)

    val allLuts: StateFlow<List<LutEntity>> = lutRepo.allLuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<LutCategoryEntity>> = lutRepo.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adjustments: StateFlow<PhotoAdjustmentSettings> = settingsRepo.adjustmentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PhotoAdjustmentSettings())

    val exportSettings: StateFlow<ExportQualitySettings> = settingsRepo.exportSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExportQualitySettings())

    val activeLutId: StateFlow<String?> = settingsRepo.activeLutIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeLutIntensity: StateFlow<Float> = settingsRepo.activeLutIntensityFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.85f)

    val activeLut: StateFlow<LutEntity?> = combine(allLuts, activeLutId) { list, id ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _cameraState = MutableStateFlow(CameraUiState())
    val cameraState: StateFlow<CameraUiState> = _cameraState.asStateFlow()

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val _savedMedia = MutableStateFlow<List<SavedMediaItem>>(emptyList())
    val savedMedia: StateFlow<List<SavedMediaItem>> = _savedMedia.asStateFlow()

    private var parsedLutCache: Pair<String, CubeLut3D>? = null
    private var captureJob: Job? = null
    private var studioJob: Job? = null
    private var previewRenderJob: Job? = null

    init {
        viewModelScope.launch {
            lutRepo.ensureBuiltInLutsSeeded()
            refreshSavedMedia()
        }
        viewModelScope.launch {
            combine(activeLut, activeLutIntensity) { lut, intensity ->
                lut to intensity
            }.collectLatest { (lut, intensity) ->
                val matrix = withContext(Dispatchers.Default) {
                    if (lut == null) ColorMatrix()
                    else getOrLoadCubeLut(lut)?.toPreviewColorMatrix(intensity) ?: ColorMatrix()
                }
                _cameraState.update { it.copy(previewColorMatrix = matrix) }
                refreshStudioPreviewOnly()
            }
        }
    }

    private fun getOrLoadCubeLut(entity: LutEntity): CubeLut3D? {
        val cached = parsedLutCache
        if (cached != null && cached.first == entity.id) return cached.second
        return runCatching {
            val loaded = CubeLutParser.loadLut(context, entity)
            parsedLutCache = entity.id to loaded
            loaded
        }.getOrNull()
    }

    fun selectLut(lut: LutEntity?, customIntensity: Float? = null) {
        viewModelScope.launch {
            val intensity = customIntensity ?: lut?.defaultIntensity ?: activeLutIntensity.value
            settingsRepo.saveActiveLut(lut?.id, intensity)
        }
    }

    fun setLutIntensity(intensity: Float) {
        viewModelScope.launch {
            settingsRepo.saveActiveLut(activeLutId.value, intensity.coerceIn(0f, 1f))
        }
    }

    fun toggleFavoriteLut(lut: LutEntity) {
        viewModelScope.launch { lutRepo.toggleFavorite(lut) }
    }

    fun createLutCategory(name: String) {
        viewModelScope.launch { lutRepo.createCategory(name) }
    }

    fun deleteCustomLut(lut: LutEntity) {
        viewModelScope.launch {
            if (activeLutId.value == lut.id) {
                settingsRepo.saveActiveLut(null, activeLutIntensity.value)
            }
            lutRepo.deleteCustomLut(lut)
        }
    }

    suspend fun importCubeLut(
        uri: Uri,
        name: String?,
        category: String,
        intensity: Float
    ): Result<LutEntity> {
        val res = lutRepo.importCubeLut(uri, name, category, intensity)
        res.getOrNull()?.let { imported ->
            selectLut(imported, intensity)
        }
        return res
    }

    fun setCaptureMode(mode: CaptureMode) {
        _cameraState.update { state ->
            val nextZoom = when (mode) {
                CaptureMode.SUPER_ZOOM -> if (state.requestedZoom < 5f) 10f else state.requestedZoom
                else -> if (state.captureMode == CaptureMode.SUPER_ZOOM) 1.0f else state.requestedZoom
            }
            state.copy(captureMode = mode, requestedZoom = nextZoom)
        }
        applyZoom(_cameraState.value.requestedZoom)
        if (mode == CaptureMode.NIGHT) {
            updateAdjustments(adjustments.value.copy(lowLightBoost = true))
        }
        if (mode == CaptureMode.LUTS_MANU && activeLut.value == null) {
            allLuts.value.firstOrNull()?.let { firstLut ->
                selectLut(firstLut)
            }
        }
    }

    fun toggleLensFacing() {
        _cameraState.update {
            val next = if (it.lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            it.copy(lensFacing = next, requestedZoom = 1.0f)
        }
    }

    fun cycleFlashMode() {
        val next = when (_cameraState.value.flashMode) {
            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            else -> ImageCapture.FLASH_MODE_OFF
        }
        cameraController.setFlashMode(next)
        _cameraState.update { it.copy(flashMode = next) }
    }

    fun toggleGrid() {
        _cameraState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun onCapabilitiesUpdated(caps: CameraHardwareCapabilities) {
        val currentZoom = _cameraState.value.requestedZoom
        val telemetry = CameraCapabilitiesInspector.evaluateZoom(currentZoom, caps)
        _cameraState.update {
            it.copy(capabilities = caps, zoomTelemetry = telemetry)
        }
    }

    fun applyZoom(requestedZoom: Float) {
        val clamped = requestedZoom.coerceIn(0.6f, 26.0f)
        val telemetry = cameraController.applyZoom(clamped)
        _cameraState.update {
            it.copy(requestedZoom = clamped, zoomTelemetry = telemetry)
        }
    }

    fun clearStatusMessage() {
        _cameraState.update { it.copy(statusMessage = null) }
        _studioState.update { it.copy(statusMessage = null) }
    }

    /**
     * Captures photo and runs computational 4K/Ultra HDR + 3D LUT + Zoom Super-Resolution pipeline.
     * Writes ONLY ONE enhanced photo to Gallery by default (preserving clean single-photo gallery UX).
     */
    fun capturePhoto() {
        if (_cameraState.value.isCapturingOrProcessing) return
        captureJob?.cancel()
        captureJob = viewModelScope.launch {
            val tempCapture = File(context.cacheDir, "lmc_raw_capture_${System.currentTimeMillis()}.jpg")
            try {
                _cameraState.update {
                    it.copy(
                        isCapturingOrProcessing = true,
                        captureProgress = ProcessingProgress("Capturing optical sensor frame...", 0.05f),
                        statusMessage = null
                    )
                }

                cameraController.capturePhotoToCache(tempCapture)

                val currentLutEntity = activeLut.value
                val currentIntensity = activeLutIntensity.value
                val currentExport = exportSettings.value
                val currentAdj = adjustments.value.let {
                    if (_cameraState.value.captureMode == CaptureMode.NIGHT) it.copy(lowLightBoost = true) else it
                }
                val zoomTelemetry = _cameraState.value.zoomTelemetry

                // If user disabled Ultra HDR, has no LUT, and selected Original Resolution + no zoom crop, fast save directly
                val needsComputationalPass = currentLutEntity != null ||
                    currentExport.enableUltraHdr ||
                    currentExport.exportResolution != ExportResolution.ORIGINAL ||
                    zoomTelemetry.digitalCropFactor > 1.02f ||
                    _cameraState.value.captureMode == CaptureMode.NIGHT ||
                    _cameraState.value.captureMode == CaptureMode.SUPER_ZOOM

                if (!needsComputationalPass) {
                    val savedUri = MediaStoreHelper.saveFileBytesToGallery(
                        context = context,
                        sourceFile = tempCapture,
                        displayName = MediaStoreHelper.createTimestampName("LMC8_IMG", "jpg"),
                        mimeType = "image/jpeg"
                    ).getOrThrow()

                    _cameraState.update {
                        it.copy(
                            isCapturingOrProcessing = false,
                            captureProgress = null,
                            lastSavedUri = savedUri.toString(),
                            statusMessage = "Saved native photo to Gallery"
                        )
                    }
                    refreshSavedMedia()
                    return@launch
                }

                // Optionally keep raw original ONLY if explicitly requested in Export Settings
                if (currentExport.keepOriginalOnCapture) {
                    MediaStoreHelper.saveFileBytesToGallery(
                        context = context,
                        sourceFile = tempCapture,
                        displayName = MediaStoreHelper.createTimestampName("LMC8_RAW_ORIG", "jpg"),
                        mimeType = "image/jpeg"
                    )
                }

                val loadedLut = currentLutEntity?.let { getOrLoadCubeLut(it) }
                // Smooth ~1.8s diamond VFX showcase pacing when LUT is active without feeling sluggish
                val targetPacingMs = if (currentLutEntity != null) 1800L else 0L

                val superResForZoom = when {
                    zoomTelemetry.requestedZoom >= 10f -> SuperResScale.X4
                    zoomTelemetry.requestedZoom >= 5f -> SuperResScale.X2
                    else -> SuperResScale.X1
                }

                val result = ComputationalPhotoEngine.processFullPipeline(
                    context = context,
                    sourceUri = null,
                    sourceFile = tempCapture,
                    lut = loadedLut,
                    lutIntensity = currentIntensity,
                    adjustments = currentAdj,
                    exportSettings = currentExport,
                    superResScale = superResForZoom,
                    extraCropZoomFactor = zoomTelemetry.digitalCropFactor,
                    minimumCaptureDurationMs = targetPacingMs,
                    onProgress = { progress ->
                        _cameraState.update { it.copy(captureProgress = progress) }
                    }
                )

                val note = buildString {
                    append("Res=${result.outputWidth}x${result.outputHeight}")
                    if (result.isUpscaled) append(" (Upscaled)")
                    if (result.hasUltraHdrGainmap) append(" | Ultra HDR Gainmap")
                    if (currentLutEntity != null) append(" | LUT=${currentLutEntity.name} (${(currentIntensity * 100).toInt()}%)")
                    append(" | Zoom=${String.format("%.1fx", zoomTelemetry.requestedZoom)} (${zoomTelemetry.zoomType.badge})")
                }

                val prefix = if (currentLutEntity != null) "LMC8_LUT" else "LMC8_HDR"
                val savedUri = MediaStoreHelper.saveJpegToGallery(
                    context = context,
                    bitmap = result.bitmap,
                    quality = currentExport.jpegQuality,
                    fileNamePrefix = prefix,
                    sourceExifFile = tempCapture,
                    processingNote = note
                ).getOrThrow()

                result.bitmap.recycle()

                _cameraState.update {
                    it.copy(
                        isCapturingOrProcessing = false,
                        captureProgress = null,
                        lastSavedUri = savedUri.toString(),
                        statusMessage = buildString {
                            append("Saved ${result.outputWidth}×${result.outputHeight}")
                            if (result.hasUltraHdrGainmap) append(" Ultra HDR")
                            if (currentLutEntity != null) append(" • ${currentLutEntity.name}")
                            if (result.memoryCapped) append(" (3GB RAM Safe)")
                        }
                    )
                }
                refreshSavedMedia()
            } catch (t: Throwable) {
                _cameraState.update {
                    it.copy(
                        isCapturingOrProcessing = false,
                        captureProgress = null,
                        statusMessage = if (t is kotlinx.coroutines.CancellationException) {
                            "Processing cancelled"
                        } else {
                            t.localizedMessage ?: "Capture failed"
                        }
                    )
                }
            } finally {
                runCatching { tempCapture.delete() }
            }
        }
    }

    fun cancelCaptureProcessing() {
        captureJob?.cancel()
        captureJob = null
        _cameraState.update {
            it.copy(
                isCapturingOrProcessing = false,
                captureProgress = null,
                statusMessage = "Processing cancelled"
            )
        }
    }

    fun toggleVideoRecording(hasAudioPermission: Boolean) {
        if (_cameraState.value.isRecordingVideo) {
            cameraController.stopVideoRecording()
            _cameraState.update { it.copy(isRecordingVideo = false) }
            return
        }
        cameraController.startVideoRecording(
            withAudio = hasAudioPermission,
            onStarted = {
                _cameraState.update {
                    it.copy(isRecordingVideo = true, recordingDurationSec = 0L, recordingBytes = 0L)
                }
            },
            onProgressBytesAndDuration = { bytes, sec ->
                _cameraState.update {
                    it.copy(recordingBytes = bytes, recordingDurationSec = sec)
                }
            },
            onFinalized = { result ->
                _cameraState.update {
                    it.copy(
                        isRecordingVideo = false,
                        lastSavedUri = result.getOrNull()?.toString() ?: it.lastSavedUri,
                        statusMessage = result.fold(
                            onSuccess = {
                                val mb = _cameraState.value.recordingBytes / (1024f * 1024f)
                                String.format("Video saved to Gallery (%.1f MB)", mb)
                            },
                            onFailure = { err -> err.localizedMessage ?: "Video save failed" }
                        )
                    )
                }
                viewModelScope.launch { refreshSavedMedia() }
            }
        )
    }

    fun updateAdjustments(settings: PhotoAdjustmentSettings) {
        viewModelScope.launch {
            settingsRepo.saveAdjustments(settings)
            refreshStudioPreviewOnly()
        }
    }

    fun resetAdjustments() {
        updateAdjustments(PhotoAdjustmentSettings())
    }

    fun updateExportSettings(settings: ExportQualitySettings) {
        viewModelScope.launch {
            settingsRepo.saveExportSettings(settings)
        }
    }

    fun setVideoQualityMode(mode: VideoQualityMode) {
        updateExportSettings(exportSettings.value.copy(videoQualityMode = mode))
    }

    // ---- Studio Photo Editing & Before/After Engine ----

    fun loadStudioPhoto(uri: Uri) {
        viewModelScope.launch {
            _studioState.update { it.copy(selectedPhotoUri = uri, isProcessing = true, statusMessage = null) }
            val preview = ComputationalPhotoEngine.decodePreviewBitmap(context, uri, maxDimension = 1080)
            _studioState.update {
                it.copy(
                    beforePreview = preview,
                    afterPreview = preview,
                    isProcessing = false
                )
            }
            refreshStudioPreviewOnly()
        }
    }

    fun setStudioSuperResScale(scale: SuperResScale) {
        _studioState.update { it.copy(superResScale = scale) }
        refreshStudioPreviewOnly()
    }

    fun setStudioZoomCropBoost(cropBoost: Float) {
        _studioState.update { it.copy(zoomCropBoost = cropBoost.coerceIn(1f, 6f)) }
    }

    private fun refreshStudioPreviewOnly() {
        val before = _studioState.value.beforePreview ?: return
        previewRenderJob?.cancel()
        previewRenderJob = viewModelScope.launch {
            val lutEntity = activeLut.value
            val lut = lutEntity?.let { withContext(Dispatchers.IO) { getOrLoadCubeLut(it) } }
            val processed = ComputationalPhotoEngine.processPreviewBitmap(
                sourcePreview = before,
                lut = lut,
                lutIntensity = activeLutIntensity.value,
                adjustments = adjustments.value,
                enableUltraHdrToneMap = exportSettings.value.enableUltraHdr,
                superResPreviewBoost = _studioState.value.superResScale != SuperResScale.X1
            )
            _studioState.update { it.copy(afterPreview = processed) }
        }
    }

    fun exportStudioPhoto(
        applyLut: Boolean = true,
        overrideScale: SuperResScale? = null,
        overrideCropFactor: Float? = null,
        overrideUltraHdr: Boolean? = null
    ) {
        val uri = _studioState.value.selectedPhotoUri ?: run {
            _studioState.update { it.copy(statusMessage = "Please select a photo first.") }
            return
        }
        if (_studioState.value.isProcessing) return
        studioJob?.cancel()
        studioJob = viewModelScope.launch {
            try {
                _studioState.update {
                    it.copy(
                        isProcessing = true,
                        progress = ProcessingProgress("Initializing Studio Engine...", 0.05f),
                        statusMessage = null
                    )
                }

                val lutEntity = if (applyLut) activeLut.value else null
                val loadedLut = lutEntity?.let { withContext(Dispatchers.IO) { getOrLoadCubeLut(it) } }
                val expSettings = exportSettings.value.let {
                    if (overrideUltraHdr != null) it.copy(enableUltraHdr = overrideUltraHdr) else it
                }
                val targetScale = overrideScale ?: _studioState.value.superResScale
                val cropFactor = overrideCropFactor ?: _studioState.value.zoomCropBoost

                val result = ComputationalPhotoEngine.processFullPipeline(
                    context = context,
                    sourceUri = uri,
                    sourceFile = null,
                    lut = loadedLut,
                    lutIntensity = activeLutIntensity.value,
                    adjustments = adjustments.value,
                    exportSettings = expSettings,
                    superResScale = targetScale,
                    extraCropZoomFactor = cropFactor,
                    minimumCaptureDurationMs = 0L,
                    onProgress = { progress ->
                        _studioState.update { it.copy(progress = progress) }
                    }
                )

                val note = buildString {
                    append("Original=${result.nativeWidth}x${result.nativeHeight}")
                    append(" | Output=${result.outputWidth}x${result.outputHeight}")
                    if (result.isUpscaled) append(" (AI Upscaled)")
                    if (result.hasUltraHdrGainmap) append(" | Ultra HDR Gainmap")
                    if (lutEntity != null) append(" | LUT=${lutEntity.name}")
                }

                val savedUri = MediaStoreHelper.saveJpegToGallery(
                    context = context,
                    bitmap = result.bitmap,
                    quality = expSettings.jpegQuality,
                    fileNamePrefix = "LMC8_STUDIO",
                    processingNote = note
                ).getOrThrow()

                result.bitmap.recycle()

                _studioState.update {
                    it.copy(
                        isProcessing = false,
                        progress = null,
                        lastResultNote = "${result.outputWidth}×${result.outputHeight} saved (Original preserved)",
                        statusMessage = "Enhanced copy saved to Gallery! Original photo kept intact."
                    )
                }
                _cameraState.update { it.copy(lastSavedUri = savedUri.toString()) }
                refreshSavedMedia()
            } catch (t: Throwable) {
                _studioState.update {
                    it.copy(
                        isProcessing = false,
                        progress = null,
                        statusMessage = if (t is kotlinx.coroutines.CancellationException) {
                            "Studio export cancelled"
                        } else {
                            t.localizedMessage ?: "Export failed"
                        }
                    )
                }
            }
        }
    }

    fun cancelStudioProcessing() {
        studioJob?.cancel()
        studioJob = null
        _studioState.update {
            it.copy(
                isProcessing = false,
                progress = null,
                statusMessage = "Processing cancelled"
            )
        }
    }

    fun refreshSavedMedia() {
        viewModelScope.launch {
            val items = MediaStoreHelper.queryAppGalleryItems(context)
            _savedMedia.value = items
            if (_cameraState.value.lastSavedUri == null && items.isNotEmpty()) {
                _cameraState.update { it.copy(lastSavedUri = items.first().uriString) }
            }
        }
    }
}
