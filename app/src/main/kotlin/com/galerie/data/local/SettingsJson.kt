package com.galerie.data.local

import com.galerie.data.model.SortOrder
import com.galerie.data.model.ThemeMode
import com.galerie.data.model.UserPreferences
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

class NotASettingsFile : IOException("Not a settings file of this app")

/**
 * The content of a settings file. The app lock is left out, as turning it on needs a
 * fingerprint or PIN, and a file must not be able to turn it off. The backup folder is left
 * out too, as access to it only counts for this installation.
 */
object SettingsJson {
    class Restored(val preferences: UserPreferences, val icon: AppIcon)

    fun write(preferences: UserPreferences, icon: AppIcon): String {
        val settings = JSONObject()
            .put("appIcon", icon.name)
            .put("theme", preferences.themeMode.name)
            .put("sortOrder", preferences.sortOrder.name)
            .put("gridColumns", preferences.gridColumnCount)
            .put("albumColumns", preferences.albumColumnCount)
            .put("lockDelaySeconds", preferences.lockDelaySeconds)
        switches.forEach { settings.put(it.key, it.get(preferences)) }
        return JSONObject()
            .put("app", APP)
            .put("format", FORMAT)
            .put("settings", settings)
            .toString(2)
    }

    /** Settings that are missing or not valid in [text] stay as they are now. */
    fun read(text: String, preferences: UserPreferences, icon: AppIcon): Restored {
        val settings = try {
            val file = JSONObject(text)
            if (file.optString("app") != APP) throw NotASettingsFile()
            file.getJSONObject("settings")
        } catch (_: JSONException) {
            throw NotASettingsFile()
        }
        val restored = preferences.copy(
            themeMode = settings.enum("theme", preferences.themeMode, ThemeMode.entries),
            sortOrder = settings.enum("sortOrder", preferences.sortOrder, SortOrder.entries),
            gridColumnCount = settings.optInt("gridColumns", preferences.gridColumnCount)
                .coerceIn(UserPreferences.COLUMN_RANGE),
            albumColumnCount = settings.optInt("albumColumns", preferences.albumColumnCount)
                .coerceIn(UserPreferences.ALBUM_COLUMN_RANGE),
            lockDelaySeconds = settings.optInt("lockDelaySeconds", preferences.lockDelaySeconds)
                .takeIf { it in UserPreferences.LOCK_DELAYS } ?: preferences.lockDelaySeconds,
        )
        return Restored(
            preferences = switches.fold(restored) { result, switch ->
                switch.set(result, settings.optBoolean(switch.key, switch.get(result)))
            },
            icon = settings.enum("appIcon", icon, AppIcon.entries),
        )
    }

    private fun <T : Enum<T>> JSONObject.enum(key: String, current: T, options: List<T>): T =
        options.firstOrNull { it.name == optString(key) } ?: current

    private class Switch(
        val key: String,
        val get: (UserPreferences) -> Boolean,
        val set: (UserPreferences, Boolean) -> UserPreferences,
    )

    private val switches = listOf(
        Switch("videosTab", { it.showVideosTab }) { p, on -> p.copy(showVideosTab = on) },
        Switch("favoritesTab", { it.showFavoritesTab }) { p, on -> p.copy(showFavoritesTab = on) },
        Switch("searchTab", { it.showSearchTab }) { p, on -> p.copy(showSearchTab = on) },
        Switch("albumsAsGrid", { it.albumsAsGrid }) { p, on -> p.copy(albumsAsGrid = on) },
        Switch("dynamicColor", { it.dynamicColor }) { p, on -> p.copy(dynamicColor = on) },
        Switch("haptics", { it.haptics }) { p, on -> p.copy(haptics = on) },
        Switch("dayHeadings", { it.showDayHeadings }) { p, on -> p.copy(showDayHeadings = on) },
        Switch("roundedThumbnails", { it.roundedThumbnails }) { p, on ->
            p.copy(roundedThumbnails = on)
        },
        Switch("keepScreenOn", { it.keepScreenOn }) { p, on -> p.copy(keepScreenOn = on) },
        Switch("autoplayVideos", { it.autoplayVideos }) { p, on -> p.copy(autoplayVideos = on) },
        Switch("loopVideos", { it.loopVideos }) { p, on -> p.copy(loopVideos = on) },
        Switch("muteVideos", { it.muteVideos }) { p, on -> p.copy(muteVideos = on) },
        Switch("autoPictureInPicture", { it.autoPictureInPicture }) { p, on ->
            p.copy(autoPictureInPicture = on)
        },
        Switch("stripMetadata", { it.stripMetadata }) { p, on -> p.copy(stripMetadata = on) },
        Switch("blockScreenshots", { it.blockScreenshots }) { p, on ->
            p.copy(blockScreenshots = on)
        },
        Switch("blockOverlays", { it.blockOverlays }) { p, on -> p.copy(blockOverlays = on) },
    )

    private const val APP = "com.galerie"
    private const val FORMAT = 1
}
