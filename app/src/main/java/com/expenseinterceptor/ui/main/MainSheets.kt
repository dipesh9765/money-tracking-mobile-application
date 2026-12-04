package com.expenseinterceptor.ui.main

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.data.transfer.ExportFormat
import com.expenseinterceptor.domain.model.Share
import com.expenseinterceptor.domain.model.TransactionType
import com.expenseinterceptor.ui.components.CategoryRow
import com.expenseinterceptor.ui.components.DateButton
import com.expenseinterceptor.ui.components.FilledField
import com.expenseinterceptor.ui.components.Receipts
import com.expenseinterceptor.ui.components.ShareChoice
import com.expenseinterceptor.ui.components.categoryChoices
import com.expenseinterceptor.ui.components.openInMaps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Text("Edit expense", style = MaterialTheme.typography.titleLarge)
      Text(formatCurrency(state.original.amount), style = MaterialTheme.typography.displaySmall)

      FilledField(
        value = state.merchant,
        onValueChange = onMerchantChange,
        label = "Merchant / Description"
      )
      FilledField(value = state.title, onValueChange = onTitleChange, label = "Title (optional)")

      CategoryRow(
        selected = state.category,
        custom = categoryChoices(customCategories, state.original.category),
        onSelect = onCategoryChange
      )

      FilledField(value = state.bank, onValueChange = onBankChange, label = "Bank")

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

      FilledField(value = state.note, onValueChange = onNoteChange, label = "Note (optional)")

      ReceiptPhoto(photoPath = state.photoPath, onChange = onPhotoChange)

      PlaceButton(state.original)

      if (state.error != null) {
        Text(
          state.error,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium
        )
      }

      Button(
        onClick = onSave,
        enabled = !state.isSaving,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
      ) {
        if (state.isSaving) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(if (state.isSaving) "Saving..." else "Save changes")
      }
    }
  }
}

/** Takes, shows and removes the receipt photo; the camera app does the shooting. */
@Composable
private fun ReceiptPhoto(photoPath: String?, onChange: (String?) -> Unit) {
  val context = LocalContext.current
  var pending by rememberSaveable { mutableStateOf<String?>(null) }
  val camera =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
      val name = pending
      if (taken && name != null) onChange(name)
      pending = null
    }
  val picture by
    produceState<Bitmap?>(null, photoPath) {
      value = photoPath?.let { withContext(Dispatchers.IO) { Receipts.thumbnail(context, it) } }
    }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val shown = picture
    if (shown != null && photoPath != null) {
      Image(
        bitmap = shown.asImageBitmap(),
        contentDescription = "Receipt photo, tap to open",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxWidth().heightIn(max = 180.dp).clip(RoundedCornerShape(16.dp)).clickable {
            Receipts.view(context, photoPath)
          }
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = {
          val name = Receipts.newName()
          pending = name
          try {
            camera.launch(Receipts.uri(context, name))
          } catch (_: ActivityNotFoundException) {
            pending = null
            android.widget.Toast.makeText(
                context,
                "No camera app found",
                android.widget.Toast.LENGTH_SHORT
              )
              .show()
          }
        }
      ) {
        Text(if (photoPath == null) "Add receipt photo" else "Retake photo")
      }
      if (photoPath != null) {
        TextButton(onClick = { onChange(null) }) { Text("Remove photo") }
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
