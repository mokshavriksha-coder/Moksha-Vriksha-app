package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object MathaConstants {
  const val CORRECT_GURUJI_NAME_EN = "Abhinava Murughendra Shivacharya"
  const val CORRECT_GURUJI_NAME_KN = "ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು"
  const val BOOTSTRAP_ADMIN_EMAIL = "mokshavriksha@gmail.com"
  const val DEFAULT_WHATSAPP_INVITE_URL = "https://chat.whatsapp.com/BAvu8SWraTBBGPGuMLXYB1?mode=wwt"

  val MATERIAL_CATEGORIES: List<Pair<String, String>> = listOf(
    "Food supplies" to "ಅನ್ನದಾನ / ಆಹಾರ ಸಾಮಗ್ರಿ",
    "Books" to "ಪುಸ್ತಕಗಳು",
    "Beds and bedding" to "ಹಾಸಿಗೆ ಮತ್ತು ಹೊದಿಕೆ",
    "Clothing" to "ಬಟ್ಟೆಗಳು",
    "Educational materials" to "ಶೈಕ್ಷಣಿಕ ಸಾಮಗ್ರಿ",
    "Hostel equipment" to "ನಿಲಯದ ಉಪಕರಣಗಳು",
    "Other approved requirements" to "ಇತರ ಅನುಮೋದಿತ ಅಗತ್ಯಗಳು",
  )

  fun sanitizeGurujiName(candidate: String): String {
    val trimmed = candidate.trim()
    if (trimmed.isBlank() || trimmed.contains("gurubasava", ignoreCase = true)) {
      return CORRECT_GURUJI_NAME_EN
    }
    return trimmed
  }

  private val excludedMarkers = listOf(
    "gangadharaeshwara",
    "gangadhareshwara",
    "shivanubhava",
    "history behind shri's math",
    "homeland of the founders",
    "sharanas and shivayogis",
    "ಗಂಗಾಧರೇಶ್ವರರ ಶಿವಾನುಭವ",
    "ಕರ್ನಾಟಕದ ಶರಣರು ಮತ್ತು ಶಿವಯೋಗಿಗಳ",
  )

  fun containsExcludedPamphletContent(candidate: String): Boolean {
    if (candidate.isBlank()) return false
    val lower = candidate.lowercase()
    return excludedMarkers.any { lower.contains(it) } || lower.contains("gurubasava")
  }

  fun sanitizeApprovedAboutText(candidate: String, fallback: String): String {
    if (candidate.isBlank()) return fallback
    return if (containsExcludedPamphletContent(candidate)) fallback else candidate
  }
}

enum class PaymentStatus(val wire: String) {
  INITIATED("initiated"),
  PENDING_VERIFICATION("pending_verification"),
  UNVERIFIED_USER_REPORTED("unverified_user_reported"),
  VERIFIED("verified"),
  FAILED("failed"),
  CANCELLED("cancelled");

  companion object {
    fun fromWire(raw: String?): PaymentStatus =
      entries.firstOrNull { it.wire == raw } ?: PENDING_VERIFICATION
  }
}

enum class DonationCategory(val wire: String) {
  DAILY_SEVA("daily_seva"),
  ONE_DAY_FOOD("one_day_food"),
  MONTHLY("monthly"),
  ANNUAL("annual"),
  ONE_TIME("one_time"),
  OTHER("other"),
  MATERIAL("material");

  companion object {
    fun fromWire(raw: String?): DonationCategory =
      entries.firstOrNull { it.wire == raw } ?: DAILY_SEVA
  }
}

enum class EventCategory(val wire: String) {
  TODAY("today"),
  UPCOMING("upcoming"),
  ANNOUNCEMENT("announcement"),
  COMPLETED("completed");

  companion object {
    fun fromWire(raw: String?): EventCategory =
      entries.firstOrNull { it.wire == raw } ?: UPCOMING
  }
}

enum class BlessingCategory(val wire: String) {
  BLESSING("blessing"),
  DISCOURSE("discourse"),
  MESSAGE("message");

  companion object {
    fun fromWire(raw: String?): BlessingCategory =
      entries.firstOrNull { it.wire == raw } ?: BLESSING
  }
}

