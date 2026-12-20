package dev.develsinthedetails.eatpoopyoucat.utilities

import android.content.Context
import android.util.Log
import java.io.InputStream

class ReadMetadata(val context: Context) {
    fun getFullDescription(): String {
        val fileContents = getMetadataFile(context, "full_description.txt")
        if (fileContents.isBlank()) return ""
        val lines = fileContents.trimEnd().split("\n")
        return if (lines.lastOrNull()?.contains("<a href=") == true) {
            lines.dropLast(1).joinToString("\n").trim()
        } else {
            fileContents.trim()
        }
    }

    fun getPrivacyPolicy(): String {
        return getMetadataFile(context, "privacy_policy.txt").trim()
    }

    private fun getMetadataFile(context: Context, filename: String): String {
        val dirName = AppLocaleManager.metadataDirectoryName()
        val localizedDir = "metadata/android/$dirName"
        val fallbackFile = "metadata/android/en-US/$filename"
        val candidateFile = if (
            try {
                context.assets.list(localizedDir)?.contains(filename) == true
            } catch (_: Exception) {
                false
            }
        ) {
            "$localizedDir/$filename"
        } else {
            fallbackFile
        }
        return try {
            val inputStream: InputStream = context.assets.open(candidateFile)
            inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read metadata asset $candidateFile", e)
            ""
        }
    }

    companion object {
        private const val TAG = "ReadMetadata"
    }
}
