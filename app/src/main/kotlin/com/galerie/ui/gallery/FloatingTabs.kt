package com.galerie.ui.gallery

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.galerie.data.model.HomeTab

/** How much room lists leave at their end so that nothing stays hidden behind the tabs. */
val FLOATING_TABS_SPACE = 96.dp

/** The main tabs as a pill that floats above the content, with symbols only. */
@Composable
fun FloatingTabs(
    tabs: List<HomeTab>,
    current: HomeTab,
    onSelect: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier
                .padding(5.dp)
                .selectableGroup(),
        ) {
            tabs.forEach { tab ->
                val isCurrent = tab == current
                val background by animateColorAsState(
                    if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    label = "tab",
                )
                Box(
                    Modifier
                        .size(width = 62.dp, height = 52.dp)
                        .clip(CircleShape)
                        .background(background)
                        .selectable(isCurrent, role = Role.Tab) { if (!isCurrent) onSelect(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tab.icon(isCurrent),
                        contentDescription = stringResource(tab.title),
                        tint = if (isCurrent) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

private fun HomeTab.icon(filled: Boolean): ImageVector = when (this) {
    HomeTab.Photos -> if (filled) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
    HomeTab.Videos -> if (filled) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary
    HomeTab.Albums -> if (filled) Icons.Filled.GridView else Icons.Outlined.GridView
    HomeTab.Favorites -> if (filled) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    HomeTab.Search -> Icons.Filled.Search
}
