package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.model.DonationQrConfig
import com.example.model.DonationRecord
import com.example.model.MathaMainConfig
import com.example.model.PaymentStatus
import com.example.payment.QrShareAndSaveHelper
import com.example.payment.ReceiptDisplayData
import com.example.payment.UpiPaymentHelper
import com.example.ui.components.Base64ImageDisplay
import com.example.ui.components.PaymentStatusChip
import com.example.ui.strings.AppStringsProvider
import com.example.ui.theme.DarkEspressoInk
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.MutedOrangeInk
import com.example.ui.theme.PrimaryOrange
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftOrangeBackground
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenContainer
import com.example.ui.theme.WarmOrangeBorder
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun QrEnlargeDialog(
  language: AppLanguage,
  donationQr: DonationQrConfig,
  onSaveQr: () -> Unit,
  onShareQr: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val inspection = remember(donationQr) { UpiPaymentHelper.inspectQrConfig(donationQr) }
  val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
  val updatedLabel = donationQr.updatedAt?.toDate()?.let { fmt.format(it) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .testTag("qr_enlarge_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = PureWhite,
      tonalElevation = 0.dp,
      shadowElevation = 8.dp,
      border = BorderStroke(1.5.dp, PrimaryOrange),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
      ) {
        // High-contrast Deep Orange Header Banner
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(DeepOrange, PrimaryOrange)))
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings.officialQrHeading,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_qr_enlarge_btn"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = strings.closeBtn, tint = PureWhite)
          }
        }

        Column(
          modifier = Modifier.padding(18.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            color = PureWhite,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, WarmOrangeBorder),
            modifier = Modifier.padding(4.dp),
          ) {
            Base64ImageDisplay(
              base64 = donationQr.qrImageBase64,
              contentDescription = strings.officialQrHeading,
              modifier = Modifier
                .size(290.dp)
                .padding(10.dp),
            )
          }

          Text(
            text = "${strings.beneficiaryLabel}: ${donationQr.beneficiaryName}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = DarkEspressoInk,
            textAlign = TextAlign.Center,
          )
          if (inspection.upiId != null) {
            Text(
              text = "UPI ID: ${inspection.upiId}",
              style = MaterialTheme.typography.bodyMedium,
              color = DeepOrange,
              fontWeight = FontWeight.SemiBold,
            )
          }
          if (donationQr.upiOrBankSummary.isNotBlank()) {
            Text(
              text = donationQr.upiOrBankSummary,
              style = MaterialTheme.typography.bodySmall,
              color = MutedOrangeInk,
              textAlign = TextAlign.Center,
            )
          }
          if (!updatedLabel.isNullOrBlank()) {
            Text(
              text = "${strings.qrLastUpdatedLabel}: $updatedLabel",
              style = MaterialTheme.typography.labelSmall,
              color = MutedOrangeInk,
            )
          }

          Surface(
            color = SoftOrangeBackground,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, WarmOrangeBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = strings.qrSamePhoneStepsTitle,
                style = MaterialTheme.typography.titleSmall,
                color = DeepOrange,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.qrSamePhoneStepsBody,
                style = MaterialTheme.typography.bodySmall,
                color = DarkEspressoInk,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = onSaveQr,
              colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("save_qr_image_btn"),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.saveQrImageBtn, maxLines = 1)
            }
            OutlinedButton(
              onClick = onShareQr,
              border = BorderStroke(1.dp, PrimaryOrange),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("share_qr_image_btn"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.shareQrImageBtn, maxLines = 1)
            }
          }

          TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Text(strings.closeBtn, color = DeepOrange)
          }
        }
      }
    }
  }
}

@Composable
fun SevaThankYouDialog(
  language: AppLanguage,
  amountInr: Long,
  paymentStatus: PaymentStatus,
  onListenBlessings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  var entered by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { entered = true }

  val scaleEnter by animateFloatAsState(
    targetValue = if (entered) 1f else 0.88f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioLowBouncy,
      stiffness = Spring.StiffnessLow,
    ),
    label = "thankYouSpring",
  )

  val infinite = rememberInfiniteTransition(label = "peacefulHalo")
  val haloScale by infinite.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.07f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "haloPulse",
  )
  val haloAlpha by infinite.animateFloat(
    initialValue = 0.22f,
    targetValue = 0.48f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "haloAlpha",
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
  ) {
    AnimatedVisibility(
      visible = entered,
      enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.9f, animationSpec = tween(320)),
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .scale(scaleEnter)
          .testTag("seva_thank_you_dialog"),
        shape = RoundedCornerShape(24.dp),
        color = PureWhite,
        border = BorderStroke(1.5.dp, PrimaryOrange),
        shadowElevation = 10.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(Brush.verticalGradient(listOf(DeepOrange, PrimaryOrange)))
              .padding(vertical = 22.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            // Peaceful devotional breathing halo
            Box(
              modifier = Modifier
                .size(92.dp)
                .scale(haloScale)
                .clip(CircleShape)
                .background(PureWhite.copy(alpha = haloAlpha)),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                shape = CircleShape,
                color = PureWhite,
                modifier = Modifier.size(64.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.VolunteerActivism,
                    contentDescription = null,
                    tint = PrimaryOrange,
                    modifier = Modifier.size(34.dp),
                  )
                }
              }
            }
          }

          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = strings.thankYouAnimatedTitle,
              style = MaterialTheme.typography.headlineSmall,
              color = DeepOrange,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Text(
              text = strings.thankYouBody + " (₹$amountInr)",
              style = MaterialTheme.typography.bodyMedium,
              color = DarkEspressoInk,
              textAlign = TextAlign.Center,
            )

            PaymentStatusChip(status = paymentStatus, language = language)

            Surface(
              color = SoftOrangeBackground,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, WarmOrangeBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = if (paymentStatus == PaymentStatus.VERIFIED) strings.thankYouVerifiedNotice else strings.thankYouPendingNotice,
                  style = MaterialTheme.typography.bodySmall,
                  color = DeepOrange,
                  fontWeight = FontWeight.Medium,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth(),
                )
                Text(
                  text = strings.thankYouBlessingNote,
                  style = MaterialTheme.typography.labelSmall,
                  color = MutedOrangeInk,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onListenBlessings()
                },
                border = BorderStroke(1.dp, PrimaryOrange),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              ) {
                Text(strings.listenBlessingCta, maxLines = 1)
              }
              Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("thank_you_dismiss_btn"),
              ) {
                Text(strings.closeBtn, maxLines = 1)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun VerifiedReceiptDialog(
  language: AppLanguage,
  record: DonationRecord,
  config: MathaMainConfig,
  qrConfig: DonationQrConfig?,
  onDismiss: () -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current
  val model = remember(record, config, qrConfig, language) {
    UpiPaymentHelper.buildReceiptModel(record, config, qrConfig, language)
  }
  val receiptShareText = remember(record, config, qrConfig, language) {
    UpiPaymentHelper.formatVerifiedReceiptText(record, config, qrConfig, language)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    VerifiedReceiptCardContent(
      strings = strings,
      model = model,
      onShare = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, strings.receiptDialogTitle)
          putExtra(Intent.EXTRA_TEXT, receiptShareText)
        }
        context.startActivity(Intent.createChooser(shareIntent, strings.shareReceiptBtn))
      },
      onDismiss = onDismiss,
    )
  }
}

