package com.galerie.data.local

import com.galerie.data.model.HomeTab
import com.galerie.data.model.SortOrder
import com.galerie.data.model.ThemeMode
import com.galerie.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsJsonTest {
    private val defaults = UserPreferences()

    /** Every setting differs from its default, so one that is forgotten makes the test fail. */
    private val changed = UserPreferences(
        gridColumnCount = 5,
        showVideosTab = false,
        showFavoritesTab = false,
        showSearchTab = false,
        albumsAsGrid = false,
        albumColumnCount = 4,
        sortOrder = SortOrder.Name,
        themeMode = ThemeMode.Light,
        dynamicColor = false,
        haptics = false,
        autoPictureInPicture = true,
        stripMetadata = false,
        blockScreenshots = true,
        lockDelaySeconds = 300,
        showDayHeadings = false,
        roundedThumbnails = false,
        keepScreenOn = false,
        autoplayVideos = false,
        loopVideos = true,
        muteVideos = true,
        blockOverlays = false,
    )

    @Test
    fun `restores every setting that was saved`() {
        val text = SettingsJson.write(changed, AppIcon.Butterfly)
        val restored = SettingsJson.read(text, defaults, AppIcon.Default)
        assertEquals(changed, restored.preferences)
        assertEquals(AppIcon.Butterfly, restored.icon)
    }

    @Test
    fun `keeps the app lock and last tab of this device`() {
        val here = defaults.copy(appLock = true, lastTab = HomeTab.Albums)
        val text = SettingsJson.write(changed, AppIcon.Eye)
        assertFalse(text.contains("appLock"))
        val restored = SettingsJson.read(text, here, AppIcon.Default).preferences
        assertTrue(restored.appLock)
        assertEquals(HomeTab.Albums, restored.lastTab)
    }

    @Test
    fun `ignores missing and invalid values`() {
        val text = """
            {"app": "com.galerie", "format": 1, "settings":
            {"gridColumns": 99, "theme": "Pink", "lockDelaySeconds": -5, "haptics": "x"}}
        """.trimIndent()
        val restored = SettingsJson.read(text, defaults, AppIcon.Eye)
        assertEquals(defaults.copy(gridColumnCount = 5), restored.preferences)
        assertEquals(AppIcon.Eye, restored.icon)
    }

    @Test
    fun `refuses other files`() {
        listOf("", "hello", "[1]", "{}", """{"app": "other", "settings": {}}""", """{"app": "com.galerie"}""")
            .forEach { text ->
                assertThrows(NotASettingsFile::class.java) {
                    SettingsJson.read(text, defaults, AppIcon.Default)
                }
            }
    }
}
