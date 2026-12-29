package com.galerie.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.galerie.R
import com.galerie.data.model.UserPreferences
import com.galerie.ui.components.BackTopBar
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onChange: ((UserPreferences) -> UserPreferences) -> Unit,
    onBack: () -> Unit,
) {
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
        }
    }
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
private fun SwitchRow(title: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
    )
}
