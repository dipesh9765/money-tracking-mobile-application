package com.expenseinterceptor.ui.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** The bottom tabs, in the order they sit and slide. */
internal enum class Tab(val label: String, val icon: ImageVector) {
  TRANSACTIONS("Transactions", Icons.AutoMirrored.Filled.ReceiptLong),
  OWED("Owed", Icons.Default.Group),
  REPEATS("Repeats", Icons.Default.Autorenew),
  SETTINGS("Settings", Icons.Default.Settings),
}
