package com.galerie.ui.settings

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.galerie.R
import com.galerie.data.model.ThemeMode
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.BackTopBar
import com.galerie.ui.lock.authenticate
import com.galerie.ui.lock.canAuthenticate
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onChange: ((UserPreferences) -> UserPreferences) -> Unit,
    onBackup: (Uri) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val folderPicker = rememberLauncherForActivityResult(OpenDocumentTree()) { it?.let(onBackup) }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings), onBack) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding),
        ) {
            SectionTitle(R.string.settings_grid)
            val range = UserPreferences.COLUMN_RANGE
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_columns)) },
                supportingContent = {
                    Slider(
                        value = preferences.gridColumnCount.toFloat(),
                        onValueChange = { value ->
                            onChange { it.copy(gridColumnCount = value.roundToInt()) }
                        },
                        valueRange = range.first.toFloat()..range.last.toFloat(),
                        steps = range.last - range.first - 1,
                    )
                },
                trailingContent = { Text(preferences.gridColumnCount.toString()) },
            )

            SectionTitle(R.string.settings_tabs)
            SwitchRow(R.string.tab_videos, preferences.showVideosTab) { value ->
                onChange { it.copy(showVideosTab = value) }
            }
            SwitchRow(R.string.tab_favorites, preferences.showFavoritesTab) { value ->
                onChange { it.copy(showFavoritesTab = value) }
            }
            SwitchRow(R.string.tab_search, preferences.showSearchTab) { value ->
                onChange { it.copy(showSearchTab = value) }
            }

            SectionTitle(R.string.settings_look)
            ThemeMode.entries.forEach { mode ->
                val isSelected = mode == preferences.themeMode
                ListItem(
                    headlineContent = { Text(stringResource(mode.title)) },
                    leadingContent = { RadioButton(selected = isSelected, onClick = null) },
                    modifier = Modifier.selectable(isSelected, role = Role.RadioButton) {
                        onChange { it.copy(themeMode = mode) }
                    },
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow(R.string.dynamic_color, preferences.dynamicColor) { value ->
                    onChange { it.copy(dynamicColor = value) }
                }
            }
            SwitchRow(R.string.haptics, preferences.haptics) { value ->
                onChange { it.copy(haptics = value) }
            }

            SectionTitle(R.string.settings_video)
            SwitchRow(R.string.auto_pip, preferences.autoPictureInPicture) { value ->
                onChange { it.copy(autoPictureInPicture = value) }
            }

            SectionTitle(R.string.settings_privacy)
            SwitchRow(R.string.app_lock, preferences.appLock, R.string.app_lock_text) { value ->
                when {
                    !value -> onChange { it.copy(appLock = false) }
                    context.canAuthenticate() ->
                        context.authenticate { onChange { it.copy(appLock = true) } }
                    else -> Toast.makeText(
                        context,
                        R.string.app_lock_unavailable,
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
            SwitchRow(R.string.block_screenshots, preferences.blockScreenshots) { value ->
                onChange { it.copy(blockScreenshots = value) }
            }
            SwitchRow(
                R.string.strip_metadata,
                preferences.stripMetadata,
                R.string.strip_metadata_text,
            ) { value -> onChange { it.copy(stripMetadata = value) } }

            SectionTitle(R.string.settings_backup)
            ListItem(
                headlineContent = { Text(stringResource(R.string.back_up)) },
                supportingContent = { Text(stringResource(R.string.back_up_text)) },
                modifier = Modifier.clickable { folderPicker.launch(null) },
            )
        }
    }
}

private val ThemeMode.title: Int
    get() = when (this) {
        ThemeMode.Black -> R.string.theme_black
        ThemeMode.Light -> R.string.theme_light
    }

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SwitchRow(
    title: Int,
    checked: Boolean,
    text: Int? = null,
    onChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = text?.let { { Text(stringResource(it)) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
    )
}
