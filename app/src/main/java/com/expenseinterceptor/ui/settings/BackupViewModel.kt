package com.expenseinterceptor.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenseinterceptor.data.backup.FileBackup
import com.expenseinterceptor.domain.port.BackupScheduler
import com.expenseinterceptor.domain.port.BackupSettings
import com.expenseinterceptor.domain.port.BackupState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Chooses the backup folder and runs a backup on request. The daily run is a system job. */
@HiltViewModel
class BackupViewModel
@Inject
constructor(
  private val settings: BackupSettings,
  private val backup: FileBackup,
  private val scheduler: BackupScheduler,
) : ViewModel() {

  val state: StateFlow<BackupState> = settings.state

  private val _running = MutableStateFlow(false)
  val running: StateFlow<Boolean> = _running.asStateFlow()

  fun chooseFolder(uri: String) {
    settings.setFolder(uri)
    scheduler.ensureScheduled()
    backUpNow()
  }

  fun backUpNow() {
    if (_running.value) return
    _running.value = true
    viewModelScope.launch {
      try {
        backup.run()
      } finally {
        _running.value = false
      }
    }
  }
}
