package com.expenseinterceptor.data.backup

import android.content.Context
import android.content.SharedPreferences
import com.expenseinterceptor.domain.port.BackupSettings
import com.expenseinterceptor.domain.port.BackupState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The chosen folder and last result, in SharedPreferences. Not part of Android's own backup. */
@Singleton
class SharedPrefsBackupSettings(private val prefs: SharedPreferences) : BackupSettings {

  @Inject
  constructor(
    @ApplicationContext context: Context
  ) : this(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))

  private val _state =
    MutableStateFlow(
      BackupState(
        folderUri = prefs.getString(FOLDER, null),
        lastBackupMillis = prefs.getLong(LAST, 0),
        message = prefs.getString(MESSAGE, null),
      )
    )
  override val state: StateFlow<BackupState> = _state.asStateFlow()

  override fun setFolder(uri: String) {
    prefs.edit().putString(FOLDER, uri).apply()
    _state.value = _state.value.copy(folderUri = uri)
  }

  override fun record(backedUpAt: Long?, message: String) {
    val editor = prefs.edit().putString(MESSAGE, message)
    if (backedUpAt != null) editor.putLong(LAST, backedUpAt)
    editor.apply()
    _state.value =
      _state.value.copy(
        lastBackupMillis = backedUpAt ?: _state.value.lastBackupMillis,
        message = message,
      )
  }

  private companion object {
    const val PREFS_NAME = "backup_settings"
    const val FOLDER = "folder_uri"
    const val LAST = "last_backup_millis"
    const val MESSAGE = "message"
  }
}
