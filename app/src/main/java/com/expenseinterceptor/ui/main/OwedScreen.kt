package com.expenseinterceptor.ui.main

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.usecase.ExpenseSummary
import com.expenseinterceptor.domain.usecase.PersonOwed
import com.expenseinterceptor.ui.components.EmptyMessage
import com.expenseinterceptor.ui.components.GlassScaffold
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.LocalBarInset
import com.expenseinterceptor.ui.components.RowDivider
import com.expenseinterceptor.ui.components.SearchField
import com.expenseinterceptor.ui.components.SectionHeader
import java.time.LocalDate

/** Who owes the user money, and every split, loan and repayment behind it, whatever the dates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OwedScreen(state: TransactionsState, actions: RowActions) {
  val viewModel = actions.viewModel
  val today = remember { LocalDate.now() }
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
  GlassScaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = { ListBar("Owed", state, actions.selection, viewModel, scrollBehavior) },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding =
        PaddingValues(
          top = padding.calculateTopPadding(),
          bottom = 24.dp + LocalBarInset.current,
        )
    ) {
      // The month list is still in the state for a moment after the tab is opened.
      if (!state.owedOnly) return@LazyColumn
      item(key = "search") {
        SearchField(state.query, viewModel::search, Modifier.padding(bottom = 12.dp))
      }
      item(key = "total") {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          shape = MaterialTheme.shapes.extraLarge,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text("Owed to you", style = MaterialTheme.typography.labelLarge)
            Text(formatCurrency(state.owed), style = MaterialTheme.typography.displayMedium)
            Text("All dates", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
      if (state.owedByPerson.isNotEmpty()) {
        item(key = "people-header") { SectionHeader("People") }
        item(key = "people") {
          GroupCard {
            state.owedByPerson.forEachIndexed { index, person ->
              if (index > 0) RowDivider()
              PersonRow(person)
            }
          }
        }
      }
      if (state.expenses.isEmpty()) {
        item(key = "empty") {
          EmptyMessage(
            Icons.Default.Group,
            if (state.query.isNotBlank()) "Nothing matches your search" else "Nobody owes you",
            "Mark a payment as Split or Lent and it shows here until it is paid back."
          )
        }
      } else {
        transactionDays(state, today, actions)
      }
    }
  }
}

/** One person, with a button that shares a reminder message. */
@Composable
private fun PersonRow(owed: PersonOwed) {
  val context = LocalContext.current
  Row(
    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
      Text(owed.name, style = MaterialTheme.typography.bodyLarge)
      Text(
        if (owed.amount.isPositive) formatCurrency(owed.amount)
        else "${formatCurrency(-owed.amount)} repaid beyond what is listed",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
    // A person with no name has nobody to remind.
    if (owed.name != ExpenseSummary.UNNAMED && owed.amount.isPositive) {
      TextButton(
        onClick = {
          val text =
            "Hi ${owed.name}, a reminder that you owe me ${formatCurrency(owed.amount)}. Thanks!"
          val send =
            Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
          context.startActivity(Intent.createChooser(send, "Remind ${owed.name}"))
        }
      ) {
        Text("Remind")
      }
    }
  }
}
