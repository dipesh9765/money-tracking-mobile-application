package com.expenseinterceptor.ui

import com.expenseinterceptor.data.backup.FileBackup
import com.expenseinterceptor.data.transfer.CsvCodec
import com.expenseinterceptor.support.FakeBackupScheduler
import com.expenseinterceptor.support.FakeBackupSettings
import com.expenseinterceptor.support.FakeBackupSink
import com.expenseinterceptor.support.FakeExpenseRepository
import com.expenseinterceptor.support.FakeReceiptFiles
import com.expenseinterceptor.support.MainDispatcherRule
import com.expenseinterceptor.support.TestTime
import com.expenseinterceptor.support.expense
import com.expenseinterceptor.ui.settings.BackupViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

  @get:Rule val main = MainDispatcherRule()

  @Test
  fun `choosing a folder schedules the daily job and backs up straight away`() =
    runTest(main.dispatcher) {
      val settings = FakeBackupSettings()
      val sink = FakeBackupSink()
      val scheduler = FakeBackupScheduler()
      val job =
        FileBackup(
          FakeExpenseRepository(listOf(expense())),
          CsvCodec(TestTime.ZONE),
          sink,
          settings,
          FakeReceiptFiles(),
          TestTime.CLOCK
        )
      val vm = BackupViewModel(settings, job, scheduler)

      vm.chooseFolder("content://tree")
      vm.running.first { !it } // the file is written on the IO dispatcher

      assertEquals("content://tree", vm.state.value.folderUri)
      assertEquals(1, scheduler.calls)
      assertEquals(setOf(FileBackup.FILE_NAME), sink.files.keys)
      assertFalse(vm.running.value)
    }
}
