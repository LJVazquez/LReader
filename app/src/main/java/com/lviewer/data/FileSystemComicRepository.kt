package com.lviewer.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import com.github.junrar.Archive
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream
import kotlin.math.abs

class FileSystemComicRepository(
    private val contentResolver: ContentResolver
) : ComicRepository {

    var currentUri: Uri? = null

    private var cachedItems: List<GridItem>? = null

    private val allowedExtensions = setOf("cbr", "cbz", "zip")
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")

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

    override suspend fun extractPages(gridItem: GridItem, cacheDir: File): List<ComicPage> {
        val uri = Uri.parse(gridItem.content)
        val inputStream = contentResolver.openInputStream(uri) ?: return emptyList()
        val comicHash = abs(gridItem.id).toString()

        val pages = mutableListOf<ComicPage>()
        val uriLower = uri.toString().lowercase()

        when {
            uriLower.endsWith(".cbr") || uriLower.endsWith(".rar") -> {
                extractFromRar(inputStream, comicHash, cacheDir, pages)
            }
            else -> {
                extractFromZip(inputStream, comicHash, cacheDir, pages)
            }
        }

        return pages.sortedBy { it.index }
    }

    private fun extractFromZip(
        inputStream: java.io.InputStream,
        comicHash: String,
        cacheDir: File,
        pages: MutableList<ComicPage>
    ) {
        val entries = mutableListOf<Pair<String, ByteArray>>()

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory && isImageFile(name)) {
                    entries.add(name to zip.readBytes())
                }
                entry = zip.nextEntry
            }
        }

        entries.sortBy { it.first }

        entries.forEachIndexed { index, (name, data) ->
            val ext = name.substringAfterLast('.', "jpg")
            val cacheFile = File(cacheDir, "${comicHash}_${String.format("%04d", index)}.$ext")
            if (!cacheFile.exists()) {
                cacheFile.writeBytes(data)
            }
            pages.add(ComicPage(index, name, cacheFile))
        }
    }

    private fun extractFromRar(
        inputStream: java.io.InputStream,
        comicHash: String,
        cacheDir: File,
        pages: MutableList<ComicPage>
    ) {
        try {
            val archive = Archive(inputStream)
            val fileHeaders = archive.fileHeaders
                .filter { !it.isDirectory && isImageFile(it.fileName) }
                .sortedBy { it.fileName }

            fileHeaders.forEachIndexed { index, fh ->
                val ext = fh.fileName.substringAfterLast('.', "jpg")
                val cacheFile = File(cacheDir, "${comicHash}_${String.format("%04d", index)}.$ext")
                if (!cacheFile.exists()) {
                    FileOutputStream(cacheFile).use { output ->
                        archive.extractFile(fh, output)
                    }
                }
                pages.add(ComicPage(index, fh.fileName, cacheFile))
            }
        } catch (_: Exception) {
        }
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

    private fun isImageFile(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return ext in imageExtensions
    }
}
