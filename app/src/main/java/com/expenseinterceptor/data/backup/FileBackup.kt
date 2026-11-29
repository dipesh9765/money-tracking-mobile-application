package com.expenseinterceptor.data.backup

import com.expenseinterceptor.data.transfer.CsvCodec
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.port.BackupSettings
import com.expenseinterceptor.domain.port.BackupSink
import com.expenseinterceptor.domain.repository.ExpenseRepository
import java.io.IOException
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Writes every transaction to one CSV file in the folder the user chose. Restoring is the normal
 * CSV import, which skips duplicates, so restoring twice is harmless.
 */
class FileBackup
@Inject
constructor(
  private val repository: ExpenseRepository,
  private val csv: CsvCodec,
  private val sink: BackupSink,
  private val settings: BackupSettings,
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
      withContext(Dispatchers.IO) { sink.write(folder, FILE_NAME) { csv.write(all, it) } }
      settings.record(clock.millis(), "Backed up ${all.size} transactions")
    } catch (e: IOException) {
      settings.record(
        null,
        "Backup failed: ${e.message ?: "could not write the file"}. " +
          "Some folders, such as Google Drive, do not let apps save files. " +
          "Choose a folder on your phone or SD card."
      )
    } catch (e: SecurityException) {
      settings.record(
        null,
        "Backup failed: ${e.message ?: "access to the folder was refused"}. Choose the folder again.",
      )
    }
  }

  companion object {
    const val FILE_NAME = "expense-backup.csv"
  }
}
