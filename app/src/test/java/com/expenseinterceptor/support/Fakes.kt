package com.expenseinterceptor.support

import com.expenseinterceptor.data.transfer.ImportFile
import com.expenseinterceptor.data.transfer.ImportKind
import com.expenseinterceptor.data.transfer.ImportSource
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.DateRanges
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.domain.port.BackupScheduler
import com.expenseinterceptor.domain.port.BackupSettings
import com.expenseinterceptor.domain.port.BackupSink
import com.expenseinterceptor.domain.port.BackupState
import com.expenseinterceptor.domain.port.DetectedTransaction
import com.expenseinterceptor.domain.port.ExpenseNotifier
import com.expenseinterceptor.domain.port.ExportFileStore
import com.expenseinterceptor.domain.port.GeoPoint
import com.expenseinterceptor.domain.port.LocationProvider
import com.expenseinterceptor.domain.port.PdfReportWriter
import com.expenseinterceptor.domain.port.RawSms
import com.expenseinterceptor.domain.port.ReceiptFiles
import com.expenseinterceptor.domain.port.SenderSettings
import com.expenseinterceptor.domain.port.SmsInbox
import com.expenseinterceptor.domain.repository.BulkSaveResult
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.domain.repository.SaveResult
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Fixed point in time and zone so no test depends on the machine clock or time zone. */
object TestTime {
  val ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
  val NOW: Instant = ZonedDateTime.of(2026, 3, 15, 10, 30, 0, 0, ZONE).toInstant()
  val CLOCK: Clock = Clock.fixed(NOW, ZONE)
  val RANGES = DateRanges(CLOCK, ZONE)

  fun millis(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0): Long =
    ZonedDateTime.of(year, month, day, hour, minute, 0, 0, ZONE).toInstant().toEpochMilli()
}

fun expense(
  amount: String = "100.00",
  merchant: String = "SHOP",
  category: String = "Food",
  timestamp: Long = TestTime.millis(2026, 3, 10),
  type: TransactionType = TransactionType.DEBIT,
  bank: String = "HDFCBK",
  title: String? = null,
  dedupeKey: String? = null,
  id: Long = 0,
  share: Share = Share.MINE,
  myShare: String? = null,
  person: String? = null,
  account: String? = null,
  note: String? = null,
  latitude: Double? = null,
  longitude: Double? = null,
) =
  Expense(
    id = id,
    amount = Money.parse(amount)!!,
    merchant = merchant,
    category = category,
    timestamp = timestamp,
    type = type,
    bank = bank,
    title = title,
    dedupeKey = dedupeKey,
    share = share,
    myShare = myShare?.let { Money.parse(it) },
    person = person,
    account = account,
    note = note,
    latitude = latitude,
    longitude = longitude,
  )

/** In-memory repository with the same duplicate rules as the Room implementation. */
class FakeExpenseRepository(initial: List<Expense> = emptyList()) : ExpenseRepository {
  private val rows = MutableStateFlow<List<Expense>>(emptyList())
  private var nextId = 1L
  var failWith: IOException? = null

  val all: List<Expense>
    get() = rows.value

  init {
    initial.forEach { rows.value += it.copy(id = nextId++) }
  }

  override fun observe(range: DateRange): Flow<List<Expense>> =
    rows.map { list ->
      list
        .filter { it.timestamp in range }
        .sortedWith(compareByDescending<Expense> { it.timestamp }.thenByDescending { it.id })
    }

  override suspend fun list(range: DateRange): List<Expense> = observe(range).first()

  override fun observeOwed(): Flow<Money> =
    rows.map { list -> list.fold(Money.ZERO) { sum, e -> sum + e.owed } }

  override suspend fun save(expense: Expense): SaveResult {
    failWith?.let { throw it }
    if (expense.dedupeKey != null && rows.value.any { it.dedupeKey == expense.dedupeKey }) {
      return SaveResult.Duplicate
    }
    val saved = expense.copy(id = nextId++)
    rows.value += saved
    return SaveResult.Saved(saved.id)
  }

  override suspend fun saveAll(expenses: List<Expense>): BulkSaveResult {
    var saved = 0
    expenses.forEach { e ->
      val same =
        rows.value.any {
          it.dedupeKey != null && it.dedupeKey == e.dedupeKey ||
            (it.timestamp / 1000 == e.timestamp / 1000 &&
              it.amount == e.amount &&
              it.merchant == e.merchant &&
              it.type == e.type)
        }
      if (!same && save(e) is SaveResult.Saved) saved++
    }
    return BulkSaveResult(saved, expenses.size - saved)
  }

  override suspend fun update(expense: Expense) {
    rows.value = rows.value.map { if (it.id == expense.id) expense else it }
  }

  override suspend fun delete(ids: List<Long>) {
    rows.value = rows.value.filterNot { it.id in ids }
  }

  override suspend fun restore(expenses: List<Expense>) {
    rows.value += expenses.filter { e -> rows.value.none { it.id == e.id } }
  }

  override suspend fun deleteAll() {
    rows.value = emptyList()
  }

  override suspend fun lastCategoryFor(merchant: String): String? =
    rows.value
      .filter { it.merchant.equals(merchant, ignoreCase = true) && it.category != "Uncategorized" }
      .maxWithOrNull(compareBy<Expense> { it.timestamp }.thenBy { it.id })
      ?.category

  override suspend fun existingDedupeKeys(keys: Collection<String>): Set<String> =
    rows.value.mapNotNull { it.dedupeKey }.filter { it in keys }.toSet()
}

