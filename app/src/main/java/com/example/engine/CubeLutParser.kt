package com.example.engine

import android.content.Context
import androidx.compose.ui.graphics.ColorMatrix
import com.example.data.LutEntity
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.roundToInt

data class CubeLut3D(
    val title: String?,
    val size: Int,
    val domainMin: FloatArray,
    val domainMax: FloatArray,
    val data: FloatArray // length = size * size * size * 3, R varies fastest, then G, then B
) {
    /**
     * Derives a 4x5 preview ColorMatrix from the 3D LUT's response at black, white,
     * primaries, and midtone gray so the live CameraX viewfinder and preview cards
     * reflect the LUT in real time across all Android 10+ GPUs.
     */
    fun toPreviewColorMatrix(intensity: Float): ColorMatrix {
        val t = intensity.coerceIn(0f, 1f)
        if (t <= 0.001f) return ColorMatrix()

        val black = sample(0f, 0f, 0f)
        val red = sample(1f, 0f, 0f)
        val green = sample(0f, 1f, 0f)
        val blue = sample(0f, 0f, 1f)

        val rGainR = (red[0] - black[0])
        val rGainG = (red[1] - black[1])
        val rGainB = (red[2] - black[2])

        val gGainR = (green[0] - black[0])
        val gGainG = (green[1] - black[1])
        val gGainB = (green[2] - black[2])

        val bGainR = (blue[0] - black[0])
        val bGainG = (blue[1] - black[1])
        val bGainB = (blue[2] - black[2])

        fun lerp(a: Float, b: Float) = a + (b - a) * t

        return ColorMatrix(
            floatArrayOf(
                lerp(1f, rGainR), lerp(0f, gGainR), lerp(0f, bGainR), 0f, lerp(0f, black[0] * 255f),
                lerp(0f, rGainG), lerp(1f, gGainG), lerp(0f, bGainG), 0f, lerp(0f, black[1] * 255f),
                lerp(0f, rGainB), lerp(0f, gGainB), lerp(1f, bGainB), 0f, lerp(0f, black[2] * 255f),
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    fun sample(rIn: Float, gIn: Float, bIn: Float): FloatArray {
        val rNorm = ((rIn - domainMin[0]) / (domainMax[0] - domainMin[0]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
        val gNorm = ((gIn - domainMin[1]) / (domainMax[1] - domainMin[1]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
        val bNorm = ((bIn - domainMin[2]) / (domainMax[2] - domainMin[2]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)

        val maxIdx = (size - 1).toFloat()
        val rf = rNorm * maxIdx
        val gf = gNorm * maxIdx
        val bf = bNorm * maxIdx

        val r0 = rf.toInt().coerceIn(0, size - 1)
        val g0 = gf.toInt().coerceIn(0, size - 1)
        val b0 = bf.toInt().coerceIn(0, size - 1)
        val r1 = (r0 + 1).coerceAtMost(size - 1)
        val g1 = (g0 + 1).coerceAtMost(size - 1)
        val b1 = (b0 + 1).coerceAtMost(size - 1)

        val dr = rf - r0
        val dg = gf - g0
        val db = bf - b0

        val out = FloatArray(3)
        for (ch in 0..2) {
            val c000 = at(r0, g0, b0, ch)
            val c100 = at(r1, g0, b0, ch)
            val c010 = at(r0, g1, b0, ch)
            val c110 = at(r1, g1, b0, ch)
            val c001 = at(r0, g0, b1, ch)
            val c101 = at(r1, g0, b1, ch)
            val c011 = at(r0, g1, b1, ch)
            val c111 = at(r1, g1, b1, ch)

            val c00 = c000 + (c100 - c000) * dr
            val c10 = c010 + (c110 - c010) * dr
            val c01 = c001 + (c101 - c001) * dr
            val c11 = c011 + (c111 - c011) * dr

            val c0 = c00 + (c10 - c00) * dg
            val c1 = c01 + (c11 - c01) * dg

            out[ch] = (c0 + (c1 - c0) * db).coerceIn(0f, 1f)
        }
        return out
    }

    private inline fun at(r: Int, g: Int, b: Int, ch: Int): Float {
        val idx = ((b * size + g) * size + r) * 3 + ch
        return data[idx]
    }
}

object CubeLutParser {

    fun loadLut(context: Context, entity: LutEntity): CubeLut3D {
        return if (entity.filePath.startsWith("asset://")) {
            val assetPath = entity.filePath.removePrefix("asset://")
            context.assets.open(assetPath).use { parse(it) }
        } else {
            File(entity.filePath).inputStream().use { parse(it) }
        }
    }

    fun parse(inputStream: InputStream): CubeLut3D {
        var title: String? = null
        var size3D = -1
        var size1D = -1
        val domainMin = floatArrayOf(0f, 0f, 0f)
        val domainMax = floatArrayOf(1f, 1f, 1f)
        val values = ArrayList<Float>(17 * 17 * 17 * 3)

        BufferedReader(InputStreamReader(inputStream)).use { reader ->
            reader.forEachLine { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine

                when {
                    line.startsWith("TITLE", ignoreCase = true) -> {
                        title = line.substringAfter(" ", "").trim().trim('"')
                    }
                    line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                        size3D = line.substringAfterLast(" ").toIntOrNull()
                            ?: error("Invalid LUT_3D_SIZE line: $line")
                    }
                    line.startsWith("LUT_1D_SIZE", ignoreCase = true) -> {
                        size1D = line.substringAfterLast(" ").toIntOrNull()
                            ?: error("Invalid LUT_1D_SIZE line: $line")
                    }
                    line.startsWith("DOMAIN_MIN", ignoreCase = true) -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            domainMin[0] = parts[1].toFloatOrNull() ?: 0f
                            domainMin[1] = parts[2].toFloatOrNull() ?: 0f
                            domainMin[2] = parts[3].toFloatOrNull() ?: 0f
                        }
                    }
                    line.startsWith("DOMAIN_MAX", ignoreCase = true) -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            domainMax[0] = parts[1].toFloatOrNull() ?: 1f
                            domainMax[1] = parts[2].toFloatOrNull() ?: 1f
                            domainMax[2] = parts[3].toFloatOrNull() ?: 1f
                        }
                    }
                    line.startsWith("LUT_3D_INPUT_RANGE", ignoreCase = true) ||
                    line.startsWith("LUT_1D_INPUT_RANGE", ignoreCase = true) -> {
                        // Optional metadata line
                    }
                    else -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 3) {
                            val r = parts[0].toFloatOrNull()
                            val g = parts[1].toFloatOrNull()
                            val b = parts[2].toFloatOrNull()
                            if (r != null && g != null && b != null) {
                                values.add(r.coerceIn(0f, 1f))
                                values.add(g.coerceIn(0f, 1f))
                                values.add(b.coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
        }

        if (size3D > 1) {
            val expected = size3D * size3D * size3D * 3
            require(values.size >= expected) {
                "Incomplete 3D .CUBE file: expected ${expected / 3} RGB triplets for ${size3D}³ LUT, found ${values.size / 3}."
            }
            val data = FloatArray(expected) { i -> values[i] }
            return CubeLut3D(title, size3D, domainMin, domainMax, data)
        }

        if (size1D > 1 && values.size >= size1D * 3) {
            // Convert 1D LUT into a 17x17x17 3D LUT cleanly
            val n = 17
            val data = FloatArray(n * n * n * 3)
            var idx = 0
            for (b in 0 until n) {
                val bPos = (b.toFloat() / (n - 1)) * (size1D - 1)
                val b0 = bPos.toInt().coerceIn(0, size1D - 1)
                val b1 = (b0 + 1).coerceAtMost(size1D - 1)
                val bf = bPos - b0
                val bOut = values[b0 * 3 + 2] + (values[b1 * 3 + 2] - values[b0 * 3 + 2]) * bf

                for (g in 0 until n) {
                    val gPos = (g.toFloat() / (n - 1)) * (size1D - 1)
                    val g0 = gPos.toInt().coerceIn(0, size1D - 1)
                    val g1 = (g0 + 1).coerceAtMost(size1D - 1)
                    val gf = gPos - g0
                    val gOut = values[g0 * 3 + 1] + (values[g1 * 3 + 1] - values[g0 * 3 + 1]) * gf

                    for (r in 0 until n) {
                        val rPos = (r.toFloat() / (n - 1)) * (size1D - 1)
                        val r0 = rPos.toInt().coerceIn(0, size1D - 1)
                        val r1 = (r0 + 1).coerceAtMost(size1D - 1)
                        val rf = rPos - r0
                        val rOut = values[r0 * 3] + (values[r1 * 3] - values[r0 * 3]) * rf

                        data[idx++] = rOut
                        data[idx++] = gOut
                        data[idx++] = bOut
                    }
                }
            }
            return CubeLut3D(title, n, domainMin, domainMax, data)
        }

        error("Valid LUT_3D_SIZE or LUT_1D_SIZE header not found in .CUBE file.")
    }
}
