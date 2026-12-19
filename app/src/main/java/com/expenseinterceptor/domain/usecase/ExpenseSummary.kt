package com.expenseinterceptor.domain.usecase

import com.expenseinterceptor.domain.model.Expense
import com.expenseinterceptor.domain.model.Money

/** One category's part of the spending. [share] is from 0 to 1. */
data class CategoryShare(val category: String, val amount: Money, val share: Float)

/**
 * What one person owes the user across a list of transactions; negative when more was repaid than
 * the listed splits and loans.
 */
data class PersonOwed(val name: String, val amount: Money)

/** Totals for a list of transactions. */
data class ExpenseSummary(val spent: Money, val received: Money, val count: Int) {
  companion object {
    /**
     * Who owes the user what, largest first; the amounts add up to the owed total. Rows with no
     * name are grouped as [UNNAMED].
     */
    fun owedByPerson(expenses: List<Expense>): List<PersonOwed> =
      expenses
        .flatMap(::owedParts)
        .groupBy { (name, _) -> name.lowercase() }
        .map { (_, parts) ->
          PersonOwed(
            parts.firstOrNull { it.first.isNotEmpty() }?.first ?: UNNAMED,
            parts.fold(Money.ZERO) { sum, (_, amount) -> sum + amount },
          )
        }
        .filter { it.amount != Money.ZERO }
        .sortedByDescending { it.amount }

    /** Who owes what on one row. Anything the listed people do not cover has no name. */
    private fun owedParts(expense: Expense): List<Pair<String, Money>> {
      val people = expense.people
      if (people.isEmpty()) return listOf(expense.person?.trim().orEmpty() to expense.owed)
      val unpaid = people.filterNot { it.paid }.map { it.name.trim() to it.money }
      val rest = unpaid.fold(expense.owed) { left, (_, amount) -> left - amount }
      return unpaid + ("" to rest)
    }

    const val UNNAMED = "No name"

    /** The user's own spending per category, largest first, less refunds. Credits are left out. */
    fun byCategory(expenses: List<Expense>): List<CategoryShare> {
      val spent = categoryTotals(expenses).filter { (_, amount) -> amount.isPositive }
      val total = spent.fold(Money.ZERO) { sum, (_, amount) -> sum + amount }
      return spent.map { (category, amount) ->
        CategoryShare(category, amount, amount.minor.toFloat() / total.minor)
      }
    }

    /**
     * Net spending per category, largest first; they add up to [spent]. A category that only had
     * refunds is negative.
     */
    fun categoryTotals(expenses: List<Expense>): List<Pair<String, Money>> =
      expenses
        .groupBy { it.category }
        .map { (category, rows) ->
          category to rows.fold(Money.ZERO) { sum, e -> sum + e.spendEffect }
        }
        .filter { (_, amount) -> amount != Money.ZERO }
        .sortedByDescending { (_, amount) -> amount }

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
