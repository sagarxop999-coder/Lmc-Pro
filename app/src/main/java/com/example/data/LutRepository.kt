package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.engine.CubeLutParser
import com.example.engine.LmcXmlConfigParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class LutRepository(
    private val context: Context,
    private val lutDao: LutDao
) {
    val allLuts: Flow<List<LutEntity>> = lutDao.observeAllLuts()
    val categories: Flow<List<LutCategoryEntity>> = lutDao.observeCategories()

    suspend fun ensureBuiltInLutsSeeded() = withContext(Dispatchers.IO) {
        val defaultCategories = listOf(
            "Pro Flagship",
            "Rural HDR",
            "LMC XML Configs",
            "Color Grading",
            "8K Mastering",
            "Cinematic",
            "HDR & Night",
            "Imported"
        )
        defaultCategories.forEach { lutDao.insertCategory(LutCategoryEntity(it)) }

        val builtIns = listOf(
            LutEntity(
                id = "builtin_lmc8_8k_hdr_template",
                name = "LMC8 8K HDR",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc8_8k_hdr_template.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.90f,
                description = "From LMC8_8K_HDR_TEMPLATE.xml — wide dynamic range & crisp highlight control.",
                accentHex = 0xFF38BDF8,
                createdAt = 1022L
            ),
            LutEntity(
                id = "builtin_lmc8_4k_hdr_template",
                name = "LMC8 4K HDR",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc8_4k_hdr_template.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.88f,
                description = "From LMC8_4K_HDR_TEMPLATE.xml — natural HDR+ shadow recovery and vivid balanced color.",
                accentHex = 0xFF06B6D4,
                createdAt = 1021L
            ),
            LutEntity(
                id = "builtin_rural_4k_hdr",
                name = "Rural 4K HDR",
                category = "Rural HDR",
                filePath = "asset://luts/rural_4k_hdr_look.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.90f,
                description = "From LMC8_Rural_4K_HDR_Look — vibrant countryside greens, rich skies & clean 4K HDR clarity.",
                accentHex = 0xFF22C55E,
                createdAt = 1019L
            ),
            LutEntity(
                id = "builtin_rural_8k_hdr",
                name = "Rural 8K HDR",
                category = "Rural HDR",
                filePath = "asset://luts/rural_8k_hdr_look.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.90f,
                description = "From LMC8_Rural_8K_HDR_Look — deep dynamic range countryside grade with micro-contrast.",
                accentHex = 0xFF06B6D4,
                createdAt = 1018L
            ),
            LutEntity(
                id = "builtin_lmc_mi12_ultra",
                name = "Mi12Ultra Leica",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_mi12_ultra_leica.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.88f,
                description = "From Mi12Ultra.xml — Leica-inspired contrast & warm skin accuracy.",
                accentHex = 0xFFEF4444,
                createdAt = 1017L
            ),
            LutEntity(
                id = "builtin_lmc_str47_ultimate",
                name = "Str47 Ultimate",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_str47_ultimate.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.88f,
                description = "From Str47_ultimate.xml — balanced flagship contrast and rich foliage.",
                accentHex = 0xFFF59E0B,
                createdAt = 1016L
            ),
            LutEntity(
                id = "builtin_lmc_op9_arcide",
                name = "OP9 Arcide v4.3",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_op9_arcide.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.86f,
                description = "From OP9-RemodArcide-v4.3.xml — clean dynamic range & natural tones.",
                accentHex = 0xFF38BDF8,
                createdAt = 1015L
            ),
            LutEntity(
                id = "builtin_lmc_s20fe_arclib",
                name = "S20FE ArcLib13",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_s20fe_arclib.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From S20FE_LMC13_ArcLib13.08.xml — bright crisp daylight HDR.",
                accentHex = 0xFF3B82F6,
                createdAt = 1014L
            ),
            LutEntity(
                id = "builtin_lmc_a72_arcide",
                name = "A72 Basic 04.08",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_a72_arcide.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From A72 basic 04.08v1 d.xml — reliable everyday color across all phones.",
                accentHex = 0xFF10B981,
                createdAt = 1013L
            ),
            LutEntity(
                id = "builtin_lmc_10tpro",
                name = "10TPro test3-15",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_10tpro_clarity.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From 10TPro_test3-15.xml — clean neutral white balance & crisp edges.",
                accentHex = 0xFF818CF8,
                createdAt = 1012L
            ),
            LutEntity(
                id = "builtin_lmc_m10tp_pk",
                name = "m10tp R13 PK",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_m10tp_r13_pk.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From m10tp_Lmc r13_pk.xml — warm sunlit highlights and clean shadows.",
                accentHex = 0xFFFB923C,
                createdAt = 1011L
            ),
            LutEntity(
                id = "builtin_lmc_mi8_colorka",
                name = "Mi8 R13 Colorka",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_mi8_colorka.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.88f,
                description = "From Mi8_LMC R13_colorka.xml — punchy saturation for landscapes.",
                accentHex = 0xFFF43F5E,
                createdAt = 1010L
            ),
            LutEntity(
                id = "builtin_lmc_mi8_hgb",
                name = "Mi8 R13 HGB",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_mi8_hgb.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From Mi8_LMC R13_HGB.xml — smooth filmic tone curve for portraits.",
                accentHex = 0xFFC084FC,
                createdAt = 1009L
            ),
            LutEntity(
                id = "builtin_lmc_mn10_cfn",
                name = "MN10 1-7CFN",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_mn10_cfn.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From MN10_1-7CFN.xml — balanced high-detail dynamic range look.",
                accentHex = 0xFF2DD4BF,
                createdAt = 1008L
            ),
            LutEntity(
                id = "builtin_lmc_rn9s_sun",
                name = "RN9S Sun",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_rn9s_sun.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.88f,
                description = "From RN9S_sun.xml — golden outdoor sunlight & vibrant foliage.",
                accentHex = 0xFFFACC15,
                createdAt = 1007L
            ),
            LutEntity(
                id = "builtin_lmc_str47_rn7",
                name = "Str47 RN7",
                category = "LMC XML Configs",
                filePath = "asset://luts/lmc_str47_rn7.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "From Str47_RN7.xml — low-noise daylight & indoor shadow recovery.",
                accentHex = 0xFF34D399,
                createdAt = 1006L
            ),
            LutEntity(
                id = "builtin_iphone_16_pro",
                name = "iPhone 16 Pro Natural",
                category = "Pro Flagship",
                filePath = "asset://luts/iphone_16_pro_natural.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.88f,
                description = "Warm-neutral skin tones, crisp highlight rolloff, and balanced natural skies.",
                accentHex = 0xFF60A5FA,
                createdAt = 1005L
            ),
            LutEntity(
                id = "builtin_color_grading",
                name = "Color Grading Master",
                category = "Color Grading",
                filePath = "asset://luts/color_grading_master.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.80f,
                description = "Editorial teal-and-amber studio grade with deep velvety shadows.",
                accentHex = 0xFFF59E0B,
                createdAt = 1004L
            ),
            LutEntity(
                id = "builtin_8k_clarity",
                name = "8K Clarity Crisp",
                category = "8K Mastering",
                filePath = "asset://luts/8k_clarity_crisp.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "High-microcontrast neutral mastering LUT built for ultra-sharp 4K/8K detail.",
                accentHex = 0xFF38BDF8,
                createdAt = 1003L
            ),
            LutEntity(
                id = "builtin_cinematic",
                name = "Cinematic Anamorphic",
                category = "Cinematic",
                filePath = "asset://luts/cinematic_anamorphic.cube",
                isBuiltIn = true,
                isFavorite = true,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "Kodak 2383-inspired film print with matte blacks and warm highlights.",
                accentHex = 0xFFEC4899,
                createdAt = 1002L
            ),
            LutEntity(
                id = "builtin_pixel_hdr",
                name = "Pixel HDR+ Vivid",
                category = "HDR & Night",
                filePath = "asset://luts/pixel_hdr_vivid.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.82f,
                description = "Deep dynamic range punch with vivid sky blues and clean shadow lift.",
                accentHex = 0xFF22C55E,
                createdAt = 1001L
            ),
            LutEntity(
                id = "builtin_night_owl",
                name = "Night Owl Clean",
                category = "HDR & Night",
                filePath = "asset://luts/night_owl_clean.cube",
                isBuiltIn = true,
                isFavorite = false,
                gridSize = 17,
                defaultIntensity = 0.85f,
                description = "Low-light shadow lift with controlled chroma noise for night captures.",
                accentHex = 0xFFA855F7,
                createdAt = 1000L
            )
        )
        lutDao.insertBuiltInsIfMissing(builtIns)
        builtIns.forEach { lut ->
            lutDao.updateBuiltInMeta(lut.id, lut.name, lut.category, lut.description)
        }
    }

    suspend fun toggleFavorite(lut: LutEntity) {
        lutDao.setFavorite(lut.id, !lut.isFavorite)
    }

    suspend fun createCategory(name: String) {
        val clean = name.trim()
        if (clean.isNotEmpty()) {
            lutDao.insertCategory(LutCategoryEntity(clean))
        }
    }

    suspend fun updateLutCategory(lutId: String, category: String) {
        lutDao.updateCategory(lutId, category)
    }

    suspend fun deleteCustomLut(lut: LutEntity) = withContext(Dispatchers.IO) {
        if (!lut.isBuiltIn) {
            runCatching { File(lut.filePath).delete() }
            lutDao.deleteCustomLut(lut.id)
        }
    }

    suspend fun importCubeLut(
        uri: Uri,
        customName: String?,
        category: String,
        defaultIntensity: Float
    ): Result<LutEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val lutsDir = File(context.filesDir, "custom_luts").apply { mkdirs() }
            val rawName = resolveDisplayName(uri) ?: "Imported_LUT.cube"
            val parsedName = customName?.takeIf { it.isNotBlank() }
                ?: rawName.substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "Custom LUT" }

            val contentBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Unable to open LUT or XML file from storage.")

            val previewHead = contentBytes.decodeToString(
                startIndex = 0,
                endIndex = minOf(contentBytes.size, 512)
            )
            val id = "custom_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(lutsDir, "$id.cube")

            val cleanCategory = category.trim().ifEmpty {
                if (LmcXmlConfigParser.isLmcXml(rawName, previewHead)) "LMC XML Configs" else "Imported"
            }
            lutDao.insertCategory(LutCategoryEntity(cleanCategory))

            val entity = if (LmcXmlConfigParser.isLmcXml(rawName, previewHead)) {
                val xmlConfig = LmcXmlConfigParser.parseToCubeLut(contentBytes.inputStream(), parsedName)
                destFile.writeText(xmlConfig.cubeFileContent)
                LutEntity(
                    id = id,
                    name = customName?.takeIf { it.isNotBlank() } ?: xmlConfig.displayName,
                    category = cleanCategory,
                    filePath = destFile.absolutePath,
                    isBuiltIn = false,
                    isFavorite = false,
                    gridSize = xmlConfig.lut.size,
                    defaultIntensity = defaultIntensity.coerceIn(0f, 1f),
                    description = xmlConfig.summary,
                    accentHex = 0xFF38BDF8,
                    createdAt = System.currentTimeMillis()
                )
            } else {
                val parsedLut = CubeLutParser.parse(contentBytes.inputStream())
                destFile.writeBytes(contentBytes)
                LutEntity(
                    id = id,
                    name = parsedLut.title?.takeIf { customName.isNullOrBlank() && it.isNotBlank() } ?: parsedName,
                    category = cleanCategory,
                    filePath = destFile.absolutePath,
                    isBuiltIn = false,
                    isFavorite = false,
                    gridSize = parsedLut.size,
                    defaultIntensity = defaultIntensity.coerceIn(0f, 1f),
                    description = "Imported ${parsedLut.size}³ 3D LUT (.cube)",
                    accentHex = 0xFF38BDF8,
                    createdAt = System.currentTimeMillis()
                )
            }

            lutDao.insertLut(entity)
            entity
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }
}
