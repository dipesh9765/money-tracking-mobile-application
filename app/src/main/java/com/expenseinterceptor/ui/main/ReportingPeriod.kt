package com.expenseinterceptor.ui.main

import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.DateRanges
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The date range shared by the transaction list and exports, so an export covers what the list
 * shows. Starts as the current month.
 */
@Singleton
class ReportingPeriod @Inject constructor(private val ranges: DateRanges) {

  private val _range = MutableStateFlow(ranges.currentMonth())
  val range: StateFlow<DateRange> = _range.asStateFlow()

  private var followsToday = true

  /** Moves on to a new month if the range shown was the current one. */
  fun refresh() {
    if (followsToday) _range.value = ranges.currentMonth()
  }

  private fun choose(range: DateRange) {
    _range.value = range
    followsToday = range == ranges.currentMonth()
  }

  /** Moves the first day. [dayMillis] is any instant on the chosen day. */
  fun setStart(dayMillis: Long) {
    choose(ranges.spanningDays(dayMillis, lastDayMillis()))
  }

  /** Moves the last day (inclusive). [dayMillis] is any instant on the chosen day. */
  fun setEnd(dayMillis: Long) {
    choose(ranges.spanningDays(_range.value.startMillis, dayMillis))
  }

  /** Moves to the previous (-1) or next (+1) calendar month. */
  fun shiftMonth(delta: Int) {
    choose(ranges.shiftMonth(_range.value, delta))
  }

  fun previous(range: DateRange): DateRange = ranges.previous(range)

  fun label(range: DateRange): String = ranges.label(range)

  fun title(range: DateRange): String = ranges.title(range)

  /** The last instant that is still inside the range, which the pickers show as the end date. */
  fun lastDayMillis(): Long = maxOf(_range.value.startMillis, _range.value.endExclusiveMillis - 1)
}
