package com.galerie.ui

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.app.ShareCompat
import com.galerie.MainActivity
import com.galerie.R
import com.galerie.data.model.MediaItem

fun Context.share(uris: List<Uri>, mimeType: String) {
    val builder = ShareCompat.IntentBuilder(this).setType(mimeType)
    uris.forEach(builder::addStream)
    startOrExplain(builder.createChooserIntent())
}

fun Context.setAsWallpaper(item: MediaItem) = startOrExplain(
    Intent.createChooser(
        Intent(Intent.ACTION_ATTACH_DATA)
            .setDataAndType(item.uri, item.mimeType)
            .putExtra("mimeType", item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        getString(R.string.set_wallpaper),
    ),
)

fun Context.openWith(item: MediaItem) = startOrExplain(
    Intent.createChooser(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(item.uri, item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        getString(R.string.open_with),
    ).putExtra(
        Intent.EXTRA_EXCLUDE_COMPONENTS,
        arrayOf(ComponentName(this, MainActivity::class.java)),
    ),
)

private fun Context.startOrExplain(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.action_failed, Toast.LENGTH_SHORT).show()
    }
}
