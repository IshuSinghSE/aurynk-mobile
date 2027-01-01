/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.aurynk

import org.kde.kdeconnect.plugins.aurynk.WirelessDebuggingPlugin
import kotlinx.coroutines.delay
import android.content.ClipboardManager
import android.content.ClipData
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.kde.kdeconnect.helpers.security.SslHelper
import org.kde.kdeconnect.ui.compose.screen.device.DeviceSheet
import org.kde.kdeconnect.ui.compose.screen.device.DeviceSheets
import org.kde.kdeconnect.ui.PluginSettingsActivity
import org.kde.kdeconnect.ui.compose.components.CircleButton
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import org.kde.kdeconnect.Device
import android.content.SharedPreferences
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import org.kde.kdeconnect.ui.compose.components.GlassCard
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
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
import org.kde.kdeconnect.ui.compose.components.Headline
import org.kde.kdeconnect.ui.compose.components.PillButton
import org.kde.kdeconnect.ui.compose.screen.device.AurynkSheet
import org.kde.kdeconnect.ui.compose.components.SectionTitle
import org.kde.kdeconnect.ui.compose.components.SwitchRow
import org.kde.kdeconnect.ui.compose.components.TopBar
import org.kde.kdeconnect.ui.compose.components.aurynkBackground
import org.kde.kdeconnect_tp.BuildConfig
import org.kde.kdeconnect_tp.R

/** A new screen comes in from the right, and leaves the same way on the way back. */
private fun screenTransition(forward: Boolean): ContentTransform {
    val side = if (forward) 1 else -1
    val move = tween<IntOffset>(320, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))
    return (slideInHorizontally(move) { side * it / 4 } + fadeIn(tween(220, delayMillis = 60))) togetherWith
        (slideOutHorizontally(move) { -side * it / 4 } + fadeOut(tween(120)))
}

