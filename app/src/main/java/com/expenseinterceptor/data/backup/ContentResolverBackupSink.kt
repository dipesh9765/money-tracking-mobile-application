package com.expenseinterceptor.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.expenseinterceptor.domain.port.BackupSink
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

/** Writes into a folder picked with the system folder picker (a Storage Access Framework tree). */
class ContentResolverBackupSink @Inject constructor(@ApplicationContext context: Context) :
  BackupSink {

  private val resolver = context.contentResolver

  override fun write(
    folderUri: String,
    fileName: String,
    mimeType: String,
    writer: (OutputStream) -> Unit,
  ) {
    val tree = Uri.parse(folderUri)
    val folder =
      DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val file =
      children(tree)[fileName]?.uri
        ?: DocumentsContract.createDocument(resolver, folder, mimeType, fileName)
        ?: throw IOException("Could not create $fileName in the folder")
    val out = resolver.openOutputStream(file, "wt") ?: throw IOException("Could not open $fileName")
    out.use(writer)
  }

  override fun sizes(folderUri: String): Map<String, Long> =
    children(Uri.parse(folderUri)).mapValues { it.value.size }

  override fun read(folderUri: String, fileName: String, reader: (InputStream) -> Unit) {
    val file =
      children(Uri.parse(folderUri))[fileName]?.uri ?: throw IOException("$fileName is not there")
    val input = resolver.openInputStream(file) ?: throw IOException("Could not open $fileName")
    input.use(reader)
  }

  private class Child(val uri: Uri, val size: Long)

  private fun children(tree: Uri): Map<String, Child> {
    val list =
      DocumentsContract.buildChildDocumentsUriUsingTree(
        tree,
        DocumentsContract.getTreeDocumentId(tree),
      )
    val columns =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_SIZE,
      )
    val found = mutableMapOf<String, Child>()
    resolver.query(list, columns, null, null, null)?.use { cursor ->
      while (cursor.moveToNext()) {
        val uri = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
        found[cursor.getString(1)] = Child(uri, cursor.getLong(2))
      }
    }
    return found
  }
}
