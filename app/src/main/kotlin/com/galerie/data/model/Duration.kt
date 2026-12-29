package com.galerie.data.model

import java.util.Locale

/** Formats a video length as m:ss, or h:mm:ss from one hour. */
fun formatDuration(durationMs: Long): String {
    val total = durationMs / 1000
    val hours = total / 3600
    val minutes = total % 3600 / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}
