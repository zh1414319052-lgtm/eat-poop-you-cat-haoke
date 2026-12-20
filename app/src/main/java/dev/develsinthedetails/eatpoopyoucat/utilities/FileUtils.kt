package dev.develsinthedetails.eatpoopyoucat.utilities

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "FileUtils"

private fun currentTimestamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

fun defaultImageFilename(): String = "EPYC-${currentTimestamp()}.png"

fun defaultGifFilename(): String = "EPYC-${currentTimestamp()}.gif"

fun defaultBackupFilename(): String = "EPYC-${currentTimestamp()}.json.gz"

fun saveBitmap(context: Context, bitmap: Bitmap, filename: String = defaultImageFilename()): Uri? {
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val contentResolver = context.contentResolver
    val imageUri: Uri = try {
        contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to insert bitmap into MediaStore", e)
        null
    } ?: return null

    return try {
        val written = contentResolver.openOutputStream(imageUri)?.use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } ?: false
        if (!written) {
            contentResolver.delete(imageUri, null, null)
            return null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            contentResolver.update(imageUri, doneValues, null, null)
        }
        imageUri
    } catch (e: Exception) {
        Log.e(TAG, "Failed to write bitmap output stream", e)
        runCatching { contentResolver.delete(imageUri, null, null) }
        null
    }
}

fun saveGifBytes(context: Context, gifBytes: ByteArray, filename: String = defaultGifFilename()): Uri? {
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/gif")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    }

    val contentResolver = context.contentResolver
    val gifUri: Uri = try {
        contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to insert gif into MediaStore", e)
        null
    } ?: return null

    return try {
        val outputStream = contentResolver.openOutputStream(gifUri)
            ?: throw IllegalStateException("Unable to open output stream for $gifUri")
        outputStream.use { stream ->
            stream.write(gifBytes)
            stream.flush()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            contentResolver.update(gifUri, doneValues, null, null)
        }
        gifUri
    } catch (e: Exception) {
        Log.e(TAG, "Failed to write gif output stream", e)
        runCatching { contentResolver.delete(gifUri, null, null) }
        null
    }
}

fun shareImageUri(context: Context, uri: Uri, mimeType: String = "image/png"): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            type = mimeType
        }
        context.startActivity(Intent.createChooser(intent, null))
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to launch share sheet", e)
        false
    }
}

fun shareMultipleImageUris(context: Context, uris: List<Uri>): Boolean {
    if (uris.isEmpty()) return false
    if (uris.size == 1) return shareImageUri(context, uris.first(), "image/png")
    return try {
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            type = "image/png"
        }
        context.startActivity(Intent.createChooser(intent, null))
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to launch multi-image share sheet", e)
        false
    }
}

fun saveGames(
    context: Context,
    games: List<GameWithEntries>,
    filename: String = defaultBackupFilename()
): String? {
    val normalizedName = if (filename.endsWith(".json.gz")) filename else "$filename.gz"
    val jsonPayload = Json.encodeToString(games)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val saveDirectory = Environment.DIRECTORY_DOWNLOADS
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, normalizedName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/gzip")
            put(MediaStore.MediaColumns.RELATIVE_PATH, saveDirectory)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val contentResolver = context.contentResolver
        val fileUri = try {
            contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to insert backup into Downloads", e)
            null
        } ?: return null

        try {
            val outputStream = contentResolver.openOutputStream(fileUri)
                ?: throw IllegalStateException("Unable to open output stream for $fileUri")
            outputStream.use { stream ->
                Gzip.compress(jsonPayload, stream)
            }
            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            contentResolver.update(fileUri, doneValues, null, null)
            "$saveDirectory/$normalizedName"
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write backup stream", e)
            runCatching { contentResolver.delete(fileUri, null, null) }
            null
        }
    } else {
        try {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, normalizedName)
            FileOutputStream(outFile).use { stream ->
                Gzip.compress(jsonPayload, stream)
            }
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write legacy backup file", e)
            null
        }
    }
}
