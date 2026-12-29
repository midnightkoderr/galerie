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
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.galerie.data.model.UserPreferences

/** Stops when it leaves the screen. Leaving the page releases the player. */
@Composable
fun VideoPlayer(uri: Uri, preferences: UserPreferences, modifier: Modifier = Modifier) {
    if (preferences.autoPictureInPicture) AutoPictureInPicture()
    val showControls = !isInPictureInPicture()
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = preferences.autoplayVideos
            repeatMode = if (preferences.loopVideos) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            volume = if (preferences.muteVideos) 0f else 1f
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
