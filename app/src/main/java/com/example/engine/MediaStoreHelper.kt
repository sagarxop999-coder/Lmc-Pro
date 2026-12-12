package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.example.data.SavedMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaStoreHelper {

    private const val IMAGE_ALBUM = "Pictures/LMC8Camera"
    private const val VIDEO_ALBUM = "Movies/LMC8Camera"

    fun createTimestampName(prefix: String, ext: String): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)
        return "${prefix}_${fmt.format(Date())}.$ext"
    }

    suspend fun saveJpegToGallery(
        context: Context,
        bitmap: Bitmap,
        quality: Int,
        fileNamePrefix: String,
        sourceExifFile: File? = null,
        processingNote: String? = null
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = createTimestampName(fileNamePrefix, "jpg")

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, IMAGE_ALBUM)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore entry for $displayName")

            try {
                // Compress to temp file first if EXIF preservation or Ultra HDR safety is needed
                val tempOut = File(context.cacheDir, "export_${System.currentTimeMillis()}.jpg")
                tempOut.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(75, 100), out)
                }

                // Preserve safe EXIF metadata (skipping orientation since pixels are already oriented)
                runCatching {
                    val dstExif = ExifInterface(tempOut.absolutePath)
                    if (sourceExifFile != null && sourceExifFile.exists()) {
                        val srcExif = ExifInterface(sourceExifFile.absolutePath)
                        listOf(
                            ExifInterface.TAG_MAKE,
                            ExifInterface.TAG_MODEL,
                            ExifInterface.TAG_DATETIME_ORIGINAL,
                            ExifInterface.TAG_FOCAL_LENGTH,
                            ExifInterface.TAG_F_NUMBER,
                            ExifInterface.TAG_EXPOSURE_TIME,
                            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY
                        ).forEach { tag ->
                            srcExif.getAttribute(tag)?.let { dstExif.setAttribute(tag, it) }
                        }
                    }
                    dstExif.setAttribute(ExifInterface.TAG_SOFTWARE, "LMC 8 Camera Computational Engine")
                    if (!processingNote.isNullOrBlank()) {
                        dstExif.setAttribute(ExifInterface.TAG_USER_COMMENT, processingNote)
                    }
                    dstExif.saveAttributes()
                }

                resolver.openOutputStream(uri)?.use { destStream ->
                    tempOut.inputStream().use { srcStream ->
                        srcStream.copyTo(destStream)
                    }
                } ?: error("Failed to write image stream to Gallery")
                tempOut.delete()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val doneValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(uri, doneValues, null, null)
                }
                uri
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        }
    }

    suspend fun saveFileBytesToGallery(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, IMAGE_ALBUM)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore entry for $displayName")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { it.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    resolver.update(uri, ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }, null, null)
                }
                uri
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        }
    }

    fun createVideoMediaStoreContentValues(prefix: String = "LMC8_VID"): ContentValues {
        val displayName = createTimestampName(prefix, "mp4")
        return ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, VIDEO_ALBUM)
            }
        }
    }

    /**
     * Queries only media created/owned by LMC 8 Camera (Play-policy compliant without
     * requiring READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE).
     */
    suspend fun queryAppGalleryItems(context: Context): List<SavedMediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<SavedMediaItem>()
        val resolver = context.contentResolver

        // Query app-created images
        runCatching {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.DATE_ADDED
            )
            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            } else null
            val args = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                arrayOf("%LMC8Camera%")
            } else null

            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString())
                    items.add(
                        SavedMediaItem(
                            uriString = uri.toString(),
                            displayName = cursor.getString(nameCol) ?: "Photo",
                            isVideo = false,
                            sizeBytes = cursor.getLong(sizeCol),
                            width = cursor.getInt(wCol),
                            height = cursor.getInt(hCol),
                            dateAddedSec = cursor.getLong(dateCol)
                        )
                    )
                }
            }
        }

        // Query app-created videos
        runCatching {
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.WIDTH,
                MediaStore.Video.Media.HEIGHT,
                MediaStore.Video.Media.DATE_ADDED
            )
            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
            } else null
            val args = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                arrayOf("%LMC8Camera%")
            } else null

            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id.toString())
                    items.add(
                        SavedMediaItem(
                            uriString = uri.toString(),
                            displayName = cursor.getString(nameCol) ?: "Video",
                            isVideo = true,
                            sizeBytes = cursor.getLong(sizeCol),
                            width = cursor.getInt(wCol),
                            height = cursor.getInt(hCol),
                            dateAddedSec = cursor.getLong(dateCol)
                        )
                    )
                }
            }
        }

        items.sortedByDescending { it.dateAddedSec }
    }
}
