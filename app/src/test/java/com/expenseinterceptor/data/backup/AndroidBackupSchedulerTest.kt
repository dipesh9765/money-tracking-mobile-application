package com.expenseinterceptor.data.backup

import android.app.job.JobScheduler
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.expenseinterceptor.support.FakeBackupSettings
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidBackupSchedulerTest {

  private val context: Context = ApplicationProvider.getApplicationContext()
  private val jobs = context.getSystemService(JobScheduler::class.java)

  @Test
  fun `nothing is queued until a folder is chosen`() {
    AndroidBackupScheduler(context, FakeBackupSettings()).ensureScheduled()
    assertTrue(jobs.allPendingJobs.isEmpty())
  }

  @Test
  fun `one daily persisted job is queued however often it is asked`() {
    val scheduler = AndroidBackupScheduler(context, FakeBackupSettings(folder = "content://tree"))
    scheduler.ensureScheduled()
    scheduler.ensureScheduled()

    val job = jobs.allPendingJobs.single()
    assertEquals(TimeUnit.DAYS.toMillis(1), job.intervalMillis)
    assertTrue(job.isPersisted)
  }
}
