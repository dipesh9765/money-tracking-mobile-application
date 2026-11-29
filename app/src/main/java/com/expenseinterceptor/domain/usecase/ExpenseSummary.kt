package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money

/** One category's part of the spending. [share] is from 0 to 1. */
data class CategoryShare(val category: String, val amount: Money, val share: Float)

/** Totals for a list of transactions. */
data class ExpenseSummary(val spent: Money, val received: Money, val count: Int) {
  /** Money out minus money in; negative when more came in than went out. */
  val net: Money
    get() = spent - received

  companion object {
    /** The user's own spending per category, largest first. Credits and zero parts are left out. */
    fun byCategory(expenses: List<Expense>): List<CategoryShare> {
      val spent =
        expenses
          .filter { !it.isCredit && it.counted.isPositive }
          .groupBy { it.category }
          .mapValues { (_, rows) -> rows.fold(Money.ZERO) { sum, e -> sum + e.counted } }
      val total = spent.values.fold(Money.ZERO) { sum, m -> sum + m }
      if (!total.isPositive) return emptyList()
      return spent.entries
        .sortedByDescending { it.value }
        .map { (category, amount) ->
          CategoryShare(category, amount, amount.minor.toFloat() / total.minor)
        }
    }

    fun of(expenses: List<Expense>): ExpenseSummary {
      var spent = Money.ZERO
      var received = Money.ZERO
      expenses.forEach { if (it.isCredit) received += it.counted else spent += it.counted }
      return ExpenseSummary(spent, received, expenses.size)
    }
  }
}
