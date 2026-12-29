package com.galerie.data.cache

import android.content.ContentResolver
import android.graphics.Bitmap
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.util.LruCache
import android.util.Size
import com.galerie.data.model.MediaItem
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Thumbnails are kept in memory only and never written to storage. */
class ThumbnailCache(private val resolver: ContentResolver) {
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 5).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun get(mediaId: Long, targetSize: Int): Bitmap? = cache.get(key(mediaId, targetSize))

    /** Returns null if the file can't be decoded or [signal] was cancelled. */
    suspend fun load(item: MediaItem, targetSize: Int, signal: CancellationSignal): Bitmap? {
        get(item.id, targetSize)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                resolver.loadThumbnail(item.uri, Size(targetSize, targetSize), signal)
                    .also { cache.put(key(item.id, targetSize), it) }
            } catch (_: IOException) {
                null
            } catch (_: OperationCanceledException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }
    }

    fun evict(mediaId: Long) {
        SIZES.forEach { cache.remove(key(mediaId, it)) }
    }

    fun clear() = cache.evictAll()

    private fun key(mediaId: Long, targetSize: Int) = "${mediaId}_$targetSize"

    companion object {
        private const val LARGE = 512
        private const val SMALL = 256
        private val SIZES = listOf(LARGE, SMALL)

        fun sizeForColumns(columns: Int): Int = if (columns <= 2) LARGE else SMALL
    }
}
