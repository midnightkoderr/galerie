package com.galerie.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.galerie.data.model.HomeTab
import com.galerie.data.model.SortOrder
import com.galerie.data.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

class UserPreferencesRepository(context: Context) {
    private val store: DataStore<Preferences> = context.applicationContext.dataStore

    val preferences: Flow<UserPreferences> = store.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(::read)

    /** Changes the stored settings in one step, so quick changes in a row are not lost. */
    suspend fun update(change: (UserPreferences) -> UserPreferences) {
        store.edit { stored -> write(stored, change(read(stored))) }
    }

    private fun read(stored: Preferences): UserPreferences {
        val defaults = UserPreferences()
        return UserPreferences(
            gridColumnCount = (stored[COLUMNS] ?: defaults.gridColumnCount)
                .coerceIn(UserPreferences.COLUMN_RANGE),
            showVideosTab = stored[SHOW_VIDEOS] ?: defaults.showVideosTab,
            showFavoritesTab = stored[SHOW_FAVORITES] ?: defaults.showFavoritesTab,
            showSearchTab = stored[SHOW_SEARCH] ?: defaults.showSearchTab,
            lastTab = enumOr(stored[LAST_TAB], defaults.lastTab),
            backupFolder = stored[BACKUP_FOLDER],
            albumsAsGrid = stored[ALBUMS_AS_GRID] ?: defaults.albumsAsGrid,
            albumColumnCount = (stored[ALBUM_COLUMNS] ?: defaults.albumColumnCount)
                .coerceIn(UserPreferences.ALBUM_COLUMN_RANGE),
            sortOrder = enumOr(stored[SORT_ORDER], defaults.sortOrder),
            lockDelaySeconds = stored[LOCK_DELAY] ?: defaults.lockDelaySeconds,
            showDayHeadings = stored[SHOW_DAYS] ?: defaults.showDayHeadings,
            roundedThumbnails = stored[ROUNDED] ?: defaults.roundedThumbnails,
            keepScreenOn = stored[KEEP_SCREEN_ON] ?: defaults.keepScreenOn,
            autoplayVideos = stored[AUTOPLAY] ?: defaults.autoplayVideos,
            loopVideos = stored[LOOP] ?: defaults.loopVideos,
            muteVideos = stored[MUTE] ?: defaults.muteVideos,
            blockOverlays = stored[BLOCK_OVERLAYS] ?: defaults.blockOverlays,
            themeMode = enumOr(stored[THEME_MODE], defaults.themeMode),
            dynamicColor = stored[DYNAMIC_COLOR] ?: defaults.dynamicColor,
            haptics = stored[HAPTICS] ?: defaults.haptics,
            autoPictureInPicture = stored[AUTO_PIP] ?: defaults.autoPictureInPicture,
            stripMetadata = stored[STRIP_METADATA] ?: defaults.stripMetadata,
            appLock = stored[APP_LOCK] ?: defaults.appLock,
            blockScreenshots = stored[BLOCK_SCREENSHOTS] ?: defaults.blockScreenshots,
        )
    }

    private fun write(
        stored: MutablePreferences,
        value: UserPreferences,
    ) {
        stored[COLUMNS] = value.gridColumnCount.coerceIn(UserPreferences.COLUMN_RANGE)
        stored[SHOW_VIDEOS] = value.showVideosTab
        stored[SHOW_FAVORITES] = value.showFavoritesTab
        stored[SHOW_SEARCH] = value.showSearchTab
        stored[LAST_TAB] = value.lastTab.name
        value.backupFolder?.let { stored[BACKUP_FOLDER] = it }
        stored[ALBUMS_AS_GRID] = value.albumsAsGrid
        stored[ALBUM_COLUMNS] = value.albumColumnCount
        stored[SORT_ORDER] = value.sortOrder.name
        stored[LOCK_DELAY] = value.lockDelaySeconds
        stored[SHOW_DAYS] = value.showDayHeadings
        stored[ROUNDED] = value.roundedThumbnails
        stored[KEEP_SCREEN_ON] = value.keepScreenOn
        stored[AUTOPLAY] = value.autoplayVideos
        stored[LOOP] = value.loopVideos
        stored[MUTE] = value.muteVideos
        stored[BLOCK_OVERLAYS] = value.blockOverlays
        stored[THEME_MODE] = value.themeMode.name
        stored[DYNAMIC_COLOR] = value.dynamicColor
        stored[HAPTICS] = value.haptics
        stored[AUTO_PIP] = value.autoPictureInPicture
        stored[STRIP_METADATA] = value.stripMetadata
        stored[APP_LOCK] = value.appLock
        stored[BLOCK_SCREENSHOTS] = value.blockScreenshots
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        val COLUMNS = intPreferencesKey("grid_column_count")
        val SHOW_VIDEOS = booleanPreferencesKey("show_videos_tab")
        val SHOW_FAVORITES = booleanPreferencesKey("show_favorites_tab")
        val SHOW_SEARCH = booleanPreferencesKey("show_search_tab")
        val LAST_TAB = stringPreferencesKey("last_tab")
        val BACKUP_FOLDER = stringPreferencesKey("backup_folder")
        val ALBUMS_AS_GRID = booleanPreferencesKey("albums_as_grid")
        val ALBUM_COLUMNS = intPreferencesKey("album_column_count")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val LOCK_DELAY = intPreferencesKey("lock_delay_seconds")
        val SHOW_DAYS = booleanPreferencesKey("show_day_headings")
        val ROUNDED = booleanPreferencesKey("rounded_thumbnails")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTOPLAY = booleanPreferencesKey("autoplay_videos")
        val LOOP = booleanPreferencesKey("loop_videos")
        val MUTE = booleanPreferencesKey("mute_videos")
        val BLOCK_OVERLAYS = booleanPreferencesKey("block_overlays")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTICS = booleanPreferencesKey("haptics")
        val AUTO_PIP = booleanPreferencesKey("auto_picture_in_picture")
        val STRIP_METADATA = booleanPreferencesKey("strip_metadata")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
    }
}
