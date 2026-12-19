package com.expenseinterceptor.ui.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.sms.IgnoreReason
import com.expenseinterceptor.domain.usecase.ScanItem
import com.expenseinterceptor.domain.usecase.ScanOutcome
import com.expenseinterceptor.ui.components.BackBar
import com.expenseinterceptor.ui.components.DateButton
import com.expenseinterceptor.ui.components.EmptyMessage
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.SectionFooter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanSmsScreen(viewModel: ScanViewModel, onClose: () -> Unit) {
  val uiState by viewModel.uiState.collectAsState()
  val haptics = LocalHapticFeedback.current
  Scaffold(
    topBar = { BackBar("Scan Old SMS", onClose) },
    bottomBar = {
      if (uiState.newCount > 0) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
          Button(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.Confirm)
              viewModel.saveSelected()
            },
            enabled = uiState.selected.isNotEmpty() && !uiState.saveInProgress,
            modifier =
              Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .heightIn(min = 52.dp)
          ) {
            if (uiState.saveInProgress) {
              CircularProgressIndicator(
                modifier = Modifier.padding(end = 8.dp).size(18.dp),
                strokeWidth = 2.dp
              )
            }
            Text(
              if (uiState.selected.isEmpty()) "Add selected"
              else "Add selected (${uiState.selected.size})"
            )
          }
        }
      }
    }
  ) { paddingValues ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(paddingValues),
      contentPadding = PaddingValues(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      item(key = "range") {
        GroupCard {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Date Range", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              DateButton(uiState.range.startMillis, viewModel::updateStartDate)
              DateButton(viewModel.lastDayMillis(), viewModel::updateEndDate)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = { viewModel.scan() },
              enabled = !uiState.isScanning,
              modifier = Modifier.fillMaxWidth()
            ) {
              if (uiState.isScanning) {
                CircularProgressIndicator(
                  modifier = Modifier.padding(end = 8.dp).size(18.dp),
                  strokeWidth = 2.dp
                )
              }
              Text("Scan")
            }
            uiState.scanError?.let {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
              )
            }
          }
        }
      }

      uiState.saveResult?.let { item(key = "saved") { SectionFooter(it) } }

      if (uiState.results.isEmpty()) {
        item(key = "empty") {
          EmptyMessage(
            Icons.Default.ManageSearch,
            "No results yet.",
            "Run a scan to see detected messages."
          )
        }
      } else {
        item(key = "count") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text =
                "${uiState.detectedCount} detected (${uiState.newCount} new) / " +
                  "${uiState.results.size} scanned",
              style = MaterialTheme.typography.titleSmall,
              modifier = Modifier.weight(1f)
            )
            if (uiState.newCount > 0) {
              TextButton(
                onClick = {
                  if (uiState.selected.size == uiState.newCount) viewModel.clearSelection()
                  else viewModel.selectAllNew()
                }
              ) {
                Text(if (uiState.selected.size == uiState.newCount) "Clear" else "Select all new")
              }
            }
          }
        }
        items(
          uiState.results,
          key = { "${it.sms.timestamp}-${it.sms.sender}-${it.sms.body.hashCode()}" }
        ) { item ->
          val key = (item.outcome as? ScanOutcome.Detected)?.dedupeKey
          val selected = key != null && key in uiState.selected
          ScanResultItem(
            item = item,
            selected = selected,
            onToggle = {
              haptics.performHapticFeedback(
                if (selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn
              )
              key?.let(viewModel::toggle)
            }
          )
        }
      }
    }
  }
}

private val SCAN_TIME_FORMAT: DateTimeFormatter =
  DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.getDefault())

@Composable
private fun ScanResultItem(item: ScanItem, selected: Boolean, onToggle: () -> Unit) {
  val detected = item.outcome as? ScanOutcome.Detected
  val statusColor =
    if (detected != null && !detected.alreadySaved) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    }
  val status =
    when (val outcome = item.outcome) {
      is ScanOutcome.Detected ->
        "Detected: ${outcome.transaction.amount.format()} at ${outcome.transaction.merchant}" +
          if (outcome.alreadySaved) " (already saved)" else ""
      is ScanOutcome.Skipped ->
        when (outcome.reason) {
          IgnoreReason.SENDER_NOT_ALLOWED -> "Sender not in your bank list"
          IgnoreReason.NOT_A_TRANSACTION -> "Not a transaction"
          IgnoreReason.AMOUNT_NOT_FOUND -> "Amount not found"
        }
    }

  val canPick = detected != null && !detected.alreadySaved
  Surface(
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceContainerLow,
    shape = MaterialTheme.shapes.large,
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 16.dp)
        .clip(MaterialTheme.shapes.large)
        .then(
          if (canPick) Modifier.toggleable(value = selected, onValueChange = { onToggle() })
          else Modifier
        )
  ) {
    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
      if (canPick) {
        Checkbox(checked = selected, onCheckedChange = null)
        Spacer(modifier = Modifier.width(8.dp))
      }
      Column(modifier = Modifier.weight(1f)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            text = item.sms.sender,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              SCAN_TIME_FORMAT.format(
                Instant.ofEpochMilli(item.sms.timestamp).atZone(ZoneId.systemDefault())
              ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = item.sms.body,
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 4,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = status, style = MaterialTheme.typography.bodySmall, color = statusColor)
      }
    }
  }
}
