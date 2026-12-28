package com.alhalaqah.hifz.data.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class StorageStatus(
    val configured: Boolean,
    val rootUri: Uri? = null,
    val audioUri: Uri? = null,
    val error: String? = null
)

data class PhotoBackupItem(
    val name: String,
    val dataUrl: String
)

/**
 * Native Kotlin port of `PersistentDataPlugin.java`.
 * Manages the persistent public SAF `HifzTrack` folder hierarchy:
 *   HifzTrack/{Audio, Backup, StudentPhotos, Reports, Database}
 */
class PersistentStorageManager(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun savedRootUri(): Uri? {
        val raw = prefs.getString(KEY_TREE_URI, null)
        return if (raw.isNullOrBlank()) null else Uri.parse(raw)
    }

    suspend fun onParentFolderSelected(selected: Uri, intentFlags: Int): StorageStatus = withContext(Dispatchers.IO) {
        try {
            val takeFlags = intentFlags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            try {
                context.contentResolver.takePersistableUriPermission(selected, takeFlags)
            } catch (_: Exception) {
                context.contentResolver.takePersistableUriPermission(
                    selected,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }

            val alreadyHifzTrack = "HifzTrack".equals(displayName(selected), ignoreCase = true)
            val legacyBackup = if (alreadyHifzTrack) null else findChild(selected, BACKUP_FILENAME)
            val root = if (alreadyHifzTrack) selected else asTreeUri(ensureFolder(selected, "HifzTrack"))

            val audio = ensureFolder(root, "Audio")
            val backup = ensureFolder(root, "Backup")
            ensureFolder(root, "StudentPhotos")
            ensureFolder(root, "Reports")
            ensureFolder(root, "Database")

            if (legacyBackup != null && findChild(backup, BACKUP_FILENAME) == null) {
                context.contentResolver.openInputStream(legacyBackup)?.use { input ->
                    val bytes = input.readBytes()
                    writeChild(backup, BACKUP_FILENAME, "application/json", bytes)
                }
            }

            prefs.edit().putString(KEY_TREE_URI, root.toString()).apply()
            StorageStatus(configured = true, rootUri = root, audioUri = audio)
        } catch (e: Exception) {
            StorageStatus(configured = false, error = e.message ?: "Could not create HifzTrack folders")
        }
    }

    suspend fun getStatus(): StorageStatus = withContext(Dispatchers.IO) {
        val root = savedRootUri() ?: return@withContext StorageStatus(configured = false)
        try {
            val audio = ensureFolder(root, "Audio")
            ensureFolder(root, "Backup")
            ensureFolder(root, "StudentPhotos")
            ensureFolder(root, "Reports")
            ensureFolder(root, "Database")
            StorageStatus(configured = true, rootUri = root, audioUri = audio)
        } catch (e: Exception) {
            StorageStatus(configured = false, error = e.message ?: "Storage folder unavailable")
        }
    }

    suspend fun saveBackup(json: String, photos: List<PhotoBackupItem>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = savedRootUri() ?: error("Select the permanent HifzTrack folder first.")
            val backupFolder = ensureFolder(root, "Backup")
            writeChild(backupFolder, BACKUP_FILENAME, "application/json", json.toByteArray(Charsets.UTF_8))

            val photoFolder = ensureFolder(root, "StudentPhotos")
            val keep = mutableSetOf<String>()
            for (photo in photos) {
                val comma = photo.dataUrl.indexOf(',')
                if (photo.name.isBlank() || comma < 0) continue
                keep.add(photo.name)
                val bytes = Base64.decode(photo.dataUrl.substring(comma + 1), Base64.DEFAULT)
                val mime = if (photo.dataUrl.startsWith("data:image/png")) "image/png" else "image/jpeg"
                writeChild(photoFolder, photo.name, mime, bytes)
            }
            prunePhotos(photoFolder, keep)
            photos.size
        }
    }

    suspend fun readLatestBackup(): String? = withContext(Dispatchers.IO) {
        val root = savedRootUri() ?: return@withContext null
        try {
            val backupFolder = ensureFolder(root, "Backup")
            val file = findChild(backupFolder, BACKUP_FILENAME)
                ?: findChild(root, BACKUP_FILENAME)
                ?: return@withContext null
            context.contentResolver.openInputStream(file)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var n: Int
                while (input.read(buf).also { n = it } != -1) out.write(buf, 0, n)
                out.toString(Charsets.UTF_8.name())
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readJsonFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
    }

    suspend fun writeJsonToUri(uri: Uri, json: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open output stream")
        }.isSuccess
    }

    private fun asDocumentUri(uri: Uri): Uri {
        val docId = if (DocumentsContract.isDocumentUri(context, uri)) {
            DocumentsContract.getDocumentId(uri)
        } else {
            DocumentsContract.getTreeDocumentId(uri)
        }
        return DocumentsContract.buildDocumentUriUsingTree(uri, docId)
    }

    private fun asTreeUri(uri: Uri): Uri {
        val doc = asDocumentUri(uri)
        return DocumentsContract.buildTreeDocumentUri(doc.authority, DocumentsContract.getTreeDocumentId(doc))
    }

    private fun displayName(uri: Uri): String {
        return try {
            val doc = asDocumentUri(uri)
            context.contentResolver.query(
                doc,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c -> if (c.moveToFirst()) c.getString(0) ?: "" else "" } ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun ensureFolder(parent: Uri, name: String): Uri {
        val parentDoc = asDocumentUri(parent)
        val existing = findChild(parentDoc, name)
        if (existing != null) return existing
        return DocumentsContract.createDocument(
            context.contentResolver,
            parentDoc,
            DocumentsContract.Document.MIME_TYPE_DIR,
            name
        ) ?: error("Could not create folder $name")
    }

    private fun findChild(parent: Uri, name: String): Uri? {
        return try {
            val parentDoc = asDocumentUri(parent)
            val tree = asTreeUri(parent)
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(
                tree,
                DocumentsContract.getDocumentId(parentDoc)
            )
            context.contentResolver.query(
                children,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    if (name == c.getString(1)) {
                        return DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun writeChild(parent: Uri, name: String, mime: String, bytes: ByteArray) {
        val parentDoc = asDocumentUri(parent)
        val file = findChild(parentDoc, name)
            ?: DocumentsContract.createDocument(context.contentResolver, parentDoc, mime, name)
            ?: error("Could not create $name")
        context.contentResolver.openOutputStream(file, "wt")?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Could not write $name")
    }

    private fun prunePhotos(folder: Uri, keep: Set<String>) {
        try {
            val parentDoc = asDocumentUri(folder)
            val tree = asTreeUri(folder)
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(
                tree,
                DocumentsContract.getDocumentId(parentDoc)
            )
            context.contentResolver.query(
                children,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1) ?: continue
                    if (name !in keep) {
                        val stale = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0))
                        DocumentsContract.deleteDocument(context.contentResolver, stale)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val PREFS_NAME = "hifz_persistent_storage"
        private const val KEY_TREE_URI = "tree_uri"
        const val BACKUP_FILENAME = "HifzTrack-latest.json"
    }
}
