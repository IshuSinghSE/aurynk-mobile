/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.plugins.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.kde.kdeconnect.ui.aurynk.AurynkActivity
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.Orb
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.ScreenColumn
import org.kde.kdeconnect_tp.R

/** Sending, sent, receiving, received and the two failures. Leaving it doesn't stop the transfer. */
class TransferActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent.getLongExtra(ID, -1)

        setContent {
            KdeTheme(this) {
                val all by Transfers.state.collectAsStateWithLifecycle()
                val transfer = all[id]
                if (transfer == null || transfer.status == Transfer.Status.Cancelled) {
                    LaunchedEffect(Unit) { finish() }
                } else {
                    val tint = when (transfer.status) {
                        Transfer.Status.Done -> Aurynk.Green
                        Transfer.Status.Failed -> Aurynk.Red
                        else -> Aurynk.Blue
                    }
                    ScreenColumn(
                        tint,
                        hero = {
                            Orb(
                                when {
                                    transfer.status == Transfer.Status.Failed -> R.drawable.ic_warning
                                    transfer.incoming -> R.drawable.ic_aurynk_download
                                    transfer.status == Transfer.Status.Done -> R.drawable.ic_aurynk_check
                                    else -> R.drawable.ic_aurynk_upload
                                },
                                tint,
                                pulse = transfer.status == Transfer.Status.Running,
                                shake = transfer.status == Transfer.Status.Failed,
                            )
                            Headline(transfer.title, transfer.detail)
                            if (transfer.status == Transfer.Status.Running) {
                                LinearProgressIndicator(
                                    progress = { transfer.progress / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = Aurynk.Blue,
                                    trackColor = Aurynk.Fill,
                                )
                            }
                        },
                    ) {
                        Spacer(Modifier.weight(1f))
                        when (transfer.status) {
                            Transfer.Status.Running -> PillButton("Cancel", { ShareJob.cancel(id); finish() })
                            Transfer.Status.Done -> {
                                transfer.openIntent?.let { open -> PillButton("Open", { launch(open) }, primary = true) }
                                transfer.shareIntent?.let { share -> PillButton("Share", { launch(share) }) }
                                PillButton("Done", ::finish)
                            }
                            else -> {
                                if (transfer.incoming) PillButton("Choose a folder", {
                                    startActivity(AurynkActivity.intent(this@TransferActivity, AurynkActivity.OPTIONS))
                                    finish()
                                }, primary = true)
                                PillButton("Close", ::finish)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun launch(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_for_opening, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val ID = "transfer"

        fun intent(context: Context, id: Long): Intent =
            Intent(context, TransferActivity::class.java).putExtra(ID, id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
