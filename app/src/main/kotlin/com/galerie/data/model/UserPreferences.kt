package com.galerie.data.model

/** Tabs of the bottom bar. Photos and Albums are always shown. */
enum class HomeTab { Photos, Videos, Albums, Favorites, Search }

enum class ThemeMode { Black, Light }

data class UserPreferences(
    val gridColumnCount: Int = DEFAULT_COLUMNS,
    val showVideosTab: Boolean = false,
    val showFavoritesTab: Boolean = true,
    val showSearchTab: Boolean = true,
    val lastTab: HomeTab = HomeTab.Photos,
    val albumsAsGrid: Boolean = true,
    val sortOrder: SortOrder = SortOrder.Newest,
    val themeMode: ThemeMode = ThemeMode.Black,
    val dynamicColor: Boolean = true,
    val haptics: Boolean = true,
    val autoPictureInPicture: Boolean = false,
    val stripMetadata: Boolean = true,
    val appLock: Boolean = false,
    val blockScreenshots: Boolean = false,
) {
    val visibleTabs: List<HomeTab>
        get() = HomeTab.entries.filter { tab ->
            when (tab) {
                HomeTab.Photos, HomeTab.Albums -> true
                HomeTab.Videos -> showVideosTab
                HomeTab.Favorites -> showFavoritesTab
                HomeTab.Search -> showSearchTab
            }
        }

    /** The tab to show: the last one used, or Photos if it has been hidden since. */
    val currentTab: HomeTab
        get() = lastTab.takeIf { it in visibleTabs } ?: HomeTab.Photos

    companion object {
        const val DEFAULT_COLUMNS = 3
        val COLUMN_RANGE = 1..5
    }
}
