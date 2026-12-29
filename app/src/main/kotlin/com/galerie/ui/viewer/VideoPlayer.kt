package com.galerie.ui.viewer

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/** Plays while it is on screen. Leaving the page releases the player. */
@Composable
fun VideoPlayer(uri: Uri, modifier: Modifier = Modifier, autoPictureInPicture: Boolean = false) {
    if (autoPictureInPicture) AutoPictureInPicture()
    val showControls = !isInPictureInPicture()
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    LifecycleStartEffect(player) {
        onStopOrDispose { player.pause() }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { PlayerView(it) },
        modifier = modifier.fillMaxSize(),
        update = {
            it.player = player
            it.useController = showControls
        },
        onRelease = { it.player = null },
    )
}
