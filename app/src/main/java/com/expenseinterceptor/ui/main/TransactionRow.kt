package com.expenseinterceptor.ui.main

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.ui.components.CategoryIconTile
import com.expenseinterceptor.ui.components.openInMaps
import com.expenseinterceptor.ui.theme.DeleteRed
import com.expenseinterceptor.ui.theme.creditColor
import com.expenseinterceptor.ui.theme.owedColor
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Formats an amount as Indian Rupee currency. */
internal fun formatCurrency(amount: Money): String = amount.format()

private fun formatTime(timestamp: Long): String =
  SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))

internal fun dayOf(timestamp: Long): LocalDate =
  Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()

internal fun dayLabel(day: LocalDate, today: LocalDate): String =
  when (day) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else ->
      day.format(
        DateTimeFormatter.ofPattern(
          if (day.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy",
          Locale.getDefault()
        )
      )
  }

private val DELETE_WIDTH = 88.dp
private const val FLING = 600f

/**
 * One transaction. Tap edits; press and hold starts selecting; swipe left uncovers Delete, which is
 * a separate tap, so a stray swipe removes nothing. While [selecting], a tap picks the row.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TransactionRow(
  expense: Expense,
  selecting: Boolean,
  picked: Boolean,
  swipedOpen: Boolean,
  onSwipe: (Boolean) -> Unit,
  onClick: () -> Unit,
  onHold: () -> Unit,
  onDelete: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val width = with(LocalDensity.current) { DELETE_WIDTH.toPx() }
  val offset = remember { Animatable(0f) }
  val uncovered by remember { derivedStateOf { offset.value < 0f } }
  val open = swipedOpen && !selecting
  LaunchedEffect(open) { offset.animateTo(if (open) -width else 0f) }

  Box {
    if (uncovered) {
      Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
        Box(
          modifier =
            Modifier.width(DELETE_WIDTH)
              .fillMaxHeight()
              .background(DeleteRed)
              .clickable(onClick = onDelete),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
        }
      }
    }
    RowContent(
      expense = expense,
      selecting = selecting,
      picked = picked,
      modifier =
        Modifier.offset { IntOffset(offset.value.roundToInt(), 0) }
          .draggable(
            orientation = Orientation.Horizontal,
            enabled = !selecting,
            state =
              rememberDraggableState { delta ->
                scope.launch { offset.snapTo((offset.value + delta).coerceIn(-width, 0f)) }
              },
            onDragStopped = { velocity ->
              val stayOpen = velocity < -FLING || (velocity <= FLING && offset.value < -width / 2)
              if (stayOpen && !swipedOpen) {
                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
              }
              onSwipe(stayOpen)
              offset.animateTo(if (stayOpen) -width else 0f)
            },
          )
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .combinedClickable(
            onClick = {
              if (selecting) {
                haptics.performHapticFeedback(
                  if (picked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
                )
              }
              if (open) onSwipe(false) else onClick()
            },
            onLongClick = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onHold()
            },
          )
          .semantics {
            if (selecting) {
              selected = picked
            } else {
              customActions =
                listOf(
                  CustomAccessibilityAction("Delete") {
                    onDelete()
                    true
                  }
                )
            }
          }
    )
  }
}

@Composable
private fun RowContent(expense: Expense, selecting: Boolean, picked: Boolean, modifier: Modifier) {
  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AnimatedVisibility(visible = selecting) {
      Icon(
        if (picked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(end = 12.dp).size(24.dp)
      )
    }
    CategoryIconTile(ExpenseCategory.fromDisplayName(expense.category))
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = expense.title ?: expense.merchant,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text =
          buildString {
            append("${expense.category}, ${formatTime(expense.timestamp)}")
            expense.account?.let { append(", A/c $it") }
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      shareLabel(expense)?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = owedColor())
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Credits carry a sign so money in is not told apart by colour alone.
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text =
          if (expense.isCredit) "+${formatCurrency(expense.amount)}"
          else formatCurrency(expense.amount),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (expense.isCredit) creditColor() else MaterialTheme.colorScheme.onSurface
      )
    }

    if (!selecting) PlaceIcon(expense)
  }
}

@Composable
private fun PlaceIcon(expense: Expense) {
  val latitude = expense.latitude ?: return
  val longitude = expense.longitude ?: return
  val context = LocalContext.current
  IconButton(
    onClick = {
      if (!openInMaps(context, latitude, longitude, expense.merchant)) {
        Toast.makeText(context, "No map app found", Toast.LENGTH_SHORT).show()
      }
    }
  ) {
    Icon(Icons.Default.Place, contentDescription = "Show where you paid on the map")
  }
}

/** What the row says when it is not the user's own spending. */
private fun shareLabel(expense: Expense): String? =
  when (expense.share) {
    Share.MINE -> null
    Share.SPLIT -> "Split, your part ${formatCurrency(expense.counted)}"
    Share.LENT -> expense.person?.let { "Lent to $it" } ?: "Lent"
    Share.REPAYMENT -> expense.person?.let { "Repayment from $it" } ?: "Repayment"
    Share.REFUND -> "Refund"
  }
