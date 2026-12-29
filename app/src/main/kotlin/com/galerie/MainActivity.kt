package com.galerie

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.galerie.data.model.UserPreferences
import com.galerie.ui.GalerieApp
import com.galerie.ui.gallery.GalleryViewModel
import com.galerie.ui.theme.GalerieTheme
import com.galerie.ui.viewer.ExternalViewerScreen

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<GalleryViewModel> { GalleryViewModel.Factory }
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            // Nothing is shown until the settings are known, which takes a moment on start
            preferences?.let { Content(it) }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.deleteOldShareCopies()
        val delayMillis = (viewModel.preferences.value?.lockDelaySeconds ?: 0) * 1000L
        if (stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt > delayMillis) {
            viewModel.setLocked(true)
        }
    }

    override fun onStop() {
        super.onStop()
        stoppedAt = SystemClock.elapsedRealtime()
    }

    @Composable
    private fun Content(preferences: UserPreferences) {
        // The app lock also hides the preview in the list of recent apps
        val isSecure = preferences.blockScreenshots || preferences.appLock
        SideEffect {
            // Ignores taps while another app draws over this one, against tapjacking
            window.decorView.filterTouchesWhenObscured = preferences.blockOverlays
            window.setFlags(
                if (isSecure) WindowManager.LayoutParams.FLAG_SECURE else 0,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        }
        val haptics = if (preferences.haptics) LocalHapticFeedback.current else NoHaptics
        GalerieTheme(preferences.themeMode, preferences.dynamicColor) {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                val file = intent.data.takeIf { intent.action == Intent.ACTION_VIEW }
                if (file == null) {
                    GalerieApp(viewModel, preferences)
                } else {
                    val type = intent.type ?: contentResolver.getType(file)
                    ExternalViewerScreen(
                        uri = file,
                        isVideo = type.orEmpty().startsWith("video/"),
                        preferences = preferences,
                    )
                }
            }
        }
    }

    private object NoHaptics : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
    }
}
