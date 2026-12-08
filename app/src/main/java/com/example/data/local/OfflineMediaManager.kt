package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class OfflineMediaManager(private val context: Context) {
  private val downloadsDir: File
    get() = File(context.filesDir, "moksha_downloads").apply {
      if (!exists()) mkdirs()
    }

  suspend fun saveFromUrl(fileName: String, urlString: String): Result<File> =
    withContext(Dispatchers.IO) {
      try {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val dest = File(downloadsDir, safeName)
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
          connectTimeout = 15000
          readTimeout = 30000
          requestMethod = "GET"
        }
        conn.inputStream.use { input ->
          FileOutputStream(dest).use { output ->
            input.copyTo(output)
          }
        }
        Result.success(dest)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun copyFromContentUri(fileName: String, uri: Uri): Result<File> =
    withContext(Dispatchers.IO) {
      try {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val dest = File(downloadsDir, safeName)
        val input = context.contentResolver.openInputStream(uri)
          ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file"))
        input.use { stream ->
          FileOutputStream(dest).use { output ->
            stream.copyTo(output)
          }
        }
        Result.success(dest)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun saveDrawableCopy(fileName: String, bytes: ByteArray): Result<File> =
    withContext(Dispatchers.IO) {
      try {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val dest = File(downloadsDir, safeName)
        dest.writeBytes(bytes)
        Result.success(dest)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteFile(localPath: String): Boolean = withContext(Dispatchers.IO) {
    runCatching { File(localPath).delete() }.getOrDefault(false)
  }

  fun totalBytesUsed(): Long {
    return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
  }
}
