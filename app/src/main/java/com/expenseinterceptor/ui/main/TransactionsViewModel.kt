package com.expenseinterceptor.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.SplitShares
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.usecase.CategoryShare
import com.expenseinterceptor.domain.usecase.ExpenseSummary
import com.expenseinterceptor.domain.usecase.PersonOwed
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What was spent in the period before the one shown, for the "more than last month" line. */
data class PreviousPeriod(val title: String, val spent: Money)

/** What the Transactions tab shows for the selected range. */
data class TransactionsState(
  val range: DateRange,
  val rangeLabel: String,
  /** "March 2026" for a whole month, otherwise the date range. */
  val title: String,
  val expenses: List<Expense> = emptyList(),
  val summary: ExpenseSummary = ExpenseSummary.of(emptyList()),
  val query: String = "",
  /** What others owe the user across all dates, not just the range shown. */
  val owed: Money = Money.ZERO,
  /** True while the list shows every split, loan and repayment, whatever the dates. */
  val owedOnly: Boolean = false,
  /** Where the money went, largest first. */
  val categories: List<CategoryShare> = emptyList(),
  /** The period before this one, or null when it has no transactions or the owed view is open. */
  val previous: PreviousPeriod? = null,
  /** Who owes what, filled while [owedOnly] is true. */
  val owedByPerson: List<PersonOwed> = emptyList(),
)

data class EditExpenseState(
  val original: Expense,
  val merchant: String,
  val title: String,
  val category: String,
  val note: String,
  val person: String,
  val photoPath: String?,
  val bank: String,
  val type: TransactionType,
  val share: Share,
  val myShare: String,
  val isSaving: Boolean = false,
  val error: String? = null,
)

/** One-off messages for the UI. Events are consumed once, so they are never replayed. */
sealed interface TransactionsEvent {
  data class Message(val text: String) : TransactionsEvent

  /** Transactions were deleted; the UI offers to undo them all. */
  data class Deleted(val expenses: List<Expense>) : TransactionsEvent
}