@Composable
fun VerifiedReceiptCardContent(
  strings: com.example.ui.strings.AppStrings,
  model: ReceiptDisplayData,
  isPreviewOnly: Boolean = false,
  onShare: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp)
      .testTag("verified_receipt_dialog"),
    shape = RoundedCornerShape(22.dp),
    color = PureWhite,
    border = BorderStroke(1.5.dp, PrimaryOrange),
    shadowElevation = 8.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
    ) {
      // Deep Orange Banner Header with Pure White Text
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(Brush.horizontalGradient(listOf(DeepOrange, PrimaryOrange)))
          .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = model.headerTitle,
          style = MaterialTheme.typography.labelLarge,
          color = PureWhite,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        Text(
          text = model.trustName,
          style = MaterialTheme.typography.titleLarge,
          color = PureWhite,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )
        if (model.trustDescription.isNotBlank()) {
          Text(
            text = model.trustDescription,
            style = MaterialTheme.typography.bodySmall,
            color = PureWhite.copy(alpha = 0.95f),
            textAlign = TextAlign.Center,
          )
        }
        if (model.trustAddress.isNotBlank()) {
          Text(
            text = model.trustAddress,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
          )
        }
        if (model.trustContact.isNotBlank()) {
          Text(
            text = model.trustContact,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite.copy(alpha = 0.9f),
            textAlign = TextAlign.Center,
          )
        }
      }

      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!model.trustDetailsConfigured && model.trustDetailsNotice.isNotBlank()) {
          Surface(
            color = SoftOrangeBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, WarmOrangeBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = model.trustDetailsNotice,
              style = MaterialTheme.typography.labelSmall,
              color = DeepOrange,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        // Soft Orange Verified Amount Highlight Box
        Surface(
          color = SoftOrangeBackground,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, PrimaryOrange),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = model.contributionTypeLabel,
                style = MaterialTheme.typography.titleSmall,
                color = DarkEspressoInk,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "₹${model.amountInr}",
                style = MaterialTheme.typography.headlineMedium,
                color = DeepOrange,
                fontWeight = FontWeight.Bold,
              )
            }
            Surface(
              color = VerifiedGreenContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = VerifiedGreen, modifier = Modifier.size(16.dp))
                Text(
                  text = if (isPreviewOnly) "PREVIEW" else "VERIFIED",
                  style = MaterialTheme.typography.labelSmall,
                  color = VerifiedGreen,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }

        ReceiptDetailRow("Receipt No.", model.receiptNumber)
        ReceiptDetailRow("Date", model.contributionDate)
        ReceiptDetailRow("Donor", model.donorLabel, highlight = model.isAnonymousDonor)
        ReceiptDetailRow("Beneficiary", model.charitableBeneficiary)
        ReceiptDetailRow("Method", model.paymentMethodLabel)
        ReceiptDetailRow("Reference", model.paymentReference)
        ReceiptDetailRow(strings.verificationSourceLabel, model.verificationSource)

        HorizontalDivider(color = WarmOrangeBorder)

        Text(
          text = model.receiptFooterNotes,
          style = MaterialTheme.typography.labelSmall,
          color = MutedOrangeInk,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (onShare != null && !isPreviewOnly) {
            Button(
              onClick = onShare,
              colors = ButtonDefaults.buttonColors(containerColor = DeepOrange, contentColor = PureWhite),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.shareReceiptBtn, maxLines = 1)
            }
          }
          OutlinedButton(
            onClick = onDismiss,
            border = BorderStroke(1.dp, PrimaryOrange),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepOrange),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
          ) {
            Text(strings.closeBtn, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun ReceiptDetailRow(
  label: String,
  value: String,
  highlight: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MutedOrangeInk,
      modifier = Modifier.weight(0.42f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = if (highlight) DeepOrange else DarkEspressoInk,
      fontWeight = FontWeight.SemiBold,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.58f),
    )
  }
}
