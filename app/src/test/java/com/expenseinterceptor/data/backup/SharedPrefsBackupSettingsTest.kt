package com.expenseinterceptor.data.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SharedPrefsBackupSettingsTest {

  private val context: Context = ApplicationProvider.getApplicationContext()

  @Before
  fun clear() {
    context.getSharedPreferences("backup_settings", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun `a fresh install has no folder and no backup`() {
    val state = SharedPrefsBackupSettings(context).state.value
    assertNull(state.folderUri)
    assertEquals(0L, state.lastBackupMillis)
  }

  @Test
  fun `folder and last result survive a restart, and a failure keeps the last good time`() {
    val settings = SharedPrefsBackupSettings(context)
    settings.setFolder("content://tree")
    settings.record(1_000L, "Backed up 3 transactions")
    settings.record(null, "Backup failed: disk full")

    val reopened = SharedPrefsBackupSettings(context).state.value
    assertEquals("content://tree", reopened.folderUri)
    assertEquals(1_000L, reopened.lastBackupMillis)
    assertEquals("Backup failed: disk full", reopened.message)
  }
}
