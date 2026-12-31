/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.compose.screen.device

import androidx.compose.foundation.layout.fillMaxWidth
import org.kde.kdeconnect.ui.compose.components.GlassCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.SectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AurynkSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF14162A),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 26.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) { content() }
    }
}

enum class DeviceSheet { None, Menu, Details, Unpair }

@Composable
fun DeviceSheets(
    sheet: DeviceSheet,
    deviceName: String,
    ownFingerprint: String,
    remoteFingerprint: String,
    protocolVersion: String,
    extraEntries: List<Pair<String, () -> Unit>>,
    onShow: (DeviceSheet) -> Unit,
    onFeatures: () -> Unit,
    onAppSettings: () -> Unit,
    onUnpair: () -> Unit,
) {
    if (sheet == DeviceSheet.None) return
    val close = { onShow(DeviceSheet.None) }
    AurynkSheet(close) {
        when (sheet) {
            DeviceSheet.Menu -> {
                Headline(deviceName, "Connected")
                extraEntries.forEach { (name, action) -> PillButton(name, { close(); action() }) }
                PillButton("Feature settings", { close(); onFeatures() })
                PillButton("Connection details", { onShow(DeviceSheet.Details) })
                PillButton("App settings", { close(); onAppSettings() })
                PillButton("Unpair", { onShow(DeviceSheet.Unpair) })
            }
            DeviceSheet.Details -> {
                Headline("Connection details", "Compare these with what your computer shows.")
                listOf("This phone’s fingerprint" to ownFingerprint, "Computer’s fingerprint" to remoteFingerprint,
                    "Protocol version" to protocolVersion).forEach { (label, value) ->
                    SectionTitle(label)
                    GlassCard {
                        SelectionContainer {
                            Text(value, Modifier.fillMaxWidth().padding(16.dp), color = Aurynk.Text, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
                PillButton("Close", close)
            }
            else -> {
                Headline("Unpair $deviceName?", "You will need to pair again to use it.")
                PillButton("Unpair", { close(); onUnpair() }, primary = true)
                PillButton("Keep paired", close)
            }
        }
    }
}
