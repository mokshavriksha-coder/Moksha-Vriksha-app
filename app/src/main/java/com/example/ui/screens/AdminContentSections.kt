package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.media.AudioPlaybackState
import com.example.media.MediaUploadValidator
import com.example.model.AppLanguage
import com.example.model.BlessingAudio
import com.example.model.BlessingCategory
import com.example.model.EventCategory
import com.example.model.GalleryMediaCategory
import com.example.model.GalleryMediaItem
import com.example.model.GalleryMediaType
import com.example.model.MathaEvent
import com.example.ui.components.Base64ImageDisplay
import com.example.ui.components.DevotionalCard
import com.example.ui.components.formatDurationMs
import com.example.viewmodel.MainViewModel

@Composable
internal fun AdminBlessingsSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  blessings: List<BlessingAudio>,
  audioState: AudioPlaybackState,
) {
  var editingId by remember { mutableStateOf("") }
  var titleKn by remember { mutableStateOf("") }
  var titleEn by remember { mutableStateOf("") }
  var descKn by remember { mutableStateOf("") }
  var descEn by remember { mutableStateOf("") }
  var dateText by remember { mutableStateOf("") }
  var audioUrl by remember { mutableStateOf("") }
  var durationSeconds by remember { mutableLongStateOf(0L) }
  var localStagedPath by remember { mutableStateOf<String?>(null) }
  var localInfoNote by remember { mutableStateOf<String?>(null) }
  var category by remember { mutableStateOf(BlessingCategory.BLESSING.wire) }
  var published by remember { mutableStateOf(false) } // Draft by default!
  var deleteTarget by remember { mutableStateOf<BlessingAudio?>(null) }

  val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      viewModel.adminInspectAndStageAudio(uri) { result, stagedPath ->
        if (!result.valid) {
          viewModel.showToast(result.errorMessage ?: "Invalid audio file")
        } else {
          durationSeconds = result.durationSeconds
          localStagedPath = stagedPath
          localInfoNote = "${result.displayName} (${formatDurationMs(result.durationSeconds * 1000L)})"
          viewModel.showToast("Audio validated & ready for local preview")
        }
      }
    }
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text(if (language == AppLanguage.KANNADA) "ಆಶೀರ್ವಚನ ಅಳಿಸುವುದೇ?" else "Delete Blessing Audio?") },
      text = { Text("${target.titleKn} / ${target.titleEn}") },
      confirmButton = {
        Button(onClick = {
          viewModel.adminDeleteBlessing(target.id)
          deleteTarget = null
        }) {
          Text(if (language == AppLanguage.KANNADA) "ಅಳಿಸಿ" else "Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) {
          Text(if (language == AppLanguage.KANNADA) "ರದ್ದುಮಾಡಿ" else "Cancel")
        }
      },
    )
  }

  DevotionalCard {
    Text(
      text = if (editingId.isNotBlank()) {
        if (language == AppLanguage.KANNADA) "ಆಶೀರ್ವಚನ ತಿದ್ದುಪಡಿ / ಬದಲಾವಣೆ" else "Edit / Replace Blessing Audio"
      } else {
        if (language == AppLanguage.KANNADA) "ಗುರುಗಳ ಆಶೀರ್ವಚನ ಆಡಿಯೋ ಸೇರಿಸಿ" else "Add Guruji Blessing Audio"
      },
      style = MaterialTheme.typography.titleLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(value = titleKn, onValueChange = { titleKn = it }, label = { Text("ಶೀರ್ಷಿಕೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descKn, onValueChange = { descKn = it }, label = { Text("ಸಂದೇಶ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Message (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Date") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))

    OutlinedButton(
      onClick = { audioPicker.launch(arrayOf("audio/*")) },
      modifier = Modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .testTag("admin_pick_audio_btn"),
    ) {
      Icon(Icons.Filled.AudioFile, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(localInfoNote ?: if (language == AppLanguage.KANNADA) "ಫೋನ್‌ನಿಂದ ಆಡಿಯೋ ಫೈಲ್ ಆಯ್ಕೆಮಾಡಿ (ಪರಿಶೀಲನೆ ಮತ್ತು ಪೂರ್ವವೀಕ್ಷಣೆ)" else "Pick Audio File (Validate & Preview)")
    }
    if (localStagedPath != null && audioUrl.isBlank()) {
      Spacer(modifier = Modifier.height(4.dp))
      Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
        Text(
          text = "Local audio validated (${durationSeconds}s). Note: Firebase Storage is not provisioned; enter an https:// audio URL below so devotee devices can stream it online.",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(8.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
      value = audioUrl,
      onValueChange = { audioUrl = it },
      label = { Text("Streaming HTTPS Audio URL (For Devotees)") },
      supportingText = { Text("Duration detected: ${durationSeconds}s") },
      modifier = Modifier.fillMaxWidth(),
    )

    val previewSource = localStagedPath ?: audioUrl.trim()
    if (previewSource.isNotBlank()) {
      val previewId = editingId.ifBlank { "admin_blessing_preview" }
      val isPlaying = audioState.activeId == previewId && audioState.isPlaying
      OutlinedButton(
        onClick = {
          viewModel.previewAdminAudioSource(previewId, titleEn.ifBlank { titleKn }, previewSource)
        },
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize(),
      ) {
        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (isPlaying) "Pause Preview" else "Preview Audio Before Publish")
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      BlessingCategory.entries.forEach { cat ->
        FilterChip(selected = category == cat.wire, onClick = { category = cat.wire }, label = { Text(cat.wire) })
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(if (published) "Status: Published" else "Status: Draft (Unpublished)")
      Switch(checked = published, onCheckedChange = { published = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = {
          val urlCheck = MediaUploadValidator.validateHttpsMediaUrl(audioUrl, allowEmpty = true)
          if (!urlCheck.valid) {
            viewModel.showToast(urlCheck.errorMessage ?: "Invalid HTTPS audio URL")
            return@Button
          }
          val item = BlessingAudio(
            id = editingId,
            titleKn = titleKn.ifBlank { titleEn },
            titleEn = titleEn.ifBlank { titleKn },
            descriptionKn = descKn,
            descriptionEn = descEn,
            category = category,
            dateText = dateText.ifBlank { "Today" },
            audioUrl = audioUrl.trim().ifBlank { null },
            durationSeconds = durationSeconds,
            published = published,
          )
          viewModel.adminSaveBlessing(item) { ok, err ->
            if (ok) {
              editingId = ""; titleKn = ""; titleEn = ""; descKn = ""; descEn = ""; dateText = ""; audioUrl = ""
              durationSeconds = 0L; localStagedPath = null; localInfoNote = null; published = false
            }
            viewModel.showToast(if (ok) "Blessing saved" else (err ?: "Failed"))
          }
        },
        enabled = titleKn.isNotBlank() || titleEn.isNotBlank(),
        modifier = Modifier
          .weight(1f)
          .minimumInteractiveComponentSize(),
      ) {
        Text(if (published) "Publish / Save" else "Save Draft")
      }
      if (editingId.isNotBlank()) {
        OutlinedButton(onClick = {
          editingId = ""; titleKn = ""; titleEn = ""; descKn = ""; descEn = ""; dateText = ""; audioUrl = ""
          durationSeconds = 0L; localStagedPath = null; localInfoNote = null; published = false
        }) {
          Text("Reset")
        }
      }
    }

    if (blessings.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider()
      blessings.forEach { b ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${b.titleKn} / ${b.titleEn}", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${b.dateText} • ${b.durationSeconds}s • ${if (b.published) "Published" else "Draft"}",
              style = MaterialTheme.typography.bodySmall,
            )
          }
          IconButton(onClick = {
            editingId = b.id
            titleKn = b.titleKn; titleEn = b.titleEn; descKn = b.descriptionKn; descEn = b.descriptionEn
            dateText = b.dateText; audioUrl = b.audioUrl ?: ""; durationSeconds = b.durationSeconds
            category = b.category; published = b.published
            localStagedPath = null; localInfoNote = null
          }) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Blessing")
          }
          IconButton(onClick = { deleteTarget = b }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Blessing")
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminGalleryMediaSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  mediaItems: List<GalleryMediaItem>,
  events: List<MathaEvent>,
) {
  var editingId by remember { mutableStateOf("") }
  var titleKn by remember { mutableStateOf("") }
  var titleEn by remember { mutableStateOf("") }
  var descKn by remember { mutableStateOf("") }
  var descEn by remember { mutableStateOf("") }
  var captionKn by remember { mutableStateOf("") }
  var captionEn by remember { mutableStateOf("") }
  var mediaType by remember { mutableStateOf(GalleryMediaType.PHOTO.wire) }
  var category by remember { mutableStateOf(GalleryMediaCategory.MATHA.wire) }
  var dateText by remember { mutableStateOf("") }
  var mediaUrl by remember { mutableStateOf("") }
  var existingBase64 by remember { mutableStateOf<String?>(null) }
  var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
  var pickedVideoThumbBase64 by remember { mutableStateOf<String?>(null) }
  var durationSeconds by remember { mutableLongStateOf(0L) }
  var selectedEventId by remember { mutableStateOf("") }
  var published by remember { mutableStateOf(false) } // Default unpublished Draft!
  var showPreview by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<GalleryMediaItem?>(null) }

  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      pickedPhotoUri = uri
      pickedVideoThumbBase64 = null
    }
  }

  val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      viewModel.adminInspectAndStageVideo(uri) { res, _ ->
        if (!res.valid) {
          viewModel.showToast(res.errorMessage ?: "Invalid video file")
        } else {
          durationSeconds = res.durationSeconds
          pickedVideoThumbBase64 = res.thumbnailBase64
          viewModel.showToast("Video inspected (${res.durationSeconds}s) & thumbnail extracted.")
        }
      }
    }
  }

  if (showPreview) {
    AlertDialog(
      onDismissRequest = { showPreview = false },
      title = { Text("${titleKn.ifBlank { titleEn }} / ${titleEn.ifBlank { titleKn }}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Type: $mediaType • Category: $category • Date: ${dateText.ifBlank { "Today" }}")
          if (pickedPhotoUri != null) {
            AsyncImage(model = pickedPhotoUri, contentDescription = "Preview", modifier = Modifier.fillMaxWidth().height(160.dp))
          } else {
            val previewB64 = pickedVideoThumbBase64 ?: existingBase64
            if (!previewB64.isNullOrBlank()) {
              Base64ImageDisplay(base64 = previewB64, contentDescription = "Preview", modifier = Modifier.fillMaxWidth().height(160.dp))
            }
          }
          if (descKn.isNotBlank()) Text("KN: $descKn", style = MaterialTheme.typography.bodySmall)
          if (descEn.isNotBlank()) Text("EN: $descEn", style = MaterialTheme.typography.bodySmall)
          if (captionKn.isNotBlank() || captionEn.isNotBlank()) {
            Text("Caption: $captionKn / $captionEn", style = MaterialTheme.typography.labelSmall)
          }
        }
      },
      confirmButton = { TextButton(onClick = { showPreview = false }) { Text("Close") } },
    )
  }

  deleteTarget?.let { target ->
    val isReferenced = viewModel.isGalleryMediaReferencedByPublishedContent(target.id)
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text(if (language == AppLanguage.KANNADA) "ಮಾಧ್ಯಮವನ್ನು ಅಳಿಸುವುದೇ?" else "Delete Media Item?") },
      text = {
        Text(
          buildString {
            append("${target.titleKn} / ${target.titleEn}")
            if (isReferenced) {
              append("\n\nWarning: This media is referenced by a published event. Deleting it will unlink it from published event content.")
            }
          }
        )
      },
      confirmButton = {
        Button(onClick = {
          viewModel.adminDeleteGalleryMedia(target.id)
          deleteTarget = null
        }) { Text("Confirm Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }

  DevotionalCard {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Filled.Collections, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (language == AppLanguage.KANNADA) "ಫೋಟೋ ಮತ್ತು ವೀಡಿಯೋ ಗ್ಯಾಲರಿ ನಿರ್ವಹಣೆ" else "Media & Gallery Manager",
        style = MaterialTheme.typography.titleLarge,
      )
    }
    Spacer(modifier = Modifier.height(8.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      GalleryMediaType.entries.forEach { type ->
        FilterChip(
          selected = mediaType == type.wire,
          onClick = { mediaType = type.wire },
          label = { Text(type.wire.uppercase()) },
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      GalleryMediaCategory.entries.forEach { cat ->
        FilterChip(
          selected = category == cat.wire,
          onClick = { category = cat.wire },
          label = { Text(if (language == AppLanguage.KANNADA) cat.labelKn else cat.labelEn) },
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(value = titleKn, onValueChange = { titleKn = it }, label = { Text("ಶೀರ್ಷಿಕೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descKn, onValueChange = { descKn = it }, label = { Text("ವಿವರಣೆ (ಕನ್ನಡ)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = captionKn, onValueChange = { captionKn = it }, label = { Text("ಅಡಿಬರಹ / Caption (KN)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = captionEn, onValueChange = { captionEn = it }, label = { Text("Caption (English)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Upload / Event Date") }, modifier = Modifier.fillMaxWidth())

    Spacer(modifier = Modifier.height(8.dp))
    if (mediaType == GalleryMediaType.PHOTO.wire) {
      OutlinedButton(
        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text(if (pickedPhotoUri != null || !existingBase64.isNullOrBlank()) "Replace Selected Photo" else "Pick Photo (Validated & Compressed)")
      }
    } else {
      OutlinedButton(
        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
      ) {
        Text(if (pickedVideoThumbBase64 != null) "Video Thumbnail Ready (${durationSeconds}s)" else "Pick Video (Validate & Extract Thumbnail)")
      }
      Spacer(modifier = Modifier.height(6.dp))
      OutlinedTextField(
        value = mediaUrl,
        onValueChange = { mediaUrl = it },
        label = { Text("Streaming HTTPS Media URL (For Devotees)") },
        modifier = Modifier.fillMaxWidth(),
      )
    }

    if (events.isNotEmpty()) {
      Spacer(modifier = Modifier.height(6.dp))
      Text("Associate with Event (Optional):", style = MaterialTheme.typography.labelMedium)
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = selectedEventId.isBlank(), onClick = { selectedEventId = "" }, label = { Text("None") })
        events.take(10).forEach { ev ->
          FilterChip(
            selected = selectedEventId == ev.id,
            onClick = { selectedEventId = ev.id },
            label = { Text(ev.titleEn.take(20)) },
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(if (published) "Published (Visible to Devotees)" else "Draft Only (Hidden from Devotees)")
      Switch(checked = published, onCheckedChange = { published = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = { showPreview = true },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Filled.Visibility, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("Preview")
      }
      Button(
        onClick = {
          if (mediaType != GalleryMediaType.PHOTO.wire) {
            val urlCheck = MediaUploadValidator.validateHttpsMediaUrl(mediaUrl, allowEmpty = !published)
            if (!urlCheck.valid) {
              viewModel.showToast(urlCheck.errorMessage ?: "Invalid HTTPS media URL")
              return@Button
            }
          }
          val item = GalleryMediaItem(
            id = editingId,
            titleKn = titleKn.ifBlank { titleEn },
            titleEn = titleEn.ifBlank { titleKn },
            descriptionKn = descKn,
            descriptionEn = descEn,
            captionKn = captionKn,
            captionEn = captionEn,
            mediaType = mediaType,
            category = category,
            dateText = dateText.ifBlank { "Today" },
            imageBase64 = existingBase64,
            mediaUrl = mediaUrl.trim().ifBlank { null },
            durationSeconds = durationSeconds,
            eventId = selectedEventId.ifBlank { null },
            published = published,
          )
          viewModel.adminSaveGalleryMedia(item, pickedPhotoUri, pickedVideoThumbBase64) { ok, err ->
            if (ok) {
              editingId = ""; titleKn = ""; titleEn = ""; descKn = ""; descEn = ""
              captionKn = ""; captionEn = ""; dateText = ""; mediaUrl = ""
              existingBase64 = null; pickedPhotoUri = null; pickedVideoThumbBase64 = null
              durationSeconds = 0L; selectedEventId = ""; published = false
            }
            viewModel.showToast(if (ok) "Media saved" else (err ?: "Save failed"))
          }
        },
        enabled = titleKn.isNotBlank() || titleEn.isNotBlank(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text(if (published) "Save & Publish" else "Save Draft")
      }
    }

    if (mediaItems.isNotEmpty()) {
      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider()
      mediaItems.forEach { m ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${m.titleKn} / ${m.titleEn}", style = MaterialTheme.typography.titleSmall)
            Text("${m.mediaType} • ${m.category} • ${if (m.published) "Published" else "Draft"}", style = MaterialTheme.typography.bodySmall)
          }
          IconButton(onClick = {
            editingId = m.id; titleKn = m.titleKn; titleEn = m.titleEn
            descKn = m.descriptionKn; descEn = m.descriptionEn
            captionKn = m.captionKn; captionEn = m.captionEn
            mediaType = m.mediaType; category = m.category; dateText = m.dateText
            mediaUrl = m.mediaUrl ?: ""; existingBase64 = m.imageBase64
            durationSeconds = m.durationSeconds; selectedEventId = m.eventId ?: ""
            published = m.published; pickedPhotoUri = null; pickedVideoThumbBase64 = null
          }) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Media")
          }
          IconButton(onClick = { deleteTarget = m }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Media")
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminEventsSection(
  language: AppLanguage,
  viewModel: MainViewModel,
  events: List<MathaEvent>,
) {
  var editingId by remember { mutableStateOf("") }
  var titleKn by remember { mutableStateOf("") }
  var titleEn by remember { mutableStateOf("") }
  var descKn by remember { mutableStateOf("") }
  var descEn by remember { mutableStateOf("") }
  var dateText by remember { mutableStateOf("") }
  var timeText by remember { mutableStateOf("") }
  var locationKn by remember { mutableStateOf("") }
  var locationEn by remember { mutableStateOf("") }
  var videoUrl by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(EventCategory.UPCOMING.wire) }
  var published by remember { mutableStateOf(false) } // Draft by default!
  var cancelled by remember { mutableStateOf(false) }
  var existingImageBase64 by remember { mutableStateOf<String?>(null) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var showPreview by remember { mutableStateOf(false) }
  var deleteTarget by remember { mutableStateOf<MathaEvent?>(null) }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) pickedUri = uri
  }

  if (showPreview) {
    AlertDialog(
      onDismissRequest = { showPreview = false },
      title = { Text("${titleKn.ifBlank { titleEn }} / ${titleEn.ifBlank { titleKn }}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("$category • ${dateText.ifBlank { "Upcoming" }} ${if (cancelled) "[CANCELLED]" else ""}")
          Text("KN: $descKn", style = MaterialTheme.typography.bodySmall)
          Text("EN: $descEn", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = { TextButton(onClick = { showPreview = false }) { Text("Close") } },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text(if (language == AppLanguage.KANNADA) "ಕಾರ್ಯಕ್ರಮ ಅಳಿಸುವುದೇ?" else "Delete Event?") },
      text = { Text("${target.titleKn} / ${target.titleEn}") },
      confirmButton = {
        Button(onClick = {
          viewModel.adminDeleteEvent(target.id)
          deleteTarget = null
        }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
    )
  }

  DevotionalCard {
    Text(
      text = if (editingId.isNotBlank()) "Edit Event / Announcement" else if (language == AppLanguage.KANNADA) "ಕಾರ್ಯಕ್ರಮ / ಪ್ರಕಟಣೆ ಸೇರಿಸಿ" else "Create Event / Announcement",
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
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = dateText, onValueChange = { dateText = it }, label = { Text("Date") }, modifier = Modifier.weight(1f))
      OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("Time (Opt)") }, modifier = Modifier.weight(1f))
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = locationKn, onValueChange = { locationKn = it }, label = { Text("ಸ್ಥಳ (ಕನ್ನಡ)") }, modifier = Modifier.weight(1f))
      OutlinedTextField(value = locationEn, onValueChange = { locationEn = it }, label = { Text("Location (En)") }, modifier = Modifier.weight(1f))
    }
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Video HTTPS URL (Optional)") }, modifier = Modifier.fillMaxWidth())
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      EventCategory.entries.forEach { cat ->
        FilterChip(selected = category == cat.wire, onClick = { category = cat.wire }, label = { Text(cat.wire) })
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      OutlinedButton(
        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(if (pickedUri != null || !existingImageBase64.isNullOrBlank()) "Replace Cover Photo" else "Add Cover Photo")
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Publish")
        Spacer(modifier = Modifier.width(6.dp))
        Switch(checked = published, onCheckedChange = { published = it })
      }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("Mark Cancelled (ರದ್ದುಗೊಂಡಿದೆ)")
      Switch(checked = cancelled, onCheckedChange = { cancelled = it })
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { showPreview = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
        Icon(Icons.Filled.Visibility, contentDescription = null)
        Spacer(modifier = Modifier.width(4.dp))
        Text("Preview")
      }
      Button(
        onClick = {
          val ev = MathaEvent(
            id = editingId,
            titleKn = titleKn.ifBlank { titleEn },
            titleEn = titleEn.ifBlank { titleKn },
            descriptionKn = descKn,
            descriptionEn = descEn,
            category = category,
            eventDateText = dateText.ifBlank { "Upcoming" },
            eventTimeText = timeText.ifBlank { null },
            locationKn = locationKn.ifBlank { null },
            locationEn = locationEn.ifBlank { null },
            imageBase64 = existingImageBase64,
            videoUrl = videoUrl.ifBlank { null },
            cancelled = cancelled,
            published = published,
          )
          viewModel.adminSaveEvent(ev, pickedUri) { ok, err ->
            if (ok) {
              editingId = ""; titleKn = ""; titleEn = ""; descKn = ""; descEn = ""; dateText = ""; timeText = ""
              locationKn = ""; locationEn = ""; videoUrl = ""; existingImageBase64 = null; pickedUri = null
              cancelled = false; published = false
            }
            viewModel.showToast(if (ok) "Event saved" else (err ?: "Failed"))
          }
        },
        enabled = titleKn.isNotBlank() || titleEn.isNotBlank(),
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Text(if (published) "Save & Publish" else "Save Draft")
      }
    }

    if (events.isNotEmpty()) {
      Spacer(modifier = Modifier.height(12.dp))
      HorizontalDivider()
      events.forEach { ev ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${ev.titleKn} / ${ev.titleEn}", style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${ev.category} • ${ev.eventDateText} • ${if (ev.published) "Published" else "Draft"}${if (ev.cancelled) " • CANCELLED" else ""}",
              style = MaterialTheme.typography.bodySmall,
            )
          }
          IconButton(onClick = {
            viewModel.adminSaveEvent(ev.copy(cancelled = !ev.cancelled), null) { ok, _ ->
              if (ok) viewModel.showToast(if (!ev.cancelled) "Event marked cancelled" else "Cancellation cleared")
            }
          }) {
            Icon(Icons.Filled.Cancel, contentDescription = "Toggle Cancel Event")
          }
          IconButton(onClick = {
            editingId = ev.id; titleKn = ev.titleKn; titleEn = ev.titleEn
            descKn = ev.descriptionKn; descEn = ev.descriptionEn
            dateText = ev.eventDateText; timeText = ev.eventTimeText ?: ""
            locationKn = ev.locationKn ?: ""; locationEn = ev.locationEn ?: ""
            videoUrl = ev.videoUrl ?: ""; category = ev.category
            existingImageBase64 = ev.imageBase64; pickedUri = null
            cancelled = ev.cancelled; published = ev.published
          }) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit Event")
          }
          IconButton(onClick = { deleteTarget = ev }) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete Event")
          }
        }
      }
    }
  }
}
