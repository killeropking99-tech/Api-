package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudioExtendedColors(
  val success: Color = EmeraldMint,
  val successContainer: Color = EmeraldMintDark,
  val warning: Color = AmberGold,
  val warningContainer: Color = AmberGoldDark,
  val info: Color = ElectricCyan,
  val infoContainer: Color = ElectricCyanDark,
  val danger: Color = CoralRed,
  val dangerContainer: Color = CoralRedDark,
  val border: Color = StudioBorder,
  val elevatedSurface: Color = StudioSurfaceElevated,
  val codeSurface: Color = StudioObsidian,
)

val LocalStudioColors = staticCompositionLocalOf { StudioExtendedColors() }

private val DkEditsColorScheme = darkColorScheme(
  primary = ElectricCyan,
  onPrimary = StudioObsidian,
  primaryContainer = ElectricCyanDark,
  onPrimaryContainer = ElectricCyan,
  secondary = AmberGold,
  onSecondary = StudioObsidian,
  secondaryContainer = AmberGoldDark,
  onSecondaryContainer = AmberGold,
  tertiary = EmeraldMint,
  onTertiary = StudioObsidian,
  tertiaryContainer = EmeraldMintDark,
  onTertiaryContainer = EmeraldMint,
  error = CoralRed,
  onError = StudioObsidian,
  errorContainer = CoralRedDark,
  onErrorContainer = CoralRed,
  background = StudioObsidian,
  onBackground = StudioTextPrimary,
  surface = StudioSurface,
  onSurface = StudioTextPrimary,
  surfaceVariant = StudioSurfaceVariant,
  onSurfaceVariant = StudioTextSecondary,
  outline = StudioBorder,
  outlineVariant = StudioBorder,
)

private val DkEditsShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
)

@Composable
fun DkEditsApiTheme(
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalStudioColors provides StudioExtendedColors()) {
    MaterialTheme(
      colorScheme = DkEditsColorScheme,
      typography = DkEditsTypography,
      shapes = DkEditsShapes,
      content = content,
    )
  }
}
