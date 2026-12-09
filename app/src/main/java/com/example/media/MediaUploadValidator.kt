package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.net.URI

data class ValidationOutcome(
  val valid: Boolean,
  val errorMessage: String? = null,
)

data class InspectedMediaResult(
  val valid: Boolean,
  val displayName: String = "",
  val mimeType: String = "",
  val sizeBytes: Long = 0L,
  val durationSeconds: Long = 0L,
  val thumbnailBase64: String? = null,
  val errorMessage: String? = null,
)

object MediaUploadValidator {
  const val MAX_IMAGE_RAW_BYTES = 15L * 1024L * 1024L
  const val MAX_AUDIO_RAW_BYTES = 25L * 1024L * 1024L
  const val MAX_VIDEO_RAW_BYTES = 100L * 1024L * 1024L
  const val MAX_INLINE_BASE64_CHARS = 450_000

  private val allowedImageMimes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
  private val allowedAudioMimes = setOf(
    "audio/mpeg",
    "audio/mp3",
    "audio/mp4",
    "audio/aac",
    "audio/x-m4a",
    "audio/m4a",
    "audio/wav",
    "audio/x-wav",
    "audio/ogg",
    "audio/flac",
  )
  private val allowedVideoMimes = setOf(
    "video/mp4",
    "video/webm",
    "video/3gpp",
    "video/quicktime",
  )

