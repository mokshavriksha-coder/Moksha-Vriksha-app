package com.example.payment

import com.example.model.AppLanguage
import com.example.model.DonationCategory
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class QrInspectionResult(
  val classification: String,
  val upiId: String?,
  val paymentLink: String?,
  val payeeName: String,
  val hasDirectUpiPaymentTarget: Boolean,
)

data class UpiIntentOutcome(
  val status: PaymentStatus,
  val gatewayTxnRef: String?,
  val statusToken: String?,
)

data class ReceiptDisplayData(
  val headerTitle: String,
  val trustName: String,
  val trustDescription: String,
  val trustAddress: String,
  val trustContact: String,
  val trustDetailsConfigured: Boolean,
  val trustDetailsNotice: String,
  val receiptNumber: String,
  val contributionDate: String,
  val contributionTypeLabel: String,
  val amountInr: Long,
  val donorLabel: String,
  val isAnonymousDonor: Boolean,
  val paymentMethodLabel: String,
  val paymentReference: String,
  val verificationSource: String,
  val charitableBeneficiary: String,
  val receiptFooterNotes: String,
)

object UpiPaymentHelper {
  private val upiVpaRegex = Regex("^[a-zA-Z0-9._\\-]{2,64}@[a-zA-Z0-9.\\-]{2,64}$")

  fun isValidUpiId(raw: String): Boolean = upiVpaRegex.matches(raw.trim())

  fun inspectQrConfig(qrConfig: DonationQrConfig?): QrInspectionResult {
    if (qrConfig == null) {
      return QrInspectionResult(
        classification = "static_qr",
        upiId = null,
        paymentLink = null,
        payeeName = "",
        hasDirectUpiPaymentTarget = false,
      )
    }
    val link = qrConfig.upiPaymentLink.trim().takeIf { it.startsWith("upi://pay", ignoreCase = true) }
    val parsedParams = link?.let { parseQueryString(it.substringAfter('?', "")) }.orEmpty()
    val candidateVpa = qrConfig.upiId.trim().takeIf { isValidUpiId(it) }
      ?: parsedParams["pa"]?.trim()?.takeIf { isValidUpiId(it) }
    val payee = qrConfig.beneficiaryName.trim()
      .ifBlank { parsedParams["pn"]?.trim().orEmpty() }
    val classification = when {
      qrConfig.qrClassification in setOf("upi_id", "payment_link", "static_qr", "dynamic_qr") ->
        qrConfig.qrClassification
      link != null -> "payment_link"
      candidateVpa != null -> "upi_id"
      else -> "static_qr"
    }
    return QrInspectionResult(
      classification = classification,
      upiId = candidateVpa,
      paymentLink = link,
      payeeName = payee,
      hasDirectUpiPaymentTarget = candidateVpa != null || link != null,
    )
  }

  /**
   * Builds a compliant NPCI `upi://pay?...` URI ONLY when the official QR config provides
   * a verified UPI ID (`pa`) or `upi://pay` link. Never fabricates missing payment details.
   * For DAILY_SEVA, amount is strictly locked to ₹1.
   */
  fun buildOfficialUpiPayUri(
    qrConfig: DonationQrConfig?,
    amountInr: Long,
    category: DonationCategory,
    transactionRef: String,
  ): String? {
    if (qrConfig == null || !qrConfig.qrActive || !qrConfig.accountConfirmed) return null
    val inspection = inspectQrConfig(qrConfig)
    val pa = inspection.upiId ?: return null
    val lockedAmount = if (category == DonationCategory.DAILY_SEVA) 1L else amountInr.coerceAtLeast(1L)
    val pn = inspection.payeeName.ifBlank { return null }
    val tn = when (category) {
      DonationCategory.DAILY_SEVA -> "Moksha Vriksha Daily Rs 1 Seva"
      DonationCategory.ONE_DAY_FOOD -> "Moksha Vriksha One Day Food Seva"
      DonationCategory.MONTHLY -> "Moksha Vriksha Monthly Voluntary Seva"
      DonationCategory.ANNUAL -> "Moksha Vriksha Annual Voluntary Seva"
      DonationCategory.ONE_TIME -> "Moksha Vriksha One Time Donation"
      DonationCategory.OTHER -> "Moksha Vriksha Charitable Seva"
      DonationCategory.MATERIAL -> "Moksha Vriksha Seva"
    }
    val params = linkedMapOf(
      "pa" to pa,
      "pn" to pn,
      "tr" to transactionRef,
      "tn" to tn,
      "am" to "$lockedAmount.00",
      "cu" to "INR",
    )
    return "upi://pay?" + params.entries.joinToString("&") { (k, v) ->
      "${encodeParam(k)}=${encodeParam(v)}"
    }
  }

