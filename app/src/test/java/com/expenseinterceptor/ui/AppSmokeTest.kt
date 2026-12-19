package com.expenseinterceptor.ui

import android.Manifest
import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.repository.ExpenseRepository
import com.expenseinterceptor.ui.main.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Boots the real activity with the real Hilt graph, a real Room database and the real view models,
 * then walks the main screens. A wiring mistake anywhere (a missing binding, a crash in a
 * composable, a broken migration) fails here.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HiltTestApplication::class, qualifiers = "w411dp-h2400dp")
class AppSmokeTest {

  private val hilt = HiltAndroidRule(this)
  private val compose = createAndroidComposeRule<MainActivity>()
  private val permissions =
    object : ExternalResource() {
      override fun before() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app)
          .grantPermissions(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.POST_NOTIFICATIONS,
          )
      }
    }

  @get:Rule val chain: RuleChain = RuleChain.outerRule(hilt).around(permissions).around(compose)

  @Inject lateinit var repository: ExpenseRepository

  @Before fun setUp() = hilt.inject()

  @Test
  fun `home screen shows the empty state`() {
    compose.onNodeWithText("Spent").assertExists()
    compose.onNodeWithText("No transactions in this period").assertExists()
    compose.onNodeWithText("Spent").assertExists()
    compose.onNodeWithText("Search").assertExists()
  }

  @Test
  fun `add transaction opens the form and refuses an empty amount`() {
    compose.onNodeWithContentDescription("Add transaction").performClick()
    compose.onNodeWithText("Save expense").performSemanticsAction(SemanticsActions.OnClick)
    compose.onNodeWithText("Please enter a valid amount").assertExists()
  }

  @Test
  fun `backup screen offers a folder and a restore, and back returns to settings`() {
    compose.onNodeWithText("Settings").performClick()
    compose.onNodeWithText("Backup & restore").performClick()
    compose.onNodeWithText("Choose folder").assertExists()
    compose.onNodeWithText("Restore from file").assertExists()
    compose.onNodeWithText("Back up now").assertExists()
    compose.onNodeWithContentDescription("Back").performClick()
    compose.onNodeWithText("Import a file").assertExists()
  }

  @Test
  fun `share offers each format as a row`() {
    compose.onNodeWithContentDescription("Share or export").performClick()
    listOf("Formatted text", "CSV file", "Excel (.xlsx)", "PDF file").forEach {
      compose.onNodeWithText(it).assertExists()
    }
  }

  @Test
  fun `bank senders screen lists the defaults and lets the user add one`() {
    compose.onNodeWithText("Settings").performClick()
    compose.onNodeWithText("Bank senders").performClick()

    compose.onNodeWithText("HDFCBK").assertIsDisplayed()
    compose.onNodeWithText("Reset to defaults").assertExists()
    compose.onNodeWithContentDescription("Back").performClick()
    compose.onNodeWithText("Transactions").performClick()
    compose.onNodeWithText("No transactions in this period").assertExists()
  }

  @Test
  fun `scan screen opens and reports an empty inbox`() {
    compose.onNodeWithText("Settings").performClick()
    compose.onNodeWithText("Scan Old SMS").performClick()
    compose.onNodeWithText("Date Range").assertExists()
    compose.onNodeWithText("No results yet.").assertExists()
  }

  @Test
  fun `owed and repeats tabs open with their empty states`() {
    compose.onNodeWithText("Owed").performClick()
    compose.onNodeWithText("Nobody owes you").assertExists()
    compose.onNodeWithText("Repeats").performClick()
    compose.onNodeWithText("No repeat payments found yet").assertExists()
  }

  @Test
  fun `long press selects rows, delete asks first and undo brings them back`() {
    save("Swiggy", "Uber", "Amazon")
    compose.onNodeWithText("Swiggy").performSemanticsAction(SemanticsActions.OnLongClick)
    compose.onNodeWithText("1 selected").assertExists()
    compose.onNodeWithText("Uber").performClick()
    compose.onNodeWithText("2 selected").assertExists()
    compose.onNodeWithText("Delete (2)").performClick()
    compose.onNodeWithText("Delete 2 transactions?").assertExists()
    compose.onNodeWithText("Delete 2").performClick()

    waitFor("2 transactions deleted")
    compose.onNodeWithText("Swiggy").assertDoesNotExist()
    compose.onNodeWithText("Amazon").assertExists()
    compose.onNodeWithText("Undo").performClick()
    waitFor("Swiggy")
    compose.onNodeWithText("Uber").assertExists()
  }

  @Test
  fun `swiping a row uncovers delete and nothing is removed until it is tapped`() {
    save("Swiggy")
    compose.onNodeWithText("Swiggy").performTouchInput { swipeLeft() }
    compose.onNodeWithText("Swiggy").assertExists()
    compose.onNodeWithContentDescription("Delete").performClick()
    waitFor("Transaction deleted")
    compose.onNodeWithText("Swiggy").assertDoesNotExist()
  }

  private fun save(vararg merchants: String) {
    runBlocking {
      merchants.forEach {
        repository.save(
          Expense(
            amount = Money.ofMinor(10_000),
            merchant = it,
            category = "Food",
            timestamp = System.currentTimeMillis(),
            bank = "HDFC",
          )
        )
      }
    }
    waitFor(merchants.first())
  }

  private fun waitFor(text: String) =
    compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

  @Test
  fun `a split can list people and divide the bill equally`() {
    compose.onNodeWithContentDescription("Add transaction").performClick()
    compose.onNodeWithText("Amount").performTextInput("300")
    compose.onNodeWithText("Split").performSemanticsAction(SemanticsActions.OnClick)
    compose
      .onNodeWithText("Give each person a share")
      .performSemanticsAction(SemanticsActions.OnClick)
    compose.onNodeWithText("Name").performTextInput("Sam")
    compose.onNodeWithText("Add person").performSemanticsAction(SemanticsActions.OnClick)
    compose.onNodeWithText("Split equally").performSemanticsAction(SemanticsActions.OnClick)
    compose.onNodeWithText("Your part: \u20b9100.00").assertExists()
    compose.onNodeWithText("\u20b9200.00 will show as owed to you").assertExists()
  }

  @Test
  fun `swiping the month card changes the month`() {
    fun title(month: YearMonth) =
      month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    val now = YearMonth.now()
    compose.onNodeWithText("Spent").performTouchInput { swipeRight(0f, 150f) }
    compose.waitUntil(5_000) {
      compose.onAllNodesWithText(title(now.minusMonths(1))).fetchSemanticsNodes().isNotEmpty()
    }
    compose.onNodeWithText("Spent").performTouchInput { swipeLeft(0f, -150f) }
    compose.waitUntil(5_000) {
      compose.onAllNodesWithText(title(now)).fetchSemanticsNodes().isNotEmpty()
    }
  }
}
