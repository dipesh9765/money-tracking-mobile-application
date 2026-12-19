package com.expenseinterceptor.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.PersonShare
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.SplitShares
import com.expenseinterceptor.domain.model.TransactionType

/**
 * Says whether a transaction is the user's own spending, shared with others, lent or repaid.
 * [amountText] is the full amount as typed or stored, so the part owed to the user can be shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareChoice(
  type: TransactionType,
  share: Share,
  myShare: String,
  person: String,
  amountText: String,
  onShare: (Share) -> Unit,
  onMyShare: (String) -> Unit,
  onPerson: (String) -> Unit,
) {
  val options =
    if (type == TransactionType.CREDIT) listOf(Share.MINE, Share.REPAYMENT, Share.REFUND)
    else listOf(Share.MINE, Share.SPLIT, Share.LENT)
  val amount = Money.parse(amountText)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      "Counts as",
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      options.forEachIndexed { index, option ->
        SegmentedButton(
          selected = share == option,
          onClick = {
            // The list of people only makes sense for a split.
            if (option != Share.SPLIT && SplitShares.decode(person).isNotEmpty()) onPerson("")
            onShare(option)
          },
          shape = SegmentedButtonDefaults.itemShape(index, options.size),
          label = { Text(option.label()) },
        )
      }
    }
    val people = if (share == Share.SPLIT) SplitShares.decode(person) else emptyList()
    if (share == Share.SPLIT && people.isEmpty()) {
      FilledField(
        value = myShare,
        onValueChange = onMyShare,
        label = "Your share",
        keyboardType = KeyboardType.Decimal,
      )
      if (amount != null && amount.isPositive) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("Half" to 2L, "A third" to 3L).forEach { (name, parts) ->
            AssistChip(
              onClick = { onMyShare(Money.ofMinor(amount.minor / parts).toPlainString()) },
              label = { Text(name) },
            )
          }
        }
      }
    }
    if (people.isNotEmpty()) {
      SplitPeople(people, amount) { onPerson(SplitShares.encode(it)) }
    } else if (share == Share.SPLIT || share == Share.LENT || share == Share.REPAYMENT) {
      FilledField(
        value = person,
        onValueChange = onPerson,
        label =
          if (share == Share.REPAYMENT) "Paid back by (optional)" else "Who owes you (optional)",
      )
    }
    if (share == Share.SPLIT && people.isEmpty()) {
      TextButton(
        onClick = { onPerson(SplitShares.encode(listOf(PersonShare(person.trim(), "")))) }
      ) {
        Text("Give each person a share")
      }
    }
    if (share == Share.REFUND) {
      Text(
        "Lowers what you spent. It is not counted as money received.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.tertiary,
      )
    }
    owedHint(share, amount, myShare, person)?.let {
      Text(
        it,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.tertiary,
      )
    }
  }
}

/**
 * "₹750.00 will show as owed to you", or null when nothing is owed or the numbers are not valid.
 */
private fun owedHint(share: Share, amount: Money?, myShare: String, person: String): String? {
  if (amount == null || !amount.isPositive) return null
  val owed =
    when (share) {
      Share.SPLIT -> {
        val people = SplitShares.decode(person)
        val own =
          if (people.isEmpty()) Share.parseOwnPart(myShare, amount)
          else SplitShares.leftOver(amount, people)
        own?.let { people.filter { it.paid }.fold(amount - it) { left, part -> left - part.money } }
      }
      Share.LENT -> amount
      else -> null
    }
  return owed?.takeIf { it.isPositive }?.let { "${it.format()} will show as owed to you" }
}

/** One row per person with their part, whether they paid it, and what is left for the user. */
@Composable
private fun SplitPeople(
  people: List<PersonShare>,
  amount: Money?,
  onChange: (List<PersonShare>) -> Unit,
) {
  fun replace(index: Int, person: PersonShare) =
    onChange(people.toMutableList().also { it[index] = person })

  people.forEachIndexed { index, person ->
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FilledField(
        value = person.name,
        onValueChange = { replace(index, person.copy(name = it)) },
        label = "Name",
        modifier = Modifier.weight(1f),
      )
      FilledField(
        value = person.amount,
        onValueChange = { if (AMOUNT_TYPED.matches(it)) replace(index, person.copy(amount = it)) },
        label = "Owes",
        modifier = Modifier.width(112.dp),
        keyboardType = KeyboardType.Decimal,
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      Row(
        modifier =
          Modifier.weight(1f)
            .heightIn(min = 48.dp)
            .toggleable(
              value = person.paid,
              role = Role.Checkbox,
              onValueChange = { replace(index, person.copy(paid = it)) },
            ),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Checkbox(checked = person.paid, onCheckedChange = null)
        Text("Paid me", modifier = Modifier.padding(start = 8.dp))
      }
      TextButton(onClick = { onChange(people.filterIndexed { i, _ -> i != index }) }) {
        Text("Remove")
      }
    }
  }
  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    AssistChip(
      onClick = { onChange(people + PersonShare("", "")) },
      label = { Text("Add person") },
    )
    if (amount != null && amount.isPositive) {
      AssistChip(
        onClick = { onChange(SplitShares.equally(amount, people)) },
        label = { Text("Split equally") },
      )
    }
  }
  val own = amount?.let { SplitShares.leftOver(it, people) }
  if (own != null) {
    Text("Your part: ${own.format()}", style = MaterialTheme.typography.bodyMedium)
  }
  Text(
    "Tick Paid me for cash. If you record the incoming payment as a Repayment, leave it unticked.",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

private val AMOUNT_TYPED = Regex("""\d{0,12}(\.\d{0,2})?""")

fun Share.label(): String =
  when (this) {
    Share.MINE -> "Mine"
    Share.SPLIT -> "Split"
    Share.LENT -> "Lent"
    Share.REPAYMENT -> "Repayment"
    Share.REFUND -> "Refund"
  }
