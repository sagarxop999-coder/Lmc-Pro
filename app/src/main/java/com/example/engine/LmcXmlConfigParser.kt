package com.example.engine

import java.io.InputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class ParsedLmcXmlConfig(
    val displayName: String,
    val lut: CubeLut3D,
    val cubeFileContent: String,
    val summary: String
)

/**
 * Parses LMC 8.4 / GCam .xml configuration profiles (<map> preferences) and converts
 * their CCT saturation, channel gains, shadow/highlight tone curves, contrast, and color
 * transform tuning into a universal 17x17x17 3D .CUBE LUT that runs identically across all
 * Android devices without device-specific libpatcher hooks.
 */
object LmcXmlConfigParser {

    private val tagRegex = Regex(
        """<(string|int|long|float|boolean)\s+name="([^"]+)"(?:\s+value="([^"]*)")?[^>]*>(.*?)</\1>|<(int|long|float|boolean)\s+name="([^"]+)"\s+value="([^"]*)"\s*/>""",
        RegexOption.DOT_MATCHES_ALL
    )

    private val mapNameRegex = Regex("""<map\s+[^>]*name="([^"]+)"""")

    fun isLmcXml(fileName: String?, contentPreview: String): Boolean {
        if (fileName?.endsWith(".xml", ignoreCase = true) == true) return true
        val trimmed = contentPreview.trimStart()
        return trimmed.startsWith("<?xml", ignoreCase = true) || trimmed.startsWith("<map", ignoreCase = true)
    }

    fun parseToCubeLut(
        inputStream: InputStream,
        fallbackName: String = "LMC Config"
    ): ParsedLmcXmlConfig {
        val text = inputStream.bufferedReader().use { it.readText() }
        val prefs = parseMap(text)
        val mapNameAttr = mapNameRegex.find(text)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
        require((prefs.isNotEmpty() || mapNameAttr != null) && (text.contains("<map", ignoreCase = true) || prefs.keys.any { it.contains("key") })) {
            "Not a valid LMC XML configuration file."
        }

        val infoModel = prefs["info_model_key"]?.takeIf { it.isNotBlank() && it != "0" }
            ?: prefs["PROFILE_NAME"]?.takeIf { it.isNotBlank() }
            ?: mapNameAttr
        val cleanFallback = fallbackName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifEmpty { "LMC XML Profile" }
        val title = infoModel ?: cleanFallback
        val isHdr8kHint = title.contains("8K", ignoreCase = true)
        val isHdr4kHint = title.contains("4K", ignoreCase = true) || title.contains("HDR", ignoreCase = true)

        // Extract CCT & saturation multipliers (default ~1.0)
        val satMain = readFloat(prefs, "pref_satCCT_main_key", "pref_satCCT_key") ?: 1.0f
        val satR = readFloat(prefs, "pref_satCCT_R_main_key", "pref_satCCT_R_key", "pref_satCCT_R_2_key") ?: 1.0f
        val satG = readFloat(prefs, "pref_satCCT_G_main_key", "pref_satCCT_G_key", "pref_satCCT_G_2_key") ?: 1.0f
        val satB = readFloat(prefs, "pref_satCCT_B_main_key", "pref_satCCT_B_key", "pref_satCCT_B_2_key") ?: 1.0f

        // Extract White Balance offset & warm/cool balance
        val wbOffset = readFloat(prefs, "CCT_WB_Offset_main_key", "CCT_WB_Offset_key", "CCT_WB_Offset_4_key") ?: 1.0f
        val cwRg = readFloat(prefs, "cw_rg_key", "cw_rg_key_2", "cw_rg_key_3") ?: 0.5925f
        val hBg = readFloat(prefs, "h_bg_key", "h_bg_key_2", "h_bg_key_front") ?: 0.27259f

        // Tone curve & contrast hints
        val darksRaw = readFloat(prefs, "lib_curve_darks_key", "lib_curve_darks_pro_key") ?: 0f
        val whitesRaw = readFloat(prefs, "lib_curve_whites_key", "lib_curve_whites_pro_key") ?: 0f
        val colorTransform = prefs["pref_color_transform_key_main"]?.toIntOrNull() ?: 0
        val colorKey = prefs["pref_color_key"]?.toIntOrNull() ?: 0

        // Normalize into tasteful universal photographic grading parameters
        val templateSatBonus = when {
            isHdr8kHint -> 0.16f
            isHdr4kHint -> 0.12f
            else -> 0.05f
        }
        val satBoost = ((satMain - 1.0f) * 0.65f + if (colorTransform >= 3) 0.10f else templateSatBonus).coerceIn(-0.25f, 0.38f)
        val rGain = (1.0f + (satR - 1.0f) * 0.22f + (wbOffset - 1.0f) * 0.08f + (cwRg - 0.5925f) * 0.25f).coerceIn(0.88f, 1.16f)
        val gGain = (1.0f + (satG - 1.0f) * 0.18f).coerceIn(0.90f, 1.12f)
        val bGain = (1.0f + (satB - 1.0f) * 0.22f - (wbOffset - 1.0f) * 0.08f + (hBg - 0.27259f) * 0.25f).coerceIn(0.88f, 1.16f)

        val baseShadow = if (isHdr8kHint) 0.03f else if (isHdr4kHint) 0.024f else 0.015f
        val baseHighlight = if (isHdr8kHint) 0.06f else if (isHdr4kHint) 0.05f else 0.04f
        val baseContrast = if (isHdr8kHint) 1.12f else if (isHdr4kHint) 1.09f else 1.06f

        val shadowLift = (baseShadow + (darksRaw.coerceIn(-2f, 2f) * 0.015f)).coerceIn(-0.02f, 0.05f)
        val highlightRolloff = (baseHighlight + (whitesRaw.coerceIn(-2f, 2f) * 0.015f) + if (colorKey == 2) 0.02f else 0f).coerceIn(0.01f, 0.09f)
        val contrastSlope = (baseContrast + if (colorTransform == 4) 0.05f else 0.01f).coerceIn(0.98f, 1.16f)

        val n = 17
        val data = FloatArray(n * n * n * 3)
        val sb = StringBuilder(n * n * n * 24)
        sb.appendLine("TITLE \"$title\"")
        sb.appendLine("LUT_3D_SIZE $n")
        sb.appendLine("DOMAIN_MIN 0.0 0.0 0.0")
        sb.appendLine("DOMAIN_MAX 1.0 1.0 1.0")

        var idx = 0
        for (bi in 0 until n) {
            val bIn = bi.toFloat() / (n - 1)
            for (gi in 0 until n) {
                val gIn = gi.toFloat() / (n - 1)
                for (ri in 0 until n) {
                    val rIn = ri.toFloat() / (n - 1)

                    // Smooth S-curve contrast + highlight protection + clean shadow lift
                    fun shapeTone(x: Float): Float {
                        val lifted = (x + shadowLift * (1f - x) * (1f - x)).coerceIn(0f, 1f)
                        val s = ((lifted - 0.5f) * contrastSlope + 0.5f).coerceIn(0f, 1f)
                        val rolled = if (s > 0.72f) {
                            val ex = (s - 0.72f) / 0.28f
                            s - highlightRolloff * ex * ex
                        } else {
                            s
                        }
                        return rolled.pow(0.97f).coerceIn(0f, 1f)
                    }

                    var r = shapeTone(rIn) * rGain
                    var g = shapeTone(gIn) * gGain
                    var b = shapeTone(bIn) * bGain

                    val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    val chroma = max(r, max(g, b)) - min(r, min(g, b))
                    val vibFactor = 1f + satBoost * (1f - chroma * 0.45f)

                    r = (luma + (r - luma) * vibFactor).coerceIn(0f, 1f)
                    g = (luma + (g - luma) * vibFactor).coerceIn(0f, 1f)
                    b = (luma + (b - luma) * vibFactor).coerceIn(0f, 1f)

                    data[idx++] = r
                    data[idx++] = g
                    data[idx++] = b
                    sb.appendLine(String.format(Locale.US, "%.5f %.5f %.5f", r, g, b))
                }
            }
        }

        val cubeLut = CubeLut3D(
            title = title,
            size = n,
            domainMin = floatArrayOf(0f, 0f, 0f),
            domainMax = floatArrayOf(1f, 1f, 1f),
            data = data
        )

        val summary = "LMC XML converted to ${n}³ 3D LUT (Sat ${(1f + satBoost).format2()}x, Contrast ${contrastSlope.format2()}x)"
        return ParsedLmcXmlConfig(
            displayName = title,
            lut = cubeLut,
            cubeFileContent = sb.toString(),
            summary = summary
        )
    }

    private fun parseMap(xmlText: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        tagRegex.findAll(xmlText).forEach { match ->
            val key = match.groupValues[2].ifEmpty { match.groupValues[6] }
            val value = if (match.groupValues[2].isNotEmpty()) {
                match.groupValues[3].ifEmpty { match.groupValues[4] }
            } else {
                match.groupValues[7]
            }
            if (key.isNotEmpty()) {
                map[key] = value.trim()
            }
        }
        return map
    }

    private fun readFloat(prefs: Map<String, String>, vararg keys: String): Float? {
        for (k in keys) {
            val v = prefs[k]?.toFloatOrNull()
            if (v != null && v.isFinite()) return v
        }
        return null
    }

    private fun Float.format2(): String = String.format(Locale.US, "%.2f", this)
}
