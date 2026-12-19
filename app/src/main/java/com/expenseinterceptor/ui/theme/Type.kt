package com.expenseinterceptor.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

// The system sans, with tabular digits on figures so amounts line up down a list. No font files
// ship with the app. The large figure is bold, so it reads at a glance.
private val Base = Typography()

val Typography =
  Typography(
    displayLarge =
      Base.displayLarge.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    displayMedium =
      Base.displayMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
    displaySmall =
      Base.displaySmall.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium =
      Base.titleMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
  )
