package com.expenseinterceptor.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.usecase.CategoryShare
import com.expenseinterceptor.ui.components.EmptyMessage
import com.expenseinterceptor.ui.components.GlassScaffold
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.LocalBarInset
import com.expenseinterceptor.ui.components.SearchField
import com.expenseinterceptor.ui.components.gloss
import com.expenseinterceptor.ui.theme.categoryStyle
import com.expenseinterceptor.ui.theme.heroColor
import java.time.LocalDate
import kotlin.math.abs

private const val MIN_SEGMENT = 0.02f
private const val LEGEND_ITEMS = 3
private const val PERCENT = 100

/** The first tab: the month's figure, where it went, what is owed, and the day-by-day list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionsScreen(
  state: TransactionsState,
  actions: RowActions,
  isPreparingShare: Boolean,
  onShare: () -> Unit,
  onRange: () -> Unit,
  onOwed: () -> Unit,
  onAdd: () -> Unit,
) {
  val viewModel = actions.viewModel
  val haptics = LocalHapticFeedback.current
  val today = remember { LocalDate.now() }
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  GlassScaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      ListBar("Transactions", state, actions.selection, viewModel, scrollBehavior) {
        IconButton(onClick = onShare) {
          if (isPreparingShare) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
          } else {
            Icon(
              Icons.Default.IosShare,
              contentDescription = "Share or export",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }
      }
    },
    floatingActionButton = {
      if (actions.selection == null) {
        FloatingActionButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
            onAdd()
          },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
          Icon(Icons.Default.Add, contentDescription = "Add transaction")
        }
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      // Room for the add button under the last row.
      contentPadding =
        PaddingValues(
          top = padding.calculateTopPadding(),
          bottom = 96.dp + LocalBarInset.current,
        )
    ) {
      item(key = "search") {
        SearchField(state.query, viewModel::search, Modifier.padding(bottom = 12.dp))
      }
      item(key = "figures") { SpentCard(state, viewModel::shiftMonth, onRange) }
      if (state.categories.isNotEmpty()) {
        item(key = "categories") { CategoryCard(state.categories) }
      }
      if (state.owed.isPositive) {
        item(key = "owed") { OwedCard(state.owed, onOwed) }
      }
      if (state.expenses.isEmpty()) {
        item(key = "empty") {
          if (state.query.isNotBlank()) {
            EmptyMessage(
              Icons.Default.SearchOff,
              "Nothing matches your search",
              "Clear the search or widen the dates."
            )
          } else {
            EmptyMessage(
              Icons.AutoMirrored.Filled.ReceiptLong,
              "No transactions in this period",
              "Bank SMS you receive from now on are added here. To add older ones, use " +
                "Scan Old SMS in Settings."
            ) {
              Button(onClick = onAdd) { Text("Add a transaction") }
            }
          }
        }
      } else {
        transactionDays(state, today, actions)
      }
    }
  }
}

/** The headline number, with the month it is for and arrows to the months around it. */
@Composable
private fun SpentCard(state: TransactionsState, onShift: (Int) -> Unit, onRange: () -> Unit) {
  val haptics = LocalHapticFeedback.current
  fun shift(delta: Int) {
    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    onShift(delta)
  }
  Surface(
    color = heroColor(),
    contentColor = Color.White,
    shape = RoundedCornerShape(28.dp),
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 16.dp)
        .gloss(RoundedCornerShape(28.dp))
        .swipeMonths { shift(it) }
  ) {
    // The new month comes in from the side the finger pulled it from.
    AnimatedContent(
      targetState = state,
      contentKey = { it.range },
      transitionSpec = {
        val side = if (targetState.range.startMillis > initialState.range.startMillis) 1 else -1
        slideInHorizontally { side * it } + fadeIn() togetherWith
          slideOutHorizontally { -side * it } + fadeOut()
      },
      label = "month",
    ) { shown ->
      Column(
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = { shift(-1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
          }
          TextButton(onClick = onRange, modifier = Modifier.weight(1f)) {
            Text(shown.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
          }
          IconButton(onClick = { shift(1) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
          }
        }
        Text("Spent", style = MaterialTheme.typography.labelLarge)
        Text(
          formatCurrency(shown.summary.spent),
          style = MaterialTheme.typography.displayMedium,
          textAlign = TextAlign.Center
        )
        val count = shown.summary.count
        Text(
          buildString {
            append(if (count == 1) "1 transaction" else "$count transactions")
            if (shown.summary.received > Money.ZERO) {
              append(", ${formatCurrency(shown.summary.received)} received")
            }
          },
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center
        )
        shown.previous?.let {
          Text(
            compareText(shown.summary.spent, it),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
          )
        }
      }
    }
  }
}

/** Dragging left goes to the next month and right to the one before, as pages do. */
@Composable
private fun Modifier.swipeMonths(onShift: (Int) -> Unit): Modifier {
  val shift by rememberUpdatedState(onShift)
  return pointerInput(Unit) {
    var dragged = 0f
    detectHorizontalDragGestures(
      onDragStart = { dragged = 0f },
      onDragEnd = { if (abs(dragged) > SWIPE.toPx()) shift(if (dragged < 0) 1 else -1) },
    ) { change, amount ->
      change.consume()
      dragged += amount
    }
  }
}

private val SWIPE = 48.dp

/** One coloured segment per category, with the three largest named underneath. */
@Composable
private fun CategoryCard(categories: List<CategoryShare>) {
  GroupCard(modifier = Modifier.padding(top = 12.dp)) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
      ) {
        categories.forEach { part ->
          Box(
            modifier =
              Modifier.weight(part.share.coerceAtLeast(MIN_SEGMENT))
                .fillMaxSize()
                .background(categoryStyle(ExpenseCategory.fromDisplayName(part.category)).solid)
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        categories.take(LEGEND_ITEMS).forEach { part ->
          Text(
            "${part.category} ${percent(part.share)}",
            style = MaterialTheme.typography.labelLarge,
            color = categoryStyle(ExpenseCategory.fromDisplayName(part.category)).ink,
            maxLines = 1
          )
        }
      }
    }
  }
}

private fun percent(share: Float): String {
  val whole = (share * PERCENT).toInt()
  return if (whole == 0) "<1%" else "$whole%"
}

/** "₹2,300.00 more than October", or "the same as" when nothing changed. */
private fun compareText(spent: Money, previous: PreviousPeriod): String {
  val difference = spent - previous.spent
  return when {
    difference.isPositive -> "${formatCurrency(difference)} more than ${previous.title}"
    difference == Money.ZERO -> "Same as ${previous.title}"
    else -> "${formatCurrency(-difference)} less than ${previous.title}"
  }
}

/** What others owe the user; opens the Owed tab. */
@Composable
private fun OwedCard(owed: Money, onClick: () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    shape = MaterialTheme.shapes.large,
    modifier =
      Modifier.fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 12.dp)
        .gloss(MaterialTheme.shapes.large)
        .clickable(onClick = onClick)
  ) {
    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      Icon(Icons.Default.Group, contentDescription = null)
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        "${formatCurrency(owed)} owed to you",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.weight(1f)
      )
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
  }
}
