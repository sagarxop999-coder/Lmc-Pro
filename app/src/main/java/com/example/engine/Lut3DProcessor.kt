package com.example.engine

object Lut3DProcessor {

    /**
     * Applies 3D LUT trilinear interpolation in-place on an ARGB IntArray pixel buffer
     * with zero per-pixel heap allocations for smooth 3GB RAM performance.
     */
    fun applyInPlace(pixels: IntArray, lut: CubeLut3D, intensity: Float) {
        val t = intensity.coerceIn(0f, 1f)
        if (t <= 0.001f) return

        val size = lut.size
        val data = lut.data
        val maxIdx = (size - 1).toFloat()
        val inv255 = 1f / 255f

        val minR = lut.domainMin[0]
        val minG = lut.domainMin[1]
        val minB = lut.domainMin[2]
        val spanR = (lut.domainMax[0] - minR).coerceAtLeast(1e-4f)
        val spanG = (lut.domainMax[1] - minG).coerceAtLeast(1e-4f)
        val spanB = (lut.domainMax[2] - minB).coerceAtLeast(1e-4f)

        val strideG = size * 3
        val strideB = size * size * 3

        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = argb ushr 24
            val rIn = ((argb ushr 16) and 0xFF) * inv255
            val gIn = ((argb ushr 8) and 0xFF) * inv255
            val bIn = (argb and 0xFF) * inv255

            val rNorm = ((rIn - minR) / spanR).coerceIn(0f, 1f) * maxIdx
            val gNorm = ((gIn - minG) / spanG).coerceIn(0f, 1f) * maxIdx
            val bNorm = ((bIn - minB) / spanB).coerceIn(0f, 1f) * maxIdx

            val r0 = rNorm.toInt().coerceIn(0, size - 1)
            val g0 = gNorm.toInt().coerceIn(0, size - 1)
            val b0 = bNorm.toInt().coerceIn(0, size - 1)
            val r1 = if (r0 + 1 < size) r0 + 1 else r0
            val g1 = if (g0 + 1 < size) g0 + 1 else g0
            val b1 = if (b0 + 1 < size) b0 + 1 else b0

            val dr = rNorm - r0
            val dg = gNorm - g0
            val db = bNorm - b0

            val i000 = b0 * strideB + g0 * strideG + r0 * 3
            val i100 = b0 * strideB + g0 * strideG + r1 * 3
            val i010 = b0 * strideB + g1 * strideG + r0 * 3
            val i110 = b0 * strideB + g1 * strideG + r1 * 3
            val i001 = b1 * strideB + g0 * strideG + r0 * 3
            val i101 = b1 * strideB + g0 * strideG + r1 * 3
            val i011 = b1 * strideB + g1 * strideG + r0 * 3
            val i111 = b1 * strideB + g1 * strideG + r1 * 3

            val c00R = data[i000] + (data[i100] - data[i000]) * dr
            val c10R = data[i010] + (data[i110] - data[i010]) * dr
            val c01R = data[i001] + (data[i101] - data[i001]) * dr
            val c11R = data[i011] + (data[i111] - data[i011]) * dr
            val outR = (c00R + (c10R - c00R) * dg) + ((c01R + (c11R - c01R) * dg) - (c00R + (c10R - c00R) * dg)) * db

            val c00G = data[i000 + 1] + (data[i100 + 1] - data[i000 + 1]) * dr
            val c10G = data[i010 + 1] + (data[i110 + 1] - data[i010 + 1]) * dr
            val c01G = data[i001 + 1] + (data[i101 + 1] - data[i001 + 1]) * dr
            val c11G = data[i011 + 1] + (data[i111 + 1] - data[i011 + 1]) * dr
            val outG = (c00G + (c10G - c00G) * dg) + ((c01G + (c11G - c01G) * dg) - (c00G + (c10G - c00G) * dg)) * db

            val c00B = data[i000 + 2] + (data[i100 + 2] - data[i000 + 2]) * dr
            val c10B = data[i010 + 2] + (data[i110 + 2] - data[i010 + 2]) * dr
            val c01B = data[i001 + 2] + (data[i101 + 2] - data[i001 + 2]) * dr
            val c11B = data[i011 + 2] + (data[i111 + 2] - data[i011 + 2]) * dr
            val outB = (c00B + (c10B - c00B) * dg) + ((c01B + (c11B - c01B) * dg) - (c00B + (c10B - c00B) * dg)) * db

            val finalR = ((rIn + (outR - rIn) * t) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val finalG = ((gIn + (outG - gIn) * t) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val finalB = ((bIn + (outB - bIn) * t) * 255f + 0.5f).toInt().coerceIn(0, 255)

            pixels[i] = (a shl 24) or (finalR shl 16) or (finalG shl 8) or finalB
        }
    }
}
