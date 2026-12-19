package com.expenseinterceptor.ui.quickadd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.SplitShares
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.port.LocationProvider
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.repository.SaveResult
import com.expenseinterceptor.domain.sms.SmsFingerprint
import com.expenseinterceptor.domain.sms.SmsParser
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the Quick Add screen. */
data class QuickAddUiState(
  val amount: String = "",
  val merchant: String = "",
  val category: String = ExpenseCategory.OTHER.displayName,
  /** True once the user picked a category, so a remembered one no longer replaces it. */
  val categoryChosen: Boolean = false,
  val title: String = "",
  val note: String = "",
  val photoPath: String? = null,
  val person: String = "",
  val account: String? = null,
  val latitude: Double? = null,
  val longitude: Double? = null,
  /** Save later payments to this merchant without asking. */
  val trustMerchant: Boolean = false,
  val originalSms: String = "",
  val bank: String = Expense.UNKNOWN_BANK,
  val type: TransactionType = TransactionType.DEBIT,
  val share: Share = Share.MINE,
  val myShare: String = "",
  val timestamp: Long = 0,
  val isSaving: Boolean = false,
  val isSaved: Boolean = false,
  val errorMessage: String? = null,
)

/** Categorises one detected transaction and saves it. */
@HiltViewModel
class QuickAddViewModel
@Inject
constructor(
  private val repository: ExpenseRepository,
  private val clock: Clock,
  private val settings: AppSettings,
  private val location: LocationProvider,
) : ViewModel() {

  private val _uiState = MutableStateFlow(QuickAddUiState())
  val uiState: StateFlow<QuickAddUiState> = _uiState.asStateFlow()

  /** Category names the user added, shown after the built-in ones. */
  val customCategories: StateFlow<List<String>> = settings.customCategories

  private var suggestion: Job? = null

  /** Fills the form from a notification. Calling it again replaces everything typed so far. */
  fun initialize(args: QuickAddArgs) {
    _uiState.value =
      QuickAddUiState(
        amount = Money.ofMinor(args.amountMinor).toPlainString(),
        merchant = args.merchant,
        originalSms = args.originalSms,
        bank = args.bank.ifBlank { Expense.UNKNOWN_BANK },
        type = args.type,
        timestamp = args.timestamp,
        account = args.account,
        latitude = args.latitude,
        longitude = args.longitude,
      )
    // The phone is still near the shop for a few minutes after the SMS; later it would mislead.
    if (args.latitude == null && clock.millis() - args.timestamp <= RECENT_MILLIS) {
      location.current()?.let { here ->
        _uiState.update { it.copy(latitude = here.latitude, longitude = here.longitude) }
      }
    }
    suggestCategory(args.merchant)
  }

  /** Clears the form for a transaction typed in by hand. */
  fun reset() {
    suggestion?.cancel()
    _uiState.value = QuickAddUiState()
  }

  fun updateAmount(amount: String) {
    if (AMOUNT_INPUT.matches(amount)) {
      _uiState.update { it.copy(amount = amount, errorMessage = null) }
    }
  }

  fun updateMerchant(merchant: String) {
    _uiState.update { it.copy(merchant = merchant, errorMessage = null) }
    suggestCategory(merchant)
  }

  fun updateCategory(category: String) =
    _uiState.update { it.copy(category = category, categoryChosen = true) }

  fun updateTitle(title: String) = _uiState.update { it.copy(title = title) }

  fun updateNote(note: String) = _uiState.update { it.copy(note = note) }

  fun updatePhoto(photoPath: String?) = _uiState.update { it.copy(photoPath = photoPath) }

  fun updatePerson(person: String) = _uiState.update { it.copy(person = person) }

  fun updateTrust(trust: Boolean) = _uiState.update { it.copy(trustMerchant = trust) }

  fun updateShare(share: Share) = _uiState.update { it.copy(share = share, errorMessage = null) }

  fun updateMyShare(text: String) = _uiState.update { it.copy(myShare = text, errorMessage = null) }

  fun saveExpense() {
    val state = _uiState.value
    if (state.isSaving) return
    val amount = Money.parse(state.amount)?.takeIf { it.isPositive }
    if (amount == null) return fail("Please enter a valid amount")
    if (state.merchant.isBlank()) return fail("Please enter a merchant/description")
    val share = state.share.takeIf { it.allowedFor(state.type) } ?: Share.MINE
    val myShare =
      if (share == Share.SPLIT) SplitShares.ownPart(state.myShare, state.person, amount) else null
    if (share == Share.SPLIT && myShare == null) {
      return fail(SplitShares.error(state.person))
    }
    _uiState.update { it.copy(isSaving = true, errorMessage = null) }

    viewModelScope.launch {
      val manual = state.timestamp <= 0
      val timestamp = if (manual) clock.millis() else state.timestamp
      // Typed in on the spot, so the phone is where the payment is being made.
      val here = if (manual && state.latitude == null) location.current() else null
      val sms = state.originalSms.takeIf { it.isNotEmpty() }
      val expense =
        Expense(
          amount = amount,
          merchant = state.merchant.trim(),
          category = state.category,
          timestamp = timestamp,
          type = state.type,
          bank = state.bank.ifBlank { Expense.UNKNOWN_BANK },
          title = state.title.trim().ifEmpty { null },
          originalSms = sms,
          dedupeKey = sms?.let { SmsFingerprint.of(it, timestamp) },
          share = share,
          myShare = myShare,
          person = state.person.trim().takeIf { share != Share.MINE && it.isNotEmpty() },
          account = state.account,
          note = state.note.trim().ifEmpty { null },
          photoPath = state.photoPath,
          latitude = state.latitude ?: here?.latitude,
          longitude = state.longitude ?: here?.longitude,
        )
      when (repository.save(expense)) {
        is SaveResult.Saved -> {
          if (state.trustMerchant) trust(expense)
          _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
        SaveResult.Duplicate ->
          _uiState.update {
            it.copy(isSaving = false, errorMessage = "This message is already recorded")
          }
      }
    }
  }

  /** Later debits from this merchant are saved without asking, if it names one payee. */
  private fun trust(expense: Expense) {
    if (!expense.isCredit && SmsParser.namesAPayee(expense.merchant)) {
      settings.trust(expense.merchant, expense.category)
    }
  }

  /** Fills in the category last used for this merchant, unless the user has chosen one. */
  private fun suggestCategory(merchant: String) {
    suggestion?.cancel()
    if (!SmsParser.namesAPayee(merchant)) return
    suggestion =
      viewModelScope.launch {
        val remembered = repository.lastCategoryFor(merchant.trim()) ?: return@launch
        _uiState.update {
          if (it.categoryChosen || it.merchant != merchant) it else it.copy(category = remembered)
        }
      }
  }

  private fun fail(message: String) = _uiState.update { it.copy(errorMessage = message) }

  private companion object {
    val AMOUNT_INPUT = Regex("""^\d{0,12}(\.\d{0,2})?$""")
    const val RECENT_MILLIS = 10 * 60 * 1000L
  }
}
