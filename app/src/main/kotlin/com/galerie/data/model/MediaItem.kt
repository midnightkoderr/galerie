package com.galerie.data.model

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore

data class MediaItem(
    val id: Long,
    val isVideo: Boolean,
    val displayName: String,
    val mimeType: String,
    val bucketId: Long,
    val bucketName: String,
    val relativePath: String,
    /** Capture time in milliseconds, or the modification time if the file has none. */
    val dateTaken: Long,
    val dateModified: Long,
    val size: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val isFavorite: Boolean,
    /** When a trashed item is removed for good, in seconds. 0 if it is not in the trash. */
    val dateExpires: Long,
) {
    val uri: Uri
        get() = ContentUris.withAppendedId(
            if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            },
            id,
        )

    fun daysLeft(nowMillis: Long): Int {
        val secondsLeft = dateExpires - nowMillis / 1000
        return ((secondsLeft + SECONDS_PER_DAY - 1) / SECONDS_PER_DAY).coerceAtLeast(0).toInt()
    }

    private companion object {
        const val SECONDS_PER_DAY = 86_400L
    }
}
