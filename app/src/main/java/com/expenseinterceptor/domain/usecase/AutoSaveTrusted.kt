package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.port.AutoSave
import com.expenseinterceptor.domain.port.DetectedTransaction
import com.expenseinterceptor.domain.port.ExpenseNotifier
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.sms.SmsFingerprint
import com.expenseinterceptor.domain.sms.SmsParser
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Saves a debit from a merchant the user marked as trusted, in the category chosen then. Credits
 * and unknown merchants still ask. If saving fails the user gets the normal notification, so a
 * payment is never lost silently.
 */
class AutoSaveTrusted(
  private val settings: AppSettings,
  private val repository: ExpenseRepository,
  private val notifier: ExpenseNotifier,
  private val scope: CoroutineScope,
) : AutoSave {

  @Inject
  constructor(
    settings: AppSettings,
    repository: ExpenseRepository,
    notifier: ExpenseNotifier,
  ) : this(settings, repository, notifier, CoroutineScope(SupervisorJob() + Dispatchers.IO))

  override fun start(detected: DetectedTransaction): Job? {
    val tx = detected.transaction
    if (tx.type != TransactionType.DEBIT || !SmsParser.namesAPayee(tx.merchant)) return null
    val category = settings.trustedCategory(tx.merchant) ?: return null
    return scope.launch {
      val expense =
        Expense(
          amount = tx.amount,
          merchant = tx.merchant,
          category = category,
          timestamp = detected.timestamp,
          type = tx.type,
          bank = tx.bank,
          originalSms = detected.originalSms,
          dedupeKey = SmsFingerprint.of(detected.originalSms, detected.timestamp),
          account = tx.account,
          latitude = detected.location?.latitude,
          longitude = detected.location?.longitude,
        )
      @Suppress("TooGenericExceptionCaught")
      try {
        repository.save(expense)
        notifier.notifySaved(detected, category)
      } catch (_: Exception) {
        notifier.notifyDetected(detected)
      }
    }
  }
}
