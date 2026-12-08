package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.AdminAuditLog
import com.example.model.AdminUser
import com.example.model.AppLanguage
import com.example.model.BlessingAudio
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.GalleryMediaItem
import com.example.model.HostelUpdate
import com.example.model.MaterialDonationEnquiry
import com.example.model.MaterialRequirement
import com.example.model.MathaConstants
import com.example.model.MathaEvent
import com.example.model.MathaMainConfig
import com.example.ui.components.Base64ImageDisplay
import com.example.ui.components.DevotionalCard
import com.example.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminDashboardSection {
  DASHBOARD,
  GURUJI_CONTENT,
  BLESSING_AUDIO,
  GALLERY_MEDIA,
  EVENTS,
  HOSTEL_INFO,
  HOSTEL_UPDATES,
  MATERIALS,
  DONATION_QR,
  ABOUT_MATHA,
  TRUST_SETTINGS,
  DONATIONS_AND_STAFF,
}

@Composable
fun AdminPanelScreen(
  language: AppLanguage,
  viewModel: MainViewModel,
  config: MathaMainConfig,
  donationQr: DonationQrConfig?,
  events: List<MathaEvent>,
  blessings: List<BlessingAudio>,
  galleryMedia: List<GalleryMediaItem>,
  hostelUpdates: List<HostelUpdate>,
  materials: List<MaterialRequirement>,
  allDonations: List<DonationRecord>,
  materialEnquiries: List<MaterialDonationEnquiry> = emptyList(),
  auditLogs: List<AdminAuditLog>,
  adminStaff: List<AdminUser>,
  onOpenSettings: () -> Unit = {},
  onSignOut: () -> Unit = {},
) {
  var currentSection by remember { mutableStateOf(AdminDashboardSection.DASHBOARD) }
  val audioState by viewModel.audioState.collectAsStateWithLifecycle()

  BackHandler(enabled = currentSection != AdminDashboardSection.DASHBOARD) {
    currentSection = AdminDashboardSection.DASHBOARD
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 720.dp),
  ) {
    if (currentSection != AdminDashboardSection.DASHBOARD) {
      Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { currentSection = AdminDashboardSection.DASHBOARD },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Dashboard")
          }
          Text(
            text = if (language == AppLanguage.KANNADA) "ಆಡಳಿತ ಡ್ಯಾಶ್‌ಬೋರ್ಡ್‌ಗೆ ಹಿಂತಿರುಗಿ" else "Back to Admin Dashboard",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      when (currentSection) {
        AdminDashboardSection.DASHBOARD -> {
          item {
            AdminDashboardHome(
              language = language,
              userEmail = viewModel.currentUserEmail,
              onSelectSection = { currentSection = it },
              onOpenSettings = onOpenSettings,
              onSignOut = onSignOut,
            )
          }
        }
        AdminDashboardSection.GURUJI_CONTENT -> item { AdminGurujiSection(language, viewModel, config) }
        AdminDashboardSection.BLESSING_AUDIO -> item { AdminBlessingsSection(language, viewModel, blessings, audioState) }
        AdminDashboardSection.GALLERY_MEDIA -> item { AdminGalleryMediaSection(language, viewModel, galleryMedia, events) }
        AdminDashboardSection.EVENTS -> item { AdminEventsSection(language, viewModel, events) }
        AdminDashboardSection.HOSTEL_INFO -> item { AdminHostelInfoSection(language, viewModel, config) }
        AdminDashboardSection.HOSTEL_UPDATES -> item { AdminHostelUpdatesSection(language, viewModel, hostelUpdates) }
        AdminDashboardSection.MATERIALS -> item { AdminMaterialsSection(language, viewModel, materials) }
        AdminDashboardSection.DONATION_QR -> item { AdminQrSection(language, viewModel, donationQr) }
        AdminDashboardSection.ABOUT_MATHA -> item { AdminAboutMathaSection(language, viewModel, config) }
        AdminDashboardSection.TRUST_SETTINGS -> item { AdminTrustSettingsSection(language, viewModel, config) }
        AdminDashboardSection.DONATIONS_AND_STAFF -> {
          item { AdminDonationsSection(language, viewModel, allDonations, materialEnquiries) }
          item { AdminStaffAndAuditSection(language, viewModel, adminStaff, auditLogs) }
        }
      }
    }
  }
}

