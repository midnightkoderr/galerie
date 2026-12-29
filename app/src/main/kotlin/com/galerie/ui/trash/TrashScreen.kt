package com.galerie.ui.trash

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.R
import com.galerie.data.model.MediaItem
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.BackTopBar
import com.galerie.ui.components.BarButton
import com.galerie.ui.components.EmptyState
import com.galerie.ui.components.MediaGrid
import com.galerie.ui.components.SelectionTopBar
import com.galerie.ui.gallery.GalleryViewModel
import com.galerie.ui.gallery.Loading
import com.galerie.ui.gallery.toggle

/**
 * Android asks for confirmation itself before anything is deleted for good, unless the app
 * may manage media. The screen asks then.
 */
@Composable
fun TrashScreen(
    viewModel: GalleryViewModel,
    preferences: UserPreferences,
    onBack: () -> Unit,
) {
    val items by viewModel.trash.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    val selectedItems = remember(items, selected) { items.orEmpty().filter { it.id in selected } }
    val now = remember(items) { System.currentTimeMillis() }
    val context = LocalContext.current
    // Items waiting for the app's own confirmation
    var doomed by remember { mutableStateOf(emptyList<MediaItem>()) }
    val deleteForever = { chosen: List<MediaItem> ->
        if (context.canManageMedia()) doomed = chosen else viewModel.delete(chosen)
    }

    BackHandler(enabled = selectedItems.isNotEmpty()) { selected = emptySet() }

    Scaffold(
        topBar = {
            if (selectedItems.isNotEmpty()) {
                SelectionTopBar(selectedItems.size, onClose = { selected = emptySet() }) {
                    BarButton(Icons.Filled.SelectAll, stringResource(R.string.select_all)) {
                        selected = items.orEmpty().mapTo(HashSet()) { it.id }
                    }
                    BarButton(Icons.Filled.RestoreFromTrash, stringResource(R.string.restore)) {
                        viewModel.setTrashed(selectedItems, false)
                    }
                    BarButton(Icons.Filled.DeleteForever, stringResource(R.string.delete_forever)) {
                        deleteForever(selectedItems)
                    }
                }
            } else {
                BackTopBar(stringResource(R.string.trash), onBack) {
                    if (!items.isNullOrEmpty()) {
                        TextButton(onClick = { deleteForever(items.orEmpty()) }) {
                            Text(stringResource(R.string.empty_trash))
                        }
                    }
                }
            }
        },
    ) { padding ->
        val current = items
        when {
            current == null -> Loading()
            current.isEmpty() -> EmptyState(
                Icons.Filled.DeleteOutline,
                stringResource(R.string.empty_trash_title),
                stringResource(R.string.empty_trash_text),
                Modifier.padding(padding),
            )
            else -> MediaGrid(
                items = current,
                columns = preferences.gridColumnCount,
                thumbnails = viewModel.thumbnails,
                selected = selected,
                onClick = { selected = selected.toggle(it.id) },
                onLongClick = { selected = selected.toggle(it.id) },
                modifier = Modifier.padding(padding),
                rounded = preferences.roundedThumbnails,
                label = { item ->
                    val days = item.daysLeft(now)
                    pluralStringResource(R.plurals.days_left, days, days)
                },
            )
        }
    }
    if (doomed.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { doomed = emptyList() },
            title = { Text(stringResource(R.string.delete_forever)) },
            text = {
                Text(pluralStringResource(R.plurals.delete_forever_text, doomed.size, doomed.size))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(doomed)
                        doomed = emptyList()
                    },
                ) { Text(stringResource(R.string.delete_forever)) }
            },
            dismissButton = {
                TextButton(onClick = { doomed = emptyList() }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private fun Context.canManageMedia(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && MediaStore.canManageMedia(this)
