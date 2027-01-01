/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.plugins.aurynk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import org.kde.kdeconnect.NetworkPacket
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.plugins.PluginFactory.LoadablePlugin
import org.kde.kdeconnect.ui.aurynk.AppStop
import org.kde.kdeconnect.ui.aurynk.WirelessDebugging
import org.kde.kdeconnect_tp.R

/**
 * Lets a paired Mac switch wireless debugging, only once the user has allowed that Mac here.
 * Packets travel over the pairing's TLS link.
 */
@LoadablePlugin
class WirelessDebuggingPlugin : Plugin() {
    override val displayName: String get() = "Wireless debugging"
    override val description: String get() = "Let your Mac turn it on and off"
    override val supportedPacketTypes: Array<String> = arrayOf(REQUEST)
    override val outgoingPacketTypes: Array<String> = arrayOf(STATE)

    private var observer: ContentObserver? = null

    override fun onCreate() {
        // Back before the wait ran out: the link only blinked
        handler.removeCallbacksAndMessages(device.deviceId)
        if (!WirelessDebugging.supported) return
        observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) = report()
        }.also {
            context.contentResolver.registerContentObserver(Settings.Global.getUriFor("adb_wifi_enabled"), false, it)
        }
        report()
    }

    override fun onDestroy() {
        observer?.let { context.contentResolver.unregisterContentObserver(it) }
        val id = device.deviceId
        if (id !in offIfLost) return
        val app = context.applicationContext
        // The user's Stop loses the computer for certain, so there is nothing to wait out
        val wait = if (AppStop.isStopped(app)) 0 else LOST_AFTER_MS
        handler.postAtTime({
            offIfLost.remove(id)
            if (allowedFor(app, id)) WirelessDebugging.set(app, false)
        }, id, android.os.SystemClock.uptimeMillis() + wait)
    }

    override fun onPacketReceived(np: NetworkPacket): Boolean {
        if (np.type != REQUEST) return false
        val id = device.deviceId
        if (allowedFor(context, id)) {
            if (np.has("offIfLost")) {
                if (np.getBoolean("offIfLost")) offIfLost.add(id) else offIfLost.remove(id)
            }
            if (np.has("set")) {
                val on = np.getBoolean("set")
                val was = WirelessDebugging.isOn(context)
                WirelessDebugging.set(context, on)
                if (on && !was) tell()
            }
        }
        report()
        return true
    }

    fun report() {
        if (!isDeviceInitialized) return
        val np = NetworkPacket(STATE)
        np["on"] = WirelessDebugging.supported && WirelessDebugging.isOn(context)
        np["allowed"] = allowedFor(context, device.deviceId)
        device.sendPacket(np)
    }

    private fun tell() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Wireless debugging from your Mac", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.notify(
            NOTIFICATION,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("${device.name} turned on wireless debugging")
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val REQUEST = "kdeconnect.aurynk.wireless_debugging.request"
        private const val STATE = "kdeconnect.aurynk.wireless_debugging"
        private const val CHANNEL = "wireless_debugging_remote"
        private const val NOTIFICATION = 7302
        private const val LOST_AFTER_MS = 30_000L
        private const val PREFS = "wireless_debugging"

        private val handler = Handler(Looper.getMainLooper())

        /** Computers that asked for it to go off if they are lost. */
        private val offIfLost = java.util.Collections.synchronizedSet(mutableSetOf<String>())

        private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        fun userAllows(context: Context, deviceId: String) = prefs(context).getBoolean("mac_$deviceId", false)

        fun setUserAllows(context: Context, deviceId: String, allow: Boolean) {
            prefs(context).edit().putBoolean("mac_$deviceId", allow).apply()
            if (!allow) offIfLost.remove(deviceId)
        }

        private fun allowedFor(context: Context, deviceId: String) =
            WirelessDebugging.supported && userAllows(context, deviceId) && WirelessDebugging.allowed(context)
    }
}
