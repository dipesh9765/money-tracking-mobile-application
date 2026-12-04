package com.expenseinterceptor.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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

  /** Younger files may belong to a transaction that is still being edited. */
  const val ORPHAN_AGE_MILLIS = 60 * 60 * 1000L

  fun hasAny(context: Context): Boolean = !File(context.filesDir, FOLDER).list().isNullOrEmpty()

  /** Deletes photos not named in [keep] and last written before [olderThan]. */
  fun deleteExcept(context: Context, keep: Set<String>, olderThan: Long = Long.MAX_VALUE) {
    File(context.filesDir, FOLDER)
      .listFiles()
      ?.filter { it.name !in keep && it.lastModified() < olderThan }
      ?.forEach { it.delete() }
  }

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
    val bitmap =
      BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    return bitmap?.let { upright(it, file) }
  }

  /** Cameras store the sensor's picture and say in EXIF how far to turn it. */
  private fun upright(bitmap: Bitmap, file: File): Bitmap {
    val degrees =
      when (
        runCatching { ExifInterface(file.path) }
          .getOrNull()
          ?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
      ) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
      }
    val turn = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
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