/** Aurynk's settings screens. */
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
                val open = { next: String -> stack = "$stack/$next" }
                val back = { if ('/' in stack) stack = stack.substringBeforeLast('/') else finish() }
                BackHandler(onBack = back)

                // One backdrop stays still while the screens slide over it
                val saved = rememberSaveableStateHolder()
                Box(Modifier.fillMaxSize().aurynkBackground(Aurynk.Blue)) {
                    AnimatedContent(stack, transitionSpec = { screenTransition(targetState.length > initialState.length) }, label = "screen") { at ->
                        // Keeps each screen's scroll position and typed text while another is on top
                        saved.SaveableStateProvider(at) {
                            when (at.substringAfterLast('/')) {
                                OPTIONS -> ReceivedFiles(back)
                                APPS -> AppFilter(deviceId, back)
                                RENAME -> Rename(back)
                                TRUSTED -> Trusted(back)
                                BY_IP -> AddByIp(back)
                                ABOUT -> About(back)
                                else -> AppSettings(deviceId, back, open)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppStop.startIfOpened(this)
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
private fun Page(
    title: String,
    onBack: () -> Unit,
    gap: Dp = 8.dp,
    state: LazyListState = rememberLazyListState(),
    header: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            // A header of its own stays put while the list scrolls under it
            if (header != null) {
                Spacer(Modifier.height(16.dp))
                header()
                Spacer(Modifier.height(8.dp))
            }
            LazyColumn(Modifier.fillMaxSize(), state = state, verticalArrangement = Arrangement.spacedBy(gap)) {
                if (header == null) item {
                    Spacer(Modifier.height(16.dp))
                    TopBar(onBack = onBack, title = title)
                    Spacer(Modifier.height(8.dp))
                }
                content()
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

/** The title bar with a search icon at its right, which opens into a field and closes again. */
@Composable
private fun SearchBar(title: String, onBack: () -> Unit, open: Boolean, query: String, onOpen: (Boolean) -> Unit, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CircleButton(R.drawable.ic_aurynk_back, "Back", onBack)
        Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.CenterStart) {
            androidx.compose.animation.AnimatedVisibility(!open, enter = fadeIn(tween(200, delayMillis = 100)), exit = fadeOut(tween(100))) {
                Text(title, color = Aurynk.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            // Grows out of the search icon, and shrinks back into it
            androidx.compose.animation.AnimatedVisibility(
                open, Modifier.align(Alignment.CenterEnd),
                enter = expandHorizontally(tween(280), expandFrom = Alignment.End) + fadeIn(tween(200)),
                exit = shrinkHorizontally(tween(220), shrinkTowards = Alignment.End) + fadeOut(tween(180)),
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = Aurynk.Text, fontSize = 15.sp),
                    cursorBrush = SolidColor(Aurynk.Blue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    decorationBox = { field ->
                        Box(
                            Modifier.height(44.dp).clip(CircleShape).background(Aurynk.Fill).padding(horizontal = 18.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (query.isEmpty()) Text("Search apps", color = Aurynk.SubText, fontSize = 15.sp)
                            field()
                        }
                    },
                )
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
        }
        if (open) CircleButton(R.drawable.ic_aurynk_close, "Close search") { onOpen(false) }
        else CircleButton(R.drawable.ic_aurynk_search, "Search apps") { onOpen(true) }
    }
}

/** Everything in one page: each computer's card, what all computers share, then the app itself. */
@Composable
private fun AppSettings(selected: String?, onBack: () -> Unit, open: (String) -> Unit) {
    val context = LocalContext.current
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) Thread {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                Runtime.getRuntime().exec(arrayOf("logcat", "-d")).inputStream.use { it.copyTo(output) }
            }
        }.start()
    }
    var stopped by remember { mutableStateOf(AppStop.isStopped(context)) }
    var stopping by remember { mutableStateOf(false) }
    if (stopping) StopSheet({ stopping = false }) { stopped = true }

    // Computers come, go and are unpaired while the page is open
    var changed by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        stopped = AppStop.isStopped(context)
        changed++
        val main = Handler(Looper.getMainLooper())
        KdeConnect.getInstance().addDeviceListChangedCallback("AurynkSettings") { main.post { changed++ } }
        onPauseOrDispose { KdeConnect.getInstance().removeDeviceListChangedCallback("AurynkSettings") }
    }
    val computers = remember(changed) {
        KdeConnect.getInstance().devices.values.filter { it.isPaired }
            .sortedWith(compareBy({ it.deviceId != selected }, { it.name }))
    }

    Page("Settings", onBack) {
        item {
            GlassCard {
                if (stopped) GlassRow(R.drawable.ic_aurynk_power, "Start Aurynk", "Stopped. Your computers can’t connect") {
                    AppStop.start(context)
                    stopped = false
                } else GlassRow(R.drawable.ic_aurynk_power, "Stop Aurynk", "Disconnect until you open it again") {
                    stopping = true
                }
            }
        }
        items(computers, key = { it.deviceId }) { computer ->
            ComputerCard(computer, changed) { changed++ }
        }
        item { SectionTitle(if (computers.isEmpty()) "Received files" else "All computers") }
        item { SharedCard(computers.firstOrNull(), open) }
        item { SectionTitle("This phone") }
        if (WirelessDebugging.supported) item { WirelessDebuggingCard() }
        item {
            GlassCard {
                GlassRow(R.drawable.ic_aurynk_phone, "Phone name", DeviceHelper.getDeviceName(context)) { open("rename") }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    GlassRow(R.drawable.ic_aurynk_persistent, "Persistent notification", "Set in Android settings") {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                }
                GlassRow(R.drawable.ic_aurynk_network, "Trusted networks", "Limit discovery") { open("trusted") }
                GlassRow(R.drawable.ic_aurynk_address, "Add by IP address", "When discovery fails") { open("ip") }
                GlassRow(R.drawable.ic_aurynk_logs, "Export logs", "For troubleshooting") { export.launch("aurynk-log.txt") }
                GlassRow(R.drawable.ic_aurynk_about, "About", "Version, licences") { open("about") }
            }
        }
    }
}

/** One computer: what it can do with this phone, and the pairing itself. */
@Composable
private fun ComputerCard(device: Device, listChanged: Int, onChanged: () -> Unit) {
    val context = LocalContext.current
    var expanded by rememberSaveable(device.deviceId) { mutableStateOf(false) }
    var changed by remember { mutableIntStateOf(0) }
    var sheet by rememberSaveable(device.deviceId) { mutableStateOf(DeviceSheet.None) }

    // Browsing files needs its own access, asked for when the feature is switched on
    val files = remember { PluginFactory.instantiatePluginForDevice(context, "SftpPlugin", device) }
    var askForFiles by remember { mutableStateOf(false) }
    val fileAccess = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        device.reloadPluginsFromSettings()
        changed++
    }
    val allowFiles = {
        fileAccess.launch(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
            } else {
                PluginSettingsActivity.createIntent(context, device.deviceId, "SftpPlugin")
            }
        )
    }
    if (askForFiles) AurynkSheet({ askForFiles = false }) {
        Headline(
            "Let your computer browse files?",
            context.getString(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) R.string.sftp_manage_storage_permission_explanation
                else R.string.sftp_saf_permission_explanation
            ),
        )
        PillButton("Continue", { askForFiles = false; allowFiles() }, primary = true)
        PillButton("Not now", { askForFiles = false })
    }

    var asking by remember { mutableStateOf<Boolean?>(null) }
    asking?.let { wanted ->
        AurynkSheet(onDismiss = { asking = null }) {
            Headline(
                if (wanted) "Let ${device.name} control it?" else "Stop ${device.name} controlling it?",
                if (wanted) "It will be able to turn wireless debugging on and off. Allow this only for a computer you own."
                else "It will no longer be able to turn wireless debugging on or off.",
            )
            PillButton(if (wanted) "Allow" else "Stop", {
                asking = null
                if (wanted) device.setPluginEnabled("WirelessDebuggingPlugin", true)
                WirelessDebuggingPlugin.setUserAllows(context, device.deviceId, wanted)
                device.getPlugin(WirelessDebuggingPlugin::class.java)?.report()
                changed++
            }, primary = true)
            PillButton("Cancel", { asking = null })
        }
    }

    DeviceSheets(
        sheet = sheet,
        deviceName = device.name,
        ownFingerprint = SslHelper.getCertificateHash(SslHelper.certificate),
        remoteFingerprint = SslHelper.getCertificateHash(device.certificate),
        protocolVersion = device.protocolVersion.toString(),
        onShow = { sheet = it },
        onUnpair = { device.unpair(); onChanged() },
    )

    GlassCard {
        val reachable = remember(listChanged) { device.isReachable }
        GlassRow(
            device.iconDrawable, device.name,
            (if (reachable) "Connected" else "Offline") + if (expanded) " · Tap to hide" else " · Tap to show",
            chevron = false,
        ) { expanded = !expanded }
        AnimatedVisibility(expanded) {
            Column {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Color(0x1FFFFFFF))
                // File access stays listed even when the computer can't browse, so it can always be switched off
                PluginFactory.sortPluginList(device.supportedPlugins + "SftpPlugin").distinct().forEach { key ->
                    val info = PluginFactory.getPluginInfo(key)
                    val enabled = remember(changed) { device.isPluginEnabled(key) }
                    if (key == "WirelessDebuggingPlugin") {
                        // Usable only once the phone holds the permission, which the card further down explains
                        if (WirelessDebugging.supported && WirelessDebugging.allowed(context)) {
                            val lets = remember(changed) { enabled && WirelessDebuggingPlugin.userAllows(context, device.deviceId) }
                            SwitchRow(info.displayName, info.description, lets, leading = { RowIcon(featureIcon(key)) }) { asking = it }
                        }
                        return@forEach
                    }
                    SwitchRow(info.displayName, info.description, enabled, leading = { RowIcon(featureIcon(key)) }, beta = key == "SftpPlugin") {
                        device.setPluginEnabled(key, it)
                        changed++
                        if (it && key == "SftpPlugin" && files?.checkRequiredPermissions() == false) askForFiles = true
                    }
                    if (enabled && key == "ClipboardPlugin") remember { savedSettings(context, device, key) }?.let { clipboard ->
                        val skip = context.getString(R.string.clipboard_preference_key_skip_sensitive)
                        val on = remember(changed) { clipboard.getBoolean(skip, false) }
                        SwitchRow("Skip passwords", "Don’t sync sensitive text", on, leading = { RowIcon(R.drawable.ic_aurynk_password) }) {
                            clipboard.edit { putBoolean(skip, it) }
                            changed++
                        }
                    }
                    if (enabled && key == "SftpPlugin") {
                        val allowed = remember(changed) { files?.checkRequiredPermissions() == true }
                        GlassRow(R.drawable.ic_aurynk_folder, "File access", if (allowed) "Allowed" else "Not allowed yet") { allowFiles() }
                    }
                }
                GlassRow(R.drawable.ic_aurynk_about, "Connection details", "Fingerprints and protocol") { sheet = DeviceSheet.Details }
                GlassRow(R.drawable.ic_aurynk_close, "Unpair", "Forget this computer", color = Aurynk.Crimson) { sheet = DeviceSheet.Unpair }
            }
        }
    }
}

