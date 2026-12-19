package com.expenseinterceptor.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.ui.theme.heroColor

/**
 * The add and edit pop-up: a see-through sheet with a Cancel and title bar, grouped cards that
 * scroll, and the buttons held at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSheet(
  title: String,
  onDismiss: () -> Unit,
  footer: @Composable ColumnScope.() -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor = MaterialTheme.colorScheme.background.copy(alpha = SHEET_ALPHA),
    contentColor = MaterialTheme.colorScheme.onBackground,
    modifier = Modifier.statusBarsPadding(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().imePadding()) {
      Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterStart)) {
          Text("Cancel")
        }
        Text(
          title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.align(Alignment.Center),
        )
      }
      // unslop-anything-ignore unvirtualized-list
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
      )
      Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        content = footer,
      )
    }
  }
}

/** The big number at the top of a form, on the same colour as the month's figure. */
@Composable
fun AmountCard(content: @Composable ColumnScope.() -> Unit) {
  val shape = RoundedCornerShape(28.dp)
  Surface(
    color = heroColor(),
    contentColor = Color.White,
    shape = shape,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).gloss(shape),
  ) {
    Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), content = content)
  }
}

/** The amount being typed, inside an [AmountCard]. */
@Composable
fun AmountField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
  TextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text("Amount") },
    prefix = { Text("\u20b9", style = MaterialTheme.typography.displaySmall) },
    textStyle = MaterialTheme.typography.displaySmall,
    keyboardOptions =
      KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
    singleLine = true,
    colors =
      TextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = Color.White,
        unfocusedLabelColor = Color.White,
        focusedPrefixColor = Color.White,
        unfocusedPrefixColor = Color.White,
        cursorColor = Color.White,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
      ),
    modifier = modifier.fillMaxWidth(),
  )
}

/** A text field that is a row of a [GroupCard], with no box of its own. */
@Composable
fun GroupField(value: String, onValueChange: (String) -> Unit, label: String) {
  TextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    colors =
      TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
      ),
    modifier = Modifier.fillMaxWidth(),
  )
}

// High enough to read over another app, which the notification's form cannot blur.
private const val SHEET_ALPHA = 0.93f
