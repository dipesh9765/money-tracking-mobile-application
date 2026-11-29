package com.expenseinterceptor.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.expenseinterceptor.domain.model.ExpenseCategory

// Bright indigo for actions, amber for money owed to the user, green for money in. Money out stays
// in the text colour: spending is the normal case, not an alarm. Surfaces are near white and near
// black. See docs/DESIGN.md. Theme.kt maps these onto the Material roles.
val SurfaceLight = Color(0xFFFFFFFF)
val Container1Light = Color(0xFFF7F8FA)
val Container2Light = Color(0xFFF1F3F6)
val Container3Light = Color(0xFFE9ECF1)
val Container4Light = Color(0xFFE1E5EB)
val InkLight = Color(0xFF111827)
val InkSoftLight = Color(0xFF5B6472)
val EdgeLight = Color(0xFF8A93A0)
val LineLight = Color(0xFFE3E6EB)
val IndigoLight = Color(0xFF4F46E5)
val IndigoTintLight = Color(0xFFE0E7FF)
val OnIndigoTintLight = Color(0xFF1E1B7A)
val AmberLight = Color(0xFF9A5B00)
val AmberTintLight = Color(0xFFFFF4D6)
val OnAmberTintLight = Color(0xFF5C3B00)
val GainLight = Color(0xFF15803D)
val ErrorLight = Color(0xFFB3261E)
val ErrorTintLight = Color(0xFFFBE4E2)
val BarLight = Color(0xFF111827)

val SurfaceDark = Color(0xFF111318)
val Container1Dark = Color(0xFF161A21)
val Container2Dark = Color(0xFF1A1D24)
val Container3Dark = Color(0xFF232832)
val Container4Dark = Color(0xFF2C323D)
val InkDark = Color(0xFFE7E9EE)
val InkSoftDark = Color(0xFFA3ABB7)
val EdgeDark = Color(0xFF6B7480)
val LineDark = Color(0xFF2A303A)
val IndigoDark = Color(0xFFA5A1FF)
val OnIndigoDark = Color(0xFF1B1A3A)
val IndigoTintDark = Color(0xFF2E2A8A)
val OnIndigoTintDark = Color(0xFFE0E0FF)
val AmberDark = Color(0xFFFFC857)
val AmberTintDark = Color(0xFF3A2A00)
val OnAmberTintDark = Color(0xFFFFE2A0)
val GainDark = Color(0xFF4ADE80)
val ErrorDark = Color(0xFFFFB4AB)
val ErrorTintDark = Color(0xFF601410)
val BarDark = Color(0xFF2C323D)

/** Money in. */
@Composable fun creditColor(): Color = if (isSystemInDarkTheme()) GainDark else GainLight

/** Money out is plain text; only money in is coloured. */
@Composable fun debitColor(): Color = MaterialTheme.colorScheme.onSurface

/** What others owe the user. */
@Composable fun owedColor(): Color = MaterialTheme.colorScheme.tertiary

/** The dark pill at the bottom of the list that holds search and add. */
@Composable fun floatingBarColor(): Color = if (isSystemInDarkTheme()) BarDark else BarLight

/** A category's colours: [tint] behind the icon, [ink] for the icon and the bar segment. */
data class CategoryStyle(val tint: Color, val ink: Color)

@Composable
fun categoryStyle(category: ExpenseCategory): CategoryStyle {
  val dark = isSystemInDarkTheme()
  return when (category) {
    ExpenseCategory.FOOD ->
      if (dark) CategoryStyle(Color(0xFF3D2314), Color(0xFFFB923C))
      else CategoryStyle(Color(0xFFFFE7D6), Color(0xFFC2410C))
    ExpenseCategory.BILLS ->
      if (dark) CategoryStyle(Color(0xFF2B2150), Color(0xFFA78BFA))
      else CategoryStyle(Color(0xFFEDE9FE), Color(0xFF6D28D9))
    ExpenseCategory.TRAVEL ->
      if (dark) CategoryStyle(Color(0xFF14284A), Color(0xFF60A5FA))
      else CategoryStyle(Color(0xFFDBEAFE), Color(0xFF1D4ED8))
    ExpenseCategory.SHOPPING ->
      if (dark) CategoryStyle(Color(0xFF45172F), Color(0xFFF472B6))
      else CategoryStyle(Color(0xFFFCE7F3), Color(0xFFBE185D))
    ExpenseCategory.ENTERTAINMENT ->
      if (dark) CategoryStyle(Color(0xFF0F3A3A), Color(0xFF2DD4BF))
      else CategoryStyle(Color(0xFFCCFBF1), Color(0xFF0F766E))
    ExpenseCategory.HEALTH ->
      if (dark) CategoryStyle(Color(0xFF123A24), Color(0xFF4ADE80))
      else CategoryStyle(Color(0xFFDCFCE7), Color(0xFF15803D))
    ExpenseCategory.OTHER ->
      if (dark) CategoryStyle(Color(0xFF2C323D), Color(0xFFA3ABB7))
      else CategoryStyle(Color(0xFFE9ECF1), Color(0xFF5B6472))
  }
}
