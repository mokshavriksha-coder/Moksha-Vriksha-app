package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_events")
data class CachedEventEntity(
  @PrimaryKey val id: String,
  val titleKn: String,
  val titleEn: String,
  val descriptionKn: String,
  val descriptionEn: String,
  val category: String,
  val eventDateText: String,
  val eventTimeText: String?,
  val locationKn: String?,
  val locationEn: String?,
  val imageBase64: String?,
  val videoUrl: String? = null,
  val galleryMediaId: String? = null,
  val cancelled: Boolean = false,
  val cachedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_blessings")
data class CachedBlessingEntity(
  @PrimaryKey val id: String,
  val titleKn: String,
  val titleEn: String,
  val descriptionKn: String,
  val descriptionEn: String,
  val category: String,
  val dateText: String,
  val audioUrl: String?,
  val durationSeconds: Long,
  val cachedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_gallery_media")
data class CachedGalleryMediaEntity(
  @PrimaryKey val id: String,
  val titleKn: String,
  val titleEn: String,
  val descriptionKn: String,
  val descriptionEn: String,
  val captionKn: String,
  val captionEn: String,
  val mediaType: String,
  val category: String,
  val dateText: String,
  val imageBase64: String?,
  val mediaUrl: String?,
  val durationSeconds: Long,
  val eventId: String?,
  val cachedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloaded_media")
data class DownloadedMediaEntity(
  @PrimaryKey val id: String,
  val mediaType: String, // "audio" | "image" | "video"
  val titleKn: String,
  val titleEn: String,
  val subtitleText: String,
  val localFilePath: String,
  val sizeBytes: Long,
  val downloadedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "local_donations")
data class LocalDonationEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val amountInr: Long,
  val category: String,
  val paymentMethod: String,
  val paymentStatus: String,
  val contributionDateKey: String = "",
  val transactionRef: String? = null,
  val upiTxnRef: String? = null,
  val referenceNote: String?,
  val verificationSource: String?,
  val receiptNumber: String? = null,
  val wantsReceipt: Boolean = false,
  val hideDonorDetailsOnReceipt: Boolean = false,
  val receiptDonorName: String? = null,
  val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_hostel_updates")
data class CachedHostelUpdateEntity(
  @PrimaryKey val id: String,
  val titleKn: String,
  val titleEn: String,
  val descriptionKn: String,
  val descriptionEn: String,
  val dateText: String,
  val imageBase64: String?,
  val cachedAtMs: Long = System.currentTimeMillis(),
)
