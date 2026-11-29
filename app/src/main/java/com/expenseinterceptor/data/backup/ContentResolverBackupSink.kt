package com.expenseinterceptor.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.expenseinterceptor.domain.port.BackupSink
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject

/** Writes into a folder picked with the system folder picker (a Storage Access Framework tree). */
class ContentResolverBackupSink @Inject constructor(@ApplicationContext context: Context) :
  BackupSink {

  private val resolver = context.contentResolver

  override fun write(folderUri: String, fileName: String, writer: (OutputStream) -> Unit) {
    val tree = Uri.parse(folderUri)
    val folder =
      DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val file =
      find(tree, folder, fileName)
        ?: DocumentsContract.createDocument(resolver, folder, "text/csv", fileName)
        ?: throw IOException("Could not create $fileName in the folder")
    val out = resolver.openOutputStream(file, "wt") ?: throw IOException("Could not open $fileName")
    out.use(writer)
  }

  private fun find(tree: Uri, folder: Uri, name: String): Uri? {
    val children =
      DocumentsContract.buildChildDocumentsUriUsingTree(
        tree,
        DocumentsContract.getDocumentId(folder),
      )
    val columns =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      )
    resolver.query(children, columns, null, null, null)?.use { cursor ->
      while (cursor.moveToNext()) {
        if (cursor.getString(1) == name) {
          return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
        }
      }
    }
    return null
  }
}
