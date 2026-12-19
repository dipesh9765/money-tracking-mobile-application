package com.expenseinterceptor.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.data.transfer.ExportFormat
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.ui.components.AmountCard
import com.expenseinterceptor.ui.components.CategoryRow
import com.expenseinterceptor.ui.components.DateButton
import com.expenseinterceptor.ui.components.FormSheet
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.GroupField
import com.expenseinterceptor.ui.components.ReceiptPhoto
import com.expenseinterceptor.ui.components.RowDivider
import com.expenseinterceptor.ui.components.ShareChoice
import com.expenseinterceptor.ui.components.categoryChoices
import com.expenseinterceptor.ui.components.gloss
import com.expenseinterceptor.ui.components.openInMaps

// The sheets and dialogs opened from the home screen.

/** Custom dates for the list: the two pickers, for when a whole month is not what you want. */
@Composable
internal fun RangeDialog(
  state: TransactionsState,
  viewModel: TransactionsViewModel,
  onClose: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onClose,
    title = { Text("Choose dates") },
    text = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        DateButton(state.range.startMillis, viewModel::updateStartDate)
        Text(
          "to",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp)
        )
        DateButton(
          maxOf(state.range.startMillis, state.range.endExclusiveMillis - 1),
          viewModel::updateEndDate,
        )
      }
    },
    confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExpenseEditSheet(
  state: EditExpenseState,
  customCategories: List<String>,
  onDismiss: () -> Unit,
  onDelete: () -> Unit,
  onCategoryChange: (String) -> Unit,
  onBankChange: (String) -> Unit,
  onTypeChange: (TransactionType) -> Unit,
  onSave: () -> Unit,
  onMerchantChange: (String) -> Unit,
  onTitleChange: (String) -> Unit,
  onShareChange: (Share) -> Unit,
  onMyShareChange: (String) -> Unit,
  onPersonChange: (String) -> Unit,
  onNoteChange: (String) -> Unit,
  onPhotoChange: (String?) -> Unit,
) {
  FormSheet(
    title = "Edit expense",
    onDismiss = onDismiss,
    footer = {
      if (state.error != null) {
        Text(
          state.error,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      Button(
        onClick = onSave,
        enabled = !state.isSaving,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).gloss(RoundedCornerShape(28.dp)),
      ) {
        if (state.isSaving) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(if (state.isSaving) "Saving..." else "Save changes")
      }
      TextButton(
        onClick = onDelete,
        enabled = !state.isSaving,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Delete transaction")
      }
    },
  ) {
    AmountCard {
      Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Amount", style = MaterialTheme.typography.labelLarge)
        Text(formatCurrency(state.original.amount), style = MaterialTheme.typography.displaySmall)
      }
    }

    GroupCard {
      GroupField(state.merchant, onMerchantChange, "Merchant / Description")
      RowDivider()
      GroupField(state.title, onTitleChange, "Title (optional)")
      RowDivider()
      GroupField(state.note, onNoteChange, "Note (optional)")
      RowDivider()
      GroupField(state.bank, onBankChange, "Bank")
    }

    Box(Modifier.padding(horizontal = 16.dp)) {
      CategoryRow(
        selected = state.category,
        custom = categoryChoices(customCategories, state.original.category),
        onSelect = onCategoryChange,
      )
    }

    GroupCard {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TypeRow(type = state.type, onType = onTypeChange)
        ShareChoice(
          type = state.type,
          share = state.share,
          myShare = state.myShare,
          person = state.person,
          amountText = state.original.amount.toPlainString(),
          onShare = onShareChange,
          onMyShare = onMyShareChange,
          onPerson = onPersonChange,
        )
      }
    }

    GroupCard {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReceiptPhoto(photoPath = state.photoPath, onChange = onPhotoChange)
        PlaceButton(state.original)
      }
    }
  }
}

/** Opens the place the payment was made in Google Maps, when one was saved. */
@Composable
private fun PlaceButton(expense: com.expenseinterceptor.domain.model.Expense) {
  val context = LocalContext.current
  val latitude = expense.latitude
  val longitude = expense.longitude
  if (latitude == null || longitude == null) return
  OutlinedButton(
    onClick = {
      if (!openInMaps(context, latitude, longitude, expense.merchant)) {
        android.widget.Toast.makeText(
            context,
            "No map app found",
            android.widget.Toast.LENGTH_SHORT
          )
          .show()
      }
    },
    modifier = Modifier.fillMaxWidth()
  ) {
    Text("View where you paid on the map")
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TypeRow(type: TransactionType, onType: (TransactionType) -> Unit) {
  val options = listOf(TransactionType.DEBIT to "Money out", TransactionType.CREDIT to "Money in")
  SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
    options.forEachIndexed { index, (value, label) ->
      SegmentedButton(
        selected = type == value,
        onClick = { onType(value) },
        shape = SegmentedButtonDefaults.itemShape(index, options.size),
        label = { Text(label) },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShareOptionsSheet(onDismiss: () -> Unit, onSelect: (ExportFormat) -> Unit) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
      Text(
        "Share expenses",
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
      )
      ShareOption("Formatted text", "A summary you can paste into a message") {
        onSelect(ExportFormat.TEXT)
      }
      ShareOption("CSV file", "Opens in any spreadsheet app and can be imported back") {
        onSelect(ExportFormat.CSV)
      }
      ShareOption("Excel (.xlsx)", "A workbook for Excel or Sheets") {
        onSelect(ExportFormat.EXCEL)
      }
      ShareOption("PDF file", "A report to read or print") { onSelect(ExportFormat.PDF) }
    }
  }
}

@Composable
internal fun ShareOption(title: String, detail: String, onClick: () -> Unit) {
  ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text(detail) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = onClick)
  )
}

@Composable
internal fun ConfirmDeleteSelectedDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
  val noun = if (count == 1) "transaction" else "transactions"
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete $count $noun?") },
    text = { Text("You can undo this right after.") },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
      ) {
        Text("Delete $count")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}

@Composable
internal fun ConfirmDeleteAllDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete all expenses?") },
    text = { Text("Every saved transaction is removed. This cannot be undone.") },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError
          )
      ) {
        Icon(Icons.Default.DeleteForever, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text("Delete all")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}
