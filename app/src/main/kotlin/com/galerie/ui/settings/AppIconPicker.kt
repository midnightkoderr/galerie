package com.galerie.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.galerie.R
import com.galerie.data.local.AppIcon
import com.galerie.data.local.AppIcons

private val ICON_SIZE = 46.dp

private class IconLook(val name: Int, val background: Int, val foreground: Int)

private val AppIcon.look: IconLook
    get() = when (this) {
        AppIcon.Prints -> IconLook(
            R.string.icon_prints,
            R.drawable.ic_prints_background,
            R.drawable.ic_prints_foreground,
        )
        AppIcon.Eye -> IconLook(
            R.string.icon_eye,
            R.drawable.ic_eye_background,
            R.drawable.ic_eye_foreground,
        )
        AppIcon.Aperture -> IconLook(
            R.string.icon_aperture,
            R.drawable.ic_aperture_background,
            R.drawable.ic_aperture_foreground,
        )
        AppIcon.GoldenHour -> IconLook(
            R.string.icon_golden_hour,
            R.drawable.ic_golden_hour_background,
            R.drawable.ic_golden_hour_foreground,
        )
        AppIcon.Butterfly -> IconLook(
            R.string.icon_butterfly,
            R.drawable.ic_butterfly_background,
            R.drawable.ic_butterfly_foreground,
        )
    }

@Composable
fun AppIconPicker() {
    val context = LocalContext.current
    val icons = remember { AppIcons(context.applicationContext) }
    var current by remember { mutableStateOf(icons.current()) }
    Column(Modifier.padding(16.dp)) {
        Text(stringResource(R.string.app_icon), style = MaterialTheme.typography.bodyLarge)
        Text(
            stringResource(R.string.app_icon_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .selectableGroup(),
        ) {
            AppIcon.entries.forEach { icon ->
                IconChoice(
                    look = icon.look,
                    isSelected = icon == current,
                    onClick = {
                        current = icon
                        icons.select(icon)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun IconChoice(
    look: IconLook,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val border = if (isSelected) {
            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
        } else {
            Modifier
        }
        Box(border.padding(4.dp)) {
            Box(
                Modifier
                    .size(ICON_SIZE)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                // Launchers also cut off the outer sixth of each side
                val layer = Modifier.requiredSize(ICON_SIZE * 1.5f)
                Image(painterResource(look.background), contentDescription = null, layer)
                Image(painterResource(look.foreground), contentDescription = null, layer)
            }
        }
        Text(
            stringResource(look.name),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
        )
    }
}
