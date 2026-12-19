package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.sms.SmsParser
import kotlin.math.abs

/** A payment to one merchant that comes round about once a month. */
data class RecurringPayment(
  val merchant: String,
  /** The usual amount (the middle one of the payments seen). */
  val amount: Money,
  val count: Int,
  val lastPaid: Long,
  /** When the next one is due, a month after the last one. */
  val nextExpected: Long,
  /** The due day has passed and no payment has been recorded for it. */
  val overdue: Boolean,
)

/**
 * Finds rent, EMIs and subscriptions in the saved transactions.
 *
 * shortcut: monthly payments only (a gap of 25 to 35 days), no weekly or yearly ones; add other gap
 * ranges here if those are wanted.
 */
object RecurringPayments {
  private const val DAY_MILLIS = 86_400_000L
  private const val MIN_PAYMENTS = 3
  private const val MIN_GAP_DAYS = 25L
  private const val MAX_GAP_DAYS = 35L
  private const val SAME_AMOUNT_TENTH = 10
  private const val STEADY_NUMERATOR = 3
  private const val STEADY_DENOMINATOR = 4

  /** Monthly payments that are still going, soonest due first. [now] is epoch milliseconds. */
  fun detect(expenses: List<Expense>, now: Long): List<RecurringPayment> =
    expenses
      .filter { !it.isCredit && it.share != Share.LENT }
      .mapNotNull { row -> payee(row)?.let { it to row } }
      .groupBy({ it.first.lowercase() }, { it })
      .mapNotNull { (_, rows) -> analyse(rows.sortedBy { it.second.timestamp }, now) }
      .sortedBy { it.nextExpected }

  /** Who was paid: the merchant, or the title where the merchant names no one. */
  private fun payee(row: Expense): String? =
    listOfNotNull(row.merchant, row.title).firstOrNull(SmsParser::namesAPayee)?.trim()

  private fun analyse(named: List<Pair<String, Expense>>, now: Long): RecurringPayment? {
    if (named.size < MIN_PAYMENTS) return null
    val rows = named.map { it.second }
    val typical = rows.map { it.amount.minor }.sorted()[rows.size / 2]
    // Within a tenth of the usual amount, for at least three payments in four.
    val steady = rows.count { abs(it.amount.minor - typical) * SAME_AMOUNT_TENTH <= typical }
    val gaps = rows.zipWithNext { a, b -> (b.timestamp - a.timestamp) / DAY_MILLIS }.sorted()
    val gap = gaps[gaps.size / 2]
    val last = rows.last()
    // Two missed months in a row means it has stopped.
    val stopped = now - last.timestamp > 2 * gap * DAY_MILLIS
    val uneven = steady * STEADY_DENOMINATOR < rows.size * STEADY_NUMERATOR
    if (uneven || stopped || gap !in MIN_GAP_DAYS..MAX_GAP_DAYS) return null
    val nextExpected = last.timestamp + gap * DAY_MILLIS
    return RecurringPayment(
      merchant = named.last().first,
      amount = Money.ofMinor(typical),
      count = rows.size,
      lastPaid = last.timestamp,
      nextExpected = nextExpected,
      overdue = now - nextExpected >= DAY_MILLIS,
    )
  }
}
