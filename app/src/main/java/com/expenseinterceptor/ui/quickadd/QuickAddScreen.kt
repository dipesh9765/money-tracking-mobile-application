package com.expenseinterceptor.ui.quickadd

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.domain.sms.SmsParser
import com.expenseinterceptor.ui.components.CategoryRow
import com.expenseinterceptor.ui.components.FilledField
import com.expenseinterceptor.ui.components.ShareChoice
import com.expenseinterceptor.ui.components.categoryChoices

/** Quick Add form, shown as a bottom sheet over whatever is behind it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddScreen(viewModel: QuickAddViewModel, onDismiss: () -> Unit, onSaved: () -> Unit) {
  val uiState by viewModel.uiState.collectAsState()
  val customCategories by viewModel.customCategories.collectAsState()

  // Handle successful save
  LaunchedEffect(uiState.isSaved) {
    if (uiState.isSaved) {
      onSaved()
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    // unslop-anything-ignore unvirtualized-list
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Text("Add expense", style = MaterialTheme.typography.titleLarge)

      TextField(
        value = uiState.amount,
        onValueChange = viewModel::updateAmount,
        label = { Text("Amount") },
        prefix = { Text("₹", style = MaterialTheme.typography.displaySmall) },
        textStyle = MaterialTheme.typography.displaySmall,
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors =
          TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
          ),
        modifier = Modifier.fillMaxWidth()
      )

      FilledField(
        value = uiState.merchant,
        onValueChange = viewModel::updateMerchant,
        label = "Merchant / Description"
      )

      CategoryRow(
        selected = uiState.category,
        custom = categoryChoices(customCategories, uiState.category),
        onSelect = viewModel::updateCategory
      )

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

      FilledField(
        value = uiState.title,
        onValueChange = viewModel::updateTitle,
        label = "Title (optional)"
      )

      FilledField(
        value = uiState.note,
        onValueChange = viewModel::updateNote,
        label = "Note (optional)"
      )

      if (uiState.type == TransactionType.DEBIT && SmsParser.namesAPayee(uiState.merchant)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.fillMaxWidth()
              .toggleable(
                value = uiState.trustMerchant,
                role = Role.Checkbox,
                onValueChange = viewModel::updateTrust,
              )
        ) {
          Checkbox(checked = uiState.trustMerchant, onCheckedChange = null)
          Text(
            "Save later payments to this merchant without asking",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 12.dp)
          )
        }
      }

      if (uiState.errorMessage != null) {
        Text(
          text = uiState.errorMessage!!,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium
        )
      }

      Button(
        onClick = viewModel::saveExpense,
        enabled = !uiState.isSaving,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(28.dp)
      ) {
        if (uiState.isSaving) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.padding(end = 8.dp)
          )
        }
        Text(if (uiState.isSaving) "Saving..." else "Save expense")
      }
    }
  }
}
