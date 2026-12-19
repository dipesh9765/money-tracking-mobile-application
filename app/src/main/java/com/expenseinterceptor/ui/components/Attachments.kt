package com.expenseinterceptor.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

/** Opens a place in Google Maps (or whichever map app the phone has). Returns false if none. */
fun openInMaps(context: Context, latitude: Double, longitude: Double, label: String): Boolean {
  val point = String.format(Locale.ROOT, "%.6f,%.6f", latitude, longitude)
  val uri = Uri.parse("geo:$point?q=$point(${Uri.encode(label)})")
  return try {
    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
  } catch (_: ActivityNotFoundException) {
    false
  }
}
