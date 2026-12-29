package com.galerie.ui.viewer

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** A single file opened from another app, which needs no access to the rest of the media. */
@Composable
fun ExternalViewerScreen(uri: Uri, isVideo: Boolean, autoPictureInPicture: Boolean) {
    var showBars by remember { mutableStateOf(true) }
    val inPictureInPicture = isInPictureInPicture()
    SystemBars(visible = showBars && !inPictureInPicture)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (isVideo) {
            VideoPlayer(
                uri,
                if (inPictureInPicture) {
                    Modifier
                } else {
                    Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                },
                autoPictureInPicture = autoPictureInPicture,
            )
        } else {
            ZoomableImage(
                uri = uri,
                version = 0,
                description = null,
                isCurrent = true,
                onTap = { showBars = !showBars },
                onZoomChange = {},
            )
        }
    }
}
