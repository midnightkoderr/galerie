package com.galerie.data.local

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupFolderMissing : IOException("The backup folder can't be used")

/** The folder picked for backups, and the settings files in it. */
class BackupFolder(private val resolver: ContentResolver) {

    /** Keeps access to [folder] after a restart, and gives up access to [previous]. */
    fun remember(folder: Uri, previous: Uri?) {
        resolver.takePersistableUriPermission(folder, ACCESS)
        if (previous == null || previous == folder) return
        if (resolver.persistedUriPermissions.any { it.uri == previous }) {
            resolver.releasePersistableUriPermission(previous, ACCESS)
        }
    }

    /** Throws if [folder] was deleted or the app lost its access. */
    suspend fun check(folder: Uri) = withContext(Dispatchers.IO) {
        val exists = try {
            resolver.query(parentOf(folder), arrayOf(Document.COLUMN_DOCUMENT_ID), null, null, null)
                ?.use { it.count > 0 } ?: false
        } catch (_: RuntimeException) {
            // Storage providers report a missing folder in different ways
            false
        }
        if (!exists) throw BackupFolderMissing()
    }

    private fun parentOf(folder: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(
        folder,
        DocumentsContract.getTreeDocumentId(folder),
    )

    /** Creates a new file in [folder]. An older one from the same day is kept. */
    suspend fun saveSettings(folder: Uri, text: String) = withContext(Dispatchers.IO) {
        val name = "galerie-settings-${LocalDate.now()}.json"
        val file = DocumentsContract.createDocument(resolver, parentOf(folder), "application/json", name)
            ?: throw IOException("Can't create $name")
        val output = resolver.openOutputStream(file) ?: throw IOException("Can't write $name")
        output.use { it.write(text.toByteArray()) }
    }

    suspend fun loadSettings(file: Uri): String = withContext(Dispatchers.IO) {
        val input = resolver.openInputStream(file) ?: throw IOException("Can't read $file")
        input.bufferedReader().use { reader ->
            // Settings files are tiny, so anything longer is some other file
            val buffer = CharArray(MAX_LENGTH)
            var length = 0
            while (length < MAX_LENGTH) {
                val read = reader.read(buffer, length, MAX_LENGTH - length)
                if (read < 0) return@use String(buffer, 0, length)
                length += read
            }
            throw NotASettingsFile()
        }
    }

    private companion object {
        const val ACCESS =
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        const val MAX_LENGTH = 100_000
    }
}
