package com.expenseinterceptor.ui.main

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.expenseinterceptor.data.transfer.ExportResult
import com.expenseinterceptor.domain.port.AppSettings
import com.expenseinterceptor.ui.theme.ExpenseInterceptorTheme
import com.expenseinterceptor.widget.ExpenseWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Main activity hosting the expense list screen. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

  private val transactions: TransactionsViewModel by viewModels()
  private val transfer: TransferViewModel by viewModels()

  @Inject lateinit var settings: AppSettings

  // The lock covers the screen until the phone's own PIN, pattern or fingerprint is entered, and
  // comes back when the app has been out of sight.
  private val lock: LockViewModel by viewModels()
  private val unlock =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val success = result.resultCode == Activity.RESULT_OK
      lock.authenticationEnded(success)
      if (!success) finish()
    }

  override fun onStart() {
    super.onStart()
    transactions.refreshPeriod()
    if (lock.shown(SystemClock.elapsedRealtime(), settings.appLock.value)) authenticate()
  }

  override fun onResume() {
    super.onResume()
    lock.resumed()
  }

  override fun onStop() {
    super.onStop()
    lock.hidden(SystemClock.elapsedRealtime(), isChangingConfigurations)
    ExpenseWidgetProvider.refresh(this)
  }

  // Every camera, picker and permission request goes through here.
  @Deprecated("Deprecated in Java")
  override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
    lock.openedForResult()
    @Suppress("DEPRECATION") super.startActivityForResult(intent, requestCode, options)
  }

  private fun authenticate() {
    val intent =
      getSystemService(KeyguardManager::class.java)
        ?.createConfirmDeviceCredentialIntent("Expense Interceptor", "Unlock to see your money")
    if (intent == null) {
      // The phone has no screen lock any more, so there is nothing to ask for.
      lock.authenticationEnded(success = true)
      return
    }
    lock.authenticationStarted()
    unlock.launch(intent)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      ExpenseInterceptorTheme {
        var permissionsGranted by remember { mutableStateOf(checkPermissions()) }
        val lockOn by settings.appLock.collectAsState()
        // Keeps the figures out of the recent-apps thumbnail and screenshots while the lock is on.
        LaunchedEffect(lockOn) {
          if (lockOn) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
          else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        // Holds which screen and form were open while the lock screen replaces them.
        val screens = rememberSaveableStateHolder()

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          if (lockOn && !lock.unlocked) {
            LockedScreen(onUnlock = ::authenticate)
          } else if (permissionsGranted) {
            screens.SaveableStateProvider("main") {
              MainScreen(
                transactions = transactions,
                transfer = transfer,
                onShare = ::share,
              )
            }
          } else {
            PermissionScreen(onPermissionsGranted = { permissionsGranted = true })
          }
        }
      }
    }
  }

  private fun share(result: ExportResult) {
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_SUBJECT, result.subject)
        when (result) {
          is ExportResult.Text -> {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, result.body)
          }
          is ExportResult.File -> {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, Uri.parse(result.uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
        }
      }
    startActivity(Intent.createChooser(intent, "Share Expenses"))
  }

  /** Checks if required permissions are granted. */
  private fun checkPermissions(): Boolean {
    val smsPermission =
      ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) ==
        PackageManager.PERMISSION_GRANTED

    val notificationPermission =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }

    return smsPermission && notificationPermission
  }
}

/** Shown instead of the app while it is locked. */
@Composable
private fun LockedScreen(onUnlock: () -> Unit) {
  Column(
    modifier = Modifier.fillMaxSize().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text("Locked", style = MaterialTheme.typography.headlineMedium)
    Spacer(modifier = Modifier.height(16.dp))
    Button(onClick = onUnlock) { Text("Unlock") }
  }
}

/** Screen for requesting permissions. */
@Composable
fun PermissionScreen(onPermissionsGranted: () -> Unit) {
  val permissions = buildList {
    add(Manifest.permission.RECEIVE_SMS)
    add(Manifest.permission.READ_SMS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      add(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  var allGranted by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
      allGranted = results.all { it.value }
      if (allGranted) {
        onPermissionsGranted()
      }
    }

  LaunchedEffect(allGranted) {
    if (allGranted) {
      onPermissionsGranted()
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text(
      text = "Permissions needed",
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(16.dp))

    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = MaterialTheme.shapes.large
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        PermissionItem(
          title = "SMS Permission",
          description = "Required to detect bank transaction SMS messages automatically."
        )
        Spacer(modifier = Modifier.height(16.dp))
        PermissionItem(
          title = "Notification Permission",
          description = "Required to alert you when a new expense is detected."
        )
      }
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
      onClick = { permissionLauncher.launch(permissions.toTypedArray()) },
      modifier = Modifier.fillMaxWidth().height(52.dp),
      shape = RoundedCornerShape(12.dp)
    ) {
      Text("Grant permissions", style = MaterialTheme.typography.titleMedium)
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
      text =
        "The app has no internet access. Android backup and the backup folder you choose can still copy your data.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center
    )
  }
}

/** Individual permission explanation item. */
@Composable
private fun PermissionItem(title: String, description: String) {
  Column {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
  }
}
