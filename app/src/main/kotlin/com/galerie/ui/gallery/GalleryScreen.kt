package com.galerie.ui.gallery

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.R
import com.galerie.data.model.HomeTab
import com.galerie.data.model.MediaFilter
import com.galerie.data.model.MediaItem
import com.galerie.data.model.SortOrder
import com.galerie.data.model.UserPreferences
import com.galerie.data.model.filteredBy
import com.galerie.data.model.toAlbums
import com.galerie.ui.components.BarButton
import com.galerie.ui.components.EmptyState
import com.galerie.ui.components.MediaGrid

/** Which list the viewer pages through. Used as part of its route. */
object MediaSource {
    const val RESULTS = "results"
    const val VIDEOS = "videos"
    const val FAVORITES = "favorites"
    fun album(id: Long) = "album:$id"

    fun select(source: String, media: List<MediaItem>?, results: List<MediaItem>?) = when (source) {
        RESULTS -> results
        VIDEOS -> media?.filteredBy(MediaFilter.Videos)
        FAVORITES -> media?.filteredBy(MediaFilter.Favorites)
        else -> media?.filter { album(it.bucketId) == source }
    }
}

private val HomeTab.icon: ImageVector
    get() = when (this) {
        HomeTab.Photos -> Icons.Filled.Photo
        HomeTab.Videos -> Icons.Filled.VideoLibrary
        HomeTab.Albums -> Icons.Filled.PhotoAlbum
        HomeTab.Favorites -> Icons.Filled.Favorite
        HomeTab.Search -> Icons.Filled.Search
    }

