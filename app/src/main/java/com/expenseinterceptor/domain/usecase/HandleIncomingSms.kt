package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.port.AutoSave
import com.expenseinterceptor.domain.port.DetectedTransaction
import com.expenseinterceptor.domain.port.ExpenseNotifier
import com.expenseinterceptor.domain.port.LocationProvider
import com.expenseinterceptor.domain.port.SenderSettings
import com.expenseinterceptor.domain.sms.ParseResult
import com.expenseinterceptor.domain.sms.SmsParser
import javax.inject.Inject
import kotlinx.coroutines.Job

/**
 * Decides what to do with an SMS that just arrived: save it if the merchant is trusted, otherwise
 * notify the user.
 */
class HandleIncomingSms
@Inject
constructor(
  private val parser: SmsParser,
  private val senders: SenderSettings,
  private val notifier: ExpenseNotifier,
  private val autoSave: AutoSave = AutoSave.None,
  private val location: LocationProvider = LocationProvider.None,
) {
  /**
   * Returns true if the message was a transaction. [onBackgroundWork] is given the job when saving
   * continues after this call returns, so the caller can keep the process alive until it ends.
   */
  operator fun invoke(
    sender: String,
    body: String,
    timestamp: Long,
    onBackgroundWork: (Job) -> Unit = {},
  ): Boolean {
    val result = parser.parse(sender, body, senders.senders.value)
    if (result !is ParseResult.Parsed) return false
    val detected = DetectedTransaction(result.transaction, body, timestamp, location.current())
    val job = autoSave.start(detected)
    if (job == null) notifier.notifyDetected(detected) else onBackgroundWork(job)
    return true
  }
}
