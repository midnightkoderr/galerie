package com.galerie.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaQueryTest {
    private val beach = item(1, "Beach.jpg", bucket = "Camera", taken = 300, size = 10)
    private val clip = item(2, "clip.mp4", bucket = "Movies", taken = 100, size = 30, video = true)
    private val art = item(3, "art.png", bucket = "Downloads", taken = 200, size = 20, favorite = true)
    private val all = listOf(beach, clip, art)

    @Test
    fun `filters by type and favorite`() {
        assertEquals(all, all.filteredBy(MediaFilter.All))
        assertEquals(listOf(beach, art), all.filteredBy(MediaFilter.Photos))
        assertEquals(listOf(clip), all.filteredBy(MediaFilter.Videos))
        assertEquals(listOf(art), all.filteredBy(MediaFilter.Favorites))
    }

    @Test
    fun `search ignores case and looks at file and album names`() {
        assertEquals(listOf(beach), all.filteredBy(MediaFilter.All, " beach "))
        assertEquals(listOf(clip), all.filteredBy(MediaFilter.All, "movies"))
        assertEquals(emptyList<MediaItem>(), all.filteredBy(MediaFilter.Photos, "movies"))
    }

    @Test
    fun `sorts by each order`() {
        assertEquals(listOf(beach, art, clip), all.sortedBy(SortOrder.Newest))
        assertEquals(listOf(clip, art, beach), all.sortedBy(SortOrder.Oldest))
        assertEquals(listOf(clip, art, beach), all.sortedBy(SortOrder.Size))
        assertEquals(listOf(art, beach, clip), all.sortedBy(SortOrder.Name))
    }

    @Test
    fun `albums use the newest item as cover`() {
        val older = item(4, "old.jpg", bucket = "Camera", taken = 50)
        val albums = (all + older).toAlbums()
        assertEquals(listOf("Camera", "Downloads", "Movies"), albums.map { it.name })
        assertEquals(beach, albums.first().cover)
        assertEquals(2, albums.first().count)
    }

    @Test
    fun `days left are rounded up and never negative`() {
        val trashed = beach.copy(dateExpires = 86_400 * 2)
        assertEquals(2, trashed.daysLeft(nowMillis = 0))
        assertEquals(1, trashed.daysLeft(nowMillis = 86_400_000L + 1_000))
        assertEquals(0, trashed.daysLeft(nowMillis = 86_400_000L * 5))
    }

    @Test
    fun `a hidden tab falls back to photos`() {
        val preferences = UserPreferences(lastTab = HomeTab.Search)
        assertEquals(HomeTab.Search, preferences.currentTab)
        assertEquals(HomeTab.Photos, preferences.copy(showSearchTab = false).currentTab)
    }

    private fun item(
        id: Long,
        name: String,
        bucket: String,
        taken: Long,
        size: Long = 0,
        video: Boolean = false,
        favorite: Boolean = false,
    ) = MediaItem(
        id = id,
        isVideo = video,
        displayName = name,
        mimeType = if (video) "video/mp4" else "image/jpeg",
        bucketId = bucket.hashCode().toLong(),
        bucketName = bucket,
        relativePath = "$bucket/",
        dateTaken = taken,
        dateModified = taken,
        size = size,
        width = 0,
        height = 0,
        durationMs = 0,
        isFavorite = favorite,
        dateExpires = 0,
    )
}