/** Where received files go, and what else holds for every computer. [any] is one of them, if there is one. */
@Composable
private fun SharedCard(any: Device?, open: (String) -> Unit) {
    val context = LocalContext.current
    val app = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var changed by remember { mutableIntStateOf(0) }

    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            ShareSettingsFragment.saveStorageLocationPreference(context, uri)
            app.edit { putBoolean("share_destination_custom", true) }
            changed++
        }
    }
    val findPhone = remember(any?.deviceId) { any?.let { savedSettings(context, it, "FindMyPhonePlugin") } }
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

    GlassCard {
        val custom = remember(changed) { app.getBoolean("share_destination_custom", false) }
        GlassRow(R.drawable.ic_aurynk_folder, "Destination folder", if (custom) "Chosen folder" else "Downloads") {
            folder.launch(null)
        }
        val sound = remember(changed) { app.getBoolean("share_notification_preference", true) }
        SwitchRow("Sound on receive", "Vibrate and play a sound", sound, leading = { RowIcon(R.drawable.ic_aurynk_sound) }) {
            app.edit { putBoolean("share_notification_preference", it) }
            changed++
        }
        if (any != null) GlassRow(R.drawable.ic_aurynk_apps, "Notification apps", "Choose what is sent") { open("apps") }
        if (findPhone != null) {
            GlassRow(R.drawable.ic_aurynk_ringtone, "Ringtone", "For finding this phone") {
                ringtone.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER))
            }
            val flash = remember(changed) { findPhone.getBoolean(flashKey, false) }
            SwitchRow("Flash torch", "Needs camera permission", flash, leading = { RowIcon(R.drawable.ic_aurynk_torch) }) {
                if (it) camera.launch(Manifest.permission.CAMERA) else findPhone.edit { putBoolean(flashKey, false) }
                changed++
            }
        }
    }
}

