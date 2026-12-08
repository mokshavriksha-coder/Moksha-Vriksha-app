package com.example.payment

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object QrShareAndSaveHelper {

  fun decodeBase64QrBitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return runCatching {
      val clean = base64.substringAfter("base64,", base64)
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
  }

  /**
   * Saves the official Matha QR bitmap to Pictures/MokshaVriksha via zero-permission MediaStore
   * on Android 10+ (API 29+), or app-specific external Pictures directory on Android 7–9
   * without requesting any storage permissions.
   */
  fun saveQrBitmapToGallery(context: Context, base64: String): Result<String> {
    val bitmap = decodeBase64QrBitmap(base64)
      ?: return Result.failure(IllegalArgumentException("Official QR image is unavailable."))
    val fileName = "MokshaVriksha_Official_QR_${System.currentTimeMillis()}.png"

    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MokshaVriksha")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: return Result.failure(IllegalStateException("Could not create MediaStore entry."))
        resolver.openOutputStream(uri)?.use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: return Result.failure(IllegalStateException("Could not write QR image."))
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        Result.success("Pictures/MokshaVriksha/$fileName")
      } else {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
          ?: File(context.filesDir, "qr_pictures")
        if (!dir.exists()) dir.mkdirs()
        val dest = File(dir, fileName)
        FileOutputStream(dest).use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        Result.success(dest.name)
      }
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      bitmap.recycle()
    }
  }

  /**
   * Shares the official QR PNG via FileProvider (`cacheDir/qr_share`) so devotees on the same
   * phone can send/open it directly inside their UPI app without leaving storage clutter.
   */
  fun shareQrBitmap(
    context: Context,
    base64: String,
    chooserTitle: String,
    shareSubject: String,
  ): Result<Unit> {
    val bitmap = decodeBase64QrBitmap(base64)
      ?: return Result.failure(IllegalArgumentException("Official QR image is unavailable."))
    return try {
      val shareDir = File(context.cacheDir, "qr_share")
      if (!shareDir.exists()) shareDir.mkdirs()
      val file = File(shareDir, "moksha_vriksha_official_qr.png")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
      )
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(intent, chooserTitle))
      Result.success(Unit)
    } catch (e: Exception) {
      Result.failure(e)
    } finally {
      bitmap.recycle()
    }
  }
}
