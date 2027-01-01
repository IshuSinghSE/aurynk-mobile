/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.aurynk

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import org.kde.kdeconnect_tp.R

/** The switch, and the one system setting it controls. */
object WirelessDebugging {
    private const val SETTING = "adb_wifi_enabled"
    private const val PREFS = "wireless_debugging"
    private const val KEEP = "keep"

    val supported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun allowed(context: Context) =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun isOn(context: Context) = Settings.Global.getInt(context.contentResolver, SETTING, 0) == 1

    fun turnOn(context: Context) {
        Settings.Global.putInt(context.contentResolver, SETTING, 1)
    }

    /** The user's choice: off also stops it being turned back on, for apps that refuse to run with it. */
    fun set(context: Context, on: Boolean) {
        // The service is stopped before the setting changes, so a pending retry cannot undo "off"
        setKeeping(context, on)
        Settings.Global.putInt(context.contentResolver, SETTING, if (on) 1 else 0)
    }

    fun grantCommand(context: Context) =
        "adb shell pm grant ${context.packageName} ${Manifest.permission.WRITE_SECURE_SETTINGS}"

    fun keeping(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEEP, false)

    fun setKeeping(context: Context, keep: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEEP, keep).apply()
        apply(context)
    }

    /** Runs the service only while the switch is on, the Mac has allowed it and the app is not stopped. */
    fun apply(context: Context) {
        if (!supported) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Until the user chooses, what is already on is kept on, as the screen says it is
        if (KEEP !in prefs && allowed(context) && isOn(context)) prefs.edit().putBoolean(KEEP, true).apply()
        val service = Intent(context, WirelessDebuggingService::class.java)
        if (keeping(context) && allowed(context) && !AppStop.isStopped(context)) ContextCompat.startForegroundService(context, service)
        else context.stopService(service)
    }
}

/** Turns wireless debugging on when Wi-Fi connects, so turning it off by hand holds until then. */
@RequiresApi(Build.VERSION_CODES.R)
class WirelessDebuggingService : Service() {
    private val handler = Handler(Looper.getMainLooper())

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            handler.post {
                handler.removeCallbacksAndMessages(null)
                attempt(0)
            }
        }

        override fun onLost(network: Network) {
            handler.post { handler.removeCallbacksAndMessages(null) }
        }
    }

    private fun attempt(number: Int) {
        val delay = DELAYS_MS.getOrNull(number) ?: return
        handler.postDelayed({
            if (WirelessDebugging.keeping(this) && !WirelessDebugging.isOn(this) && WirelessDebugging.allowed(this)) {
                WirelessDebugging.turnOn(this)
                attempt(number + 1)
            }
        }, delay)
    }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Wireless debugging", NotificationManager.IMPORTANCE_LOW)
        )
        val note = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Wireless debugging stays on")
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, AurynkActivity.intent(this, AurynkActivity.SETTINGS), PendingIntent.FLAG_IMMUTABLE,
                )
            )
            .build()
        startForeground(NOTIFICATION, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        getSystemService(ConnectivityManager::class.java).registerNetworkCallback(
            NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(),
            callback,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(callback)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private companion object {
        const val CHANNEL = "wireless_debugging"
        const val NOTIFICATION = 7301
        val DELAYS_MS = longArrayOf(3_000, 10_000, 20_000)
    }
}

/** Starts the service again after a restart or an update. */
class WirelessDebuggingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            WirelessDebugging.apply(context)
        }
    }
}
