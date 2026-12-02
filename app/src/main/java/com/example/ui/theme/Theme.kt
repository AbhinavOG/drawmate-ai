package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

@Immutable
data class StudioExtendedColors(
  val notStartedBg: Color,
  val notStartedContent: Color,
  val inProgressBg: Color,
  val inProgressContent: Color,
  val completedBg: Color,
  val completedContent: Color,
  val canvasBackdrop: Color,
  val subtleDivider: Color,
  val ochreAccent: Color,
)

private val LightExtendedColors =
  StudioExtendedColors(
    notStartedBg = StudioParchment,
    notStartedContent = StudioGraphite,
    inProgressBg = StudioViridianContainer,
    inProgressContent = StudioViridianOnContainer,
    completedBg = StudioOliveContainer,
    completedContent = StudioOliveOnContainer,
    canvasBackdrop = Color(0xFFEDE8DF),
    subtleDivider = StudioHairlineLight,
    ochreAccent = StudioOchre,
  )

private val DarkExtendedColors =
  StudioExtendedColors(
    notStartedBg = StudioEaselDark,
    notStartedContent = StudioSilverpoint,
    inProgressBg = StudioViridianDarkContainer,
    inProgressContent = StudioViridianDarkOnContainer,
    completedBg = StudioOliveDarkContainer,
    completedContent = StudioOliveDarkOnContainer,
    canvasBackdrop = Color(0xFF0E0E0D),
    subtleDivider = StudioHairlineDark,
    ochreAccent = Color(0xFFDAA85C),
  )

val LocalStudioColors = staticCompositionLocalOf { LightExtendedColors }

private val LightStudioColorScheme =
  lightColorScheme(
    primary = StudioTerracotta,
    onPrimary = Color.White,
    primaryContainer = StudioTerracottaContainer,
    onPrimaryContainer = StudioTerracottaOnContainer,
    secondary = StudioViridian,
    onSecondary = Color.White,
    secondaryContainer = StudioViridianContainer,
    onSecondaryContainer = StudioViridianOnContainer,
    tertiary = StudioOlive,
    onTertiary = Color.White,
    tertiaryContainer = StudioOliveContainer,
    onTertiaryContainer = StudioOliveOnContainer,
    background = StudioPaper,
    onBackground = StudioInk,
    surface = StudioPureMat,
    onSurface = StudioInk,
    surfaceVariant = StudioLinen,
    onSurfaceVariant = StudioGraphite,
    surfaceContainerLow = StudioLinen,
    surfaceContainer = StudioParchment,
    surfaceContainerHigh = Color(0xFFE3DCD1),
    outline = StudioHairlineLight,
    outlineVariant = Color(0xFFE9E2D8),
    error = StudioCrimson,
    onError = Color.White,
    errorContainer = StudioCrimsonContainer,
    onErrorContainer = Color(0xFF4F1313),
  )

private val DarkStudioColorScheme =
  darkColorScheme(
    primary = StudioTerracottaDark,
    onPrimary = Color(0xFF2B1208),
    primaryContainer = StudioTerracottaDarkContainer,
    onPrimaryContainer = StudioTerracottaDarkOnContainer,
    secondary = StudioViridianDark,
    onSecondary = Color(0xFF102421),
    secondaryContainer = StudioViridianDarkContainer,
    onSecondaryContainer = StudioViridianDarkOnContainer,
    tertiary = StudioOliveDark,
    onTertiary = Color(0xFF112413),
    tertiaryContainer = StudioOliveDarkContainer,
    onTertiaryContainer = StudioOliveDarkOnContainer,
    background = StudioCharcoal,
    onBackground = StudioChalk,
    surface = StudioMatteSlate,
    onSurface = StudioChalk,
    surfaceVariant = StudioEaselDark,
    onSurfaceVariant = StudioSilverpoint,
    surfaceContainerLow = StudioMatteSlate,
    surfaceContainer = StudioEaselDark,
    surfaceContainerHigh = StudioEaselElevated,
    outline = StudioHairlineDark,
    outlineVariant = Color(0xFF2B2824),
    error = StudioCrimsonDark,
    onError = Color(0xFF3B1010),
    errorContainer = StudioCrimsonDarkContainer,
    onErrorContainer = Color(0xFFFAD8D8),
  )

val StudioShapes =
  Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun DrawMateTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val colorScheme = if (isDark) DarkStudioColorScheme else LightStudioColorScheme
  val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalStudioColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = StudioTypography,
      shapes = StudioShapes,
      content = content,
    )
  }
}
