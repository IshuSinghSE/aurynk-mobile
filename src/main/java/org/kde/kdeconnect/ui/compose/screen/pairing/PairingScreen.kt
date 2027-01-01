/*
 * SPDX-FileCopyrightText: 2026 Saul Cintero Chocarro <scintero@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.pairing

import org.kde.kdeconnect.ui.compose.components.GlassCard
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import org.kde.kdeconnect.ui.compose.components.isWide
import androidx.compose.foundation.layout.statusBarsPadding
import org.kde.kdeconnect.ui.compose.components.TopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.items
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.GlassRow
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.Orb
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.SectionTitle
import org.kde.kdeconnect.ui.compose.components.aurynkBackground
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.kde.kdeconnect.extensions.safeDrawingBottomPadding
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.KdeBodyLargeText
import org.kde.kdeconnect.ui.compose.components.KdeBodyMediumText
import org.kde.kdeconnect.ui.compose.components.KdeBodySmallText
import org.kde.kdeconnect.ui.compose.components.KdeCard
import org.kde.kdeconnect.ui.compose.components.KdeThemePreviews
import org.kde.kdeconnect.ui.compose.components.SectionHeader
import org.kde.kdeconnect.ui.compose.model.device.DeviceUiModel
import org.kde.kdeconnect_tp.R

@Composable
fun PairingScreen(
    uiState: PairingUiState,
    onClick: (String) -> Unit,
    onWifiSettingsClick: () -> Unit = {},
    onNotificationSettingsClick: () -> Unit = {},
    onLocalNetworkPermissionClick: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val lazyListState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()

    PairingScreenContent(
        lazyListState = lazyListState,
        pullRefreshState = pullRefreshState,
        uiState = uiState,
        onClick = onClick,
        onWifiSettingsClick = onWifiSettingsClick,
        onNotificationSettingsClick = onNotificationSettingsClick,
        onLocalNetworkPermissionClick = onLocalNetworkPermissionClick,
        onRefresh = onRefresh,
        onSettings = onSettings,
        onBack = onBack,
    )
}

@Composable
private fun PairingScreenContent(
    lazyListState: LazyListState,
    pullRefreshState: PullToRefreshState,
    uiState: PairingUiState,
    onClick: (String) -> Unit,
    onWifiSettingsClick: () -> Unit,
    onNotificationSettingsClick: () -> Unit,
    onLocalNetworkPermissionClick: () -> Unit,
    onRefresh: () -> Unit = {},
    onSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val empty = uiState.connected.isEmpty() && uiState.available.isEmpty() && uiState.remembered.isEmpty()
    val noWifi = !uiState.isWifiAvailable && uiState.connected.isEmpty() && uiState.available.isEmpty()
    val warn = noWifi || !uiState.isTrustedNetwork || !uiState.hasLocalNetworkPermission
    val tint = if (warn) Aurynk.Amber else Aurynk.Blue
    val title = when {
        noWifi -> "No Wi‑Fi"
        !uiState.isTrustedNetwork -> "Network not trusted"
        uiState.isRefreshing -> "Looking for computers…"
        empty -> "No computers yet"
        else -> "Your computers"
    }
    val subtitle = when {
        noWifi -> "Join the same network as your computer."
        !uiState.isTrustedNetwork -> stringResource(R.string.on_non_trusted_message)
        empty && !uiState.isRefreshing -> stringResource(R.string.pairing_description)
        else -> "Use the same Wi‑Fi."
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        state = pullRefreshState,
        modifier = Modifier.fillMaxSize().aurynkBackground(tint)
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val wide = isWide(maxWidth, maxHeight)
            val hero: @Composable () -> Unit = {
                Orb(
                    when {
                        noWifi -> R.drawable.ic_wifi
                        warn -> R.drawable.ic_warning
                        uiState.isRefreshing || empty -> R.drawable.ic_aurynk_search
                        else -> R.drawable.ic_device_laptop_32dp
                    },
                    tint, pulse = uiState.isRefreshing, shake = noWifi)
                Headline(title, subtitle)
            }
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = if (wide) 1000.dp else 560.dp).fillMaxSize()
                    .padding(horizontal = 26.dp),
            ) {
                if (wide) {
                    Spacer(Modifier.height(12.dp))
                    TopBar(onBack = onBack, onGear = onSettings)
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    if (wide) Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Top,
                    ) { hero() }
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        state = lazyListState
                    ) {
                        if (!wide) item {
                            Spacer(Modifier.height(16.dp))
                            TopBar(onBack = onBack, onGear = onSettings)
                            hero()
                        }
                        if (!uiState.hasLocalNetworkPermission) item {
                            GlassRow(R.drawable.ic_warning, "Allow nearby devices",
                                stringResource(R.string.pairing_missing_local_network_permission), Aurynk.Red, onClick = onLocalNetworkPermissionClick)
                        }
                        if (!uiState.hasNotificationsPermission) item {
                            GlassRow(R.drawable.ic_warning, "Turn on notifications",
                                stringResource(R.string.no_notifications), Aurynk.Amber, onClick = onNotificationSettingsClick)
                        }
                        if (uiState.hasDuplicateNames) item {
                            GlassRow(R.drawable.ic_warning, "Two computers share a name",
                                "Check the code carefully when pairing.", Aurynk.Amber)
                        }
                        if (noWifi) item {
                            GlassRow(R.drawable.ic_wifi, "Open Wi‑Fi settings", onClick = onWifiSettingsClick)
                        }
                        listOf(
                            R.string.category_connected_devices to uiState.connected,
                            R.string.category_not_paired_devices to uiState.available,
                            R.string.category_remembered_devices to uiState.remembered,
                        ).forEach { (header, devices) ->
                            if (devices.isNotEmpty()) {
                                item { SectionTitle(stringResource(header)) }
                                item {
                                    GlassCard {
                                        devices.forEach { device ->
                                            GlassRow(
                                                icon = if (device.icon > 0) device.icon else R.drawable.ic_device_laptop_32dp,
                                                title = device.name,
                                                subtitle = if (device.summaryRes > 0) stringResource(device.summaryRes) else null,
                                                onClick = { onClick(device.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            PillButton("Search again", onRefresh)
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@KdeThemePreviews
@Composable
private fun PreviewCompose() {
    KdeTheme(context = LocalContext.current) {
        val lazyListState = rememberLazyListState()
        val pullRefreshState = rememberPullToRefreshState()

        PairingScreenContent(
            lazyListState = lazyListState,
            pullRefreshState = pullRefreshState,
            uiState = PairingUiState(
                isWifiAvailable = true,
                hasNotificationsPermission = true,
                hasLocalNetworkPermission = true,
                isTrustedNetwork = true,
                hasDuplicateNames = true,
                connected = emptyList(),
                available = listOf(
                    DeviceUiModel(
                        id = "_2504584b_6aa2_3cd6_bd1b_5e958aa6cd23_",
                        icon = R.drawable.ic_device_laptop_32dp,
                        name = "Device 1",
                        summaryRes = 0,
                        isReachable = true,
                        isPaired = false
                    ), DeviceUiModel(
                        id = "_2504584b_6aa2_3cd6_bd1b_5e958aa6cd24_",
                        icon = R.drawable.ic_device_desktop_32dp,
                        name = "Device 2",
                        summaryRes = R.string.protocol_version_newer,
                        isReachable = true,
                        isPaired = false
                    )
                ),
                remembered = emptyList(),
                isRefreshing = false
            ),
            onClick = { /* Do nothing */ },
            onWifiSettingsClick = { /* Do nothing */ },
            onNotificationSettingsClick = { /* Do nothing */ },
            onLocalNetworkPermissionClick = { /* Do nothing */ },
            onRefresh = { /* Do nothing */ }
        )
    }
}