class FakeAppSettings : AppSettings {
  private val _categories = MutableStateFlow<List<String>>(emptyList())
  override val customCategories: StateFlow<List<String>> = _categories.asStateFlow()
  private val _trusted = MutableStateFlow<Map<String, String>>(emptyMap())
  override val trusted: StateFlow<Map<String, String>> = _trusted.asStateFlow()
  private val _lock = MutableStateFlow(false)
  override val appLock: StateFlow<Boolean> = _lock.asStateFlow()
  private val _onboarded = MutableStateFlow(false)
  override val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

  override fun setOnboarded() {
    _onboarded.value = true
  }

  private val _location = MutableStateFlow(false)
  override val saveLocation: StateFlow<Boolean> = _location.asStateFlow()

  override fun addCategory(name: String): Boolean {
    val cleaned = name.trim()
    if (cleaned.isEmpty() || _categories.value.any { it.equals(cleaned, true) }) return false
    _categories.value += cleaned
    return true
  }

  override fun removeCategory(name: String) {
    _categories.value -= name
  }

  override fun trustedCategory(merchant: String): String? = _trusted.value[merchant.lowercase()]

  override fun trust(merchant: String, category: String) {
    _trusted.value += merchant.lowercase() to category
  }

  override fun untrust(merchant: String) {
    _trusted.value -= merchant.lowercase()
  }

  override fun setAppLock(on: Boolean) {
    _lock.value = on
  }

  override fun setSaveLocation(on: Boolean) {
    _location.value = on
  }
}

class FakeLocation(var point: GeoPoint? = null) : LocationProvider {
  override fun current(): GeoPoint? = point
}

class FakeSenderSettings(initial: List<String> = listOf("HDFCBK", "IDFCFB")) : SenderSettings {
  private val _senders = MutableStateFlow(initial)
  override val senders: StateFlow<List<String>> = _senders.asStateFlow()

  override fun add(pattern: String): Boolean {
    val cleaned = pattern.trim()
    if (cleaned.isEmpty() || _senders.value.any { it.equals(cleaned, true) }) return false
    _senders.value += cleaned
    return true
  }

  override fun remove(pattern: String) {
    _senders.value -= pattern
  }

  override fun resetToDefaults() {
    _senders.value = listOf("HDFCBK")
  }
}

class FakeBackupSettings(folder: String? = null) : BackupSettings {
  private val _state = MutableStateFlow(BackupState(folderUri = folder))
  override val state: StateFlow<BackupState> = _state.asStateFlow()

  override fun setFolder(uri: String) {
    _state.value = _state.value.copy(folderUri = uri)
  }

  override fun record(backedUpAt: Long?, message: String) {
    _state.value =
      _state.value.copy(
        lastBackupMillis = backedUpAt ?: _state.value.lastBackupMillis,
        message = message
      )
  }
}

/** Keeps what was written per file name, or fails the way a revoked folder grant does. */
class FakeBackupSink : BackupSink {
  val files = mutableMapOf<String, ByteArray>()
  var failWith: Exception? = null

  override fun write(
    folderUri: String,
    fileName: String,
    mimeType: String,
    writer: (OutputStream) -> Unit,
  ) {
    failWith?.let { throw it }
    files[fileName] = ByteArrayOutputStream().also(writer).toByteArray()
  }

  override fun sizes(folderUri: String): Map<String, Long> =
    files.mapValues { it.value.size.toLong() }

  override fun read(folderUri: String, fileName: String, reader: (InputStream) -> Unit) {
    reader(files.getValue(fileName).inputStream())
  }
}

class FakeReceiptFiles(private val folder: File = Files.createTempDirectory("receipts").toFile()) :
  ReceiptFiles {
  override fun file(name: String): File = File(folder, name)
}

class FakeBackupScheduler : BackupScheduler {
  var calls = 0

  override fun ensureScheduled() {
    calls++
  }
}

class FakeSmsInbox(var messages: List<RawSms> = emptyList()) : SmsInbox {
  var failWith: SecurityException? = null

  override suspend fun read(range: DateRange): List<RawSms> {
    failWith?.let { throw it }
    return messages.filter { it.timestamp in range }
  }
}

class FakeNotifier : ExpenseNotifier {
  val notifications = mutableListOf<DetectedTransaction>()

  override fun notifyDetected(detected: DetectedTransaction) {
    notifications += detected
  }

  val saved = mutableListOf<Pair<DetectedTransaction, String>>()

  override fun notifySaved(detected: DetectedTransaction, category: String) {
    saved += detected to category
  }
}

class FakeExportFileStore : ExportFileStore {
  val files = linkedMapOf<String, ByteArray>()

  override suspend fun write(fileName: String, writer: (OutputStream) -> Unit): String {
    val out = ByteArrayOutputStream()
    writer(out)
    files[fileName] = out.toByteArray()
    return "content://exports/$fileName"
  }
}

class FakePdfWriter : PdfReportWriter {
  override fun write(expenses: List<Expense>, rangeLabel: String, output: OutputStream) {
    output.write("PDF:${expenses.size}:$rangeLabel".toByteArray())
  }
}

class FakeImportSource(private val files: Map<String, Pair<ByteArray, ImportKind>> = emptyMap()) :
  ImportSource {
  override fun open(uri: String): ImportFile {
    val (bytes, kind) = files[uri] ?: throw IOException("Could not open file")
    return ImportFile(ByteArrayInputStream(bytes), kind)
  }
}
