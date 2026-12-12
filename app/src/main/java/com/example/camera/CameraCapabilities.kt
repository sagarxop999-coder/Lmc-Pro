package com.example.camera

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.media.CamcorderProfile
import android.media.MediaCodecList
import android.os.Build
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import java.util.Locale

enum class ZoomType(val badge: String) {
    OPTICAL("OPTICAL"),
    HYBRID("HYBRID"),
    DIGITAL_AI_SR("DIGITAL + AI SR")
}

data class CameraHardwareCapabilities(
    val minZoomRatio: Float = 1.0f,
    val hardwareMaxZoomRatio: Float = 8.0f,
    val hasUltrawide: Boolean = false,
    val hasTelephotoOptical: Boolean = false,
    val telephotoThresholdZoom: Float = 2.0f,
    val supportsRawDng: Boolean = false,
    val supportsOpticalStabilization: Boolean = false,
    val supportsVideoStabilization: Boolean = false,
    val supports4kVideo: Boolean = false,
    val hasVideoEncoderProfiles: Boolean = true,
    val focalLengthsText: String = "Standard"
)

data class ZoomTelemetry(
    val requestedZoom: Float,
    val hardwareAppliedZoom: Float,
    val digitalCropFactor: Float,
    val zoomType: ZoomType,
    val explanation: String
)

object CameraCapabilitiesInspector {

    private val cameraXStandardQualities = intArrayOf(
        CamcorderProfile.QUALITY_2160P,
        CamcorderProfile.QUALITY_1080P,
        CamcorderProfile.QUALITY_720P,
        CamcorderProfile.QUALITY_480P
    )

