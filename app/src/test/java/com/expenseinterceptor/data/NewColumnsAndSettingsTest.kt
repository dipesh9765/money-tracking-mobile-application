package com.expenseinterceptor.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.expenseinterceptor.data.settings.SharedPrefsAppSettings
import com.expenseinterceptor.data.transfer.CsvCodec
import com.expenseinterceptor.data.transfer.ExcelCodec
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.support.TestTime
import com.expenseinterceptor.support.expense
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NewColumnsAndSettingsTest {

  private val context: Context = ApplicationProvider.getApplicationContext()
  private val csv = CsvCodec(TestTime.ZONE)
  private val excel = ExcelCodec(TestTime.ZONE)

  private val rows =
    listOf(
      expense(
        "800.00",
        "DINNER",
        share = Share.LENT,
        person = "Rahul, Jr.",
        account = "1234",
        note = "line one\nline \"two\"",
        latitude = 12.971599,
        longitude = -77.594566,
      ),
      expense("120.00", "SHOP", type = TransactionType.CREDIT, share = Share.REFUND),
      expense("10.00", "PLAIN"),
    )

  @Test
  fun `csv keeps person, account, note, place and refunds through a round trip`() {
    val out = ByteArrayOutputStream().also { csv.write(rows, it) }
    val back = csv.read(ByteArrayInputStream(out.toByteArray()))
    assertTrue(back.errors.isEmpty())
    assertEquals("Rahul, Jr.", back.expenses[0].person)
    assertEquals("1234", back.expenses[0].account)
    assertEquals("line one\nline \"two\"", back.expenses[0].note)
    assertEquals(12.971599, back.expenses[0].latitude!!, 0.0)
    assertEquals(-77.594566, back.expenses[0].longitude!!, 0.0)
    assertEquals(Share.REFUND, back.expenses[1].share)
    assertNull(back.expenses[2].person)
    assertFalse(back.expenses[2].hasLocation)
  }

  @Test
  fun `excel keeps the same details through a round trip`() {
    val out = ByteArrayOutputStream().also { excel.write(rows, it) }
    val back = excel.read(ByteArrayInputStream(out.toByteArray()))
    assertTrue(back.errors.isEmpty())
    assertEquals("Rahul, Jr.", back.expenses[0].person)
    assertEquals("1234", back.expenses[0].account)
    assertEquals(12.971599, back.expenses[0].latitude!!, 0.0)
    assertEquals(Share.REFUND, back.expenses[1].share)
  }

  @Test
  fun `a file from before these columns still imports, and a bad place is dropped not the row`() {
    val old =
      "Date,Time,Amount,Category,Merchant,Title,Bank,Type,Share,MyShare\r\n" +
        "2026-03-10,12:00:00,50.00,Food,CAFE,,HDFCBK,DEBIT,MINE,\r\n"
    val parsed = csv.read(ByteArrayInputStream(old.toByteArray()))
    assertTrue(parsed.errors.isEmpty())
    assertNull(parsed.expenses.single().person)

    val bad =
      "Date,Time,Amount,Category,Merchant,Title,Bank,Type,Share,MyShare,Person,Account,Note,Latitude,Longitude\r\n" +
        "2026-03-10,12:00:00,50.00,Food,CAFE,,HDFCBK,DEBIT,MINE,,,,,999,abc\r\n"
    val dropped = csv.read(ByteArrayInputStream(bad.toByteArray()))
    assertTrue(dropped.errors.isEmpty())
    assertFalse(dropped.expenses.single().hasLocation)
  }

  @Test
  fun `a formula typed as a person or note is neutralised in csv`() {
    val out =
      ByteArrayOutputStream().also { csv.write(listOf(expense(person = "=1+1", note = "@x")), it) }
    val text = out.toString(Charsets.UTF_8)
    assertFalse(text.contains(",=1+1,"))
    assertFalse(text.contains(",@x,"))
    val back = csv.read(ByteArrayInputStream(out.toByteArray()))
    assertEquals("=1+1", back.expenses.single().person)
  }

  // ---- settings store ----------------------------------------------------------------------

  private fun settings(name: String) =
    SharedPrefsAppSettings(context.getSharedPreferences(name, Context.MODE_PRIVATE))

  @Test
  fun `own categories reject blanks, repeats and built-in names, and persist`() {
    val first = settings("s1")
    assertTrue(first.addCategory("  Pets  "))
    assertFalse(first.addCategory("pets"))
    assertFalse(first.addCategory("food"))
    assertFalse(first.addCategory("Uncategorized"))
    assertFalse(first.addCategory("   "))
    assertEquals(listOf("Pets"), settings("s1").customCategories.value)
    first.removeCategory("Pets")
    assertTrue(settings("s1").customCategories.value.isEmpty())
  }

  @Test
  fun `trusted merchants match any letter case and spacing and persist`() {
    val first = settings("s2")
    first.trust("  Big   Bazaar ", "Shopping")
    assertEquals("Shopping", first.trustedCategory("BIG BAZAAR"))
    assertEquals("Shopping", settings("s2").trustedCategory("big bazaar"))
    first.untrust("Big Bazaar")
    assertNull(settings("s2").trustedCategory("big bazaar"))
  }

  @Test
  fun `app lock and place saving are off until switched on`() {
    val first = settings("s3")
    assertFalse(first.appLock.value || first.saveLocation.value)
    first.setAppLock(true)
    first.setSaveLocation(true)
    val again = settings("s3")
    assertTrue(again.appLock.value && again.saveLocation.value)
  }
}
