package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.LocalReminderSettings
import com.example.model.AppLanguage
import com.example.model.DonationCategory
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.MaterialDonationEnquiry
import com.example.model.MaterialRequirement
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.model.PublicContributor
import com.example.model.UserProfile
import com.example.payment.QrShareAndSaveHelper
import com.example.payment.UpiPaymentHelper
import com.example.ui.components.Base64ImageDisplay
import com.example.ui.components.DevotionalCard
import com.example.ui.components.PaymentStatusChip
import com.example.ui.strings.AppStringsProvider
import com.example.ui.theme.DarkEspressoInk
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.MutedOrangeInk
import com.example.ui.theme.PrimaryOrange
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeBackground
import com.example.ui.theme.WarmOrangeBorder
import com.example.viewmodel.ActiveSevaSession
import com.example.viewmodel.SevaFlowStep
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SevaScreen(
  language: AppLanguage,
  config: MathaMainConfig,
  donationQr: DonationQrConfig?,
  sevaSession: ActiveSevaSession,
  reminderSettings: LocalReminderSettings,
  userProfile: UserProfile?,
  userDonations: List<DonationRecord>,
  userMaterialEnquiries: List<MaterialDonationEnquiry>,
  publicContributors: List<PublicContributor>,
  materialsState: UiState<List<MaterialRequirement>>,
  initialSubSection: Int = 0,
  onStartContribution: (Long, DonationCategory) -> Unit,
  onResumeAttempt: (DonationRecord) -> Unit,
  onSetReceiptPreferences: (Boolean, Boolean, String) -> Unit,
  onUpdateDonationReceiptPrefs: (String, Boolean, Boolean, String) -> Unit,
  onDismissThankYou: () -> Unit,
  onInitiateUpi: ((String) -> Unit) -> Unit,
  onRecordPayment: (String, PaymentStatus, String?, String?) -> Unit,
  onResetSevaFlow: () -> Unit,
  onOpenBlessingsTab: () -> Unit,
  onSetReminderEnabled: (Boolean) -> Unit,
  onSetReminderTime: (Int, Int) -> Unit,
  onSnooze1Hr: () -> Unit,
  onSkipToday: () -> Unit,
  onPause7Days: () -> Unit,
  onResumeReminders: () -> Unit,
  onSaveContributorPrefs: (String, Boolean) -> Unit,
  onSubmitMaterialEnquiry: (MaterialRequirement, String, String, (Boolean, String?) -> Unit) -> Unit,
  onCancelMaterialEnquiry: (String) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current
  var selectedSection by remember(initialSubSection) { mutableIntStateOf(initialSubSection.coerceIn(0, 3)) }

  var customAmountInput by remember { mutableStateOf("") }
  var monthlyAmountInput by remember(config.monthlyAmountInr) { mutableStateOf(config.monthlyAmountInr.toString()) }
  var annualAmountInput by remember(config.annualAmountInr) { mutableStateOf(config.annualAmountInr.toString()) }
  var refNoteInput by remember { mutableStateOf("") }
  var sessionReceiptRecord by remember { mutableStateOf<DonationRecord?>(null) }

  var hasNotifPermission by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val notifPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted -> hasNotifPermission = granted }

  val upiLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) { result ->
    val responseExtra = result.data?.getStringExtra("response")
    val txnRefExtra = result.data?.getStringExtra("txnRef")
    val outcome = UpiPaymentHelper.parseUpiActivityResult(
      isResultOk = result.resultCode == Activity.RESULT_OK,
      isCancelledResult = result.resultCode == Activity.RESULT_CANCELED,
      responseExtra = responseExtra,
      txnRefExtra = txnRefExtra,
    )
    onRecordPayment(
      "upi_intent",
      outcome.status,
      refNoteInput.takeIf { it.isNotBlank() },
      outcome.gatewayTxnRef,
    )
  }

  val thankYouStatus = sevaSession.thankYouStatus ?: sevaSession.latestStatus
  if (sevaSession.showThankYouPopup &&
    thankYouStatus != PaymentStatus.FAILED &&
    thankYouStatus != PaymentStatus.CANCELLED
  ) {
    SevaThankYouDialog(
      language = language,
      amountInr = sevaSession.amountInr,
      paymentStatus = thankYouStatus,
      onListenBlessings = {
        onDismissThankYou()
        onOpenBlessingsTab()
      },
      onDismiss = onDismissThankYou,
    )
  }

  sessionReceiptRecord?.let { rec ->
    if (PaymentStatus.fromWire(rec.paymentStatus) == PaymentStatus.VERIFIED && rec.wantsReceipt) {
      VerifiedReceiptDialog(
        language = language,
        record = rec,
        config = config,
        qrConfig = donationQr,
        onDismiss = { sessionReceiptRecord = null },
      )
    }
  }

  val sectionLabels = listOf(
    strings.dailySevaTitle,
    strings.moreSevaSectionTab,
    strings.materialDonationsTitle,
    strings.historySectionTab,
  )

  val todaysDailyRecord = remember(userDonations) {
    UpiPaymentHelper.findTodaysDailySevaStatus(userDonations)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        sectionLabels.forEachIndexed { idx, label ->
          SegmentedButton(
            selected = selectedSection == idx,
            onClick = { selectedSection = idx },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = sectionLabels.size),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    if ((selectedSection == 0 || selectedSection == 1) && sevaSession.step != SevaFlowStep.CHOOSE) {
      item {
        ActivePaymentFlowCard(
          language = language,
          donationQr = donationQr,
          sevaSession = sevaSession,
          userDonations = userDonations,
          refNoteInput = refNoteInput,
          onRefNoteChange = { refNoteInput = it },
          onSetReceiptPreferences = onSetReceiptPreferences,
          onUpdateDonationReceiptPrefs = onUpdateDonationReceiptPrefs,
          onLaunchUpi = { upiUri ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
            val resolved = context.packageManager.queryIntentActivities(intent, 0)
            if (resolved.isNotEmpty()) {
              onInitiateUpi { _ ->
                upiLauncher.launch(Intent.createChooser(intent, strings.openUpiApp))
              }
            } else {
              onShowToast(strings.noUpiAppWarning)
            }
          },
          onRecordPayment = onRecordPayment,
          onRetry = { onStartContribution(sevaSession.amountInr, sevaSession.category) },
          onResetFlow = {
            refNoteInput = ""
            onResetSevaFlow()
          },
          onOpenBlessingsTab = onOpenBlessingsTab,
          onViewVerifiedReceipt = { rec -> sessionReceiptRecord = rec },
          onShowToast = onShowToast,
        )
      }
    }

    when (selectedSection) {
      0 -> {
        item {
          DevotionalCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
          ) {
            Text(strings.dailySevaTitle, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = strings.dailyContributionLabel,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(strings.dailySevaPitch, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(10.dp))

            val todayStatusEnum = todaysDailyRecord?.let { PaymentStatus.fromWire(it.paymentStatus) }
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(strings.todaysDailyStatusHeading, style = MaterialTheme.typography.labelLarge)
                when (todayStatusEnum) {
                  PaymentStatus.VERIFIED -> {
                    PaymentStatusChip(status = PaymentStatus.VERIFIED, language = language)
                    Text(strings.todaysDailyVerified, style = MaterialTheme.typography.bodySmall)
                    Text(
                      strings.alreadyContributedTodayNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (todaysDailyRecord.wantsReceipt) {
                      FilledTonalButton(
                        onClick = { sessionReceiptRecord = todaysDailyRecord },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.viewReceiptBtn)
                      }
                    } else {
                      Text(
                        text = strings.receiptNoRequestedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedOrangeInk,
                      )
                    }
                  }
                  PaymentStatus.PENDING_VERIFICATION,
                  PaymentStatus.UNVERIFIED_USER_REPORTED,
                  PaymentStatus.INITIATED -> {
                    PaymentStatusChip(status = todayStatusEnum, language = language)
                    Text(
                      text = if (todayStatusEnum == PaymentStatus.INITIATED) strings.todaysDailyInitiated else strings.todaysDailyPending,
                      style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                      strings.alreadyContributedTodayNote,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                      onClick = { onResumeAttempt(todaysDailyRecord) },
                      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                      Text(strings.viewPendingEntryBtn)
                    }
                  }
                  PaymentStatus.FAILED, PaymentStatus.CANCELLED -> {
                    PaymentStatusChip(status = todayStatusEnum, language = language)
                    Text(strings.todaysDailyFailed, style = MaterialTheme.typography.bodySmall)
                  }
                  null -> {
                    Text(strings.todaysDailyNotMade, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }

            if (sevaSession.step == SevaFlowStep.CHOOSE) {
              Spacer(modifier = Modifier.height(12.dp))
              val hasActiveToday = todayStatusEnum == PaymentStatus.VERIFIED ||
                todayStatusEnum == PaymentStatus.PENDING_VERIFICATION ||
                todayStatusEnum == PaymentStatus.UNVERIFIED_USER_REPORTED ||
                todayStatusEnum == PaymentStatus.INITIATED

              if (hasActiveToday) {
                OutlinedButton(
                  onClick = { onStartContribution(1L, DonationCategory.DAILY_SEVA) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("start_additional_daily_seva_btn"),
                ) {
                  Icon(Icons.Filled.QrCode2, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.makeAnotherVoluntaryContribution)
                }
              } else {
                Button(
                  onClick = { onStartContribution(1L, DonationCategory.DAILY_SEVA) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("start_daily_seva_btn"),
                ) {
                  Icon(Icons.Filled.QrCode2, contentDescription = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.dailySevaCta, style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }

        item {
          EveningReminderCard(
            strings = strings,
            context = context,
            reminderSettings = reminderSettings,
            hasNotifPermission = hasNotifPermission,
            onRequestNotifPermission = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            onSetReminderEnabled = onSetReminderEnabled,
            onSetReminderTime = onSetReminderTime,
            onSnooze1Hr = onSnooze1Hr,
            onSkipToday = onSkipToday,
            onPause7Days = onPause7Days,
            onResumeReminders = onResumeReminders,
          )
        }
      }

      1 -> {
        item {
          DevotionalCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(8.dp))
              Text(strings.otherDonationsTitle, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = strings.manualPaymentNote,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            // MONTHLY CONTRIBUTION CARD
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.monthlyPlanTitle, style = MaterialTheme.typography.titleMedium)
                Text(strings.monthlySuggestedNote, style = MaterialTheme.typography.bodySmall)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = monthlyAmountInput,
                    onValueChange = { monthlyAmountInput = it.filter(Char::isDigit) },
                    label = { Text(strings.otherAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                  )
                  Button(
                    onClick = {
                      val amt = monthlyAmountInput.toLongOrNull() ?: 0L
                      if (amt >= 1L) onStartContribution(amt, DonationCategory.MONTHLY)
                    },
                    enabled = (monthlyAmountInput.toLongOrNull() ?: 0L) >= 1L,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("start_monthly_seva_btn"),
                  ) {
                    Text(strings.reviewAndPayBtn)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ANNUAL CONTRIBUTION CARD
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.annualPlanTitle, style = MaterialTheme.typography.titleMedium)
                Text(strings.annualSuggestedNote, style = MaterialTheme.typography.bodySmall)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = annualAmountInput,
                    onValueChange = { annualAmountInput = it.filter(Char::isDigit) },
                    label = { Text(strings.otherAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                  )
                  Button(
                    onClick = {
                      val amt = annualAmountInput.toLongOrNull() ?: 0L
                      if (amt >= 1L) onStartContribution(amt, DonationCategory.ANNUAL)
                    },
                    enabled = (annualAmountInput.toLongOrNull() ?: 0L) >= 1L,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("start_annual_seva_btn"),
                  ) {
                    Text(strings.reviewAndPayBtn)
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ONE-TIME & CUSTOM DONATION CARD
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.oneTimePlanTitle, style = MaterialTheme.typography.titleMedium)
                Text(strings.oneTimeFlexibleNote, style = MaterialTheme.typography.bodySmall)
                FilledTonalButton(
                  onClick = { onStartContribution(501L, DonationCategory.ONE_DAY_FOOD) },
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.oneDayFood)
                    Text("₹501", fontWeight = FontWeight.Bold)
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = customAmountInput,
                    onValueChange = { customAmountInput = it.filter(Char::isDigit) },
                    label = { Text(strings.otherAmountLabel) },
                    placeholder = { Text(strings.customAmountHint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("custom_donation_amount_input"),
                  )
                  Button(
                    onClick = {
                      val amt = customAmountInput.toLongOrNull() ?: 0L
                      if (amt >= 1L) onStartContribution(amt, DonationCategory.ONE_TIME)
                    },
                    enabled = (customAmountInput.toLongOrNull() ?: 0L) >= 1L,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("start_onetime_seva_btn"),
                  ) {
                    Text(strings.reviewAndPayBtn)
                  }
                }
              }
            }
          }
        }

        item {
          ContributorRecognitionCard(
            language = language,
            userProfile = userProfile,
            userDonations = userDonations,
            publicContributors = publicContributors,
            onSave = onSaveContributorPrefs,
          )
        }
      }

      2 -> {
        item {
          SevaMaterialDonationsCard(
            language = language,
            materialsState = materialsState,
            userMaterialEnquiries = userMaterialEnquiries,
            onSubmitMaterialEnquiry = onSubmitMaterialEnquiry,
            onCancelMaterialEnquiry = onCancelMaterialEnquiry,
            onShowToast = onShowToast,
          )
        }
      }

      else -> {
        item {
          SevaDonationHistoryCard(
            language = language,
            config = config,
            qrConfig = donationQr,
            userDonations = userDonations,
            userMaterialEnquiries = userMaterialEnquiries,
            onResumeAttempt = { rec ->
              onResumeAttempt(rec)
              selectedSection = 0
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ActivePaymentFlowCard(
  language: AppLanguage,
  donationQr: DonationQrConfig?,
  sevaSession: ActiveSevaSession,
  userDonations: List<DonationRecord>,
  refNoteInput: String,
  onRefNoteChange: (String) -> Unit,
  onSetReceiptPreferences: (Boolean, Boolean, String) -> Unit,
  onUpdateDonationReceiptPrefs: (String, Boolean, Boolean, String) -> Unit,
  onLaunchUpi: (String) -> Unit,
  onRecordPayment: (String, PaymentStatus, String?, String?) -> Unit,
  onRetry: () -> Unit,
  onResetFlow: () -> Unit,
  onOpenBlessingsTab: () -> Unit,
  onViewVerifiedReceipt: (DonationRecord) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current
  var showEnlargeQr by remember { mutableStateOf(false) }

  val qrReady = donationQr != null &&
    donationQr.qrActive &&
    donationQr.accountConfirmed &&
    donationQr.qrImageBase64.isNotBlank()
  val inspection = remember(donationQr) { UpiPaymentHelper.inspectQrConfig(donationQr) }
  val officialUpiUri = remember(donationQr, sevaSession.amountInr, sevaSession.category, sevaSession.transactionRef) {
    UpiPaymentHelper.buildOfficialUpiPayUri(
      qrConfig = donationQr,
      amountInr = sevaSession.amountInr,
      category = sevaSession.category,
      transactionRef = sevaSession.transactionRef,
    )
  }

  val saveQrAction: () -> Unit = {
    val qr = donationQr
    if (qr != null && qr.qrImageBase64.isNotBlank()) {
      QrShareAndSaveHelper.saveQrBitmapToGallery(context, qr.qrImageBase64).fold(
        onSuccess = { onShowToast(strings.qrSavedToPicturesToast) },
        onFailure = { e -> onShowToast(e.localizedMessage ?: strings.qrSaveFailedToast) },
      )
    }
  }
  val shareQrAction: () -> Unit = {
    val qr = donationQr
    if (qr != null && qr.qrImageBase64.isNotBlank()) {
      QrShareAndSaveHelper.shareQrBitmap(
        context = context,
        base64 = qr.qrImageBase64,
        chooserTitle = strings.shareQrImageBtn,
        shareSubject = strings.officialQrHeading,
      ).onFailure { e ->
        onShowToast(e.localizedMessage ?: strings.qrSaveFailedToast)
      }
    }
  }

  if (showEnlargeQr && qrReady && donationQr != null) {
    QrEnlargeDialog(
      language = language,
      donationQr = donationQr,
      onSaveQr = saveQrAction,
      onShareQr = shareQrAction,
      onDismiss = { showEnlargeQr = false },
    )
  }

  DevotionalCard(
    containerColor = PureWhite,
    borderColor = PrimaryOrange.copy(alpha = 0.7f),
  ) {
    when (sevaSession.step) {
      SevaFlowStep.CHOOSE -> Unit

      SevaFlowStep.PAY_QR_AND_UPI -> {
        Text(
          text = "${sevaSession.category.wire.replace("_", " ").uppercase(Locale.US)} — ₹${sevaSession.amountInr}",
          style = MaterialTheme.typography.titleLarge,
          color = DeepOrange,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Ref: ${sevaSession.transactionRef} • ${sevaSession.contributionDateKey}",
          style = MaterialTheme.typography.labelSmall,
          color = MutedOrangeInk,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text(strings.officialQrHeading, style = MaterialTheme.typography.titleMedium, color = DarkEspressoInk)
        Spacer(modifier = Modifier.height(6.dp))

        if (qrReady && donationQr != null) {
          val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
          Surface(
            color = SoftOrangeBackground,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, WarmOrangeBorder),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showEnlargeQr = true },
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Surface(
                color = PureWhite,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, WarmOrangeBorder),
              ) {
                Base64ImageDisplay(
                  base64 = donationQr.qrImageBase64,
                  contentDescription = strings.officialQrHeading,
                  modifier = Modifier.size(230.dp).padding(8.dp),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "${strings.beneficiaryLabel}: ${donationQr.beneficiaryName}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkEspressoInk,
              )
              if (inspection.upiId != null) {
                Text(text = "UPI ID: ${inspection.upiId}", style = MaterialTheme.typography.bodySmall, color = DeepOrange)
              }
              if (donationQr.upiOrBankSummary.isNotBlank()) {
                Text(text = donationQr.upiOrBankSummary, style = MaterialTheme.typography.bodySmall, color = MutedOrangeInk)
              }
              if (donationQr.verificationNotes.isNotBlank()) {
                Text(
                  text = donationQr.verificationNotes,
                  style = MaterialTheme.typography.bodySmall,
                  color = MutedOrangeInk,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              val updatedLabel = donationQr.updatedAt?.toDate()?.let { fmt.format(it) }
              Text(
                text = buildString {
                  append(strings.qrCharitableNotice)
                  if (!updatedLabel.isNullOrBlank()) append(" • ${strings.qrLastUpdatedLabel}: $updatedLabel")
                },
                style = MaterialTheme.typography.labelSmall,
                color = DeepOrange,
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            OutlinedButton(
              onClick = { showEnlargeQr = true },
              border = BorderStroke(1.dp, PrimaryOrange),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("enlarge_qr_btn"),
            ) {
              Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.enlargeQrBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = saveQrAction,
              border = BorderStroke(1.dp, PrimaryOrange),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("inline_save_qr_btn"),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.saveQrImageBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
              onClick = shareQrAction,
              border = BorderStroke(1.dp, PrimaryOrange),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
              modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize().testTag("inline_share_qr_btn"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.shareQrImageBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            color = SoftOrangeBackground,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, WarmOrangeBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(strings.qrSamePhoneStepsTitle, style = MaterialTheme.typography.titleSmall, color = DeepOrange, fontWeight = FontWeight.Bold)
              Text(strings.qrSamePhoneStepsBody, style = MaterialTheme.typography.bodySmall, color = DarkEspressoInk)
            }
          }

          Spacer(modifier = Modifier.height(10.dp))
          ReceiptAndPrivacySection(
            language = language,
            wantsReceipt = sevaSession.wantsReceipt,
            hideDonorDetails = sevaSession.hideDonorDetailsOnReceipt,
            donorName = sevaSession.receiptDonorName,
            onChange = onSetReceiptPreferences,
          )

          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = refNoteInput,
            onValueChange = onRefNoteChange,
            label = { Text(strings.referenceNoteLabel) },
            placeholder = { Text(strings.referenceNoteHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))

          Button(
            onClick = {
              onRecordPayment(
                "upi_qr",
                PaymentStatus.UNVERIFIED_USER_REPORTED,
                refNoteInput.takeIf { it.isNotBlank() },
                null,
              )
            },
            enabled = !sevaSession.isSubmitting,
            colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("confirm_reported_payment_btn"),
          ) {
            Text(strings.iCompletedPayment)
          }

          if (officialUpiUri != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
              onClick = { onLaunchUpi(officialUpiUri) },
              enabled = !sevaSession.isSubmitting,
              border = BorderStroke(1.dp, PrimaryOrange),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("launch_upi_chooser_btn"),
            ) {
              Text(strings.payWithUpiBtn)
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { onRecordPayment("upi_qr", PaymentStatus.FAILED, null, null) },
              enabled = !sevaSession.isSubmitting,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text(strings.paymentNotDone)
            }
            OutlinedButton(
              onClick = {
                if (sevaSession.createdDonationId != null) {
                  onRecordPayment("upi_qr", PaymentStatus.CANCELLED, null, null)
                } else {
                  onResetFlow()
                }
              },
              enabled = !sevaSession.isSubmitting,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Text(strings.cancel)
            }
          }
        } else {
          Surface(
            color = SoftOrangeBackground,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(strings.officialQrMissingTitle, style = MaterialTheme.typography.titleSmall)
              Spacer(modifier = Modifier.height(4.dp))
              Text(strings.officialQrMissingBody, style = MaterialTheme.typography.bodySmall)
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = onResetFlow,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Text(strings.back)
          }
        }
      }

      SevaFlowStep.STATUS_AND_RECEIPT -> {
        val matchingRecord = userDonations.firstOrNull { it.id == sevaSession.createdDonationId }
        val activeStatus = matchingRecord?.let { PaymentStatus.fromWire(it.paymentStatus) } ?: sevaSession.latestStatus
        val currentWantsReceipt = matchingRecord?.wantsReceipt ?: sevaSession.wantsReceipt
        val currentHideDonor = matchingRecord?.hideDonorDetailsOnReceipt ?: sevaSession.hideDonorDetailsOnReceipt
        val currentDonorName = matchingRecord?.receiptDonorName ?: sevaSession.receiptDonorName

        Text(strings.paymentStatusTitle, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        PaymentStatusChip(status = activeStatus, language = language)
        Spacer(modifier = Modifier.height(10.dp))

        when (activeStatus) {
          PaymentStatus.VERIFIED -> {
            Surface(
              color = SoftOrangeBackground,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, WarmOrangeBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DeepOrange)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(strings.thankYouTitle, style = MaterialTheme.typography.titleMedium, color = DarkEspressoInk)
                }
                Text(strings.thankYouBody, style = MaterialTheme.typography.bodyMedium, color = DarkEspressoInk)
                Text(
                  strings.thankYouBlessingNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = DeepOrange,
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (matchingRecord != null && matchingRecord.wantsReceipt) {
                Button(
                  onClick = { onViewVerifiedReceipt(matchingRecord) },
                  colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("session_view_receipt_btn"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(strings.viewReceiptBtn)
                }
              } else if (matchingRecord != null) {
                Surface(
                  color = SoftOrangeBackground,
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                ) {
                  Text(
                    text = strings.receiptNoRequestedBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedOrangeInk,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
              FilledTonalButton(
                onClick = onOpenBlessingsTab,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text(strings.listenBlessingCta)
              }
            }
          }

          PaymentStatus.INITIATED,
          PaymentStatus.PENDING_VERIFICATION,
          PaymentStatus.UNVERIFIED_USER_REPORTED -> {
            Surface(
              color = SoftOrangeBackground,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, WarmOrangeBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Info, contentDescription = null, tint = DeepOrange)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = when (activeStatus) {
                      PaymentStatus.INITIATED -> strings.statusInitiated
                      PaymentStatus.UNVERIFIED_USER_REPORTED -> strings.statusUnverifiedReported
                      else -> strings.statusPendingVerification
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = DarkEspressoInk,
                  )
                }
                Text(
                  text = if (activeStatus == PaymentStatus.INITIATED) {
                    strings.statusInitiatedExplanation
                  } else {
                    strings.statusPendingExplanation
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = DarkEspressoInk,
                )
                Text(
                  text = if (currentWantsReceipt) strings.receiptPendingBlockedNote else strings.receiptNoBlockedNote,
                  style = MaterialTheme.typography.labelSmall,
                  color = MutedOrangeInk,
                )
                Text(
                  text = strings.thankYouBlessingNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = DeepOrange,
                )
              }
            }

            if (matchingRecord != null) {
              Spacer(modifier = Modifier.height(8.dp))
              var editWants by remember(matchingRecord.id, currentWantsReceipt) { mutableStateOf(currentWantsReceipt) }
              var editHide by remember(matchingRecord.id, currentHideDonor) { mutableStateOf(currentHideDonor) }
              var editName by remember(matchingRecord.id, currentDonorName) { mutableStateOf(currentDonorName) }
              ReceiptAndPrivacySection(
                language = language,
                wantsReceipt = editWants,
                hideDonorDetails = editHide,
                donorName = editName,
                onChange = { w, h, n ->
                  editWants = w
                  editHide = h
                  editName = n
                },
              )
              Spacer(modifier = Modifier.height(6.dp))
              OutlinedButton(
                onClick = { onUpdateDonationReceiptPrefs(matchingRecord.id, editWants, editHide, editName) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("update_unverified_receipt_prefs_btn"),
              ) {
                Text(strings.updatePrefsBtn)
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = refNoteInput,
              onValueChange = onRefNoteChange,
              label = { Text(strings.referenceNoteLabel) },
              placeholder = { Text(strings.referenceNoteHint) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilledTonalButton(
                onClick = {
                  onRecordPayment("upi_qr", PaymentStatus.UNVERIFIED_USER_REPORTED, refNoteInput, null)
                  onShowToast(strings.save)
                },
                enabled = !sevaSession.isSubmitting,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text(
                  if (activeStatus == PaymentStatus.INITIATED) strings.iCompletedPayment else strings.saveNoteBtn,
                  maxLines = 1,
                )
              }
              Button(
                onClick = onOpenBlessingsTab,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text(strings.listenBlessingCta, maxLines = 1)
              }
            }
          }

          PaymentStatus.FAILED, PaymentStatus.CANCELLED -> {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
              shape = MaterialTheme.shapes.small,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = if (activeStatus == PaymentStatus.CANCELLED) strings.statusCancelled else strings.statusFailed,
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = if (activeStatus == PaymentStatus.CANCELLED) {
                    strings.statusCancelledExplanation
                  } else {
                    strings.statusFailedExplanation
                  },
                  style = MaterialTheme.typography.bodySmall,
                )
                Text(
                  text = strings.thankYouBlessingNote,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = onRetry,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text(strings.retryPaymentBtn)
              }
              FilledTonalButton(
                onClick = onOpenBlessingsTab,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text(strings.listenBlessingCta)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = onResetFlow,
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        ) {
          Text(strings.back)
        }
      }
    }
  }
}

@Composable
private fun ReceiptAndPrivacySection(
  language: AppLanguage,
  wantsReceipt: Boolean,
  hideDonorDetails: Boolean,
  donorName: String,
  onChange: (Boolean, Boolean, String) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  Surface(
    color = PureWhite,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, WarmOrangeBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Independent Control 1: Optional Receipt Yes / No
      Text(
        text = strings.receiptQuestionTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = DarkEspressoInk,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!wantsReceipt) {
          Button(
            onClick = { onChange(false, hideDonorDetails, donorName) },
            colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("receipt_no_btn"),
          ) { Text(strings.receiptNoLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          OutlinedButton(
            onClick = { onChange(true, hideDonorDetails, donorName) },
            border = BorderStroke(1.dp, PrimaryOrange),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("receipt_yes_btn"),
          ) { Text(strings.receiptYesLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        } else {
          OutlinedButton(
            onClick = { onChange(false, hideDonorDetails, donorName) },
            border = BorderStroke(1.dp, PrimaryOrange),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("receipt_no_btn"),
          ) { Text(strings.receiptNoLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          Button(
            onClick = { onChange(true, hideDonorDetails, donorName) },
            colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("receipt_yes_btn"),
          ) { Text(strings.receiptYesLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
      }
      if (!wantsReceipt) {
        Text(
          text = strings.receiptNoBlockedNote,
          style = MaterialTheme.typography.labelSmall,
          color = MutedOrangeInk,
        )
      }

      // Independent Control 2: Separate Donor Privacy Toggle
      Text(
        text = strings.donorPrivacyTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = DarkEspressoInk,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!hideDonorDetails) {
          Button(
            onClick = { onChange(wantsReceipt, false, donorName) },
            colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("privacy_show_donor_btn"),
          ) { Text(strings.donorPrivacyShowLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          OutlinedButton(
            onClick = { onChange(wantsReceipt, true, donorName) },
            border = BorderStroke(1.dp, PrimaryOrange),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("privacy_hide_donor_btn"),
          ) { Text(strings.donorPrivacyHideLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        } else {
          OutlinedButton(
            onClick = { onChange(wantsReceipt, false, donorName) },
            border = BorderStroke(1.dp, PrimaryOrange),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("privacy_show_donor_btn"),
          ) { Text(strings.donorPrivacyShowLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
          Button(
            onClick = { onChange(wantsReceipt, true, donorName) },
            colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("privacy_hide_donor_btn"),
          ) { Text(strings.donorPrivacyHideLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
      }
      if (hideDonorDetails) {
        Text(
          text = strings.donorPrivacyHideNote,
          style = MaterialTheme.typography.labelSmall,
          color = DeepOrange,
        )
      } else if (wantsReceipt) {
        OutlinedTextField(
          value = donorName,
          onValueChange = { onChange(true, false, it) },
          label = { Text(strings.receiptDonorNameLabel) },
          placeholder = { Text(strings.receiptDonorNameHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("receipt_donor_name_input"),
        )
      }
    }
  }
}

@Composable
private fun EveningReminderCard(
  strings: com.example.ui.strings.AppStrings,
  context: android.content.Context,
  reminderSettings: LocalReminderSettings,
  hasNotifPermission: Boolean,
  onRequestNotifPermission: () -> Unit,
  onSetReminderEnabled: (Boolean) -> Unit,
  onSetReminderTime: (Int, Int) -> Unit,
  onSnooze1Hr: () -> Unit,
  onSkipToday: () -> Unit,
  onPause7Days: () -> Unit,
  onResumeReminders: () -> Unit,
) {
  DevotionalCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Spacer(modifier = Modifier.width(8.dp))
      Text(strings.reminderSectionTitle, style = MaterialTheme.typography.titleLarge)
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "\"${strings.reminderQuestion}\" — ${strings.reminderSupporting}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.notifPermissionHint,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          FilledTonalButton(
            onClick = onRequestNotifPermission,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.grantNotifPermission)
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(strings.enableReminders, style = MaterialTheme.typography.titleMedium)
      Switch(
        checked = reminderSettings.enabled && !reminderSettings.isPausedNow(),
        onCheckedChange = onSetReminderEnabled,
        modifier = Modifier.testTag("reminder_enable_switch"),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    val timeFormatted = "%02d:%02d".format(reminderSettings.hour, reminderSettings.minute)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("${strings.reminderTimeLabel}: $timeFormatted", style = MaterialTheme.typography.bodyMedium)
      }
      OutlinedButton(
        onClick = {
          TimePickerDialog(
            context,
            { _, h, m -> onSetReminderTime(h, m) },
            reminderSettings.hour,
            reminderSettings.minute,
            false,
          ).show()
        },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(strings.changeTimeBtn)
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onSnooze1Hr,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text(strings.snooze1HrBtn, maxLines = 1)
      }
      OutlinedButton(
        onClick = onSkipToday,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text(strings.skipTodayBtn, maxLines = 1)
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    if (reminderSettings.isPausedNow()) {
      FilledTonalButton(
        onClick = onResumeReminders,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text(strings.resumeRemindersBtn)
      }
    } else {
      OutlinedButton(
        onClick = onPause7Days,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text(strings.pause7DaysBtn)
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = strings.reminderGentleNote,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