    private fun isVideoEncoderSupported(mimeType: String?, width: Int, height: Int): Boolean {
        if (mimeType.isNullOrBlank() || width <= 0 || height <= 0) return false
        return runCatching {
            val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            codecs.any { info ->
                if (!info.isEncoder) return@any false
                val matchedType = info.supportedTypes.firstOrNull { it.equals(mimeType, ignoreCase = true) }
                    ?: return@any false
                val videoCaps = info.getCapabilitiesForType(matchedType).videoCapabilities
                videoCaps?.isSizeSupported(width, height) == true
            }
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    @OptIn(ExperimentalCamera2Interop::class)
    fun hasValidEncoderProfile(cameraInfo: CameraInfo, quality: Int): Boolean {
        val cam2 = runCatching { Camera2CameraInfo.from(cameraInfo) }.getOrNull() ?: return false
        val camIdStr = cam2.cameraId
        val camIdInt = camIdStr.toIntOrNull() ?: return false
        if (!runCatching { CamcorderProfile.hasProfile(camIdInt, quality) }.getOrDefault(false)) {
            return false
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val encoderProfiles = runCatching { CamcorderProfile.getAll(camIdStr, quality) }.getOrNull()
            encoderProfiles?.videoProfiles?.any { vp ->
                vp.width > 0 && vp.height > 0 && vp.frameRate > 0 &&
                    isVideoEncoderSupported(vp.mediaType, vp.width, vp.height)
            } == true
        } else {
            val profile = runCatching { CamcorderProfile.get(camIdInt, quality) }.getOrNull()
            profile != null && profile.videoFrameWidth > 0 && profile.videoFrameHeight > 0
        }
    }

    fun hasAnyEncoderProfile(cameraInfo: CameraInfo): Boolean {
        return cameraXStandardQualities.any { q -> hasValidEncoderProfile(cameraInfo, q) }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun inspect(cameraInfo: CameraInfo): CameraHardwareCapabilities {
        val zoomState = cameraInfo.zoomState.value
        val minZ = zoomState?.minZoomRatio ?: 1.0f
        val maxZ = zoomState?.maxZoomRatio ?: 1.0f

        val cam2 = runCatching { Camera2CameraInfo.from(cameraInfo) }.getOrNull()
        val caps = cam2?.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val supportsRaw = caps?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW) == true

        val oisModes = cam2?.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION
        )
        val supportsOis = oisModes?.contains(
            CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
        ) == true

        val focalLengths = cam2?.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
        )
        val focalText = focalLengths?.joinToString(" / ") {
            String.format(Locale.US, "%.1fmm", it)
        } ?: "Standard"

        val isMultiCam = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            caps?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA) == true
        } else false

        val hasMultipleFocals = (focalLengths?.size ?: 0) > 1
        val hasTele = isMultiCam || hasMultipleFocals || (maxZ >= 10f && (focalLengths?.maxOrNull() ?: 0f) > 7f)
        val teleThreshold = if (hasTele) {
            if ((focalLengths?.maxOrNull() ?: 0f) > 12f) 3.0f else 2.0f
        } else 999f

        val hasProfiles = hasAnyEncoderProfile(cameraInfo)
        val supports4k = hasProfiles && hasValidEncoderProfile(cameraInfo, CamcorderProfile.QUALITY_2160P)

        val supportsVideoStab = runCatching {
            val videoStabModes = cam2?.getCameraCharacteristic(
                CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES
            )
            videoStabModes?.any { it != CameraCharacteristics.CONTROL_VIDEO_STABILIZATION_MODE_OFF } == true
        }.getOrDefault(false)

        return CameraHardwareCapabilities(
            minZoomRatio = minZ,
            hardwareMaxZoomRatio = maxZ,
            hasUltrawide = minZ < 0.9f,
            hasTelephotoOptical = hasTele,
            telephotoThresholdZoom = teleThreshold,
            supportsRawDng = supportsRaw,
            supportsOpticalStabilization = supportsOis,
            supportsVideoStabilization = supportsVideoStab || supportsOis,
            supports4kVideo = supports4k,
            hasVideoEncoderProfiles = hasProfiles,
            focalLengthsText = focalText
        )
    }

    fun evaluateZoom(requestedZoom: Float, caps: CameraHardwareCapabilities): ZoomTelemetry {
        val clampedReq = requestedZoom.coerceIn(0.6f, 26.0f)
        val hwZoom = clampedReq.coerceIn(caps.minZoomRatio, caps.hardwareMaxZoomRatio)
        val digitalFactor = if (clampedReq > caps.hardwareMaxZoomRatio) {
            (clampedReq / caps.hardwareMaxZoomRatio).coerceAtLeast(1.0f)
        } else 1.0f

        val type = when {
            clampedReq <= 1.05f && (clampedReq >= 0.95f || caps.hasUltrawide) -> ZoomType.OPTICAL
            caps.hasTelephotoOptical && clampedReq in (caps.telephotoThresholdZoom - 0.1f)..(caps.telephotoThresholdZoom + 0.4f) -> ZoomType.OPTICAL
            clampedReq <= caps.hardwareMaxZoomRatio && clampedReq <= 4.5f -> ZoomType.HYBRID
            else -> ZoomType.DIGITAL_AI_SR
        }

        val explanation = when (type) {
            ZoomType.OPTICAL -> "Native physical lens (${caps.focalLengthsText})"
            ZoomType.HYBRID -> "Camera2 hardware zoom (${String.format(Locale.US, "%.1fx", hwZoom)})"
            ZoomType.DIGITAL_AI_SR -> if (digitalFactor > 1.02f) {
                "Sensor crop + AI SR (HW limit ${String.format(Locale.US, "%.1fx", caps.hardwareMaxZoomRatio)})"
            } else {
                "Digital zoom + AI SR (HW max ${String.format(Locale.US, "%.1fx", caps.hardwareMaxZoomRatio)})"
            }
        }

        return ZoomTelemetry(
            requestedZoom = clampedReq,
            hardwareAppliedZoom = hwZoom,
            digitalCropFactor = digitalFactor,
            zoomType = type,
            explanation = explanation
        )
    }
}
