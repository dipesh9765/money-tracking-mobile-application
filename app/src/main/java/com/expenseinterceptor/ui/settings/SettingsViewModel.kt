package com.expenseinterceptor.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.usecase.RecurringPayment
import com.expenseinterceptor.domain.usecase.RecurringPayments
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Own categories, trusted merchants, app lock and payment locations. */
@HiltViewModel
class SettingsViewModel @Inject constructor(private val settings: AppSettings) : ViewModel() {

  val categories: StateFlow<List<String>> = settings.customCategories
  val trusted: StateFlow<Map<String, String>> = settings.trusted
  val appLock: StateFlow<Boolean> = settings.appLock
  val saveLocation: StateFlow<Boolean> = settings.saveLocation

  private val _categoryInput = MutableStateFlow("")
  val categoryInput: StateFlow<String> = _categoryInput.asStateFlow()

  private val _categoryError = MutableStateFlow<String?>(null)
  val categoryError: StateFlow<String?> = _categoryError.asStateFlow()

  fun updateCategoryInput(text: String) {
    _categoryInput.value = text
    _categoryError.value = null
  }

  fun addCategory() {
    if (settings.addCategory(_categoryInput.value)) {
      _categoryInput.value = ""
    } else {
      _categoryError.value = "Enter a name that is not already a category"
    }
  }

  fun removeCategory(name: String) = settings.removeCategory(name)

  fun untrust(merchant: String) = settings.untrust(merchant)

  fun setAppLock(on: Boolean) = settings.setAppLock(on)

  fun setSaveLocation(on: Boolean) = settings.setSaveLocation(on)
}

/** Monthly payments found in the saved transactions. Null while they are being worked out. */
@HiltViewModel
class RecurringViewModel
@Inject
constructor(repository: ExpenseRepository, private val clock: Clock) : ViewModel() {

  val payments: StateFlow<List<RecurringPayment>?> =
    repository
      .observe(DateRange(0, Long.MAX_VALUE))
      .map { RecurringPayments.detect(it, clock.millis()) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

  private companion object {
    const val STOP_TIMEOUT_MS = 5_000L
  }
}
