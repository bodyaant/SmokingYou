package com.smokingtracker.util

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.smokingtracker.ui.theme.findActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val SHARE_CACHE_DIR = "shared_achievements"
private const val CACHE_MAX_AGE_MS = 60L * 60L * 1000L // 1 hour

fun ImageBitmap.toSoftwareBitmap(): Pair<Bitmap, Boolean> {
    val raw = asAndroidBitmap()
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && raw.config == Bitmap.Config.HARDWARE) {
        val copy = raw.copy(Bitmap.Config.ARGB_8888, false)
            ?: throw IllegalStateException("Failed to copy hardware bitmap to software ARGB_8888")
        copy to true
    } else {
        raw to false
    }
}

private fun sanitizeAchievementId(achievementId: String): String =
    achievementId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifEmpty { "badge" }

suspend fun exportShareBitmapToCache(
    context: Context,
    imageBitmap: ImageBitmap,
    achievementId: String,
): Result<Uri> = withContext(Dispatchers.IO) {
    val appContext = context.applicationContext
    var tempBitmap: Bitmap? = null
    try {
        val dir = File(appContext.cacheDir, SHARE_CACHE_DIR)
        if (!dir.exists() && !dir.mkdirs()) {
            return@withContext Result.failure(IOException("Unable to create share cache directory"))
        }

        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { existing ->
            if (now - existing.lastModified() > CACHE_MAX_AGE_MS) {
                existing.delete()
            }
        }

        val safeId = sanitizeAchievementId(achievementId)
        val outFile = File(dir, "achievement_${safeId}_${now}.png")
        val (bitmap, shouldRecycle) = imageBitmap.toSoftwareBitmap()
        if (shouldRecycle) tempBitmap = bitmap

        outFile.outputStream().use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IOException("Failed to encode PNG image")
            }
        }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            outFile,
        )
        Result.success(uri)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        tempBitmap?.recycle()
    }
}

fun launchAchievementImageShare(
    context: Context,
    imageUri: Uri,
    achievementTitle: String,
    shareCaption: String,
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, imageUri)
        putExtra(Intent.EXTRA_TEXT, shareCaption)
        putExtra(Intent.EXTRA_TITLE, achievementTitle)
        // Mandatory on Android 10-17 so the system Sharesheet displays a rich thumbnail preview.
        clipData = ClipData.newRawUri(achievementTitle, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, null).apply {
        if (context.findActivity() == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    context.startActivity(chooser)
}

@RequiresApi(Build.VERSION_CODES.Q)
suspend fun saveShareBitmapToGallery(
    context: Context,
    imageBitmap: ImageBitmap,
    achievementId: String,
): Result<Unit> = withContext(Dispatchers.IO) {
    val appContext = context.applicationContext
    val resolver = appContext.contentResolver
    var insertedUri: Uri? = null
    var tempBitmap: Bitmap? = null
    try {
        val safeId = sanitizeAchievementId(achievementId)
        val fileName = "SmokingYou_${safeId}_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SmokingYou")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext Result.failure(IOException("Failed to create MediaStore entry"))
        insertedUri = uri

        val (bitmap, shouldRecycle) = imageBitmap.toSoftwareBitmap()
        if (shouldRecycle) tempBitmap = bitmap

        val outputStream = resolver.openOutputStream(uri)
            ?: throw IOException("Failed to open MediaStore output stream")
        outputStream.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IOException("Failed to encode PNG image")
            }
        }

        val completedValues = ContentValues().apply {
            put(MediaStore.Images.Media.IS_PENDING, 0)
        }
        resolver.update(uri, completedValues, null, null)
        Result.success(Unit)
    } catch (e: CancellationException) {
        insertedUri?.let { resolver.delete(it, null, null) }
        throw e
    } catch (e: Exception) {
        insertedUri?.let { resolver.delete(it, null, null) }
        Result.failure(e)
    } finally {
        tempBitmap?.recycle()
    }
}

suspend fun writeShareBitmapToUri(
    context: Context,
    uri: Uri,
    imageBitmap: ImageBitmap,
): Result<Unit> = withContext(Dispatchers.IO) {
    val resolver = context.applicationContext.contentResolver
    var tempBitmap: Bitmap? = null
    try {
        val (bitmap, shouldRecycle) = imageBitmap.toSoftwareBitmap()
        if (shouldRecycle) tempBitmap = bitmap

        val outputStream = resolver.openOutputStream(uri)
            ?: return@withContext Result.failure(IOException("Failed to open target output stream"))
        outputStream.use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                throw IOException("Failed to encode PNG image")
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        tempBitmap?.recycle()
    }
}
