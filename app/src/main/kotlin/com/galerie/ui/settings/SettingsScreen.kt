package com.galerie.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Screenshot
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.galerie.R
import com.galerie.data.local.AppIcons
import com.galerie.data.model.SortOrder
import com.galerie.data.model.ThemeMode
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.BackTopBar
import com.galerie.ui.components.openAppSettings
import com.galerie.ui.gallery.BackupTask
import com.galerie.ui.gallery.title
import com.galerie.ui.lock.authenticate
import com.galerie.ui.lock.canAuthenticate

private const val SOURCE_URL = "https://github.com/midnightkoderr/galerie"

private typealias Change = ((UserPreferences) -> UserPreferences) -> Unit

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onChange: Change,
    icons: AppIcons,
    onChooseBackupFolder: (Uri, BackupTask?) -> Unit,
    onBackUp: (BackupTask) -> Unit,
    onRestoreSettings: (Uri) -> Unit,
    onImport: (List<Uri>) -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTrash: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding),
        ) {
            LookSection(preferences, onChange, icons)
            GridSection(preferences, onChange)
            TabsSection(preferences, onChange)
            ViewerSection(preferences, onChange)
            PrivacySection(preferences, onChange)
            LibrarySection(onImport, onOpenDuplicates, onOpenTrash)
            BackupSection(preferences, onChooseBackupFolder, onBackUp, onRestoreSettings)
            AboutSection()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LookSection(preferences: UserPreferences, onChange: Change, icons: AppIcons) =
    SettingsSection(R.string.settings_look) {
        ChoiceRow(
            icon = if (preferences.themeMode == ThemeMode.Black) {
                Icons.Outlined.DarkMode
            } else {
                Icons.Outlined.LightMode
            },
            title = R.string.settings_theme,
            options = ThemeMode.entries,
            current = preferences.themeMode,
            name = {
                stringResource(
                    if (it == ThemeMode.Black) R.string.theme_black else R.string.theme_light,
                )
            },
            onSelect = { mode -> onChange { it.copy(themeMode = mode) } },
        )
        AppIconPicker(icons)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SwitchRow(
                Icons.Outlined.Palette,
                R.string.dynamic_color,
                preferences.dynamicColor,
                R.string.dynamic_color_text,
            ) { value -> onChange { it.copy(dynamicColor = value) } }
        }
        SwitchRow(
            Icons.Outlined.RoundedCorner,
            R.string.rounded_thumbnails,
            preferences.roundedThumbnails,
        ) { value -> onChange { it.copy(roundedThumbnails = value) } }
        SwitchRow(
            Icons.Outlined.Vibration,
            R.string.haptics,
            preferences.haptics,
            R.string.haptics_text,
        ) { value -> onChange { it.copy(haptics = value) } }
    }

@Composable
private fun GridSection(preferences: UserPreferences, onChange: Change) =
    SettingsSection(R.string.settings_grid) {
        SliderRow(
            Icons.Outlined.GridView,
            R.string.settings_columns,
            preferences.gridColumnCount,
            UserPreferences.COLUMN_RANGE,
        ) { value -> onChange { it.copy(gridColumnCount = value) } }
        ChoiceRow(
            icon = Icons.AutoMirrored.Outlined.Sort,
            title = R.string.sort_order,
            options = SortOrder.entries,
            current = preferences.sortOrder,
            name = { stringResource(it.title) },
            onSelect = { order -> onChange { it.copy(sortOrder = order) } },
        )
        SwitchRow(
            Icons.Outlined.CalendarToday,
            R.string.day_headings,
            preferences.showDayHeadings,
            R.string.day_headings_text,
        ) { value -> onChange { it.copy(showDayHeadings = value) } }
        SwitchRow(
            Icons.AutoMirrored.Outlined.ViewList,
            R.string.albums_as_list,
            !preferences.albumsAsGrid,
        ) { value -> onChange { it.copy(albumsAsGrid = !value) } }
        if (preferences.albumsAsGrid) {
            SliderRow(
                Icons.Outlined.PhotoAlbum,
                R.string.album_columns,
                preferences.albumColumnCount,
                UserPreferences.ALBUM_COLUMN_RANGE,
            ) { value -> onChange { it.copy(albumColumnCount = value) } }
        }
    }

