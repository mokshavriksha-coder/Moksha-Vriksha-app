package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MokshaLightColorScheme = lightColorScheme(
  primary = PrimaryOrange,
  onPrimary = PureWhite,
  primaryContainer = SoftOrangeBackground,
  onPrimaryContainer = DarkEspressoInk,
  secondary = DeepOrange,
  onSecondary = PureWhite,
  secondaryContainer = SoftOrangeBackground,
  onSecondaryContainer = DeepOrange,
  tertiary = DeepOrange,
  onTertiary = PureWhite,
  background = PureWhite,
  onBackground = DarkEspressoInk,
  surface = PureWhite,
  onSurface = DarkEspressoInk,
  surfaceVariant = SoftOrangeBackground,
  onSurfaceVariant = MutedOrangeInk,
  outline = WarmOrangeBorder,
  error = AlertRed,
  onError = PureWhite,
  errorContainer = AlertRedContainer,
  onErrorContainer = Color(0xFF410E0B),
)

private val MokshaDarkColorScheme = darkColorScheme(
  primary = DarkPrimaryOrange,
  onPrimary = Color(0xFF4F2000),
  primaryContainer = DarkDeepOrangeContainer,
  onPrimaryContainer = PureWhite,
  secondary = PrimaryOrange,
  onSecondary = PureWhite,
  secondaryContainer = Color(0xFF5D2700),
  onSecondaryContainer = SoftOrangeBackground,
  tertiary = DarkPrimaryOrange,
  onTertiary = Color(0xFF4F2000),
  background = DarkOrangeBackground,
  onBackground = DarkWhiteText,
  surface = DarkOrangeCard,
  onSurface = DarkWhiteText,
  surfaceVariant = DarkOrangeSurface,
  onSurfaceVariant = DarkMutedText,
  outline = Color(0xFF6B503B),
)

val MokshaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

@Composable
fun MokshaVrikshaTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) MokshaDarkColorScheme else MokshaLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = MokshaShapes,
    content = content,
  )
}
