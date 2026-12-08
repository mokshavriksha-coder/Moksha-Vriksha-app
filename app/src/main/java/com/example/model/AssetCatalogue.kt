package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

data class MathaAssetItem(
  val id: String,
  @DrawableRes val drawableRes: Int,
  val titleKn: String,
  val titleEn: String,
  val captionKn: String,
  val captionEn: String,
)

object AssetCatalogue {
  val gurujiPortrait = MathaAssetItem(
    id = "guruji_portrait_primary",
    drawableRes = R.drawable.guruji_portrait_primary,
    titleKn = "ಪರಮಪೂಜ್ಯ ಶ್ರೀ ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು",
    titleEn = "Abhinava Murughendra Shivacharya",
    captionKn = "ಸಂಸ್ಥಾನ ಹಿರೇಮಠ, ಶ್ರೀಕ್ಷೇತ್ರ ಶಿರಶ್ಯಾಡ",
    captionEn = "Samsthana Hiremath, Shri Kshetra Shirshyad",
  )

  val hostelBlueprint = MathaAssetItem(
    id = "hostel_building_blueprint",
    drawableRes = R.drawable.hostel_building_blueprint,
    titleKn = "ಪ್ರಸ್ತಾವಿತ ವಿದ್ಯಾರ್ಥಿ ನಿಲಯದ ನೀಲನಕ್ಷೆ ಚಿತ್ರ",
    titleEn = "Proposed Hostel Architectural Illustration",
    captionKn = "ಸೂಚನೆ: ಕಟ್ಟಡವು ಪ್ರಸ್ತುತ ನಿರ್ಮಾಣ ಹಂತದಲ್ಲಿದ್ದು ಪೂರ್ಣಗೊಳ್ಳುವ ಹಂತಕ್ಕೆ ತಲುಪಿದೆ (ಇದು ನೀಲನಕ್ಷೆಯ ಚಿತ್ರವಾಗಿದೆ).",
    captionEn = "Illustrative architectural blueprint — building is currently under construction and nearing completion.",
  )

  val whatsappQrClean = MathaAssetItem(
    id = "whatsapp_community_qr",
    drawableRes = R.drawable.whatsapp_community_qr,
    titleKn = "ಮೋಕ್ಷ ವೃಕ್ಷ ವಾಟ್ಸಾಪ್ ಗುಂಪಿನ ಕ್ಯೂಆರ್",
    titleEn = "Moksha Vriksha WhatsApp Group QR",
    captionKn = "ಸಮುದಾಯ ಸೇರ್ಪಡೆಗೆ ಮಾತ್ರ (ದಾನಕ್ಕೆ ಅಲ್ಲ). ಮಠದ ಆಡಳಿತ ಮಂಡಳಿಯ ದೃಢೀಕರಣದ ನಂತರ ಪ್ರಕಟಿಸಲಾಗುತ್ತದೆ.",
    captionEn = "For community invitation only (not for payments). Subject to Matha admin confirmation.",
  )

  val approvedPamphlets: List<MathaAssetItem> = listOf(
    MathaAssetItem(
      id = "pamphlet_kannada_vertical",
      drawableRes = R.drawable.pamphlet_kannada_vertical,
      titleKn = "ಕನ್ನಡ ಪ್ರಕಟಣಾ ಪತ್ರ (ಶ್ರೀಮಠ)",
      titleEn = "Kannada Project Pamphlet",
      captionKn = "ಶ್ರೀ ಷ. ಬ್ರ. ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು ಹಾಗೂ ಶಿರಶ್ಯಾಡ - ಇಂಡಿ ಶಾಖಾ ಮಠದ ಪ್ರಕಟಣೆ: ಶಿಕ್ಷಣ, ಉಚಿತ ಅನ್ನಪ್ರಸಾದ, 24 ಕೋಣೆಗಳ ವಸತಿ ನಿಲಯ, ದಾಸೋಹ ಭವನ ಮತ್ತು ಧ್ಯಾನ ಮಂದಿರ.",
      captionEn = "Kannada pamphlet featuring Abhinava Murughendra Shivacharya and the Indi branch Matha project announcement (Dasoha Bhavana, 24-room hostel, and Dhyana Mandira).",
    ),
    MathaAssetItem(
      id = "pamphlet_kannada_wide",
      drawableRes = R.drawable.pamphlet_kannada_wide,
      titleKn = "ಕನ್ನಡ ಕಟ್ಟಡ ಹಾಗೂ ಸಂಪರ್ಕ ಪ್ರಕಟಣಾ ಪತ್ರ",
      titleEn = "Kannada Wide Project Pamphlet",
      captionKn = "ಪರಮಪೂಜ್ಯ ಶ್ರೀ ಷ. ಬ್ರ. ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರ ನೇತೃತ್ವದ ಇಂಡಿ ಶಾಖಾ ಮಠದ ಕಟ್ಟಡ ನೀಲನಕ್ಷೆ ಹಾಗೂ ಸದ್ಭಕ್ತರ ವಿವರಗಳ ಮೂಲ ಪತ್ರ.",
      captionEn = "Kannada wide pamphlet presenting Abhinava Murughendra Shivacharya, building blueprint illustration, Matha activities, and local devotee support.",
    ),
  )
}