@Composable
private fun TabsSection(preferences: UserPreferences, onChange: Change) =
    SettingsSection(R.string.settings_tabs) {
        SwitchRow(
            Icons.Outlined.VideoLibrary,
            R.string.tab_videos,
            preferences.showVideosTab,
            R.string.tab_text,
        ) { value -> onChange { it.copy(showVideosTab = value) } }
        SwitchRow(
            Icons.Outlined.FavoriteBorder,
            R.string.tab_favorites,
            preferences.showFavoritesTab,
            R.string.tab_text,
        ) { value -> onChange { it.copy(showFavoritesTab = value) } }
        SwitchRow(
            Icons.Outlined.Search,
            R.string.tab_search,
            preferences.showSearchTab,
            R.string.tab_text,
        ) { value -> onChange { it.copy(showSearchTab = value) } }
    }

@Composable
private fun ViewerSection(preferences: UserPreferences, onChange: Change) =
    SettingsSection(R.string.settings_viewer) {
        SwitchRow(
            Icons.Outlined.LightMode,
            R.string.keep_screen_on,
            preferences.keepScreenOn,
            R.string.keep_screen_on_text,
        ) { value -> onChange { it.copy(keepScreenOn = value) } }
        SwitchRow(
            Icons.Outlined.PlayCircle,
            R.string.autoplay_videos,
            preferences.autoplayVideos,
        ) { value -> onChange { it.copy(autoplayVideos = value) } }
        SwitchRow(
            Icons.Outlined.Repeat,
            R.string.loop_videos,
            preferences.loopVideos,
        ) { value -> onChange { it.copy(loopVideos = value) } }
        SwitchRow(
            Icons.AutoMirrored.Outlined.VolumeOff,
            R.string.mute_videos,
            preferences.muteVideos,
        ) { value -> onChange { it.copy(muteVideos = value) } }
        SwitchRow(
            Icons.Outlined.PictureInPictureAlt,
            R.string.auto_pip,
            preferences.autoPictureInPicture,
            R.string.auto_pip_text,
        ) { value -> onChange { it.copy(autoPictureInPicture = value) } }
    }

@Composable
private fun PrivacySection(preferences: UserPreferences, onChange: Change) =
    SettingsSection(R.string.settings_privacy) {
        val context = LocalContext.current
        SwitchRow(
            Icons.Outlined.Lock,
            R.string.app_lock,
            preferences.appLock,
            R.string.app_lock_text,
        ) { value ->
            when {
                !value -> onChange { it.copy(appLock = false) }
                context.canAuthenticate() ->
                    context.authenticate { onChange { it.copy(appLock = true) } }
                else -> Toast.makeText(context, R.string.app_lock_unavailable, Toast.LENGTH_LONG).show()
            }
        }
        if (preferences.appLock) {
            ChoiceRow(
                icon = Icons.Outlined.Timer,
                title = R.string.lock_delay,
                options = UserPreferences.LOCK_DELAYS,
                current = preferences.lockDelaySeconds,
                name = { lockDelayName(it) },
                onSelect = { seconds -> onChange { it.copy(lockDelaySeconds = seconds) } },
            )
        }
        SwitchRow(
            Icons.Outlined.Screenshot,
            R.string.block_screenshots,
            preferences.blockScreenshots,
            R.string.block_screenshots_text,
        ) { value -> onChange { it.copy(blockScreenshots = value) } }
        SwitchRow(
            Icons.Outlined.LocationOff,
            R.string.strip_metadata,
            preferences.stripMetadata,
            R.string.strip_metadata_text,
        ) { value -> onChange { it.copy(stripMetadata = value) } }
        SwitchRow(
            Icons.Outlined.Layers,
            R.string.block_overlays,
            preferences.blockOverlays,
            R.string.block_overlays_text,
        ) { value -> onChange { it.copy(blockOverlays = value) } }
    }

@Composable
private fun lockDelayName(seconds: Int): String = when {
    seconds == 0 -> stringResource(R.string.lock_immediately)
    seconds < 60 -> pluralStringResource(R.plurals.lock_seconds, seconds, seconds)
    else -> pluralStringResource(R.plurals.lock_minutes, seconds / 60, seconds / 60)
}