  /**
   * Parses Android UPI Activity result extras strictly and honestly:
   * A client-side UPI intent `SUCCESS` callback is NEVER self-verified on the client —
   * it transitions to `UNVERIFIED_USER_REPORTED` awaiting backend/admin confirmation.
   */
  fun parseUpiActivityResult(
    isResultOk: Boolean,
    isCancelledResult: Boolean,
    responseExtra: String?,
    txnRefExtra: String?,
  ): UpiIntentOutcome {
    val parsed = parseQueryString(responseExtra.orEmpty())
    val statusToken = parsed["status"]?.trim()?.uppercase(Locale.US)
      ?: parsed["Status"]?.trim()?.uppercase(Locale.US)
    val extractedRef = parsed["txnref"]?.trim()?.takeIf { it.isNotBlank() }
      ?: parsed["approvalrefno"]?.trim()?.takeIf { it.isNotBlank() }
      ?: parsed["txnid"]?.trim()?.takeIf { it.isNotBlank() }
      ?: txnRefExtra?.trim()?.takeIf { it.isNotBlank() }

    val mappedStatus = when {
      statusToken == "SUCCESS" || statusToken == "SUBMITTED" -> PaymentStatus.UNVERIFIED_USER_REPORTED
      statusToken == "FAILURE" || statusToken == "FAILED" -> PaymentStatus.FAILED
      statusToken == "CANCELLED" || statusToken == "USER_CANCELLED" || statusToken == "ABORTED" -> PaymentStatus.CANCELLED
      isCancelledResult && responseExtra.isNullOrBlank() -> PaymentStatus.CANCELLED
      !isResultOk && responseExtra.isNullOrBlank() -> PaymentStatus.CANCELLED
      else -> PaymentStatus.PENDING_VERIFICATION
    }

    return UpiIntentOutcome(
      status = mappedStatus,
      gatewayTxnRef = extractedRef?.take(120),
      statusToken = statusToken,
    )
  }

