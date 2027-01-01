/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.aurynk

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.Fragment
import org.kde.kdeconnect.ui.MainActivity
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.Orb
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.ScreenColumn
import org.kde.kdeconnect.ui.compose.components.TopBar
import org.kde.kdeconnect.ui.compose.screen.device.AurynkSheet
import org.kde.kdeconnect_tp.R

/** Confirms Stop, and stops. */
@Composable
fun StopSheet(onDismiss: () -> Unit, onStopped: () -> Unit) {
    val context = LocalContext.current
    AurynkSheet(onDismiss) {
        Headline(
            "Stop Aurynk?",
            "Your computers disconnect until you start it again or restart the phone. Pairings are kept." +
                if (WirelessDebugging.keeping(context) && WirelessDebugging.allowed(context)) {
                    " Wireless debugging is no longer turned back on meanwhile."
                } else "",
        )
        PillButton("Stop", {
            AppStop.stop(context)
            onDismiss()
            onStopped()
        }, primary = true)
        PillButton("Keep running", onDismiss)
    }
}

/** What the app opens to while it is stopped. */
class StoppedFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setContent {
                KdeTheme(context) {
                    ScreenColumn(
                        Aurynk.Amber,
                        top = {
                            TopBar(onGear = { startActivity(AurynkActivity.intent(requireContext(), AurynkActivity.SETTINGS)) })
                        },
                        hero = {
                            Orb(R.drawable.ic_aurynk_offline, Aurynk.Amber)
                            Headline("Aurynk is stopped", "Your computers can’t reach this phone until you start it again.")
                        },
                    ) {
                        Spacer(Modifier.weight(1f))
                        PillButton("Start Aurynk", {
                            AppStop.start(requireContext())
                            (activity as? MainActivity)?.showCurrentScreen()
                        }, primary = true)
                    }
                }
            }
        }
}
