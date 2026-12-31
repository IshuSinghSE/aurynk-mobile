/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.aurynk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kde.kdeconnect.BackgroundService
import org.kde.kdeconnect.DeviceHost
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.helpers.DeviceHelper
import org.kde.kdeconnect.helpers.TrustedNetworkHelper
import org.kde.kdeconnect.plugins.PluginFactory
import org.kde.kdeconnect.plugins.notifications.AppDatabase
import org.kde.kdeconnect.plugins.share.ShareSettingsFragment
import org.kde.kdeconnect.ui.CustomDevicesActivity
import org.kde.kdeconnect.ui.about.LicensesActivity
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.GlassField
import org.kde.kdeconnect.ui.compose.components.GlassRow
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.components.SectionTitle
import org.kde.kdeconnect.ui.compose.components.SwitchRow
import org.kde.kdeconnect.ui.compose.components.TopBar
import org.kde.kdeconnect.ui.compose.components.aurynkBackground
import org.kde.kdeconnect_tp.BuildConfig
import org.kde.kdeconnect_tp.R

/** Aurynk's settings screens. [SETTINGS] and [FEATURES] are the two ways in. */
class AurynkActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val start = intent.getStringExtra(SCREEN) ?: SETTINGS
        val deviceId = intent.getStringExtra(DEVICE)
            ?: KdeConnect.getInstance().devices.values.firstOrNull { it.isPaired }?.deviceId

        setContent {
            KdeTheme(this) {
                var stack by rememberSaveable { mutableStateOf(start) }
                val screen = stack.substringAfterLast('/')
                val open = { next: String -> stack = "$stack/$next" }
                val back = { if ('/' in stack) stack = stack.substringBeforeLast('/') else finish() }
                BackHandler(onBack = back)

                when (screen) {
                    FEATURES -> Features(deviceId, back, open)
                    OPTIONS -> Options(deviceId, back, open)
                    APPS -> AppFilter(deviceId, back)
                    RENAME -> Rename(back)
                    TRUSTED -> Trusted(back)
                    BY_IP -> AddByIp(back)
                    ABOUT -> About(back)
                    else -> AppSettings(deviceId != null, back, open)
                }
            }
        }
    }

    companion object {
        const val SETTINGS = "settings"
        const val FEATURES = "features"
        const val OPTIONS = "options"
        private const val APPS = "apps"
        private const val RENAME = "rename"
        private const val TRUSTED = "trusted"
        private const val BY_IP = "ip"
        private const val ABOUT = "about"
        private const val SCREEN = "screen"
        private const val DEVICE = "device"

        fun intent(context: Context, screen: String, deviceId: String? = null): Intent =
            Intent(context, AurynkActivity::class.java).putExtra(SCREEN, screen).putExtra(DEVICE, deviceId)
    }
}

@Composable
private fun Page(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize().aurynkBackground(Aurynk.Blue).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            TopBar(onBack = onBack, title = title)
            Spacer(Modifier.height(8.dp))
        }
        content()
        item { Spacer(Modifier.height(16.dp)) }
    }
    }
}

@Composable
private fun AppSettings(hasDevice: Boolean, onBack: () -> Unit, open: (String) -> Unit) {
    val context = LocalContext.current
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) Thread {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                Runtime.getRuntime().exec(arrayOf("logcat", "-d")).inputStream.use { it.copyTo(output) }
            }
        }.start()
    }
    Page("Settings", onBack) {
        item { GlassRow(R.drawable.ic_device_phone_32dp, "Phone name", DeviceHelper.getDeviceName(context)) { open("rename") } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) item {
            GlassRow(R.drawable.ic_baseline_info_24, "Persistent notification", "Set in Android settings") {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        }
        item { GlassRow(R.drawable.ic_wifi, "Trusted networks", "Limit discovery") { open("trusted") } }
        item { GlassRow(R.drawable.ic_aurynk_plus, "Add by IP address", "When discovery fails") { open("ip") } }
        if (hasDevice) item {
            GlassRow(R.drawable.ic_settings_white_32dp, "Features", "Turn features on or off") { open("features") }
        }
        item {
            GlassRow(R.drawable.ic_baseline_info_24, "Export logs", "For troubleshooting") { export.launch("aurynk-log.txt") }
        }
        item { GlassRow(R.drawable.ic_baseline_info_24, "About", "Version, licences") { open("about") } }
    }
}