  fun currentContributionDateKey(epochMs: Long = System.currentTimeMillis()): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date(epochMs))
  }

  fun generateTransactionRef(epochMs: Long = System.currentTimeMillis(), suffix: Int = (100..999).random()): String {
    return "MV$epochMs$suffix"
  }

  fun generateReceiptNumber(dateKey: String, donationId: String): String {
    val compactDate = dateKey.replace("-", "").ifBlank { currentContributionDateKey().replace("-", "") }
    val cleanSuffix = donationId.filter { it.isLetterOrDigit() }.takeLast(6).uppercase(Locale.US).ifBlank { "000001" }
    return "MV-RCP-$compactDate-$cleanSuffix"
  }

  fun findTodaysDailySevaStatus(
    donations: List<DonationRecord>,
    todayKey: String = currentContributionDateKey(),
  ): DonationRecord? {
    val todayDaily = donations.filter {
      it.category == DonationCategory.DAILY_SEVA.wire &&
        (it.contributionDateKey == todayKey ||
          (it.contributionDateKey.isBlank() && it.createdAt?.toDate()?.let { d ->
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d) == todayKey
          } == true))
    }
    if (todayDaily.isEmpty()) return null
    return todayDaily.firstOrNull { it.paymentStatus == PaymentStatus.VERIFIED.wire }
      ?: todayDaily.firstOrNull {
        it.paymentStatus == PaymentStatus.UNVERIFIED_USER_REPORTED.wire ||
          it.paymentStatus == PaymentStatus.PENDING_VERIFICATION.wire ||
          it.paymentStatus == PaymentStatus.INITIATED.wire
      }
      ?: todayDaily.firstOrNull()
  }

  fun hasVerifiedContributionInCategory(donations: List<DonationRecord>, category: DonationCategory): Boolean {
    return donations.any { it.category == category.wire && it.paymentStatus == PaymentStatus.VERIFIED.wire }
  }

  fun buildReceiptModel(
    record: DonationRecord,
    config: MathaMainConfig,
    qrConfig: DonationQrConfig?,
    language: AppLanguage = AppLanguage.ENGLISH,
  ): ReceiptDisplayData {
    require(record.paymentStatus == PaymentStatus.VERIFIED.wire) {
      "Receipts can only be generated for verified donations."
    }
    val isKn = language == AppLanguage.KANNADA
    val trustConfigured = config.trustDetailsPublished &&
      (config.trustNameKn.isNotBlank() || config.trustNameEn.isNotBlank())
    val trustName = if (trustConfigured) {
      if (isKn) config.trustNameKn.ifBlank { config.trustNameEn }
      else config.trustNameEn.ifBlank { config.trustNameKn }
    } else {
      if (isKn) config.mathaNameKn else config.mathaNameEn
    }
    val trustDescription = if (trustConfigured) {
      if (isKn) config.trustDescriptionKn.ifBlank { config.trustDescriptionEn }
      else config.trustDescriptionEn.ifBlank { config.trustDescriptionKn }
    } else {
      ""
    }
    val trustAddress = if (trustConfigured) {
      val addr = if (isKn) config.trustAddressKn.ifBlank { config.trustAddressEn }
      else config.trustAddressEn.ifBlank { config.trustAddressKn }
      addr.ifBlank { if (isKn) config.mathaLocationKn else config.mathaLocationEn }
    } else {
      if (isKn) config.mathaLocationKn else config.mathaLocationEn
    }
    val trustContact = if (trustConfigured) {
      val c = if (isKn) config.trustContactKn.ifBlank { config.trustContactEn }
      else config.trustContactEn.ifBlank { config.trustContactKn }
      c.ifBlank { config.contactPhone }
    } else {
      config.contactPhone
    }
    val trustNotice = if (trustConfigured) {
      ""
    } else if (isKn) {
      "ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ವಿವರಗಳು ಮಠದ ಆಡಳಿತ ಮಂಡಳಿಯ ದೃಢೀಕರಣಕ್ಕಾಗಿ ಕಾಯುತ್ತಿವೆ."
    } else {
      "Official Trust details awaiting Matha Admin confirmation."
    }

    val dateText = record.contributionDateKey.ifBlank {
      record.createdAt?.toDate()?.let { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(it) } ?: "-"
    }
    val receiptNo = record.receiptNumber?.takeIf { it.isNotBlank() }
      ?: generateReceiptNumber(dateText, record.id)
    val beneficiary = qrConfig?.beneficiaryName?.takeIf { it.isNotBlank() }
      ?: trustName
    val ref = record.upiTxnRef?.takeIf { it.isNotBlank() }
      ?: record.referenceNote?.takeIf { it.isNotBlank() }
      ?: record.transactionRef?.takeIf { it.isNotBlank() }
      ?: record.id

    val isAnonymous = record.hideDonorDetailsOnReceipt
    val donorLabel = if (isAnonymous) {
      if (isKn) "ಅನಾಮಧೇಯ ದಾನಿ" else "Anonymous Donor"
    } else {
      record.receiptDonorName?.takeIf { it.isNotBlank() }
        ?: record.donorDisplayName?.takeIf { it.isNotBlank() }
        ?: if (isKn) "ಭಕ್ತರು" else "Devotee"
    }

    val customNotes = if (trustConfigured) {
      if (isKn) config.trustReceiptNotesKn.ifBlank { config.trustReceiptNotesEn }
      else config.trustReceiptNotesEn.ifBlank { config.trustReceiptNotesKn }
    } else {
      ""
    }
    val defaultLegalNote = if (isKn) {
      "ಗಮನಿಸಿ: ಸ್ವಯಂಪ್ರೇರಿತ ದತ್ತಿ ಸೇವಾ ರಸೀದಿ. ಮಠದ ಟ್ರಸ್ಟ್‌ನಿಂದ ಪ್ರತ್ಯೇಕ ಲಿಖಿತ ದೃಢೀಕರಣವಿಲ್ಲದೆ ತೆರಿಗೆ / 80G ವಿನಾಯಿತಿ ಅನ್ವಯವಾಗುವುದಿಲ್ಲ."
    } else {
      "Notice: Voluntary charitable contribution acknowledgement. Tax exemption / 80G status is not claimed unless separately confirmed in writing by the Matha trust."
    }
    val combinedNotes = listOfNotNull(
      customNotes.takeIf { it.isNotBlank() },
      defaultLegalNote,
    ).joinToString("\n")

    val typeLabel = when (DonationCategory.fromWire(record.category)) {
      DonationCategory.DAILY_SEVA -> if (isKn) "ದೈನಂದಿನ ₹1 ಸೇವೆ" else "Daily ₹1 Seva"
      DonationCategory.ONE_DAY_FOOD -> if (isKn) "ಒಂದು ದಿನದ ಅನ್ನದಾಸೋಹ" else "One-Day Food Seva"
      DonationCategory.MONTHLY -> if (isKn) "ಮಾಸಿಕ ಸ್ವಯಂಪ್ರೇರಿತ ಸೇವೆ" else "Monthly Voluntary Seva"
      DonationCategory.ANNUAL -> if (isKn) "ವಾರ್ಷಿಕ ಸ್ವಯಂಪ್ರೇರಿತ ಸೇವೆ" else "Annual Voluntary Seva"
      DonationCategory.ONE_TIME -> if (isKn) "ಒಂದು ಬಾರಿಯ ದೇಣಿಗೆ" else "One-Time Donation"
      DonationCategory.OTHER -> if (isKn) "ಇತರೆ ದತ್ತಿ ಸೇವೆ" else "Charitable Seva"
      DonationCategory.MATERIAL -> if (isKn) "ಸಾಮಗ್ರಿ ಸೇವೆ" else "Material Seva"
    }

    val methodLabel = when (record.paymentMethod) {
      "upi_qr" -> if (isKn) "ನೇರ UPI QR ಸ್ಕ್ಯಾನ್" else "Direct UPI QR Scan"
      "upi_intent" -> if (isKn) "UPI ಪಾವತಿ ಆ್ಯಪ್" else "UPI App Transfer"
      else -> record.paymentMethod
    }

    return ReceiptDisplayData(
      headerTitle = if (isKn) "ಮೋಕ್ಷ ವೃಕ್ಷ — ಅಧಿಕೃತ ದತ್ತಿ ಸೇವಾ ರಸೀದಿ" else "MOKSHA VRIKSHA — OFFICIAL CHARITABLE RECEIPT",
      trustName = trustName,
      trustDescription = trustDescription,
      trustAddress = trustAddress,
      trustContact = trustContact,
      trustDetailsConfigured = trustConfigured,
      trustDetailsNotice = trustNotice,
      receiptNumber = receiptNo,
      contributionDate = dateText,
      contributionTypeLabel = typeLabel,
      amountInr = record.amountInr,
      donorLabel = donorLabel,
      isAnonymousDonor = isAnonymous,
      paymentMethodLabel = methodLabel,
      paymentReference = ref,
      verificationSource = record.verificationSource ?: (if (isKn) "ಮಠದ ಆಡಳಿತದಿಂದ ದೃಢೀಕರಿಸಲಾಗಿದೆ" else "Confirmed by Matha Admin"),
      charitableBeneficiary = beneficiary,
      receiptFooterNotes = combinedNotes,
    )
  }

  fun formatVerifiedReceiptText(
    record: DonationRecord,
    config: MathaMainConfig,
    qrConfig: DonationQrConfig?,
    language: AppLanguage = AppLanguage.ENGLISH,
  ): String {
    val model = buildReceiptModel(record, config, qrConfig, language)
    return buildString {
      appendLine(model.headerTitle)
      appendLine("==================================================")
      appendLine("Trust / Matha: ${model.trustName}")
      if (model.trustDescription.isNotBlank()) {
        appendLine(model.trustDescription)
      }
      if (model.trustAddress.isNotBlank()) {
        appendLine("Address: ${model.trustAddress}")
      }
      if (model.trustContact.isNotBlank()) {
        appendLine("Contact: ${model.trustContact}")
      }
      if (!model.trustDetailsConfigured && model.trustDetailsNotice.isNotBlank()) {
        appendLine("Trust Status: ${model.trustDetailsNotice}")
      }
      appendLine("Charitable Beneficiary: ${model.charitableBeneficiary}")
      appendLine("Receipt No: ${model.receiptNumber}")
      appendLine("Contribution Date: ${model.contributionDate}")
      appendLine("Contribution Type: ${model.contributionTypeLabel} (${record.category})")
      appendLine("Verified Amount: INR ${model.amountInr}")
      appendLine("Donor: ${model.donorLabel}")
      appendLine("Payment Method: ${model.paymentMethodLabel}")
      appendLine("Payment Reference: ${model.paymentReference}")
      appendLine("Verification Basis: ${model.verificationSource}")
      appendLine("Status: VERIFIED")
      appendLine("--------------------------------------------------")
      appendLine(model.receiptFooterNotes)
    }
  }

  private fun parseQueryString(query: String): Map<String, String> {
    if (query.isBlank()) return emptyMap()
    return query.split('&')
      .mapNotNull { pair ->
        val idx = pair.indexOf('=')
        if (idx <= 0) return@mapNotNull null
        val key = pair.substring(0, idx).trim().lowercase(Locale.US)
        val rawVal = pair.substring(idx + 1).trim()
        val decoded = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
        key to decoded
      }
      .toMap()
  }

  private fun encodeParam(value: String): String =
    runCatching { URLEncoder.encode(value, "UTF-8").replace("+", "%20") }.getOrDefault(value)
}
