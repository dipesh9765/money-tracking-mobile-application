package com.expenseinterceptor.domain.port

import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.sms.ParsedTransaction
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow

/** One raw message as stored on the phone. */
data class RawSms(val sender: String, val body: String, val timestamp: Long)

/** Reads the device SMS inbox. Needs the READ_SMS permission. */
interface SmsInbox {
  suspend fun read(range: DateRange): List<RawSms>
}

/** A place on the map, in degrees. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** What the user is told when a bank SMS is recognised. */
data class DetectedTransaction(
  val transaction: ParsedTransaction,
  val originalSms: String,
  val timestamp: Long,
  /** Where the phone was when the SMS arrived, if the user allowed saving locations. */
  val location: GeoPoint? = null,
)

interface ExpenseNotifier {
  fun notifyDetected(detected: DetectedTransaction)

  /** Tells the user a trusted merchant's payment was saved without asking. */
  fun notifySaved(detected: DetectedTransaction, category: String)
}

/** Where the phone is now. Needs the location permission and the user's opt-in. */
fun interface LocationProvider {
  /** The latest known position, or null when location is off, not allowed or not known. */
  fun current(): GeoPoint?

  companion object {
    val None = LocationProvider { null }
  }
}

/** Saves a payment from a merchant the user trusts, without showing the form. */
fun interface AutoSave {
  /** Starts saving [detected] and returns the running job, or null if it is not trusted. */
  fun start(detected: DetectedTransaction): Job?

  companion object {
    val None = AutoSave { null }
  }
}

/** Preferences that are not about SMS senders or backups. */
interface AppSettings {
  /** Category names the user added to the built-in ones. */
  val customCategories: StateFlow<List<String>>

  /** Adds [name] unless blank or already a category. Returns true if it was added. */
  fun addCategory(name: String): Boolean

  fun removeCategory(name: String)

  /** Merchants (lower case) saved without asking, each with the category to use. */
  val trusted: StateFlow<Map<String, String>>

  fun trustedCategory(merchant: String): String?

  fun trust(merchant: String, category: String)

  fun untrust(merchant: String)

  val appLock: StateFlow<Boolean>

  fun setAppLock(on: Boolean)

  /** Whether the user has answered the first-run explanation of SMS access, either way. */
  val onboarded: StateFlow<Boolean>

  fun setOnboarded()

  /** Whether to keep the place a payment was made. */
  val saveLocation: StateFlow<Boolean>

  fun setSaveLocation(on: Boolean)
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
  fun write(folderUri: String, fileName: String, mimeType: String, writer: (OutputStream) -> Unit)

  /** The files in the folder, by name, with their sizes in bytes. */
  fun sizes(folderUri: String): Map<String, Long>

  /** Reads [fileName] from the folder. Throws [java.io.IOException] if it cannot be opened. */
  fun read(folderUri: String, fileName: String, reader: (InputStream) -> Unit)
}

/** Where receipt photos are kept inside the app. */
interface ReceiptFiles {
  fun file(name: String): File
}

/** Makes sure the daily backup job is queued. Does nothing until a folder has been chosen. */
interface BackupScheduler {
  fun ensureScheduled()
}