@Composable
private fun LibrarySection(
    onImport: (List<Uri>) -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTrash: () -> Unit,
) = SettingsSection(R.string.settings_library) {
    val importer = rememberLauncherForActivityResult(OpenMultipleDocuments(), onImport)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaManagementRow()
    ActionRow(
        Icons.Outlined.AddPhotoAlternate,
        R.string.import_files,
        stringResource(R.string.import_text),
    ) { importer.launch(arrayOf("image/*", "video/*")) }
    ActionRow(
        Icons.Outlined.ContentCopy,
        R.string.duplicates,
        stringResource(R.string.find_duplicates_text),
        onOpenDuplicates,
    )
    ActionRow(
        Icons.Outlined.Delete,
        R.string.trash,
        stringResource(R.string.trash_text),
        onOpenTrash,
    )
}

/**
 * Whether Android lets the app trash and change files without asking. Only the system settings
 * can switch this, so the row opens them and shows what was chosen there.
 */
@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun MediaManagementRow() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(MediaStore.canManageMedia(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = MediaStore.canManageMedia(context)
        onPauseOrDispose { }
    }
    SwitchRow(
        Icons.Outlined.DeleteSweep,
        R.string.manage_media,
        allowed,
        R.string.manage_media_text,
    ) {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_MANAGE_MEDIA,
                Uri.fromParts("package", context.packageName, null),
            ),
        )
    }
}

@Composable
private fun BackupSection(
    preferences: UserPreferences,
    onChooseFolder: (Uri, BackupTask?) -> Unit,
    onBackUp: (BackupTask) -> Unit,
    onRestoreSettings: (Uri) -> Unit,
) = SettingsSection(R.string.settings_backup) {
    val folder = preferences.backupFolder?.toUri()
    // What to do once a folder is picked. Null if only the folder is to be changed
    var waiting by rememberSaveable { mutableStateOf<BackupTask?>(null) }
    val folderPicker = rememberLauncherForActivityResult(OpenDocumentTree()) { picked ->
        if (picked != null) onChooseFolder(picked, waiting)
        waiting = null
    }
    val filePicker =
        rememberLauncherForActivityResult(OpenDocument()) { it?.let(onRestoreSettings) }
    val start = { task: BackupTask ->
        if (folder == null) {
            waiting = task
            folderPicker.launch(null)
        } else {
            onBackUp(task)
        }
    }
    ActionRow(
        Icons.Outlined.Folder,
        R.string.backup_folder,
        folder?.folderName() ?: stringResource(R.string.backup_folder_none),
    ) {
        waiting = null
        folderPicker.launch(folder)
    }
    ActionRow(
        Icons.Outlined.PhotoLibrary,
        R.string.back_up,
        stringResource(R.string.back_up_text),
    ) { start(BackupTask.Photos) }
    ActionRow(
        Icons.Outlined.Save,
        R.string.save_settings,
        stringResource(R.string.save_settings_text),
    ) { start(BackupTask.Settings) }
    ActionRow(
        Icons.Outlined.SettingsBackupRestore,
        R.string.restore_settings,
        stringResource(R.string.restore_settings_text),
    ) {
        // Some file managers don't recognise JSON files as such
        filePicker.launch(arrayOf("application/json", "application/octet-stream", "text/*"))
    }
}

/** The path inside the storage, such as Documents/Galerie. */
private fun Uri.folderName(): String {
    val id = DocumentsContract.getTreeDocumentId(this)
    return id.substringAfter(':').ifEmpty { id }
}

@Composable
private fun AboutSection() = SettingsSection(R.string.settings_about) {
    val context = LocalContext.current
    val links = LocalUriHandler.current
    val version = remember { context.versionName() }
    InfoRow(Icons.Outlined.Info, R.string.version, version)
    InfoRow(Icons.Outlined.WifiOff, R.string.offline, stringResource(R.string.offline_text))
    ActionRow(
        Icons.Outlined.PhotoLibrary,
        R.string.photo_access,
        stringResource(R.string.photo_access_text),
    ) { context.openAppSettings() }
    ActionRow(Icons.Outlined.Code, R.string.source_code, SOURCE_URL) {
        try {
            links.openUri(SOURCE_URL)
        } catch (_: IllegalArgumentException) {
            // No browser on the device
            Toast.makeText(context, R.string.action_failed, Toast.LENGTH_SHORT).show()
        }
    }
    InfoRow(Icons.Outlined.Gavel, R.string.license, stringResource(R.string.license_text))
}

private fun Context.versionName(): String =
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