@Composable
private fun ReceivedFiles(onBack: () -> Unit) {
    Page("Received files", onBack) {
        item { SharedCard(null) {} }
    }
}

@Composable
private fun WirelessDebuggingCard() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(WirelessDebugging.allowed(context)) }
    var on by remember { mutableStateOf(WirelessDebugging.isOn(context)) }
    var stopped by remember { mutableStateOf(AppStop.isStopped(context)) }
    // The permission comes from the Mac, and wireless debugging changes outside the app
    LaunchedEffect(Unit) {
        WirelessDebugging.apply(context)
        while (true) {
            allowed = WirelessDebugging.allowed(context)
            on = WirelessDebugging.isOn(context)
            stopped = AppStop.isStopped(context)
            delay(1000)
        }
    }
    GlassCard {
        SwitchRow(
            "Auto wireless debugging",
            when {
                !allowed -> "Allow this from Aurynk on your Mac first"
                on && stopped -> "On, but paused while stopped"
                on -> "Stays on after restarts and Wi-Fi changes"
                else -> "Off. Keep it off while using banking apps"
            },
            checked = on,
        ) { wanted ->
            if (!allowed) return@SwitchRow
            WirelessDebugging.set(context, wanted)
            on = WirelessDebugging.isOn(context)
        }
        if (!allowed) GlassRow(R.drawable.ic_aurynk_logs, "Copy the command", "Or allow it yourself with adb") {
            context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("adb command", WirelessDebugging.grantCommand(context)))
        }
    }
}

