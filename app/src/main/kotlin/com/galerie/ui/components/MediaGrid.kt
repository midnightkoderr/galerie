package com.galerie.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.galerie.R
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.model.MediaItem
import com.galerie.data.model.formatDuration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private sealed interface GridEntry {
    val key: Any

    data class Day(val date: LocalDate) : GridEntry {
        override val key = date.toString()
    }

    data class Media(val item: MediaItem) : GridEntry {
        override val key = item.id
    }
}

/** Expects [this] to be sorted by date, so that every day appears once. */
private fun List<MediaItem>.withDays(): List<GridEntry> {
    val zone = ZoneId.systemDefault()
    var last: LocalDate? = null
    return buildList {
        for (item in this@withDays) {
            val date = Instant.ofEpochMilli(item.dateTaken).atZone(zone).toLocalDate()
            if (date != last) add(GridEntry.Day(date))
            last = date
            add(GridEntry.Media(item))
        }
    }
}

@Composable
fun MediaGrid(
    items: List<MediaItem>,
    columns: Int,
    thumbnails: ThumbnailCache,
    selected: Set<Long>,
    onClick: (MediaItem) -> Unit,
    onLongClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    showDays: Boolean = false,
    label: @Composable (MediaItem) -> String? = { item ->
        if (item.isVideo) formatDuration(item.durationMs) else null
    },
) {
    val entries = remember(items, showDays) {
        if (showDays) items.withDays() else items.map(GridEntry::Media)
    }
    val dayFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG) }
    LazyVerticalGrid(columns = GridCells.Fixed(columns), modifier = modifier.fillMaxSize()) {
        items(
            items = entries,
            key = { it.key },
            span = { GridItemSpan(if (it is GridEntry.Day) maxLineSpan else 1) },
            contentType = { it is GridEntry.Day },
        ) { entry ->
            when (entry) {
                is GridEntry.Day -> Text(
                    entry.date.format(dayFormat),
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleSmall,
                )
                is GridEntry.Media -> MediaCell(
                    item = entry.item,
                    targetSize = ThumbnailCache.sizeForColumns(columns),
                    thumbnails = thumbnails,
                    isSelected = entry.item.id in selected,
                    label = label(entry.item),
                    onClick = { onClick(entry.item) },
                    onLongClick = { onLongClick(entry.item) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun MediaCell(
    item: MediaItem,
    targetSize: Int,
    thumbnails: ThumbnailCache,
    isSelected: Boolean,
    label: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .aspectRatio(1f)
            .padding(1.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics { selected = isSelected },
    ) {
        MediaThumbnail(
            item = item,
            targetSize = targetSize,
            cache = thumbnails,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isSelected) 10.dp else 0.dp)
                .clip(RoundedCornerShape(if (isSelected) 12.dp else 0.dp)),
        )
        if (item.isFavorite) {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = stringResource(R.string.tab_favorites),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp),
                tint = Color.White,
            )
        }
        if (label != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color.Black.copy(alpha = 0.6f),
                contentColor = Color.White,
            ) {
                Text(
                    label,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        if (isSelected) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
