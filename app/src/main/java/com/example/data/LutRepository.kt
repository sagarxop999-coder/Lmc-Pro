package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.engine.CubeLutParser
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
            "Color Grading",
            "8K Mastering",
            "Cinematic",
            "HDR & Night",
            "Imported"
        )
        defaultCategories.forEach { lutDao.insertCategory(LutCategoryEntity(it)) }

        if (lutDao.countLuts() > 0) return@withContext

        val builtIns = listOf(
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
                createdAt = 1006L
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
                createdAt = 1005L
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
                createdAt = 1004L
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
                createdAt = 1003L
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
                createdAt = 1002L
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
                createdAt = 1001L
            )
        )
        lutDao.insertAllLuts(builtIns)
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
                ?: error("Unable to open .CUBE file from storage.")

            val parsedLut = CubeLutParser.parse(contentBytes.inputStream())
            val id = "custom_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(lutsDir, "$id.cube")
            destFile.writeBytes(contentBytes)

            val cleanCategory = category.trim().ifEmpty { "Imported" }
            lutDao.insertCategory(LutCategoryEntity(cleanCategory))

            val entity = LutEntity(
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
