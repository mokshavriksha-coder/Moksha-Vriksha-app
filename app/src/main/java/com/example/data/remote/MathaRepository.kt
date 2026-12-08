package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.R
import com.example.data.local.CachedBlessingEntity
import com.example.data.local.CachedEventEntity
import com.example.data.local.CachedGalleryMediaEntity
import com.example.data.local.CachedHostelUpdateEntity
import com.example.data.local.LocalDonationEntity
import com.example.data.local.MokshaDao
import com.example.media.MediaUploadValidator
import com.example.model.AdminAuditLog
import com.example.model.AdminUser
import com.example.model.BlessingAudio
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.EnquiryStatus
import com.example.model.GalleryMediaItem
import com.example.model.HostelUpdate
import com.example.model.MaterialDonationEnquiry
import com.example.model.MaterialRequirement
import com.example.model.MathaConstants
import com.example.model.MathaEvent
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.model.PublicContributor
import com.example.model.UserProfile
import com.example.payment.UpiPaymentHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class MathaRepository(
  private val db: FirebaseFirestore,
  private val dao: MokshaDao,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context, dao: MokshaDao) : this(
    db = FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    dao = dao,
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun requireUserEmail(): String = auth.currentUser?.email ?: ""

  private fun <T> Flow<T>.logAndRethrowFirestore(
    operationType: OperationType,
    path: String,
    expectedUid: String? = null,
  ): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
      handleFirestoreError(toLog, operationType, path)
    }
    throw error
  }

  // --- ADMIN CHECK ---
  fun observeIsAdmin(uid: String): Flow<Boolean> = flow {
    val email = auth.currentUser?.email
    val verified = auth.currentUser?.isEmailVerified == true
    if (verified && email.equals(MathaConstants.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
      emit(true)
      return@flow
    }
    emitAll(
      db.collection("admins").document(uid)
        .snapshots()
        .map { it.exists() }
        .catch { emit(false) }
    )
  }

  // --- USER PROFILE ---
  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    if (uid != userId) error("User mismatch")
    val path = "users/$userId"
    emitAll(
      db.collection("users").document(userId)
        .snapshots()
        .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.GET, path, userId)
    )
  }

  suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    defaultLanguage: String,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val ref = db.collection("users").document(userId)
      val existing = ref.get().await()
      if (!existing.exists()) {
        val profile = UserProfile(
          userId = uid,
          displayName = displayName.ifBlank { "Devotee" }.take(100),
          language = defaultLanguage,
        )
        ref.set(profile.toCreateMap()).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    userId: String,
    displayName: String? = null,
    language: String? = null,
    contributorType: String? = null,
    publicRecognition: Boolean? = null,
    reminderEnabled: Boolean? = null,
    reminderHour: Int? = null,
    reminderMinute: Int? = null,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      displayName?.let { updates["displayName"] = it.ifBlank { "Devotee" }.take(100) }
      language?.let { updates["language"] = if (it == "en") "en" else "kn" }
      contributorType?.let { updates["contributorType"] = it }
      publicRecognition?.let { updates["publicRecognition"] = it }
      reminderEnabled?.let { updates["reminderEnabled"] = it }
      reminderHour?.let { updates["reminderHour"] = it.coerceIn(0, 23).toLong() }
      reminderMinute?.let { updates["reminderMinute"] = it.coerceIn(0, 59).toLong() }
      db.collection("users").document(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun syncPublicContributorOptIn(
    userId: String,
    displayName: String,
    contributorType: String,
    publicRecognition: Boolean,
  ): Result<Unit> {
    val path = "public_contributors/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val ref = db.collection("public_contributors").document(uid)
      if (!publicRecognition || contributorType == "none") {
        val snap = ref.get().await()
        if (snap.exists()) ref.delete().await()
      } else {
        val existing = ref.get().await()
        if (existing.exists()) {
          ref.update(
            mapOf(
              "displayName" to displayName.ifBlank { "Devotee" }.take(100),
              "contributorType" to contributorType,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        } else {
          ref.set(
            mapOf(
              "userId" to uid,
              "displayName" to displayName.ifBlank { "Devotee" }.take(100),
              "contributorType" to contributorType,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observePublicContributors(): Flow<List<PublicContributor>> = flow {
    requireUserId()
    val path = "public_contributors"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(PublicContributor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  // --- MATHA MAIN CONFIG ---
  fun observeMathaConfig(): Flow<MathaMainConfig> = flow {
    requireUserId()
    val path = "matha_config/main"
    emitAll(
      db.collection("matha_config").document("main")
        .snapshots()
        .map { snap ->
          val defaults = MathaMainConfig()
          val cfg = snap.toObject(MathaMainConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: defaults
          val cleanHistKn = MathaConstants.sanitizeApprovedAboutText(cfg.mathaHistoryKn, "")
          val cleanHistEn = MathaConstants.sanitizeApprovedAboutText(cfg.mathaHistoryEn, "")
          cfg.copy(
            gurujiName = MathaConstants.sanitizeGurujiName(cfg.gurujiName),
            aboutHistoryKn = MathaConstants.sanitizeApprovedAboutText(cfg.aboutHistoryKn, defaults.aboutHistoryKn),
            aboutHistoryEn = MathaConstants.sanitizeApprovedAboutText(cfg.aboutHistoryEn, defaults.aboutHistoryEn),
            mathaHistoryKn = cleanHistKn,
            mathaHistoryEn = cleanHistEn,
            mathaHistoryPublished = cfg.mathaHistoryPublished && !MathaConstants.containsExcludedPamphletContent(cfg.mathaHistoryEn),
            trustDescriptionKn = MathaConstants.sanitizeApprovedAboutText(cfg.trustDescriptionKn, ""),
            trustDescriptionEn = MathaConstants.sanitizeApprovedAboutText(cfg.trustDescriptionEn, ""),
            trustReceiptNotesKn = MathaConstants.sanitizeApprovedAboutText(cfg.trustReceiptNotesKn, ""),
            trustReceiptNotesEn = MathaConstants.sanitizeApprovedAboutText(cfg.trustReceiptNotesEn, ""),
            prevTrustDescriptionKn = MathaConstants.sanitizeApprovedAboutText(cfg.prevTrustDescriptionKn, ""),
            prevTrustDescriptionEn = MathaConstants.sanitizeApprovedAboutText(cfg.prevTrustDescriptionEn, ""),
            prevTrustReceiptNotesKn = MathaConstants.sanitizeApprovedAboutText(cfg.prevTrustReceiptNotesKn, ""),
            prevTrustReceiptNotesEn = MathaConstants.sanitizeApprovedAboutText(cfg.prevTrustReceiptNotesEn, ""),
          )
        }
        .logAndRethrowFirestore(OperationType.GET, path)
    )
  }

  suspend fun saveMathaConfig(config: MathaMainConfig): Result<Unit> {
    val path = "matha_config/main"
    return try {
      val uid = requireUserId()
      if (MathaConstants.containsExcludedPamphletContent(config.aboutHistoryEn) ||
        MathaConstants.containsExcludedPamphletContent(config.mathaHistoryEn) ||
        MathaConstants.containsExcludedPamphletContent(config.gurujiName) ||
        MathaConstants.containsExcludedPamphletContent(config.trustDescriptionEn) ||
        MathaConstants.containsExcludedPamphletContent(config.trustReceiptNotesEn)
      ) {
        return Result.failure(
          IllegalArgumentException("Excluded historical pamphlet content or incorrect Guruji name cannot be published.")
        )
      }
      val ref = db.collection("matha_config").document("main")
      val existing = ref.get().await()
      val defaults = MathaMainConfig()
      val sanitized = config.copy(
        gurujiName = MathaConstants.sanitizeGurujiName(config.gurujiName),
        aboutHistoryKn = MathaConstants.sanitizeApprovedAboutText(config.aboutHistoryKn, defaults.aboutHistoryKn),
        aboutHistoryEn = MathaConstants.sanitizeApprovedAboutText(config.aboutHistoryEn, defaults.aboutHistoryEn),
        mathaHistoryKn = MathaConstants.sanitizeApprovedAboutText(config.mathaHistoryKn, ""),
        mathaHistoryEn = MathaConstants.sanitizeApprovedAboutText(config.mathaHistoryEn, ""),
        trustDescriptionKn = MathaConstants.sanitizeApprovedAboutText(config.trustDescriptionKn, ""),
        trustDescriptionEn = MathaConstants.sanitizeApprovedAboutText(config.trustDescriptionEn, ""),
        trustReceiptNotesKn = MathaConstants.sanitizeApprovedAboutText(config.trustReceiptNotesKn, ""),
        trustReceiptNotesEn = MathaConstants.sanitizeApprovedAboutText(config.trustReceiptNotesEn, ""),
        prevTrustDescriptionKn = MathaConstants.sanitizeApprovedAboutText(config.prevTrustDescriptionKn, ""),
        prevTrustDescriptionEn = MathaConstants.sanitizeApprovedAboutText(config.prevTrustDescriptionEn, ""),
        prevTrustReceiptNotesKn = MathaConstants.sanitizeApprovedAboutText(config.prevTrustReceiptNotesKn, ""),
        prevTrustReceiptNotesEn = MathaConstants.sanitizeApprovedAboutText(config.prevTrustReceiptNotesEn, ""),
      )
      if (existing.exists()) {
        val createdAt = existing.getTimestamp("createdAt")
        ref.set(sanitized.copy(createdAt = createdAt).toSaveMap(uid, isCreate = false)).await()
      } else {
        ref.set(sanitized.toSaveMap(uid, isCreate = true)).await()
      }
      logAdminAction("UPDATE_MATHA_CONFIG", path, "Updated Matha/Guruji/Hostel/Trust configuration")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- OFFICIAL DONATION QR ---
  fun observeDonationQr(): Flow<DonationQrConfig?> = flow {
    requireUserId()
    val path = "matha_config/donation_qr"
    emitAll(
      db.collection("matha_config").document("donation_qr")
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(DonationQrConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .logAndRethrowFirestore(OperationType.GET, path)
    )
  }

  suspend fun saveDonationQr(
    qrImageBase64: String,
    beneficiaryName: String,
    upiOrBankSummary: String,
    upiId: String,
    upiPaymentLink: String,
    qrClassification: String,
    verificationNotes: String,
    accountConfirmed: Boolean,
    qrActive: Boolean,
  ): Result<Unit> {
    val path = "matha_config/donation_qr"
    return try {
      val uid = requireUserId()
      val cleanUpiId = upiId.trim()
      if (cleanUpiId.isNotEmpty() && !UpiPaymentHelper.isValidUpiId(cleanUpiId)) {
        return Result.failure(IllegalArgumentException("Enter a valid UPI ID (e.g. mathatrust@sbi) or leave empty for QR-only mode."))
      }
      val cleanLink = upiPaymentLink.trim()
      if (cleanLink.isNotEmpty() && !cleanLink.startsWith("upi://pay", ignoreCase = true)) {
        return Result.failure(IllegalArgumentException("UPI payment link must start with upi://pay or leave empty."))
      }
      val safeClass = if (qrClassification in setOf("static_qr", "dynamic_qr", "upi_id", "payment_link")) {
        qrClassification
      } else {
        "static_qr"
      }
      val check = MediaUploadValidator.validateQrActivation(qrImageBase64, beneficiaryName, accountConfirmed, qrActive)
      if (!check.valid) {
        return Result.failure(IllegalArgumentException(check.errorMessage ?: "Invalid QR configuration"))
      }
      val ref = db.collection("matha_config").document("donation_qr")
      val existing = ref.get().await()
      val payload = mutableMapOf<String, Any>(
        "qrImageBase64" to qrImageBase64,
        "beneficiaryName" to beneficiaryName.trim().take(200),
        "upiOrBankSummary" to upiOrBankSummary.trim().take(300),
        "upiId" to cleanUpiId.take(120),
        "upiPaymentLink" to cleanLink.take(1000),
        "qrClassification" to safeClass,
        "verificationNotes" to verificationNotes.trim().take(500),
        "accountConfirmed" to accountConfirmed,
        "qrActive" to qrActive,
        "updatedByUid" to uid,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (existing.exists()) {
        val createdAt = existing.getTimestamp("createdAt")
        if (createdAt != null) payload["createdAt"] = createdAt
        else payload["createdAt"] = FieldValue.serverTimestamp()
      } else {
        payload["createdAt"] = FieldValue.serverTimestamp()
      }
      ref.set(payload).await()
      logAdminAction("SAVE_DONATION_QR", path, "Updated official donation QR (active=$qrActive, confirmed=$accountConfirmed, type=$safeClass)")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteDonationQr(): Result<Unit> {
    val path = "matha_config/donation_qr"
    return try {
      requireUserId()
      db.collection("matha_config").document("donation_qr").delete().await()
      logAdminAction("DELETE_DONATION_QR", path, "Removed official donation QR")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- EVENTS ---
  fun observePublishedEvents(): Flow<List<MathaEvent>> = flow {
    requireUserId()
    val path = "events"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          val list = snap.toObjects(MathaEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          dao.replaceEvents(list.map {
            CachedEventEntity(
              id = it.id,
              titleKn = it.titleKn,
              titleEn = it.titleEn,
              descriptionKn = it.descriptionKn,
              descriptionEn = it.descriptionEn,
              category = it.category,
              eventDateText = it.eventDateText,
              eventTimeText = it.eventTimeText,
              locationKn = it.locationKn,
              locationEn = it.locationEn,
              imageBase64 = it.imageBase64,
              videoUrl = it.videoUrl,
              galleryMediaId = it.galleryMediaId,
              cancelled = it.cancelled,
            )
          })
          list
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeAllEventsForAdmin(): Flow<List<MathaEvent>> = flow {
    requireUserId()
    val path = "events"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(MathaEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeCachedEvents(): Flow<List<MathaEvent>> =
    dao.observeCachedEvents().map { entities ->
      entities.map {
        MathaEvent(
          id = it.id,
          titleKn = it.titleKn,
          titleEn = it.titleEn,
          descriptionKn = it.descriptionKn,
          descriptionEn = it.descriptionEn,
          category = it.category,
          eventDateText = it.eventDateText,
          eventTimeText = it.eventTimeText,
          locationKn = it.locationKn,
          locationEn = it.locationEn,
          imageBase64 = it.imageBase64,
          videoUrl = it.videoUrl,
          galleryMediaId = it.galleryMediaId,
          cancelled = it.cancelled,
          published = true,
        )
      }
    }

  suspend fun saveEvent(event: MathaEvent): Result<Unit> {
    val isNew = event.id.isBlank()
    val docRef = if (isNew) db.collection("events").document() else db.collection("events").document(event.id)
    val path = docRef.path
    return try {
      val uid = requireUserId()
      val videoCheck = MediaUploadValidator.validateHttpsMediaUrl(event.videoUrl ?: "", allowEmpty = true)
      if (!videoCheck.valid) {
        return Result.failure(IllegalArgumentException(videoCheck.errorMessage ?: "Invalid event video URL"))
      }
      if (isNew) {
        val payload = mapOf(
          "titleKn" to event.titleKn.trim().take(200),
          "titleEn" to event.titleEn.trim().take(200),
          "descriptionKn" to event.descriptionKn.trim().take(4000),
          "descriptionEn" to event.descriptionEn.trim().take(4000),
          "category" to event.category,
          "eventDateText" to event.eventDateText.trim().take(100),
          "eventTimeText" to event.eventTimeText?.trim()?.takeIf { it.isNotBlank() }?.take(100),
          "locationKn" to event.locationKn?.trim()?.takeIf { it.isNotBlank() }?.take(200),
          "locationEn" to event.locationEn?.trim()?.takeIf { it.isNotBlank() }?.take(200),
          "imageBase64" to event.imageBase64?.takeIf { it.isNotBlank() },
          "videoUrl" to event.videoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
          "galleryMediaId" to event.galleryMediaId?.trim()?.takeIf { it.isNotBlank() }?.take(128),
          "mediaLabel" to event.mediaLabel?.trim()?.takeIf { it.isNotBlank() }?.take(200),
          "cancelled" to event.cancelled,
          "published" to event.published,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
        docRef.set(payload).await()
        logAdminAction("CREATE_EVENT", path, "Created event: ${event.titleEn} (published=${event.published})")
      } else {
        val updates = mutableMapOf<String, Any>(
          "titleKn" to event.titleKn.trim().take(200),
          "titleEn" to event.titleEn.trim().take(200),
          "descriptionKn" to event.descriptionKn.trim().take(4000),
          "descriptionEn" to event.descriptionEn.trim().take(4000),
          "category" to event.category,
          "eventDateText" to event.eventDateText.trim().take(100),
          "cancelled" to event.cancelled,
          "published" to event.published,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        updates["eventTimeText"] = event.eventTimeText?.trim()?.takeIf { it.isNotBlank() }?.take(100) ?: FieldValue.delete()
        updates["locationKn"] = event.locationKn?.trim()?.takeIf { it.isNotBlank() }?.take(200) ?: FieldValue.delete()
        updates["locationEn"] = event.locationEn?.trim()?.takeIf { it.isNotBlank() }?.take(200) ?: FieldValue.delete()
        updates["imageBase64"] = event.imageBase64?.takeIf { it.isNotBlank() } ?: FieldValue.delete()
        updates["videoUrl"] = event.videoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000) ?: FieldValue.delete()
        updates["galleryMediaId"] = event.galleryMediaId?.trim()?.takeIf { it.isNotBlank() }?.take(128) ?: FieldValue.delete()
        updates["mediaLabel"] = event.mediaLabel?.trim()?.takeIf { it.isNotBlank() }?.take(200) ?: FieldValue.delete()
        docRef.update(updates).await()
        logAdminAction("UPDATE_EVENT", path, "Updated event: ${event.titleEn} (cancelled=${event.cancelled}, published=${event.published})")
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteEvent(eventId: String): Result<Unit> {
    val path = "events/$eventId"
    return try {
      requireUserId()
      db.collection("events").document(eventId).delete().await()
      logAdminAction("DELETE_EVENT", path, "Deleted event $eventId")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- BLESSINGS ---
  fun observePublishedBlessings(): Flow<List<BlessingAudio>> = flow {
    requireUserId()
    val path = "blessings"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          val list = snap.toObjects(BlessingAudio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          dao.replaceBlessings(list.map {
            CachedBlessingEntity(
              id = it.id,
              titleKn = it.titleKn,
              titleEn = it.titleEn,
              descriptionKn = it.descriptionKn,
              descriptionEn = it.descriptionEn,
              category = it.category,
              dateText = it.dateText,
              audioUrl = it.audioUrl,
              durationSeconds = it.durationSeconds,
            )
          })
          list
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeAllBlessingsForAdmin(): Flow<List<BlessingAudio>> = flow {
    requireUserId()
    val path = "blessings"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(BlessingAudio::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeCachedBlessings(): Flow<List<BlessingAudio>> =
    dao.observeCachedBlessings().map { list ->
      list.map {
        BlessingAudio(
          id = it.id,
          titleKn = it.titleKn,
          titleEn = it.titleEn,
          descriptionKn = it.descriptionKn,
          descriptionEn = it.descriptionEn,
          category = it.category,
          dateText = it.dateText,
          audioUrl = it.audioUrl,
          durationSeconds = it.durationSeconds,
          published = true,
        )
      }
    }

  suspend fun saveBlessing(item: BlessingAudio): Result<Unit> {
    val isNew = item.id.isBlank()
    val docRef = if (isNew) db.collection("blessings").document() else db.collection("blessings").document(item.id)
    val path = docRef.path
    return try {
      val uid = requireUserId()
      val cleanUrl = item.audioUrl?.trim()?.takeIf { it.isNotBlank() }
      if (cleanUrl != null && cleanUrl.startsWith("http", ignoreCase = true)) {
        val urlCheck = MediaUploadValidator.validateHttpsMediaUrl(cleanUrl, allowEmpty = false)
        if (!urlCheck.valid) {
          return Result.failure(IllegalArgumentException(urlCheck.errorMessage ?: "Invalid HTTPS audio URL"))
        }
      }
      if (isNew) {
        val payload = mapOf(
          "titleKn" to item.titleKn.trim().take(200),
          "titleEn" to item.titleEn.trim().take(200),
          "descriptionKn" to item.descriptionKn.trim().take(4000),
          "descriptionEn" to item.descriptionEn.trim().take(4000),
          "category" to item.category,
          "dateText" to item.dateText.trim().take(100),
          "audioUrl" to cleanUrl?.take(1000),
          "durationSeconds" to item.durationSeconds.coerceIn(0L, 86400L),
          "published" to item.published,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
        docRef.set(payload).await()
        logAdminAction("CREATE_BLESSING", path, "Created blessing: ${item.titleEn} (published=${item.published})")
      } else {
        val updates = mutableMapOf<String, Any>(
          "titleKn" to item.titleKn.trim().take(200),
          "titleEn" to item.titleEn.trim().take(200),
          "descriptionKn" to item.descriptionKn.trim().take(4000),
          "descriptionEn" to item.descriptionEn.trim().take(4000),
          "category" to item.category,
          "dateText" to item.dateText.trim().take(100),
          "durationSeconds" to item.durationSeconds.coerceIn(0L, 86400L),
          "published" to item.published,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        updates["audioUrl"] = cleanUrl?.take(1000) ?: FieldValue.delete()
        docRef.update(updates).await()
        logAdminAction("UPDATE_BLESSING", path, "Updated blessing: ${item.titleEn} (published=${item.published})")
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteBlessing(id: String): Result<Unit> {
    val path = "blessings/$id"
    return try {
      requireUserId()
      db.collection("blessings").document(id).delete().await()
      logAdminAction("DELETE_BLESSING", path, "Deleted blessing $id")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- GALLERY MEDIA ---
  fun observePublishedGalleryMedia(): Flow<List<GalleryMediaItem>> = flow {
    requireUserId()
    val path = "gallery_media"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          val list = snap.toObjects(GalleryMediaItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          dao.replaceGalleryMedia(list.map {
            CachedGalleryMediaEntity(
              id = it.id,
              titleKn = it.titleKn,
              titleEn = it.titleEn,
              descriptionKn = it.descriptionKn,
              descriptionEn = it.descriptionEn,
              captionKn = it.captionKn,
              captionEn = it.captionEn,
              mediaType = it.mediaType,
              category = it.category,
              dateText = it.dateText,
              imageBase64 = it.imageBase64,
              mediaUrl = it.mediaUrl,
              durationSeconds = it.durationSeconds,
              eventId = it.eventId,
            )
          })
          list
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeAllGalleryMediaForAdmin(): Flow<List<GalleryMediaItem>> = flow {
    requireUserId()
    val path = "gallery_media"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(GalleryMediaItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeCachedGalleryMedia(): Flow<List<GalleryMediaItem>> =
    dao.observeCachedGalleryMedia().map { entities ->
      entities.map {
        GalleryMediaItem(
          id = it.id,
          titleKn = it.titleKn,
          titleEn = it.titleEn,
          descriptionKn = it.descriptionKn,
          descriptionEn = it.descriptionEn,
          captionKn = it.captionKn,
          captionEn = it.captionEn,
          mediaType = it.mediaType,
          category = it.category,
          dateText = it.dateText,
          imageBase64 = it.imageBase64,
          mediaUrl = it.mediaUrl,
          durationSeconds = it.durationSeconds,
          eventId = it.eventId,
          published = true,
        )
      }
    }

  suspend fun saveGalleryMedia(item: GalleryMediaItem): Result<Unit> {
    val isNew = item.id.isBlank()
    val docRef = if (isNew) db.collection("gallery_media").document() else db.collection("gallery_media").document(item.id)
    val path = docRef.path
    return try {
      val uid = requireUserId()
      val cleanUrl = item.mediaUrl?.trim()?.takeIf { it.isNotBlank() }
      if (cleanUrl != null && cleanUrl.startsWith("http", ignoreCase = true)) {
        val urlCheck = MediaUploadValidator.validateHttpsMediaUrl(cleanUrl, allowEmpty = false)
        if (!urlCheck.valid) {
          return Result.failure(IllegalArgumentException(urlCheck.errorMessage ?: "Invalid HTTPS media URL"))
        }
      }
      if (isNew) {
        val payload = mapOf(
          "titleKn" to item.titleKn.trim().take(200),
          "titleEn" to item.titleEn.trim().take(200),
          "descriptionKn" to item.descriptionKn.trim().take(3000),
          "descriptionEn" to item.descriptionEn.trim().take(3000),
          "captionKn" to item.captionKn.trim().take(500),
          "captionEn" to item.captionEn.trim().take(500),
          "mediaType" to item.mediaType,
          "category" to item.category,
          "dateText" to item.dateText.trim().take(100),
          "imageBase64" to item.imageBase64?.takeIf { it.isNotBlank() },
          "mediaUrl" to cleanUrl?.take(1000),
          "durationSeconds" to item.durationSeconds.coerceIn(0L, 86400L),
          "eventId" to item.eventId?.trim()?.takeIf { it.isNotBlank() }?.take(128),
          "published" to item.published,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
        docRef.set(payload).await()
        logAdminAction("CREATE_GALLERY_MEDIA", path, "Created ${item.mediaType}: ${item.titleEn} (published=${item.published})")
      } else {
        val updates = mutableMapOf<String, Any>(
          "titleKn" to item.titleKn.trim().take(200),
          "titleEn" to item.titleEn.trim().take(200),
          "descriptionKn" to item.descriptionKn.trim().take(3000),
          "descriptionEn" to item.descriptionEn.trim().take(3000),
          "captionKn" to item.captionKn.trim().take(500),
          "captionEn" to item.captionEn.trim().take(500),
          "mediaType" to item.mediaType,
          "category" to item.category,
          "dateText" to item.dateText.trim().take(100),
          "durationSeconds" to item.durationSeconds.coerceIn(0L, 86400L),
          "published" to item.published,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        updates["imageBase64"] = item.imageBase64?.takeIf { it.isNotBlank() } ?: FieldValue.delete()
        updates["mediaUrl"] = cleanUrl?.take(1000) ?: FieldValue.delete()
        updates["eventId"] = item.eventId?.trim()?.takeIf { it.isNotBlank() }?.take(128) ?: FieldValue.delete()
        docRef.update(updates).await()
        logAdminAction("UPDATE_GALLERY_MEDIA", path, "Updated ${item.mediaType}: ${item.titleEn} (published=${item.published})")
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteGalleryMedia(id: String): Result<Unit> {
    val path = "gallery_media/$id"
    return try {
      requireUserId()
      db.collection("gallery_media").document(id).delete().await()
      logAdminAction("DELETE_GALLERY_MEDIA", path, "Deleted media item $id")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- MATERIAL REQUIREMENTS ---
  fun observeActiveMaterialRequirements(): Flow<List<MaterialRequirement>> = flow {
    requireUserId()
    val path = "material_requirements"
    emitAll(
      db.collection(path)
        .whereEqualTo("active", true)
        .snapshots()
        .map { it.toObjects(MaterialRequirement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeAllMaterialRequirementsForAdmin(): Flow<List<MaterialRequirement>> = flow {
    requireUserId()
    val path = "material_requirements"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(MaterialRequirement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  suspend fun saveMaterialRequirement(item: MaterialRequirement): Result<Unit> {
    val isNew = item.id.isBlank()
    val docRef = if (isNew) db.collection("material_requirements").document()
    else db.collection("material_requirements").document(item.id)
    val path = docRef.path
    return try {
      val uid = requireUserId()
      if (isNew) {
        val payload = mapOf(
          "nameKn" to item.nameKn.trim().take(200),
          "nameEn" to item.nameEn.trim().take(200),
          "descriptionKn" to item.descriptionKn.trim().take(2000),
          "descriptionEn" to item.descriptionEn.trim().take(2000),
          "category" to item.category.trim().take(100),
          "quantityRequired" to item.quantityRequired?.trim()?.takeIf { it.isNotBlank() }?.take(150),
          "quantityReceived" to item.quantityReceived?.trim()?.takeIf { it.isNotBlank() }?.take(150),
          "requirementStatus" to item.requirementStatus,
          "deliveryInstructionsKn" to item.deliveryInstructionsKn?.trim()?.takeIf { it.isNotBlank() }?.take(500),
          "deliveryInstructionsEn" to item.deliveryInstructionsEn?.trim()?.takeIf { it.isNotBlank() }?.take(500),
          "contactInfo" to item.contactInfo?.trim()?.takeIf { it.isNotBlank() }?.take(200),
          "active" to item.active,
          "updatedByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
        docRef.set(payload).await()
        logAdminAction("CREATE_MATERIAL", path, "Added material item: ${item.nameEn}")
      } else {
        val updates = mutableMapOf<String, Any>(
          "nameKn" to item.nameKn.trim().take(200),
          "nameEn" to item.nameEn.trim().take(200),
          "descriptionKn" to item.descriptionKn.trim().take(2000),
          "descriptionEn" to item.descriptionEn.trim().take(2000),
          "category" to item.category.trim().take(100),
          "requirementStatus" to item.requirementStatus,
          "active" to item.active,
          "updatedByUid" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        updates["quantityRequired"] = item.quantityRequired?.trim()?.takeIf { it.isNotBlank() }?.take(150) ?: FieldValue.delete()
        updates["quantityReceived"] = item.quantityReceived?.trim()?.takeIf { it.isNotBlank() }?.take(150) ?: FieldValue.delete()
        updates["deliveryInstructionsKn"] = item.deliveryInstructionsKn?.trim()?.takeIf { it.isNotBlank() }?.take(500) ?: FieldValue.delete()
        updates["deliveryInstructionsEn"] = item.deliveryInstructionsEn?.trim()?.takeIf { it.isNotBlank() }?.take(500) ?: FieldValue.delete()
        updates["contactInfo"] = item.contactInfo?.trim()?.takeIf { it.isNotBlank() }?.take(200) ?: FieldValue.delete()
        docRef.update(updates).await()
        logAdminAction("UPDATE_MATERIAL", path, "Updated material item: ${item.nameEn} (${item.requirementStatus}, active=${item.active})")
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteMaterialRequirement(id: String): Result<Unit> {
    val path = "material_requirements/$id"
    return try {
      requireUserId()
      db.collection("material_requirements").document(id).delete().await()
      logAdminAction("DELETE_MATERIAL", path, "Deleted material item $id")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- MATERIAL DONATION ENQUIRIES / PLEDGES ---
  fun observeUserMaterialEnquiries(userId: String): Flow<List<MaterialDonationEnquiry>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "material_pledges"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(MaterialDonationEnquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrowFirestore(OperationType.LIST, path, uid)
    )
  }

  fun observeAllMaterialEnquiriesForAdmin(): Flow<List<MaterialDonationEnquiry>> = flow {
    requireUserId()
    val path = "material_pledges"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(MaterialDonationEnquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  suspend fun submitMaterialDonationEnquiry(enquiry: MaterialDonationEnquiry): Result<String> {
    val docRef = db.collection("material_pledges").document()
    val path = docRef.path
    return try {
      val uid = requireUserId()
      val clean = enquiry.copy(
        userId = uid,
        enquiryStatus = EnquiryStatus.SUBMITTED.wire,
      )
      docRef.set(clean.toCreateMap()).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun cancelUserMaterialEnquiry(pledgeId: String): Result<Unit> {
    val path = "material_pledges/$pledgeId"
    return try {
      requireUserId()
      db.collection("material_pledges").document(pledgeId)
        .update(
          mapOf(
            "enquiryStatus" to EnquiryStatus.CANCELLED.wire,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminReviewMaterialEnquiry(
    pledgeId: String,
    newStatus: EnquiryStatus,
    verificationSource: String,
  ): Result<Unit> {
    val path = "material_pledges/$pledgeId"
    return try {
      val adminUid = requireUserId()
      if (newStatus == EnquiryStatus.CONFIRMED_RECEIVED && verificationSource.trim().length < 3) {
        return Result.failure(IllegalArgumentException("Enter physical receipt confirmation details (min 3 characters)."))
      }
      val updates = mutableMapOf<String, Any>(
        "enquiryStatus" to newStatus.wire,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (verificationSource.isNotBlank()) {
        updates["verificationSource"] = verificationSource.trim().take(200)
        updates["verifiedByAdminUid"] = adminUid
      }
      db.collection("material_pledges").document(pledgeId).update(updates).await()
      logAdminAction("REVIEW_MATERIAL_ENQUIRY", path, "Updated material enquiry to ${newStatus.wire}: $verificationSource")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- HOSTEL UPDATES ---
  fun observePublishedHostelUpdates(): Flow<List<HostelUpdate>> = flow {
    requireUserId()
    val path = "hostel_updates"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          val list = snap.toObjects(HostelUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          dao.replaceHostelUpdates(list.map {
            CachedHostelUpdateEntity(
              id = it.id,
              titleKn = it.titleKn,
              titleEn = it.titleEn,
              descriptionKn = it.descriptionKn,
              descriptionEn = it.descriptionEn,
              dateText = it.dateText,
              imageBase64 = it.imageBase64,
            )
          })
          list
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeAllHostelUpdatesForAdmin(): Flow<List<HostelUpdate>> = flow {
    requireUserId()
    val path = "hostel_updates"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(HostelUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeCachedHostelUpdates(): Flow<List<HostelUpdate>> =
    dao.observeCachedHostelUpdates().map { entities ->
      entities.map {
        HostelUpdate(
          id = it.id,
          titleKn = it.titleKn,
          titleEn = it.titleEn,
          descriptionKn = it.descriptionKn,
          descriptionEn = it.descriptionEn,
          dateText = it.dateText,
          imageBase64 = it.imageBase64,
          published = true,
        )
      }
    }

  suspend fun saveHostelUpdate(update: HostelUpdate): Result<Unit> {
    val isNew = update.id.isBlank()
    val docRef = if (isNew) db.collection("hostel_updates").document()
    else db.collection("hostel_updates").document(update.id)
    val path = docRef.path
    return try {
      val uid = requireUserId()
      if (isNew) {
        val payload = mapOf(
          "titleKn" to update.titleKn.trim().take(200),
          "titleEn" to update.titleEn.trim().take(200),
          "descriptionKn" to update.descriptionKn.trim().take(3000),
          "descriptionEn" to update.descriptionEn.trim().take(3000),
          "dateText" to update.dateText.trim().take(100),
          "imageBase64" to update.imageBase64?.takeIf { it.isNotBlank() },
          "published" to update.published,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
        docRef.set(payload).await()
        logAdminAction("CREATE_HOSTEL_UPDATE", path, "Created hostel update: ${update.titleEn} (published=${update.published})")
      } else {
        val updates = mutableMapOf<String, Any>(
          "titleKn" to update.titleKn.trim().take(200),
          "titleEn" to update.titleEn.trim().take(200),
          "descriptionKn" to update.descriptionKn.trim().take(3000),
          "descriptionEn" to update.descriptionEn.trim().take(3000),
          "dateText" to update.dateText.trim().take(100),
          "published" to update.published,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        updates["imageBase64"] = update.imageBase64?.takeIf { it.isNotBlank() } ?: FieldValue.delete()
        docRef.update(updates).await()
        logAdminAction("UPDATE_HOSTEL_UPDATE", path, "Updated hostel update: ${update.titleEn} (published=${update.published})")
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteHostelUpdate(id: String): Result<Unit> {
    val path = "hostel_updates/$id"
    return try {
      requireUserId()
      db.collection("hostel_updates").document(id).delete().await()
      logAdminAction("DELETE_HOSTEL_UPDATE", path, "Deleted hostel update $id")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- DONATIONS ---
  fun observeUserDonations(userId: String): Flow<List<DonationRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$userId/donations"
    emitAll(
      db.collection("users").document(userId).collection("donations")
        .snapshots()
        .map { snap ->
          val list = snap.toObjects(DonationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
          dao.upsertLocalDonations(list.map {
            LocalDonationEntity(
              id = it.id,
              userId = it.userId,
              amountInr = it.amountInr,
              category = it.category,
              paymentMethod = it.paymentMethod,
              paymentStatus = it.paymentStatus,
              contributionDateKey = it.contributionDateKey,
              transactionRef = it.transactionRef,
              upiTxnRef = it.upiTxnRef,
              referenceNote = it.referenceNote,
              verificationSource = it.verificationSource,
              receiptNumber = it.receiptNumber,
              wantsReceipt = it.wantsReceipt,
              hideDonorDetailsOnReceipt = it.hideDonorDetailsOnReceipt,
              receiptDonorName = it.receiptDonorName,
              createdAtMs = (it.createdAt?.seconds ?: 0L) * 1000L,
            )
          })
          list
        }
        .logAndRethrowFirestore(OperationType.LIST, path, userId)
    )
  }

  fun observeLocalCachedDonations(userId: String): Flow<List<DonationRecord>> =
    dao.observeLocalDonations(userId).map { list ->
      list.map {
        DonationRecord(
          id = it.id,
          userId = it.userId,
          amountInr = it.amountInr,
          category = it.category,
          paymentMethod = it.paymentMethod,
          paymentStatus = it.paymentStatus,
          contributionDateKey = it.contributionDateKey,
          transactionRef = it.transactionRef,
          upiTxnRef = it.upiTxnRef,
          referenceNote = it.referenceNote,
          verificationSource = it.verificationSource,
          receiptNumber = it.receiptNumber,
          wantsReceipt = it.wantsReceipt,
          hideDonorDetailsOnReceipt = it.hideDonorDetailsOnReceipt,
          receiptDonorName = it.receiptDonorName,
        )
      }
    }

  fun observeAllDonationsForAdmin(): Flow<List<DonationRecord>> = flow {
    requireUserId()
    val path = "donations(collectionGroup)"
    emitAll(
      db.collectionGroup("donations")
        .snapshots()
        .map { snap ->
          snap.toObjects(DonationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  suspend fun createDonationRecord(
    userId: String,
    donorDisplayName: String?,
    amountInr: Long,
    category: String,
    paymentMethod: String,
    initialStatus: PaymentStatus,
    contributionDateKey: String,
    transactionRef: String,
    upiTxnRef: String?,
    referenceNote: String?,
    qrConfigId: String?,
    publicAcknowledgement: Boolean,
    wantsReceipt: Boolean = false,
    hideDonorDetailsOnReceipt: Boolean = false,
    receiptDonorName: String? = null,
    isTestTransaction: Boolean = false,
  ): Result<String> {
    val docRef = db.collection("users").document(userId).collection("donations").document()
    val path = docRef.path
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val safeStatus = if (initialStatus == PaymentStatus.VERIFIED) {
        PaymentStatus.PENDING_VERIFICATION
      } else {
        initialStatus
      }
      val record = DonationRecord(
        userId = uid,
        donorDisplayName = donorDisplayName,
        amountInr = amountInr,
        category = category,
        paymentMethod = paymentMethod,
        paymentStatus = safeStatus.wire,
        contributionDateKey = contributionDateKey,
        transactionRef = transactionRef,
        upiTxnRef = upiTxnRef,
        referenceNote = referenceNote,
        qrConfigId = qrConfigId,
        publicAcknowledgement = publicAcknowledgement,
        wantsReceipt = wantsReceipt,
        hideDonorDetailsOnReceipt = hideDonorDetailsOnReceipt,
        receiptDonorName = receiptDonorName,
        isTestTransaction = isTestTransaction,
      )
      docRef.set(record.toCreateMap()).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserDonationStatus(
    userId: String,
    donationId: String,
    newStatus: PaymentStatus,
    paymentMethod: String? = null,
    upiTxnRef: String? = null,
    referenceNote: String? = null,
    wantsReceipt: Boolean? = null,
    hideDonorDetailsOnReceipt: Boolean? = null,
    receiptDonorName: String? = null,
  ): Result<Unit> {
    val path = "users/$userId/donations/$donationId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val safeStatus = if (newStatus == PaymentStatus.VERIFIED) {
        PaymentStatus.UNVERIFIED_USER_REPORTED
      } else {
        newStatus
      }
      val updates = mutableMapOf<String, Any>(
        "paymentStatus" to safeStatus.wire,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      paymentMethod?.let { updates["paymentMethod"] = it }
      upiTxnRef?.takeIf { it.isNotBlank() }?.let { updates["upiTxnRef"] = it.trim().take(120) }
      referenceNote?.takeIf { it.isNotBlank() }?.let { updates["referenceNote"] = it.trim().take(200) }
      wantsReceipt?.let { updates["wantsReceipt"] = it }
      hideDonorDetailsOnReceipt?.let { updates["hideDonorDetailsOnReceipt"] = it }
      if (wantsReceipt != null && hideDonorDetailsOnReceipt != null) {
        val cleanName = if (wantsReceipt && !hideDonorDetailsOnReceipt) {
          receiptDonorName?.trim()?.takeIf { it.isNotBlank() }?.take(100)
        } else {
          null
        }
        updates["receiptDonorName"] = cleanName ?: FieldValue.delete()
      }
      db.collection("users").document(uid).collection("donations").document(donationId)
        .update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateDonationReceiptPreferences(
    userId: String,
    donationId: String,
    wantsReceipt: Boolean,
    hideDonorDetailsOnReceipt: Boolean,
    receiptDonorName: String?,
  ): Result<Unit> {
    val path = "users/$userId/donations/$donationId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val cleanName = if (wantsReceipt && !hideDonorDetailsOnReceipt) {
        receiptDonorName?.trim()?.takeIf { it.isNotBlank() }?.take(100)
      } else {
        null
      }
      val updates = mutableMapOf<String, Any>(
        "wantsReceipt" to wantsReceipt,
        "hideDonorDetailsOnReceipt" to hideDonorDetailsOnReceipt,
        "receiptDonorName" to (cleanName ?: FieldValue.delete()),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("users").document(uid).collection("donations").document(donationId)
        .update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminVerifyDonation(
    donorUserId: String,
    donationId: String,
    contributionDateKey: String,
    newStatus: PaymentStatus,
    verificationSource: String,
    customReceiptNumber: String?,
    note: String?,
  ): Result<Unit> {
    val path = "users/$donorUserId/donations/$donationId"
    return try {
      val adminUid = requireUserId()
      if (newStatus == PaymentStatus.VERIFIED && verificationSource.trim().length < 3) {
        return Result.failure(IllegalArgumentException("Verification source is required to verify a payment."))
      }
      val updates = mutableMapOf<String, Any>(
        "paymentStatus" to newStatus.wire,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (verificationSource.isNotBlank()) {
        updates["verificationSource"] = verificationSource.trim().take(200)
        updates["verifiedByAdminUid"] = adminUid
      }
      if (newStatus == PaymentStatus.VERIFIED) {
        val receiptNo = customReceiptNumber?.trim()?.takeIf { it.isNotBlank() }
          ?: UpiPaymentHelper.generateReceiptNumber(contributionDateKey, donationId)
        updates["receiptNumber"] = receiptNo.take(80)
      } else {
        updates["receiptNumber"] = FieldValue.delete()
      }
      note?.takeIf { it.isNotBlank() }?.let { updates["referenceNote"] = it.trim().take(200) }
      db.collection("users").document(donorUserId).collection("donations").document(donationId)
        .update(updates).await()
      logAdminAction(
        "VERIFY_DONATION",
        path,
        "Updated status to ${newStatus.wire} (source=${verificationSource.take(80)})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- ADMIN AUDIT & STAFF ---
  fun observeAuditLogs(): Flow<List<AdminAuditLog>> = flow {
    requireUserId()
    val path = "admin_audit_logs"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  fun observeAdminUsers(): Flow<List<AdminUser>> = flow {
    requireUserId()
    val path = "admins"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { it.toObjects(AdminUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrowFirestore(OperationType.LIST, path)
    )
  }

  suspend fun addAdminStaff(uid: String, email: String, label: String): Result<Unit> {
    val cleanUid = uid.trim()
    val path = "admins/$cleanUid"
    return try {
      val actorUid = requireUserId()
      val payload = mapOf(
        "uid" to cleanUid,
        "email" to email.trim().take(200),
        "label" to label.trim().ifBlank { "Matha Staff" }.take(100),
        "addedByUid" to actorUid,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      db.collection("admins").document(cleanUid).set(payload).await()
      logAdminAction("ADD_ADMIN_STAFF", path, "Added admin staff $email")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun removeAdminStaff(uid: String): Result<Unit> {
    val path = "admins/$uid"
    return try {
      requireUserId()
      db.collection("admins").document(uid).delete().await()
      logAdminAction("REMOVE_ADMIN_STAFF", path, "Removed admin staff $uid")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private suspend fun logAdminAction(action: String, targetPath: String, summary: String) {
    runCatching {
      val uid = auth.currentUser?.uid ?: return
      val email = requireUserEmail().ifBlank { "admin" }
      db.collection("admin_audit_logs").document().set(
        mapOf(
          "actorUid" to uid,
          "actorEmail" to email.take(200),
          "action" to action.take(100),
          "targetPath" to targetPath.take(200),
          "summary" to summary.take(500),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  suspend fun encodeImageUriToBase64(context: Context, uri: Uri, maxDimPx: Int = 720): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val mime = context.contentResolver.getType(uri)
        var size = 0L
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
          if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.SIZE)
            if (idx >= 0 && !c.isNull(idx)) size = c.getLong(idx)
          }
        }
        val check = MediaUploadValidator.validateImageMetadata(mime, size)
        if (!check.valid) {
          return@withContext Result.failure(IllegalArgumentException(check.errorMessage ?: "Invalid image"))
        }

        val stream = context.contentResolver.openInputStream(uri)
          ?: return@withContext Result.failure(IllegalStateException("Cannot open selected image"))
        val original = stream.use { BitmapFactory.decodeStream(it) }
          ?: return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image"))

        val ratio = minOf(maxDimPx.toFloat() / original.width, maxDimPx.toFloat() / original.height, 1f)
        val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (ratio < 1f) Bitmap.createScaledBitmap(original, targetW, targetH, true) else original

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled != original) scaled.recycle()
        original.recycle()

        val bytes = out.toByteArray()
        if (bytes.size > 380_000) {
          return@withContext Result.failure(IllegalArgumentException("Image too large even after compression"))
        }
        Result.success(Base64.encodeToString(bytes, Base64.NO_WRAP))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
}
