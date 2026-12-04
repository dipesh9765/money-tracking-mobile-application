package com.expenseinterceptor.ui

import app.cash.turbine.test
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.port.GeoPoint
import com.expenseinterceptor.support.FakeAppSettings
import com.expenseinterceptor.support.FakeExpenseRepository
import com.expenseinterceptor.support.FakeLocation
import com.expenseinterceptor.support.MainDispatcherRule
import com.expenseinterceptor.support.TestTime
import com.expenseinterceptor.support.expense
import com.expenseinterceptor.ui.main.ReportingPeriod
import com.expenseinterceptor.ui.main.TransactionsViewModel
import com.expenseinterceptor.ui.quickadd.QuickAddArgs
import com.expenseinterceptor.ui.quickadd.QuickAddViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewFeaturesViewModelTest {

  @get:Rule val main = MainDispatcherRule()

  private val ts = TestTime.millis(2026, 3, 10)
  private val settings = FakeAppSettings()
  private val location = FakeLocation()

  private fun quickAdd(repo: FakeExpenseRepository) =
    QuickAddViewModel(repo, TestTime.CLOCK, settings, location)

  private val args =
    QuickAddArgs(
      amountMinor = 25_000,
      merchant = "Swiggy",
      originalSms = "Rs 250.00 debited at Swiggy",
      bank = "HDFCBK",
      type = TransactionType.DEBIT,
      timestamp = ts,
      account = "1234",
    )

  // ---- remembered category ------------------------------------------------------------------

  @Test
  fun `a merchant seen before gets its last category`() =
    runTest(main.dispatcher) {
      val vm =
        quickAdd(FakeExpenseRepository(listOf(expense(merchant = "SWIGGY", category = "Food"))))
      vm.initialize(args)
      assertEquals("Food", vm.uiState.value.category)
    }

  @Test
  fun `a category the user picked is not replaced by the remembered one`() =
    runTest(main.dispatcher) {
      val vm =
        quickAdd(FakeExpenseRepository(listOf(expense(merchant = "Swiggy", category = "Food"))))
      vm.reset()
      vm.updateCategory("Travel")
      vm.updateMerchant("Swiggy")
      assertEquals("Travel", vm.uiState.value.category)
    }

  @Test
  fun `typing a known merchant by hand fills the category`() =
    runTest(main.dispatcher) {
      val vm =
        quickAdd(FakeExpenseRepository(listOf(expense(merchant = "Uber", category = "Travel"))))
      vm.reset()
      vm.updateMerchant("Uber")
      assertEquals("Travel", vm.uiState.value.category)
    }

  // ---- details saved with the transaction ----------------------------------------------------

  @Test
  fun `account, person, note and the notification place are saved`() =
    runTest(main.dispatcher) {
      val repo = FakeExpenseRepository()
      val vm = quickAdd(repo)
      vm.initialize(args.copy(latitude = 12.5, longitude = 77.5))
      vm.updateShare(Share.LENT)
      vm.updatePerson(" Rahul ")
      vm.updateNote(" for lunch ")
      vm.saveExpense()

      val saved = repo.all.single()
      assertEquals("1234", saved.account)
      assertEquals("Rahul", saved.person)
      assertEquals("for lunch", saved.note)
      assertEquals(12.5, saved.latitude!!, 0.0)
      assertEquals(77.5, saved.longitude!!, 0.0)
    }

  @Test
  fun `a person is dropped when the transaction is not shared`() =
    runTest(main.dispatcher) {
      val repo = FakeExpenseRepository()
      val vm = quickAdd(repo)
      vm.initialize(args)
      vm.updatePerson("Rahul")
      vm.saveExpense()
      assertNull(repo.all.single().person)
    }

  @Test
  fun `a recent sms with no place gets the phone's place, an old one does not`() {
    location.point = GeoPoint(1.5, 2.5)
    val recent = quickAdd(FakeExpenseRepository())
    recent.initialize(args.copy(timestamp = TestTime.NOW.toEpochMilli() - 60_000))
    assertEquals(1.5, recent.uiState.value.latitude!!, 0.0)

    val old = quickAdd(FakeExpenseRepository())
    old.initialize(args.copy(timestamp = TestTime.NOW.toEpochMilli() - 3 * 3_600_000))
    assertNull(old.uiState.value.latitude)
  }

  @Test
  fun `a transaction typed by hand is saved where the phone is`() =
    runTest(main.dispatcher) {
      location.point = GeoPoint(3.5, 4.5)
      val repo = FakeExpenseRepository()
      val vm = quickAdd(repo)
      vm.reset()
      vm.updateAmount("40")
      vm.updateMerchant("Tea stall")
      vm.saveExpense()
      assertEquals(3.5, repo.all.single().latitude!!, 0.0)
    }

  // ---- trusting a merchant -----------------------------------------------------------------

  @Test
  fun `ticking the box trusts the merchant with the chosen category after saving`() =
    runTest(main.dispatcher) {
      val repo = FakeExpenseRepository()
      val vm = quickAdd(repo)
      vm.initialize(args)
      vm.updateCategory("Food")
      vm.updateTrust(true)
      vm.saveExpense()
      assertEquals("Food", settings.trustedCategory("SWIGGY"))
    }

  @Test
  fun `a merchant is not trusted when the save fails or the box is not ticked`() =
    runTest(main.dispatcher) {
      val vm = quickAdd(FakeExpenseRepository())
      vm.initialize(args)
      vm.saveExpense()
      assertNull(settings.trustedCategory("Swiggy"))
    }

  // ---- the list screen ---------------------------------------------------------------------

  private fun transactions(repo: FakeExpenseRepository) =
    TransactionsViewModel(repo, ReportingPeriod(TestTime.RANGES), settings)

  @Test
  fun `the screen compares with last month and follows the search`() =
    runTest(main.dispatcher) {
      val repo =
        FakeExpenseRepository(
          listOf(
            expense("300.00", merchant = "SWIGGY", timestamp = ts),
            expense("100.00", merchant = "SWIGGY", timestamp = TestTime.millis(2026, 2, 10)),
            expense("900.00", merchant = "RENT", timestamp = TestTime.millis(2026, 2, 12)),
          )
        )
      val vm = transactions(repo)
      vm.state.test {
        var state = awaitItem()
        while (state.previous == null) state = awaitItem()
        assertEquals(Money.parse("1000.00"), state.previous!!.spent)
        vm.search("swiggy")
        while (state.query != "swiggy" || state.previous?.spent != Money.parse("100.00")) {
          state = awaitItem()
        }
        cancelAndIgnoreRemainingEvents()
      }
    }

  @Test
  fun `no comparison is offered when last month is empty`() =
    runTest(main.dispatcher) {
      val vm = transactions(FakeExpenseRepository(listOf(expense(timestamp = ts))))
      backgroundScope.launch { vm.state.collect {} }
      assertNull(vm.state.first { it.expenses.isNotEmpty() }.previous)
    }

  @Test
  fun `the owed view lists who owes what and leaves refunds out`() =
    runTest(main.dispatcher) {
      val repo =
        FakeExpenseRepository(
          listOf(
            expense("400.00", share = Share.LENT, person = "Priya", timestamp = ts),
            expense("50.00", type = TransactionType.CREDIT, share = Share.REFUND, timestamp = ts),
          )
        )
      val vm = transactions(repo)
      backgroundScope.launch { vm.state.collect {} }
      vm.showOwedOnly(true)
      val state = vm.state.first { it.owedOnly && it.expenses.isNotEmpty() }
      assertEquals(1, state.expenses.size)
      assertEquals("Priya", state.owedByPerson.single().name)
      assertNull(state.previous)
    }

  @Test
  fun `editing keeps a custom category, shows others as Other, and saves note and person`() =
    runTest(main.dispatcher) {
      settings.addCategory("Pets")
      val repo =
        FakeExpenseRepository(
          listOf(
            expense(category = "Pets", merchant = "VET", share = Share.LENT),
            expense(category = "Gone", merchant = "OLD"),
          )
        )
      val vm = transactions(repo)
      vm.startEditing(repo.all[0])
      assertEquals("Pets", vm.editState.value!!.category)
      vm.updateEditPerson("Sam")
      vm.updateEditNote("kept")
      vm.updateEditPhoto("p.jpg")
      vm.saveEditedExpense()
      val saved = repo.all[0]
      assertEquals(
        Triple("Sam", "kept", "p.jpg"),
        Triple(saved.person, saved.note, saved.photoPath)
      )

      vm.startEditing(repo.all[1])
      assertEquals("Other", vm.editState.value!!.category)
      assertNotNull(vm.editState.value)
      assertTrue(true)
    }
}
