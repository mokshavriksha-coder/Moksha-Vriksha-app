package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val MokshaKannadaFont = FontFamily(
  Font(R.font.noto_sans_kannada, FontWeight.Normal),
  Font(R.font.noto_sans_kannada, FontWeight.Medium),
  Font(R.font.noto_sans_kannada, FontWeight.SemiBold),
  Font(R.font.noto_sans_kannada, FontWeight.Bold),
)

val MokshaDisplayFont = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val MokshaBodyFont = FontFamily(
  Font(R.font.noto_sans_kannada, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
)

// Large, clear, elder-friendly typography scale
val Typography = Typography(
  headlineLarge = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 34.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 30.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 19.sp,
    lineHeight = 27.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 26.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 24.sp,
  ),
  titleSmall = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = MokshaBodyFont,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 25.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = MokshaBodyFont,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 22.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = MokshaBodyFont,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = MokshaKannadaFont,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
)
