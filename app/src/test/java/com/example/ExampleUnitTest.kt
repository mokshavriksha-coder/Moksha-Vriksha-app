package com.example

import com.example.data.local.LocalReminderSettings
import com.example.data.local.currentDayKey
import com.example.media.MediaUploadValidator
import com.example.model.AppLanguage
import com.example.model.AssetCatalogue
import com.example.model.BlessingAudio
import com.example.model.DonationCategory
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.EnquiryStatus
import com.example.model.GalleryMediaItem
import com.example.model.HostelUpdate
import com.example.model.MaterialDonationEnquiry
import com.example.model.MathaConstants
import com.example.model.MathaEvent
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.payment.UpiPaymentHelper
import com.example.ui.strings.AppStringsProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun default_language_is_kannada_and_strings_remain_localized() {
    assertEquals(AppLanguage.KANNADA, AppLanguage.fromCode(null))
    assertEquals(AppLanguage.KANNADA, AppLanguage.fromCode("unknown"))
    assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))

    val kn = AppStringsProvider.forLanguage(AppLanguage.KANNADA)
    val en = AppStringsProvider.forLanguage(AppLanguage.ENGLISH)
    assertTrue(kn.dailySevaTitle.contains("₹1"))
    assertTrue(en.mottoBanner.contains("300"))
    assertFalse(en.dailySevaPitch.contains("gurubasava", ignoreCase = true))
    assertFalse(kn.coupletText.contains("gurubasava", ignoreCase = true))
  }

  @Test
  fun guruji_name_sanitizer_enforces_abhinava_murughendra_shivacharya() {
    assertEquals(
      "Abhinava Murughendra Shivacharya",
      MathaConstants.sanitizeGurujiName("Paramapujya Abhinava Gurubasava Shivacharya"),
    )
    assertEquals(
      "Abhinava Murughendra Shivacharya",
      MathaConstants.sanitizeGurujiName(""),
    )
    assertEquals(
      "Abhinava Murughendra Shivacharya",
      MathaMainConfig().gurujiName,
    )
  }

  @Test
  fun excluded_english_pamphlet_and_history_narrative_are_completely_removed() {
    val assetIds = AssetCatalogue.approvedPamphlets.map { it.id }
    assertEquals(listOf("pamphlet_kannada_vertical", "pamphlet_kannada_wide"), assetIds)
    assertFalse(assetIds.contains("pamphlet_english_historical"))

    val defaults = MathaMainConfig()
    val combinedDefaults = listOf(
      defaults.aboutHistoryKn,
      defaults.aboutHistoryEn,
      defaults.mathaHistoryKn,
      defaults.mathaHistoryEn,
      defaults.hostelFacilitiesKn,
      defaults.hostelFacilitiesEn,
      defaults.gurujiIntroKn,
      defaults.gurujiIntroEn,
    ).joinToString(" ").lowercase()

    assertFalse(combinedDefaults.contains("gangadhara"))
    assertFalse(combinedDefaults.contains("shivanubhava"))
    assertFalse(combinedDefaults.contains("sharanas"))
    assertFalse(combinedDefaults.contains("gurubasava"))
    assertFalse(combinedDefaults.contains("history behind shri's math"))

    val sanitized = MathaConstants.sanitizeApprovedAboutText(
      candidate = "Shri Gangadhareshwara of Shirashyada Kshetra and Shivanubhava",
      fallback = defaults.aboutHistoryEn,
    )
    assertEquals(defaults.aboutHistoryEn, sanitized)

    val blockedConfig = defaults.copy(
      mathaHistoryEn = "The History Behind Shri's Math's Journey by Shivanubhava",
      mathaHistoryPublished = true,
    )
    val saveMap = blockedConfig.toSaveMap(uid = "admin_1", isCreate = false)
    assertEquals("", saveMap["mathaHistoryEn"])
    assertEquals(false, saveMap["mathaHistoryPublished"])
  }

  @Test
  fun client_donation_record_never_self_verifies_on_creation() {
    val record = DonationRecord(
      userId = "user_1",
      amountInr = 1L,
      category = DonationCategory.DAILY_SEVA.wire,
      paymentMethod = "upi_qr",
      paymentStatus = PaymentStatus.VERIFIED.wire,
    )
    val map = record.toCreateMap()
    assertEquals(PaymentStatus.PENDING_VERIFICATION.wire, map["paymentStatus"])
    assertFalse(map.containsKey("verificationSource"))
    assertFalse(map.containsKey("verifiedByAdminUid"))
  }

  @Test
  fun reminder_settings_accurately_evaluate_pause_skip_and_snooze_windows() {
    val now = 1_700_000_000_000L
    val today = currentDayKey(now)
    val base = LocalReminderSettings(enabled = true, hour = 20, minute = 30)
    assertFalse(base.isPausedNow(now))
    assertFalse(base.isSkippedToday(today))
    assertFalse(base.isSnoozedNow(now))

    assertTrue(base.copy(pausedUntilEpochMs = now + 10_000L).isPausedNow(now))
    assertTrue(base.copy(skippedDateKey = today).isSkippedToday(today))
    assertTrue(base.copy(snoozedUntilEpochMs = now + 60_000L).isSnoozedNow(now))
  }

  @Test
  fun new_admin_content_entities_default_to_unpublished_drafts_and_unconfirmed_qr() {
    assertFalse(GalleryMediaItem().published)
    assertFalse(BlessingAudio().published)
    assertFalse(MathaEvent().published)
    assertFalse(MathaEvent().cancelled)
    assertFalse(HostelUpdate().published)
    assertFalse(DonationQrConfig().accountConfirmed)
    assertFalse(DonationQrConfig().qrActive)
    assertFalse(MathaMainConfig().mathaHistoryPublished)
  }

  @Test
  fun material_categories_match_all_seven_approved_options() {
    assertEquals(
      listOf(
        "Food supplies",
        "Books",
        "Beds and bedding",
        "Clothing",
        "Educational materials",
        "Hostel equipment",
        "Other approved requirements",
      ),
      MathaConstants.MATERIAL_CATEGORIES.map { it.first },
    )
  }

  @Test
  fun media_upload_validators_enforce_https_format_size_and_qr_account_confirmation() {
    assertTrue(MediaUploadValidator.validateHttpsMediaUrl("", allowEmpty = true).valid)
    assertFalse(MediaUploadValidator.validateHttpsMediaUrl("", allowEmpty = false).valid)
    assertFalse(MediaUploadValidator.validateHttpsMediaUrl("http://insecure.example.com/a.mp3").valid)
    assertFalse(MediaUploadValidator.validateHttpsMediaUrl("https://has spaces.com/a.mp4").valid)
    assertFalse(MediaUploadValidator.validateHttpsMediaUrl("https:///missing-host/a.mp3").valid)
    assertFalse(MediaUploadValidator.validateHttpsMediaUrl("https://?missing-host/a.mp3").valid)
    assertTrue(MediaUploadValidator.validateHttpsMediaUrl("https://cdn.example.org/matha/blessing.mp3").valid)

    assertTrue(MediaUploadValidator.validateImageMetadata("image/jpeg", 250_000L).valid)
    assertTrue(MediaUploadValidator.validateImageMetadata("image/webp", 250_000L).valid)
    assertFalse(MediaUploadValidator.validateImageMetadata("image/svg+xml", 50_000L).valid)
    assertFalse(MediaUploadValidator.validateImageMetadata("application/pdf", 50_000L).valid)
    assertFalse(MediaUploadValidator.validateImageMetadata("image/png", 20L * 1024L * 1024L).valid)

    assertTrue(MediaUploadValidator.validateAudioMetadata("audio/mpeg", "blessing.mp3", 1_000_000L, 45_000L).valid)
    assertFalse(MediaUploadValidator.validateAudioMetadata("audio/x-unknown", "notes.bin", 1_000L, 10_000L).valid)
    assertFalse(MediaUploadValidator.validateAudioMetadata("text/plain", "disguised.mp3", 1_000L, 10_000L).valid)
    assertTrue(MediaUploadValidator.validateAudioMetadata("application/octet-stream", "fallback.mp3", 1_000L, 10_000L).valid)
    assertFalse(MediaUploadValidator.validateAudioMetadata("text/plain", "notes.txt", 1_000L, 0L).valid)
    assertFalse(MediaUploadValidator.validateAudioMetadata("audio/mpeg", "huge.mp3", 30L * 1024L * 1024L, 120_000L).valid)

    assertTrue(MediaUploadValidator.validateVideoMetadata("video/mp4", "hostel.mp4", 5_000_000L, 20_000L).valid)
    assertFalse(MediaUploadValidator.validateVideoMetadata("video/x-unknown", "clip.bin", 10_000L, 20_000L).valid)
    assertFalse(MediaUploadValidator.validateVideoMetadata("text/plain", "disguised.mp4", 10_000L, 20_000L).valid)
    assertTrue(MediaUploadValidator.validateVideoMetadata("application/octet-stream", "fallback.mp4", 10_000L, 20_000L).valid)
    assertFalse(MediaUploadValidator.validateVideoMetadata("image/jpeg", "photo.jpg", 10_000L, 0L).valid)
    assertFalse(MediaUploadValidator.validateVideoMetadata("video/mp4", "huge.mp4", 120L * 1024L * 1024L, 60_000L).valid)

    assertFalse(
      MediaUploadValidator.validateQrActivation(
        qrImageBase64 = "abc12345678901234567890",
        beneficiaryName = "Matha Trust",
        accountConfirmed = false,
        qrActive = true,
      ).valid
    )
    assertFalse(
      MediaUploadValidator.validateQrActivation(
        qrImageBase64 = "",
        beneficiaryName = "Matha Trust",
        accountConfirmed = true,
        qrActive = true,
      ).valid
    )
    assertTrue(
      MediaUploadValidator.validateQrActivation(
        qrImageBase64 = "abc12345678901234567890",
        beneficiaryName = "Samsthana Hiremath Trust",
        accountConfirmed = true,
        qrActive = true,
      ).valid
    )
  }

  @Test
  fun upi_helper_inspects_static_vs_vpa_qr_and_locks_daily_seva_to_1_rupee() {
    val staticOnlyQr = DonationQrConfig(
      qrImageBase64 = "abc12345678901234567890",
      beneficiaryName = "Samsthana Hiremath Shirshyad Trust",
      accountConfirmed = true,
      qrActive = true,
    )
    val staticInspection = UpiPaymentHelper.inspectQrConfig(staticOnlyQr)
    assertFalse(staticInspection.hasDirectUpiPaymentTarget)
    assertNull(
      UpiPaymentHelper.buildOfficialUpiPayUri(staticOnlyQr, 1L, DonationCategory.DAILY_SEVA, "MV1001")
    )

    val vpaQr = staticOnlyQr.copy(
      upiId = "moksha@sbi",
      qrClassification = "upi_id",
    )
    val uriDaily = UpiPaymentHelper.buildOfficialUpiPayUri(vpaQr, 500L, DonationCategory.DAILY_SEVA, "MV1002")
    assertNotNull(uriDaily)
    assertTrue(uriDaily!!.contains("pa=moksha%40sbi"))
    assertTrue(uriDaily.contains("am=1.00")) // Locked strictly to ₹1 for DAILY_SEVA!
    assertTrue(uriDaily.contains("cu=INR"))

    val uriAnnual = UpiPaymentHelper.buildOfficialUpiPayUri(vpaQr, 365L, DonationCategory.ANNUAL, "MV1003")
    assertTrue(uriAnnual!!.contains("am=365.00"))
  }

  @Test
  fun upi_activity_result_never_auto_verifies_on_client() {
    val reportedSuccess = UpiPaymentHelper.parseUpiActivityResult(
      isResultOk = true,
      isCancelledResult = false,
      responseExtra = "txnId=UPI999&responseCode=00&Status=SUCCESS&txnRef=MV999",
      txnRefExtra = null,
    )
    assertEquals(PaymentStatus.UNVERIFIED_USER_REPORTED, reportedSuccess.status)
    assertEquals("MV999", reportedSuccess.gatewayTxnRef)

    val cancelled = UpiPaymentHelper.parseUpiActivityResult(
      isResultOk = false,
      isCancelledResult = true,
      responseExtra = null,
      txnRefExtra = null,
    )
    assertEquals(PaymentStatus.CANCELLED, cancelled.status)

    val failed = UpiPaymentHelper.parseUpiActivityResult(
      isResultOk = true,
      isCancelledResult = false,
      responseExtra = "Status=FAILURE",
      txnRefExtra = null,
    )
    assertEquals(PaymentStatus.FAILED, failed.status)
  }

  @Test
  fun daily_status_tracking_annual_badge_and_receipt_gating_enforce_verification() {
    val today = "2026-12-08"
    val records = listOf(
      DonationRecord(
        id = "d_fail",
        category = DonationCategory.DAILY_SEVA.wire,
        paymentStatus = PaymentStatus.FAILED.wire,
        contributionDateKey = today,
      ),
      DonationRecord(
        id = "d_pending",
        category = DonationCategory.DAILY_SEVA.wire,
        paymentStatus = PaymentStatus.UNVERIFIED_USER_REPORTED.wire,
        contributionDateKey = today,
      ),
      DonationRecord(
        id = "d_annual_unverified",
        amountInr = 365L,
        category = DonationCategory.ANNUAL.wire,
        paymentStatus = PaymentStatus.PENDING_VERIFICATION.wire,
        contributionDateKey = today,
      ),
    )

    assertEquals("d_pending", UpiPaymentHelper.findTodaysDailySevaStatus(records, today)?.id)
    assertFalse(UpiPaymentHelper.hasVerifiedContributionInCategory(records, DonationCategory.ANNUAL))

    val receiptBlocked = runCatching {
      UpiPaymentHelper.formatVerifiedReceiptText(records[1], MathaMainConfig(), null)
    }
    assertTrue(receiptBlocked.isFailure)

    val verifiedAnnual = records[2].copy(
      paymentStatus = PaymentStatus.VERIFIED.wire,
      verificationSource = "Bank statement UTR123",
      receiptNumber = "MV-RCP-20261208-ANN",
    )
    val updatedRecords = records + verifiedAnnual
    assertTrue(UpiPaymentHelper.hasVerifiedContributionInCategory(updatedRecords, DonationCategory.ANNUAL))

    val receipt = UpiPaymentHelper.formatVerifiedReceiptText(verifiedAnnual, MathaMainConfig(), null)
    assertTrue(receipt.contains("MV-RCP-20261208-ANN"))
    assertTrue(receipt.contains("Verified Amount: INR 365"))
    assertTrue(receipt.contains("80G status is not claimed"))

    val enquiryMap = MaterialDonationEnquiry(
      userId = "u1",
      donorDisplayName = "Devotee",
      requirementId = "mat_1",
      requirementNameKn = "ಅಕ್ಕಿ",
      requirementNameEn = "Rice",
      category = "Food supplies",
      quantityOffered = "25 kg",
      deliveryNotes = "Tomorrow",
      enquiryStatus = EnquiryStatus.CONFIRMED_RECEIVED.wire,
    ).toCreateMap()
    assertEquals(EnquiryStatus.SUBMITTED.wire, enquiryMap["enquiryStatus"])
  }

  @Test
  fun donation_receipt_is_optional_with_safe_defaults_and_independent_privacy_toggle() {
    val defaultRecord = DonationRecord(userId = "u1")
    assertFalse(defaultRecord.wantsReceipt)
    assertFalse(defaultRecord.hideDonorDetailsOnReceipt)

    // When wantsReceipt == false, receiptDonorName is stripped in toCreateMap()
    val noReceiptMap = DonationRecord(
      userId = "u1",
      donorDisplayName = "Ramesh",
      wantsReceipt = false,
      hideDonorDetailsOnReceipt = false,
      receiptDonorName = "Ramesh Rao",
    ).toCreateMap()
    assertEquals(false, noReceiptMap["wantsReceipt"])
    assertFalse(noReceiptMap.containsKey("receiptDonorName"))

    // When hideDonorDetailsOnReceipt == true, receiptDonorName is also stripped in toCreateMap()
    val anonReceiptMap = DonationRecord(
      userId = "u1",
      donorDisplayName = "Ramesh",
      wantsReceipt = true,
      hideDonorDetailsOnReceipt = true,
      receiptDonorName = "Ramesh Rao",
    ).toCreateMap()
    assertEquals(true, anonReceiptMap["wantsReceipt"])
    assertEquals(true, anonReceiptMap["hideDonorDetailsOnReceipt"])
    assertFalse(anonReceiptMap.containsKey("receiptDonorName"))

    // Unverified donations cannot build receipt model even when wantsReceipt == true
    val unverified = DonationRecord(
      id = "don_unv",
      userId = "u1",
      donorDisplayName = "Suresh",
      paymentStatus = PaymentStatus.PENDING_VERIFICATION.wire,
      wantsReceipt = true,
    )
    assertTrue(runCatching { UpiPaymentHelper.buildReceiptModel(unverified, MathaMainConfig(), null) }.isFailure)

    // Anonymous verified receipt must NEVER leak donorDisplayName or receiptDonorName
    val anonVerified = unverified.copy(
      paymentStatus = PaymentStatus.VERIFIED.wire,
      verificationSource = "Bank UTR 99123",
      receiptNumber = "MV-RCP-20261208-ANON",
      hideDonorDetailsOnReceipt = true,
      receiptDonorName = "Suresh Secret Name",
    )
    val modelEn = UpiPaymentHelper.buildReceiptModel(anonVerified, MathaMainConfig(), null, AppLanguage.ENGLISH)
    assertTrue(modelEn.isAnonymousDonor)
    assertEquals("Anonymous Donor", modelEn.donorLabel)

    val textEn = UpiPaymentHelper.formatVerifiedReceiptText(anonVerified, MathaMainConfig(), null, AppLanguage.ENGLISH)
    assertTrue(textEn.contains("Donor: Anonymous Donor"))
    assertFalse(textEn.contains("Suresh"))

    val modelKn = UpiPaymentHelper.buildReceiptModel(anonVerified, MathaMainConfig(), null, AppLanguage.KANNADA)
    assertEquals("ಅನಾಮಧೇಯ ದಾನಿ", modelKn.donorLabel)
  }

  @Test
  fun centralized_trust_settings_populate_receipt_and_preserve_honest_defaults() {
    val verified = DonationRecord(
      id = "don_trust",
      userId = "u1",
      donorDisplayName = "Kiran",
      amountInr = 101L,
      category = DonationCategory.ONE_TIME.wire,
      paymentStatus = PaymentStatus.VERIFIED.wire,
      contributionDateKey = "2026-12-08",
      verificationSource = "Bank UTR 5544",
      receiptNumber = "MV-RCP-20261208-TRS",
      wantsReceipt = true,
    )

    // Unconfigured default shows honest awaiting confirmation notice
    val defaultModel = UpiPaymentHelper.buildReceiptModel(verified, MathaMainConfig(), null, AppLanguage.ENGLISH)
    assertFalse(defaultModel.trustDetailsConfigured)
    assertTrue(defaultModel.trustDetailsNotice.contains("awaiting Matha Admin confirmation"))

    // Configured & published Trust settings appear directly in receipt header
    val trustConfig = MathaMainConfig(
      trustNameKn = "ಶ್ರೀ ಮೋಕ್ಷ ವೃಕ್ಷ ಟ್ರಸ್ಟ್",
      trustNameEn = "Shri Moksha Vriksha Charitable Trust",
      trustDescriptionEn = "Official Charitable Education & Dasoha Trust",
      trustAddressEn = "Shirshyad, Indi Taluka, Vijayapura",
      trustContactEn = "Office: 10 AM - 5 PM",
      trustReceiptNotesEn = "Verified receipt issued by Trust office.",
      trustDetailsPublished = true,
    )
    val configuredModel = UpiPaymentHelper.buildReceiptModel(verified, trustConfig, null, AppLanguage.ENGLISH)
    assertTrue(configuredModel.trustDetailsConfigured)
    assertEquals("Shri Moksha Vriksha Charitable Trust", configuredModel.trustName)
    assertEquals("Official Charitable Education & Dasoha Trust", configuredModel.trustDescription)
    assertEquals("Shirshyad, Indi Taluka, Vijayapura", configuredModel.trustAddress)
    assertEquals("Office: 10 AM - 5 PM", configuredModel.trustContact)
    assertTrue(configuredModel.receiptFooterNotes.contains("Verified receipt issued by Trust office."))
    assertTrue(configuredModel.receiptFooterNotes.contains("80G status is not claimed"))

    val receiptText = UpiPaymentHelper.formatVerifiedReceiptText(verified, trustConfig, null, AppLanguage.ENGLISH)
    assertTrue(receiptText.contains("Trust / Matha: Shri Moksha Vriksha Charitable Trust"))
    assertTrue(receiptText.contains("Donor: Kiran"))
  }
}