@Composable
private fun Features(deviceId: String?, onBack: () -> Unit, open: (String) -> Unit) {
    val device = deviceId?.let { KdeConnect.getInstance().getDevice(it) }
    var changed by remember { mutableIntStateOf(0) }
    Page("Features", onBack) {
        if (device == null) return@Page
        items(PluginFactory.sortPluginList(device.supportedPlugins), key = { it }) { key ->
            val info = PluginFactory.getPluginInfo(key)
            val enabled = remember(changed) { device.isPluginEnabled(key) }
            SwitchRow(info.displayName, info.description, enabled, beta = key == "SftpPlugin") {
                device.setPluginEnabled(key, it)
                changed++
            }
        }
        item { GlassRow(R.drawable.ic_settings_white_32dp, "Feature options", "Files, clipboard, ringing") { open("options") } }
    }
}

@Composable
private fun Options(deviceId: String?, onBack: () -> Unit, open: (String) -> Unit) {
    val context = LocalContext.current
    val device = deviceId?.let { KdeConnect.getInstance().getDevice(it) }
    val app = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var changed by remember { mutableIntStateOf(0) }

    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            ShareSettingsFragment.saveStorageLocationPreference(context, uri)
            app.edit { putBoolean("share_destination_custom", true) }
            changed++
        }
    }
    val findPhone = device?.loadedPlugins?.get("FindMyPhonePlugin")?.preferences
    val ringtoneKey = context.getString(R.string.findmyphone_preference_key_ringtone)
    val ringtone = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (uri != null) findPhone?.edit { putString(ringtoneKey, uri.toString()) }
    }
    val flashKey = context.getString(R.string.findmyphone_preference_key_flashlight)
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        findPhone?.edit { putBoolean(flashKey, granted) }
        changed++
    }

    Page("Feature options", onBack) {
        item { SectionTitle("Files") }
        item {
            val custom = remember(changed) { app.getBoolean("share_destination_custom", false) }
            GlassRow(R.drawable.ic_baseline_info_24, "Destination folder", if (custom) "Chosen folder" else "Downloads") {
                folder.launch(null)
            }
        }
        item {
            val on = remember(changed) { app.getBoolean("share_notification_preference", true) }
            SwitchRow("Sound on receive", "Vibrate and play a sound", on) {
                app.edit { putBoolean("share_notification_preference", it) }
                changed++
            }
        }
        device?.loadedPlugins?.get("ClipboardPlugin")?.preferences?.let { clipboard ->
            val key = context.getString(R.string.clipboard_preference_key_skip_sensitive)
            item { SectionTitle("Clipboard") }
            item {
                val on = remember(changed) { clipboard.getBoolean(key, false) }
                SwitchRow("Skip passwords", "Don’t sync sensitive text", on) {
                    clipboard.edit { putBoolean(key, it) }
                    changed++
                }
            }
        }
        device?.loadedPlugins?.get("NotificationsPlugin")?.let {
            item { SectionTitle("Notifications") }
            item { GlassRow(R.drawable.ic_baseline_info_24, "Notification apps", "Choose what is sent") { open("apps") } }
        }
        if (findPhone != null) {
            item { SectionTitle("Find my phone") }
            item {
                GlassRow(R.drawable.ic_device_phone_32dp, "Ringtone", "Choose a sound") {
                    ringtone.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER))
                }
            }
            item {
                val on = remember(changed) { findPhone.getBoolean(flashKey, false) }
                SwitchRow("Flash torch", "Needs camera permission", on) {
                    if (it) camera.launch(Manifest.permission.CAMERA) else findPhone.edit { putBoolean(flashKey, false) }
                    changed++
                }
            }
        }
    }
}

@Composable
private fun AppFilter(deviceId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getInstance(context) }
    val screenPrefs = remember {
        deviceId?.let { KdeConnect.getInstance().getDevice(it) }?.loadedPlugins?.get("NotificationsPlugin")?.preferences
    }
    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var changed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val manager = context.packageManager
            manager.getInstalledApplications(0)
                .filter { manager.getLaunchIntentForPackage(it.packageName) != null }
                .map { it.packageName to it.loadLabel(manager).toString() }
                .sortedBy { it.second.lowercase() }
        }
    }
    Page("Notification apps", onBack) {
        if (screenPrefs != null) item {
            val key = context.getString(R.string.pref_notification_screen_off_key)
            val on = remember(changed) { screenPrefs.getBoolean(key, false) }
            SwitchRow("Only when screen is off", null, on) {
                screenPrefs.edit { putBoolean(key, it) }
                changed++
            }
        }
        item { SectionTitle("Apps") }
        item {
            val all = remember(changed) { database.allEnabled }
            SwitchRow("All apps", null, all) {
                database.allEnabled = it
                changed++
            }
        }
        items(apps, key = { it.first }) { (pkg, name) ->
            val on = remember(changed) { database.isEnabled(pkg) }
            val hidden = remember(changed) { database.getPrivacy(pkg, AppDatabase.PrivacyOptions.BLOCK_CONTENTS) }
            SwitchRow(name, if (hidden) "Titles only" else null, on) {
                database.setEnabled(pkg, it)
                changed++
            }
            if (on) SwitchRow("Hide $name message text", null, hidden) {
                database.setPrivacy(pkg, AppDatabase.PrivacyOptions.BLOCK_CONTENTS, it)
                database.setPrivacy(pkg, AppDatabase.PrivacyOptions.BLOCK_IMAGES, it)
                changed++
            }
        }
    }
}

