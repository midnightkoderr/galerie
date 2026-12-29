package com.galerie.ui.duplicates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.R
import com.galerie.data.cache.ThumbnailCache
import com.galerie.ui.components.BackTopBar
import com.galerie.ui.components.EmptyState
import com.galerie.ui.components.MediaThumbnail
import com.galerie.ui.gallery.GalleryViewModel
import com.galerie.ui.gallery.Loading

@Composable
fun DuplicatesScreen(viewModel: GalleryViewModel, onBack: () -> Unit) {
    LaunchedEffect(Unit) { viewModel.findDuplicates() }
    val groups by viewModel.duplicates.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.duplicates), onBack) {
                if (!groups.isNullOrEmpty()) {
                    TextButton(
                        onClick = {
                            viewModel.setTrashed(groups.orEmpty().flatMap { it.drop(1) }, true)
                        },
                    ) { Text(stringResource(R.string.trash_copies)) }
                }
            }
        },
    ) { padding ->
        val current = groups
        when {
            current == null -> Loading()
            current.isEmpty() -> EmptyState(
                Icons.Filled.DoneAll,
                stringResource(R.string.no_duplicates_title),
                stringResource(R.string.no_duplicates_text),
                Modifier.padding(padding),
            )
            else -> LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text(stringResource(R.string.duplicates_text)) }
                items(current, key = { it.first().id }) { group ->
                    Text(
                        pluralStringResource(R.plurals.item_count, group.size, group.size),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(group, key = { it.id }) { item ->
                            MediaThumbnail(
                                item,
                                ThumbnailCache.sizeForColumns(3),
                                viewModel.thumbnails,
                                Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}
