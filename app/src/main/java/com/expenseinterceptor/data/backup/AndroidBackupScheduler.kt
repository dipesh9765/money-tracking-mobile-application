package com.expenseinterceptor.data.backup

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.expenseinterceptor.domain.port.BackupScheduler
import com.expenseinterceptor.domain.port.BackupSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Queues one repeating daily job; it survives a reboot (RECEIVE_BOOT_COMPLETED). */
class AndroidBackupScheduler
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val settings: BackupSettings,
) : BackupScheduler {

  override fun ensureScheduled() {
    val jobs = context.getSystemService(JobScheduler::class.java)
    if (settings.state.value.folderUri == null || jobs.getPendingJob(JOB_ID) != null) return
    val job =
      JobInfo.Builder(JOB_ID, ComponentName(context, BackupJobService::class.java))
        .setPeriodic(TimeUnit.DAYS.toMillis(1))
        .setPersisted(true)
        .setRequiresBatteryNotLow(true)
        .build()
    jobs.schedule(job)
  }

  private companion object {
    const val JOB_ID = 4101
  }
}
