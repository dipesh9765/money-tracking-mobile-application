package com.expenseinterceptor.ui.quickadd

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.sms.SmsParser
import com.expenseinterceptor.ui.components.AmountCard
import com.expenseinterceptor.ui.components.AmountField
import com.expenseinterceptor.ui.components.CategoryRow
import com.expenseinterceptor.ui.components.FormSheet
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.GroupField
import com.expenseinterceptor.ui.components.ReceiptPhoto
import com.expenseinterceptor.ui.components.RowDivider
import com.expenseinterceptor.ui.components.ShareChoice
import com.expenseinterceptor.ui.components.SwitchRow
import com.expenseinterceptor.ui.components.categoryChoices
import com.expenseinterceptor.ui.components.gloss

/** Quick Add form, shown as a bottom sheet over whatever is behind it. */
@Composable
fun QuickAddScreen(viewModel: QuickAddViewModel, onDismiss: () -> Unit, onSaved: () -> Unit) {
  val uiState by viewModel.uiState.collectAsState()
  val customCategories by viewModel.customCategories.collectAsState()

  val haptics = LocalHapticFeedback.current
  LaunchedEffect(uiState.isSaved) {
    if (uiState.isSaved) {
      haptics.performHapticFeedback(HapticFeedbackType.Confirm)
      onSaved()
    }
  }
  LaunchedEffect(uiState.errorMessage) {
    if (uiState.errorMessage != null) haptics.performHapticFeedback(HapticFeedbackType.Reject)
  }

  FormSheet(
    title = "Add expense",
    onDismiss = onDismiss,
    footer = {
      if (uiState.errorMessage != null) {
        Text(
          text = uiState.errorMessage!!,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      Button(
        onClick = viewModel::saveExpense,
        enabled = !uiState.isSaving,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).gloss(RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
      ) {
        if (uiState.isSaving) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.padding(end = 8.dp),
          )
        }
        Text(if (uiState.isSaving) "Saving..." else "Save expense")
      }
    },
  ) {
    // The keypad opens on an empty form, so adding starts with the number.
    val amountFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
      if (viewModel.uiState.value.amount.isEmpty()) amountFocus.requestFocus()
    }
    AmountCard {
      AmountField(uiState.amount, viewModel::updateAmount, Modifier.focusRequester(amountFocus))
    }

    GroupCard {
      GroupField(uiState.merchant, viewModel::updateMerchant, "Merchant / Description")
      RowDivider()
      GroupField(uiState.title, viewModel::updateTitle, "Title (optional)")
      RowDivider()
      GroupField(uiState.note, viewModel::updateNote, "Note (optional)")
    }

    Box(Modifier.padding(horizontal = 16.dp)) {
      CategoryRow(
        selected = uiState.category,
        custom = categoryChoices(customCategories, uiState.category),
        onSelect = viewModel::updateCategory,
      )
    }

    GroupCard {
      Box(Modifier.padding(16.dp)) {
        ShareChoice(
          type = uiState.type,
          share = uiState.share,
          myShare = uiState.myShare,
          person = uiState.person,
          amountText = uiState.amount,
          onShare = viewModel::updateShare,
          onMyShare = viewModel::updateMyShare,
          onPerson = viewModel::updatePerson,
        )
      }
    }

    GroupCard {
      Box(Modifier.padding(16.dp)) {
        ReceiptPhoto(photoPath = uiState.photoPath, onChange = viewModel::updatePhoto)
      }
    }

    if (uiState.type == TransactionType.DEBIT && SmsParser.namesAPayee(uiState.merchant)) {
      GroupCard {
        SwitchRow(
          title = "Save automatically",
          detail = "Save later payments to this merchant without asking",
          icon = Icons.Default.Bolt,
          iconColor = MaterialTheme.colorScheme.primary,
          checked = uiState.trustMerchant,
          onChange = viewModel::updateTrust,
        )
      }
    }
  }
}
