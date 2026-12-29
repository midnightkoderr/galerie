package com.galerie.ui.gallery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.R
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.model.Album
import com.galerie.data.model.MediaItem
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.BackTopBar
import com.galerie.ui.components.MediaGrid
import com.galerie.ui.components.MediaThumbnail

@Composable
fun AlbumList(
    albums: List<Album>,
    asGrid: Boolean,
    columns: Int,
    contentPadding: PaddingValues,
    thumbnails: ThumbnailCache,
    onOpen: (Long) -> Unit,
) {
    if (asGrid) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(albums, key = { it.id }) { album ->
                Column(
                    Modifier
                        .animateItem()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpen(album.id) },
                ) {
                    MediaThumbnail(
                        album.cover,
                        ThumbnailCache.sizeForColumns(columns),
                        thumbnails,
                        Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Text(
                        album.name,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AlbumCount(album, Modifier.padding(start = 4.dp, bottom = 4.dp))
                }
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
            items(albums, key = { it.id }) { album ->
                ListItem(
                    headlineContent = {
                        Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = { AlbumCount(album) },
                    leadingContent = {
                        MediaThumbnail(
                            album.cover,
                            ThumbnailCache.sizeForColumns(3),
                            thumbnails,
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    },
                    modifier = Modifier
                        .animateItem()
                        .clickable { onOpen(album.id) },
                )
            }
        }
    }
}

@Composable
private fun AlbumCount(album: Album, modifier: Modifier = Modifier) {
    Text(
        pluralStringResource(R.plurals.item_count, album.count, album.count),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun AlbumScreen(
    albumId: Long,
    viewModel: GalleryViewModel,
    preferences: UserPreferences,
    onOpen: (source: String, item: MediaItem) -> Unit,
    onBack: () -> Unit,
) {
    val media by viewModel.media.collectAsStateWithLifecycle()
    val items = remember(media, albumId) { media?.filter { it.bucketId == albumId } }
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    val selectedItems = remember(items, selected) { items.orEmpty().filter { it.id in selected } }

    // The last item was moved or deleted, so the album no longer exists
    LaunchedEffect(items) { if (items?.isEmpty() == true) onBack() }

    Scaffold(
        topBar = {
            if (selectedItems.isNotEmpty()) {
                MediaSelectionBar(
                    selected = selectedItems,
                    onSelectAll = { selected = items.orEmpty().mapTo(HashSet()) { it.id } },
                    onClear = { selected = emptySet() },
                    viewModel = viewModel,
                )
            } else {
                BackTopBar(items?.firstOrNull()?.bucketName.orEmpty(), onBack) {
                    SortMenu(viewModel, preferences)
                    ColumnsButton(viewModel, preferences)
                }
            }
        },
    ) { padding ->
        if (items == null) {
            Loading()
        } else {
            MediaGrid(
                items = items,
                columns = preferences.gridColumnCount,
                thumbnails = viewModel.thumbnails,
                selected = selected,
                onClick = { item ->
                    if (selectedItems.isEmpty()) {
                        onOpen(MediaSource.album(albumId), item)
                    } else {
                        selected = selected.toggle(item.id)
                    }
                },
                onLongClick = { selected = selected.toggle(it.id) },
                modifier = Modifier.padding(padding),
                showDays = preferences.showDayHeadings && preferences.sortOrder.isByDate,
                rounded = preferences.roundedThumbnails,
            )
        }
    }
}
