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
            albumsAsGrid = stored[ALBUMS_AS_GRID] ?: defaults.albumsAsGrid,
            sortOrder = enumOr(stored[SORT_ORDER], defaults.sortOrder),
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
        stored[ALBUMS_AS_GRID] = value.albumsAsGrid
        stored[SORT_ORDER] = value.sortOrder.name
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        val COLUMNS = intPreferencesKey("grid_column_count")
        val SHOW_VIDEOS = booleanPreferencesKey("show_videos_tab")
        val SHOW_FAVORITES = booleanPreferencesKey("show_favorites_tab")
        val SHOW_SEARCH = booleanPreferencesKey("show_search_tab")
        val LAST_TAB = stringPreferencesKey("last_tab")
        val ALBUMS_AS_GRID = booleanPreferencesKey("albums_as_grid")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }
}
