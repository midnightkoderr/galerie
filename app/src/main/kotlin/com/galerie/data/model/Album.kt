package com.galerie.data.model

data class Album(
    val id: Long,
    val name: String,
    val relativePath: String,
    val cover: MediaItem,
    val count: Int,
)

/** Folders that hold media, the one with the newest item first. */
fun List<MediaItem>.toAlbums(): List<Album> =
    groupBy { it.bucketId }
        .map { (id, items) ->
            val newest = items.maxBy { it.dateTaken }
            Album(id, newest.bucketName, newest.relativePath, newest, items.size)
        }
        .sortedByDescending { it.cover.dateTaken }
