/*
 * SPDX-FileCopyrightText: 2026 Saul Cintero Chocarro <scintero@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.device

import org.kde.kdeconnect.ui.compose.components.TopBar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.Orb
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.ScreenColumn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.kde.kdeconnect.PairingHandler
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.KdeBodyMediumText
import org.kde.kdeconnect.ui.compose.components.KdeThemePreviews
import org.kde.kdeconnect.ui.compose.components.KdeTitleMediumText
import org.kde.kdeconnect_tp.R

@Composable
fun DevicePairingScreen(
    pairStatus: PairingHandler.PairState,
    verificationKey: String,
    pairMessage: String? = null,
    onRequestPairing: () -> Unit,
    onAcceptPairing: () -> Unit,
    onRejectPairing: () -> Unit,
    onBack: () -> Unit = {}
) {
    DevicePairingScreenContent(
        pairStatus = pairStatus,
        verificationKey = verificationKey,
        pairMessage = pairMessage,
        onRequestPairing = onRequestPairing,
        onAcceptPairing = onAcceptPairing,
        onRejectPairing = onRejectPairing,
        onBack = onBack
    )
}

@Composable
private fun DevicePairingScreenContent(
    pairStatus: PairingHandler.PairState,
    verificationKey: String,
    pairMessage: String? = null,
    onRequestPairing: () -> Unit,
    onAcceptPairing: () -> Unit,
    onRejectPairing: () -> Unit,
    onBack: () -> Unit = {}
) {
    val failed = pairMessage != null && pairStatus == PairingHandler.PairState.NotPaired
    val tint = if (failed) Aurynk.Red else Aurynk.Blue
    val title = when {
        failed -> "Pairing failed"
        pairStatus == PairingHandler.PairState.Requested -> "Request sent"
        pairStatus == PairingHandler.PairState.RequestedByPeer -> "Pair with this computer?"
        else -> "Not paired yet"
    }
    val subtitle = when {
        pairMessage != null -> pairMessage
        pairStatus == PairingHandler.PairState.Requested -> "Accept it on your computer and check the code matches."
        pairStatus == PairingHandler.PairState.RequestedByPeer -> "Only accept your own computers. Check the code matches."
        else -> stringResource(id = R.string.pairing_explanation)
    }

    ScreenColumn(
        tint,
        top = { TopBar(onBack = onBack) },
        hero = {
            Orb(
                when {
                    failed -> R.drawable.ic_warning
                    pairStatus == PairingHandler.PairState.NotPaired -> R.drawable.ic_device_laptop_32dp
                    else -> R.drawable.ic_key
                },
                tint,
                pulse = pairStatus == PairingHandler.PairState.Requested,
                shake = failed
            )
            Headline(title, subtitle)
            if (pairStatus != PairingHandler.PairState.NotPaired) {
                Text(
                    verificationKey, Modifier.fillMaxWidth(), color = Aurynk.Text, fontSize = 34.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 4.sp, textAlign = TextAlign.Center
                )
            }
        },
    ) {
        Spacer(Modifier.weight(1f))
        if (pairStatus == PairingHandler.PairState.NotPaired) {
            PillButton(
                if (failed) "Try again" else stringResource(R.string.request_pairing),
                onRequestPairing, primary = true
            )
        }
        if (pairStatus == PairingHandler.PairState.Requested) {
            PillButton(stringResource(R.string.cancel_pairing), onRejectPairing)
        }
        if (pairStatus == PairingHandler.PairState.RequestedByPeer) {
            PillButton(stringResource(R.string.pairing_accept), onAcceptPairing, primary = true)
            PillButton(stringResource(R.string.pairing_reject), onRejectPairing)
        }
    }
}

@KdeThemePreviews
@Composable
private fun DevicePairingScreenNotPairedPreview() {
    KdeTheme(context = LocalContext.current) {
        DevicePairingScreenContent(
            pairStatus = PairingHandler.PairState.NotPaired,
            verificationKey = "",
            onRequestPairing = { /* Do nothing */ },
            onAcceptPairing = { /* Do nothing */ },
            onRejectPairing = { /* Do nothing */ }
        )
    }
}

@KdeThemePreviews
@Composable
private fun DevicePairingScreenRequestedPreview() {
    KdeTheme(context = LocalContext.current) {
        DevicePairingScreenContent(
            pairStatus = PairingHandler.PairState.Requested,
            verificationKey = "123456",
            onRequestPairing = { /* Do nothing */ },
            onAcceptPairing = { /* Do nothing */ },
            onRejectPairing = { /* Do nothing */ }
        )
    }
}

@KdeThemePreviews
@Composable
private fun DevicePairingScreenRequestedByPeerPreview() {
    KdeTheme(context = LocalContext.current) {
        DevicePairingScreenContent(
            pairStatus = PairingHandler.PairState.RequestedByPeer,
            verificationKey = "123456",
            onRequestPairing = { /* Do nothing */ },
            onAcceptPairing = { /* Do nothing */ },
            onRejectPairing = { /* Do nothing */ }
        )
    }
}
