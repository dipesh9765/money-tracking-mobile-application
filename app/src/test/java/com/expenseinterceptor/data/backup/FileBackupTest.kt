package com.expenseinterceptor.data.backup

import com.expenseinterceptor.data.transfer.CsvCodec
import com.expenseinterceptor.support.FakeBackupSettings
import com.expenseinterceptor.support.FakeBackupSink
import com.expenseinterceptor.support.FakeExpenseRepository
import com.expenseinterceptor.support.FakeReceiptFiles
import com.expenseinterceptor.support.TestTime
import com.expenseinterceptor.support.expense
import java.io.ByteArrayInputStream
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileBackupTest {

  private val csv = CsvCodec(TestTime.ZONE)
  private val sink = FakeBackupSink()
  private val receipts = FakeReceiptFiles()
  private val rows = listOf(expense(merchant = "SWIGGY"), expense("40.00", merchant = "UBER"))

  private fun backup(settings: FakeBackupSettings, repo: FakeExpenseRepository) =
    FileBackup(repo, csv, sink, settings, receipts, TestTime.CLOCK)

  @Test
  fun `without a folder nothing is written`() = runTest {
    val settings = FakeBackupSettings()
    backup(settings, FakeExpenseRepository(rows)).run()
    assertTrue(sink.files.isEmpty())
    assertNull(settings.state.value.message)
  }

  @Test
  fun `writes every transaction so the normal import can read it back`() = runTest {
    val settings = FakeBackupSettings(folder = "content://tree")
    backup(settings, FakeExpenseRepository(rows)).run()

    val written = csv.read(ByteArrayInputStream(sink.files.getValue(FileBackup.FILE_NAME)))
    assertEquals(listOf("SWIGGY", "UBER").sorted(), written.expenses.map { it.merchant }.sorted())
    assertEquals(TestTime.NOW.toEpochMilli(), settings.state.value.lastBackupMillis)
    assertEquals("Backed up 2 transactions", settings.state.value.message)
  }

  @Test
  fun `an empty database never overwrites the existing file`() = runTest {
    val settings = FakeBackupSettings(folder = "content://tree")
    backup(settings, FakeExpenseRepository()).run()
    assertTrue(sink.files.isEmpty())
    assertEquals(0L, settings.state.value.lastBackupMillis)
    assertTrue(settings.state.value.message!!.startsWith("Nothing to back up"))
  }

  @Test
  fun `a write failure is reported and keeps the last good time`() = runTest {
    val settings = FakeBackupSettings(folder = "content://tree")
    val job = backup(settings, FakeExpenseRepository(rows))
    job.run()
    sink.failWith = IOException("disk full")
    job.run()
    assertTrue(settings.state.value.message!!.startsWith("Backup failed: disk full."))
    assertTrue(settings.state.value.message!!.contains("Choose a folder on your phone"))
    assertEquals(TestTime.NOW.toEpochMilli(), settings.state.value.lastBackupMillis)
  }

  @Test
  fun `a revoked folder grant asks the user to choose the folder again`() = runTest {
    val settings = FakeBackupSettings(folder = "content://tree")
    sink.failWith = SecurityException()
    backup(settings, FakeExpenseRepository(rows)).run()
    assertTrue(settings.state.value.message!!.contains("Choose the folder again"))
  }

  @Test
  fun `photos are copied beside the CSV and come back after a reinstall`() = runTest {
    val name = "0f8fad5b-d9cb-469f-a165-70867728950e.jpg"
    receipts.file(name).writeText("picture")
    val settings = FakeBackupSettings(folder = "content://tree")
    val job = backup(settings, FakeExpenseRepository(listOf(expense().copy(photoPath = name))))
    job.run()
    assertEquals("picture", sink.files.getValue(name).decodeToString())
    assertEquals("Backed up 1 transactions and 1 photos", settings.state.value.message)
    val restored = csv.read(ByteArrayInputStream(sink.files.getValue(FileBackup.FILE_NAME)))
    assertEquals(name, restored.expenses.single().photoPath)

    receipts.file(name).delete()
    job.restorePhotos()
    assertEquals("picture", receipts.file(name).readText())
  }

  @Test
  fun `a photo name from a file that the app could not have made is dropped`() = runTest {
    val output = java.io.ByteArrayOutputStream()
    csv.write(listOf(expense().copy(photoPath = "../shared_prefs/x.xml")), output)
    assertNull(csv.read(ByteArrayInputStream(output.toByteArray())).expenses.single().photoPath)
  }
}
