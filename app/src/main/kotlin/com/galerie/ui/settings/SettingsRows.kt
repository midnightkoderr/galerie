package com.galerie.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A titled group of settings on a rounded card. */
@Composable
fun SettingsSection(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(start = 28.dp, top = 24.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: Int,
    text: String?,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        modifier = modifier,
        supportingContent = text?.let { { Text(it) } },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Composable
fun SwitchRow(
    icon: ImageVector,
    title: Int,
    checked: Boolean,
    text: Int? = null,
    onChange: (Boolean) -> Unit,
) = SettingsRow(
    icon,
    title,
    text?.let { stringResource(it) },
    Modifier.toggleable(checked, role = Role.Switch, onValueChange = onChange),
) { Switch(checked = checked, onCheckedChange = null) }

@Composable
fun ActionRow(icon: ImageVector, title: Int, text: String, onClick: () -> Unit) =
    SettingsRow(icon, title, text, Modifier.clickable(onClick = onClick))

@Composable
fun InfoRow(icon: ImageVector, title: Int, text: String) = SettingsRow(icon, title, text)

/** Shows the current choice and opens a menu to change it. */
@Composable
fun <T> ChoiceRow(
    icon: ImageVector,
    title: Int,
    options: List<T>,
    current: T,
    name: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        SettingsRow(icon, title, name(current), Modifier.clickable { open = true })
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = MaterialTheme.shapes.large,
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            name(option),
                            color = if (option == current) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
fun SliderRow(icon: ImageVector, title: Int, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = {
            Slider(
                value = value.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                steps = range.last - range.first - 1,
            )
        },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Text(value.toString()) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
