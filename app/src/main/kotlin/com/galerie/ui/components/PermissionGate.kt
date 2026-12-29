package com.galerie.ui.components

import android.Manifest.permission.READ_EXTERNAL_STORAGE
import android.Manifest.permission.READ_MEDIA_IMAGES
import android.Manifest.permission.READ_MEDIA_VIDEO
import android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.galerie.R

private enum class MediaAccess { Full, Partial, None }

private val requiredPermissions: Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
        arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO, READ_MEDIA_VISUAL_USER_SELECTED)
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        arrayOf(READ_MEDIA_IMAGES, READ_MEDIA_VIDEO)
    else -> arrayOf(READ_EXTERNAL_STORAGE)
}

private fun Context.mediaAccess(): MediaAccess {
    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    val full = requiredPermissions.filter { it != READ_MEDIA_VISUAL_USER_SELECTED }
    return when {
        full.all(::granted) -> MediaAccess.Full
        requiredPermissions.any(::granted) -> MediaAccess.Partial
        else -> MediaAccess.None
    }
}

/**
 * Shows [content] once the app may read media. With access to selected items only, content
 * gets a banner to change the selection; otherwise its banner is empty.
 */
@Composable
fun PermissionGate(
    onAccessChanged: () -> Unit,
    content: @Composable (banner: @Composable () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(context.mediaAccess()) }
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        access = context.mediaAccess()
        // The selection can change while the permission itself stays the same
        onAccessChanged()
    }
    LifecycleResumeEffect(Unit) {
        val current = context.mediaAccess()
        if (current != access) {
            access = current
            onAccessChanged()
        }
        onPauseOrDispose { }
    }

    when (access) {
        MediaAccess.Full -> content {}
        MediaAccess.Partial -> content {
            PartialAccessBanner(onManage = { launcher.launch(requiredPermissions) })
        }
        MediaAccess.None -> Scaffold { padding ->
            EmptyState(
                icon = Icons.Filled.PhotoLibrary,
                title = stringResource(R.string.permission_title),
                text = stringResource(R.string.permission_text),
                modifier = Modifier.padding(padding),
            ) {
                Button(onClick = { launcher.launch(requiredPermissions) }) {
                    Text(stringResource(R.string.permission_allow))
                }
                // Android stops showing the permission dialog after it was denied twice
                TextButton(onClick = { context.openAppSettings() }) {
                    Text(stringResource(R.string.permission_settings))
                }
            }
        }
    }
}

@Composable
private fun PartialAccessBanner(onManage: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.partial_access),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onManage) { Text(stringResource(R.string.manage_access)) }
        }
    }
}

private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
}
