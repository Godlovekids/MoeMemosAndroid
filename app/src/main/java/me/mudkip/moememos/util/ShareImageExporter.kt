package me.mudkip.moememos.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.mudkip.moememos.MoeMemosFileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val SHARE_CACHE_PREFIX = "share_memo_"
private const val SHARE_CACHE_MAX_FILES = 5
private val shareFileTimestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS", Locale.US)

private fun buildShareFileName(): String =
    "${SHARE_CACHE_PREFIX}${shareFileTimestampFormatter.format(LocalDateTime.now())}.png"

private inline fun <T> withSoftwareBitmap(bitmap: Bitmap, block: (Bitmap) -> T): T {
    val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        bitmap.config == Bitmap.Config.HARDWARE
    val safeBitmap = if (isHardware) {
        bitmap.copy(Bitmap.Config.ARGB_8888, false)
            ?: throw IOException("Failed to convert hardware bitmap")
    } else {
        bitmap
    }
    return try {
        block(safeBitmap)
    } finally {
        if (safeBitmap !== bitmap) {
            safeBitmap.recycle()
        }
    }
}

suspend fun saveShareBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val fileName = buildShareFileName()
        withSoftwareBitmap(bitmap) { safeBitmap ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MoeMemos")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Failed to create MediaStore record")
                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        if (!safeBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            throw IOException("Failed to encode PNG")
                        }
                    } ?: throw IOException("Failed to open MediaStore output stream")

                    val completeValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, completeValues, null, null)
                    uri
                } catch (error: Throwable) {
                    resolver.delete(uri, null, null)
                    throw error
                }
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picturesDir, "MoeMemos").apply { mkdirs() }
                val targetFile = File(targetDir, fileName)
                FileOutputStream(targetFile).use { stream ->
                    if (!safeBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IOException("Failed to encode PNG")
                    }
                }
                MediaScannerConnection.scanFile(
                    context.applicationContext,
                    arrayOf(targetFile.absolutePath),
                    arrayOf("image/png"),
                    null,
                )
                Uri.fromFile(targetFile)
            }
        }
    }
}

suspend fun writeShareBitmapToCache(
    context: Context,
    bitmap: Bitmap,
): Result<Uri> = withContext(Dispatchers.IO) {
    runCatching {
        val cacheDir = File(context.cacheDir, "images").apply { mkdirs() }
        pruneOldShareCacheFiles(cacheDir)
        val file = File(cacheDir, buildShareFileName())
        withSoftwareBitmap(bitmap) { safeBitmap ->
            FileOutputStream(file).use { stream ->
                if (!safeBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("Failed to encode PNG")
                }
            }
        }
        MoeMemosFileProvider.getFileUri(context, file)
    }
}

private fun pruneOldShareCacheFiles(cacheDir: File) {
    val existing = cacheDir.listFiles { file ->
        file.isFile && file.name.startsWith(SHARE_CACHE_PREFIX) && file.name.endsWith(".png")
    } ?: return
    if (existing.size < SHARE_CACHE_MAX_FILES) return
    existing.sortByDescending { it.lastModified() }
    for (index in (SHARE_CACHE_MAX_FILES - 1) until existing.size) {
        existing[index].delete()
    }
}

fun launchImageShareChooser(
    context: Context,
    imageUri: Uri,
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        clipData = ClipData.newRawUri(null, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}

fun launchPlainTextShareChooser(
    context: Context,
    text: String,
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}
