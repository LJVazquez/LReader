package com.lviewer.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract

class FileSystemComicRepository(
    private val contentResolver: ContentResolver
) : ComicRepository {

    var currentUri: Uri? = null

    private var cachedItems: List<GridItem>? = null

    private val allowedExtensions = setOf("cbr", "cbz", "zip")

    override fun getComics(): List<GridItem> {
        val cached = cachedItems
        if (cached != null) return cached

        val uri = currentUri ?: return emptyList()

        val items = scanFolder(uri)
        cachedItems = items
        return items
    }

    override fun getComicById(id: Int): GridItem? {
        return getComics().find { it.id == id }
    }

    override fun getOptions(): List<OptionItem> {
        return getMockOptions()
    }

    fun scanFolder(uri: Uri): List<GridItem> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            uri,
            DocumentsContract.getTreeDocumentId(uri)
        )

        val items = mutableListOf<GridItem>()

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )

        contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeColumn = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

            while (cursor.moveToNext()) {
                val documentId = cursor.getString(idColumn)
                val displayName = cursor.getString(nameColumn) ?: continue
                val mimeType = cursor.getString(mimeColumn)

                if (mimeType != DocumentsContract.Document.MIME_TYPE_DIR &&
                    hasAllowedExtension(displayName)
                ) {
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(uri, documentId)
                    items.add(
                        GridItem(
                            id = fileUri.hashCode(),
                            title = displayName.removeSuffix(displayName.substringAfterLast('.', "")).trimEnd('.'),
                            content = fileUri.toString()
                        )
                    )
                }
            }
        }

        return items.sortedBy { it.title }
    }

    fun getFolderDisplayName(): String {
        val uri = currentUri ?: return ""

        val docId = DocumentsContract.getTreeDocumentId(uri)
        val docUri = DocumentsContract.buildDocumentUriUsingTree(uri, docId)

        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        contentResolver.query(docUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                if (nameIndex >= 0) {
                    return cursor.getString(nameIndex) ?: ""
                }
            }
        }
        return ""
    }

    fun invalidateCache() {
        cachedItems = null
    }

    private fun hasAllowedExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in allowedExtensions
    }
}
