package com.expenseinterceptor.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Shown before the SMS permissions are requested. Keep it in step with PRIVACY.md. */
const val SMS_DISCLOSURE =
  "Expense Tracker reads SMS from the bank senders you list, to detect your payments: new " +
    "messages as they arrive, and past ones when you tap Scan Old SMS. Messages from other " +
    "senders are ignored. The text of a payment SMS you save is stored on this phone. The app " +
    "has no internet access and shares nothing; Android backup, if you have it on, copies the " +
    "app's data to your Google account."

/** Shown before the location permission is requested. */
const val LOCATION_DISCLOSURE =
  "Expense Tracker reads this phone's location while you are using the app, to save where a " +
    "payment was made. The place is stored on this phone with the transaction, is included in " +
    "your backups and exports, and is not shared by the app."

private const val PRIVACY_POLICY_URL =
  "https://github.com/dipesh9765/money-tracking-mobile-application/blob/main/PRIVACY.md"

/** Opens the privacy policy in the browser; the app itself has no internet access. */
fun openPrivacyPolicy(context: Context) {
  try {
    context.startActivity(
      Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  } catch (_: ActivityNotFoundException) {
    Toast.makeText(context, "No browser found", Toast.LENGTH_SHORT).show()
  }
}
