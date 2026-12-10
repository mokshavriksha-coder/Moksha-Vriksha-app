package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.DownloadedMediaEntity
import com.example.media.AudioPlaybackState
import com.example.model.AppLanguage
import com.example.model.AssetCatalogue
import com.example.model.EventCategory
import com.example.model.GalleryMediaCategory
import com.example.model.GalleryMediaItem
import com.example.model.GalleryMediaType
import com.example.model.MathaEvent
import com.example.model.MathaMainConfig
import com.example.ui.components.Base64ImageDisplay
import com.example.ui.components.DevotionalCard
import com.example.ui.strings.AppStringsProvider
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.viewmodel.UiState
import java.io.File

enum class MoreSubDestination {
  MENU,
  EVENTS,
  GALLERY,
  ABOUT,
  CONTACT,
  WHATSAPP,
  DOWNLOADS,
  SETTINGS,
  ADMIN,
}

@Composable
fun MoreMenuScreen(
  language: AppLanguage,
  isAdmin: Boolean,
  userEmail: String,
  onNavigate: (MoreSubDestination) -> Unit,
  onSignOut: () -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      DevotionalCard {
        MoreMenuRow(Icons.Filled.Event, strings.eventsTitle) { onNavigate(MoreSubDestination.EVENTS) }
        HorizontalDivider()
        MoreMenuRow(Icons.Filled.Collections, strings.galleryTitle, testTag = "open_gallery_btn") {
          onNavigate(MoreSubDestination.GALLERY)
        }
        HorizontalDivider()
        MoreMenuRow(Icons.Filled.Info, strings.aboutMathaTitle) { onNavigate(MoreSubDestination.ABOUT) }
        HorizontalDivider()
        MoreMenuRow(Icons.Filled.Call, strings.contactMathaTitle) { onNavigate(MoreSubDestination.CONTACT) }
        HorizontalDivider()
        MoreMenuRow(Icons.Filled.Forum, strings.whatsappCommunityTitle) { onNavigate(MoreSubDestination.WHATSAPP) }
        HorizontalDivider()
        MoreMenuRow(Icons.Filled.DownloadForOffline, strings.downloadsTitle) { onNavigate(MoreSubDestination.DOWNLOADS) }
        HorizontalDivider()
        MoreMenuRow(Icons.Filled.Settings, strings.settingsTitle) { onNavigate(MoreSubDestination.SETTINGS) }
      }
    }

    if (isAdmin) {
      item {
        DevotionalCard(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        ) {
          MoreMenuRow(
            icon = Icons.Filled.AdminPanelSettings,
            label = "${strings.adminPanelTitle}\n${strings.adminPanelSubtitle}",
            testTag = "open_admin_panel_btn",
          ) {
            onNavigate(MoreSubDestination.ADMIN)
          }
        }
      }
    }

    item {
      DevotionalCard {
        if (userEmail.isNotBlank()) {
          Text(
            text = userEmail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))
        }
        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.signOutBtn)
        }
      }
    }
  }
}

