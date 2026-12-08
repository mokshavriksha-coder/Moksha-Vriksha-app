package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.AudioPlaybackState
import com.example.model.AppLanguage
import com.example.model.PaymentStatus
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.DeepOrange
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberContainer
import com.example.ui.theme.PrimaryOrange
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.VerifiedGreenContainer

@Composable
fun DevotionalCard(
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(1.dp, borderColor),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      content = content,
    )
  }
}

@Composable
fun MathaBrandHeader(
  mathaName: String,
  gurujiName: String,
  location: String,
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
) {
  val gradient = Brush.linearGradient(
    colors = listOf(
      DeepOrange,
      PrimaryOrange,
    )
  )
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.45f)),
    shadowElevation = 2.dp,
  ) {
    Row(
      modifier = Modifier
        .background(gradient)
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = CircleShape,
        border = BorderStroke(2.dp, PureWhite.copy(alpha = 0.85f)),
        color = PureWhite,
      ) {
        Image(
          painter = painterResource(id = R.drawable.guruji_portrait_primary),
          contentDescription = gurujiName,
          contentScale = ContentScale.Crop,
          alignment = Alignment.TopCenter,
          modifier = Modifier
            .size(72.dp)
            .clip(CircleShape),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = mathaName,
          style = MaterialTheme.typography.titleMedium,
          color = PureWhite,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = gurujiName,
          style = MaterialTheme.typography.titleSmall,
          color = PureWhite.copy(alpha = 0.95f),
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = location,
          style = MaterialTheme.typography.bodySmall,
          color = PureWhite.copy(alpha = 0.88f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        onClick = onToggleLanguage,
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, DeepOrange.copy(alpha = 0.25f)),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("header_language_toggle"),
      ) {
        Text(
          text = if (language == AppLanguage.KANNADA) "EN" else "ಕನ್ನಡ",
          style = MaterialTheme.typography.labelLarge,
          color = DeepOrange,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
      }
    }
  }
}

@Composable
fun Base64ImageDisplay(
  base64: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Fit,
) {
  val bitmap: ImageBitmap? = remember(base64) {
    runCatching {
      val clean = base64.substringAfter("base64,", base64)
      val bytes = Base64.decode(clean, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
  }
  if (bitmap != null) {
    Image(
      bitmap = bitmap,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale,
    )
  }
}

@Composable
fun PaymentStatusChip(status: PaymentStatus, language: AppLanguage) {
  val (label, bg, fg) = when (status) {
    PaymentStatus.INITIATED -> Triple(
      if (language == AppLanguage.KANNADA) "ಆರಂಭಿಸಲಾಗಿದೆ" else "Initiated",
      PendingAmberContainer,
      PendingAmber,
    )
    PaymentStatus.VERIFIED -> Triple(
      if (language == AppLanguage.KANNADA) "ದೃಢೀಕೃತ ಸೇವೆ" else "Verified",
      VerifiedGreenContainer,
      VerifiedGreen,
    )
    PaymentStatus.PENDING_VERIFICATION -> Triple(
      if (language == AppLanguage.KANNADA) "ಪರಿಶೀಲನೆ ಬಾಕಿ" else "Pending Verification",
      PendingAmberContainer,
      PendingAmber,
    )
    PaymentStatus.UNVERIFIED_USER_REPORTED -> Triple(
      if (language == AppLanguage.KANNADA) "ಪರಿಶೀಲನೆಯಾಗಬೇಕಿದೆ" else "Unverified (Reported)",
      PendingAmberContainer,
      PendingAmber,
    )
    PaymentStatus.FAILED -> Triple(
      if (language == AppLanguage.KANNADA) "ಪೂರ್ಣಗೊಳ್ಳಲಿಲ್ಲ" else "Failed",
      AlertRedContainer,
      AlertRed,
    )
    PaymentStatus.CANCELLED -> Triple(
      if (language == AppLanguage.KANNADA) "ರದ್ದುಗೊಂಡಿದೆ" else "Cancelled",
      AlertRedContainer,
      AlertRed,
    )
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(999.dp),
  ) {
    Text(
      text = label,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenTopBar(
  title: String,
  backDescription: String,
  onBack: () -> Unit,
) {
  TopAppBar(
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    },
    navigationIcon = {
      IconButton(
        onClick = onBack,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = backDescription,
          tint = DeepOrange,
        )
      }
    },
    colors = TopAppBarDefaults.topAppBarColors(
      containerColor = MaterialTheme.colorScheme.surface,
      titleContentColor = MaterialTheme.colorScheme.onSurface,
    ),
  )
}

@Composable
fun ActiveAudioPlayerBar(
  playback: AudioPlaybackState,
  onTogglePlayPause: () -> Unit,
  onSeek: (Long) -> Unit,
  onClose: () -> Unit,
  playDesc: String,
  pauseDesc: String,
  closeDesc: String,
) {
  if (playback.activeId == null) return
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        IconButton(
          onClick = onTogglePlayPause,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (playback.isPlaying) pauseDesc else playDesc,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = playback.activeTitle,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val err = playback.errorMessage
          if (err != null) {
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          } else if (playback.isPreparing) {
            Text(text = "...", style = MaterialTheme.typography.bodySmall)
          } else {
            Text(
              text = "${formatDurationMs(playback.positionMs)} / ${formatDurationMs(playback.durationMs)}",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = closeDesc)
        }
      }
      if (playback.durationMs > 0L) {
        Slider(
          value = playback.positionMs.toFloat(),
          onValueChange = { onSeek(it.toLong()) },
          valueRange = 0f..playback.durationMs.toFloat(),
          modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        )
      }
    }
  }
}

fun formatDurationMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val min = totalSec / 60L
  val sec = totalSec % 60L
  return "%d:%02d".format(min, sec)
}
