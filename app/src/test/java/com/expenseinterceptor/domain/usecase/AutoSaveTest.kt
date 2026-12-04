package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.DetectedTransaction
import com.expenseinterceptor.domain.port.GeoPoint
import com.expenseinterceptor.domain.sms.ParsedTransaction
import com.expenseinterceptor.domain.sms.SmsParser
import com.expenseinterceptor.support.FakeAppSettings
import com.expenseinterceptor.support.FakeExpenseRepository
import com.expenseinterceptor.support.FakeLocation
import com.expenseinterceptor.support.FakeNotifier
import com.expenseinterceptor.support.FakeSenderSettings
import com.expenseinterceptor.support.TestTime
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutoSaveTest {

  private val ts = TestTime.millis(2026, 3, 10)
  private val settings = FakeAppSettings()
  private val repo = FakeExpenseRepository()
  private val notifier = FakeNotifier()
  private val autoSave =
    AutoSaveTrusted(settings, repo, notifier, CoroutineScope(UnconfinedTestDispatcher()))

  private fun detected(
    merchant: String = "SWIGGY",
    type: TransactionType = TransactionType.DEBIT,
    location: GeoPoint? = null,
  ) =
    DetectedTransaction(
      ParsedTransaction(Money.parse("250.00")!!, merchant, "HDFCBK", type, account = "1234"),
      "Rs 250.00 debited at $merchant",
      ts,
      location,
    )

  @Test
  fun `a trusted debit is saved with its category, account and place, and the user is told`() {
    settings.trust("Swiggy", "Food")
    val job = autoSave.start(detected(location = GeoPoint(12.5, 77.5)))

    assertNotNull(job)
    val saved = repo.all.single()
    assertEquals("Food", saved.category)
    assertEquals("1234", saved.account)
    assertEquals(12.5, saved.latitude!!, 0.0)
    assertEquals(1, notifier.saved.size)
    assertTrue(notifier.notifications.isEmpty())
  }

  @Test
  fun `an unknown merchant and a credit are left for the user to confirm`() {
    settings.trust("Swiggy", "Food")
    assertNull(autoSave.start(detected(merchant = "UBER")))
    assertNull(autoSave.start(detected(type = TransactionType.CREDIT)))
    assertTrue(repo.all.isEmpty())
  }

  @Test
  fun `if saving fails the user still gets the normal notification`() {
    settings.trust("Swiggy", "Food")
    repo.failWith = IOException("disk full")
    autoSave.start(detected())
    assertEquals(1, notifier.notifications.size)
    assertTrue(notifier.saved.isEmpty())
  }

  @Test
  fun `the same sms twice is saved once`() {
    settings.trust("Swiggy", "Food")
    autoSave.start(detected())
    autoSave.start(detected())
    assertEquals(1, repo.all.size)
  }

  @Test
  fun `the receiver path skips the notification and hands back the running job`() {
    settings.trust("BIG BAZAAR", "Shopping")
    val handle =
      HandleIncomingSms(
        SmsParser(),
        FakeSenderSettings(),
        notifier,
        autoSave,
        FakeLocation(GeoPoint(1.0, 2.0)),
      )
    var background = 0
    assertTrue(
      handle("VM-HDFCBK-S", "Rs.1,234.50 debited from A/c XX1234 at BIG BAZAAR on 10-03-26", ts) {
        background++
      }
    )
    assertEquals(1, background)
    assertTrue(notifier.notifications.isEmpty())
    assertEquals("Shopping", repo.all.single().category)
    assertEquals(1.0, repo.all.single().latitude!!, 0.0)
  }

  @Test
  fun `an untrusted merchant still notifies and carries the place`() {
    val handle =
      HandleIncomingSms(
        SmsParser(),
        FakeSenderSettings(),
        notifier,
        autoSave,
        FakeLocation(GeoPoint(1.0, 2.0)),
      )
    assertTrue(handle("VM-HDFCBK-S", "Rs 10.00 debited at TEA STALL", ts))
    assertEquals(GeoPoint(1.0, 2.0), notifier.notifications.single().location)
    assertTrue(repo.all.isEmpty())
  }
}
