package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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
  dynamicColor: Boolean = true,
  accentOverride: Color? = null,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val baseScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      if (darkTheme) {
        dynamic.copy(
          background = CleanBackgroundDark,
          surface = CleanSurfaceDark,
        )
      } else {
        dynamic.copy(
          background = CleanBackgroundLight,
          surface = CleanSurfaceLight,
        )
      }
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  val finalScheme = if (accentOverride != null) {
    baseScheme.copy(primary = accentOverride)
  } else {
    baseScheme
  }

  MaterialTheme(
    colorScheme = finalScheme,
    typography = AppTypography,
    content = content,
  )
}
