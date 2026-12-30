/*
 * SPDX-FileCopyrightText: 2014 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import org.kde.kdeconnect.ui.aurynk.AurynkActivity
import org.kde.kdeconnect.ui.compose.screen.device.DeviceSheet
import org.kde.kdeconnect.ui.compose.screen.device.DeviceSheets
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import androidx.activity.OnBackPressedCallback
import androidx.annotation.StringRes
import androidx.annotation.UiThread
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.getSystemService
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kde.kdeconnect.BackgroundService
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.Device.PluginsChangedListener
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.PairingHandler
import org.kde.kdeconnect.base.BaseFragment
import org.kde.kdeconnect.extensions.setupBottomPadding
import org.kde.kdeconnect.helpers.security.SslHelper
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.plugins.battery.BatteryPlugin
import org.kde.kdeconnect.plugins.ping.PingPlugin
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.screen.device.DeviceErrorScreen
import org.kde.kdeconnect.ui.compose.screen.device.DevicePairingScreen
import org.kde.kdeconnect.ui.compose.screen.device.DeviceViewModel
import org.kde.kdeconnect.ui.compose.screen.device.PluginsScreen
import org.kde.kdeconnect_tp.R
import org.kde.kdeconnect_tp.databinding.ActivityDeviceBinding

/**
 * Main view. Displays the current device and its plugins
 */
class DeviceFragment : BaseFragment<ActivityDeviceBinding>() {

