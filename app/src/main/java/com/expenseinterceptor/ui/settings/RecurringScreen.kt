package com.expenseinterceptor.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expenseinterceptor.domain.usecase.RecurringPayment
import com.expenseinterceptor.ui.components.EmptyMessage
import com.expenseinterceptor.ui.components.GlassScaffold
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.LocalBarInset
import com.expenseinterceptor.ui.components.RowDivider
import com.expenseinterceptor.ui.components.SectionFooter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Monthly payments found in the saved transactions, with when the next one is due. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(viewModel: RecurringViewModel = hiltViewModel()) {
  val payments by viewModel.payments.collectAsState()
  val day = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

  GlassScaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      MediumTopAppBar(
        title = { Text("Repeat payments", fontWeight = FontWeight.Bold) },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
          ),
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding =
        PaddingValues(
          top = padding.calculateTopPadding(),
          bottom = 24.dp + LocalBarInset.current,
        ),
    ) {
      // Null while still being worked out: say nothing rather than "none".
      val list = payments ?: return@LazyColumn
      if (list.isEmpty()) {
        item {
          EmptyMessage(
            Icons.Default.Autorenew,
            "No repeat payments found yet",
            "Rent, EMIs and subscriptions show here after three payments about a month apart.",
          )
        }
      } else {
        item {
          GroupCard {
            list.forEachIndexed { index, payment ->
              if (index > 0) RowDivider()
              RecurringRow(payment, day)
            }
          }
        }
        item {
          SectionFooter(
            "Payments to the same merchant, about the same amount, roughly every month, seen at " +
              "least three times."
          )
        }
      }
    }
  }
}

@Composable
private fun RecurringRow(payment: RecurringPayment, day: SimpleDateFormat) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(payment.merchant, style = MaterialTheme.typography.titleMedium)
      Text(
        "Paid ${payment.count} times, " +
          if (payment.overdue) {
            "was due around ${day.format(Date(payment.nextExpected))}, not recorded yet"
          } else {
            "next due around ${day.format(Date(payment.nextExpected))}"
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      payment.amount.format(),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(start = 12.dp),
    )
  }
}
