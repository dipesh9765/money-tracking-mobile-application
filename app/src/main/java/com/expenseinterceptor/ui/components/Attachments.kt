package com.expenseinterceptor.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale
import java.util.UUID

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

/** Receipt photos live in the app's private storage and are shared with the camera by URI. */
object Receipts {
  private const val FOLDER = "receipts"
  private const val MAX_SIDE = 1024

  /** A new empty file name for the camera to write to. */
  fun newName(): String = "${UUID.randomUUID()}.jpg"

  fun file(context: Context, name: String): File =
    File(File(context.filesDir, FOLDER).apply { mkdirs() }, File(name).name)

  fun uri(context: Context, name: String): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file(context, name))

  /** A small copy for the screen, or null if the file is gone or not a picture. */
  fun thumbnail(context: Context, name: String): Bitmap? {
    val file = file(context, name).takeIf { it.exists() } ?: return null
    val bounds =
      BitmapFactory.Options()
        .apply { inJustDecodeBounds = true }
        .also { BitmapFactory.decodeFile(file.path, it) }
    var sample = 1
    while (bounds.outWidth / sample > MAX_SIDE || bounds.outHeight / sample > MAX_SIDE) sample *= 2
    return BitmapFactory.decodeFile(
      file.path,
      BitmapFactory.Options().apply { inSampleSize = sample },
    )
  }

  /** Opens the full photo in the gallery app. */
  fun view(context: Context, name: String): Boolean =
    try {
      context.startActivity(
        Intent(Intent.ACTION_VIEW)
          .setDataAndType(uri(context, name), "image/jpeg")
          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      )
      true
    } catch (_: ActivityNotFoundException) {
      false
    }
}