/** A feature's settings, readable while the computer is away and the plugin is not loaded. */
private fun savedSettings(context: Context, device: Device, key: String): SharedPreferences? =
    (device.loadedPlugins[key] ?: PluginFactory.instantiatePluginForDevice(context, key, device))?.preferences

private fun featureIcon(key: String) = when (key) {
    "BatteryPlugin" -> R.drawable.ic_aurynk_battery
    "ClipboardPlugin" -> R.drawable.ic_aurynk_clipboard
    "SharePlugin" -> R.drawable.ic_aurynk_files
    "NotificationsPlugin" -> R.drawable.ic_aurynk_bell
    "PingPlugin" -> R.drawable.ic_aurynk_ping
    "SftpPlugin" -> R.drawable.ic_aurynk_browse
    "MprisReceiverPlugin" -> R.drawable.ic_aurynk_media
    "FindMyPhonePlugin" -> R.drawable.ic_aurynk_ring
    else -> R.drawable.ic_aurynk_features
}

@Composable
private fun RowIcon(icon: Int) {
    Icon(painterResource(icon), contentDescription = null, tint = Aurynk.Text, modifier = Modifier.size(22.dp))
}

private class AppEntry(val pkg: String, val name: String, val icon: ImageBitmap)

/** The shape of one row in a card of [count] rows: only the card's own corners are rounded. */
private fun cardShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 16.dp else 0.dp
    val bottom = if (index == count - 1) 16.dp else 0.dp
    return RoundedCornerShape(top, top, bottom, bottom)
}

