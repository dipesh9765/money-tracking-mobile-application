package com.expenseinterceptor.domain.model

/** What one person owes of a split bill. [amount] is the text as typed. */
data class PersonShare(val name: String, val amount: String, val paid: Boolean = false) {
  val money: Money
    get() = Money.parse(amount) ?: Money.ZERO
}

/**
 * The people in a split, kept as readable text in [Expense.person], for example `Sam: 120; Ganesh:
 * 60 paid`. That way the database, CSV, Excel and backups carry them as they are. Any other text is
 * one person's name, as before.
 */
object SplitShares {
  private const val SEPARATOR = "; "
  private val ENTRY = Regex("""([^:;]*): ?(\d*(?:\.\d{0,2})?)( paid)?""")

  /** The people in [text], or an empty list when it is not in the form written by [encode]. */
  fun decode(text: String?): List<PersonShare> {
    if (text.isNullOrBlank()) return emptyList()
    val matches = text.split(SEPARATOR).map { ENTRY.matchEntire(it) ?: return emptyList() }
    return matches.map {
      val (name, amount, paid) = it.destructured
      PersonShare(name, amount, paid.isNotEmpty())
    }
  }

  fun encode(people: List<PersonShare>): String =
    people.joinToString(SEPARATOR) {
      val name = it.name.replace(":", "").replace(";", "")
      "$name: ${it.amount}" + if (it.paid) " paid" else ""
    }

  /** Gives everyone the same part of [total], the user included; odd paise stay with the user. */
  fun equally(total: Money, people: List<PersonShare>): List<PersonShare> {
    val each = Money.ofMinor(total.minor / (people.size + 1)).toPlainString()
    return people.map { it.copy(amount = each) }
  }

  /**
   * The user's own part of a split of [amount]. With people listed it is what they leave over;
   * otherwise it is [typed]. Null when a person lacks a name or amount, or the parts do not fit.
   */
  fun ownPart(typed: String, person: String, amount: Money): Money? {
    val people = decode(person.trim())
    if (people.isEmpty()) return Share.parseOwnPart(typed, amount)
    if (people.any { it.name.isBlank() || !it.money.isPositive }) return null
    return leftOver(amount, people)
  }

  /** What [people] leave of [amount], or null when they take more than it. Names are not needed. */
  fun leftOver(amount: Money, people: List<PersonShare>): Money? =
    people.fold(amount) { left, part -> left - part.money }.takeIf { it >= Money.ZERO }

  /** Why [ownPart] gave nothing. */
  fun error(person: String): String =
    if (decode(person.trim()).isEmpty()) "Your share must be from 0 up to the full amount"
    else
      "Check the split: each person needs a name and amount, and the parts cannot exceed the bill"
}
