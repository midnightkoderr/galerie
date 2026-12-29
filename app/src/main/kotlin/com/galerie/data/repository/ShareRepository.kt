package com.galerie.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import com.galerie.data.model.MediaItem
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class ShareRepository(private val context: Context) {
    private val folder = File(context.cacheDir, "shared")

    /**
     * Copies photos with nothing but the picture itself in them. Videos and GIFs are returned
     * as they are.
     */
    suspend fun withoutMetadata(items: List<MediaItem>): List<Uri> = withContext(Dispatchers.IO) {
        deleteOldCopies()
        val target = File(folder, System.currentTimeMillis().toString())
        try {
            items.mapIndexed { index, item ->
                ensureActive()
                if (item.isVideo || item.mimeType == "image/gif") {
                    item.uri
                } else {
                    // One folder per file, as files from different albums can have the same name
                    copy(item, File(target, index.toString()).apply { mkdirs() })
                }
            }
        } catch (error: Throwable) {
            // Nothing is shared if one copy fails or the work is cancelled
            target.deleteRecursively()
            throw error
        }
    }

    private fun copy(item: MediaItem, target: File): Uri {
        val source = ImageDecoder.createSource(context.contentResolver, item.uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            decoder.setTargetSampleSize((longest + MAX_SIDE - 1) / MAX_SIDE)
        }
        val isPng = item.mimeType == "image/png"
        val name = item.displayName.substringBeforeLast('.')
        val file = File(target, if (isPng) "$name.png" else "$name.jpg")
        file.outputStream().use { output ->
            val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            bitmap.compress(format, JPEG_QUALITY, output)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /** The other app may still be reading the newest ones. */
    suspend fun deleteOldCopies() = withContext(Dispatchers.IO) {
        val limit = System.currentTimeMillis() - KEEP_MILLIS
        folder.listFiles().orEmpty()
            .filter { it.lastModified() < limit }
            .forEach { it.deleteRecursively() }
    }

    private companion object {
        const val JPEG_QUALITY = 95
        const val MAX_SIDE = 8192
        const val KEEP_MILLIS = 60 * 60 * 1000L
    }
}
