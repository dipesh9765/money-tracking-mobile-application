package com.expenseinterceptor.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.Money
import com.expenseinterceptor.domain.model.Share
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
          onClick = { onShare(option) },
          shape = SegmentedButtonDefaults.itemShape(index, options.size),
          label = { Text(option.label()) },
        )
      }
    }
    if (share == Share.SPLIT) {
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
    if (share == Share.SPLIT || share == Share.LENT || share == Share.REPAYMENT) {
      FilledField(
        value = person,
        onValueChange = onPerson,
        label =
          if (share == Share.REPAYMENT) "Paid back by (optional)" else "Who owes you (optional)",
      )
    }
    if (share == Share.REFUND) {
      Text(
        "Lowers what you spent. It is not counted as money received.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.tertiary,
      )
    }
    owedHint(share, amount, myShare)?.let {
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
private fun owedHint(share: Share, amount: Money?, myShare: String): String? {
  if (amount == null || !amount.isPositive) return null
  val owed =
    when (share) {
      Share.SPLIT -> Share.parseOwnPart(myShare, amount)?.let { amount - it }
      Share.LENT -> amount
      else -> null
    }
  return owed?.takeIf { it.isPositive }?.let { "${it.format()} will show as owed to you" }
}

fun Share.label(): String =
  when (this) {
    Share.MINE -> "Mine"
    Share.SPLIT -> "Split"
    Share.LENT -> "Lent"
    Share.REPAYMENT -> "Repayment"
    Share.REFUND -> "Refund"
  }
