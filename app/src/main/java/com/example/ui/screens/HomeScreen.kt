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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.BlessingAudio
import com.example.model.EventCategory
import com.example.model.MathaConstants
import com.example.model.MathaEvent
import com.example.model.MathaMainConfig
import com.example.ui.components.DevotionalCard
import com.example.ui.components.MathaBrandHeader
import com.example.ui.strings.AppStringsProvider
import com.example.viewmodel.UiState

@Composable
fun HomeScreen(
  language: AppLanguage,
  config: MathaMainConfig,
  eventsState: UiState<List<MathaEvent>>,
  blessingsState: UiState<List<BlessingAudio>>,
  isOffline: Boolean,
  onToggleLanguage: () -> Unit,
  onOpenDailySeva: () -> Unit,
  onOpenOtherDonations: () -> Unit,
  onOpenMaterialDonations: () -> Unit,
  onOpenHostel: () -> Unit,
  onOpenGuruji: () -> Unit,
  onOpenEvents: () -> Unit,
  onPlayBlessing: (BlessingAudio) -> Unit,
) {
  val strings = AppStringsProvider.forLanguage(language)
  val gurujiDisplayName = if (language == AppLanguage.KANNADA) {
    config.gurujiTitleKn.ifBlank { MathaConstants.CORRECT_GURUJI_NAME_KN }
  } else {
    MathaConstants.sanitizeGurujiName(config.gurujiName)
  }
  val mathaName = if (language == AppLanguage.KANNADA) config.mathaNameKn else config.mathaNameEn
  val location = if (language == AppLanguage.KANNADA) config.mathaLocationKn else config.mathaLocationEn

  val eventsList = (eventsState as? UiState.Success)?.data.orEmpty()
  val todaysEvents = eventsList.filter { it.category == EventCategory.TODAY.wire }
  val announcements = eventsList.filter { it.category == EventCategory.ANNOUNCEMENT.wire }
  val latestBlessing = (blessingsState as? UiState.Success)?.data?.firstOrNull()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (isOffline) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.offlineBanner,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    item {
      MathaBrandHeader(
        mathaName = mathaName,
        gurujiName = gurujiDisplayName,
        location = location,
        language = language,
        onToggleLanguage = onToggleLanguage,
      )
    }

    // 1. Prominent Daily ₹1 Seva Card
    item {
      DevotionalCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.VolunteerActivism,
            contentDescription = strings.dailySevaTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = strings.dailySevaTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = strings.mottoBanner,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "${strings.dailySevaPitch}\n${strings.eveningConcept}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
          onClick = onOpenDailySeva,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .testTag("home_daily_seva_button"),
        ) {
          Icon(Icons.Filled.Favorite, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.dailySevaCta, style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    // 2. Student Hostel Project Card
    item {
      DevotionalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Apartment,
            contentDescription = strings.hostelCardTitle,
            tint = MaterialTheme.colorScheme.secondary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.hostelTitleKn else config.hostelTitleEn,
            style = MaterialTheme.typography.titleLarge,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Image(
          painter = painterResource(id = R.drawable.hostel_building_blueprint),
          contentDescription = strings.hostelBlueprintDisclaimer,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(MaterialTheme.shapes.small),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = strings.hostelBlueprintDisclaimer,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.hostelStatusKn else config.hostelStatusEn,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.hostelCapacityTextKn else config.hostelCapacityTextEn,
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(12.dp))
        FilledTonalButton(
          onClick = onOpenHostel,
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("home_hostel_button"),
        ) {
          Text(strings.hostelCardReadMore)
        }
      }
    }

    // 3. Guruji's Latest Blessing
    item {
      DevotionalCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.GraphicEq,
              contentDescription = strings.latestBlessingTitle,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.latestBlessingTitle,
              style = MaterialTheme.typography.titleLarge,
            )
          }
          OutlinedButton(
            onClick = onOpenGuruji,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.navGuruji)
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (latestBlessing != null) {
          val title = if (language == AppLanguage.KANNADA) latestBlessing.titleKn else latestBlessing.titleEn
          val desc = if (language == AppLanguage.KANNADA) latestBlessing.descriptionKn else latestBlessing.descriptionEn
          Text(text = title, style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(4.dp))
          Text(text = desc, style = MaterialTheme.typography.bodyMedium)
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = { onPlayBlessing(latestBlessing) },
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize(),
          ) {
            Text(strings.listenBlessingCta)
          }
        } else {
          Text(
            text = strings.coupletText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = strings.noBlessingsYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 4. Today's Events
    item {
      DevotionalCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.todaysEventsTitle, style = MaterialTheme.typography.titleLarge)
          }
          OutlinedButton(
            onClick = onOpenEvents,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.eventsTitle.substringBefore(" "))
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (todaysEvents.isEmpty()) {
          Text(
            text = strings.noEventsYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          todaysEvents.take(3).forEach { ev ->
            val title = if (language == AppLanguage.KANNADA) ev.titleKn else ev.titleEn
            Text(
              text = if (ev.cancelled) "$title [${strings.eventCancelledBadge}]" else title,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "${ev.eventDateText} ${ev.eventTimeText ?: ""}".trim(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
          }
        }
      }
    }

    // 5. Recent Matha Announcements
    item {
      DevotionalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.recentAnnouncementsTitle, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (announcements.isEmpty()) {
          Text(
            text = strings.noAnnouncementsYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          announcements.take(3).forEach { ann ->
            Text(
              text = if (language == AppLanguage.KANNADA) ann.titleKn else ann.titleEn,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = if (language == AppLanguage.KANNADA) ann.descriptionKn else ann.descriptionEn,
              style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
          }
        }
      }
    }

    // 6. Quick Access to Donation Options
    item {
      DevotionalCard {
        Text(strings.quickDonationOptions, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = onOpenOtherDonations,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.oneDayFood, maxLines = 2)
          }
          OutlinedButton(
            onClick = onOpenMaterialDonations,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.materialDonationsTitle, maxLines = 2)
          }
        }
      }
    }
  }
}
