package com.expenseinterceptor.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.expenseinterceptor.ui.components.BackBar
import com.expenseinterceptor.ui.components.GroupCard
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The daily file backup. Android deletes app data on uninstall, so the copy goes to a folder the
 * user picks; after a reinstall they pick the file again with [onRestore].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
  onClose: () -> Unit,
  onRestore: () -> Unit,
  viewModel: BackupViewModel = hiltViewModel()
) {
  val state by viewModel.state.collectAsState()
  val running by viewModel.running.collectAsState()
  val context = LocalContext.current
  val folder by
    produceState("The folder you chose", state.folderUri) {
      val uri = state.folderUri ?: return@produceState
      withContext(Dispatchers.IO) { folderName(context, Uri.parse(uri)) }?.let { value = it }
    }
  val pickFolder =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
      if (uri != null) {
        // Without a persisted grant the daily job could not write once the app is closed.
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        viewModel.chooseFolder(uri.toString())
      }
    }

  Scaffold(topBar = { BackBar("Backup & restore", onClose) }) { padding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .verticalScroll(rememberScrollState())
          .padding(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Section(title = "Daily backup") {
        Text(
          "Once a day the app copies your transactions to a CSV file, and your receipt photos " +
            "beside it, to a folder you choose, " +
            "on the phone, an SD card or a synced folder. Some cloud folders do not let apps " +
            "save files. " +
            "Android backs the whole database up to your Google Drive by itself when Backup is on " +
            "(Settings, Google, Backup), and restores it when you reinstall.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          if (state.folderUri == null) "No folder chosen yet" else folder,
          style = MaterialTheme.typography.titleMedium,
        )
        FilledTonalButton(
          onClick = { pickFolder.launch(null) },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(if (state.folderUri == null) "Choose folder" else "Change folder")
        }
        Text(
          if (state.lastBackupMillis > 0) {
            "Last backup ${DateFormat.getDateTimeInstance().format(Date(state.lastBackupMillis))}"
          } else {
            "No backup yet"
          },
          style = MaterialTheme.typography.bodyMedium,
        )
        state.message?.let {
          Text(
            it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = viewModel::backUpNow,
          enabled = state.folderUri != null && !running,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(if (running) "Backing up..." else "Back up now")
        }
      }
      Section(title = "Restore") {
        Text(
          "After reinstalling, choose your backup folder above, then pick expense-backup.csv " +
            "from it. Photos come back with it. Transactions already in the app are skipped, " +
            "so restoring twice does no harm.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
          Text("Restore from file")
        }
      }
    }
  }
}

/** The folder's own name; a cloud folder's address is an unreadable code. */
private fun folderName(context: Context, tree: Uri): String? =
  runCatching {
      val folder =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
      val columns = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
      context.contentResolver.query(folder, columns, null, null, null)?.use {
        if (it.moveToFirst()) it.getString(0) else null
      }
    }
    .getOrNull()

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
  GroupCard {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleLarge)
      content()
    }
  }
}
