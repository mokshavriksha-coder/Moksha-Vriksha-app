package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DownloadedMediaEntity
import com.example.media.AudioPlaybackState
import com.example.model.AppLanguage
import com.example.model.BlessingAudio
import com.example.model.MathaConstants
import com.example.model.MathaMainConfig
import com.example.ui.components.DevotionalCard
import com.example.ui.strings.AppStringsProvider
import com.example.viewmodel.UiState

@Composable
fun GurujiScreen(
  language: AppLanguage,
  config: MathaMainConfig,
  blessingsState: UiState<List<BlessingAudio>>,
  downloadedMedia: List<DownloadedMediaEntity>,
  audioState: AudioPlaybackState,
  onPlayToggle: (BlessingAudio) -> Unit,
  onDownloadOffline: (BlessingAudio) -> Unit,
  onDeleteDownloaded: (DownloadedMediaEntity) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val gurujiTitle = if (language == AppLanguage.KANNADA) {
    config.gurujiTitleKn.ifBlank { MathaConstants.CORRECT_GURUJI_NAME_KN }
  } else {
    MathaConstants.sanitizeGurujiName(config.gurujiName)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Authentic Guruji Portrait & Approved Profile
    if (config.gurujiProfilePublished) {
      item {
        DevotionalCard(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        ) {
          val customPhoto = config.gurujiPhotoBase64?.takeIf { it.isNotBlank() }
          if (customPhoto != null) {
            com.example.ui.components.Base64ImageDisplay(
              base64 = customPhoto,
              contentDescription = gurujiTitle,
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .clip(MaterialTheme.shapes.small),
            )
          } else {
            Image(
              painter = painterResource(id = R.drawable.guruji_portrait_primary),
              contentDescription = gurujiTitle,
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .clip(MaterialTheme.shapes.small),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = gurujiTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.mathaNameKn else config.mathaNameEn,
            style = MaterialTheme.typography.titleSmall,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.gurujiIntroKn else config.gurujiIntroEn,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    // 2. Authentic Kannada Couplet (Selectable text, not locked in image)
    item {
      DevotionalCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
      ) {
        Text(
          text = strings.coupletText,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    // 3. Blessing Audio Library
    item {
      DevotionalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.blessingAudioLibraryTitle, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.thankYouBlessingNote,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))

        when (blessingsState) {
          is UiState.Loading -> Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
          is UiState.Error -> Text(blessingsState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
          is UiState.Success -> {
            if (blessingsState.data.isEmpty()) {
              Text(
                text = strings.noBlessingsYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              blessingsState.data.forEachIndexed { idx, item ->
                if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                val isPlayingThis = audioState.activeId == item.id && audioState.isPlaying
                val downloaded = downloadedMedia.firstOrNull { it.id == item.id }
                val hasAudioSource = !item.audioUrl.isNullOrBlank() || downloaded != null

                Column(modifier = Modifier.fillMaxWidth()) {
                  Text(
                    text = if (language == AppLanguage.KANNADA) item.titleKn else item.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${item.dateText} • ${item.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = if (language == AppLanguage.KANNADA) item.descriptionKn else item.descriptionEn,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                  Spacer(modifier = Modifier.height(8.dp))

                  if (!hasAudioSource) {
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceVariant,
                      shape = MaterialTheme.shapes.small,
                    ) {
                      Text(
                        text = strings.audioNotUploadedNote,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                      )
                    }
                  } else {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Button(
                        onClick = { onPlayToggle(item) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(
                          imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                          contentDescription = if (isPlayingThis) strings.pauseBtn else strings.playBtn,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlayingThis) strings.pauseBtn else strings.playBtn)
                      }

                      if (downloaded != null) {
                        FilledTonalButton(
                          onClick = {},
                          enabled = false,
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Filled.CloudDone, contentDescription = null)
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(strings.downloadedBadge)
                        }
                        IconButton(
                          onClick = { onDeleteDownloaded(downloaded) },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Filled.DeleteOutline, contentDescription = strings.deleteLocalBtn)
                        }
                      } else if (!item.audioUrl.isNullOrBlank()) {
                        OutlinedButton(
                          onClick = { onDownloadOffline(item) },
                          modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                          Icon(Icons.Filled.Download, contentDescription = null)
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(strings.downloadOfflineBtn)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
