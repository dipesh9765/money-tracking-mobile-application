package com.expenseinterceptor.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.ui.theme.categoryStyle

/** A tonal text field with no outline, used across the sheets. */
@Composable
fun FilledField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  keyboardType: KeyboardType = KeyboardType.Text
) {
  TextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    shape = RoundedCornerShape(16.dp),
    colors =
      TextFieldDefaults.colors(
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
      ),
    modifier = modifier.fillMaxWidth()
  )
}

/**
 * The own category chips: [custom], plus [kept] when it is neither built in nor in that list (a
 * removed or imported name), so a form never loses it.
 */
fun categoryChoices(custom: List<String>, kept: String): List<String> =
  if (
    kept == ExpenseCategory.UNCATEGORIZED ||
      kept in custom ||
      ExpenseCategory.entries.any { it.displayName == kept }
  ) {
    custom
  } else {
    custom + kept
  }

/**
 * The categories in one scrolling row, each in its own colour, so the form stays short. [custom]
 * are the names the user added; they share the "Other" colours.
 */
@Composable
fun CategoryRow(selected: String, custom: List<String>, onSelect: (String) -> Unit) {
  Row(
    modifier = Modifier.horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    ExpenseCategory.entries.forEach { category ->
      val style = categoryStyle(category)
      FilterChip(
        selected = selected == category.displayName,
        onClick = { onSelect(category.displayName) },
        label = { Text(category.displayName) },
        leadingIcon = {
          Icon(category.icon(), contentDescription = null, modifier = Modifier.size(18.dp))
        },
        shape = RoundedCornerShape(14.dp),
        colors =
          FilterChipDefaults.filterChipColors(
            iconColor = style.ink,
            selectedContainerColor = style.tint,
            selectedLabelColor = style.ink,
            selectedLeadingIconColor = style.ink,
          ),
      )
    }
    val other = categoryStyle(ExpenseCategory.OTHER)
    custom.forEach { name ->
      FilterChip(
        selected = selected == name,
        onClick = { onSelect(name) },
        label = { Text(name) },
        leadingIcon = {
          Icon(
            ExpenseCategory.OTHER.icon(),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
        },
        shape = RoundedCornerShape(14.dp),
        colors =
          FilterChipDefaults.filterChipColors(
            iconColor = other.ink,
            selectedContainerColor = other.tint,
            selectedLabelColor = other.ink,
            selectedLeadingIconColor = other.ink,
          ),
      )
    }
  }
}
