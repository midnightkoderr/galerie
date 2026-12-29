package com.galerie.ui.viewer

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.R
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.model.MediaItem
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.BarButton
import com.galerie.ui.components.MediaThumbnail
import com.galerie.ui.gallery.GalleryViewModel
import com.galerie.ui.gallery.Loading
import com.galerie.ui.gallery.MediaActionsMenu
import com.galerie.ui.gallery.MediaSource

@Composable
fun MediaViewerScreen(
    source: String,
    startId: Long,
    viewModel: GalleryViewModel,
    preferences: UserPreferences,
    onBack: () -> Unit,
) {
    val media by viewModel.media.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val items = remember(source, media, results) { MediaSource.select(source, media, results) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            items == null -> Loading()
            items.isEmpty() -> LaunchedEffect(Unit) { onBack() }
            else -> Viewer(items, startId, viewModel, preferences, onBack)
        }
    }
}

@Composable
private fun Viewer(
    items: List<MediaItem>,
    startId: Long,
    viewModel: GalleryViewModel,
    preferences: UserPreferences,
    onBack: () -> Unit,
) {
    val pager = rememberPagerState(
        initialPage = items.indexOfFirst { it.id == startId }.coerceAtLeast(0),
    ) { items.size }
    var showBars by rememberSaveable { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    val current = items[pager.currentPage.coerceIn(items.indices)]

    // Videos have their own controls, so the bars stay
    val inPictureInPicture = isInPictureInPicture()
    val barsVisible = (showBars || current.isVideo) && !inPictureInPicture
    SystemBars(visible = barsVisible, keepScreenOn = preferences.keepScreenOn)
    LaunchedEffect(pager.settledPage) { zoomed = false }

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pager,
            userScrollEnabled = !zoomed,
            key = { items[it].id },
        ) { page ->
            val item = items[page]
            val isCurrent = page == pager.settledPage
            when {
                !item.isVideo -> ZoomableImage(
                    uri = item.uri,
                    version = item.dateModified,
                    description = item.displayName,
                    isCurrent = isCurrent,
                    onTap = { showBars = !showBars },
                    onZoomChange = { zoomed = it },
                )
                isCurrent -> VideoPlayer(
                    uri = item.uri,
                    preferences = preferences,
                    modifier = if (inPictureInPicture) {
                        Modifier
                    } else {
                        Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(vertical = 56.dp)
                    },
                )
                else -> MediaThumbnail(
                    item,
                    ThumbnailCache.sizeForColumns(1),
                    viewModel.thumbnails,
                    Modifier.fillMaxSize(),
                    ContentScale.Fit,
                )
            }
        }

        AnimatedVisibility(
            visible = barsVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            ViewerBar(Modifier.statusBarsPadding(), Arrangement.Start) {
                BarButton(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    stringResource(R.string.back),
                    onBack,
                )
                Text(
                    current.displayName,
                    modifier = Modifier.padding(end = 16.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AnimatedVisibility(
            visible = barsVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            ViewerBar(Modifier.navigationBarsPadding(), Arrangement.SpaceEvenly) {
                BarButton(
                    if (current.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    stringResource(
                        if (current.isFavorite) R.string.remove_favorite else R.string.add_favorite,
                    ),
                ) { viewModel.setFavorite(listOf(current), !current.isFavorite) }
                BarButton(Icons.Filled.Share, stringResource(R.string.share)) {
                    viewModel.share(listOf(current))
                }
                if (current.isVideo) PictureInPictureButton()
                BarButton(Icons.Filled.Delete, stringResource(R.string.move_to_trash)) {
                    viewModel.setTrashed(listOf(current), true)
                }
                MediaActionsMenu(listOf(current), viewModel)
            }
        }
    }
}

@Composable
private fun ViewerBar(
    modifier: Modifier,
    arrangement: Arrangement.Horizontal,
    content: @Composable () -> Unit,
) {
    Surface(color = Color.Black.copy(alpha = 0.5f), contentColor = Color.White) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

/** Light icons on black, hidden together with the viewer's bars. */
@Composable
fun SystemBars(visible: Boolean, keepScreenOn: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(controller) {
        val lightStatusBars = controller.isAppearanceLightStatusBars
        val lightNavigationBars = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller.isAppearanceLightStatusBars = lightStatusBars
            controller.isAppearanceLightNavigationBars = lightNavigationBars
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    LaunchedEffect(controller, visible) {
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