@Composable
private fun AdminDashboardHome(
  language: AppLanguage,
  userEmail: String,
  onSelectSection: (AdminDashboardSection) -> Unit,
  onOpenSettings: () -> Unit,
  onSignOut: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    DevotionalCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
      Text(
        text = if (language == AppLanguage.KANNADA) "ಶ್ರೀಮಠ ಆಡಳಿತ ಡ್ಯಾಶ್‌ಬೋರ್ಡ್" else "Matha Admin Dashboard",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      if (userEmail.isNotBlank()) {
        Text(text = userEmail, style = MaterialTheme.typography.bodySmall)
      }
    }

    val tiles = listOf(
      Triple(AdminDashboardSection.GURUJI_CONTENT, Icons.Filled.AutoAwesome,
        if (language == AppLanguage.KANNADA) "1. ಗುರುಜಿ ಮಾಹಿತಿ" else "1. Guruji's Content"),
      Triple(AdminDashboardSection.BLESSING_AUDIO, Icons.Filled.GraphicEq,
        if (language == AppLanguage.KANNADA) "2. ಆಶೀರ್ವಚನ ಆಡಿಯೋ" else "2. Blessing Audio"),
      Triple(AdminDashboardSection.GALLERY_MEDIA, Icons.Filled.Collections,
        if (language == AppLanguage.KANNADA) "3. ಫೋಟೋ ಮತ್ತು ವೀಡಿಯೋ" else "3. Photos & Videos"),
      Triple(AdminDashboardSection.EVENTS, Icons.Filled.Campaign,
        if (language == AppLanguage.KANNADA) "4. ಕಾರ್ಯಕ್ರಮ ಮತ್ತು ಪ್ರಕಟಣೆ" else "4. Events & Announcements"),
      Triple(AdminDashboardSection.HOSTEL_INFO, Icons.Filled.Apartment,
        if (language == AppLanguage.KANNADA) "5. ವಿದ್ಯಾರ್ಥಿ ನಿಲಯ ಮಾಹಿತಿ" else "5. Student Hostel Info"),
      Triple(AdminDashboardSection.HOSTEL_UPDATES, Icons.Filled.Construction,
        if (language == AppLanguage.KANNADA) "6. ನಿಲಯ ಕಟ್ಟಡ ಪ್ರಗತಿ" else "6. Hostel Construction Updates"),
      Triple(AdminDashboardSection.MATERIALS, Icons.Filled.Inventory2,
        if (language == AppLanguage.KANNADA) "7. ಸಾಮಗ್ರಿ ಅಗತ್ಯಗಳು" else "7. Material Requirements"),
      Triple(AdminDashboardSection.DONATION_QR, Icons.Filled.QrCode2,
        if (language == AppLanguage.KANNADA) "8. ದೇಣಿಗೆ QR ನಿರ್ವಹಣೆ" else "8. Donation QR Management"),
      Triple(AdminDashboardSection.ABOUT_MATHA, Icons.Filled.Info,
        if (language == AppLanguage.KANNADA) "9. ಮಠದ ಪರಿಚಯ ಮತ್ತು ಇತಿಹಾಸ" else "9. About & History of Matha"),
      Triple(AdminDashboardSection.TRUST_SETTINGS, Icons.Filled.AccountBalance,
        if (language == AppLanguage.KANNADA) "11. ಟ್ರಸ್ಟ್ ಮತ್ತು ರಸೀದಿ ಸೆಟ್ಟಿಂಗ್ಸ್" else "11. Trust & Receipt Settings"),
      Triple(AdminDashboardSection.DONATIONS_AND_STAFF, Icons.Filled.Security,
        if (language == AppLanguage.KANNADA) "ದೇಣಿಗೆ ಪರಿಶೀಲನೆ / ಸಿಬ್ಬಂದಿ" else "Donations Verification & Staff"),
    )

    tiles.forEach { (section, icon, label) ->
      AdminDashboardTile(icon = icon, title = label) {
        onSelectSection(section)
      }
    }

    DevotionalCard {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = onOpenSettings,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.Settings, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (language == AppLanguage.KANNADA) "10. ಆ್ಯಪ್ ಸೆಟ್ಟಿಂಗ್ಸ್" else "10. App Settings")
        }
        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("admin_logout_btn"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (language == AppLanguage.KANNADA) "ಲಾಗ್ ಔಟ್" else "Sign Out")
        }
      }
    }
  }
}

@Composable
private fun AdminDashboardTile(
  icon: ImageVector,
  title: String,
  onClick: () -> Unit,
) {
  DevotionalCard(modifier = Modifier.clickable(onClick = onClick)) {
    Row(
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Spacer(modifier = Modifier.width(12.dp))
      Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
    }
  }
}

