package com.galerie.data.repository

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore.MediaColumns
import android.provider.MediaStore.Images
import android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY
import android.provider.MediaStore.Video
import android.provider.OpenableColumns
import com.galerie.data.model.MediaItem
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Changes to files. Renaming and moving need write access to the items first, see
 * [MediaRepository.writeRequest]. Copies belong to the app and need no access.
 */
class FileRepository(private val resolver: ContentResolver) {

    /** Keeps the file extension, whatever [newName] says. */
    suspend fun rename(item: MediaItem, newName: String) = withContext(Dispatchers.IO) {
        update(item.uri, MediaColumns.DISPLAY_NAME, renamed(item.displayName, newName))
    }

    suspend fun move(items: List<MediaItem>, folder: String) = withContext(Dispatchers.IO) {
        items.forEach { update(it.uri, MediaColumns.RELATIVE_PATH, folder) }
    }

    suspend fun copy(items: List<MediaItem>, folder: String) = withContext(Dispatchers.IO) {
        items.forEach { item ->
            ensureActive()
            insert(item.uri, item.displayName, item.mimeType, folder)
        }
    }

    /** Copies files picked in another app into the album [IMPORT_FOLDER]. */
    suspend fun import(sources: List<Uri>) = withContext(Dispatchers.IO) {
        sources.forEach { source ->
            ensureActive()
            val type = resolver.getType(source) ?: throw IOException("Unknown type: $source")
            insert(source, displayName(source), type, IMPORT_FOLDER)
        }
    }

    /** Groups of files with identical content, the ones that waste most space first. */
    suspend fun findDuplicates(items: List<MediaItem>): List<List<MediaItem>> =
        withContext(Dispatchers.IO) {
            items.filter { it.size > 0 }
                .groupBy { it.size }
                .values
                .filter { it.size > 1 }
                .flatMap { sameSize ->
                    sameSize
                        .mapNotNull { item ->
                            ensureActive()
                            hash(item.uri)?.let { it to item }
                        }
                        .groupBy({ it.first }, { it.second })
                        .values
                        .filter { it.size > 1 }
                }
                .map { group -> group.sortedBy { it.dateTaken } }
                .sortedByDescending { group -> group.first().size * (group.size - 1) }
        }

    private fun update(uri: Uri, column: String, value: String) {
        val changed = resolver.update(uri, ContentValues().apply { put(column, value) }, null, null)
        if (changed == 0) throw IOException("Not changed: $uri")
    }

    private fun insert(source: Uri, name: String, mimeType: String, folder: String) {
        val collection = if (mimeType.startsWith("video/")) {
            Video.Media.getContentUri(VOLUME_EXTERNAL_PRIMARY)
        } else {
            Images.Media.getContentUri(VOLUME_EXTERNAL_PRIMARY)
        }
        val values = ContentValues().apply {
            put(MediaColumns.DISPLAY_NAME, name)
            put(MediaColumns.MIME_TYPE, mimeType)
            put(MediaColumns.RELATIVE_PATH, folder)
            // Hidden from other apps until it is complete
            put(MediaColumns.IS_PENDING, 1)
        }
        val target = resolver.insert(collection, values) ?: throw IOException("Can't create $name")
        var complete = false
        try {
            open(source).use { input ->
                val output = resolver.openOutputStream(target) ?: throw IOException("Can't write $name")
                output.use { input.copyTo(it) }
            }
            resolver.update(
                target,
                ContentValues().apply { put(MediaColumns.IS_PENDING, 0) },
                null,
                null,
            )
            complete = true
        } finally {
            if (!complete) resolver.delete(target, null, null)
        }
    }

    private fun open(uri: Uri): InputStream =
        resolver.openInputStream(uri) ?: throw IOException("Can't read $uri")

    private fun displayName(uri: Uri): String =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
            ?: "import_${System.currentTimeMillis()}"

    private fun hash(uri: Uri): String? = try {
        val digest = MessageDigest.getInstance("SHA-256")
        open(uri).use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 8)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    companion object {
        val IMPORT_FOLDER = "${Environment.DIRECTORY_PICTURES}/Imported/"
    }
}

/** [newName] with the extension of [oldName] and without characters that file names can't have. */
fun renamed(oldName: String, newName: String): String {
    val extension = oldName.substringAfterLast('.', "")
    val base = newName.trim()
        .let { if (extension.isEmpty()) it else it.removeSuffix(".$extension") }
        .replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "_")
        .trim()
    require(base.isNotEmpty()) { "The name is empty" }
    return if (extension.isEmpty()) base else "$base.$extension"
}
