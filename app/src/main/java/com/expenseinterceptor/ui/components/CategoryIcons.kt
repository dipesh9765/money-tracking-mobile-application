package com.expenseinterceptor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.expenseinterceptor.domain.model.ExpenseCategory
import com.expenseinterceptor.ui.theme.categoryStyle

fun ExpenseCategory.icon(): ImageVector =
  when (this) {
    ExpenseCategory.FOOD -> Icons.Default.Restaurant
    ExpenseCategory.TRAVEL -> Icons.Default.DirectionsCar
    ExpenseCategory.BILLS -> Icons.Default.Receipt
    ExpenseCategory.SHOPPING -> Icons.Default.ShoppingBag
    ExpenseCategory.ENTERTAINMENT -> Icons.Default.Movie
    ExpenseCategory.HEALTH -> Icons.Default.MedicalServices
    ExpenseCategory.OTHER -> Icons.Default.Category
  }

/**
 * The category's white icon on its colour, used at the start of a row. The name sits next to it.
 */
@Composable
fun CategoryIconTile(category: ExpenseCategory, size: Dp = 40.dp) {
  val style = categoryStyle(category)
  Box(
    modifier = Modifier.size(size).background(style.solid, RoundedCornerShape(size / 4)),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = category.icon(),
      contentDescription = null,
      tint = Color.White,
      modifier = Modifier.size(size * 0.55f)
    )
  }
}
