package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money

/** One category's part of the spending. [share] is from 0 to 1. */
data class CategoryShare(val category: String, val amount: Money, val share: Float)

/** What one person owes the user across a list of transactions. */
data class PersonOwed(val name: String, val amount: Money)

/** Totals for a list of transactions. */
data class ExpenseSummary(val spent: Money, val received: Money, val count: Int) {
  /** Money out minus money in; negative when more came in than went out. */
  val net: Money
    get() = spent - received

  companion object {
    /** Who owes the user what, largest first. Rows with no name are grouped as [UNNAMED]. */
    fun owedByPerson(expenses: List<Expense>): List<PersonOwed> =
      expenses
        .filter { it.owed != Money.ZERO }
        .groupBy { it.person?.trim().orEmpty().lowercase() }
        .map { (_, rows) ->
          PersonOwed(
            rows.firstNotNullOfOrNull { it.person?.trim()?.takeIf { name -> name.isNotEmpty() } }
              ?: UNNAMED,
            rows.fold(Money.ZERO) { sum, e -> sum + e.owed },
          )
        }
        .filter { it.amount.isPositive }
        .sortedByDescending { it.amount }

    const val UNNAMED = "No name"

    /** The user's own spending per category, largest first, less refunds. Credits are left out. */
    fun byCategory(expenses: List<Expense>): List<CategoryShare> {
      val spent =
        expenses
          .filter { it.spendEffect != Money.ZERO }
          .groupBy { it.category }
          .mapValues { (_, rows) -> rows.fold(Money.ZERO) { sum, e -> sum + e.spendEffect } }
          .filterValues { it.isPositive }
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
      expenses.forEach {
        spent += it.spendEffect
        if (it.isCredit) received += it.counted
      }
      return ExpenseSummary(spent, received, expenses.size)
    }
  }
}