@Composable
private fun Rename(onBack: () -> Unit) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(DeviceHelper.getDeviceName(context)) }
    Page("Phone name", onBack) {
        item {
            GlassField(name, "Name shown on your computer") { typed ->
                name = typed.filterIndexed { i, c -> DeviceHelper.filterDeviceNameInput(c.toString(), 0, 1) == null && i < DeviceHelper.MAX_DEVICE_NAME_LENGTH }
            }
        }
        item {
            PillButton("Rename", {
                if (name.isBlank()) {
                    Toast.makeText(context, R.string.invalid_device_name, Toast.LENGTH_LONG).show()
                } else {
                    PreferenceManager.getDefaultSharedPreferences(context)
                        .edit { putString(DeviceHelper.KEY_DEVICE_NAME_PREFERENCE, name) }
                    BackgroundService.ForceRefreshConnections(context)
                    onBack()
                }
            }, primary = true)
        }
    }
}

@Composable
private fun Trusted(onBack: () -> Unit) {
    val context = LocalContext.current
    val helper = remember { TrustedNetworkHelper(context.applicationContext) }
    var changed by remember { mutableIntStateOf(0) }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) helper.allNetworksAllowed = false
        changed++
    }
    val all = remember(changed) { helper.allNetworksAllowed }
    val networks = remember(changed) { helper.trustedNetworks }
    val current = remember(changed) { helper.getCurrentSSID() }
    Page("Trusted networks", onBack) {
        item {
            SwitchRow("Allow all networks", null, all) {
                if (helper.hasPermissions) helper.allNetworksAllowed = it
                else location.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                changed++
            }
        }
        if (!all) {
            item { SectionTitle("Trusted") }
            if (networks.isEmpty()) item { GlassRow(R.drawable.ic_wifi, "No trusted networks yet") }
            items(networks) { network ->
                GlassRow(R.drawable.ic_wifi, network, "Tap to remove") {
                    helper.trustedNetworks = helper.trustedNetworks - network
                    changed++
                }
            }
            if (current != null && current !in networks) item {
                PillButton("Add $current", {
                    helper.trustedNetworks = helper.trustedNetworks + current
                    changed++
                }, primary = true)
            }
        }
    }
}

@Composable
private fun AddByIp(onBack: () -> Unit) {
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    var changed by remember { mutableIntStateOf(0) }
    val hosts = remember(changed) { CustomDevicesActivity.getCustomDeviceList(context).map { it.toString() } }
    fun save(list: List<String>) {
        PreferenceManager.getDefaultSharedPreferences(context).edit {
            putString(CustomDevicesActivity.KEY_CUSTOM_DEVICE_LIST_PREFERENCE, list.joinToString(CustomDevicesActivity.IP_DELIM))
        }
        BackgroundService.ForceRefreshConnections(context)
        changed++
    }
    Page("Add by IP address", onBack) {
        item {
            GlassField(text, "Hostname or IP address") { text = it }
        }
        item {
            PillButton("Add device", {
                val host = DeviceHost.toDeviceHostOrNull(text.trim())
                if (host == null) {
                    Toast.makeText(context, "Use a valid hostname, IPv4 or IPv6.", Toast.LENGTH_LONG).show()
                } else {
                    save((hosts + host.toString()).distinct())
                    text = ""
                }
            }, primary = true)
        }
        if (hosts.isNotEmpty()) item { SectionTitle("Added") }
        items(hosts) { host ->
            GlassRow(R.drawable.ic_device_laptop_32dp, host, "Tap to remove") { save(hosts - host) }
        }
    }
}

@Composable
private fun About(onBack: () -> Unit) {
    val context = LocalContext.current
    Page("About", onBack) {
        item { GlassRow(R.drawable.ic_device_phone_32dp, "Aurynk", "Version ${BuildConfig.VERSION_NAME}") }
        item {
            GlassRow(R.drawable.ic_baseline_info_24, "Open source licences", "Built on KDE Connect (GPL). Icons by Lucide (ISC)") {
                context.startActivity(Intent(context, LicensesActivity::class.java))
            }
        }
        item {
            GlassRow(R.drawable.ic_baseline_info_24, "Source code", "This app is open source") {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/IshuSinghSE/aurynk-mobile")))
            }
        }
    }
}
