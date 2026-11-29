package com.expenseinterceptor.domain.port

import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.sms.ParsedTransaction
import java.io.OutputStream
import kotlinx.coroutines.flow.StateFlow

/** One raw message as stored on the phone. */
data class RawSms(val sender: String, val body: String, val timestamp: Long)

/** Reads the device SMS inbox. Needs the READ_SMS permission. */
interface SmsInbox {
  suspend fun read(range: DateRange): List<RawSms>
}

/** What the user is told when a bank SMS is recognised. */
data class DetectedTransaction(
  val transaction: ParsedTransaction,
  val originalSms: String,
  val timestamp: Long,
)

interface ExpenseNotifier {
  fun notifyDetected(detected: DetectedTransaction)
}

/** The bank sender ids the user wants intercepted. */
interface SenderSettings {
  val senders: StateFlow<List<String>>

  /** Adds [pattern] unless blank or already present. Returns true if it was added. */
  fun add(pattern: String): Boolean

  fun remove(pattern: String)

  fun resetToDefaults()
}

/** Where generated export files go before they are shared. */
interface ExportFileStore {
  /** Writes a file under [fileName] and returns a shareable content URI as text. */
  suspend fun write(fileName: String, writer: (OutputStream) -> Unit): String
}

/** Renders the PDF report. Android-only, so kept behind a port. */
interface PdfReportWriter {
  fun write(expenses: List<Expense>, rangeLabel: String, output: OutputStream)
}

/** Where the daily backup file goes and how the last run ended. */
data class BackupState(
  val folderUri: String? = null,
  /** When a backup last succeeded; 0 if none has. */
  val lastBackupMillis: Long = 0,
  val message: String? = null,
)

interface BackupSettings {
  val state: StateFlow<BackupState>

  fun setFolder(uri: String)

  /** Notes the outcome of a run. [backedUpAt] is null when nothing was written. */
  fun record(backedUpAt: Long?, message: String)
}

/** Writes the backup into a folder the user chose. Android-only, so kept behind a port. */
interface BackupSink {
  /** Replaces [fileName] in the folder at [folderUri]. Throws [java.io.IOException] on failure. */
  fun write(folderUri: String, fileName: String, writer: (OutputStream) -> Unit)
}

/** Makes sure the daily backup job is queued. Does nothing until a folder has been chosen. */
interface BackupScheduler {
  fun ensureScheduled()
}
