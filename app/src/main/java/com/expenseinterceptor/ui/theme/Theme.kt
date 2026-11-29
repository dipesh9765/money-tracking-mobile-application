package com.expenseinterceptor.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme =
  lightColorScheme(
    primary = IndigoLight,
    onPrimary = Color.White,
    primaryContainer = IndigoTintLight,
    onPrimaryContainer = OnIndigoTintLight,
    secondary = InkSoftLight,
    onSecondary = Color.White,
    secondaryContainer = IndigoTintLight,
    onSecondaryContainer = OnIndigoTintLight,
    tertiary = AmberLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberTintLight,
    onTertiaryContainer = OnAmberTintLight,
    background = SurfaceLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = Container2Light,
    onSurfaceVariant = InkSoftLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = Container1Light,
    surfaceContainer = Container2Light,
    surfaceContainerHigh = Container3Light,
    surfaceContainerHighest = Container4Light,
    outline = EdgeLight,
    outlineVariant = LineLight,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorTintLight,
    onErrorContainer = ErrorLight
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = IndigoDark,
    onPrimary = OnIndigoDark,
    primaryContainer = IndigoTintDark,
    onPrimaryContainer = OnIndigoTintDark,
    secondary = InkSoftDark,
    onSecondary = OnIndigoDark,
    secondaryContainer = IndigoTintDark,
    onSecondaryContainer = OnIndigoTintDark,
    tertiary = AmberDark,
    onTertiary = OnAmberTintLight,
    tertiaryContainer = AmberTintDark,
    onTertiaryContainer = OnAmberTintDark,
    background = SurfaceDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = Container2Dark,
    onSurfaceVariant = InkSoftDark,
    surfaceContainerLowest = SurfaceDark,
    surfaceContainerLow = Container1Dark,
    surfaceContainer = Container2Dark,
    surfaceContainerHigh = Container3Dark,
    surfaceContainerHighest = Container4Dark,
    outline = EdgeDark,
    outlineVariant = LineDark,
    error = ErrorDark,
    onError = OnIndigoDark,
    errorContainer = ErrorTintDark,
    onErrorContainer = ErrorDark
  )

// Radii grow with the size of the surface: fields and rows, then buttons and dialogs, then sheets.
private val AppShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
  )

@Composable
fun ExpenseInterceptorTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as Activity).window
      WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = !darkTheme
        isAppearanceLightNavigationBars = !darkTheme
      }
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = AppShapes,
    content = content
  )
}
