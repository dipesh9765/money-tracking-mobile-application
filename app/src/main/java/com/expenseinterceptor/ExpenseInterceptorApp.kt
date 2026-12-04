package com.expenseinterceptor

import android.app.Application
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.port.BackupScheduler
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.notification.AndroidExpenseNotifier
import com.expenseinterceptor.ui.components.Receipts
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Application class; `@HiltAndroidApp` generates the dependency graph. */
@HiltAndroidApp
class ExpenseInterceptorApp : Application() {

  @Inject lateinit var notifier: AndroidExpenseNotifier
  @Inject lateinit var backupScheduler: BackupScheduler
  @Inject lateinit var repository: ExpenseRepository

  override fun onCreate() {
    super.onCreate()
    notifier.createChannel()
    backupScheduler.ensureScheduled()
    sweepReceipts()
  }

  /** Photos of deleted or abandoned edits stay until now, so that Undo can bring a row back. */
  private fun sweepReceipts() {
    if (!Receipts.hasAny(this)) return
    val cutoff = System.currentTimeMillis() - Receipts.ORPHAN_AGE_MILLIS
    CoroutineScope(Dispatchers.IO).launch {
      val used = repository.list(DateRange(0, Long.MAX_VALUE)).mapNotNull { it.photoPath }.toSet()
      Receipts.deleteExcept(this@ExpenseInterceptorApp, used, cutoff)
    }
  }
}
