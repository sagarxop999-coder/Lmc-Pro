package com.example

import com.example.camera.CameraCapabilitiesInspector
import com.example.camera.CameraHardwareCapabilities
import com.example.camera.ZoomType
import com.example.engine.CubeLutParser
import com.example.engine.Lut3DProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LmcEngineUnitTest {

    @Test
    fun parseIdentityCubeLut_andInterpolateCorrectly() {
        val sb = StringBuilder()
        sb.appendLine("TITLE \"Identity 2x2x2\"")
        sb.appendLine("LUT_3D_SIZE 2")
        for (b in 0..1) {
            for (g in 0..1) {
                for (r in 0..1) {
                    sb.appendLine("$r.0 $g.0 $b.0")
                }
            }
        }

        val lut = CubeLutParser.parse(sb.toString().byteInputStream())
        assertEquals("Identity 2x2x2", lut.title)
        assertEquals(2, lut.size)

        val mid = lut.sample(0.5f, 0.25f, 0.75f)
        assertEquals(0.5f, mid[0], 0.01f)
        assertEquals(0.25f, mid[1], 0.01f)
        assertEquals(0.75f, mid[2], 0.01f)

        val pixels = intArrayOf(0xFF8040C0.toInt())
        Lut3DProcessor.applyInPlace(pixels, lut, 1.0f)
        val outR = (pixels[0] ushr 16) and 0xFF
        val outG = (pixels[0] ushr 8) and 0xFF
        val outB = pixels[0] and 0xFF
        assertTrue(kotlin.math.abs(outR - 0x80) <= 1)
        assertTrue(kotlin.math.abs(outG - 0x40) <= 1)
        assertTrue(kotlin.math.abs(outB - 0xC0) <= 1)
    }

    @Test
    fun zoomIdentification_neverFalselyClaimsOptical26xOn8xHardware() {
        val caps = CameraHardwareCapabilities(
            minZoomRatio = 0.6f,
            hardwareMaxZoomRatio = 8.0f,
            hasUltrawide = true,
            hasTelephotoOptical = false
        )

        val optical1x = CameraCapabilitiesInspector.evaluateZoom(1.0f, caps)
        assertEquals(ZoomType.OPTICAL, optical1x.zoomType)
        assertEquals(1.0f, optical1x.digitalCropFactor, 0.01f)

        val digital26x = CameraCapabilitiesInspector.evaluateZoom(26.0f, caps)
        assertEquals(ZoomType.DIGITAL_AI_SR, digital26x.zoomType)
        assertEquals(8.0f, digital26x.hardwareAppliedZoom, 0.01f)
        assertEquals(26.0f / 8.0f, digital26x.digitalCropFactor, 0.02f)
    }
}
