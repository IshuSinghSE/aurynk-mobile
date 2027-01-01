/*
 * SPDX-FileCopyrightText: 2026 Tanish Ranjan <tanishranjan4@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose.screen.licenses

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.GlassCard
import org.kde.kdeconnect.ui.compose.components.GlassRow
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.SectionTitle
import org.kde.kdeconnect.ui.compose.components.TopBar
import org.kde.kdeconnect.ui.compose.components.aurynkBackground
import org.kde.kdeconnect.ui.compose.screen.device.AurynkSheet
import org.kde.kdeconnect_tp.R

private class Library(val group: String, val name: String, val license: String, val notice: String)

private class Notices(val gpl: String, val libraries: List<Library>)

/** A licence, ready to read: its title and its text. */
private class Reading(val title: String, val text: String, val source: Boolean = false)

/** The bundled file is the app's own licence followed by a generated report of the libraries. */
private fun parse(file: String): Notices {
    val gpl = file.substringBefore("Dependency License Report")
    val heading = Regex("""^\d+\. Group: (\S+)\s+Name: (\S+)\s+Version: (\S+)""")
    val license = Regex("""^(?:POM|Manifest) License: (.+?)(?: - \S+)?$""", RegexOption.MULTILINE)
    val libraries = file.substring(gpl.length).split("-".repeat(80)).mapNotNull { part ->
        // The first part also carries the report's title
        val entry = part.substring(Regex("""\d+\. Group: """).find(part)?.range?.first ?: return@mapNotNull null).trim()
        val (group, name) = heading.find(entry)?.destructured ?: return@mapNotNull null
        Library(group, name, license.find(entry)?.groupValues?.get(1)?.trim() ?: "See notice", entry)
    }
    return Notices(unwrap(gpl), libraries)
}

/** Joins the lines of each paragraph, which were broken for a much wider screen. */
private fun unwrap(text: String) = text.split(Regex("""\n\s*\n"""))
    .joinToString("\n\n") { paragraph -> paragraph.lines().joinToString(" ") { it.trim() }.trim() }
    .trim()

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var notices by remember { mutableStateOf<Notices?>(null) }
    var reading by remember { mutableStateOf<Reading?>(null) }

    LaunchedEffect(resources) {
        notices = withContext(Dispatchers.IO) {
            parse(resources.openRawResource(R.raw.license).bufferedReader().use { it.readText() })
        }
    }

    reading?.let {
        AurynkSheet({ reading = null }) {
            Headline(it.title, "")
            // The GPL requires that the app's source can be had from here
            if (it.source) PillButton("Get the source code", {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/IshuSinghSE/aurynk-mobile")))
            })
            Text(it.text, color = Aurynk.SubText, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }

    Box(Modifier.fillMaxSize().aurynkBackground(Aurynk.Blue).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Spacer(Modifier.height(16.dp))
                    TopBar(onBack = onBack, title = "Licences")
                    Spacer(Modifier.height(8.dp))
                }
                item {
                    GlassCard {
                        GlassRow(R.drawable.ic_aurynk_network, "Website", "aurynk.vercel.app") {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aurynk.vercel.app")))
                        }
                        GlassRow(R.drawable.ic_aurynk_about, "GNU General Public License", "Aurynk is built on KDE Connect") {
                            notices?.let { reading = Reading("GNU GPL", it.gpl, source = true) }
                        }
                        GlassRow(R.drawable.ic_aurynk_features, "Lucide icons", "ISC licence")
                    }
                }
                val libraries = notices?.libraries.orEmpty()
                if (libraries.isNotEmpty()) item { SectionTitle("Libraries · ${libraries.size}") }
                items(libraries, key = { "${it.group}:${it.name}" }) { library ->
                    GlassCard {
                        GlassRow(R.drawable.ic_aurynk_file, library.name, library.license) {
                            reading = Reading(library.name, library.notice)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