@Composable
private fun AdminGurujiSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  config: MathaMainConfig,
) {
  var gurujiName by remember(config) { mutableStateOf(config.gurujiName) }
  var titleKn by remember(config) { mutableStateOf(config.gurujiTitleKn) }
  var introKn by remember(config) { mutableStateOf(config.gurujiIntroKn) }
  var introEn by remember(config) { mutableStateOf(config.gurujiIntroEn) }
  var profilePublished by remember(config) { mutableStateOf(config.gurujiProfilePublished) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var clearPhoto by remember { mutableStateOf(false) }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      pickedUri = uri
      clearPhoto = false
    }
  }

  DevotionalCard {
    Text(
      text = if (language == AppLanguage.KANNADA) "ಗುರುಜಿ ಮಾಹಿತಿ ಮತ್ತು ಚಿತ್ರ" else "Guruji Profile & Photo",
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    if (pickedUri != null) {
      AsyncImage(model = pickedUri, contentDescription = "New Guruji Portrait", modifier = Modifier.size(160.dp).align(Alignment.CenterHorizontally))
    } else if (!clearPhoto && !config.gurujiPhotoBase64.isNullOrBlank()) {
      Base64ImageDisplay(base64 = config.gurujiPhotoBase64, contentDescription = "Guruji Photo", modifier = Modifier.size(160.dp).align(Alignment.CenterHorizontally))
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text("Pick / Replace Photo")
      }
      if (!config.gurujiPhotoBase64.isNullOrBlank() || pickedUri != null) {
        OutlinedButton(onClick = { pickedUri = null; clearPhoto = true }) { Text("Use Default") }
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
      value = gurujiName,
      onValueChange = { gurujiName = it },
      label = { Text("Guruji Name (Protected)") },
      supportingText = { Text("Locked to Abhinava Murughendra Shivacharya") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = titleKn, onValueChange = { titleKn = it }, label = { Text("ಗುರುಗಳ ಶೀರ್ಷಿಕೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = introKn, onValueChange = { introKn = it }, label = { Text("ಪರಿಚಯ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = introEn, onValueChange = { introEn = it }, label = { Text("Introduction (English)") }, modifier = Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Publish Guruji Profile")
      Switch(checked = profilePublished, onCheckedChange = { profilePublished = it })
    }
    Spacer(modifier = Modifier.height(10.dp))
    Button(
      onClick = {
        val updated = config.copy(
          gurujiName = MathaConstants.sanitizeGurujiName(gurujiName),
          gurujiTitleKn = titleKn,
          gurujiIntroKn = introKn,
          gurujiIntroEn = introEn,
          gurujiProfilePublished = profilePublished,
        )
        viewModel.adminSaveMathaConfig(updated, pickedUri, clearPhoto) { ok, err ->
          viewModel.showToast(if (ok) "Guruji profile saved" else (err ?: "Failed"))
        }
      },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text(if (language == AppLanguage.KANNADA) "ಗುರುಜಿ ಮಾಹಿತಿ ಉಳಿಸಿ" else "Save Guruji Content")
    }
  }
}

@Composable
private fun AdminQrSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  donationQr: DonationQrConfig?,
) {
  var beneficiaryName by remember(donationQr) { mutableStateOf(donationQr?.beneficiaryName ?: "") }
  var upiSummary by remember(donationQr) { mutableStateOf(donationQr?.upiOrBankSummary ?: "") }
  var upiId by remember(donationQr) { mutableStateOf(donationQr?.upiId ?: "") }
  var upiPaymentLink by remember(donationQr) { mutableStateOf(donationQr?.upiPaymentLink ?: "") }
  var qrClassification by remember(donationQr) { mutableStateOf(donationQr?.qrClassification ?: "static_qr") }
  var notes by remember(donationQr) { mutableStateOf(donationQr?.verificationNotes ?: "") }
  var accountConfirmed by remember(donationQr) { mutableStateOf(donationQr?.accountConfirmed ?: false) }
  var qrActive by remember(donationQr) { mutableStateOf(donationQr?.qrActive ?: false) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) pickedUri = uri
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Official Donation QR?") },
      text = { Text("Devotees will see that no official QR is currently active until a new QR is uploaded.") },
      confirmButton = {
        Button(onClick = {
          viewModel.adminDeleteQr { ok, err ->
            if (ok) pickedUri = null
            viewModel.showToast(if (ok) "QR Deleted" else (err ?: "Delete failed"))
            showDeleteConfirm = false
          }
        }) { Text("Confirm Delete") }
      },
      dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
    )
  }

  DevotionalCard {
    Text(
      text = if (language == AppLanguage.KANNADA) "ಅಧಿಕೃತ ದೇಣಿಗೆ QR ಮತ್ತು UPI ನಿರ್ವಹಣೆ" else "Official Donation QR & UPI Management",
      style = MaterialTheme.typography.titleLarge,
    )
    donationQr?.updatedAt?.toDate()?.let { dt ->
      val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
      Text("Last updated: ${fmt.format(dt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    Spacer(modifier = Modifier.height(10.dp))

    if (pickedUri != null) {
      AsyncImage(
        model = pickedUri,
        contentDescription = "Selected QR preview",
        modifier = Modifier.size(200.dp).align(Alignment.CenterHorizontally),
      )
    } else {
      val existingQr = donationQr?.qrImageBase64?.takeIf { it.isNotBlank() }
      if (existingQr != null) {
        Base64ImageDisplay(
          base64 = existingQr,
          contentDescription = "Active Donation QR",
          modifier = Modifier.size(200.dp).align(Alignment.CenterHorizontally),
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedButton(
      onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(if (language == AppLanguage.KANNADA) "ಅಧಿಕೃತ QR ಚಿತ್ರ ಆಯ್ಕೆಮಾಡಿ / ಬದಲಿಸಿ" else "Pick / Replace Official QR Image")
    }

    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = beneficiaryName, onValueChange = { beneficiaryName = it }, label = { Text("Verified Beneficiary Name") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
      value = upiId,
      onValueChange = { upiId = it },
      label = { Text("Official UPI ID (Optional VPA, e.g. trust@bank)") },
      supportingText = { Text("Leave blank if QR is static-only; never invent a VPA.") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
      value = upiPaymentLink,
      onValueChange = { upiPaymentLink = it },
      label = { Text("Official upi://pay Link (Optional)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text("QR Classification", style = MaterialTheme.typography.labelLarge)
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf("static_qr", "dynamic_qr", "upi_id", "payment_link").forEach { cls ->
        FilterChip(
          selected = qrClassification == cls,
          onClick = { qrClassification = cls },
          label = { Text(cls.replace("_", " ")) },
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = upiSummary, onValueChange = { upiSummary = it }, label = { Text("UPI / Bank Account Summary") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Verification Notes") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Checkbox(
        checked = accountConfirmed,
        onCheckedChange = {
          accountConfirmed = it
          if (!it) qrActive = false
        },
        modifier = Modifier.testTag("qr_charitable_confirm_checkbox"),
      )
      Text(
        text = if (language == AppLanguage.KANNADA) "ಈ QR ಕೋಡ್ ಶ್ರೀಮಠದ ಅಧಿಕೃತ ದತ್ತಿ ಖಾತೆಗೆ ಸೇರಿದೆ ಎಂದು ದೃಢೀಕರಿಸುತ್ತೇನೆ."
        else "I confirm this QR belongs to the Matha's official charitable account.",
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.weight(1f),
      )
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text(if (language == AppLanguage.KANNADA) "QR ಸಕ್ರಿಯಗೊಳಿಸಿ (ಭಕ್ತರಿಗೆ ತೋರಿಸಿ)" else "Activate QR for Devotees")
      Switch(checked = qrActive, onCheckedChange = { qrActive = it }, enabled = accountConfirmed)
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = {
          val uri = pickedUri
          if (uri != null) {
            viewModel.adminUploadQrFromUri(
              uri = uri,
              beneficiaryName = beneficiaryName,
              upiOrBankSummary = upiSummary,
              upiId = upiId,
              upiPaymentLink = upiPaymentLink,
              qrClassification = qrClassification,
              verificationNotes = notes,
              accountConfirmed = accountConfirmed,
              qrActive = qrActive,
            ) { ok, err ->
              viewModel.showToast(if (ok) "QR Saved" else (err ?: "Save failed"))
            }
          } else {
            val existingQr = donationQr?.qrImageBase64?.takeIf { it.isNotBlank() }
            if (existingQr != null) {
              viewModel.adminUpdateExistingQrMetadata(
                existingBase64 = existingQr,
                beneficiaryName = beneficiaryName,
                upiOrBankSummary = upiSummary,
                upiId = upiId,
                upiPaymentLink = upiPaymentLink,
                qrClassification = qrClassification,
                verificationNotes = notes,
                accountConfirmed = accountConfirmed,
                qrActive = qrActive,
              ) { ok, err ->
                viewModel.showToast(if (ok) "QR Updated" else (err ?: "Update failed"))
              }
            } else {
              viewModel.showToast("Please pick an official QR image first.")
            }
          }
        },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text(if (language == AppLanguage.KANNADA) "QR ಉಳಿಸಿ" else "Save QR")
      }
      if (donationQr != null) {
        OutlinedButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(Icons.Filled.Delete, contentDescription = "Delete QR")
        }
      }
    }
  }
}

@Composable
private fun AdminAboutMathaSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  config: MathaMainConfig,
) {
  var aboutKn by remember(config) { mutableStateOf(config.aboutHistoryKn) }
  var aboutEn by remember(config) { mutableStateOf(config.aboutHistoryEn) }
  var aboutPublished by remember(config) { mutableStateOf(config.aboutPublished) }
  var historyKn by remember(config) { mutableStateOf(config.mathaHistoryKn) }
  var historyEn by remember(config) { mutableStateOf(config.mathaHistoryEn) }
  var historyPublished by remember(config) { mutableStateOf(config.mathaHistoryPublished) }
  var contactPhone by remember(config) { mutableStateOf(config.contactPhone) }
  var whatsappUrl by remember(config) { mutableStateOf(config.whatsappInviteUrl) }
  var whatsappActive by remember(config) { mutableStateOf(config.whatsappActive) }
  var showPreview by remember { mutableStateOf(false) }

  if (showPreview) {
    AlertDialog(
      onDismissRequest = { showPreview = false },
      title = { Text("Bilingual Preview — About & History") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("About (KN): $aboutKn", style = MaterialTheme.typography.bodySmall)
          Text("About (EN): $aboutEn", style = MaterialTheme.typography.bodySmall)
          Text("History (KN): ${historyKn.ifBlank { "(Awaiting approved history)" }}", style = MaterialTheme.typography.bodySmall)
          Text("History (EN): ${historyEn.ifBlank { "(Awaiting approved history)" }}", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = { TextButton(onClick = { showPreview = false }) { Text("Close") } },
    )
  }

  DevotionalCard {
    Text(
      text = if (language == AppLanguage.KANNADA) "ಮಠದ ಪರಿಚಯ, ಇತಿಹಾಸ ಮತ್ತು ಸಂಪರ್ಕ" else "About the Matha, History & Contact",
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = aboutKn, onValueChange = { aboutKn = it }, label = { Text("ಮಠದ ಪರಿಚಯ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = aboutEn, onValueChange = { aboutEn = it }, label = { Text("About Matha (English)") }, modifier = Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Publish About Section")
      Switch(checked = aboutPublished, onCheckedChange = { aboutPublished = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
      value = historyKn,
      onValueChange = { historyKn = it },
      label = { Text("ಶ್ರೀಮಠದ ಅಧಿಕೃತ ಇತಿಹಾಸ (ಕನ್ನಡ)") },
      supportingText = { Text("Only approved Matha records may be entered") },
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = historyEn,
      onValueChange = { historyEn = it },
      label = { Text("Verified Matha History (English)") },
      modifier = Modifier.fillMaxWidth(),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Publish History of Matha")
      Switch(checked = historyPublished, onCheckedChange = { historyPublished = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Official Contact Phone") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = whatsappUrl, onValueChange = { whatsappUrl = it }, label = { Text("WhatsApp Invite URL") }, modifier = Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Publish WhatsApp Community")
      Switch(checked = whatsappActive, onCheckedChange = { whatsappActive = it })
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { showPreview = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(Icons.Filled.Visibility, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("Preview")
      }
      Button(
        onClick = {
          if (MathaConstants.containsExcludedPamphletContent(aboutEn) || MathaConstants.containsExcludedPamphletContent(historyEn)) {
            viewModel.showToast("Blocked: excluded historical pamphlet text cannot be saved.")
            return@Button
          }
          val updated = config.copy(
            aboutHistoryKn = aboutKn,
            aboutHistoryEn = aboutEn,
            aboutPublished = aboutPublished,
            mathaHistoryKn = historyKn,
            mathaHistoryEn = historyEn,
            mathaHistoryPublished = historyPublished,
            contactPhone = contactPhone,
            whatsappInviteUrl = whatsappUrl,
            whatsappActive = whatsappActive,
          )
          viewModel.adminSaveMathaConfig(updated) { ok, err ->
            viewModel.showToast(if (ok) "About & Matha config saved" else (err ?: "Failed"))
          }
        },
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text(if (language == AppLanguage.KANNADA) "ಮಾಹಿತಿ ಉಳಿಸಿ" else "Save Configuration")
      }
    }
  }
}
