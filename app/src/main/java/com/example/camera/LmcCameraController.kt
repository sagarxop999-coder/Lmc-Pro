package com.example.camera

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.data.VideoQualityMode
import com.example.engine.MediaStoreHelper
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LmcCameraController(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null

    var capabilities: CameraHardwareCapabilities = CameraHardwareCapabilities()
        private set

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lensFacing: Int,
        flashMode: Int,
        videoMode: Boolean,
        videoQualityMode: VideoQualityMode,
        enableStabilization: Boolean,
        onCapabilitiesReady: (CameraHardwareCapabilities) -> Unit,
        onError: (String) -> Unit
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                cameraProvider = provider
                provider.unbindAll()

                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                val preview = Preview.Builder()
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                if (videoMode) {
                    val preferredQualities = when (videoQualityMode) {
                        VideoQualityMode.FHD_1080P -> listOf(Quality.FHD, Quality.HD)
                        VideoQualityMode.UHD_4K,
                        VideoQualityMode.ULTRA_8K -> listOf(Quality.UHD, Quality.FHD, Quality.HD)
                    }
                    val qualitySelector = QualitySelector.fromOrderedList(
                        preferredQualities,
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD)
                    )
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .setTargetVideoEncodingBitRate(videoQualityMode.targetBitrateBps)
                        .build()

                    val vidBuilder = VideoCapture.Builder(recorder)
                    if (enableStabilization) {
                        runCatching { vidBuilder.setVideoStabilizationEnabled(true) }
                    }
                    val vidCapture = vidBuilder.build()
                    videoCapture = vidCapture
                    imageCapture = null

                    camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCapture)
                } else {
                    val imgCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setFlashMode(flashMode)
                        .build()
                    imageCapture = imgCapture
                    videoCapture = null

                    camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCapture)
                }

                camera?.cameraInfo?.let { info ->
                    capabilities = CameraCapabilitiesInspector.inspect(info)
                    onCapabilitiesReady(capabilities)
                }
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Failed to initialize camera sensor.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun applyZoom(requestedZoom: Float): ZoomTelemetry {
        val telemetry = CameraCapabilitiesInspector.evaluateZoom(requestedZoom, capabilities)
        runCatching {
            camera?.cameraControl?.setZoomRatio(telemetry.hardwareAppliedZoom)
        }
        return telemetry
    }

    fun setFlashMode(flashMode: Int) {
        imageCapture?.flashMode = flashMode
    }

    fun tapToFocus(previewView: PreviewView, x: Float, y: Float) {
        val cam = camera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    suspend fun capturePhotoToCache(outputFile: File): File = suspendCancellableCoroutine { cont ->
        val capture = imageCapture ?: run {
            cont.resumeWithException(IllegalStateException("Camera capture is not ready."))
            return@suspendCancellableCoroutine
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    if (cont.isActive) cont.resume(outputFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    if (cont.isActive) cont.resumeWithException(exception)
                }
            }
        )
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        withAudio: Boolean,
        onStarted: () -> Unit,
        onProgressBytesAndDuration: (Long, Long) -> Unit,
        onFinalized: (Result<Uri>) -> Unit
    ) {
        val vc = videoCapture ?: run {
            onFinalized(Result.failure(IllegalStateException("Video recorder not initialized.")))
            return
        }
        val contentValues = MediaStoreHelper.createVideoMediaStoreContentValues("LMC8_VID")
        val mediaStoreOutput = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        )
            .setContentValues(contentValues)
            .build()

        var pending = vc.output.prepareRecording(context, mediaStoreOutput)
        if (withAudio) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onStarted()
                is VideoRecordEvent.Status -> {
                    val stats = event.recordingStats
                    onProgressBytesAndDuration(
                        stats.numBytesRecorded,
                        stats.recordedDurationNanos / 1_000_000_000L
                    )
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (event.hasError()) {
                        onFinalized(Result.failure(IllegalStateException("Video capture failed (code ${event.error}).")))
                    } else {
                        onFinalized(Result.success(event.outputResults.outputUri))
                    }
                }
            }
        }
    }

    fun stopVideoRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    fun unbind() {
        stopVideoRecording()
        cameraProvider?.unbindAll()
    }
}
