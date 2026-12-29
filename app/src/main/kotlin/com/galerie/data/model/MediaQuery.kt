package com.galerie.data.model

enum class MediaFilter { All, Favorites, Photos, Videos }

enum class SortOrder { Newest, Oldest, Modified, Size, Name }

fun List<MediaItem>.filteredBy(filter: MediaFilter, query: String = ""): List<MediaItem> {
    val text = query.trim()
    return filter { item ->
        val matchesFilter = when (filter) {
            MediaFilter.All -> true
            MediaFilter.Favorites -> item.isFavorite
            MediaFilter.Photos -> !item.isVideo
            MediaFilter.Videos -> item.isVideo
        }
        matchesFilter && (
            text.isEmpty() ||
                item.displayName.contains(text, ignoreCase = true) ||
                item.bucketName.contains(text, ignoreCase = true)
            )
    }
}

fun List<MediaItem>.sortedBy(order: SortOrder): List<MediaItem> = when (order) {
    SortOrder.Newest -> sortedByDescending { it.dateTaken }
    SortOrder.Oldest -> sortedBy { it.dateTaken }
    SortOrder.Modified -> sortedByDescending { it.dateModified }
    SortOrder.Size -> sortedByDescending { it.size }
    SortOrder.Name -> sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
}