@Composable
private fun MoreMenuRow(
  icon: ImageVector,
  label: String,
  testTag: String? = null,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .let { if (testTag != null) it.testTag(testTag) else it }
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .padding(vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Spacer(modifier = Modifier.width(14.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.weight(1f),
    )
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
  }
}

@Composable
fun EventsScreen(
  language: AppLanguage,
  eventsState: UiState<List<MathaEvent>>,
  onSavePhotoOffline: (MathaEvent) -> Unit = {},
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf(strings.upcomingTab, strings.completedTab)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        tabs.forEachIndexed { idx, label ->
          SegmentedButton(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(label)
          }
        }
      }
    }

    item {
      when (eventsState) {
        is UiState.Loading -> Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
        is UiState.Error -> Text(eventsState.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
          val filtered = if (selectedTab == 0) {
            eventsState.data.filter { it.category != EventCategory.COMPLETED.wire }
          } else {
            eventsState.data.filter { it.category == EventCategory.COMPLETED.wire }
          }
          if (filtered.isEmpty()) {
            DevotionalCard {
              Text(
                text = strings.noEventsYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              filtered.forEach { ev ->
                DevotionalCard {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = if (language == AppLanguage.KANNADA) ev.titleKn else ev.titleEn,
                      style = MaterialTheme.typography.titleLarge,
                      modifier = Modifier.weight(1f),
                    )
                    if (ev.cancelled) {
                      Surface(
                        color = AlertRedContainer,
                        shape = MaterialTheme.shapes.small,
                      ) {
                        Text(
                          text = strings.eventCancelledBadge,
                          color = AlertRed,
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = listOfNotNull(
                      ev.eventDateText,
                      ev.eventTimeText?.takeIf { it.isNotBlank() },
                      (if (language == AppLanguage.KANNADA) ev.locationKn else ev.locationEn)?.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = if (language == AppLanguage.KANNADA) ev.descriptionKn else ev.descriptionEn,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                  if (!ev.imageBase64.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Base64ImageDisplay(
                      base64 = ev.imageBase64,
                      contentDescription = ev.titleEn,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(MaterialTheme.shapes.small),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                      onClick = { onSavePhotoOffline(ev) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.Download, contentDescription = null)
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(strings.savePhotoOfflineBtn)
                    }
                  }
                  val vUrl = ev.videoUrl?.takeIf { it.startsWith("https://", ignoreCase = true) }
                  if (vUrl != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                      onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vUrl)))
                      },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(Icons.Filled.Videocam, contentDescription = null)
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(if (language == AppLanguage.KANNADA) "ವೀಡಿಯೋ ವೀಕ್ಷಿಸಿ" else "Watch Video")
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

@Composable
fun GalleryScreen(
  language: AppLanguage,
  galleryState: UiState<List<GalleryMediaItem>>,
  onPlayAudioPreview: (GalleryMediaItem) -> Unit,
  onSavePhotoOffline: (GalleryMediaItem) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current
  var selectedCategory by remember { mutableStateOf<String?>(null) }
  var previewVideoUrl by remember { mutableStateOf<String?>(null) }
  var previewPhoto by remember { mutableStateOf<GalleryMediaItem?>(null) }

  previewPhoto?.let { photo ->
    Dialog(onDismissRequest = { previewPhoto = null }) {
      Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (language == AppLanguage.KANNADA) photo.titleKn else photo.titleEn,
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { previewPhoto = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Filled.Close, contentDescription = strings.cancel)
            }
          }
          photo.imageBase64?.takeIf { it.isNotBlank() }?.let { b64 ->
            Base64ImageDisplay(
              base64 = b64,
              contentDescription = photo.titleEn,
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(MaterialTheme.shapes.small),
            )
          }
          val caption = if (language == AppLanguage.KANNADA) photo.captionKn else photo.captionEn
          if (caption.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(caption, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }

  previewVideoUrl?.let { url ->
    Dialog(onDismissRequest = { previewVideoUrl = null }) {
      Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(if (language == AppLanguage.KANNADA) "ವೀಡಿಯೋ" else "Video", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { previewVideoUrl = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Filled.Close, contentDescription = strings.cancel)
            }
          }
          AndroidView(
            factory = { ctx ->
              VideoView(ctx).apply {
                setVideoURI(Uri.parse(url))
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                start()
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(260.dp)
              .clip(MaterialTheme.shapes.small),
          )
        }
      }
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedCategory == null,
          onClick = { selectedCategory = null },
          label = { Text(if (language == AppLanguage.KANNADA) "ಎಲ್ಲಾ" else "All") },
          modifier = Modifier.minimumInteractiveComponentSize(),
        )
        GalleryMediaCategory.entries.forEach { cat ->
          FilterChip(
            selected = selectedCategory == cat.wire,
            onClick = { selectedCategory = cat.wire },
            label = { Text(if (language == AppLanguage.KANNADA) cat.labelKn else cat.labelEn) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          )
        }
      }
    }

    item {
      when (galleryState) {
        is UiState.Loading -> Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
        is UiState.Error -> Text(galleryState.message, color = MaterialTheme.colorScheme.error)
        is UiState.Success -> {
          val filtered = galleryState.data.filter { item ->
            selectedCategory == null || item.category == selectedCategory
          }
          if (filtered.isEmpty()) {
            DevotionalCard {
              Text(
                text = strings.noGalleryMediaYet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              filtered.forEach { media ->
                val catObj = GalleryMediaCategory.fromWire(media.category)
                DevotionalCard {
                  Text(
                    text = if (language == AppLanguage.KANNADA) media.titleKn else media.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${if (language == AppLanguage.KANNADA) catObj.labelKn else catObj.labelEn} • ${media.dateText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  val desc = if (language == AppLanguage.KANNADA) media.descriptionKn else media.descriptionEn
                  if (desc.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(desc, style = MaterialTheme.typography.bodyMedium)
                  }
                  if (!media.imageBase64.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Base64ImageDisplay(
                      base64 = media.imageBase64,
                      contentDescription = media.titleEn,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { previewPhoto = media },
                    )
                  }
                  val caption = if (language == AppLanguage.KANNADA) media.captionKn else media.captionEn
                  if (caption.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = caption,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (media.mediaType == GalleryMediaType.PHOTO.wire && !media.imageBase64.isNullOrBlank()) {
                      OutlinedButton(
                        onClick = { onSavePhotoOffline(media) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.savePhotoOfflineBtn)
                      }
                    } else if (media.mediaType == GalleryMediaType.VIDEO.wire && !media.mediaUrl.isNullOrBlank()) {
                      Button(
                        onClick = {
                          val url = media.mediaUrl
                          if (url.startsWith("https://", ignoreCase = true)) {
                            previewVideoUrl = url
                          } else {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                          }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (language == AppLanguage.KANNADA) "ವೀಡಿಯೋ ಪ್ಲೇ ಮಾಡಿ" else "Play Video")
                      }
                    } else if (media.mediaType == GalleryMediaType.AUDIO.wire && !media.mediaUrl.isNullOrBlank()) {
                      Button(
                        onClick = { onPlayAudioPreview(media) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.playBtn)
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

@Composable
fun AboutMathaScreen(
  language: AppLanguage,
  config: MathaMainConfig,
) {
  val strings = AppStringsProvider.forLanguage(language)
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (config.aboutPublished) {
      item {
        DevotionalCard {
          Text(
            text = if (language == AppLanguage.KANNADA) config.mathaNameKn else config.mathaNameEn,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.mathaLocationKn else config.mathaLocationEn,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.aboutHistoryKn else config.aboutHistoryEn,
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    if (config.trustDetailsPublished &&
      (config.trustNameKn.isNotBlank() || config.trustNameEn.isNotBlank())
    ) {
      item {
        DevotionalCard(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
        ) {
          Text(
            text = if (language == AppLanguage.KANNADA) "ಅಧಿಕೃತ ಟ್ರಸ್ಟ್ ವಿವರಗಳು" else "Official Trust Details",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          val tName = if (language == AppLanguage.KANNADA) {
            config.trustNameKn.ifBlank { config.trustNameEn }
          } else {
            config.trustNameEn.ifBlank { config.trustNameKn }
          }
          Text(
            text = tName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
          )
          val tDesc = if (language == AppLanguage.KANNADA) {
            config.trustDescriptionKn.ifBlank { config.trustDescriptionEn }
          } else {
            config.trustDescriptionEn.ifBlank { config.trustDescriptionKn }
          }
          if (tDesc.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = tDesc, style = MaterialTheme.typography.bodyMedium)
          }
          val tAddr = if (language == AppLanguage.KANNADA) {
            config.trustAddressKn.ifBlank { config.trustAddressEn }
          } else {
            config.trustAddressEn.ifBlank { config.trustAddressKn }
          }
          if (tAddr.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = tAddr,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      DevotionalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.HistoryEdu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.mathaHistoryHeading, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.height(8.dp))
        val histText = if (language == AppLanguage.KANNADA) config.mathaHistoryKn else config.mathaHistoryEn
        if (config.mathaHistoryPublished && histText.isNotBlank()) {
          Text(text = histText, style = MaterialTheme.typography.bodyMedium)
        } else {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.mathaHistoryAwaitingNote,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }
    }

    item {
      DevotionalCard {
        Text(strings.historyArchiveTitle, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))
        AssetCatalogue.approvedPamphlets.forEachIndexed { idx, asset ->
          if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) asset.titleKn else asset.titleEn,
            style = MaterialTheme.typography.titleMedium,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Image(
            painter = painterResource(id = asset.drawableRes),
            contentDescription = if (language == AppLanguage.KANNADA) asset.captionKn else asset.captionEn,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.small),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) asset.captionKn else asset.captionEn,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    }
  }
}

@Composable
fun ContactMathaScreen(
  language: AppLanguage,
  config: MathaMainConfig,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      DevotionalCard {
        Text(
          text = if (language == AppLanguage.KANNADA) config.mathaNameKn else config.mathaNameEn,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.mathaLocationKn else config.mathaLocationEn,
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.contactDetailsKn else config.contactDetailsEn,
          style = MaterialTheme.typography.bodyMedium,
        )
        if (config.trustDetailsPublished &&
          (config.trustNameKn.isNotBlank() || config.trustNameEn.isNotBlank())
        ) {
          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider()
          Spacer(modifier = Modifier.height(10.dp))
          val tName = if (language == AppLanguage.KANNADA) {
            config.trustNameKn.ifBlank { config.trustNameEn }
          } else {
            config.trustNameEn.ifBlank { config.trustNameKn }
          }
          Text(
            text = tName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
          )
          val tAddr = if (language == AppLanguage.KANNADA) {
            config.trustAddressKn.ifBlank { config.trustAddressEn }
          } else {
            config.trustAddressEn.ifBlank { config.trustAddressKn }
          }
          if (tAddr.isNotBlank()) {
            Text(text = tAddr, style = MaterialTheme.typography.bodySmall)
          }
          val tContact = if (language == AppLanguage.KANNADA) {
            config.trustContactKn.ifBlank { config.trustContactEn }
          } else {
            config.trustContactEn.ifBlank { config.trustContactKn }
          }
          if (tContact.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = tContact, style = MaterialTheme.typography.bodySmall)
          }
        }
        if (config.contactPhone.isNotBlank()) {
          Spacer(modifier = Modifier.height(12.dp))
          Button(
            onClick = {
              val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${config.contactPhone}"))
              context.startActivity(dialIntent)
            },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Call, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("${strings.callMathaBtn}: ${config.contactPhone}")
          }
        }
      }
    }
  }
}

@Composable
fun WhatsAppCommunityScreen(
  language: AppLanguage,
  config: MathaMainConfig,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      DevotionalCard {
        Text(strings.whatsappCommunityTitle, style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.whatsappNotForDonationNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        if (!config.whatsappActive) {
          Text(
            text = strings.whatsappPendingApprovalNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.whatsapp_community_qr),
            contentDescription = strings.whatsappCommunityTitle,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .height(280.dp),
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.whatsappDescKn else config.whatsappDescEn,
            style = MaterialTheme.typography.bodyMedium,
          )
          if (config.whatsappInviteUrl.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = {
                val url = config.whatsappInviteUrl.trim()
                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context.startActivity(waIntent)
              },
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
            ) {
              Text(strings.whatsappOpenBtn)
            }
          }
        }
      }
    }
  }
}

@Composable
fun DownloadsScreen(
  language: AppLanguage,
  downloadedMedia: List<DownloadedMediaEntity>,
  audioState: AudioPlaybackState,
  onPlayDownloaded: (DownloadedMediaEntity) -> Unit,
  onDeleteDownloaded: (DownloadedMediaEntity) -> Unit,
  onSaveLocalMedia: (Uri) -> Unit = {},
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current
  val totalBytes = downloadedMedia.sumOf { it.sizeBytes }
  val formattedSize = Formatter.formatShortFileSize(context, totalBytes)
  var previewMedia by remember { mutableStateOf<DownloadedMediaEntity?>(null) }

  val mediaPicker = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) onSaveLocalMedia(uri)
  }

  previewMedia?.let { media ->
    Dialog(onDismissRequest = { previewMedia = null }) {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (language == AppLanguage.KANNADA) media.titleKn else media.titleEn,
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { previewMedia = null },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Filled.Close, contentDescription = strings.cancel)
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          if (media.mediaType == "video") {
            AndroidView(
              factory = { ctx ->
                VideoView(ctx).apply {
                  setVideoPath(media.localFilePath)
                  val controller = MediaController(ctx)
                  controller.setAnchorView(this)
                  setMediaController(controller)
                  start()
                }
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clip(MaterialTheme.shapes.small),
            )
          } else {
            AsyncImage(
              model = File(media.localFilePath),
              contentDescription = if (language == AppLanguage.KANNADA) media.titleKn else media.titleEn,
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(MaterialTheme.shapes.small),
            )
          }
        }
      }
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      DevotionalCard {
        Text(
          text = "${strings.storageUsedLabel}: $formattedSize",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = {
            mediaPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.addOfflinePhotoVideoBtn)
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (downloadedMedia.isEmpty()) {
          Text(
            text = strings.noDownloadsYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          downloadedMedia.forEachIndexed { idx, item ->
            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            val isPlaying = audioState.activeId == item.id && audioState.isPlaying
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              when (item.mediaType) {
                "image" -> {
                  AsyncImage(
                    model = File(item.localFilePath),
                    contentDescription = if (language == AppLanguage.KANNADA) item.titleKn else item.titleEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(48.dp)
                      .clip(MaterialTheme.shapes.small)
                      .clickable { previewMedia = item },
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                }
                "video" -> {
                  IconButton(
                    onClick = { previewMedia = item },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Filled.Videocam, contentDescription = strings.openMediaBtn)
                  }
                }
                else -> {
                  IconButton(
                    onClick = { onPlayDownloaded(item) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                      contentDescription = if (isPlaying) strings.pauseBtn else strings.playBtn,
                    )
                  }
                }
              }
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clickable {
                    if (item.mediaType == "audio") onPlayDownloaded(item)
                    else previewMedia = item
                  },
              ) {
                Text(
                  text = if (language == AppLanguage.KANNADA) item.titleKn else item.titleEn,
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "${item.mediaType.uppercase()} • ${item.subtitleText} • ${Formatter.formatShortFileSize(context, item.sizeBytes)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (item.mediaType != "audio") {
                IconButton(
                  onClick = { previewMedia = item },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = if (item.mediaType == "video") Icons.Filled.PlayArrow else Icons.Filled.Image,
                    contentDescription = strings.openMediaBtn,
                  )
                }
              }
              IconButton(
                onClick = { onDeleteDownloaded(item) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = strings.deleteLocalBtn)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  language: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      DevotionalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.languageLabel, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AppLanguage.entries.forEach { lang ->
            val selected = lang == language
            if (selected) {
              Button(
                onClick = { onSelectLanguage(lang) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("lang_btn_${lang.code}"),
              ) {
                Text(lang.nativeLabel)
              }
            } else {
              OutlinedButton(
                onClick = { onSelectLanguage(lang) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("lang_btn_${lang.code}"),
              ) {
                Text(lang.nativeLabel)
              }
            }
          }
        }
      }
    }
    item {
      DevotionalCard {
        Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Developed by www.svanamsofts.com — Vijayapura",
          color = MaterialTheme.colorScheme.primary,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier
            .clickable {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.svanamsofts.com")))
            }
            .testTag("developer_site_link"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Open Moksha Vriksha PWA",
          color = MaterialTheme.colorScheme.primary,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier
            .clickable {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://gen-lang-client-0934581569.web.app")))
            }
            .testTag("pwa_site_link"),
        )
      }
    }
  }
}
