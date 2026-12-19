package com.expenseinterceptor.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.ui.components.Glass
import com.expenseinterceptor.ui.components.glass
import kotlin.math.roundToInt

/**
 * The bottom tabs, with one highlight that slides between them. [position] is the page being shown,
 * fractional while the pages are moving, so the highlight travels with them.
 */
@Composable
internal fun TabBar(glass: Glass, selected: Tab, position: () -> Float, onSelect: (Tab) -> Unit) {
  val shape = RoundedCornerShape(28.dp)
  Box(
    Modifier.navigationBarsPadding()
      .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
      .glass(glass, RoundedCornerShape(34.dp))
  ) {
    Box(Modifier.padding(6.dp)) {
      Box(Modifier.matchParentSize()) {
        Box(
          Modifier.fillMaxHeight()
            .fillMaxWidth(1f / Tab.entries.size)
            .layout { measurable, constraints ->
              val pill = measurable.measure(constraints)
              layout(pill.width, pill.height) {
                pill.placeRelative((position() * pill.width).roundToInt(), 0)
              }
            }
            .padding(horizontal = 4.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
        )
      }
      Row(Modifier.fillMaxWidth().selectableGroup()) {
        Tab.entries.forEach { item ->
          val color by
            animateColorAsState(
              if (item == selected) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
              label = "tab",
            )
          Column(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 60.dp)
                .clip(shape)
                .selectable(selected = item == selected, role = Role.Tab) { onSelect(item) }
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
          ) {
            Icon(item.icon, contentDescription = null, tint = color)
            Text(item.label, style = MaterialTheme.typography.labelMedium, color = color)
          }
        }
      }
    }
  }
}
