package com.galerie.ui.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.galerie.R
import com.galerie.data.model.MediaItem
import com.galerie.ui.components.BarButton
import com.galerie.ui.components.SelectionTopBar

/** Adds or removes one item of a selection. */
fun Set<Long>.toggle(id: Long): Set<Long> = if (id in this) this - id else this + id

@Composable
fun MediaSelectionBar(
    selected: List<MediaItem>,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    viewModel: GalleryViewModel,
) {
    BackHandler(onBack = onClear)
    val allFavorites = selected.all { it.isFavorite }
    SelectionTopBar(count = selected.size, onClose = onClear) {
        BarButton(Icons.Filled.SelectAll, stringResource(R.string.select_all), onSelectAll)
        BarButton(
            if (allFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            stringResource(if (allFavorites) R.string.remove_favorite else R.string.add_favorite),
        ) {
            viewModel.setFavorite(selected, !allFavorites)
            onClear()
        }
        BarButton(Icons.Filled.Share, stringResource(R.string.share)) {
            viewModel.share(selected)
            onClear()
        }
        BarButton(Icons.Filled.Delete, stringResource(R.string.move_to_trash)) {
            viewModel.setTrashed(selected, true)
            onClear()
        }
        MediaActionsMenu(selected, viewModel, onDone = onClear)
    }
}
