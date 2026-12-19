package com.expenseinterceptor.data.backup

import com.expenseinterceptor.data.transfer.CsvCodec
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.port.BackupSettings
import com.expenseinterceptor.domain.port.BackupSink
import com.expenseinterceptor.domain.port.ReceiptFiles
import com.expenseinterceptor.domain.repository.ExpenseRepository
import java.io.File
import java.io.IOException
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes every transaction to one CSV file in the folder the user chose, and each receipt photo
 * beside it. Restoring is the normal CSV import, which skips duplicates, so restoring twice is
 * harmless; the photos the imported rows name are then copied back with [restorePhotos].
 */
class FileBackup
@Inject
constructor(
  private val repository: ExpenseRepository,
  private val csv: CsvCodec,
  private val sink: BackupSink,
  private val settings: BackupSettings,
  private val receipts: ReceiptFiles,
  private val clock: Clock,
) {

  suspend fun run() {
    val folder = settings.state.value.folderUri ?: return
    val all = repository.list(DateRange(0, Long.MAX_VALUE))
    // After a reinstall the database is empty; writing it out would erase the only good copy.
    if (all.isEmpty()) {
      settings.record(null, "Nothing to back up yet. The existing file was left as it is.")
      return
    }
    try {
      // shortcut: the file is rewritten in place, so a crash mid-write loses that day's copy.
      withContext(Dispatchers.IO) {
        sink.write(folder, FILE_NAME, "text/csv") { csv.write(all, it) }
      }
    } catch (e: IOException) {
      settings.record(
        null,
        "Backup failed: ${e.message ?: "could not write the file"}. " +
          "Some cloud folders do not let apps save files. " +
          "Choose a folder on your phone or SD card."
      )
      return
    } catch (e: SecurityException) {
      settings.record(
        null,
        "Backup failed: ${e.message ?: "access to the folder was refused"}. Choose the folder again.",
      )
      return
    }
    // A reinstalled app may hold rows whose photos are only in the folder.
    restorePhotos()
    val message =
      try {
        val photos = withContext(Dispatchers.IO) { copyPhotos(folder, all) }
        val rows = "Backed up ${all.size} transactions"
        if (photos == 0) rows else "$rows and $photos photos"
      } catch (e: IOException) {
        "Backed up ${all.size} transactions, but not every photo: ${e.message}"
      } catch (e: SecurityException) {
        "Backed up ${all.size} transactions, but not every photo: ${e.message}"
      }
    settings.record(clock.millis(), message)
  }

  /** Copies back any photo a transaction names that the app no longer has. */
  suspend fun restorePhotos() {
    val folder = settings.state.value.folderUri ?: return
    val missing = photoNames(repository.list(DateRange(0, Long.MAX_VALUE)))
    withContext(Dispatchers.IO) {
      try {
        val there = sink.sizes(folder)
        missing
          .filter { it in there && !receipts.file(it).exists() }
          .forEach { name ->
            // Written aside first, so a half-copied picture is never taken for the whole one.
            val part = File(receipts.file(name).path + ".part")
            sink.read(folder, name) { input -> part.outputStream().use { input.copyTo(it) } }
            part.renameTo(receipts.file(name))
          }
      } catch (_: IOException) {
        // The next backup or restore tries again.
      } catch (_: SecurityException) {
        // The folder has to be chosen again; the backup message says so.
      }
    }
  }

  /** Writes the photos the folder lacks or holds only partly. Returns how many it now holds. */
  private fun copyPhotos(folder: String, all: List<Expense>): Int {
    val names = photoNames(all).filter { receipts.file(it).exists() }
    if (names.isEmpty()) return 0
    val there = sink.sizes(folder)
    names.forEach { name ->
      val photo = receipts.file(name)
      if (there[name] != photo.length()) {
        sink.write(folder, name, "image/jpeg") { out -> photo.inputStream().use { it.copyTo(out) } }
      }
    }
    return names.size
  }

  private fun photoNames(all: List<Expense>): List<String> = all.mapNotNull { it.photoPath }

  companion object {
    const val FILE_NAME = "expense-backup.csv"
  }
}
