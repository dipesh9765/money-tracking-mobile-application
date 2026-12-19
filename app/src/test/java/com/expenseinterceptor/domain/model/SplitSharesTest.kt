package com.expenseinterceptor.domain.model

import com.expenseinterceptor.domain.usecase.ExpenseSummary
import com.expenseinterceptor.domain.usecase.PersonOwed
import com.expenseinterceptor.support.expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SplitSharesTest {

  private val people = listOf(PersonShare("Sam", "120"), PersonShare("Ganesh", "60.50", true))
  private val text = "Sam: 120; Ganesh: 60.50 paid"

  private fun money(text: String) = Money.parse(text)!!

  @Test
  fun `people are written as readable text and read back`() {
    assertEquals(text, SplitShares.encode(people))
    assertEquals(people, SplitShares.decode(text))
    assertEquals("Sam: ", SplitShares.encode(listOf(PersonShare("Sam;:", ""))))
  }

  @Test
  fun `other text stays one name`() {
    listOf(null, "", "Sam", "sam 120 ganesh 60", "note: see chat", "Sam: 120; Ganesh").forEach {
      assertEquals(emptyList<PersonShare>(), SplitShares.decode(it))
    }
  }

  @Test
  fun `the user's part is what the people leave over`() {
    assertEquals(money("119.50"), SplitShares.ownPart("", text, money("300")))
    assertNull(SplitShares.ownPart("", text, money("100")))
    assertNull(SplitShares.ownPart("", "Sam: ", money("100")))
    assertEquals(money("40"), SplitShares.ownPart("40", "Sam", money("100")))
  }

  @Test
  fun `splitting equally leaves the odd paise with the user`() {
    val equal = SplitShares.equally(money("100"), people)
    assertEquals(listOf("33.33", "33.33"), equal.map { it.amount })
  }

  @Test
  fun `a paid part is no longer owed and each person is listed apart`() {
    val row = expense("300.00").copy(share = Share.SPLIT, myShare = money("119.50"), person = text)
    val old = expense("100.00").copy(share = Share.LENT, person = "sam")
    assertEquals(money("120"), row.owed)
    assertEquals(
      listOf(PersonOwed("Sam", money("220"))),
      ExpenseSummary.owedByPerson(listOf(row, old)),
    )
  }
}
