package com.galerie.ui.gallery

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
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
    const val PHOTOS = "photos"
    const val VIDEOS = "videos"
    const val FAVORITES = "favorites"
    fun album(id: Long) = "album:$id"

    fun select(source: String, media: List<MediaItem>?, results: List<MediaItem>?) = when (source) {
        RESULTS -> results
        PHOTOS -> results?.filteredBy(MediaFilter.Photos)
        VIDEOS -> media?.filteredBy(MediaFilter.Videos)
        FAVORITES -> media?.filteredBy(MediaFilter.Favorites)
        else -> media?.filter { album(it.bucketId) == source }
    }
}

val HomeTab.title: Int
    get() = when (this) {
        HomeTab.Photos -> R.string.tab_photos
        HomeTab.Videos -> R.string.tab_videos
        HomeTab.Albums -> R.string.tab_albums
        HomeTab.Favorites -> R.string.tab_favorites
        HomeTab.Search -> R.string.tab_search
    }

private val MediaFilter.title: Int
    get() = when (this) {
        MediaFilter.All -> R.string.filter_all
        MediaFilter.Favorites -> R.string.tab_favorites
        MediaFilter.Photos -> R.string.tab_photos
        MediaFilter.Videos -> R.string.tab_videos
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
    // Search inside the Photos tab, for when the Search tab is hidden
    var searchOpen by rememberSaveable(tab) { mutableStateOf(false) }
    var selected by remember(tab) { mutableStateOf(emptySet<Long>()) }
    val importer = rememberLauncherForActivityResult(OpenMultipleDocuments(), viewModel::import)

    val source = when (tab) {
        // Searching from here finds videos too, as on the Search tab
        HomeTab.Photos -> if (query.isBlank()) MediaSource.PHOTOS else MediaSource.RESULTS
        HomeTab.Videos -> MediaSource.VIDEOS
        HomeTab.Favorites -> MediaSource.FAVORITES
        else -> MediaSource.RESULTS
    }
    val items = remember(source, media, results) { MediaSource.select(source, media, results) }
    val selectedItems = remember(items, selected) { items.orEmpty().filter { it.id in selected } }
    val closeSearch = {
        searchOpen = false
        viewModel.setQuery("")
    }

    BackHandler(enabled = searchOpen, onBack = closeSearch)

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                when {
                    selectedItems.isNotEmpty() -> MediaSelectionBar(
                        selected = selectedItems,
                        onSelectAll = { selected = items.orEmpty().mapTo(HashSet()) { it.id } },
                        onClear = { selected = emptySet() },
                        viewModel = viewModel,
                    )
                    tab == HomeTab.Search -> SearchPill(query, viewModel::setQuery, onClose = null)
                    searchOpen -> SearchPill(query, viewModel::setQuery, closeSearch)
                    else -> TopAppBar(
                        title = { Text(stringResource(tab.title)) },
                        actions = {
                            if (tab == HomeTab.Albums) {
                                AlbumViewButton(viewModel, preferences)
                                OverflowMenu(
                                    R.string.import_files to {
                                        importer.launch(arrayOf("image/*", "video/*"))
                                    },
                                    R.string.duplicates to onOpenDuplicates,
                                    R.string.trash to onOpenTrash,
                                    R.string.settings to onOpenSettings,
                                )
                            } else {
                                if (tab == HomeTab.Photos && !preferences.showSearchTab) {
                                    BarButton(
                                        Icons.Filled.Search,
                                        stringResource(R.string.tab_search),
                                    ) { searchOpen = true }
                                }
                                SortMenu(viewModel, preferences)
                                if (tab == HomeTab.Photos) FilterMenu(filter, viewModel::setFilter)
                                ColumnsButton(viewModel, preferences)
                                BarButton(
                                    Icons.Outlined.Settings,
                                    stringResource(R.string.settings),
                                    onOpenSettings,
                                )
                            }
                        },
                    )
                }
            },
        ) { padding ->
            // Lists scroll behind the floating tabs and end above them
            val listPadding = PaddingValues(
                bottom = padding.calculateBottomPadding() + FLOATING_TABS_SPACE,
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding()),
            ) {
                banner()
                if (tab == HomeTab.Search && query.isNotBlank()) {
                    FilterChips(filter, viewModel::setFilter)
                }
                when {
                    // Nothing to see until something is typed
                    tab == HomeTab.Search && query.isBlank() -> Unit
                    items == null || media == null -> Loading()
                    media.isNullOrEmpty() -> EmptyState(
                        Icons.Filled.PhotoLibrary,
                        stringResource(R.string.empty_media_title),
                        stringResource(R.string.empty_media_text),
                    )
                    tab == HomeTab.Albums -> {
                        val albums = remember(media) { media.orEmpty().toAlbums() }
                        AlbumList(
                            albums = albums,
                            asGrid = preferences.albumsAsGrid,
                            columns = preferences.albumColumnCount,
                            contentPadding = if (preferences.albumsAsGrid) {
                                PaddingValues(
                                    start = 12.dp,
                                    top = 12.dp,
                                    end = 12.dp,
                                    bottom = listPadding.calculateBottomPadding(),
                                )
                            } else {
                                listPadding
                            },
                            thumbnails = viewModel.thumbnails,
                            onOpen = onOpenAlbum,
                        )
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
                        showDays = preferences.showDayHeadings && preferences.sortOrder.isByDate,
                        rounded = preferences.roundedThumbnails,
                        contentPadding = listPadding,
                    )
                }
            }
        }
        if (selectedItems.isEmpty()) {
            FloatingTabs(
                tabs = preferences.visibleTabs,
                current = tab,
                onSelect = viewModel::selectTab,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

val SortOrder.isByDate: Boolean
    get() = this == SortOrder.Newest || this == SortOrder.Oldest

@Composable
fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** A top bar button with a menu to pick one of [options]. */
@Composable
private fun <T> ChoiceMenu(
    icon: ImageVector,
    description: Int,
    options: List<T>,
    current: T,
    title: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        BarButton(icon, stringResource(description)) { open = true }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = MaterialTheme.shapes.large,
        ) {
            options.forEach { option ->
                val isCurrent = option == current
                DropdownMenuItem(
                    text = {
                        Text(
                            title(option),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                    modifier = Modifier.semantics { selected = isCurrent },
                )
            }
        }
    }
}

@Composable
fun SortMenu(viewModel: GalleryViewModel, preferences: UserPreferences) = ChoiceMenu(
    icon = Icons.AutoMirrored.Filled.Sort,
    description = R.string.sort,
    options = SortOrder.entries,
    current = preferences.sortOrder,
    title = { stringResource(it.title) },
    onSelect = { order -> viewModel.updatePreferences { it.copy(sortOrder = order) } },
)

/** Each tap adds a column. After the last one it starts again at one. */
@Composable
fun ColumnsButton(viewModel: GalleryViewModel, preferences: UserPreferences) {
    val count = preferences.gridColumnCount
    ViewButton(pluralStringResource(R.plurals.column_count, count, count)) {
        viewModel.updatePreferences {
            it.copy(gridColumnCount = it.gridColumnCount % UserPreferences.COLUMN_RANGE.last + 1)
        }
    }
}

/** Each tap goes one step further: list, then two to four columns. */
@Composable
private fun AlbumViewButton(viewModel: GalleryViewModel, preferences: UserPreferences) {
    val count = preferences.albumColumnCount
    val current = if (preferences.albumsAsGrid) {
        pluralStringResource(R.plurals.column_count, count, count)
    } else {
        stringResource(R.string.view_list)
    }
    ViewButton(current) {
        viewModel.updatePreferences {
            val range = UserPreferences.ALBUM_COLUMN_RANGE
            when {
                !it.albumsAsGrid -> it.copy(albumsAsGrid = true, albumColumnCount = range.first)
                it.albumColumnCount < range.last -> it.copy(albumColumnCount = it.albumColumnCount + 1)
                else -> it.copy(albumsAsGrid = false)
            }
        }
    }
}

/** [current] is read out by screen readers, as the symbol doesn't show it. */
@Composable
private fun ViewButton(current: String, onClick: () -> Unit) = BarButton(
    Icons.Outlined.GridView,
    stringResource(R.string.change_view, current),
    onClick,
)

@Composable
private fun FilterMenu(current: MediaFilter, onSelect: (MediaFilter) -> Unit) = ChoiceMenu(
    icon = Icons.Filled.FilterList,
    description = R.string.filter,
    options = listOf(MediaFilter.All, MediaFilter.Favorites),
    current = current,
    title = { stringResource(it.title) },
    onSelect = onSelect,
)

val SortOrder.title: Int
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

/** [onClose] adds a back button in place of the search symbol. */
@Composable
private fun SearchPill(query: String, onChange: (String) -> Unit, onClose: (() -> Unit)?) {
    TextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.search_hint), maxLines = 1) },
        leadingIcon = {
            if (onClose == null) {
                Icon(Icons.Filled.Search, contentDescription = null)
            } else {
                BarButton(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    stringResource(R.string.back),
                    onClose,
                )
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                BarButton(Icons.Filled.Close, stringResource(R.string.clear)) { onChange("") }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun FilterChips(current: MediaFilter, onSelect: (MediaFilter) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == current,
                onClick = { onSelect(filter) },
                label = { Text(stringResource(filter.title)) },
            )
        }
    }
}