@Composable
private fun AppFilter(deviceId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getInstance(context) }
    val screenPrefs = remember {
        deviceId?.let { KdeConnect.getInstance().getDevice(it) }?.loadedPlugins?.get("NotificationsPlugin")?.preferences
    }
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var changed by remember { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()
    val search = { value: Boolean ->
        open = value
        if (!value) query = ""
    }
    // Back closes the search before it leaves the screen
    BackHandler(open) { search(false) }
    LaunchedEffect(open, query) { list.scrollToItem(0) }
    val shown = remember(apps, query) { apps.filter { it.name.contains(query.trim(), ignoreCase = true) } }
    val iconSize = with(LocalDensity.current) { 32.dp.roundToPx() }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val manager = context.packageManager
            manager.getInstalledApplications(0)
                .filter { manager.getLaunchIntentForPackage(it.packageName) != null }
                .map {
                    AppEntry(it.packageName, it.loadLabel(manager).toString(),
                        it.loadIcon(manager).toBitmap(iconSize, iconSize).asImageBitmap())
                }
                .sortedBy { it.name.lowercase() }
        }
    }
    Page("Notification apps", onBack, gap = 0.dp, state = list, header = {
        SearchBar("Notification apps", onBack, open, query, search) { query = it }
    }) {
        // While searching, only the apps are shown
        if (!open) item {
            val key = context.getString(R.string.pref_notification_screen_off_key)
            val rows = if (screenPrefs != null) 3 else 2
            val contents = remember(changed) { database.isBlockedForAll(AppDatabase.PrivacyOptions.BLOCK_CONTENTS) }
            SwitchRow("Block message contents", "Send titles only", contents, cardShape(0, rows), { RowIcon(R.drawable.ic_aurynk_contents_off) }) {
                database.setBlockedForAll(AppDatabase.PrivacyOptions.BLOCK_CONTENTS, it)
                changed++
            }
            val images = remember(changed) { database.isBlockedForAll(AppDatabase.PrivacyOptions.BLOCK_IMAGES) }
            SwitchRow("Block images", null, images, cardShape(1, rows), { RowIcon(R.drawable.ic_aurynk_image_off) }) {
                database.setBlockedForAll(AppDatabase.PrivacyOptions.BLOCK_IMAGES, it)
                changed++
            }
            if (screenPrefs != null) {
                val off = remember(changed) { screenPrefs.getBoolean(key, false) }
                SwitchRow("Only when screen is off", null, off, cardShape(2, rows), { RowIcon(R.drawable.ic_aurynk_screen_off) }) {
                    screenPrefs.edit { putBoolean(key, it) }
                    changed++
                }
            }
        }
        if (!open) item { SectionTitle("Apps") }
        val searching = query.isNotBlank()
        // "All apps" is left out of search results, so it is never mistaken for "all of these"
        val first = if (searching) 0 else 1
        if (!searching) item {
            val all = remember(changed) { database.allEnabled }
            SwitchRow("All apps", null, all, cardShape(0, shown.size + 1)) {
                database.allEnabled = it
                changed++
            }
        }
        if (searching && shown.isEmpty() && apps.isNotEmpty()) item {
            GlassRow(R.drawable.ic_aurynk_about, "No apps match")
        }
        itemsIndexed(shown, key = { _, app -> app.pkg }) { index, app ->
            val on = remember(changed) { database.isEnabled(app.pkg) }
            val titlesOnly = remember(changed) {
                !database.isBlockedForAll(AppDatabase.PrivacyOptions.BLOCK_CONTENTS) &&
                    database.getPrivacy(app.pkg, AppDatabase.PrivacyOptions.BLOCK_CONTENTS)
            }
            // Rows glide to their new places as the search narrows
            Box(Modifier.animateItem()) {
                SwitchRow(app.name, if (titlesOnly) "Titles only" else null, on, cardShape(index + first, shown.size + first),
                    { Image(app.icon, contentDescription = null, modifier = Modifier.size(32.dp)) }) {
                    database.setEnabled(app.pkg, it)
                    changed++
                }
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
            item {
                GlassCard {
                    if (networks.isEmpty()) GlassRow(R.drawable.ic_aurynk_network, "No trusted networks yet")
                    networks.forEach { network ->
                        GlassRow(R.drawable.ic_aurynk_network, network, "Tap to remove", chevron = false) {
                            helper.trustedNetworks = helper.trustedNetworks - network
                            changed++
                        }
                    }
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
        if (hosts.isNotEmpty()) {
            item { SectionTitle("Added") }
            item {
                GlassCard {
                    hosts.forEach { host ->
                        GlassRow(R.drawable.ic_device_laptop_32dp, host, "Tap to remove", chevron = false) { save(hosts - host) }
                    }
                }
            }
        }
    }
}

@Composable
private fun About(onBack: () -> Unit) {
    val context = LocalContext.current
    Page("About", onBack) {
        item {
            GlassCard {
                GlassRow(R.drawable.ic_aurynk_phone, "Aurynk", "Version ${BuildConfig.VERSION_NAME}")
                GlassRow(R.drawable.ic_aurynk_network, "Website", "aurynk.vercel.app") {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aurynk.vercel.app")))
                }
                GlassRow(R.drawable.ic_aurynk_files, "Open source licences", "Notices and source code") {
                    context.startActivity(Intent(context, LicensesActivity::class.java))
                }
            }
        }
    }
}
