package com.expenseinterceptor.ui.components

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp

// Frosted glass made with the platform's blur: one composable records what it draws, and another
// draws a blurred copy of the part behind itself.

/** What a pane of glass looks through. */
@Stable
class Glass(internal val content: GraphicsLayer) {
  internal var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGlass(): Glass {
  val layer = rememberGraphicsLayer()
  return remember(layer) { Glass(layer) }
}

/** Height covered by the floating tab bar, which lists scroll behind and must leave room for. */
val LocalBarInset = compositionLocalOf { 0.dp }

/** Records this content so [glass] laid over it can show it blurred. */
@Composable
fun Modifier.glassSource(glass: Glass): Modifier {
  val background = MaterialTheme.colorScheme.background
  return onGloballyPositioned { glass.origin = it.positionInRoot() }
    .drawWithContent {
      glass.content.record {
        drawRect(background)
        this@drawWithContent.drawContent()
      }
      drawLayer(glass.content)
    }
}

/**
 * A translucent, blurred pane over [glass]. Android 11 and older cannot blur, so the pane is nearly
 * solid there to keep its text readable.
 */
@Composable
fun Modifier.glass(
  glass: Glass,
  shape: Shape = RectangleShape,
  color: Color = MaterialTheme.colorScheme.surfaceContainer,
  shine: Boolean = true,
): Modifier {
  val blurred = rememberGraphicsLayer()
  var origin by remember { mutableStateOf(Offset.Zero) }
  val blurs = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val tint = color.copy(alpha = if (blurs) BLURRED_TINT else SOLID_TINT)
  return onGloballyPositioned { origin = it.positionInRoot() }
    .clip(shape)
    .drawBehind {
      if (blurs) {
        blurred.renderEffect = BlurEffect(BLUR.toPx(), BLUR.toPx(), TileMode.Clamp)
        blurred.record {
          translate(glass.origin.x - origin.x, glass.origin.y - origin.y) {
            drawLayer(glass.content)
          }
        }
        drawLayer(blurred)
      }
      drawRect(tint)
    }
    .then(if (shine) Modifier.gloss(shape) else Modifier)
}

/** The shine of glass: light falling on the top half and a bright upper edge. */
fun Modifier.gloss(shape: Shape): Modifier =
  clip(shape)
    .drawWithContent {
      drawContent()
      drawRect(Brush.verticalGradient(listOf(SHEEN, Color.Transparent), endY = size.height / 2))
    }
    .border(1.dp, Brush.verticalGradient(listOf(RIM_TOP, RIM_BOTTOM)), shape)

/**
 * A screen whose top bar is glass: the content runs the full height, so it scrolls behind the bar
 * and must pad itself by the values given.
 */
@Composable
fun GlassScaffold(
  topBar: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  floatingActionButton: @Composable () -> Unit = {},
  content: @Composable (PaddingValues) -> Unit,
) {
  val glass = rememberGlass()
  Scaffold(
    modifier = modifier,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      val page = MaterialTheme.colorScheme.background
      Box(Modifier.glass(glass, color = page, shine = false)) { topBar() }
    },
    floatingActionButton = {
      Box(Modifier.padding(bottom = LocalBarInset.current)) { floatingActionButton() }
    },
  ) { padding ->
    Box(Modifier.glassSource(glass)) { content(padding) }
  }
}

private val BLUR = 24.dp
private const val BLURRED_TINT = 0.68f
private const val SOLID_TINT = 0.96f
private val SHEEN = Color.White.copy(alpha = 0.07f)
private val RIM_TOP = Color.White.copy(alpha = 0.28f)
private val RIM_BOTTOM = Color.White.copy(alpha = 0.04f)
