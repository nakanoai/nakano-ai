package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
  primary = SakuraPrimaryLight,
  onPrimary = Color.White,
  background = CleanBackgroundLight,
  onBackground = CleanOnSurfaceLight,
  surface = CleanSurfaceLight,
  onSurface = CleanOnSurfaceLight,
  surfaceVariant = CleanSurfaceHighLight,
  onSurfaceVariant = CleanOnSurfaceVariantLight,
  surfaceContainerLow = CleanSurfaceLowLight,
  surfaceContainer = CleanSurfaceContainerLight,
  surfaceContainerHigh = CleanSurfaceHighLight,
  outline = CleanOutlineLight,
)

private val DarkColorScheme = darkColorScheme(
  primary = SakuraPrimaryDark,
  onPrimary = Color(0xFF3E001A),
  background = CleanBackgroundDark,
  onBackground = CleanOnSurfaceDark,
  surface = CleanSurfaceDark,
  onSurface = CleanOnSurfaceDark,
  surfaceVariant = CleanSurfaceHighDark,
  onSurfaceVariant = CleanOnSurfaceVariantDark,
  surfaceContainerLow = CleanSurfaceLowDark,
  surfaceContainer = CleanSurfaceContainerDark,
  surfaceContainerHigh = CleanSurfaceHighDark,
  outline = CleanOutlineDark,
)

@Composable
fun NakanoChatTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  accentOverride: Color? = null,
  content: @Composable () -> Unit,
) {
  val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  val finalScheme = if (accentOverride != null) {
    baseScheme.copy(
      primary = accentOverride,
      onPrimary = Color.White,
    )
  } else {
    baseScheme
  }

  MaterialTheme(
    colorScheme = finalScheme,
    typography = AppTypography,
    content = content,
  )
}
