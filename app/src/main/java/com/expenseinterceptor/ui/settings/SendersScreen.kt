package com.expenseinterceptor.ui.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expenseinterceptor.ui.components.BackBar
import com.expenseinterceptor.ui.components.FilledField
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.RowDivider
import com.expenseinterceptor.ui.components.SectionFooter
import com.expenseinterceptor.ui.components.SectionHeader

/**
 * Lets the user choose which SMS senders count as banks. Matching ignores case and the rotating
 * operator prefix, so `HDFCBK` matches `VM-HDFCBK-S`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendersScreen(onClose: () -> Unit, viewModel: SendersViewModel = hiltViewModel()) {
  val senders by viewModel.senders.collectAsState()
  val state by viewModel.state.collectAsState()

  Scaffold(topBar = { BackBar("Bank senders", onClose) }) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentPadding = PaddingValues(bottom = 24.dp),
    ) {
      item {
        GroupCard {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledField(
              value = state.input,
              onValueChange = viewModel::updateInput,
              label = "Sender id",
              modifier = Modifier.weight(1f),
            )
            Button(onClick = viewModel::add, modifier = Modifier.padding(start = 8.dp)) {
              Text("Add")
            }
          }
          state.message?.let {
            Text(
              it,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
          }
        }
      }
      item {
        SectionFooter(
          "Only SMS from these sender ids are read. Use the stable part of the id, for example " +
            "HDFCBK for VM-HDFCBK-S."
        )
      }
      item { SectionHeader("Senders") }
      item {
        GroupCard {
          senders.forEachIndexed { index, sender ->
            if (index > 0) RowDivider()
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                sender,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { viewModel.remove(sender) }) {
                Icon(
                  Icons.Default.RemoveCircle,
                  contentDescription = "Remove $sender",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
      item {
        TextButton(
          onClick = viewModel::resetToDefaults,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
          Text("Reset to defaults")
        }
      }
    }
  }
}