enum class RequirementStatus(val wire: String) {
  NEEDED("needed"),
  PARTIALLY_FULFILLED("partially_fulfilled"),
  FULFILLED("fulfilled"),
  INACTIVE("inactive");

  companion object {
    fun fromWire(raw: String?): RequirementStatus =
      entries.firstOrNull { it.wire == raw } ?: NEEDED
  }
}

enum class GalleryMediaType(val wire: String) {
  PHOTO("photo"),
  VIDEO("video"),
  AUDIO("audio");

  companion object {
    fun fromWire(raw: String?): GalleryMediaType =
      entries.firstOrNull { it.wire == raw } ?: PHOTO
  }
}

enum class GalleryMediaCategory(
  val wire: String,
  val labelKn: String,
  val labelEn: String,
) {
  GURUJI("guruji", "ಗುರುಜಿ", "Guruji"),
  MATHA("matha", "ಶ್ರೀಮಠ", "Matha"),
  HOSTEL("hostel", "ವಿದ್ಯಾರ್ಥಿ ನಿಲಯ", "Hostel"),
  BUILDING_PROGRESS("building_progress", "ಕಟ್ಟಡ ಪ್ರಗತಿ", "Building Progress"),
  RELIGIOUS_PROGRAMMES("religious_programmes", "ಧಾರ್ಮಿಕ ಕಾರ್ಯಕ್ರಮಗಳು", "Religious Programmes"),
  COMMUNITY_EVENTS("community_events", "ಸಮುದಾಯ ಕಾರ್ಯಕ್ರಮಗಳು", "Community Events"),
  OTHER("other", "ಇತರೆ", "Other");

  companion object {
    fun fromWire(raw: String?): GalleryMediaCategory =
      entries.firstOrNull { it.wire == raw } ?: OTHER
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Devotee",
  val language: String = "kn",
  val contributorType: String = "none",
  val publicRecognition: Boolean = false,
  val reminderEnabled: Boolean = true,
  val reminderHour: Long = 20L,
  val reminderMinute: Long = 30L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "displayName" to displayName.ifBlank { "Devotee" }.take(100),
    "language" to if (language == "en") "en" else "kn",
    "contributorType" to contributorType,
    "publicRecognition" to publicRecognition,
    "reminderEnabled" to reminderEnabled,
    "reminderHour" to reminderHour.coerceIn(0L, 23L),
    "reminderMinute" to reminderMinute.coerceIn(0L, 59L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class DonationRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val donorDisplayName: String? = null,
  val amountInr: Long = 1L,
  val category: String = DonationCategory.DAILY_SEVA.wire,
  val paymentMethod: String = "upi_qr",
  val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.wire,
  val contributionDateKey: String = "",
  val transactionRef: String? = null,
  val upiTxnRef: String? = null,
  val referenceNote: String? = null,
  val qrConfigId: String? = null,
  val verificationSource: String? = null,
  val verifiedByAdminUid: String? = null,
  val receiptNumber: String? = null,
  val publicAcknowledgement: Boolean = false,
  val wantsReceipt: Boolean = false,
  val hideDonorDetailsOnReceipt: Boolean = false,
  val receiptDonorName: String? = null,
  val isTestTransaction: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "donorDisplayName" to donorDisplayName?.take(100),
    "amountInr" to amountInr.coerceAtLeast(1L),
    "category" to category,
    "paymentMethod" to paymentMethod,
    "paymentStatus" to if (paymentStatus == PaymentStatus.VERIFIED.wire) {
      PaymentStatus.PENDING_VERIFICATION.wire
    } else {
      paymentStatus
    },
    "contributionDateKey" to contributionDateKey.take(20),
    "transactionRef" to transactionRef?.take(120),
    "upiTxnRef" to upiTxnRef?.take(120),
    "referenceNote" to referenceNote?.take(200),
    "qrConfigId" to qrConfigId?.take(128),
    "publicAcknowledgement" to publicAcknowledgement,
    "wantsReceipt" to wantsReceipt,
    "hideDonorDetailsOnReceipt" to hideDonorDetailsOnReceipt,
    "receiptDonorName" to if (wantsReceipt && !hideDonorDetailsOnReceipt) {
      receiptDonorName?.trim()?.takeIf { it.isNotBlank() }?.take(100)
    } else {
      null
    },
    "isTestTransaction" to isTestTransaction,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class PublicContributor(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val contributorType: String = "monthly",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MathaMainConfig(
  @DocumentId val id: String = "",
  val gurujiName: String = MathaConstants.CORRECT_GURUJI_NAME_EN,
  val gurujiTitleKn: String = "ಪರಮಪೂಜ್ಯ ಶ್ರೀ ಷ. ಬ್ರ. ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು",
  val gurujiTitleEn: String = "Paramapujya Abhinava Murughendra Shivacharya",
  val gurujiIntroKn: String = "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ ಹಾಗೂ ಶಾಖಾ ಮಠ ಇಂಡಿಯ ಪೂಜ್ಯ ಗುರುಗಳಾದ ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರ ದಿವ್ಯ ಮಾರ್ಗದರ್ಶನದಲ್ಲಿ ಬಡ ಮತ್ತು ಪ್ರತಿಭಾವಂತ ವಿದ್ಯಾರ್ಥಿಗಳ ಶಿಕ್ಷಣ, ಉಚಿತ ಅನ್ನಪ್ರಸಾದ ಹಾಗೂ ವಸತಿ ನಿಲಯದ ಸೇವಾ ಕಾರ್ಯವು ನಡೆಯುತ್ತಿದೆ.",
  val gurujiIntroEn: String = "Under the guidance of Abhinava Murughendra Shivacharya of Samsthana Hiremath, Shri Kshetra Shirshyad (with Indi branch Matha), dedicated seva is underway to support poor and talented students with free hostel accommodation, food, and educational support.",
  val gurujiPhotoBase64: String? = null,
  val gurujiProfilePublished: Boolean = true,
  val mathaNameKn: String = "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ",
  val mathaNameEn: String = "Samsthana Hiremath, Shri Kshetra Shirshyad",
  val mathaLocationKn: String = "ಶಿರಶ್ಯಾಡ ಗ್ರಾಮ, ತಾ. ಇಂಡಿ, ಜಿ. ವಿಜಯಪುರ, ಕರ್ನಾಟಕ",
  val mathaLocationEn: String = "Shirshyad village, Indi taluka, Vijayapura district, Karnataka, India",
  val aboutHistoryKn: String = "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ ಹಾಗೂ ಶಾಖಾ ಮಠ ಇಂಡಿ, ತಾ. ಇಂಡಿ, ಜಿ. ವಿಜಯಪುರದ ಸೇವಾ ಚಟುವಟಿಕೆಗಳು (ಅನುಮೋದಿತ ಕನ್ನಡ ಪ್ರಕಟಣೆಗಳ ಆಧಾರದ ಮೇಲೆ):\n• ನಿರಂತರ ದಾಸೋಹ (ಉಚಿತ ಅನ್ನಪ್ರಸಾದ ಸೇವೆ)\n• ಪ್ರತಿ ತಿಂಗಳು ಸಾಧು-ಸಂತರಿಂದ ಪ್ರವಚನ\n• ಮಕ್ಕಳಿಗಾಗಿ ಭರತನಾಟ್ಯ ಶಾಲೆ, ಯೋಗ, ಧ್ಯಾನ ಮತ್ತು ಸಂಸ್ಕೃತ ಸಂಗೀತ ಪಾಠ\n• ಕಡಿಮೆ ಖರ್ಚಿನಲ್ಲಿ ಮದುವೆ, ನಿಶ್ಚಿತಾರ್ಥ, ಸೀಮಂತ ಮುಂತಾದ ಸಣ್ಣ ಶುಭ ಸಮಾರಂಭಗಳ ವ್ಯವಸ್ಥೆ",
  val aboutHistoryEn: String = "Samsthana Hiremath, Shri Kshetra Shirshyad (with Indi branch Matha, Indi taluka, Vijayapura district) — Matha activities supported by the approved Kannada announcements:\n• Continuous Dasoha (free food service / Annaprasada)\n• Monthly discourses by saints and sages\n• Planned Bharatanatyam school for children, yoga, meditation, and Sanskrit music classes\n• Low-cost arrangements for small family auspicious ceremonies such as weddings, engagements, and Seemantha",
  val aboutPublished: Boolean = true,
  val mathaHistoryKn: String = "",
  val mathaHistoryEn: String = "",
  val mathaHistoryPublished: Boolean = false,
  val contactPhone: String = "",
  val contactDetailsKn: String = "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ, ತಾ. ಇಂಡಿ, ಜಿ. ವಿಜಯಪುರ.\n(ಅಧಿಕೃತ ದೂರವಾಣಿ ಸಂಖ್ಯೆಗಳನ್ನು ಮಠದ ಆಡಳಿತ ಮಂಡಳಿಯು ಇಲ್ಲಿ ನವೀಕರಿಸಬಹುದು.)",
  val contactDetailsEn: String = "Samsthana Hiremath, Shri Kshetra Shirshyad, Indi taluka, Vijayapura district, Karnataka.\n(Official Matha contact numbers can be confirmed and updated from the Admin Panel.)",
  val hostelTitleKn: String = "ನಮ್ಮ ವಿದ್ಯಾರ್ಥಿ ನಿಲಯ",
  val hostelTitleEn: String = "Our Student Hostel",
  val hostelStatusKn: String = "ನಿರ್ಮಾಣ ಹಂತದಲ್ಲಿದೆ — ಪೂರ್ಣಗೊಳ್ಳುವ ಹಂತಕ್ಕೆ ತಲುಪಿದೆ",
  val hostelStatusEn: String = "Under construction — nearing completion",
  val hostelCapacityTextKn: String = "ಸುಮಾರು 300 ವಿದ್ಯಾರ್ಥಿಗಳಿಗೆ ಉಚಿತ ವಸತಿ ಮತ್ತು ಊಟದ ವ್ಯವಸ್ಥೆ (ಯೋಜಿತ ಸಾಮರ್ಥ್ಯ; ಮಠದ ಅನುಮೋದನೆಗೆ ಒಳಪಟ್ಟಿದೆ).",
  val hostelCapacityTextEn: String = "Planned capacity for approximately 300 students (subject to final Matha confirmation).",
  val hostelFacilitiesKn: String = "• ಪ್ರತಿಭಾನ್ವಿತ ಬಡಮಕ್ಕಳಿಗೆ ಉಚಿತ ಶಿಕ್ಷಣ ವಸತಿ ನಿಲಯ (ಅನುಮೋದಿತ ಕನ್ನಡ ಪ್ರಕಟಣೆಯಲ್ಲಿ 24 ಕೋಣೆಗಳ ಉಲ್ಲೇಖ)\n• ದಾಸೋಹ ಭವನ — ಉಚಿತ ಅನ್ನಪ್ರಸಾದ\n• ಧ್ಯಾನ ಮಂದಿರ\n• ಪಂಚ ಜಗದ್ಗುರುಗಳು, ಸಾಧು-ಸಂತರು ಹಾಗೂ ಪ್ರತಿಷ್ಠಿತ ಅತಿಥಿಗಳಿಗೆ ವಸತಿ ವ್ಯವಸ್ಥೆ\n• ಭರತನಾಟ್ಯ, ಯೋಗ, ಧ್ಯಾನ ಮತ್ತು ಸಂಸ್ಕೃತ ಸಂಗೀತ ಪಾಠದ ಸಂಕಲ್ಪ",
  val hostelFacilitiesEn: String = "• Free education and student hostel accommodation (24 rooms noted in the approved Kannada announcement)\n• Dasoha Bhavana — free nutritious food (Annaprasada)\n• Dhyana Mandira (meditation hall)\n• Guest stay arrangements for visiting Pancha Jagadgurus, saints, and respected visitors\n• Planned classes in Bharatanatyam, yoga, meditation, and Sanskrit music",
  val hostelMilestonesKn: String = "ಕಟ್ಟಡ ಕಾಮಗಾರಿಯು ಪೂರ್ಣಗೊಳ್ಳುವ ಹಂತದಲ್ಲಿದೆ. ಮಠದ ಆಡಳಿತವು ಅಧಿಕೃತ ಪ್ರಗತಿ ಮಾಹಿತಿಗಳನ್ನು ಇಲ್ಲಿ ಪ್ರಕಟಿಸುತ್ತದೆ.",
  val hostelMilestonesEn: String = "Building construction is nearing completion. Official progress milestones and photographs will be published here by the Matha administration.",
  val whatsappInviteUrl: String = MathaConstants.DEFAULT_WHATSAPP_INVITE_URL,
  val whatsappDescKn: String = "ಮೋಕ್ಷ ವೃಕ್ಷ ಭಕ್ತರ ವಾಟ್ಸಾಪ್ ಸಮುದಾಯ. ಆಡಳಿತ ಮಂಡಳಿಯ ದೃಢೀಕರಣದ ನಂತರ ಸೇರ್ಪಡೆ ತೆರೆಯಲಾಗುತ್ತದೆ.",
  val whatsappDescEn: String = "Moksha Vriksha devotee WhatsApp community. Enabled once confirmed current by the Matha admin.",
  val whatsappActive: Boolean = false,
  val dailyAmountInr: Long = 1L,
  val monthlyAmountInr: Long = 30L,
  val annualAmountInr: Long = 365L,
  // Centralized Official Trust Details (no fabricated 80G or registration numbers)
  val trustNameKn: String = "",
  val trustNameEn: String = "",
  val trustDescriptionKn: String = "",
  val trustDescriptionEn: String = "",
  val trustAddressKn: String = "",
  val trustAddressEn: String = "",
  val trustContactKn: String = "",
  val trustContactEn: String = "",
  val trustReceiptNotesKn: String = "",
  val trustReceiptNotesEn: String = "",
  val trustDetailsPublished: Boolean = false,
  // Previous Approved Trust Snapshot for safe rollback
  val prevTrustNameKn: String = "",
  val prevTrustNameEn: String = "",
  val prevTrustDescriptionKn: String = "",
  val prevTrustDescriptionEn: String = "",
  val prevTrustAddressKn: String = "",
  val prevTrustAddressEn: String = "",
  val prevTrustContactKn: String = "",
  val prevTrustContactEn: String = "",
  val prevTrustReceiptNotesKn: String = "",
  val prevTrustReceiptNotesEn: String = "",
  val trustHasPreviousVersion: Boolean = false,
  val updatedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toSaveMap(uid: String, isCreate: Boolean): Map<String, Any> {
    val base = mutableMapOf<String, Any>(
      "gurujiName" to MathaConstants.sanitizeGurujiName(gurujiName).take(120),
      "gurujiTitleKn" to gurujiTitleKn.take(200),
      "gurujiTitleEn" to gurujiTitleEn.take(200),
      "gurujiIntroKn" to gurujiIntroKn.take(4000),
      "gurujiIntroEn" to gurujiIntroEn.take(4000),
      "gurujiProfilePublished" to gurujiProfilePublished,
      "mathaNameKn" to mathaNameKn.ifBlank { "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ" }.take(200),
      "mathaNameEn" to mathaNameEn.ifBlank { "Samsthana Hiremath, Shri Kshetra Shirshyad" }.take(200),
      "mathaLocationKn" to mathaLocationKn.take(300),
      "mathaLocationEn" to mathaLocationEn.take(300),
      "aboutHistoryKn" to MathaConstants.sanitizeApprovedAboutText(aboutHistoryKn, "").take(8000),
      "aboutHistoryEn" to MathaConstants.sanitizeApprovedAboutText(aboutHistoryEn, "").take(8000),
      "aboutPublished" to aboutPublished,
      "mathaHistoryKn" to MathaConstants.sanitizeApprovedAboutText(mathaHistoryKn, "").take(8000),
      "mathaHistoryEn" to MathaConstants.sanitizeApprovedAboutText(mathaHistoryEn, "").take(8000),
      "mathaHistoryPublished" to (mathaHistoryPublished && !MathaConstants.containsExcludedPamphletContent(mathaHistoryEn)),
      "contactPhone" to contactPhone.take(300),
      "contactDetailsKn" to contactDetailsKn.take(2000),
      "contactDetailsEn" to contactDetailsEn.take(2000),
      "hostelTitleKn" to hostelTitleKn.take(200),
      "hostelTitleEn" to hostelTitleEn.take(200),
      "hostelStatusKn" to hostelStatusKn.ifBlank { "ನಿರ್ಮಾಣ ಹಂತದಲ್ಲಿದೆ" }.take(300),
      "hostelStatusEn" to hostelStatusEn.ifBlank { "Under construction — nearing completion" }.take(300),
      "hostelCapacityTextKn" to hostelCapacityTextKn.take(400),
      "hostelCapacityTextEn" to hostelCapacityTextEn.take(400),
      "hostelFacilitiesKn" to hostelFacilitiesKn.take(3000),
      "hostelFacilitiesEn" to hostelFacilitiesEn.take(3000),
      "hostelMilestonesKn" to hostelMilestonesKn.take(3000),
      "hostelMilestonesEn" to hostelMilestonesEn.take(3000),
      "whatsappInviteUrl" to whatsappInviteUrl.take(500),
      "whatsappDescKn" to whatsappDescKn.take(1000),
      "whatsappDescEn" to whatsappDescEn.take(1000),
      "whatsappActive" to whatsappActive,
      "dailyAmountInr" to dailyAmountInr.coerceIn(1L, 10000L),
      "monthlyAmountInr" to monthlyAmountInr.coerceIn(1L, 1000000L),
      "annualAmountInr" to annualAmountInr.coerceIn(1L, 10000000L),
      "trustNameKn" to trustNameKn.trim().take(200),
      "trustNameEn" to trustNameEn.trim().take(200),
      "trustDescriptionKn" to MathaConstants.sanitizeApprovedAboutText(trustDescriptionKn.trim(), "").take(2000),
      "trustDescriptionEn" to MathaConstants.sanitizeApprovedAboutText(trustDescriptionEn.trim(), "").take(2000),
      "trustAddressKn" to trustAddressKn.trim().take(500),
      "trustAddressEn" to trustAddressEn.trim().take(500),
      "trustContactKn" to trustContactKn.trim().take(300),
      "trustContactEn" to trustContactEn.trim().take(300),
      "trustReceiptNotesKn" to MathaConstants.sanitizeApprovedAboutText(trustReceiptNotesKn.trim(), "").take(1000),
      "trustReceiptNotesEn" to MathaConstants.sanitizeApprovedAboutText(trustReceiptNotesEn.trim(), "").take(1000),
      "trustDetailsPublished" to trustDetailsPublished,
      "prevTrustNameKn" to prevTrustNameKn.trim().take(200),
      "prevTrustNameEn" to prevTrustNameEn.trim().take(200),
      "prevTrustDescriptionKn" to MathaConstants.sanitizeApprovedAboutText(prevTrustDescriptionKn.trim(), "").take(2000),
      "prevTrustDescriptionEn" to MathaConstants.sanitizeApprovedAboutText(prevTrustDescriptionEn.trim(), "").take(2000),
      "prevTrustAddressKn" to prevTrustAddressKn.trim().take(500),
      "prevTrustAddressEn" to prevTrustAddressEn.trim().take(500),
      "prevTrustContactKn" to prevTrustContactKn.trim().take(300),
      "prevTrustContactEn" to prevTrustContactEn.trim().take(300),
      "prevTrustReceiptNotesKn" to MathaConstants.sanitizeApprovedAboutText(prevTrustReceiptNotesKn.trim(), "").take(1000),
      "prevTrustReceiptNotesEn" to MathaConstants.sanitizeApprovedAboutText(prevTrustReceiptNotesEn.trim(), "").take(1000),
      "trustHasPreviousVersion" to trustHasPreviousVersion,
      "updatedByUid" to uid,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    val photo = gurujiPhotoBase64?.takeIf { it.isNotBlank() }
    if (photo != null) {
      base["gurujiPhotoBase64"] = photo.take(450000)
    }
    if (isCreate) {
      base["createdAt"] = FieldValue.serverTimestamp()
    } else if (createdAt != null) {
      base["createdAt"] = createdAt
    }
    return base
  }
}

@Keep
@IgnoreExtraProperties
data class DonationQrConfig(
  @DocumentId val id: String = "",
  val qrImageBase64: String = "",
  val beneficiaryName: String = "",
  val upiOrBankSummary: String = "",
  val upiId: String = "",
  val upiPaymentLink: String = "",
  val qrClassification: String = "static_qr",
  val verificationNotes: String = "",
  val accountConfirmed: Boolean = false,
  val qrActive: Boolean = false,
  val updatedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MathaEvent(
  @DocumentId val id: String = "",
  val titleKn: String = "",
  val titleEn: String = "",
  val descriptionKn: String = "",
  val descriptionEn: String = "",
  val category: String = EventCategory.UPCOMING.wire,
  val eventDateText: String = "",
  val eventTimeText: String? = null,
  val locationKn: String? = null,
  val locationEn: String? = null,
  val imageBase64: String? = null,
  val videoUrl: String? = null,
  val galleryMediaId: String? = null,
  val mediaLabel: String? = null,
  val cancelled: Boolean = false,
  val published: Boolean = false,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlessingAudio(
  @DocumentId val id: String = "",
  val titleKn: String = "",
  val titleEn: String = "",
  val descriptionKn: String = "",
  val descriptionEn: String = "",
  val category: String = BlessingCategory.BLESSING.wire,
  val dateText: String = "",
  val audioUrl: String? = null,
  val durationSeconds: Long = 0L,
  val published: Boolean = false,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GalleryMediaItem(
  @DocumentId val id: String = "",
  val titleKn: String = "",
  val titleEn: String = "",
  val descriptionKn: String = "",
  val descriptionEn: String = "",
  val captionKn: String = "",
  val captionEn: String = "",
  val mediaType: String = GalleryMediaType.PHOTO.wire,
  val category: String = GalleryMediaCategory.MATHA.wire,
  val dateText: String = "",
  val imageBase64: String? = null,
  val mediaUrl: String? = null,
  val durationSeconds: Long = 0L,
  val eventId: String? = null,
  val published: Boolean = false,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MaterialRequirement(
  @DocumentId val id: String = "",
  val nameKn: String = "",
  val nameEn: String = "",
  val descriptionKn: String = "",
  val descriptionEn: String = "",
  val category: String = "",
  val quantityRequired: String? = null,
  val quantityReceived: String? = null,
  val requirementStatus: String = RequirementStatus.NEEDED.wire,
  val deliveryInstructionsKn: String? = null,
  val deliveryInstructionsEn: String? = null,
  val contactInfo: String? = null,
  val active: Boolean = true,
  val updatedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HostelUpdate(
  @DocumentId val id: String = "",
  val titleKn: String = "",
  val titleEn: String = "",
  val descriptionKn: String = "",
  val descriptionEn: String = "",
  val dateText: String = "",
  val imageBase64: String? = null,
  val published: Boolean = false,
  val createdByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class EnquiryStatus(val wire: String) {
  SUBMITTED("submitted"),
  CONFIRMED_RECEIVED("confirmed_received"),
  CANCELLED("cancelled");

  companion object {
    fun fromWire(raw: String?): EnquiryStatus =
      entries.firstOrNull { it.wire == raw } ?: SUBMITTED
  }
}

@Keep
@IgnoreExtraProperties
data class MaterialDonationEnquiry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val donorDisplayName: String = "",
  val requirementId: String = "",
  val requirementNameKn: String = "",
  val requirementNameEn: String = "",
  val category: String = "",
  val quantityOffered: String = "",
  val deliveryNotes: String = "",
  val enquiryStatus: String = EnquiryStatus.SUBMITTED.wire,
  val verificationSource: String? = null,
  val verifiedByAdminUid: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> = mapOf(
    "userId" to userId,
    "donorDisplayName" to donorDisplayName.ifBlank { "Devotee" }.take(100),
    "requirementId" to requirementId.take(128),
    "requirementNameKn" to requirementNameKn.take(200),
    "requirementNameEn" to requirementNameEn.take(200),
    "category" to category.take(100),
    "quantityOffered" to quantityOffered.trim().take(150),
    "deliveryNotes" to deliveryNotes.trim().take(500),
    "enquiryStatus" to EnquiryStatus.SUBMITTED.wire,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorEmail: String = "",
  val action: String = "",
  val targetPath: String = "",
  val summary: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminUser(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val label: String = "",
  val addedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)
