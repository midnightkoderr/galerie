package com.galerie.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.galerie.data.model.MediaItem
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.PermissionGate
import com.galerie.ui.duplicates.DuplicatesScreen
import com.galerie.ui.gallery.AlbumScreen
import com.galerie.ui.gallery.GalleryScreen
import com.galerie.ui.gallery.GalleryViewModel
import com.galerie.ui.lock.LockScreen
import com.galerie.ui.settings.SettingsScreen
import com.galerie.ui.trash.TrashScreen
import com.galerie.ui.viewer.MediaViewerScreen

@Composable
fun GalerieApp(viewModel: GalleryViewModel, preferences: UserPreferences) {
    SystemRequests(viewModel)
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val showLock = preferences.appLock && isLocked
    // Kept while locked, so that the open screen and a file picker's result are not lost
    var wasOpened by remember { mutableStateOf(false) }
    if (!showLock) wasOpened = true

    if (wasOpened) {
        Box(Modifier.alpha(if (showLock) 0f else 1f)) {
            PermissionGate(onAccessChanged = viewModel::reload) { banner ->
                GalerieNavigation(viewModel, preferences, banner)
            }
            val isWorking by viewModel.isWorking.collectAsStateWithLifecycle()
            if (isWorking) {
                LinearProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                )
            }
        }
    }
    if (showLock) LockScreen(onUnlock = { viewModel.setLocked(false) })
}

/** Shows Android's own confirmation dialogs for changes to files. */
@Composable
private fun SystemRequests(viewModel: GalleryViewModel) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(StartIntentSenderForResult()) { result ->
        viewModel.onRequestResult(approved = result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(viewModel) {
        viewModel.requests.collect { launcher.launch(IntentSenderRequest.Builder(it).build()) }
    }
    LaunchedEffect(viewModel) {
        viewModel.shares.collect { context.share(it.uris, it.mimeType) }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun GalerieNavigation(
    viewModel: GalleryViewModel,
    preferences: UserPreferences,
    banner: @Composable () -> Unit,
) {
    val navigation = rememberNavController()
    val back: () -> Unit = { navigation.popBackStack() }
    val openItem = { source: String, item: MediaItem ->
        navigation.navigate("viewer/$source/${item.id}")
    }
    NavHost(navigation, startDestination = "gallery") {
        composable("gallery") {
            GalleryScreen(
                viewModel = viewModel,
                preferences = preferences,
                banner = banner,
                onOpen = openItem,
                onOpenAlbum = { navigation.navigate("album/$it") },
                onOpenTrash = { navigation.navigate("trash") },
                onOpenDuplicates = { navigation.navigate("duplicates") },
                onOpenSettings = { navigation.navigate("settings") },
            )
        }
        composable(
            "album/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            AlbumScreen(
                albumId = entry.arguments?.getLong("id") ?: 0,
                viewModel = viewModel,
                preferences = preferences,
                onOpen = openItem,
                onBack = back,
            )
        }
        composable(
            "viewer/{source}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            MediaViewerScreen(
                source = entry.arguments?.getString("source").orEmpty(),
                startId = entry.arguments?.getLong("id") ?: 0,
                viewModel = viewModel,
                preferences = preferences,
                onBack = back,
            )
        }
        composable("trash") { TrashScreen(viewModel, preferences, back) }
        composable("duplicates") { DuplicatesScreen(viewModel, back) }
        composable("settings") {
            SettingsScreen(
                preferences = preferences,
                onChange = viewModel::updatePreferences,
                icons = viewModel.appIcons,
                onChooseBackupFolder = viewModel::chooseBackupFolder,
                onBackUp = viewModel::backUp,
                onRestoreSettings = viewModel::restoreSettings,
                onImport = viewModel::import,
                onOpenDuplicates = { navigation.navigate("duplicates") },
                onOpenTrash = { navigation.navigate("trash") },
                onBack = back,
            )
        }
    }
}
