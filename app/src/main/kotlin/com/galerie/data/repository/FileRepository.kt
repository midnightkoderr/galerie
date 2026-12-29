package com.galerie.data.repository

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.MediaStore.MediaColumns
import android.provider.MediaStore.Images
import android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY
import android.provider.MediaStore.Video
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.galerie.data.model.MediaItem
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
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

    /** Turns a photo clockwise. JPEG files only get a new orientation and lose no quality. */
    suspend fun rotate(item: MediaItem) = withContext(Dispatchers.IO) {
        if (item.mimeType == JPEG) {
            openFile(item.uri, "rw").use {
                ExifInterface(it.fileDescriptor).apply {
                    rotate(90)
                    saveAttributes()
                }
            }
        } else {
            val source = ImageDecoder.createSource(resolver, item.uri)
            val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            val turned = Bitmap.createBitmap(
                bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(90f) }, true,
            )
            val output = resolver.openOutputStream(item.uri, "wt")
                ?: throw IOException("Can't write ${item.uri}")
            output.use { turned.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** Overwrites the content with random data before deleting the file. */
    suspend fun secureDelete(items: List<MediaItem>) = withContext(Dispatchers.IO) {
        val random = SecureRandom()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 8)
        items.forEach { item ->
            openFile(item.uri, "rw").use { file ->
                FileOutputStream(file.fileDescriptor).use { output ->
                    var left = file.statSize
                    while (left > 0) {
                        random.nextBytes(buffer)
                        val count = minOf(left, buffer.size.toLong()).toInt()
                        output.write(buffer, 0, count)
                        left -= count
                    }
                    output.fd.sync()
                }
            }
            if (resolver.delete(item.uri, null, null) == 0) throw IOException("Not deleted")
        }
    }

    /**
     * Copies items into [PHOTOS_FOLDER] inside [tree], a folder picked by the user, with one
     * subfolder per album.
     * Files that are there already with the same size are skipped.
     */
    suspend fun backup(items: List<MediaItem>, tree: Uri) = withContext(Dispatchers.IO) {
        val root = subfolder(tree, DocumentsContract.getTreeDocumentId(tree), PHOTOS_FOLDER)
        val folders = children(tree, root)
        items.groupBy { it.relativePath.trim('/').replace('/', '-').ifEmpty { "Other" } }
            .forEach { (name, group) ->
                val folder = subfolder(tree, root, name, folders)
                val existing = children(tree, folder)
                group.forEach { item ->
                    ensureActive()
                    val old = existing[item.displayName]
                    if (old?.size != item.size) {
                        val target = old?.let { DocumentsContract.buildDocumentUriUsingTree(tree, it.id) }
                            ?: create(tree, folder, ANY_TYPE, item.displayName)
                        val output = resolver.openOutputStream(target, "wt")
                            ?: throw IOException("Can't write $target")
                        output.use { open(item.uri).use { input -> input.copyTo(it) } }
                    }
                }
            }
    }

    /** The ID of the folder [name] inside [parent], which is created if it isn't there yet. */
    private fun subfolder(
        tree: Uri,
        parent: String,
        name: String,
        existing: Map<String, Child> = children(tree, parent),
    ): String = existing[name]?.id
        ?: DocumentsContract.getDocumentId(create(tree, parent, Document.MIME_TYPE_DIR, name))

    private class Child(val id: String, val size: Long)

    private fun children(tree: Uri, folder: String): Map<String, Child> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folder)
        val columns =
            arrayOf(Document.COLUMN_DISPLAY_NAME, Document.COLUMN_DOCUMENT_ID, Document.COLUMN_SIZE)
        val cursor = resolver.query(uri, columns, null, null, null)
            ?: throw IOException("Can't read the backup folder")
        return cursor.use {
            buildMap {
                while (it.moveToNext()) put(it.getString(0), Child(it.getString(1), it.getLong(2)))
            }
        }
    }

    private fun create(tree: Uri, folder: String, mimeType: String, name: String): Uri {
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, folder)
        return DocumentsContract.createDocument(resolver, parent, mimeType, name)
            ?: throw IOException("Can't create $name")
    }

    private fun openFile(uri: Uri, mode: String) =
        resolver.openFileDescriptor(uri, mode) ?: throw IOException("Can't open $uri")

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
        private const val JPEG = "image/jpeg"

        /** Keeps the storage provider from adding a second extension to the name. */
        private const val ANY_TYPE = "application/octet-stream"

        private const val PHOTOS_FOLDER = "photos-backup"

        /** Types that [rotate] can write. */
        val ROTATABLE_TYPES = setOf(JPEG, "image/png")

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
