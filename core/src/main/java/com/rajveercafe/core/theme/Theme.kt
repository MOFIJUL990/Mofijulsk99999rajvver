package com.rajveercafe.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RajveerLightColors = lightColorScheme(
  primary = EspressoBrown,
  onPrimary = WarmCream,
  primaryContainer = SoftBeige,
  onPrimaryContainer = DeepCoffee,
  secondary = SaffronGold,
  onSecondary = DeepCoffee,
  secondaryContainer = Color(0xFFF6E6C2),
  onSecondaryContainer = DeepCoffee,
  tertiary = RoastedBean,
  onTertiary = WarmCream,
  tertiaryContainer = SandTint,
  onTertiaryContainer = DeepCoffee,
  background = WarmCream,
  onBackground = DeepCoffee,
  surface = WarmCream,
  onSurface = DeepCoffee,
  surfaceVariant = SoftBeige,
  onSurfaceVariant = Color(0xFF5C433B),
  surfaceContainerLowest = CrispCream,
  surfaceContainerLow = Color(0xFFF2E5D4),
  surfaceContainer = SoftBeige,
  surfaceContainerHigh = Color(0xFFE1CEB6),
  surfaceContainerHighest = SandTint,
  outline = Color(0xFFA68B78),
  outlineVariant = Color(0xFFD6C2AB),
  error = DangerRed,
  onError = Color.White,
  errorContainer = DangerContainer,
  onErrorContainer = Color(0xFF5A0E0E)
)

private val RajveerDarkColors = darkColorScheme(
  primary = SaffronGold,
  onPrimary = DeepCoffee,
  primaryContainer = EspressoCardDark,
  onPrimaryContainer = WarmCream,
  secondary = Color(0xFFE3B864),
  onSecondary = DeepCoffee,
  secondaryContainer = Color(0xFF4D3426),
  onSecondaryContainer = WarmCream,
  tertiary = SoftBeige,
  onTertiary = DeepCoffee,
  tertiaryContainer = EspressoSurfaceDark,
  onTertiaryContainer = WarmCream,
  background = DeepCoffee,
  onBackground = WarmCream,
  surface = DeepCoffee,
  onSurface = WarmCream,
  surfaceVariant = EspressoCardDark,
  onSurfaceVariant = SoftBeige,
  surfaceContainerLowest = Color(0xFF1A0E0B),
  surfaceContainerLow = Color(0xFF281812),
  surfaceContainer = EspressoSurfaceDark,
  surfaceContainerHigh = EspressoCardDark,
  surfaceContainerHighest = Color(0xFF482F25),
  outline = EspressoOutlineDark,
  outlineVariant = Color(0xFF4D342A),
  error = Color(0xFFFFB4AB),
  onError = Color(0xFF690005),
  errorContainer = Color(0xFF7B1C1C),
  onErrorContainer = Color(0xFFFFDAD6)
)

val RajveerShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RajveerCafeTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) RajveerDarkColors else RajveerLightColors
  MaterialTheme(
    colorScheme = colorScheme,
    typography = RajveerTypography,
    shapes = RajveerShapes,
    content = content
  )
}
