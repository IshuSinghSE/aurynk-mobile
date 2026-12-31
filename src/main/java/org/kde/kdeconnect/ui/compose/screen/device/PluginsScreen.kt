/*
 * SPDX-FileCopyrightText: 2026 Saul Cintero Chocarro <scintero@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.device

import org.kde.kdeconnect.ui.compose.components.BatteryLevel
import org.kde.kdeconnect.plugins.battery.DeviceBatteryInfo
import org.kde.kdeconnect.ui.compose.components.GlassCard
import org.kde.kdeconnect.ui.compose.components.TopBar
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.GlassRow
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.Orb
import org.kde.kdeconnect.ui.compose.components.ScreenColumn
import org.kde.kdeconnect.ui.compose.components.SectionTitle
import org.kde.kdeconnect_tp.R

@Composable
fun PluginsScreen(
    deviceName: String,
    status: String,
    battery: DeviceBatteryInfo?,
    pluginsWithButtons: List<Plugin.PluginUiButton>,
    pluginsNeedPermissions: List<Plugin>,
    pluginsNeedOptionalPermissions: List<Plugin>,
    onButtonClick: (Plugin.PluginUiButton) -> Unit,
    actionNeedPermissions: (plugin: Plugin) -> Unit,
    actionNeedOptionalPermissions: (plugin: Plugin) -> Unit,
    onBack: () -> Unit,
    onGear: () -> Unit,
) {
    ScreenColumn(
        Aurynk.Green,
        top = { TopBar(onBack = onBack, onAdd = onBack, onGear = onGear) },
        hero = {
            Orb(R.drawable.ic_device_laptop_32dp, Aurynk.Green)
            Headline(deviceName, status, battery?.let { { BatteryLevel(it.currentCharge, it.isCharging) } })
        },
    ) {
        if (pluginsWithButtons.isNotEmpty()) {
            SectionTitle("Send")
            GlassCard {
                pluginsWithButtons.forEach { button ->
                    val (icon, subtitle) = when (button.iconRes) {
                        R.drawable.share_plugin_action_24dp -> R.drawable.ic_aurynk_file to "Photos, documents, anything"
                        R.drawable.ic_baseline_content_paste_24 -> R.drawable.ic_aurynk_clipboard to "What you last copied"
                        R.drawable.ic_aurynk_ping -> R.drawable.ic_aurynk_ping to "Check the connection"
                        else -> button.iconRes to null
                    }
                    GlassRow(icon, button.name, subtitle, onClick = { onButtonClick(button) })
                }
            }
        }
        if (pluginsNeedPermissions.isNotEmpty() || pluginsNeedOptionalPermissions.isNotEmpty()) {
            SectionTitle("Permissions")
            pluginsNeedPermissions.forEach { plugin ->
                GlassRow(R.drawable.ic_warning, plugin.displayName, "Tap to allow", Aurynk.Amber, beta = plugin.pluginKey == "SftpPlugin") {
                    actionNeedPermissions(plugin)
                }
            }
            pluginsNeedOptionalPermissions.forEach { plugin ->
                GlassRow(R.drawable.ic_warning, plugin.displayName, "Optional, tap for more", beta = plugin.pluginKey == "SftpPlugin") {
                    actionNeedOptionalPermissions(plugin)
                }
            }
        }
        Spacer(Modifier.weight(1f))
    }
}