// The edit form's one-line setters are what push the count over the limit.
@Suppress("TooManyFunctions")
@HiltViewModel
class TransactionsViewModel
@Inject
constructor(
  private val repository: ExpenseRepository,
  private val period: ReportingPeriod,
  settings: AppSettings,
) : ViewModel() {

  /** Category names the user added, shown after the built-in ones. */
  val customCategories: StateFlow<List<String>> = settings.customCategories

  private val query = MutableStateFlow("")
  private val owedOnly = MutableStateFlow(false)

  // The totals follow the search, so "how much on Swiggy" is one search away.
  val state: StateFlow<TransactionsState> = owedOnly.flatMapLatest(::view).whileShown()

  /** The owed view whatever tab is open, so its page is already filled when it slides into view. */
  val owedState: StateFlow<TransactionsState> = view(only = true).whileShown()

  private fun view(only: Boolean): Flow<TransactionsState> =
    combine(
      period.range.flatMapLatest { range ->
        // The owed view ignores the dates: money lent in February is still owed in March.
        repository.observe(if (only) EVERYTHING else range).map { rows ->
          Triple(
            range,
            only,
            if (only) rows.filter { it.share != Share.MINE && it.share != Share.REFUND } else rows
          )
        }
      },
      period.range.flatMapLatest { repository.observe(period.previous(it)) },
      query,
      repository.observeOwed(),
    ) { (range, only, all), previousRows, q, owed ->
      val list = all.filter { it.matches(q) }
      val before = previousRows.filter { it.matches(q) }
      TransactionsState(
        range = range,
        rangeLabel = period.label(range),
        title = period.title(range),
        expenses = list,
        summary = ExpenseSummary.of(list),
        query = q,
        owed = owed,
        owedOnly = only,
        categories = ExpenseSummary.byCategory(list),
        previous =
          if (only || before.isEmpty()) null
          else
            PreviousPeriod(period.title(period.previous(range)), ExpenseSummary.of(before).spent),
        owedByPerson = if (only) ExpenseSummary.owedByPerson(list) else emptyList(),
      )
    }

  private fun Flow<TransactionsState>.whileShown() =
    stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      TransactionsState(
        period.range.value,
        period.label(period.range.value),
        period.title(period.range.value),
      ),
    )

  private val _editState = MutableStateFlow<EditExpenseState?>(null)
  val editState: StateFlow<EditExpenseState?> = _editState.asStateFlow()

  private val _events = Channel<TransactionsEvent>(Channel.BUFFERED)
  val events: Flow<TransactionsEvent> = _events.receiveAsFlow()

  private val _selection = MutableStateFlow<Set<Long>?>(null)
  /** Ids picked for deletion, or null when the list is not being selected from. */
  val selection: StateFlow<Set<Long>?> = _selection.asStateFlow()

  fun startSelection(first: Long? = null) {
    _selection.value = setOfNotNull(first)
  }

  fun toggleSelection(id: Long) =
    _selection.update { it?.let { ids -> if (id in ids) ids - id else ids + id } }

  /** Picks every listed transaction, or none when all are already picked. */
  fun toggleSelectAll() {
    val listed = state.value.expenses.mapTo(mutableSetOf()) { it.id }
    _selection.update { it?.let { ids -> if (ids.containsAll(listed)) emptySet() else listed } }
  }

  fun endSelection() {
    _selection.value = null
  }

  fun search(text: String) {
    query.value = text
  }

  /** Shows every split, loan and repayment (true), or the normal month list (false). */
  fun showOwedOnly(only: Boolean) {
    if (owedOnly.value != only) endSelection()
    owedOnly.value = only
  }

  /** Previous (-1) or next (+1) month. */
  fun shiftMonth(delta: Int) {
    endSelection()
    owedOnly.value = false
    period.shiftMonth(delta)
  }

  /** Moves to the new month if the list was following the current one. */
  fun refreshPeriod() = period.refresh()

  fun updateStartDate(dayMillis: Long) = period.setStart(dayMillis)

  fun updateEndDate(dayMillis: Long) = period.setEnd(dayMillis)

  fun startEditing(expense: Expense) {
    _editState.value =
      EditExpenseState(
        original = expense,
        merchant = expense.merchant,
        title = expense.title.orEmpty(),
        // Scan rows start as Other; every other name is kept, even one that is no longer a chip.
        category =
          expense.category.takeUnless { it == ExpenseCategory.UNCATEGORIZED }
            ?: ExpenseCategory.OTHER.displayName,
        note = expense.note.orEmpty(),
        person = expense.person.orEmpty(),
        photoPath = expense.photoPath,
        bank = expense.bank,
        type = expense.type,
        share = expense.share,
        myShare = expense.myShare?.toPlainString().orEmpty(),
      )
  }

  fun dismissEditing() {
    _editState.value = null
  }

  fun updateEditMerchant(merchant: String) =
    _editState.update { it?.copy(merchant = merchant, error = null) }

  fun updateEditTitle(title: String) = _editState.update { it?.copy(title = title) }

  fun updateEditCategory(category: String) =
    _editState.update { it?.copy(category = category, error = null) }

  fun updateEditNote(note: String) = _editState.update { it?.copy(note = note) }

  fun updateEditPerson(person: String) = _editState.update { it?.copy(person = person) }

  fun updateEditPhoto(photoPath: String?) = _editState.update { it?.copy(photoPath = photoPath) }

  fun updateEditBank(bank: String) = _editState.update { it?.copy(bank = bank, error = null) }

  fun updateEditType(type: TransactionType) =
    _editState.update {
      it?.copy(
        type = type,
        share = it.share.takeIf { share -> share.allowedFor(type) } ?: Share.MINE,
        error = null,
      )
    }

  fun updateEditShare(share: Share) = _editState.update { it?.copy(share = share, error = null) }

  fun updateEditMyShare(text: String) = _editState.update { it?.copy(myShare = text, error = null) }

  fun saveEditedExpense() {
    val edit = _editState.value ?: return
    if (edit.isSaving) return
    if (edit.merchant.isBlank()) {
      _editState.value = edit.copy(error = "Please enter a merchant/description")
      return
    }
    val myShare =
      if (edit.share == Share.SPLIT)
        SplitShares.ownPart(edit.myShare, edit.person, edit.original.amount)
      else null
    if (edit.share == Share.SPLIT && myShare == null) {
      _editState.value = edit.copy(error = SplitShares.error(edit.person))
      return
    }
    _editState.value = edit.copy(isSaving = true, error = null)
    viewModelScope.launch {
      val updated =
        edit.original.copy(
          merchant = edit.merchant.trim(),
          title = edit.title.trim().ifEmpty { null },
          category = edit.category,
          note = edit.note.trim().ifEmpty { null },
          person = edit.person.trim().takeIf { edit.share != Share.MINE && it.isNotEmpty() },
          photoPath = edit.photoPath,
          bank = edit.bank.trim().ifBlank { Expense.UNKNOWN_BANK },
          type = edit.type,
          share = edit.share,
          myShare = myShare,
        )
      repository.update(updated)
      _editState.value = null
      _events.send(TransactionsEvent.Message("Expense updated"))
    }
  }

  fun deleteExpense(expense: Expense) = delete(listOf(expense))

  /** Deletes the picked rows that are listed; a row hidden by the search is left alone. */
  fun deleteSelected() {
    val picked = _selection.value ?: return
    endSelection()
    delete(state.value.expenses.filter { it.id in picked })
  }

  private fun delete(expenses: List<Expense>) {
    if (expenses.isEmpty()) return
    viewModelScope.launch {
      repository.delete(expenses.map { it.id })
      _events.send(TransactionsEvent.Deleted(expenses))
    }
  }

  /** Puts deleted expenses back (the Undo action). */
  fun restore(expenses: List<Expense>) {
    viewModelScope.launch {
      repository.restore(expenses)
      val text =
        if (expenses.size == 1) "Transaction restored" else "${expenses.size} transactions restored"
      _events.send(TransactionsEvent.Message(text))
    }
  }

  fun deleteAllExpenses() {
    endSelection()
    viewModelScope.launch {
      repository.deleteAll()
      _events.send(TransactionsEvent.Message("Deleted all expenses"))
    }
  }

  private fun Expense.matches(q: String): Boolean =
    q.isBlank() ||
      listOf(
          merchant,
          title.orEmpty(),
          bank,
          category,
          account.orEmpty(),
          person.orEmpty(),
          note.orEmpty()
        )
        .any { it.contains(q.trim(), true) }

  private companion object {
    val EVERYTHING = DateRange(0, Long.MAX_VALUE)
    const val STOP_TIMEOUT_MS = 5_000L
  }
}
