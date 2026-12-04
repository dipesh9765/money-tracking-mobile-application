package com.expenseinterceptor.ui.settings

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.expenseinterceptor.domain.usecase.RecurringPayment
import com.expenseinterceptor.ui.components.LOCATION_DISCLOSURE
import com.expenseinterceptor.ui.components.SMS_DISCLOSURE
import com.expenseinterceptor.ui.components.openPrivacyPolicy
import com.expenseinterceptor.ui.main.smsPermissions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Own categories, merchants saved without asking, app lock and payment locations. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onClose: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
  val context = LocalContext.current
  val categories by viewModel.categories.collectAsState()
  val trusted by viewModel.trusted.collectAsState()
  val appLock by viewModel.appLock.collectAsState()
  val saveLocation by viewModel.saveLocation.collectAsState()
  val input by viewModel.categoryInput.collectAsState()
  val error by viewModel.categoryError.collectAsState()

  val locationPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
      if (r.values.any { it }) viewModel.setSaveLocation(true)
    }

  var smsOn by remember { mutableStateOf(hasSmsPermission(context)) }
  // Also catches a change made in Android's own settings.
  LifecycleResumeEffect(Unit) {
    smsOn = hasSmsPermission(context)
    onPauseOrDispose {}
  }
  val smsPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      smsOn = hasSmsPermission(context)
    }
  var explainLocation by rememberSaveable { mutableStateOf(false) }
  if (explainLocation) {
    AlertDialog(
      onDismissRequest = { explainLocation = false },
      title = { Text("Save payment locations?") },
      text = { Text(LOCATION_DISCLOSURE) },
      confirmButton = {
        TextButton(
          onClick = {
            explainLocation = false
            locationPermission.launch(
              arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
              )
            )
          }
        ) {
          Text("Agree")
        }
      },
      dismissButton = { TextButton(onClick = { explainLocation = false }) { Text("No thanks") } },
    )
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Settings") },
        navigationIcon = {
          IconButton(onClick = onClose) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item { SectionTitle("Payment detection") }
      item {
        if (smsOn) {
          Hint("On. New bank SMS from your senders are detected.")
        } else {
          Column {
            Hint(SMS_DISCLOSURE)
            TextButton(onClick = { smsPermission.launch(smsPermissions()) }) {
              Text("Agree and turn on")
            }
            TextButton(onClick = { openAppSettings(context) }) {
              Text("Android blocked the request? Open app settings")
            }
          }
        }
      }

      item { SectionTitle("Privacy") }
      item { TextButton(onClick = { openPrivacyPolicy(context) }) { Text("Privacy policy") } }
      item {
        SwitchRow(
          title = "App lock",
          detail = "Ask for your phone's PIN, pattern or fingerprint when the app opens.",
          checked = appLock,
          onChange = { on ->
            if (!on || isDeviceSecure(context)) {
              viewModel.setAppLock(on)
            } else {
              Toast.makeText(context, "Set a screen lock on your phone first", Toast.LENGTH_LONG)
                .show()
            }
          },
        )
      }
      item {
        SwitchRow(
          title = "Save payment locations",
          detail =
            "Keeps where you were when you add a payment, or open one within 10 minutes of its " +
              "SMS, so you can open it in Google Maps.",
          checked = saveLocation,
          onChange = { on ->
            if (!on) {
              viewModel.setSaveLocation(false)
            } else if (hasLocationPermission(context)) {
              viewModel.setSaveLocation(true)
            } else {
              explainLocation = true
            }
          },
        )
      }

      item { SectionTitle("Your categories") }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
          OutlinedTextField(
            value = input,
            onValueChange = viewModel::updateCategoryInput,
            label = { Text("New category") },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { message -> { Text(message) } },
            modifier = Modifier.weight(1f),
          )
          Button(onClick = viewModel::addCategory, modifier = Modifier.padding(top = 8.dp)) {
            Text("Add")
          }
        }
      }
      items(categories, key = { "category-$it" }) { name ->
        NameRow(name, "Remove $name") { viewModel.removeCategory(name) }
      }
      if (categories.isEmpty()) {
        item { Hint("The built-in categories are always available.") }
      } else {
        item { Hint("Removing a category keeps it on transactions that already use it.") }
      }

      item { SectionTitle("Saved without asking") }
      if (trusted.isEmpty()) {
        item {
          Hint(
            "Tick \"Save later payments to this merchant without asking\" when you add a " +
              "transaction, and it appears here."
          )
        }
      }
      items(trusted.entries.toList(), key = { "trusted-${it.key}" }) { entry ->
        NameRow("${entry.key}  (${entry.value})", "Stop saving ${entry.key} automatically") {
          viewModel.untrust(entry.key)
        }
      }
    }
  }
}

/** Monthly payments found in the saved transactions, with when the next one is due. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(onClose: () -> Unit, viewModel: RecurringViewModel = hiltViewModel()) {
  val payments by viewModel.payments.collectAsState()
  val day = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Repeat payments") },
        navigationIcon = {
          IconButton(onClick = onClose) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
          }
        },
      )
    }
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      item {
        Hint(
          "Payments to the same merchant, about the same amount, roughly every month, seen at " +
            "least three times."
        )
      }
      val list = payments.orEmpty()
      if (payments != null && list.isEmpty()) {
        item { Hint("No repeat payments found yet.") }
      }
      items(list, key = { it.merchant.lowercase() }) { payment -> RecurringRow(payment, day) }
    }
  }
}

@Composable
private fun RecurringRow(payment: RecurringPayment, day: SimpleDateFormat) {
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
    Text(payment.merchant, style = MaterialTheme.typography.titleMedium)
    Text(
      "${payment.amount.format()} a month, paid ${payment.count} times",
      style = MaterialTheme.typography.bodyMedium,
    )
    Text(
      "Next due around ${day.format(Date(payment.nextExpected))}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SectionTitle(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.titleMedium,
    modifier = Modifier.padding(top = 12.dp),
  )
}

@Composable
private fun Hint(text: String) {
  Text(
    text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun SwitchRow(
  title: String,
  detail: String,
  checked: Boolean,
  onChange: (Boolean) -> Unit
) {
  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      Hint(detail)
    }
    Switch(
      checked = checked,
      onCheckedChange = onChange,
      modifier = Modifier.padding(start = 12.dp)
    )
  }
}

@Composable
private fun NameRow(text: String, removeLabel: String, onRemove: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, contentDescription = removeLabel) }
  }
}

private fun isDeviceSecure(context: Context): Boolean =
  context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

private fun hasLocationPermission(context: Context): Boolean =
  listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
  }

private fun hasSmsPermission(context: Context): Boolean =
  ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
    PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: Context) {
  context.startActivity(
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}")
      )
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  )
}