    companion object {
        private const val ARG_DEVICE_ID = "deviceId"
        private const val ARG_FROM_DEVICE_LIST = "fromDeviceList"
        private const val TAG = "KDE/DeviceFragment"
        private const val CONNECT_GRACE_MILLIS = 6000L
        fun newInstance(deviceId: String, fromDeviceList: Boolean): DeviceFragment {
            val frag = DeviceFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_DEVICE_ID, deviceId)
                    putBoolean(ARG_FROM_DEVICE_LIST, fromDeviceList)
                }
            }
            return frag
        }
    }

    val deviceId: String by lazy {
        arguments?.getString(ARG_DEVICE_ID)
            ?: throw RuntimeException("You must instantiate a new DeviceFragment using DeviceFragment.newInstance()")
    }

    private val device by lazy { KdeConnect.getInstance().getDevice(deviceId) }

    private val viewModel by viewModels<DeviceViewModel>()

    /** True just after opening, while a paired computer may still be on its way to connecting. */
    private var connecting = true
    private var wasReachable = false

    override fun onInflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): ActivityDeviceBinding {
        val fromDeviceList = requireArguments().getBoolean(ARG_FROM_DEVICE_LIST, false)
        if (fromDeviceList) {
            val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Handle back button, so we go to the list of devices in case we came from there
                    (activity as? MainActivity)?.onDeviceSelected(null)
                }
            }
            requireActivity().onBackPressedDispatcher.addCallback(getViewLifecycleOwner(), callback)
        }
        return ActivityDeviceBinding.inflate(inflater, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.deviceView.setupBottomPadding()
        device?.apply {
            removePairingCallback(pairingCallback)
            addPairingCallback(pairingCallback)
            removePluginsChangedListener(pluginsChangedListener)
            addPluginsChangedListener(pluginsChangedListener)
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    nameFlow.collect { refreshUI() }
                }
            }
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    isReachableFlow.collect { reachable ->
                        // Not on connecting: the Connecting screen would turn into the offline one while it fades out
                        if (reachable) wasReachable = true else if (wasReachable) connecting = false
                        refreshUI()
                    }
                }
            }
            viewLifecycleOwner.lifecycleScope.launch {
                delay(CONNECT_GRACE_MILLIS)
                if (connecting && !isReachable) {
                    connecting = false
                    refreshUI()
                }
            }
        } ?: run { // device is null
            Log.e(TAG, "Trying to display a device fragment but the device is not present")
            (activity as? MainActivity)?.onDeviceSelected(null)
        }
        refreshUI()
    }

    private fun refreshDevicesAction() {
        BackgroundService.ForceRefreshConnections(requireContext())
        viewModel.setRefreshing(refreshing = true)
        binding.deviceView.postDelayed({
            if (isResumed && !isDetached) { // the view might be destroyed by now
                viewModel.setRefreshing(refreshing = false)
            }
        }, 1500)
    }

    override fun onPause() {
        viewModel.setRefreshing(refreshing = false)
        super.onPause()
    }

    private val pluginsChangedListener =
        PluginsChangedListener { activity?.runOnUiThread { refreshUI() } }

    override fun onDestroyView() {
        device?.apply {
            removePluginsChangedListener(pluginsChangedListener)
            removePairingCallback(pairingCallback)
        }
        super.onDestroyView()
    }

    override fun onResume() {
        super.onResume()
        with(requireView()) {
            isFocusableInTouchMode = true
            requestFocus()
        }
    }

    @UiThread
    private fun refreshUI() {
        if (!hasBinding) return // in case onDestroyView has already been called
        val device = device ?: return

        //Once in-app, there is no point in keep displaying the notification if any
        device.hidePairingNotification()

        // The connected screen shows the computer's name itself

        binding.deviceView.apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KdeTheme(context) {
                    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
                    val pairingErrorMessage by viewModel.pairingErrorMessage.collectAsStateWithLifecycle()

                    var sheet by rememberSaveable { mutableStateOf(DeviceSheet.None) }
                    val back = { (activity as? MainActivity)?.onDeviceSelected(null); Unit }
                    val appSettings = { startActivity(AurynkActivity.intent(requireContext(), AurynkActivity.SETTINGS, deviceId)) }
                    val unpair = {
                        // Remove listeners so buttons don't show for an instant before changing the view
                        device.removePairingCallback(pairingCallback)
                        device.removePluginsChangedListener(pluginsChangedListener)
                        device.unpair()
                        back()
                    }

                    when (device.pairStatus) {
                        PairingHandler.PairState.Paired -> {
                            // Fade between the states so connecting doesn't flash
                            Crossfade(targetState = device.isReachable, animationSpec = tween(450), label = "connection") { reachable ->
                            if (reachable) {
                                val pluginsWithButtons =
                                    device.loadedPlugins.values.flatMap { plugin -> plugin.getUiButtons() } +
                                        device.getPlugin<PingPlugin>()?.getUiMenuEntries().orEmpty().map {
                                            Plugin.PluginUiButton(it.name, R.drawable.ic_wifi, it.onClick)
                                        }
                                val pluginsNeedPermissions =
                                    device.pluginsWithoutPermissions.values.filter { plugin ->
                                        device.isPluginEnabled(plugin.pluginKey)
                                    }
                                val pluginsNeedOptionalPermissions =
                                    device.pluginsWithoutOptionalPermissions.values.filter { plugin ->
                                        device.isPluginEnabled(plugin.pluginKey)
                                    }
                                DeviceSheets(
                                    sheet = sheet,
                                    deviceName = device.name,
                                    ownFingerprint = SslHelper.getCertificateHash(SslHelper.certificate),
                                    remoteFingerprint = SslHelper.getCertificateHash(device.certificate),
                                    protocolVersion = device.protocolVersion.toString(),
                                    extraEntries = device.loadedPlugins.values.filterNot { it is PingPlugin }
                                        .flatMap { it.getUiMenuEntries() }
                                        .map { entry -> entry.name to { entry.onClick(requireActivity()) } },
                                    onShow = { sheet = it },
                                    onFeatures = { startActivity(AurynkActivity.intent(requireContext(), AurynkActivity.FEATURES, deviceId)) },
                                    onAppSettings = appSettings,
                                    onUnpair = unpair,
                                )
                                PluginsScreen(
                                    onBack = back,
                                    onGear = { sheet = DeviceSheet.Menu },
                                    deviceName = device.name,
                                    status = connectionStatus(),
                                    pluginsWithButtons = pluginsWithButtons,
                                    pluginsNeedPermissions = pluginsNeedPermissions,
                                    pluginsNeedOptionalPermissions = pluginsNeedOptionalPermissions,
                                    onButtonClick = { button -> button.onClick(requireActivity()) },
                                    actionNeedPermissions = { plugin ->
                                        plugin.permissionExplanationDialog.show(
                                            childFragmentManager,
                                            null
                                        )
                                    },
                                    actionNeedOptionalPermissions = { plugin ->
                                        plugin.optionalPermissionExplanationDialog.show(
                                            childFragmentManager,
                                            null
                                        )
                                    }
                                )
                            } else {
                                DeviceSheets(sheet, device.name, "", "", "", emptyList(), { sheet = it }, {}, appSettings, unpair)
                                DeviceErrorScreen(
                                    connecting = connecting,
                                    title = "${device.name} is offline",
                                    message = "Check that it is awake and on the same Wi‑Fi.",
                                    isRefreshing = isRefreshing,
                                    onRefresh = { refreshDevicesAction() },
                                    onBack = back,
                                    onSettings = appSettings,
                                    onUnpair = { sheet = DeviceSheet.Unpair },
                                )
                            }
                            }
                        }

                        else -> if (!device.isReachable) {
                            DeviceErrorScreen(
                                title = "Computer disappeared",
                                message = "It is not reachable and was never paired.",
                                isRefreshing = isRefreshing,
                                onRefresh = { refreshDevicesAction() },
                                onBack = back,
                                onSettings = appSettings,
                            )
                        } else {
                            DevicePairingScreen(
                                onBack = back,
                                pairStatus = device.pairStatus,
                                verificationKey = device.verificationKey ?: "",
                                pairMessage = pairingErrorMessage,
                                onRequestPairing = {
                                    viewModel.setPairingErrorMessage(message =null)
                                    device.requestPairing()
                                    refreshUI()
                                },
                                onAcceptPairing = {
                                    device.acceptPairing()
                                    refreshUI()
                                },
                                onRejectPairing = {
                                    device.apply {
                                        // Remove listener so buttons don't show for an instant before changing the view
                                        removePluginsChangedListener(pluginsChangedListener)
                                        removePairingCallback(pairingCallback)
                                        cancelPairing()
                                    }
                                    (activity as? MainActivity)?.onDeviceSelected(null)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private val pairingCallback: PairingHandler.PairingCallback =
        object : PairingHandler.PairingCallback {
            override fun incomingPairRequest() {
                activity?.runOnUiThread { refreshUI() }
            }

            override fun pairingSuccessful() {
                val accessibilityManager = requireContext().getSystemService<AccessibilityManager>()
                if (accessibilityManager?.isEnabled == true) {
                    @Suppress("DEPRECATION")
                    val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        AccessibilityEvent(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                    } else {
                        AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT)
                    }
                    event.text.add(getString(R.string.pair_succeeded))
                    accessibilityManager.sendAccessibilityEvent(event)
                }
                activity?.runOnUiThread { refreshUI() }
            }

            override fun pairingFailed(error: String) {
                activity?.runOnUiThread {
                    viewModel.setPairingErrorMessage(message =error)
                    refreshUI()
                }
            }

            override fun unpaired(device: Device) {
                activity?.runOnUiThread {
                    viewModel.setPairingErrorMessage(message =null)
                    refreshUI()
                }
            }
        }


    /** "Connected", with the computer's battery when it has sent one. */
    private fun connectionStatus(): String {
        val battery = device?.getPlugin<BatteryPlugin>()?.remoteBatteryInfo ?: return "Connected"
        @StringRes
        val resId = when {
            battery.isCharging -> R.string.battery_status_charging_format
            BatteryPlugin.isLowBattery(battery) -> R.string.battery_status_low_format
            else -> R.string.battery_status_format
        }
        return "Connected · " + getString(resId, battery.currentCharge)
    }
}
