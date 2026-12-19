@file:Suppress("MatchingDeclarationName")

package com.expenseinterceptor.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.ui.components.RowDivider
import java.time.LocalDate

/** What a list needs to know to select, swipe and open its rows. */
internal data class RowActions(
  val selection: Set<Long>?,
  val swipedId: Long?,
  val onSwipe: (Long?) -> Unit,
  val viewModel: TransactionsViewModel,
)

/** The rows, one rounded card per day under its name. */
internal fun LazyListScope.transactionDays(
  state: TransactionsState,
  today: LocalDate,
  actions: RowActions,
) {
  state.expenses
    .groupBy { dayOf(it.timestamp) }
    .forEach { (day, rows) ->
      item(key = "day-$day", contentType = "day") {
        Text(
          dayLabel(day, today),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier =
            Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 8.dp)
        )
      }
      itemsIndexed(rows, key = { _, row -> row.id }, contentType = { _, _ -> "expense" }) {
        index,
        expense ->
        val top = if (index == 0) 20.dp else 0.dp
        val bottom = if (index == rows.lastIndex) 20.dp else 0.dp
        val viewModel = actions.viewModel
        val selecting = actions.selection != null
        Box(
          modifier =
            Modifier.animateItem()
              .padding(horizontal = 16.dp)
              .clip(RoundedCornerShape(top, top, bottom, bottom))
        ) {
          TransactionRow(
            expense = expense,
            selecting = selecting,
            picked = actions.selection?.contains(expense.id) == true,
            swipedOpen = actions.swipedId == expense.id,
            onSwipe = { open -> actions.onSwipe(expense.id.takeIf { open }) },
            onClick = {
              if (selecting) viewModel.toggleSelection(expense.id)
              else viewModel.startEditing(expense)
            },
            onHold = {
              actions.onSwipe(null)
              if (selecting) viewModel.toggleSelection(expense.id)
              else viewModel.startSelection(expense.id)
            },
            onDelete = {
              actions.onSwipe(null)
              viewModel.deleteExpense(expense)
            },
          )
          if (index > 0) RowDivider(start = 66)
        }
      }
    }
}

/**
 * The large title of a list tab. While selecting it shows the count, Cancel and Select all in place
 * of the usual [actions].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListBar(
  title: String,
  state: TransactionsState,
  selection: Set<Long>?,
  viewModel: TransactionsViewModel,
  scrollBehavior: TopAppBarScrollBehavior,
  actions: @Composable () -> Unit = {},
) {
  val picked = selection?.let { ids -> state.expenses.count { it.id in ids } }
  MediumTopAppBar(
    title = {
      Text(
        when (picked) {
          null -> title
          0 -> "Select items"
          else -> "$picked selected"
        },
        fontWeight = FontWeight.Bold
      )
    },
    navigationIcon = {
      if (picked != null) TextButton(onClick = viewModel::endSelection) { Text("Cancel") }
    },
    actions = {
      if (picked != null) {
        TextButton(onClick = viewModel::toggleSelectAll) {
          Text(if (picked == state.expenses.size) "Deselect all" else "Select all")
        }
      } else {
        actions()
        if (state.expenses.isNotEmpty()) {
          TextButton(onClick = { viewModel.startSelection() }) { Text("Select") }
        }
      }
    },
    colors =
      TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = MaterialTheme.colorScheme.background
      ),
    scrollBehavior = scrollBehavior,
  )
}
