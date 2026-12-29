package com.galerie.data.local

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The home screen icons. Each one is an activity-alias in the manifest, and one is enabled. */
enum class AppIcon(val alias: String) {
    Prints("com.galerie.IconPrints"),
    Eye("com.galerie.IconEye"),
    Aperture("com.galerie.IconAperture"),
    GoldenHour("com.galerie.IconGoldenHour"),
    Butterfly("com.galerie.IconButterfly"),
    ;

    companion object {
        /** The alias that is enabled in the manifest. */
        val Default = Prints
    }
}

/** Android remembers which alias is enabled, so the choice is not stored a second time. */
class AppIcons(private val context: Context) {
    private val packages = context.packageManager

    private val _current =
        MutableStateFlow(AppIcon.entries.firstOrNull(::isEnabled) ?: AppIcon.Default)
    val current: StateFlow<AppIcon> = _current.asStateFlow()

    fun select(icon: AppIcon) {
        // The new one first, so that the app is never without an icon
        setEnabled(icon, true)
        AppIcon.entries.filter { it != icon }.forEach { setEnabled(it, false) }
        _current.value = icon
    }

    private fun isEnabled(icon: AppIcon) =
        when (packages.getComponentEnabledSetting(component(icon))) {
            COMPONENT_ENABLED_STATE_ENABLED -> true
            COMPONENT_ENABLED_STATE_DEFAULT -> icon == AppIcon.Default
            else -> false
        }

    private fun setEnabled(icon: AppIcon, enabled: Boolean) {
        if (isEnabled(icon) == enabled) return
        packages.setComponentEnabledSetting(
            component(icon),
            if (enabled) COMPONENT_ENABLED_STATE_ENABLED else COMPONENT_ENABLED_STATE_DISABLED,
            DONT_KILL_APP,
        )
    }

    private fun component(icon: AppIcon) = ComponentName(context.packageName, icon.alias)
}
