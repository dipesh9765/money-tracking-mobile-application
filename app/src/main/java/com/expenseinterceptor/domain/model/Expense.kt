package com.expenseinterceptor.domain.model

/** Categories offered when classifying a transaction. Stored by [displayName]. */
enum class ExpenseCategory(val displayName: String) {
  FOOD("Food"),
  TRAVEL("Travel"),
  BILLS("Bills"),
  SHOPPING("Shopping"),
  ENTERTAINMENT("Entertainment"),
  HEALTH("Health"),
  OTHER("Other");

  companion object {
    /** Marks a transaction found by a scan that the user has not classified yet. */
    const val UNCATEGORIZED = "Uncategorized"

    fun fromDisplayName(name: String): ExpenseCategory =
      entries.firstOrNull { it.displayName == name } ?: OTHER
  }
}

/**
 * How a transaction counts toward the user's own spending. A bill paid for flatmates or money lent
 * to a friend is not an expense; what others owe comes back later as a [REPAYMENT].
 */
enum class Share {
  /** The whole amount is the user's own. */
  MINE,
  /** A debit shared with others; only the user's part counts, the rest is owed to the user. */
  SPLIT,
  /** A debit that is a loan; none of it counts and all of it is owed to the user. */
  LENT,
  /** A credit that pays back something owed to the user; it is not income. */
  REPAYMENT;

  fun allowedFor(type: TransactionType): Boolean =
    when (this) {
      MINE -> true
      SPLIT,
      LENT -> type == TransactionType.DEBIT
      REPAYMENT -> type == TransactionType.CREDIT
    }

  companion object {
    fun fromText(text: String?): Share =
      entries.firstOrNull { it.name.equals(text?.trim(), ignoreCase = true) } ?: MINE

    /** The user's part of a split, or null unless [text] is an amount from zero up to [amount]. */
    fun parseOwnPart(text: String, amount: Money): Money? =
      Money.parse(text)?.takeIf { it >= Money.ZERO && it <= amount }
  }
}

/** One recorded transaction. */
data class Expense(
  val id: Long = 0,
  val amount: Money,
  val merchant: String,
  val category: String,
  val timestamp: Long,
  val type: TransactionType = TransactionType.DEBIT,
  val bank: String = UNKNOWN_BANK,
  val title: String? = null,
  val originalSms: String? = null,
  /** Stable identity of the source SMS, so the same message is never recorded twice. */
  val dedupeKey: String? = null,
  val share: Share = Share.MINE,
  /** The user's own part of a [Share.SPLIT]; null for every other kind. */
  val myShare: Money? = null,
) {
  val isCredit: Boolean
    get() = type == TransactionType.CREDIT

  /** What counts as the user's own money out (debit) or in (credit). */
  val counted: Money
    get() =
      when (share) {
        Share.MINE -> amount
        Share.SPLIT -> myShare ?: amount
        Share.LENT,
        Share.REPAYMENT -> Money.ZERO
      }

  /** What this row adds to the money others owe the user; negative for a repayment. */
  val owed: Money
    get() =
      when (share) {
        Share.MINE -> Money.ZERO
        Share.SPLIT -> amount - counted
        Share.LENT -> amount
        Share.REPAYMENT -> -amount
      }

  companion object {
    const val UNKNOWN_BANK = "Unknown Bank"
  }
}