  fun validateHttpsMediaUrl(raw: String, allowEmpty: Boolean = true): ValidationOutcome {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
      return if (allowEmpty) ValidationOutcome(true) else ValidationOutcome(false, "HTTPS media URL is required.")
    }
    if (trimmed.length > 1000) {
      return ValidationOutcome(false, "URL must be under 1000 characters.")
    }
    val parsed = runCatching { URI(trimmed) }.getOrNull()
    if (!trimmed.startsWith("https://", ignoreCase = true) ||
      parsed?.scheme?.equals("https", ignoreCase = true) != true ||
      parsed.host.isNullOrBlank()
    ) {
      return ValidationOutcome(false, "Please enter a valid https:// media URL with a host and no spaces.")
    }
    return ValidationOutcome(true)
  }

  fun validateImageMetadata(mime: String?, sizeBytes: Long): ValidationOutcome {
    if (!mime.isNullOrBlank() && mime.lowercase() !in allowedImageMimes) {
      return ValidationOutcome(false, "Unsupported image format ($mime). Use JPG, PNG, or WebP.")
    }
    if (sizeBytes > MAX_IMAGE_RAW_BYTES) {
      return ValidationOutcome(false, "Image exceeds 15 MB limit.")
    }
    return ValidationOutcome(true)
  }

  fun validateAudioMetadata(mime: String?, fileName: String?, sizeBytes: Long, durationMs: Long): ValidationOutcome {
    val lowerMime = mime?.lowercase().orEmpty()
    val lowerName = fileName?.lowercase().orEmpty()
    val extOk = lowerName.endsWith(".mp3") || lowerName.endsWith(".m4a") || lowerName.endsWith(".aac") ||
      lowerName.endsWith(".wav") || lowerName.endsWith(".ogg") || lowerName.endsWith(".flac")
    val mimeOk = lowerMime in allowedAudioMimes
    val genericMime = lowerMime.isBlank() || lowerMime == "application/octet-stream"
    if (!mimeOk && !(genericMime && extOk)) {
      return ValidationOutcome(false, "Unsupported audio format. Use MP3, M4A, AAC, WAV, or OGG.")
    }
    if (sizeBytes <= 0L && durationMs <= 0L) {
      return ValidationOutcome(false, "Unable to read audio file.")
    }
    if (sizeBytes > MAX_AUDIO_RAW_BYTES) {
      return ValidationOutcome(false, "Audio file exceeds 25 MB limit.")
    }
    return ValidationOutcome(true)
  }

  fun validateVideoMetadata(mime: String?, fileName: String?, sizeBytes: Long, durationMs: Long): ValidationOutcome {
    val lowerMime = mime?.lowercase().orEmpty()
    val lowerName = fileName?.lowercase().orEmpty()
    val extOk = lowerName.endsWith(".mp4") || lowerName.endsWith(".webm") || lowerName.endsWith(".mov") ||
      lowerName.endsWith(".3gp") || lowerName.endsWith(".mkv")
    val mimeOk = lowerMime in allowedVideoMimes
    val genericMime = lowerMime.isBlank() || lowerMime == "application/octet-stream"
    if (!mimeOk && !(genericMime && extOk)) {
      return ValidationOutcome(false, "Unsupported video format. Use MP4 or WebM.")
    }
    if (sizeBytes <= 0L && durationMs <= 0L) {
      return ValidationOutcome(false, "Unable to read video file.")
    }
    if (sizeBytes > MAX_VIDEO_RAW_BYTES) {
      return ValidationOutcome(false, "Video file exceeds 100 MB limit.")
    }
    return ValidationOutcome(true)
  }

  fun validateQrActivation(qrImageBase64: String, beneficiaryName: String, accountConfirmed: Boolean, qrActive: Boolean): ValidationOutcome {
    if (qrActive) {
      if (!accountConfirmed) {
        return ValidationOutcome(false, "Please confirm that this QR belongs to the official Matha charitable account.")
      }
      if (qrImageBase64.isBlank()) {
        return ValidationOutcome(false, "Official QR image is required before activation.")
      }
      if (beneficiaryName.trim().length < 3) {
        return ValidationOutcome(false, "Verified beneficiary name is required (min 3 characters).")
      }
    }
    return ValidationOutcome(true)
  }

  fun inspectPickedAudio(context: Context, uri: Uri): InspectedMediaResult {
    val mime = context.contentResolver.getType(uri) ?: ""
    val (name, size) = queryNameAndSize(context, uri)
    var durationMs = 0L
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    } catch (e: Exception) {
      return InspectedMediaResult(
        valid = false,
        displayName = name,
        mimeType = mime,
        sizeBytes = size,
        errorMessage = "Audio file could not be decoded: ${e.localizedMessage ?: "invalid file"}",
      )
    } finally {
      runCatching { retriever.release() }
    }
    val check = validateAudioMetadata(mime, name, size, durationMs)
    return InspectedMediaResult(
      valid = check.valid,
      displayName = name,
      mimeType = mime,
      sizeBytes = size,
      durationSeconds = (durationMs / 1000L).coerceAtLeast(0L),
      errorMessage = check.errorMessage,
    )
  }

  fun inspectPickedVideo(context: Context, uri: Uri): InspectedMediaResult {
    val mime = context.contentResolver.getType(uri) ?: ""
    val (name, size) = queryNameAndSize(context, uri)
    var durationMs = 0L
    var thumbBase64: String? = null
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
      val frame = retriever.getFrameAtTime(0L)
      if (frame != null) {
        val ratio = minOf(640f / frame.width, 640f / frame.height, 1f)
        val w = (frame.width * ratio).toInt().coerceAtLeast(1)
        val h = (frame.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (ratio < 1f) Bitmap.createScaledBitmap(frame, w, h, true) else frame
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
        if (scaled != frame) scaled.recycle()
        frame.recycle()
        val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        if (encoded.length <= MAX_INLINE_BASE64_CHARS) {
          thumbBase64 = encoded
        }
      }
    } catch (e: Exception) {
      return InspectedMediaResult(
        valid = false,
        displayName = name,
        mimeType = mime,
        sizeBytes = size,
        errorMessage = "Video file could not be read: ${e.localizedMessage ?: "invalid video"}",
      )
    } finally {
      runCatching { retriever.release() }
    }
    val check = validateVideoMetadata(mime, name, size, durationMs)
    return InspectedMediaResult(
      valid = check.valid,
      displayName = name,
      mimeType = mime,
      sizeBytes = size,
      durationSeconds = (durationMs / 1000L).coerceAtLeast(0L),
      thumbnailBase64 = thumbBase64,
      errorMessage = check.errorMessage,
    )
  }

  private fun queryNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
    var name = uri.lastPathSegment ?: "media_file"
    var size = 0L
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
      }
    }
    return name to size
  }
}
