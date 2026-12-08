package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AdminAuditLog
import com.example.model.AdminUser
import com.example.model.AppLanguage
import com.example.model.DonationCategory
import com.example.model.DonationRecord
import com.example.model.EnquiryStatus
import com.example.model.HostelUpdate
import com.example.model.MaterialDonationEnquiry
import com.example.model.MaterialRequirement
import com.example.model.MathaConstants
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.model.RequirementStatus
import com.example.payment.UpiPaymentHelper
import com.example.ui.components.DevotionalCard
import com.example.ui.components.PaymentStatusChip
import com.example.ui.strings.AppStringsProvider
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeBackground
import com.example.viewmodel.MainViewModel

@Composable
internal fun AdminHostelInfoSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  config: MathaMainConfig,
) {
  var titleKn by remember(config) { mutableStateOf(config.hostelTitleKn) }
  var titleEn by remember(config) { mutableStateOf(config.hostelTitleEn) }
  var statusKn by remember(config) { mutableStateOf(config.hostelStatusKn) }
  var statusEn by remember(config) { mutableStateOf(config.hostelStatusEn) }
  var capacityKn by remember(config) { mutableStateOf(config.hostelCapacityTextKn) }
  var capacityEn by remember(config) { mutableStateOf(config.hostelCapacityTextEn) }
  var facilitiesKn by remember(config) { mutableStateOf(config.hostelFacilitiesKn) }
  var facilitiesEn by remember(config) { mutableStateOf(config.hostelFacilitiesEn) }
  var milestonesKn by remember(config) { mutableStateOf(config.hostelMilestonesKn) }
  var milestonesEn by remember(config) { mutableStateOf(config.hostelMilestonesEn) }

  DevotionalCard {
    Text(
      text = if (language == AppLanguage.KANNADA) "ವಿದ್ಯಾರ್ಥಿ ನಿಲಯದ ಮಾಹಿತಿ ನಿರ್ವಹಣೆ" else "Student Hostel Information",
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Hostel status defaults to construction stage and should only be changed by authorized staff.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = titleKn, onValueChange = { titleKn = it }, label = { Text("ಶೀರ್ಷಿಕೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Hostel Title (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = statusKn, onValueChange = { statusKn = it }, label = { Text("ಕಾಮಗಾರಿ ಸ್ಥಿತಿ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = statusEn, onValueChange = { statusEn = it }, label = { Text("Construction Status (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = capacityKn, onValueChange = { capacityKn = it }, label = { Text("ಸಾಮರ್ಥ್ಯ ವಿವರ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = capacityEn, onValueChange = { capacityEn = it }, label = { Text("Planned Capacity (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = facilitiesKn, onValueChange = { facilitiesKn = it }, label = { Text("ಸೌಲಭ್ಯಗಳು, ಊಟ ಮತ್ತು ಶಿಕ್ಷಣ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = facilitiesEn, onValueChange = { facilitiesEn = it }, label = { Text("Facilities, Food & Education (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = milestonesKn, onValueChange = { milestonesKn = it }, label = { Text("ಪ್ರಗತಿ ಸಾರಾಂಶ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = milestonesEn, onValueChange = { milestonesEn = it }, label = { Text("Milestones Summary (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(10.dp))
    Button(
      onClick = {
        val updated = config.copy(
          hostelTitleKn = titleKn,
          hostelTitleEn = titleEn,
          hostelStatusKn = statusKn,
          hostelStatusEn = statusEn,
          hostelCapacityTextKn = capacityKn,
          hostelCapacityTextEn = capacityEn,
          hostelFacilitiesKn = facilitiesKn,
          hostelFacilitiesEn = facilitiesEn,
          hostelMilestonesKn = milestonesKn,
          hostelMilestonesEn = milestonesEn,
        )
        viewModel.adminSaveMathaConfig(updated) { ok, err ->
          viewModel.showToast(if (ok) "Hostel information updated" else (err ?: "Save failed"))
        }
      },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text(if (language == AppLanguage.KANNADA) "ನಿಲಯ ಮಾಹಿತಿ ಉಳಿಸಿ" else "Save Hostel Info")
    }
  }
}

@Composable
internal fun AdminHostelUpdatesSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  hostelUpdates: List<HostelUpdate>,
) {
  var editingId by remember { mutableStateOf("") }
  var titleKn by remember { mutableStateOf("") }
  var titleEn by remember { mutableStateOf("") }
  var descKn by remember { mutableStateOf("") }
  var descEn by remember { mutableStateOf("") }
  var dateText by remember { mutableStateOf("") }
  var existingBase64 by remember { mutableStateOf<String?>(null) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var published by remember { mutableStateOf(false) } // Draft default!
  var deleteTarget by remember { mutableStateOf<HostelUpdate?>(null) }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) pickedUri = uri
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete Hostel Update?") },
      text = { Text("${target.titleKn} / ${target.titleEn}") },
      confirmButton = {
        Button(onClick = {
          viewModel.adminDeleteHostelUpdate(target.id)
          deleteTarget = null
        }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }

  DevotionalCard {
    Text(
      text = if (editingId.isNotBlank()) "Edit Hostel Construction Update" else if (language == AppLanguage.KANNADA) "ನಿಲಯದ ಕಟ್ಟಡ ಪ್ರಗತಿ ಪ್ರಕಟಿಸಿ" else "Hostel Construction Updates",
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = titleKn, onValueChange = { titleKn = it }, label = { Text("ಶೀರ್ಷಿಕೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descKn, onValueChange = { descKn = it }, label = { Text("ವಿವರ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Date") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text(if (pickedUri != null || !existingBase64.isNullOrBlank()) "Replace Construction Photo" else "Pick Construction Photo (Optional)")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text(if (published) "Publish to Devotees" else "Save as Draft")
      Switch(checked = published, onCheckedChange = { published = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    Button(
      onClick = {
        val upd = HostelUpdate(
          id = editingId,
          titleKn = titleKn.ifBlank { titleEn },
          titleEn = titleEn.ifBlank { titleKn },
          descriptionKn = descKn,
          descriptionEn = descEn,
          dateText = dateText.ifBlank { "Update" },
          imageBase64 = existingBase64,
          published = published,
        )
        viewModel.adminSaveHostelUpdate(upd, pickedUri) { ok, err ->
          if (ok) {
            editingId = ""; titleKn = ""; titleEn = ""; descKn = ""; descEn = ""; dateText = ""
            existingBase64 = null; pickedUri = null; published = false
          }
          viewModel.showToast(if (ok) "Hostel update saved" else (err ?: "Failed"))
        }
      },
      enabled = titleKn.isNotBlank() || titleEn.isNotBlank(),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text(if (published) "Save & Publish Update" else "Save Draft")
    }

    if (hostelUpdates.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider()
      hostelUpdates.forEach { u ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${u.titleKn} / ${u.titleEn}", style = MaterialTheme.typography.titleSmall)
            Text("${u.dateText} • ${if (u.published) "Published" else "Draft"}", style = MaterialTheme.typography.bodySmall)
          }
          IconButton(onClick = {
            editingId = u.id; titleKn = u.titleKn; titleEn = u.titleEn
            descKn = u.descriptionKn; descEn = u.descriptionEn
            dateText = u.dateText; existingBase64 = u.imageBase64
            pickedUri = null; published = u.published
          }) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Hostel Update")
          }
          IconButton(onClick = { deleteTarget = u }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Hostel Update")
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminMaterialsSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  materials: List<MaterialRequirement>,
) {
  var editingId by remember { mutableStateOf("") }
  var nameKn by remember { mutableStateOf("") }
  var nameEn by remember { mutableStateOf("") }
  var descKn by remember { mutableStateOf("") }
  var descEn by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(MathaConstants.MATERIAL_CATEGORIES.first().first) }
  var reqStatus by remember { mutableStateOf(RequirementStatus.NEEDED.wire) }
  var qtyRequired by remember { mutableStateOf("") }
  var qtyReceived by remember { mutableStateOf("") }
  var deliveryKn by remember { mutableStateOf("") }
  var deliveryEn by remember { mutableStateOf("") }
  var contactInfo by remember { mutableStateOf("") }
  var active by remember { mutableStateOf(true) }
  var deleteTarget by remember { mutableStateOf<MaterialRequirement?>(null) }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete Material Requirement?") },
      text = { Text("${target.nameKn} / ${target.nameEn}") },
      confirmButton = {
        Button(onClick = {
          viewModel.adminDeleteMaterial(target.id)
          deleteTarget = null
        }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }

  DevotionalCard {
    Text(
      text = if (editingId.isNotBlank()) "Edit Material Requirement" else if (language == AppLanguage.KANNADA) "ಸಾಮಗ್ರಿ ಅಗತ್ಯಗಳನ್ನು ನಿರ್ವಹಿಸಿ" else "Manage Material Requirements",
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      MathaConstants.MATERIAL_CATEGORIES.forEach { (enLabel, knLabel) ->
        FilterChip(
          selected = category == enLabel,
          onClick = { category = enLabel },
          label = { Text(if (language == AppLanguage.KANNADA) knLabel else enLabel) },
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = nameKn, onValueChange = { nameKn = it }, label = { Text("ಸಾಮಗ್ರಿ ಹೆಸರು (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Item Name (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descKn, onValueChange = { descKn = it }, label = { Text("ವಿವರ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = qtyRequired, onValueChange = { qtyRequired = it }, label = { Text("Qty Needed") }, modifier = Modifier.weight(1f))
      OutlinedTextField(value = qtyReceived, onValueChange = { qtyReceived = it }, label = { Text("Qty Received") }, modifier = Modifier.weight(1f))
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      RequirementStatus.entries.forEach { st ->
        FilterChip(
          selected = reqStatus == st.wire,
          onClick = {
            reqStatus = st.wire
            if (st == RequirementStatus.INACTIVE) active = false
          },
          label = { Text(st.wire.replace("_", " ")) },
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = deliveryKn, onValueChange = { deliveryKn = it }, label = { Text("ತಲುಪಿಸುವ ಸೂಚನೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = deliveryEn, onValueChange = { deliveryEn = it }, label = { Text("Delivery Instructions (En)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = contactInfo, onValueChange = { contactInfo = it }, label = { Text("Contact Info") }, modifier = Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text(if (active) "Active (Visible to Devotees)" else "Inactive (Hidden from Devotees)")
      Switch(checked = active, onCheckedChange = { active = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    Button(
      onClick = {
        val mat = MaterialRequirement(
          id = editingId,
          nameKn = nameKn.ifBlank { nameEn },
          nameEn = nameEn.ifBlank { nameKn },
          descriptionKn = descKn,
          descriptionEn = descEn,
          category = category.ifBlank { "General" },
          quantityRequired = qtyRequired.ifBlank { null },
          quantityReceived = qtyReceived.ifBlank { null },
          requirementStatus = reqStatus,
          deliveryInstructionsKn = deliveryKn.ifBlank { null },
          deliveryInstructionsEn = deliveryEn.ifBlank { null },
          contactInfo = contactInfo.ifBlank { null },
          active = active,
        )
        viewModel.adminSaveMaterial(mat) { ok, err ->
          if (ok) {
            editingId = ""; nameKn = ""; nameEn = ""; descKn = ""; descEn = ""; qtyRequired = ""; qtyReceived = ""
            deliveryKn = ""; deliveryEn = ""; contactInfo = ""; reqStatus = RequirementStatus.NEEDED.wire; active = true
          }
          viewModel.showToast(if (ok) "Material saved" else (err ?: "Failed"))
        }
      },
      enabled = nameKn.isNotBlank() || nameEn.isNotBlank(),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text(if (language == AppLanguage.KANNADA) "ಸಾಮಗ್ರಿ ಉಳಿಸಿ" else "Save Material Requirement")
    }

    if (materials.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider()
      materials.forEach { m ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${m.nameKn} / ${m.nameEn}", style = MaterialTheme.typography.titleSmall)
            Text("${m.category} • ${m.requirementStatus} • active=${m.active}", style = MaterialTheme.typography.bodySmall)
          }
          IconButton(onClick = {
            editingId = m.id; nameKn = m.nameKn; nameEn = m.nameEn; descKn = m.descriptionKn; descEn = m.descriptionEn
            category = m.category; reqStatus = m.requirementStatus
            qtyRequired = m.quantityRequired ?: ""; qtyReceived = m.quantityReceived ?: ""
            deliveryKn = m.deliveryInstructionsKn ?: ""; deliveryEn = m.deliveryInstructionsEn ?: ""
            contactInfo = m.contactInfo ?: ""; active = m.active
          }) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Material")
          }
          IconButton(onClick = { deleteTarget = m }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Material")
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminDonationsSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  allDonations: List<DonationRecord>,
  materialEnquiries: List<MaterialDonationEnquiry> = emptyList(),
) {
  val context = LocalContext.current
  var typeFilter by remember { mutableStateOf("all") }
  var statusFilter by remember { mutableStateOf("all") }
  var dateFilter by remember { mutableStateOf("") }
  val todayKey = remember { UpiPaymentHelper.currentContributionDateKey() }

  val filteredDonations = remember(allDonations, typeFilter, statusFilter, dateFilter) {
    allDonations.filter { rec ->
      val typeOk = typeFilter == "all" || rec.category == typeFilter
      val statusOk = statusFilter == "all" || rec.paymentStatus == statusFilter
      val dateOk = dateFilter.isBlank() || rec.contributionDateKey.contains(dateFilter.trim(), ignoreCase = true)
      typeOk && statusOk && dateOk
    }
  }

  val verifiedRecords = remember(filteredDonations) {
    filteredDonations.filter { it.paymentStatus == PaymentStatus.VERIFIED.wire }
  }
  val verifiedTotalInr = remember(verifiedRecords) { verifiedRecords.sumOf { it.amountInr } }
  val pendingCount = remember(filteredDonations) {
    filteredDonations.count {
      it.paymentStatus == PaymentStatus.PENDING_VERIFICATION.wire ||
        it.paymentStatus == PaymentStatus.UNVERIFIED_USER_REPORTED.wire ||
        it.paymentStatus == PaymentStatus.INITIATED.wire
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    DevotionalCard {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (language == AppLanguage.KANNADA) "ದೇಣಿಗೆ ದಾಖಲೆ ಮತ್ತು ಪರಿಶೀಲನೆ" else "Donation Verification & Export",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.weight(1f),
        )
        FilledTonalButton(
          onClick = {
            val csv = viewModel.buildDonationCsvReport(filteredDonations)
            val share = Intent(Intent.ACTION_SEND).apply {
              type = "text/csv"
              putExtra(Intent.EXTRA_SUBJECT, "Moksha Vriksha Donations Report")
              putExtra(Intent.EXTRA_TEXT, csv)
            }
            context.startActivity(Intent.createChooser(share, "Export CSV"))
          },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("CSV (${filteredDonations.size})")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))

      // Real totals (verified only, never fabricated)
      androidx.compose.material3.Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Verified Total: ₹$verifiedTotalInr (${verifiedRecords.size} verified records)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Pending / Initiated Review: $pendingCount • Total Shown: ${filteredDonations.size}",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text("Filter by Contribution Type", style = MaterialTheme.typography.labelMedium)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(selected = typeFilter == "all", onClick = { typeFilter = "all" }, label = { Text("All") })
        DonationCategory.entries.filter { it != DonationCategory.MATERIAL }.forEach { cat ->
          FilterChip(
            selected = typeFilter == cat.wire,
            onClick = { typeFilter = cat.wire },
            label = { Text(cat.wire.replace("_", " ")) },
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Text("Filter by Payment Status", style = MaterialTheme.typography.labelMedium)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(selected = statusFilter == "all", onClick = { statusFilter = "all" }, label = { Text("All") })
        PaymentStatus.entries.forEach { st ->
          FilterChip(
            selected = statusFilter == st.wire,
            onClick = { statusFilter = st.wire },
            label = { Text(st.wire.replace("_", " ")) },
          )
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = dateFilter,
          onValueChange = { dateFilter = it },
          label = { Text("Filter Date (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = dateFilter == todayKey,
          onClick = { dateFilter = if (dateFilter == todayKey) "" else todayKey },
          label = { Text("Today") },
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = if (language == AppLanguage.KANNADA) {
          "ಬ್ಯಾಂಕ್ ಅಥವಾ UPI ಪರಿಶೀಲನಾ ಆಧಾರವನ್ನು ನಮೂದಿಸದೆ ಪಾವತಿಯನ್ನು ದೃಢೀಕರಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ."
        } else {
          "A verification source (bank statement/UTR match) is strictly required to mark any payment as verified."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(10.dp))

      if (filteredDonations.isEmpty()) {
        Text("No matching donation records.", style = MaterialTheme.typography.bodyMedium)
      } else {
        filteredDonations.forEachIndexed { idx, record ->
          if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
          var sourceInput by remember(record.id) { mutableStateOf(record.verificationSource ?: "") }
          val suggestedReceipt = remember(record.id, record.contributionDateKey, record.receiptNumber) {
            record.receiptNumber?.takeIf { it.isNotBlank() }
              ?: UpiPaymentHelper.generateReceiptNumber(record.contributionDateKey, record.id)
          }
          var receiptInput by remember(record.id) { mutableStateOf(suggestedReceipt) }
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "₹${record.amountInr} • ${record.category} (${record.donorDisplayName ?: record.userId.take(6)})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              PaymentStatusChip(PaymentStatus.fromWire(record.paymentStatus), language)
            }
            Text(
              text = "Date: ${record.contributionDateKey.ifBlank { "-" }} • Method: ${record.paymentMethod}",
              style = MaterialTheme.typography.bodySmall,
            )
            val receiptStatusText = if (record.wantsReceipt) "Receipt: Requested" else "Receipt: Not Requested"
            val privacyStatusText = if (record.hideDonorDetailsOnReceipt) {
              "Privacy: Hide Donor Details (Anonymous)"
            } else {
              "Privacy: Standard"
            }
            Text(
              text = "$receiptStatusText • $privacyStatusText",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            if (record.wantsReceipt && !record.hideDonorDetailsOnReceipt && !record.receiptDonorName.isNullOrBlank()) {
              Text(
                text = "Receipt Donor Name: ${record.receiptDonorName}",
                style = MaterialTheme.typography.labelSmall,
              )
            }
            if (!record.transactionRef.isNullOrBlank()) {
              Text("App TXN: ${record.transactionRef}", style = MaterialTheme.typography.bodySmall)
            }
            if (!record.upiTxnRef.isNullOrBlank()) {
              Text("UPI UTR: ${record.upiTxnRef}", style = MaterialTheme.typography.bodySmall)
            }
            if (!record.referenceNote.isNullOrBlank()) {
              Text("Devotee Ref: ${record.referenceNote}", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
              value = sourceInput,
              onValueChange = { sourceInput = it },
              label = { Text("Verification Source (Required, min 3 chars)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
              value = receiptInput,
              onValueChange = { receiptInput = it },
              label = { Text("Receipt No. (Assigned on Verification)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = {
                  viewModel.adminVerifyDonation(
                    donorUserId = record.userId,
                    donationId = record.id,
                    contributionDateKey = record.contributionDateKey,
                    newStatus = PaymentStatus.VERIFIED,
                    verificationSource = sourceInput,
                    customReceiptNumber = receiptInput,
                    note = record.referenceNote,
                  ) { ok, err ->
                    viewModel.showToast(if (ok) "Verified with receipt $receiptInput" else (err ?: "Verification failed"))
                  }
                },
                enabled = sourceInput.trim().length >= 3,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Mark Verified")
              }
              OutlinedButton(
                onClick = {
                  viewModel.adminVerifyDonation(
                    donorUserId = record.userId,
                    donationId = record.id,
                    contributionDateKey = record.contributionDateKey,
                    newStatus = PaymentStatus.FAILED,
                    verificationSource = sourceInput.ifBlank { "Admin marked failed" },
                    customReceiptNumber = null,
                    note = record.referenceNote,
                  ) { ok, err ->
                    viewModel.showToast(if (ok) "Marked Failed" else (err ?: "Failed"))
                  }
                },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Mark Failed")
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  viewModel.adminVerifyDonation(
                    donorUserId = record.userId,
                    donationId = record.id,
                    contributionDateKey = record.contributionDateKey,
                    newStatus = PaymentStatus.PENDING_VERIFICATION,
                    verificationSource = sourceInput.ifBlank { "Reset to pending review" },
                    customReceiptNumber = null,
                    note = record.referenceNote,
                  ) { ok, err ->
                    viewModel.showToast(if (ok) "Reset to Pending" else (err ?: "Update failed"))
                  }
                },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Pending")
              }
              OutlinedButton(
                onClick = {
                  viewModel.adminVerifyDonation(
                    donorUserId = record.userId,
                    donationId = record.id,
                    contributionDateKey = record.contributionDateKey,
                    newStatus = PaymentStatus.CANCELLED,
                    verificationSource = sourceInput.ifBlank { "Admin marked cancelled" },
                    customReceiptNumber = null,
                    note = record.referenceNote,
                  ) { ok, err ->
                    viewModel.showToast(if (ok) "Cancelled" else (err ?: "Update failed"))
                  }
                },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text("Cancelled")
              }
            }
          }
        }
      }
    }

    DevotionalCard {
      Text(
        text = if (language == AppLanguage.KANNADA) "ಸಾಮಗ್ರಿ ಸೇವಾ ವಿಚಾರಣೆಗಳ ಪರಿಶೀಲನೆ" else "Material Donation Enquiries",
        style = MaterialTheme.typography.titleLarge,
      )
      Spacer(modifier = Modifier.height(8.dp))
      if (materialEnquiries.isEmpty()) {
        Text("No material donation enquiries yet.", style = MaterialTheme.typography.bodyMedium)
      } else {
        materialEnquiries.forEachIndexed { idx, enq ->
          if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
          var matSource by remember(enq.id) { mutableStateOf(enq.verificationSource ?: "") }
          val st = EnquiryStatus.fromWire(enq.enquiryStatus)
          Text(
            text = "${enq.requirementNameEn} / ${enq.requirementNameKn}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "From: ${enq.donorDisplayName} • Qty: ${enq.quantityOffered} • Status: ${st.wire}",
            style = MaterialTheme.typography.bodySmall,
          )
          if (enq.deliveryNotes.isNotBlank()) {
            Text("Notes: ${enq.deliveryNotes}", style = MaterialTheme.typography.bodySmall)
          }
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = matSource,
            onValueChange = { matSource = it },
            label = { Text("Receipt / Handover Verification Note (min 3 chars)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                viewModel.adminReviewMaterialEnquiry(enq.id, EnquiryStatus.CONFIRMED_RECEIVED, matSource) { ok, err ->
                  viewModel.showToast(if (ok) "Material receipt confirmed" else (err ?: "Failed"))
                }
              },
              enabled = matSource.trim().length >= 3,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text("Confirm Receipt")
            }
            OutlinedButton(
              onClick = {
                viewModel.adminReviewMaterialEnquiry(enq.id, EnquiryStatus.CANCELLED, matSource.ifBlank { "Admin cancelled" }) { ok, err ->
                  viewModel.showToast(if (ok) "Cancelled" else (err ?: "Failed"))
                }
              },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text("Cancel")
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminStaffAndAuditSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  staff: List<AdminUser>,
  auditLogs: List<AdminAuditLog>,
) {
  var uidInput by remember { mutableStateOf("") }
  var emailInput by remember { mutableStateOf("") }
  var labelInput by remember { mutableStateOf("") }

  DevotionalCard {
    Text(
      text = if (language == AppLanguage.KANNADA) "ಆಡಳಿತ ಸಿಬ್ಬಂದಿ ಮತ್ತು ಲಾಗ್" else "Authorized Staff & Audit Trail",
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = uidInput, onValueChange = { uidInput = it }, label = { Text("Staff Firebase UID") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = emailInput, onValueChange = { emailInput = it }, label = { Text("Staff Email") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = labelInput, onValueChange = { labelInput = it }, label = { Text("Role Label") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))
    Button(
      onClick = {
        viewModel.adminAddStaff(uidInput, emailInput, labelInput) { ok, err ->
          if (ok) { uidInput = ""; emailInput = ""; labelInput = "" }
          viewModel.showToast(if (ok) "Staff added" else (err ?: "Failed"))
        }
      },
      enabled = uidInput.isNotBlank() && emailInput.isNotBlank(),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text("Add Authorized Admin")
    }

    if (staff.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      staff.forEach { s ->
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${s.label} (${s.email})", style = MaterialTheme.typography.titleSmall)
            Text(s.uid, style = MaterialTheme.typography.bodySmall)
          }
          IconButton(onClick = { viewModel.adminRemoveStaff(s.uid) }) {
            Icon(Icons.Filled.Delete, contentDescription = "Remove staff")
          }
        }
      }
    }

    if (auditLogs.isNotEmpty()) {
      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider()
      Spacer(modifier = Modifier.height(8.dp))
      Text("Recent Audit Logs", style = MaterialTheme.typography.titleMedium)
      auditLogs.take(15).forEach { log ->
        Text(
          text = "• [${log.action}] ${log.summary} (${log.actorEmail})",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(vertical = 3.dp),
        )
      }
    }
  }
}

@Composable
internal fun AdminTrustSettingsSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  config: MathaMainConfig,
) {
  val isKn = language == AppLanguage.KANNADA
  var trustNameKn by remember(config) { mutableStateOf(config.trustNameKn) }
  var trustNameEn by remember(config) { mutableStateOf(config.trustNameEn) }
  var trustDescKn by remember(config) { mutableStateOf(config.trustDescriptionKn) }
  var trustDescEn by remember(config) { mutableStateOf(config.trustDescriptionEn) }
  var trustAddrKn by remember(config) { mutableStateOf(config.trustAddressKn) }
  var trustAddrEn by remember(config) { mutableStateOf(config.trustAddressEn) }
  var trustContactKn by remember(config) { mutableStateOf(config.trustContactKn) }
  var trustContactEn by remember(config) { mutableStateOf(config.trustContactEn) }
  var trustNotesKn by remember(config) { mutableStateOf(config.trustReceiptNotesKn) }
  var trustNotesEn by remember(config) { mutableStateOf(config.trustReceiptNotesEn) }
  var trustPublished by remember(config) { mutableStateOf(config.trustDetailsPublished) }
  var showPreview by remember { mutableStateOf(false) }
  var showRestoreConfirm by remember { mutableStateOf(false) }

  if (showPreview) {
    val previewConfig = config.copy(
      trustNameKn = trustNameKn.trim(),
      trustNameEn = trustNameEn.trim(),
      trustDescriptionKn = trustDescKn.trim(),
      trustDescriptionEn = trustDescEn.trim(),
      trustAddressKn = trustAddrKn.trim(),
      trustAddressEn = trustAddrEn.trim(),
      trustContactKn = trustContactKn.trim(),
      trustContactEn = trustContactEn.trim(),
      trustReceiptNotesKn = trustNotesKn.trim(),
      trustReceiptNotesEn = trustNotesEn.trim(),
      trustDetailsPublished = trustPublished && (trustNameKn.isNotBlank() || trustNameEn.isNotBlank()),
    )
    val sampleRecord = DonationRecord(
      id = "PREVIEW01",
      userId = "preview_uid",
      donorDisplayName = if (isKn) "ಭಕ್ತರು (ಉದಾಹರಣೆ)" else "Sample Devotee",
      amountInr = 1L,
      category = DonationCategory.DAILY_SEVA.wire,
      paymentMethod = "upi_qr",
      paymentStatus = PaymentStatus.VERIFIED.wire,
      contributionDateKey = UpiPaymentHelper.currentContributionDateKey(),
      transactionRef = "MV-SAMPLE-001",
      verificationSource = if (isKn) "ಮಠದ ಬ್ಯಾಂಕ್ ಪರಿಶೀಲನೆ (ಮಾದರಿ)" else "Matha Bank Reconciliation (Preview)",
      receiptNumber = "MV-RCP-PREVIEW-01",
      wantsReceipt = true,
      hideDonorDetailsOnReceipt = false,
    )
    val previewModel = UpiPaymentHelper.buildReceiptModel(
      record = sampleRecord,
      config = previewConfig,
      qrConfig = null,
      language = language,
    )
    Dialog(
      onDismissRequest = { showPreview = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      VerifiedReceiptCardContent(
        strings = AppStringsProvider.forLanguage(language),
        model = previewModel,
        isPreviewOnly = true,
        onDismiss = { showPreview = false },
      )
    }
  }

  if (showRestoreConfirm) {
    val prevName = if (isKn) {
      config.prevTrustNameKn.ifBlank { config.prevTrustNameEn }
    } else {
      config.prevTrustNameEn.ifBlank { config.prevTrustNameKn }
    }.ifBlank { if (isKn) "(ಹಿಂದಿನ ಅನುಮೋದಿತ ಟ್ರಸ್ಟ್ ದಾಖಲೆ)" else "(Previous approved trust record)" }

    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
      title = {
        Text(if (isKn) "ಹಿಂದಿನ ಅನುಮೋದಿತ ಟ್ರಸ್ಟ್ ಆವೃತ್ತಿಯನ್ನು ಮರುಸ್ಥಾಪಿಸುವುದೇ?" else "Restore Previous Approved Trust Version?")
      },
      text = {
        Text(
          if (isKn) {
            "ಪ್ರಸ್ತುತ ಡ್ರಾಫ್ಟ್/ವಿವರಗಳನ್ನು ಹಿಂದಿನ ಅನುಮೋದಿತ ಆವೃತ್ತಿಯೊಂದಿಗೆ ಬದಲಾಯಿಸಲಾಗುತ್ತದೆ:\n$prevName"
          } else {
            "This will restore the previously saved official Trust configuration:\n$prevName"
          }
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRestoreConfirm = false
            viewModel.adminRestorePreviousTrustSettings { ok, err ->
              viewModel.showToast(
                if (ok) {
                  if (isKn) "ಹಿಂದಿನ ಅನುಮೋದಿತ ಟ್ರಸ್ಟ್ ವಿವರಗಳನ್ನು ಮರುಸ್ಥಾಪಿಸಲಾಗಿದೆ" else "Previous Trust settings restored"
                } else {
                  err ?: "Restore failed"
                }
              )
            }
          },
        ) {
          Text(if (isKn) "ಮರುಸ್ಥಾಪಿಸಿ" else "Confirm Restore")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreConfirm = false }) {
          Text(if (isKn) "ರದ್ದುಮಾಡಿ" else "Cancel")
        }
      },
    )
  }

  DevotionalCard {
    Text(
      text = if (isKn) "ಟ್ರಸ್ಟ್ ಮತ್ತು ರಸೀದಿ ಸೆಟ್ಟಿಂಗ್ಸ್" else "Official Trust & Receipt Settings",
      style = MaterialTheme.typography.titleLarge,
      color = DeepOrange,
    )
    Spacer(modifier = Modifier.height(6.dp))

    val isCurrentlyConfigured = config.trustDetailsPublished &&
      (config.trustNameKn.isNotBlank() || config.trustNameEn.isNotBlank())
    Surface(
      color = SoftOrangeBackground,
      shape = MaterialTheme.shapes.small,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = if (isCurrentlyConfigured) {
            if (isKn) "ಸ್ಥಿತಿ: ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ವಿವರಗಳು ಪ್ರಕಟವಾಗಿವೆ" else "Status: Official Trust Details Published"
          } else {
            if (isKn) "ಸ್ಥಿತಿ: ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ವಿವರಗಳು ದೃಢೀಕರಣಕ್ಕಾಗಿ ಕಾಯುತ್ತಿವೆ" else "Status: Not Configured / Awaiting Official Confirmation"
          },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = DeepOrange,
        )
        Text(
          text = if (isKn) {
            "ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ದೃಢೀಕರಣವಿಲ್ಲದೆ ನೋಂದಣಿ ಸಂಖ್ಯೆಗಳು ಅಥವಾ 80G ತೆರಿಗೆ ವಿನಾಯಿತಿ ಹಕ್ಕುಗಳನ್ನು ನಮೂದಿಸಬೇಡಿ."
          } else {
            "Do not enter unverified trust registration numbers or 80G tax-exemption claims. Saved updates automatically preserve a rollback snapshot."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = trustNameKn,
      onValueChange = { trustNameKn = it },
      label = { Text("ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ಹೆಸರು (ಕನ್ನಡ)") },
      modifier = Modifier.fillMaxWidth().testTag("admin_trust_name_kn"),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustNameEn,
      onValueChange = { trustNameEn = it },
      label = { Text("Official Trust Name (English)") },
      modifier = Modifier.fillMaxWidth().testTag("admin_trust_name_en"),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustDescKn,
      onValueChange = { trustDescKn = it },
      label = { Text("ಟ್ರಸ್ಟ್ ವಿವರಣೆ (ಕನ್ನಡ)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustDescEn,
      onValueChange = { trustDescEn = it },
      label = { Text("Trust Description (English)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustAddrKn,
      onValueChange = { trustAddrKn = it },
      label = { Text("ಅಧಿಕೃತ ವಿಳಾಸ (ಕನ್ನಡ)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustAddrEn,
      onValueChange = { trustAddrEn = it },
      label = { Text("Official Trust Address (English)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustContactKn,
      onValueChange = { trustContactKn = it },
      label = { Text("ಸಂಪರ್ಕ ಮಾಹಿತಿ (ಕನ್ನಡ)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustContactEn,
      onValueChange = { trustContactEn = it },
      label = { Text("Official Trust Contact (English)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustNotesKn,
      onValueChange = { trustNotesKn = it },
      label = { Text("ರಸೀದಿ ಅಡಿಟಿಪ್ಪಣಿ (ಕನ್ನಡ - ಐಚ್ಛಿಕ)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = trustNotesEn,
      onValueChange = { trustNotesEn = it },
      label = { Text("Receipt Footer Notes (English - Optional)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (isKn) "ರಸೀದಿಗಳಲ್ಲಿ ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ವಿವರಗಳನ್ನು ಪ್ರಕಟಿಸಿ" else "Publish Official Trust Details on Receipts",
        modifier = Modifier.weight(1f),
      )
      Switch(
        checked = trustPublished,
        onCheckedChange = { trustPublished = it },
        modifier = Modifier.testTag("admin_trust_publish_switch"),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(
      onClick = { showPreview = true },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("admin_preview_trust_receipt_btn"),
    ) {
      Icon(Icons.Filled.Visibility, contentDescription = null)
      Spacer(modifier = Modifier.width(6.dp))
      Text(if (isKn) "ರಸೀದಿ ಶೀರ್ಷಿಕೆ ಪೂರ್ವವೀಕ್ಷಣೆ" else "Preview Receipt Header")
    }

    Spacer(modifier = Modifier.height(8.dp))
    Button(
      onClick = {
        if (MathaConstants.containsExcludedPamphletContent(trustDescEn) ||
          MathaConstants.containsExcludedPamphletContent(trustNotesEn)
        ) {
          viewModel.showToast("Blocked: excluded historical pamphlet text cannot be saved.")
          return@Button
        }
        viewModel.adminSaveTrustSettings(
          trustNameKn = trustNameKn,
          trustNameEn = trustNameEn,
          trustDescriptionKn = trustDescKn,
          trustDescriptionEn = trustDescEn,
          trustAddressKn = trustAddrKn,
          trustAddressEn = trustAddrEn,
          trustContactKn = trustContactKn,
          trustContactEn = trustContactEn,
          trustReceiptNotesKn = trustNotesKn,
          trustReceiptNotesEn = trustNotesEn,
          trustDetailsPublished = trustPublished,
        ) { ok, err ->
          viewModel.showToast(
            if (ok) {
              if (isKn) "ಟ್ರಸ್ಟ್ ವಿವರಗಳನ್ನು ಉಳಿಸಲಾಗಿದೆ" else "Trust settings saved"
            } else {
              err ?: "Save failed"
            }
          )
        }
      },
      colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("admin_save_trust_settings_btn"),
    ) {
      Text(if (isKn) "ಟ್ರಸ್ಟ್ ಸೆಟ್ಟಿಂಗ್ಸ್ ಉಳಿಸಿ" else "Save Trust Settings")
    }

    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = { showRestoreConfirm = true },
      enabled = config.trustHasPreviousVersion,
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("admin_restore_trust_btn"),
    ) {
      Icon(Icons.Filled.History, contentDescription = null)
      Spacer(modifier = Modifier.width(6.dp))
      Text(if (isKn) "ಹಿಂದಿನ ಅನುಮೋದಿತ ಆವೃತ್ತಿಯನ್ನು ಮರುಸ್ಥಾಪಿಸಿ" else "Restore Previous Approved Version")
    }
  }
}

