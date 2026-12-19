@file:Suppress("MatchingDeclarationName")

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.expenseinterceptor.ui.components.FilledField
import com.expenseinterceptor.ui.components.GlassScaffold
import com.expenseinterceptor.ui.components.GroupCard
import com.expenseinterceptor.ui.components.LOCATION_DISCLOSURE
import com.expenseinterceptor.ui.components.LocalBarInset
import com.expenseinterceptor.ui.components.NavRow
import com.expenseinterceptor.ui.components.RowDivider
import com.expenseinterceptor.ui.components.SMS_DISCLOSURE
import com.expenseinterceptor.ui.components.SectionFooter
import com.expenseinterceptor.ui.components.SectionHeader
import com.expenseinterceptor.ui.components.SwitchRow
import com.expenseinterceptor.ui.components.openPrivacyPolicy
import com.expenseinterceptor.ui.main.smsPermissions

/** Where the Settings tab's rows lead. */
class SettingsActions(
  val onScan: () -> Unit,
  val onSenders: () -> Unit,
  val onBackup: () -> Unit,
  val onImport: () -> Unit,
  val onExport: () -> Unit,
  val onDeleteAll: () -> Unit,
)

private val Green = Color(0xFF1FA84F)
private val Blue = Color(0xFF0A7AFF)
private val Orange = Color(0xFFFF7A00)
private val Purple = Color(0xFF8E52FF)
private val Gray = Color(0xFF77778A)
private val Red = Color(0xFFD70015)

/** Everything that is not a transaction: detection, data, privacy, categories and trust. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(actions: SettingsActions, viewModel: SettingsViewModel = hiltViewModel()) {
  val context = LocalContext.current
  val categories by viewModel.categories.collectAsState()
  val trusted by viewModel.trusted.collectAsState()
  val appLock by viewModel.appLock.collectAsState()
  val saveLocation by viewModel.saveLocation.collectAsState()
  val input by viewModel.categoryInput.collectAsState()
  val error by viewModel.categoryError.collectAsState()
  val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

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

  GlassScaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      MediumTopAppBar(
        title = { Text("Settings", fontWeight = FontWeight.Bold) },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
          ),
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding =
        PaddingValues(
          top = padding.calculateTopPadding(),
          bottom = 24.dp + LocalBarInset.current,
        ),
    ) {
      item { SectionHeader("Payment detection") }
      item {
        GroupCard {
          if (smsOn) {
            NavRow(
              "Bank SMS detection is on",
              onClick = { openAppSettings(context) },
              icon = Icons.Default.Sms,
              iconColor = Green,
              detail = "New SMS from your senders are detected.",
            )
          } else {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(SMS_DISCLOSURE, style = MaterialTheme.typography.bodyMedium)
              Button(
                onClick = { smsPermission.launch(smsPermissions()) },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
              ) {
                Text("Agree and turn on")
              }
              TextButton(onClick = { openAppSettings(context) }) {
                Text("Android blocked the request? Open app settings")
              }
            }
          }
          RowDivider(62)
          NavRow("Bank senders", actions.onSenders, Icons.Default.Sms, Blue)
          RowDivider(62)
          NavRow("Scan Old SMS", actions.onScan, Icons.Default.ManageSearch, Orange)
        }
      }

      item { SectionHeader("Your data") }
      item {
        GroupCard {
          NavRow("Backup & restore", actions.onBackup, Icons.Default.Backup, Blue)
          RowDivider(62)
          NavRow("Import a file", actions.onImport, Icons.Default.FileUpload, Green)
          RowDivider(62)
          NavRow("Share or export", actions.onExport, Icons.Default.IosShare, Purple)
        }
      }

      item { SectionHeader("Privacy") }
      item {
        GroupCard {
          SwitchRow(
            title = "App lock",
            detail = "Ask for your phone's PIN, pattern or fingerprint when the app opens.",
            icon = Icons.Default.Lock,
            iconColor = Gray,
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
          RowDivider(62)
          SwitchRow(
            title = "Save payment locations",
            detail =
              "Keeps where you were when you add a payment, or open one within 10 minutes of its " +
                "SMS, so you can open it in Google Maps.",
            icon = Icons.Default.Place,
            iconColor = Red,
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
          RowDivider(62)
          NavRow(
            "Privacy policy",
            { openPrivacyPolicy(context) },
            Icons.Default.PrivacyTip,
            Blue,
          )
        }
      }

      item { SectionHeader("Your categories") }
      item {
        GroupCard {
          Row(
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilledField(
              value = input,
              onValueChange = viewModel::updateCategoryInput,
              label = "New category",
              modifier = Modifier.weight(1f),
            )
            Button(onClick = viewModel::addCategory, modifier = Modifier.padding(start = 8.dp)) {
              Text("Add")
            }
          }
          error?.let {
            Text(
              it,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
          }
          categories.forEach { name ->
            RowDivider()
            NameRow(name, "Remove $name") { viewModel.removeCategory(name) }
          }
        }
      }
      item {
        SectionFooter(
          if (categories.isEmpty()) "The built-in categories are always available."
          else "Removing a category keeps it on transactions that already use it."
        )
      }

      item { SectionHeader("Saved without asking") }
      if (trusted.isEmpty()) {
        item {
          SectionFooter(
            "Tick \"Save later payments to this merchant without asking\" when you add a " +
              "transaction, and it appears here."
          )
        }
      } else {
        item {
          GroupCard {
            trusted.entries.forEachIndexed { index, entry ->
              if (index > 0) RowDivider()
              NameRow("${entry.key}  (${entry.value})", "Stop saving ${entry.key} automatically") {
                viewModel.untrust(entry.key)
              }
            }
          }
        }
      }

      item { SectionHeader("Danger zone") }
      item {
        GroupCard {
          NavRow(
            "Delete all transactions",
            actions.onDeleteAll,
            Icons.Default.DeleteForever,
            Red,
            titleColor = MaterialTheme.colorScheme.error,
            chevron = false,
          )
        }
      }
    }
  }
}

@Composable
private fun NameRow(text: String, removeLabel: String, onRemove: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    IconButton(onClick = onRemove) {
      Icon(
        Icons.Default.RemoveCircle,
        contentDescription = removeLabel,
        tint = MaterialTheme.colorScheme.error,
      )
    }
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
