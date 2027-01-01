/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.aurynk

import android.content.Context
import android.content.Intent
import android.provider.Settings
import org.kde.kdeconnect.BackgroundService
import org.kde.kdeconnect.helpers.LifecycleHelper

/**
 * The user's Stop: no connection until they start it again or the phone restarts. Pairings are kept.
 * The stop is remembered with the boot it happened in, so a restart ends it on its own.
 */
object AppStop {
    private const val PREFS = "app_stop"
    private const val BOOT = "stopped_in_boot"

    fun isStopped(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(BOOT, -1) == bootCount(context)

    fun stop(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(BOOT, bootCount(context)).apply()
        context.stopService(Intent(context, BackgroundService::class.java))
        WirelessDebugging.apply(context)
    }

    fun start(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(BOOT).apply()
        BackgroundService.Start(context)
        WirelessDebugging.apply(context)
    }

    /**
     * Opening the app ends a stop. Call from an activity's onStart: moving between the app's own screens
     * keeps it in the foreground, so a stop just made holds until the user leaves and comes back.
     */
    fun startIfOpened(context: Context) {
        if (!LifecycleHelper.isInForeground && isStopped(context)) start(context)
    }

    private fun bootCount(context: Context) =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
}
