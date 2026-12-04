package com.expenseinterceptor.ui.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/**
 * Whether the app lock is open. A view model, so a rotation keeps it and a killed process does not.
 * Times are milliseconds from a clock that never jumps.
 */
class LockViewModel : ViewModel() {

  var unlocked by mutableStateOf(false)
    private set

  private var authenticating = false
  private var awaitingResult = false
  private var hiddenForResultAt: Long? = null

  /** The app itself opened a camera, picker or permission screen and expects an answer. */
  fun openedForResult() {
    awaitingResult = true
  }

  fun resumed() {
    awaitingResult = false
  }

  fun hidden(now: Long, rotating: Boolean) {
    if (rotating || authenticating) return
    if (awaitingResult) hiddenForResultAt = now else unlocked = false
  }

  /** Returns true when the user has to be asked to unlock. */
  fun shown(now: Long, lockOn: Boolean): Boolean {
    val since = hiddenForResultAt
    hiddenForResultAt = null
    if (!lockOn) unlocked = true
    else if (since != null && now - since > RESULT_GRACE_MILLIS) unlocked = false
    return !unlocked && !authenticating
  }

  fun authenticationStarted() {
    authenticating = true
  }

  fun authenticationEnded(success: Boolean) {
    authenticating = false
    if (success) unlocked = true
  }

  companion object {
    /** How long the camera or a picker may stay open before the app locks anyway. */
    const val RESULT_GRACE_MILLIS = 2 * 60 * 1000L
  }
}
