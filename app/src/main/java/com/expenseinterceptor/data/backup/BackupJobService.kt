package com.expenseinterceptor.data.backup

import android.app.job.JobParameters
import android.app.job.JobService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** The daily backup, run by the system's job scheduler. */
@AndroidEntryPoint
class BackupJobService : JobService() {

  @Inject lateinit var backup: FileBackup

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var running: Job? = null

  override fun onStartJob(params: JobParameters): Boolean {
    running =
      scope.launch {
        backup.run()
        jobFinished(params, false)
      }
    return true
  }

  override fun onStopJob(params: JobParameters): Boolean {
    running?.cancel()
    return true
  }

  override fun onDestroy() {
    scope.cancel()
    super.onDestroy()
  }
}
