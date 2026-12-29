package com.galerie.ui.viewer

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import com.galerie.R
import com.galerie.ui.components.BarButton

private val Activity.supportsPictureInPicture: Boolean
    get() = packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

private fun Activity.enterPictureInPicture() {
    if (!supportsPictureInPicture) return
    try {
        enterPictureInPictureMode(
            PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build(),
        )
    } catch (_: IllegalStateException) {
        // Not allowed right now, for example in a locked task. The video keeps playing here.
    }
}

@Composable
fun isInPictureInPicture(): Boolean {
    val activity = LocalActivity.current as? ComponentActivity ?: return false
    var active by remember(activity) { mutableStateOf(activity.isInPictureInPictureMode) }
    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> {
            active = it.isInPictureInPictureMode
        }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
    }
    return active
}

@Composable
fun PictureInPictureButton() {
    val activity = LocalActivity.current ?: return
    if (activity.supportsPictureInPicture) {
        BarButton(
            Icons.Filled.PictureInPictureAlt,
            stringResource(R.string.picture_in_picture),
        ) { activity.enterPictureInPicture() }
    }
}

/** Continues the video in a small window when the user goes to another app. */
@Composable
fun AutoPictureInPicture() {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    if (!activity.supportsPictureInPicture) return
    DisposableEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            fun setEnabled(enabled: Boolean) = activity.setPictureInPictureParams(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .setAutoEnterEnabled(enabled)
                    .build(),
            )
            setEnabled(true)
            onDispose { setEnabled(false) }
        } else {
            val listener = Runnable { activity.enterPictureInPicture() }
            activity.addOnUserLeaveHintListener(listener)
            onDispose { activity.removeOnUserLeaveHintListener(listener) }
        }
    }
}