val HomeTab.title: Int
    get() = when (this) {
        HomeTab.Photos -> R.string.tab_photos
        HomeTab.Videos -> R.string.tab_videos
        HomeTab.Albums -> R.string.tab_albums
        HomeTab.Favorites -> R.string.tab_favorites
        HomeTab.Search -> R.string.tab_search
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    preferences: UserPreferences,
    banner: @Composable () -> Unit,
    onOpen: (source: String, item: MediaItem) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val media by viewModel.media.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val tab = preferences.currentTab
    var searchOpen by rememberSaveable(tab) { mutableStateOf(tab == HomeTab.Search) }
    var selected by remember(tab) { mutableStateOf(emptySet<Long>()) }

    val importer = rememberLauncherForActivityResult(OpenMultipleDocuments(), viewModel::import)

    val source = when (tab) {
        HomeTab.Videos -> MediaSource.VIDEOS
        HomeTab.Favorites -> MediaSource.FAVORITES
        else -> MediaSource.RESULTS
    }
    val items = remember(source, media, results) { MediaSource.select(source, media, results) }
    val selectedItems = remember(items, selected) { items.orEmpty().filter { it.id in selected } }

    BackHandler(enabled = searchOpen && tab == HomeTab.Photos) {
        searchOpen = false
        viewModel.setQuery("")
    }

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
                TopAppBar(
                    title = {
                        if (searchOpen) {
                            SearchField(query, viewModel::setQuery)
                        } else {
                            Text(stringResource(tab.title))
                        }
                    },
                    actions = {
                        if (tab == HomeTab.Photos) {
                            BarButton(
                                if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                                stringResource(if (searchOpen) R.string.close else R.string.tab_search),
                            ) {
                                searchOpen = !searchOpen
                                viewModel.setQuery("")
                            }
                        }
                        if (tab == HomeTab.Albums) {
                            BarButton(
                                if (preferences.albumsAsGrid) {
                                    Icons.AutoMirrored.Filled.ViewList
                                } else {
                                    Icons.Filled.GridView
                                },
                                stringResource(
                                    if (preferences.albumsAsGrid) {
                                        R.string.show_as_list
                                    } else {
                                        R.string.show_as_grid
                                    },
                                ),
                            ) {
                                viewModel.updatePreferences { it.copy(albumsAsGrid = !it.albumsAsGrid) }
                            }
                        } else if (!searchOpen) {
                            GridActions(viewModel, preferences)
                        }
                        OverflowMenu(
                            R.string.import_files to { importer.launch(arrayOf("image/*", "video/*")) },
                            R.string.duplicates to onOpenDuplicates,
                            R.string.trash to onOpenTrash,
                            R.string.settings to onOpenSettings,
                        )
                    },
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                preferences.visibleTabs.forEach { entry ->
                    NavigationBarItem(
                        selected = entry == tab,
                        onClick = { if (entry != tab) viewModel.selectTab(entry) },
                        icon = { Icon(entry.icon, contentDescription = null) },
                        label = { Text(stringResource(entry.title)) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            banner()
            if (tab == HomeTab.Photos || tab == HomeTab.Search) {
                FilterRow(filter, viewModel::setFilter)
            }
            when {
                items == null || media == null -> Loading()
                media.isNullOrEmpty() -> EmptyState(
                    Icons.Filled.PhotoLibrary,
                    stringResource(R.string.empty_media_title),
                    stringResource(R.string.empty_media_text),
                )
                tab == HomeTab.Albums -> {
                    val albums = remember(media) { media.orEmpty().toAlbums() }
                    AlbumList(albums, preferences.albumsAsGrid, viewModel.thumbnails, onOpenAlbum)
                }
                items.isEmpty() && tab == HomeTab.Favorites -> EmptyState(
                    Icons.Filled.Favorite,
                    stringResource(R.string.empty_favorites_title),
                    stringResource(R.string.empty_favorites_text),
                )
                items.isEmpty() -> EmptyState(
                    Icons.Filled.SearchOff,
                    stringResource(R.string.empty_results_title),
                    stringResource(R.string.empty_results_text),
                )
                else -> MediaGrid(
                    items = items,
                    columns = preferences.gridColumnCount,
                    thumbnails = viewModel.thumbnails,
                    selected = selected,
                    onClick = { item ->
                        if (selectedItems.isEmpty()) {
                            onOpen(source, item)
                        } else {
                            selected = selected.toggle(item.id)
                        }
                    },
                    onLongClick = { selected = selected.toggle(it.id) },
                    showDays = preferences.sortOrder.isByDate,
                )
            }
        }
    }
}

val SortOrder.isByDate: Boolean
    get() = this == SortOrder.Newest || this == SortOrder.Oldest

@Composable
fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** Column count and sort order, shared by every screen with a media grid. */
@Composable
fun GridActions(viewModel: GalleryViewModel, preferences: UserPreferences) {
    val description = stringResource(R.string.columns_description)
    TextButton(
        onClick = {
            viewModel.updatePreferences {
                it.copy(gridColumnCount = it.gridColumnCount % UserPreferences.COLUMN_RANGE.last + 1)
            }
        },
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(stringResource(R.string.columns_button, preferences.gridColumnCount))
    }
    var open by remember { mutableStateOf(false) }
    Box {
        BarButton(Icons.AutoMirrored.Filled.Sort, stringResource(R.string.sort)) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = { Text(stringResource(order.title)) },
                    leadingIcon = {
                        RadioButton(selected = order == preferences.sortOrder, onClick = null)
                    },
                    onClick = {
                        open = false
                        viewModel.updatePreferences { it.copy(sortOrder = order) }
                    },
                )
            }
        }
    }
}

private val SortOrder.title: Int
    get() = when (this) {
        SortOrder.Newest -> R.string.sort_newest
        SortOrder.Oldest -> R.string.sort_oldest
        SortOrder.Modified -> R.string.sort_modified
        SortOrder.Size -> R.string.sort_size
        SortOrder.Name -> R.string.sort_name
    }

@Composable
private fun OverflowMenu(vararg entries: Pair<Int, () -> Unit>) {
    var open by remember { mutableStateOf(false) }
    Box {
        BarButton(Icons.Filled.MoreVert, stringResource(R.string.more)) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            entries.forEach { (title, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(title)) },
                    onClick = {
                        open = false
                        action()
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1) },
        singleLine = true,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
        ),
    )
}

@Composable
private fun FilterRow(selected: MediaFilter, onSelect: (MediaFilter) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = {
                    Text(
                        stringResource(
                            when (filter) {
                                MediaFilter.All -> R.string.filter_all
                                MediaFilter.Favorites -> R.string.tab_favorites
                                MediaFilter.Photos -> R.string.tab_photos
                                MediaFilter.Videos -> R.string.tab_videos
                            },
                        ),
                    )
                },
            )
        }
    }
}
