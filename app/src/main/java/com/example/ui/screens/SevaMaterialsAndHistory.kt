package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.DonationCategory
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.EnquiryStatus
import com.example.model.MaterialDonationEnquiry
import com.example.model.MaterialRequirement
import com.example.model.MathaConstants
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.model.PublicContributor
import com.example.model.UserProfile
import com.example.payment.UpiPaymentHelper
import com.example.ui.components.DevotionalCard
import com.example.ui.components.PaymentStatusChip
import com.example.ui.strings.AppStringsProvider
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun SevaMaterialDonationsCard(
  language: AppLanguage,
  materialsState: UiState<List<MaterialRequirement>>,
  userMaterialEnquiries: List<MaterialDonationEnquiry>,
  onSubmitMaterialEnquiry: (MaterialRequirement, String, String, (Boolean, String?) -> Unit) -> Unit,
  onCancelMaterialEnquiry: (String) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  var selectedCategory by remember { mutableStateOf("ALL") }
  var offerTarget by remember { mutableStateOf<MaterialRequirement?>(null) }
  var qtyOfferedInput by remember { mutableStateOf("") }
  var deliveryNotesInput by remember { mutableStateOf("") }

  offerTarget?.let { req ->
    AlertDialog(
      onDismissRequest = { offerTarget = null },
      title = {
        Text(
          text = "${strings.offerMaterialTitle}: ${if (language == AppLanguage.KANNADA) req.nameKn else req.nameEn}",
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = qtyOfferedInput,
            onValueChange = { qtyOfferedInput = it },
            label = { Text(strings.quantityOfferedLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = deliveryNotesInput,
            onValueChange = { deliveryNotesInput = it },
            label = { Text(strings.deliveryNotesLabel) },
            modifier = Modifier.fillMaxWidth(),
          )
          Text(
            text = strings.receiptPendingBlockedNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSubmitMaterialEnquiry(req, qtyOfferedInput, deliveryNotesInput) { ok, err ->
              if (ok) {
                qtyOfferedInput = ""
                deliveryNotesInput = ""
                offerTarget = null
                onShowToast(strings.materialEnquirySubmittedToast)
              } else {
                onShowToast(err ?: "Failed to submit enquiry")
              }
            }
          },
          enabled = qtyOfferedInput.trim().isNotEmpty(),
          modifier = Modifier.testTag("submit_material_enquiry_btn"),
        ) {
          Text(strings.submitMaterialEnquiryBtn)
        }
      },
      dismissButton = {
        TextButton(onClick = { offerTarget = null }) { Text(strings.cancel) }
      },
    )
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    DevotionalCard {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(strings.materialDonationsTitle, style = MaterialTheme.typography.titleLarge)
      }
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = selectedCategory == "ALL",
          onClick = { selectedCategory = "ALL" },
          label = { Text(strings.allCategoriesLabel) },
        )
        MathaConstants.MATERIAL_CATEGORIES.forEach { (enLabel, knLabel) ->
          FilterChip(
            selected = selectedCategory == enLabel,
            onClick = { selectedCategory = enLabel },
            label = { Text(if (language == AppLanguage.KANNADA) knLabel else enLabel) },
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))

      when (materialsState) {
        is UiState.Loading -> Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
        is UiState.Error -> Text(
          text = materialsState.message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.error,
        )
        is UiState.Success -> {
          val filtered = if (selectedCategory == "ALL") {
            materialsState.data
          } else {
            materialsState.data.filter { it.category.equals(selectedCategory, ignoreCase = true) }
          }
          if (filtered.isEmpty()) {
            Text(
              text = strings.noMaterialsYet,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            filtered.forEachIndexed { i, item ->
              if (i > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (language == AppLanguage.KANNADA) item.nameKn else item.nameEn,
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.weight(1f),
                )
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = MaterialTheme.shapes.small,
                ) {
                  Text(
                    text = item.requirementStatus.replace("_", " ").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
              Text(
                text = item.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = if (language == AppLanguage.KANNADA) item.descriptionKn else item.descriptionEn,
                style = MaterialTheme.typography.bodyMedium,
              )
              if (!item.quantityRequired.isNullOrBlank()) {
                Text(
                  text = "Required: ${item.quantityRequired}" +
                    (if (!item.quantityReceived.isNullOrBlank()) " • Received: ${item.quantityReceived}" else ""),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              val delivery = if (language == AppLanguage.KANNADA) item.deliveryInstructionsKn else item.deliveryInstructionsEn
              if (!delivery.isNullOrBlank()) {
                Text(text = delivery, style = MaterialTheme.typography.bodySmall)
              }
              if (!item.contactInfo.isNullOrBlank()) {
                Text(
                  text = item.contactInfo,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              FilledTonalButton(
                onClick = { offerTarget = item },
                modifier = Modifier
                  .fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("offer_material_btn_${item.id}"),
              ) {
                Text(strings.pledgeMaterialBtn)
              }
            }
          }
        }
      }
    }

    if (userMaterialEnquiries.isNotEmpty()) {
      DevotionalCard {
        Text(strings.myMaterialEnquiriesHeading, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        userMaterialEnquiries.forEachIndexed { idx, enq ->
          if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
          val statusEnum = EnquiryStatus.fromWire(enq.enquiryStatus)
          val statusLabel = when (statusEnum) {
            EnquiryStatus.SUBMITTED -> strings.enquiryStatusSubmitted
            EnquiryStatus.CONFIRMED_RECEIVED -> strings.enquiryStatusConfirmed
            EnquiryStatus.CANCELLED -> strings.enquiryStatusCancelled
          }
          Text(
            text = if (language == AppLanguage.KANNADA) enq.requirementNameKn else enq.requirementNameEn,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Text(text = "${enq.quantityOffered} • $statusLabel", style = MaterialTheme.typography.bodySmall)
          if (enq.deliveryNotes.isNotBlank()) {
            Text(text = enq.deliveryNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          if (!enq.verificationSource.isNullOrBlank()) {
            Text(
              text = "${strings.verificationSourceLabel}: ${enq.verificationSource}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (statusEnum == EnquiryStatus.SUBMITTED) {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
              onClick = { onCancelMaterialEnquiry(enq.id) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text(strings.cancel)
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun SevaDonationHistoryCard(
  language: AppLanguage,
  config: MathaMainConfig,
  qrConfig: DonationQrConfig?,
  userDonations: List<DonationRecord>,
  userMaterialEnquiries: List<MaterialDonationEnquiry>,
  onResumeAttempt: (DonationRecord) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  var filterType by remember { mutableStateOf("all") }
  var receiptRecord by remember { mutableStateOf<DonationRecord?>(null) }

  receiptRecord?.let { rec ->
    if (PaymentStatus.fromWire(rec.paymentStatus) == PaymentStatus.VERIFIED && rec.wantsReceipt) {
      VerifiedReceiptDialog(
        language = language,
        record = rec,
        config = config,
        qrConfig = qrConfig,
        onDismiss = { receiptRecord = null },
      )
    }
  }

  val filterOptions = listOf(
    "all" to strings.allFilterLabel,
    DonationCategory.DAILY_SEVA.wire to "₹1",
    DonationCategory.MONTHLY.wire to (if (language == AppLanguage.KANNADA) "ಮಾಸಿಕ" else "Monthly"),
    DonationCategory.ANNUAL.wire to (if (language == AppLanguage.KANNADA) "ವಾರ್ಷಿಕ" else "Annual"),
    DonationCategory.ONE_TIME.wire to (if (language == AppLanguage.KANNADA) "ಒಂದು ಬಾರಿ" else "One-Time"),
    DonationCategory.MATERIAL.wire to (if (language == AppLanguage.KANNADA) "ಸಾಮಗ್ರಿ" else "Material"),
  )

  DevotionalCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Spacer(modifier = Modifier.width(8.dp))
      Text(strings.donationHistoryTitle, style = MaterialTheme.typography.titleLarge)
    }
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      filterOptions.forEach { (key, label) ->
        FilterChip(
          selected = filterType == key,
          onClick = { filterType = key },
          label = { Text(label) },
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))

    val filteredDonations = when (filterType) {
      "all" -> userDonations
      DonationCategory.MATERIAL.wire -> emptyList()
      DonationCategory.ONE_TIME.wire -> userDonations.filter {
        it.category == DonationCategory.ONE_TIME.wire ||
          it.category == DonationCategory.ONE_DAY_FOOD.wire ||
          it.category == DonationCategory.OTHER.wire
      }
      else -> userDonations.filter { it.category == filterType }
    }
    val showMaterials = filterType == "all" || filterType == DonationCategory.MATERIAL.wire

    if (filteredDonations.isEmpty() && (!showMaterials || userMaterialEnquiries.isEmpty())) {
      Text(
        text = strings.noDonationHistory,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
      filteredDonations.forEachIndexed { idx, record ->
        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        val statusEnum = PaymentStatus.fromWire(record.paymentStatus)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "₹${record.amountInr} • ${record.category.replace("_", " ").uppercase(Locale.US)}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            val dateStr = record.contributionDateKey.ifBlank {
              record.createdAt?.toDate()?.let { fmt.format(it) } ?: "Local / Pending sync"
            }
            Text(
              text = "$dateStr • ${record.paymentMethod}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!record.transactionRef.isNullOrBlank()) {
              Text(text = "TXN: ${record.transactionRef}", style = MaterialTheme.typography.labelSmall)
            }
            if (!record.upiTxnRef.isNullOrBlank()) {
              Text(text = "UPI UTR: ${record.upiTxnRef}", style = MaterialTheme.typography.labelSmall)
            }
            if (!record.referenceNote.isNullOrBlank()) {
              Text(text = "Ref: ${record.referenceNote}", style = MaterialTheme.typography.bodySmall)
            }
            if (!record.verificationSource.isNullOrBlank()) {
              Text(
                text = "${strings.verificationSourceLabel}: ${record.verificationSource}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          PaymentStatusChip(status = statusEnum, language = language)
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (statusEnum == PaymentStatus.VERIFIED) {
          if (record.wantsReceipt) {
            FilledTonalButton(
              onClick = { receiptRecord = record },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("view_receipt_btn_${record.id}"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.viewReceiptBtn)
            }
          } else {
            Text(
              text = strings.receiptNoRequestedBadge,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else if (statusEnum == PaymentStatus.INITIATED) {
          OutlinedButton(
            onClick = { onResumeAttempt(record) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.viewPendingEntryBtn)
          }
        }
      }

      if (showMaterials && userMaterialEnquiries.isNotEmpty()) {
        if (filteredDonations.isNotEmpty()) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
        Text(strings.myMaterialEnquiriesHeading, style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        userMaterialEnquiries.forEachIndexed { idx, enq ->
          if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
          val st = EnquiryStatus.fromWire(enq.enquiryStatus)
          val stText = when (st) {
            EnquiryStatus.SUBMITTED -> strings.enquiryStatusSubmitted
            EnquiryStatus.CONFIRMED_RECEIVED -> strings.enquiryStatusConfirmed
            EnquiryStatus.CANCELLED -> strings.enquiryStatusCancelled
          }
          Text(
            text = "${if (language == AppLanguage.KANNADA) enq.requirementNameKn else enq.requirementNameEn} (${enq.quantityOffered})",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(text = stText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
      }
    }
  }
}

@Composable
internal fun ContributorRecognitionCard(
  language: AppLanguage,
  userProfile: UserProfile?,
  userDonations: List<DonationRecord>,
  publicContributors: List<PublicContributor>,
  onSave: (String, Boolean) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val hasVerifiedAnnual = remember(userDonations) {
    UpiPaymentHelper.hasVerifiedContributionInCategory(userDonations, DonationCategory.ANNUAL)
  }
  var selectedRole by remember(userProfile?.contributorType) {
    mutableStateOf(userProfile?.contributorType ?: "none")
  }
  var publicOptIn by remember(userProfile?.publicRecognition) {
    mutableStateOf(userProfile?.publicRecognition ?: false)
  }

  DevotionalCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
      Spacer(modifier = Modifier.width(8.dp))
      Text(strings.contributorSectionTitle, style = MaterialTheme.typography.titleLarge)
    }
    if (hasVerifiedAnnual) {
      Spacer(modifier = Modifier.height(6.dp))
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Filled.Verified,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.annualContributorVerifiedBadge,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = strings.recognitionPrivateDefaultNote,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(10.dp))

    val roles = listOf(
      "monthly" to (if (language == AppLanguage.KANNADA) "ಮಾಸಿಕ ಸೇವೆ" else "Monthly"),
      "annual" to (if (language == AppLanguage.KANNADA) "ವಾರ್ಷಿಕ ಸೇವೆ" else "Annual"),
      "material" to (if (language == AppLanguage.KANNADA) "ಸಾಮಗ್ರಿ ಸೇವೆ" else "Material"),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      roles.forEach { (key, label) ->
        val selected = selectedRole == key
        if (selected) {
          Button(
            onClick = { selectedRole = key },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) { Text(label, maxLines = 1) }
        } else {
          OutlinedButton(
            onClick = { selectedRole = key },
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) { Text(label, maxLines = 1) }
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = strings.publicRecognitionToggle,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.weight(1f),
      )
      Switch(
        checked = publicOptIn,
        onCheckedChange = { publicOptIn = it },
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    FilledTonalButton(
      onClick = { onSave(selectedRole, publicOptIn) },
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize(),
    ) {
      Text(strings.save)
    }

    if (publicContributors.isNotEmpty()) {
      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider()
      Spacer(modifier = Modifier.height(8.dp))
      Text(strings.publicContributorsHeading, style = MaterialTheme.typography.titleSmall)
      Spacer(modifier = Modifier.height(6.dp))
      publicContributors.take(15).forEach { c ->
        Text(
          text = "• ${c.displayName} (${c.contributorType})",
          style = MaterialTheme.typography.bodySmall,
        )
      }
    }
  }
}
