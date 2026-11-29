package com.expenseinterceptor.ui.scan

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.DateRanges
import com.expenseinterceptor.domain.usecase.SaveScannedTransactions
import com.expenseinterceptor.domain.usecase.ScanItem
import com.expenseinterceptor.domain.usecase.ScanOutcome
import com.expenseinterceptor.domain.usecase.ScanSmsInbox
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
  val range: DateRange,
  val isScanning: Boolean = false,
  val scanError: String? = null,
  val results: List<ScanItem> = emptyList(),
  val saveInProgress: Boolean = false,
  val saveResult: String? = null,
  /** Fingerprints of the new messages the user has ticked. */
  val selected: Set<String> = emptySet(),
) {
  /** Messages that look like transactions and are not stored yet. */
  val newCount: Int
    get() = results.count { (it.outcome as? ScanOutcome.Detected)?.alreadySaved == false }

  /** Fingerprints of every new message, which is what "select all" ticks. */
  val newKeys: Set<String>
    get() =
      results
        .mapNotNull { (it.outcome as? ScanOutcome.Detected)?.takeUnless { d -> d.alreadySaved } }
        .map { it.dedupeKey }
        .toSet()

  val detectedCount: Int
    get() = results.count { it.outcome is ScanOutcome.Detected }
}

/** Backfills transactions from the SMS inbox for a chosen date range. */
@HiltViewModel
class ScanViewModel
@Inject
constructor(
  private val ranges: DateRanges,
  private val scanInbox: ScanSmsInbox,
  private val saveScanned: SaveScannedTransactions,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ScanUiState(range = ranges.currentMonth()))
  val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

  fun updateStartDate(dayMillis: Long) =
    _uiState.update {
      it.copy(
        range = ranges.spanningDays(dayMillis, lastDay(it.range)),
        results = emptyList(),
        selected = emptySet()
      )
    }

  fun updateEndDate(dayMillis: Long) =
    _uiState.update {
      it.copy(
        range = ranges.spanningDays(it.range.startMillis, dayMillis),
        results = emptyList(),
        selected = emptySet()
      )
    }

  fun lastDayMillis(): Long = lastDay(_uiState.value.range)

  fun scan() {
    if (_uiState.value.isScanning) return
    _uiState.update { it.copy(saveResult = null) }
    readInbox()
  }

  private fun readInbox() {
    val range = _uiState.value.range
    _uiState.update { it.copy(isScanning = true, scanError = null) }
    viewModelScope.launch {
      try {
        val results = scanInbox(range)
        _uiState.update { it.copy(isScanning = false, results = results) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: SecurityException) {
        Log.w(TAG, "SMS permission missing", e)
        _uiState.update {
          it.copy(isScanning = false, scanError = "Allow SMS access to scan the inbox")
        }
      }
    }
  }

  /** Ticks or unticks one new message. Messages that are not new cannot be ticked. */
  fun toggle(key: String) =
    _uiState.update { state ->
      if (key !in state.newKeys) state
      else
        state.copy(
          selected = if (key in state.selected) state.selected - key else state.selected + key
        )
    }

  fun selectAllNew() = _uiState.update { it.copy(selected = it.newKeys) }

  fun clearSelection() = _uiState.update { it.copy(selected = emptySet()) }

  /** Adds only the ticked messages. */
  fun saveSelected() {
    val state = _uiState.value
    val picked =
      state.results.filter { (it.outcome as? ScanOutcome.Detected)?.dedupeKey in state.selected }
    if (picked.isEmpty()) {
      _uiState.update { it.copy(saveResult = "Tick the messages you want to add") }
      return
    }
    _uiState.update { it.copy(saveInProgress = true, saveResult = null) }
    viewModelScope.launch {
      val saved = saveScanned(picked)
      val skipped =
        if (saved.skippedDuplicates > 0) ", ${saved.skippedDuplicates} already saved" else ""
      val noun = if (saved.saved == 1) "expense" else "expenses"
      _uiState.update {
        it.copy(
          saveInProgress = false,
          selected = emptySet(),
          saveResult = "Added ${saved.saved} $noun$skipped"
        )
      }
      readInbox()
    }
  }

  private companion object {
    const val TAG = "ScanViewModel"
  }

  private fun lastDay(range: DateRange): Long =
    maxOf(range.startMillis, range.endExclusiveMillis - 1)
}
