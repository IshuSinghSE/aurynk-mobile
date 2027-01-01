/*
 * SPDX-FileCopyrightText: 2026 Saul Cintero Chocarro <scintero@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.device

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.Orb
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.ScreenColumn
import org.kde.kdeconnect.ui.compose.components.TopBar
import org.kde.kdeconnect_tp.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceErrorScreen(
    title: String,
    message: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onUnpair: (() -> Unit)? = null,
    connecting: Boolean = false,
    home: Boolean = false,
) {
    PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        val tint = if (connecting) Aurynk.Blue else Aurynk.Amber
        ScreenColumn(
            tint,
            top = {
                if (home) TopBar(onDevices = onBack, onGear = onSettings)
                else TopBar(onBack = onBack, onGear = onSettings)
            },
            hero = {
                if (connecting) {
                    Orb(R.drawable.ic_device_laptop_32dp, tint, pulse = true)
                    Headline("Connecting…", "Looking for your computer.")
                } else {
                    Orb(if (isRefreshing) R.drawable.ic_aurynk_search else R.drawable.ic_aurynk_offline, tint, pulse = isRefreshing, shake = true)
                    Headline(if (isRefreshing) "Searching…" else title, message)
                }
            },
        ) {
            Spacer(Modifier.weight(1f))
            if (!connecting) {
                PillButton("Search again", onRefresh, primary = true)
                if (onUnpair != null) PillButton("Unpair", onUnpair, danger = true)
                else PillButton("Back to computers", onBack)
            }
        }
    }
}
