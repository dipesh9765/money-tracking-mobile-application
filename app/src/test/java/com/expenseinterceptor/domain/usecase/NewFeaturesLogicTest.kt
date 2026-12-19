package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.DateRange
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.sms.ParseResult
import com.expenseinterceptor.domain.sms.SmsParser
import com.expenseinterceptor.support.TestTime
import com.expenseinterceptor.support.expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesLogicTest {

  private val credit = TransactionType.CREDIT

  // ---- refunds ------------------------------------------------------------------------------

  @Test
  fun `a refund lowers spending and is not counted as received`() {
    val summary =
      ExpenseSummary.of(
        listOf(
          expense("500.00"),
          expense("120.00", type = credit, share = Share.REFUND),
          expense("1000.00", type = credit),
        )
      )
    assertEquals(Money.parse("380.00"), summary.spent)
    assertEquals(Money.parse("1000.00"), summary.received)
  }

  @Test
  fun `a refund lowers its own category and never makes one negative`() {
    val shares =
      ExpenseSummary.byCategory(
        listOf(
          expense("500.00", category = "Shopping"),
          expense("200.00", category = "Shopping", type = credit, share = Share.REFUND),
          expense("100.00", category = "Food"),
          expense("300.00", category = "Travel", type = credit, share = Share.REFUND),
        )
      )
    assertEquals(listOf("Shopping", "Food"), shares.map { it.category })
    assertEquals(Money.parse("300.00"), shares.first().amount)
  }

  @Test
  fun `a refund only fits money coming in and adds nothing to what is owed`() {
    assertTrue(Share.REFUND.allowedFor(credit))
    assertTrue(!Share.REFUND.allowedFor(TransactionType.DEBIT))
    assertEquals(Money.ZERO, expense("50.00", type = credit, share = Share.REFUND).owed)
  }

  // ---- who owes ----------------------------------------------------------------------------

  @Test
  fun `owed money is grouped by person and repayments reduce it`() {
    val owed =
      ExpenseSummary.owedByPerson(
        listOf(
          expense("1000.00", share = Share.SPLIT, myShare = "250.00", person = "Rahul"),
          expense("300.00", share = Share.LENT, person = "rahul "),
          expense("400.00", share = Share.LENT, person = "Priya"),
          expense("400.00", type = credit, share = Share.REPAYMENT, person = "Priya"),
          expense("90.00", share = Share.LENT),
        )
      )
    assertEquals(listOf("Rahul", "No name"), owed.map { it.name })
    assertEquals(Money.parse("1050.00"), owed.first().amount)
    assertEquals(Money.parse("90.00"), owed.last().amount)
  }

  // ---- repeat payments ----------------------------------------------------------------------

  private fun monthly(merchant: String, amount: String, vararg months: Int) =
    months.map { expense(amount, merchant, timestamp = TestTime.millis(2026, it, 5)) }

  @Test
  fun `a monthly payment is found with its next due date`() {
    val rows = monthly("NETFLIX", "649.00", 1, 2, 3) + monthly("CAFE", "80.00", 3)
    val found = RecurringPayments.detect(rows, TestTime.millis(2026, 3, 20))
    val netflix = found.single()
    assertEquals("NETFLIX", netflix.merchant)
    assertEquals(Money.parse("649.00"), netflix.amount)
    assertEquals(3, netflix.count)
    // gaps were 31 and 28 days; the larger middle one is used
    assertEquals(TestTime.millis(2026, 3, 5) + 31 * 86_400_000L, netflix.nextExpected)
  }

  @Test
  fun `an amount stored as the merchant is named by its title, or left out`() {
    val sip = monthly("Rs 2100.00", "2100.00", 1, 2, 3).map { it.copy(title = "sip") }
    val untitled = monthly("Rs 55.00", "55.00", 1, 2, 3)
    val found = RecurringPayments.detect(sip + untitled, TestTime.millis(2026, 3, 20))
    assertEquals(listOf("sip"), found.map { it.merchant })
    assertFalse(found.single().overdue)
  }

  @Test
  fun `a due day that has passed is marked overdue`() {
    val rows = monthly("NETFLIX", "649.00", 1, 2, 3)
    assertTrue(RecurringPayments.detect(rows, TestTime.millis(2026, 4, 20)).single().overdue)
  }

  @Test
  fun `payments that are too few, too uneven or stopped are not repeat payments`() {
    val now = TestTime.millis(2026, 6, 1)
    assertTrue(RecurringPayments.detect(monthly("TWICE", "100.00", 3, 4), now).isEmpty())
    val uneven =
      listOf("100.00", "900.00", "100.00").zip(listOf(1, 2, 3)).map { (a, m) ->
        expense(a, "UNEVEN", timestamp = TestTime.millis(2026, m, 5))
      }
    assertTrue(RecurringPayments.detect(uneven, TestTime.millis(2026, 3, 20)).isEmpty())
    assertTrue(RecurringPayments.detect(monthly("OLD GYM", "999.00", 1, 2, 3), now).isEmpty())
    val weekly =
      (0..4).map { expense("50.00", "BUS", timestamp = TestTime.millis(2026, 3, 1 + it * 7)) }
    assertTrue(RecurringPayments.detect(weekly, TestTime.millis(2026, 4, 1)).isEmpty())
  }

  // ---- previous period ---------------------------------------------------------------------

  @Test
  fun `the period before a whole month is the previous month, otherwise the same length`() {
    val ranges = TestTime.RANGES
    val march = ranges.currentMonth()
    // Today is 15 March, so the running month is compared with 1 to 15 February.
    assertEquals(
      DateRange(TestTime.millis(2026, 2, 1, 0), TestTime.millis(2026, 2, 16, 0)),
      ranges.previous(march),
    )
    val february = ranges.shiftMonth(march, -1)
    assertEquals(ranges.shiftMonth(february, -1), ranges.previous(february))

    val tenDays = DateRange(march.startMillis, march.startMillis + 10 * 86_400_000L)
    assertEquals(
      DateRange(march.startMillis - 10 * 86_400_000L, march.startMillis),
      ranges.previous(tenDays),
    )
  }

  // ---- account from the sms -----------------------------------------------------------------

  private val parser = SmsParser()

  @Test
  fun `the account or card digits are read from common bank wording`() {
    listOf(
        "Rs.500.00 debited from A/c XX1234 at SHOP on 10-03-26" to "1234",
        "Rs 500 debited from a/c no. XXXX5678 at SHOP" to "5678",
        "INR 500 spent on Card ending 9012 at SHOP" to "9012",
        "Rs 500 spent using HDFC Credit Card XX3456 at SHOP" to "3456",
        "Rs 500 debited from A/c *7890 at SHOP" to "7890",
        "Rs 500 debited from A/c 1234567890 at SHOP" to null,
        "Rs 500 paid at SHOP" to null,
      )
      .forEach { (text, expected) -> assertEquals(text, expected, parser.extractAccount(text)) }
  }

  @Test
  fun `a parsed message carries the account`() {
    val result =
      parser.parse(
        "VM-HDFCBK-S",
        "Rs.1,234.50 debited from A/c XX1234 at BIG BAZAAR",
        listOf("HDFCBK")
      )
    assertEquals("1234", (result as ParseResult.Parsed).transaction.account)
    val none = parser.parse("VM-HDFCBK-S", "Rs 10.00 debited at TEA STALL", listOf("HDFCBK"))
    assertNull((none as ParseResult.Parsed).transaction.account)
  }
}
