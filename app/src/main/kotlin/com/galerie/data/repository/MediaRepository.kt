package com.galerie.data.repository

import android.app.PendingIntent
import android.content.ContentResolver
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import com.galerie.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class MediaRepository(private val resolver: ContentResolver) {

    /** All photos and videos outside the trash, again after every change on the device. */
    fun observeMedia(): Flow<List<MediaItem>> = observe { query(trashedOnly = false) }

    /** Items in the trash, the ones removed soonest first. */
    fun observeTrash(): Flow<List<MediaItem>> = observe { query(trashedOnly = true) }

    fun favoriteRequest(items: List<MediaItem>, favorite: Boolean): PendingIntent =
        MediaStore.createFavoriteRequest(resolver, items.map { it.uri }, favorite)

    fun trashRequest(items: List<MediaItem>, trashed: Boolean): PendingIntent =
        MediaStore.createTrashRequest(resolver, items.map { it.uri }, trashed)

    /** Asks for write access, for example to rename or move the items afterwards. */
    fun writeRequest(items: List<MediaItem>): PendingIntent =
        MediaStore.createWriteRequest(resolver, items.map { it.uri })

    fun deleteRequest(items: List<MediaItem>): PendingIntent =
        MediaStore.createDeleteRequest(resolver, items.map { it.uri })

    @OptIn(FlowPreview::class)
    private fun observe(load: () -> List<MediaItem>): Flow<List<MediaItem>> =
        changes()
            .debounce(300L)
            .onStart { emit(Unit) }
            .conflate()
            .map { load() }
            .flowOn(Dispatchers.IO)

    private fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        ).forEach { resolver.registerContentObserver(it, true, observer) }
        awaitClose { resolver.unregisterContentObserver(observer) }
    }

    private fun query(trashedOnly: Boolean): List<MediaItem> {
        val args = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${FileColumns.MEDIA_TYPE} IN (?, ?) AND ${FileColumns.IS_PENDING} = 0",
            )
            putStringArray(
                ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                arrayOf(
                    FileColumns.MEDIA_TYPE_IMAGE.toString(),
                    FileColumns.MEDIA_TYPE_VIDEO.toString(),
                ),
            )
            putStringArray(
                ContentResolver.QUERY_ARG_SORT_COLUMNS,
                arrayOf(if (trashedOnly) FileColumns.DATE_EXPIRES else FileColumns.DATE_TAKEN),
            )
            putInt(
                ContentResolver.QUERY_ARG_SORT_DIRECTION,
                if (trashedOnly) {
                    ContentResolver.QUERY_SORT_DIRECTION_ASCENDING
                } else {
                    ContentResolver.QUERY_SORT_DIRECTION_DESCENDING
                },
            )
            putInt(
                MediaStore.QUERY_ARG_MATCH_TRASHED,
                if (trashedOnly) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE,
            )
        }
        return try {
            resolver.query(COLLECTION, PROJECTION, args, null)?.use(::readItems).orEmpty()
        } catch (_: SecurityException) {
            // Access was taken away while the app was open
            emptyList()
        }
    }

    private fun readItems(cursor: Cursor): List<MediaItem> {
        val column = PROJECTION.associateWith(cursor::getColumnIndexOrThrow)
        fun long(name: String) = cursor.getLong(column.getValue(name))
        fun int(name: String) = cursor.getInt(column.getValue(name))
        fun string(name: String) = cursor.getString(column.getValue(name)).orEmpty()

        return buildList(cursor.count) {
            while (cursor.moveToNext()) {
                val modified = long(FileColumns.DATE_MODIFIED)
                add(
                    MediaItem(
                        id = long(FileColumns._ID),
                        isVideo = int(FileColumns.MEDIA_TYPE) == FileColumns.MEDIA_TYPE_VIDEO,
                        displayName = string(FileColumns.DISPLAY_NAME),
                        mimeType = string(FileColumns.MIME_TYPE),
                        bucketId = long(FileColumns.BUCKET_ID),
                        bucketName = string(FileColumns.BUCKET_DISPLAY_NAME),
                        relativePath = string(FileColumns.RELATIVE_PATH),
                        dateTaken = long(FileColumns.DATE_TAKEN).takeIf { it > 0 }
                            ?: (modified * 1000),
                        dateModified = modified,
                        size = long(FileColumns.SIZE),
                        width = int(FileColumns.WIDTH),
                        height = int(FileColumns.HEIGHT),
                        durationMs = long(FileColumns.DURATION),
                        isFavorite = int(FileColumns.IS_FAVORITE) == 1,
                        dateExpires = long(FileColumns.DATE_EXPIRES),
                    ),
                )
            }
        }
    }

    private companion object {
        val COLLECTION: Uri = MediaStore.Files.getContentUri("external")
        val PROJECTION = arrayOf(
            FileColumns._ID,
            FileColumns.MEDIA_TYPE,
            FileColumns.DISPLAY_NAME,
            FileColumns.MIME_TYPE,
            FileColumns.BUCKET_ID,
            FileColumns.BUCKET_DISPLAY_NAME,
            FileColumns.RELATIVE_PATH,
            FileColumns.DATE_TAKEN,
            FileColumns.DATE_MODIFIED,
            FileColumns.SIZE,
            FileColumns.WIDTH,
            FileColumns.HEIGHT,
            FileColumns.DURATION,
            FileColumns.IS_FAVORITE,
            FileColumns.DATE_EXPIRES,
        )
    }
}
