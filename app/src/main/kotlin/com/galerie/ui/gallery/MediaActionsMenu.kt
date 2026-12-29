package com.galerie.ui.gallery

import android.os.Environment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.R
import com.galerie.data.model.Album
import com.galerie.data.model.MediaItem
import com.galerie.data.model.toAlbums
import com.galerie.ui.components.BarButton

private enum class FileAction { Rename, Copy, Move }

/** File actions that need a name or an album before they start. */
@Composable
fun MediaActionsMenu(
    items: List<MediaItem>,
    viewModel: GalleryViewModel,
    onDone: () -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    var action by remember { mutableStateOf<FileAction?>(null) }
    Box {
        BarButton(Icons.Filled.MoreVert, stringResource(R.string.more)) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            FileAction.entries.filter { it != FileAction.Rename || items.size == 1 }.forEach {
                DropdownMenuItem(
                    text = { Text(stringResource(it.title)) },
                    onClick = {
                        open = false
                        action = it
                    },
                )
            }
        }
    }
    val dismiss = { action = null }
    when (val current = action) {
        null -> Unit
        FileAction.Rename -> items.singleOrNull()?.let { item ->
            NameDialog(R.string.rename, item.displayName.substringBeforeLast('.'), dismiss) { name ->
                dismiss()
                viewModel.rename(item, name)
                onDone()
            }
        }
        FileAction.Copy, FileAction.Move -> AlbumDialog(current.title, viewModel, dismiss) { folder ->
            dismiss()
            if (current == FileAction.Copy) {
                viewModel.copy(items, folder)
            } else {
                viewModel.move(items, folder)
            }
            onDone()
        }
    }
}

private val FileAction.title: Int
    get() = when (this) {
        FileAction.Rename -> R.string.rename
        FileAction.Copy -> R.string.copy_to
        FileAction.Move -> R.string.move_to
    }

@Composable
private fun NameDialog(
    title: Int,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.file_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(title))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun AlbumDialog(
    title: Int,
    viewModel: GalleryViewModel,
    onDismiss: () -> Unit,
    onPick: (folder: String) -> Unit,
) {
    val media by viewModel.media.collectAsStateWithLifecycle()
    val albums = remember(media) { media.orEmpty().toAlbums().filter { it.canReceiveFiles() } }
    var naming by remember { mutableStateOf(false) }
    if (naming) {
        NameDialog(R.string.new_album, "", onDismiss) { name ->
            val folder = name.trim().replace(Regex("""[\\/:*?"<>|]"""), "_")
            onPick("${Environment.DIRECTORY_PICTURES}/$folder/")
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(albums, key = { it.id }) { album ->
                    ListItem(
                        headlineContent = { Text(album.name) },
                        supportingContent = { Text(album.relativePath) },
                        modifier = Modifier.clickable { onPick(album.relativePath) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { naming = true }) { Text(stringResource(R.string.new_album)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Android only lets apps put both photos and videos into these folders. */
private fun Album.canReceiveFiles(): Boolean =
    relativePath.substringBefore('/') in
        setOf(Environment.DIRECTORY_DCIM, Environment.DIRECTORY_PICTURES)
