package com.expenseinterceptor

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Telephony
import androidx.test.core.app.ApplicationProvider
import com.expenseinterceptor.data.location.AndroidLocationProvider
import com.expenseinterceptor.data.sms.ContentResolverSmsInbox
import com.expenseinterceptor.data.transfer.CsvCodec
import com.expenseinterceptor.data.transfer.ExcelCodec
import com.expenseinterceptor.data.transfer.ExpenseExporter
import com.expenseinterceptor.data.transfer.LimitedInputStream
import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.DateRanges
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.DetectedTransaction
import com.expenseinterceptor.domain.port.GeoPoint
import com.expenseinterceptor.domain.sms.ParsedTransaction
import com.expenseinterceptor.domain.sms.SmsParser
import com.expenseinterceptor.domain.usecase.AutoSaveTrusted
import com.expenseinterceptor.domain.usecase.ExpenseSummary
import com.expenseinterceptor.support.FakeAppSettings
import com.expenseinterceptor.support.FakeExpenseRepository
import com.expenseinterceptor.support.FakeExportFileStore
import com.expenseinterceptor.support.FakeNotifier
import com.expenseinterceptor.support.FakePdfWriter
import com.expenseinterceptor.support.TestTime
import com.expenseinterceptor.support.expense
import com.expenseinterceptor.ui.components.Receipts
import com.expenseinterceptor.ui.components.categoryChoices
import com.expenseinterceptor.ui.main.LockViewModel
import com.expenseinterceptor.ui.main.ReportingPeriod
import java.io.ByteArrayInputStream
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** One check for each fault the repository audit found. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class AuditFixesTest {

  private val app: Application = ApplicationProvider.getApplicationContext()
  private val parser = SmsParser()

  @Test
  fun `failed, declined and upcoming debits are not payments`() {
    listOf(
        "Rs.649.00 will be debited from A/c XX1234 for NETFLIX on 05-12-26",
        "Rs 649 will be auto-debited for NETFLIX",
        "Your payment of Rs 500 to SWIGGY has failed",
        "Rs 500 spent on card XX12 at SWIGGY declined due to low balance",
        "Your UPI payment of Rs 20 was unsuccessful",
      )
      .forEach { assertNull(it, parser.detectType(it)) }
    assertEquals(
      TransactionType.DEBIT,
      parser.detectType("Rs 500 debited at SHOP. If this failed or was not you, call us"),
    )
    assertEquals(
      TransactionType.CREDIT,
      parser.detectType("Rs 500 credited back as your payment failed"),
    )
  }

  @Test
  fun `the unknown merchant placeholder is never saved without asking`() {
    val settings = FakeAppSettings()
    settings.trust(SmsParser.UNKNOWN_MERCHANT, "Food")
    val repo = FakeExpenseRepository()
    val autoSave =
      AutoSaveTrusted(settings, repo, FakeNotifier(), CoroutineScope(Dispatchers.Unconfined))
    val detected =
      DetectedTransaction(
        ParsedTransaction(
          Money.ofMinor(100),
          SmsParser.UNKNOWN_MERCHANT,
          "HDFCBK",
          TransactionType.DEBIT,
        ),
        "sms",
        0,
      )
    assertNull(autoSave.start(detected))
    assertTrue(repo.all.isEmpty())
  }

  @Test
  fun `the owed list adds up to the owed total when a repayment has no name`() {
    val rows =
      listOf(
        expense("500.00", share = Share.LENT, person = "Rahul"),
        expense("500.00", type = TransactionType.CREDIT, share = Share.REPAYMENT),
      )
    val owed = ExpenseSummary.owedByPerson(rows)
    assertEquals(listOf("Rahul", ExpenseSummary.UNNAMED), owed.map { it.name })
    assertEquals(Money.ZERO, owed.fold(Money.ZERO) { sum, p -> sum + p.amount })
  }

  @Test
  fun `the text report's categories add up to what it says was spent`() {
    val exporter =
      ExpenseExporter(
        CsvCodec(TestTime.ZONE),
        ExcelCodec(TestTime.ZONE),
        FakePdfWriter(),
        FakeExportFileStore(),
      )
    val report =
      exporter.textReport(
        listOf(
          expense("1000.00", category = "Food", share = Share.SPLIT, myShare = "250.00"),
          expense("400.00", category = "Bills", share = Share.LENT),
          expense("50.00", category = "Food", type = TransactionType.CREDIT, share = Share.REFUND),
        ),
        "March",
      )
    assertTrue(report, report.contains("Spent: ₹200.00"))
    assertTrue(report, report.contains("  Food: ₹200.00"))
    assertFalse(report, report.contains("  Bills:"))
  }

  // ---- inbox scan ---------------------------------------------------------------------------

  class SmsProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(
      uri: Uri,
      projection: Array<String>?,
      selection: String?,
      selectionArgs: Array<String>?,
      sortOrder: String?,
    ): Cursor =
      MatrixCursor(projection).apply {
        listOf(1_000L to 5_000L, 0L to 6_000L).forEach { (sent, received) ->
          newRow()
            .add(Telephony.Sms.ADDRESS, "VM-HDFCBK-S")
            .add(Telephony.Sms.DATE, received)
            .add(Telephony.Sms.DATE_SENT, sent)
            .add(Telephony.Sms.BODY, "Rs 1 debited")
        }
      }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, s: String?, args: Array<String>?) = 0
  }

  @Test
  fun `the scan uses the send time and falls back to the received time`() = runBlocking {
    Robolectric.setupContentProvider(SmsProvider::class.java, "sms")
    val read = ContentResolverSmsInbox(app).read(DateRange(0, 10_000))
    assertEquals(listOf(1_000L, 6_000L), read.map { it.timestamp })
  }

  // ---- app lock -----------------------------------------------------------------------------

  private fun unlockedLock() =
    LockViewModel().apply {
      assertTrue(shown(0, lockOn = true))
      authenticationStarted()
      hidden(0, rotating = false)
      assertFalse(shown(0, lockOn = true))
      authenticationEnded(success = true)
    }

  @Test
  fun `leaving the app locks it, rotating does not`() {
    val lock = unlockedLock()
    lock.hidden(10, rotating = true)
    assertFalse(lock.shown(20, lockOn = true))
    lock.hidden(30, rotating = false)
    assertTrue(lock.shown(40, lockOn = true))
  }

  @Test
  fun `coming back soon from a picker stays open, coming back late does not`() {
    val lock = unlockedLock()
    lock.openedForResult()
    lock.hidden(1_000, rotating = false)
    assertFalse(lock.shown(2_000, lockOn = true))
    lock.resumed()

    lock.openedForResult()
    lock.hidden(3_000, rotating = false)
    assertTrue(lock.shown(3_001 + LockViewModel.RESULT_GRACE_MILLIS, lockOn = true))
  }

  @Test
  fun `a permission dialog that never hid the app does not keep it open later`() {
    val lock = unlockedLock()
    lock.openedForResult()
    lock.resumed()
    lock.hidden(10, rotating = false)
    assertTrue(lock.shown(20, lockOn = true))
  }

  // ---- payment place ------------------------------------------------------------------------

  @Test
  fun `a place is read only when switched on, allowed and fresh`() {
    val settings = FakeAppSettings()
    val provider = AndroidLocationProvider(app, settings)
    val manager = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    shadowOf(manager).setProviderEnabled(LocationManager.GPS_PROVIDER, true)
    fun lastSeen(ageMillis: Long) =
      shadowOf(manager)
        .setLastKnownLocation(
          LocationManager.GPS_PROVIDER,
          Location(LocationManager.GPS_PROVIDER).apply {
            latitude = 12.5
            longitude = 77.5
            time = System.currentTimeMillis() - ageMillis
          },
        )
    lastSeen(0)
    shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
    assertNull("switched off", provider.current())

    settings.setSaveLocation(true)
    assertEquals(GeoPoint(12.5, 77.5), provider.current())

    lastSeen(11 * 60 * 1000L)
    assertNull("too old", provider.current())

    lastSeen(0)
    shadowOf(app).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
    assertNull("not allowed", provider.current())
  }

  // ---- files and forms ----------------------------------------------------------------------

  @Test
  fun `sweeping receipts keeps used and new files`() {
    val used = Receipts.file(app, "used.jpg").apply { writeText("a") }
    val orphan = Receipts.file(app, "orphan.jpg").apply { writeText("b") }
    val fresh = Receipts.file(app, "fresh.jpg").apply { writeText("c") }
    used.setLastModified(1_000)
    orphan.setLastModified(1_000)

    Receipts.deleteExcept(app, setOf("used.jpg"), olderThan = 2_000)
    assertEquals(listOf(true, false, true), listOf(used, orphan, fresh).map { it.exists() })

    Receipts.deleteExcept(app, emptySet())
    assertFalse(Receipts.hasAny(app))
  }

  @Test
  fun `reading stops once a file passes the size limit`() {
    val within = LimitedInputStream(ByteArrayInputStream(ByteArray(10)), 10)
    assertEquals(10, within.readBytes().size)
    val over = LimitedInputStream(ByteArrayInputStream(ByteArray(11)), 10)
    assertThrows(IOException::class.java) { over.readBytes() }
  }

  @Test
  fun `a removed or imported category stays selectable`() {
    assertEquals(listOf("Pets", "Gone"), categoryChoices(listOf("Pets"), "Gone"))
    assertEquals(listOf("Pets"), categoryChoices(listOf("Pets"), "Food"))
    assertEquals(listOf("Pets"), categoryChoices(listOf("Pets"), "Uncategorized"))
  }

  // ---- dates --------------------------------------------------------------------------------

  private class MovableClock(var now: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = Clock.fixed(now, zone)

    override fun instant(): Instant = now
  }

  @Test
  fun `the list follows a new month unless the user chose another one`() {
    val clock = MovableClock(Instant.parse("2026-03-15T00:00:00Z"))
    val ranges = DateRanges(clock, ZoneOffset.UTC)
    val period = ReportingPeriod(ranges)

    clock.now = Instant.parse("2026-04-02T00:00:00Z")
    period.refresh()
    assertEquals(ranges.currentMonth(), period.range.value)

    period.shiftMonth(-1)
    val chosen = period.range.value
    clock.now = Instant.parse("2026-05-02T00:00:00Z")
    period.refresh()
    assertEquals(chosen, period.range.value)
  }
}
