package com.expenseinterceptor.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.expenseinterceptor.domain.model.ExpenseCategory

// White cards on a grouped gray page (deep blue-gray in dark), a vivid indigo for actions and the
// Spent card, amber for money owed to the user, green for money in, and a saturated colour for each
// category. Money out stays in the text colour. See docs/DESIGN.md. Theme.kt maps these onto the
// Material roles.
val PageLight = Color(0xFFF2F2F7)
val CardLight = Color(0xFFFFFFFF)
val FillLight = Color(0xFFEDEDF3)
val Fill2Light = Color(0xFFE5E5EC)
val InkLight = Color(0xFF0B0B14)
val InkSoftLight = Color(0xFF5F5F6B)
val EdgeLight = Color(0xFF8A8A96)
val LineLight = Color(0xFFE3E3EA)
val IndigoLight = Color(0xFF5B46F6)
val IndigoTintLight = Color(0xFFE6E2FF)
val OnIndigoTintLight = Color(0xFF1F1478)
val AmberLight = Color(0xFF8F5300)
val AmberTintLight = Color(0xFFFFEDC2)
val OnAmberTintLight = Color(0xFF4D2F00)
val GainLight = Color(0xFF0A7A39)
val ErrorLight = Color(0xFFD70015)
val ErrorTintLight = Color(0xFFFFE3E3)

val PageDark = Color(0xFF0F0F17)
val CardDark = Color(0xFF1C1C28)
val FillDark = Color(0xFF272736)
val Fill2Dark = Color(0xFF333345)
val InkDark = Color(0xFFF2F2F7)
val InkSoftDark = Color(0xFFB0B0BE)
val EdgeDark = Color(0xFF747484)
val LineDark = Color(0xFF30303F)
val IndigoDark = Color(0xFF9D92FF)
val OnIndigoDark = Color(0xFF15104A)
val IndigoTintDark = Color(0xFF342A9E)
val OnIndigoTintDark = Color(0xFFE6E2FF)
val AmberDark = Color(0xFFFFC53D)
val AmberTintDark = Color(0xFF433100)
val OnAmberTintDark = Color(0xFFFFE4A6)
val GainDark = Color(0xFF3DDC84)
val ErrorDark = Color(0xFFFF6961)
val ErrorTintDark = Color(0xFF5C1512)

/** Money in. */
@Composable fun creditColor(): Color = if (isSystemInDarkTheme()) GainDark else GainLight

/** What others owe the user. */
@Composable fun owedColor(): Color = MaterialTheme.colorScheme.tertiary

/** The filled card holding the Spent figure; white text sits on it in both themes. */
@Composable fun heroColor(): Color = if (isSystemInDarkTheme()) Color(0xFF4A37D6) else IndigoLight

/** Behind the Delete button revealed by swiping a row; white text sits on it. */
val DeleteRed = Color(0xFFD70015)

/**
 * A category's colours: [tint] behind a selected chip, [ink] for text and chip icons, [solid] for
 * the icon tile (white glyph) and the bar segment.
 */
data class CategoryStyle(val tint: Color, val ink: Color, val solid: Color)

@Composable
fun categoryStyle(category: ExpenseCategory): CategoryStyle {
  val dark = isSystemInDarkTheme()
  fun style(solid: Long, tintLight: Long, inkLight: Long, tintDark: Long, inkDark: Long) =
    if (dark) CategoryStyle(Color(tintDark), Color(inkDark), Color(solid))
    else CategoryStyle(Color(tintLight), Color(inkLight), Color(solid))
  return when (category) {
    ExpenseCategory.FOOD -> style(0xFFFF7A00, 0xFFFFE7D1, 0xFFA64500, 0xFF46260C, 0xFFFFA055)
    ExpenseCategory.BILLS -> style(0xFF8E52FF, 0xFFEEE5FF, 0xFF6326D9, 0xFF322060, 0xFFB899FF)
    ExpenseCategory.TRAVEL -> style(0xFF0A7AFF, 0xFFDCEBFF, 0xFF0056BF, 0xFF0E2C55, 0xFF6DB1FF)
    ExpenseCategory.SHOPPING -> style(0xFFF5286E, 0xFFFFE0EC, 0xFFB80F4F, 0xFF4F1430, 0xFFFF7AAB)
    ExpenseCategory.ENTERTAINMENT ->
      style(0xFF00A896, 0xFFD2F5F0, 0xFF006B60, 0xFF0A3D38, 0xFF43D9C8)
    ExpenseCategory.HEALTH -> style(0xFF1FA84F, 0xFFDAF5E2, 0xFF0A7A39, 0xFF10401F, 0xFF55DC85)
    ExpenseCategory.OTHER -> style(0xFF77778A, 0xFFE5E5EC, 0xFF53535F, 0xFF333345, 0xFFB0B0BE)
  }
}
