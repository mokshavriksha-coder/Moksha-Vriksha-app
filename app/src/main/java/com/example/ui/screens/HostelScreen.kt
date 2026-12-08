package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.HostelUpdate
import com.example.model.MaterialRequirement
import com.example.model.MathaMainConfig
import com.example.ui.components.Base64ImageDisplay
import com.example.ui.components.DevotionalCard
import com.example.ui.strings.AppStringsProvider
import com.example.viewmodel.UiState

@Composable
fun HostelScreen(
  language: AppLanguage,
  config: MathaMainConfig,
  hostelUpdatesState: UiState<List<HostelUpdate>>,
  materialsState: UiState<List<MaterialRequirement>>,
  onOpenDailySeva: () -> Unit,
  onOpenMaterialSeva: () -> Unit,
  onSavePhotoOffline: (HostelUpdate) -> Unit = {},
) {
  val strings = AppStringsProvider.forLanguage(language)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .widthIn(max = 680.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // A. Hostel Introduction
    item {
      DevotionalCard(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (language == AppLanguage.KANNADA) config.hostelTitleKn else config.hostelTitleEn,
            style = MaterialTheme.typography.headlineSmall,
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(strings.hostelSubtitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.gurujiIntroKn else config.gurujiIntroEn,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
    }

    // B. Building & Status
    item {
      DevotionalCard {
        Text(strings.hostelBuildingHeading, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))
        Image(
          painter = painterResource(id = R.drawable.hostel_building_blueprint),
          contentDescription = strings.hostelBlueprintDisclaimer,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(MaterialTheme.shapes.small),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.hostelBlueprintDisclaimer,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.hostelStatusHeading, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.hostelStatusKn else config.hostelStatusEn,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    // C & D. Capacity & Facilities
    item {
      DevotionalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.width(8.dp))
          Text(strings.hostelCapacityHeading, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.hostelCapacityTextKn else config.hostelCapacityTextEn,
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))
        Text(strings.hostelFacilitiesHeading, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.hostelFacilitiesKn else config.hostelFacilitiesEn,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
    }

    // E. Project Progress Updates
    item {
      DevotionalCard {
        Text(strings.hostelProgressHeading, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = if (language == AppLanguage.KANNADA) config.hostelMilestonesKn else config.hostelMilestonesEn,
          style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(10.dp))
        when (hostelUpdatesState) {
          is UiState.Loading -> Text(strings.loading, style = MaterialTheme.typography.bodySmall)
          is UiState.Error -> Text(hostelUpdatesState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
          is UiState.Success -> {
            if (hostelUpdatesState.data.isEmpty()) {
              Text(
                text = strings.hostelNoUpdatesYet,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              hostelUpdatesState.data.forEachIndexed { index, upd ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(
                  text = if (language == AppLanguage.KANNADA) upd.titleKn else upd.titleEn,
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = upd.dateText,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (language == AppLanguage.KANNADA) upd.descriptionKn else upd.descriptionEn,
                  style = MaterialTheme.typography.bodyMedium,
                )
                if (!upd.imageBase64.isNullOrBlank()) {
                  Spacer(modifier = Modifier.height(8.dp))
                  Base64ImageDisplay(
                    base64 = upd.imageBase64,
                    contentDescription = upd.titleEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(180.dp)
                      .clip(MaterialTheme.shapes.small),
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  OutlinedButton(
                    onClick = { onSavePhotoOffline(upd) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.savePhotoOfflineBtn)
                  }
                }
              }
            }
          }
        }
      }
    }

    // F & G. How Devotees Can Help + Current Requirements
    item {
      DevotionalCard {
        Text(strings.hostelHelpHeading, style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onOpenDailySeva,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.VolunteerActivism, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.dailySevaCta, maxLines = 2)
          }
          OutlinedButton(
            onClick = onOpenMaterialSeva,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Inventory2, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.materialDonationsTitle, maxLines = 2)
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(10.dp))
        Text(strings.hostelCurrentNeedsHeading, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))

        val items = (materialsState as? UiState.Success)?.data.orEmpty()
        if (items.isEmpty()) {
          Text(
            text = strings.noMaterialsYet,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          items.take(5).forEach { mat ->
            Text(
              text = "• ${if (language == AppLanguage.KANNADA) mat.nameKn else mat.nameEn}" +
                (if (!mat.quantityRequired.isNullOrBlank()) " (${mat.quantityRequired})" else ""),
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          FilledTonalButton(
            onClick = onOpenMaterialSeva,
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize(),
          ) {
            Text(strings.materialDonationsTitle)
          }
        }
      }
    }
  }
}
