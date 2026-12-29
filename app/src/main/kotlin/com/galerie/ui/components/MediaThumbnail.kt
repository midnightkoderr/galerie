package com.galerie.ui.components

import android.os.CancellationSignal
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.galerie.data.cache.ThumbnailCache
import com.galerie.data.model.MediaItem
import kotlinx.coroutines.launch

@Composable
fun MediaThumbnail(
    item: MediaItem,
    targetSize: Int,
    cache: ThumbnailCache,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val scope = rememberCoroutineScope()
    var bitmap by remember(item.id, item.dateModified, targetSize) {
        mutableStateOf(cache.get(item.id, targetSize))
    }
    DisposableEffect(item.id, item.dateModified, targetSize) {
        val signal = CancellationSignal()
        val job = scope.launch {
            if (bitmap == null) bitmap = cache.load(item, targetSize, signal)
        }
        onDispose {
            signal.cancel()
            job.cancel()
        }
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = item.displayName,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
            )
        }
    }
}
