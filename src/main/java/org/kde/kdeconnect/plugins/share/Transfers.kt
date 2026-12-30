/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.plugins.share

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What the transfer screen shows. The file transfer notifications keep it up to date. */
data class Transfer(
    val id: Long,
    val incoming: Boolean,
    val deviceName: String,
    val status: Status = Status.Running,
    val title: String = "",
    val detail: String = "",
    val progress: Int = 0,
    val openIntent: Intent? = null,
    val shareIntent: Intent? = null,
    val changedAt: Long = System.currentTimeMillis(),
) {
    enum class Status { Running, Done, Failed, Cancelled }
}

object Transfers {
    private val transfers = MutableStateFlow<Map<Long, Transfer>>(emptyMap())
    val state = transfers.asStateFlow()

    /** The newest transfer a screen was opened for, so each one opens only once. */
    private var shownId = 0L

    fun update(id: Long, incoming: Boolean, deviceName: String, change: (Transfer) -> Transfer) {
        transfers.update { all ->
            all + (id to change(all[id] ?: Transfer(id, incoming, deviceName)).copy(changedAt = System.currentTimeMillis()))
        }
    }

    /** Opens the screen for a recent transfer that hasn't had one yet. */
    fun showNewest(context: Context) {
        val newest = transfers.value.values.maxByOrNull { it.id } ?: return
        if (newest.id <= shownId || newest.status == Transfer.Status.Cancelled) return
        if (System.currentTimeMillis() - newest.changedAt > 60_000) return
        shownId = newest.id
        context.startActivity(TransferActivity.intent(context, newest.id))
    }
}
