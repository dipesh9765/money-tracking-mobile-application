package com.expenseinterceptor.data.transfer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

/** A file the user picked, ready to be read. */
class ImportFile(val stream: InputStream, val kind: ImportKind)

/** Opens a user-picked document. Separate from the importer so tests can supply plain streams. */
interface ImportSource {
  /** Throws [IOException] if the file is missing, unreadable or larger than [MAX_BYTES]. */
  fun open(uri: String): ImportFile

  companion object {
    /**
     * Larger files are refused before parsing: the workbook reader holds the whole file in memory.
     */
    const val MAX_BYTES = 5L * 1024 * 1024
  }
}

class ContentResolverImportSource
@Inject
constructor(@ApplicationContext private val context: Context) : ImportSource {

  override fun open(uri: String): ImportFile {
    val parsed = Uri.parse(uri)
    val resolver = context.contentResolver
    val size =
      resolver.query(parsed, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
        if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
      }
    if (size != null && size > ImportSource.MAX_BYTES) throw IOException(TOO_LARGE)
    val mime = resolver.getType(parsed).orEmpty()
    val stream = resolver.openInputStream(parsed) ?: throw IOException("Could not open file")
    // Some providers report no size, so the limit is enforced while reading too.
    return ImportFile(
      LimitedInputStream(stream, ImportSource.MAX_BYTES),
      importKindOf(mime, displayName(parsed)),
    )
  }

  private fun displayName(uri: Uri): String =
    context.contentResolver
      .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { if (it.moveToFirst() && !it.isNull(0)) it.getString(0) else null }
      ?: uri.lastPathSegment.orEmpty()
}

private val TOO_LARGE = "File is larger than ${ImportSource.MAX_BYTES / (1024 * 1024)} MB"

/** Throws [IOException] once more than [limit] bytes have been read. */
internal class LimitedInputStream(input: InputStream, private val limit: Long) :
  FilterInputStream(input) {

  private var total = 0L

  override fun read(): Int = super.read().also { if (it >= 0) count(1) }

  override fun read(b: ByteArray, off: Int, len: Int): Int =
    super.read(b, off, len).also { if (it > 0) count(it) }

  private fun count(bytes: Int) {
    total += bytes
    if (total > limit) throw IOException(TOO_LARGE)
  }
}

/**
 * Picks the reader for a picked file. A `.csv` name wins over the MIME type, because Windows,
 * OneDrive and many file providers report CSV files as `application/vnd.ms-excel`.
 */
internal fun importKindOf(mime: String, name: String): ImportKind {
  val excel =
    !name.endsWith(".csv", ignoreCase = true) &&
      (mime.contains("spreadsheet") ||
        mime.contains("excel") ||
        name.endsWith(".xlsx", ignoreCase = true))
  return if (excel) ImportKind.EXCEL else ImportKind.CSV
}
