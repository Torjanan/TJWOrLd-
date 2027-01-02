package com.torjanan.tjchatt.call

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor

enum class CallAudioRoute(val label: String) {
    BLUETOOTH("Bluetooth"),
    WIRED_HEADSET("Headset"),
    EARPIECE("Earpiece"),
    SPEAKER("Speaker")
}

data class CallAudioState(
    val activeRoute: CallAudioRoute = CallAudioRoute.EARPIECE,
    val availableRoutes: List<CallAudioRoute> = listOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER),
    val bluetoothDeviceName: String? = null,
    val isBluetoothConnected: Boolean = false
)

/**
 * Pure Kotlin audio route priority & transition logic for voice/video calls.
 * Prioritizes connected Bluetooth headsets/earbuds or wired headsets over Speaker/Earpiece,
 * even for video calls, while respecting explicit user route switches.
 */
object CallAudioRoutingLogic {
    private val displayOrder = listOf(
        CallAudioRoute.BLUETOOTH,
        CallAudioRoute.WIRED_HEADSET,
        CallAudioRoute.SPEAKER,
        CallAudioRoute.EARPIECE
    )

    fun orderedRoutes(availableRoutes: Set<CallAudioRoute>): List<CallAudioRoute> {
        val ordered = displayOrder.filter { it in availableRoutes }
        return ordered.ifEmpty { listOf(CallAudioRoute.SPEAKER) }
    }

    fun resolveInitialRoute(
        availableRoutes: Set<CallAudioRoute>,
        isVideoCall: Boolean
    ): CallAudioRoute = when {
        CallAudioRoute.BLUETOOTH in availableRoutes -> CallAudioRoute.BLUETOOTH
        CallAudioRoute.WIRED_HEADSET in availableRoutes -> CallAudioRoute.WIRED_HEADSET
        isVideoCall && CallAudioRoute.SPEAKER in availableRoutes -> CallAudioRoute.SPEAKER
        CallAudioRoute.EARPIECE in availableRoutes -> CallAudioRoute.EARPIECE
        CallAudioRoute.SPEAKER in availableRoutes -> CallAudioRoute.SPEAKER
        else -> availableRoutes.firstOrNull() ?: CallAudioRoute.SPEAKER
    }

    fun resolveRouteOnDeviceChange(
        currentRoute: CallAudioRoute,
        previousAvailable: Set<CallAudioRoute>,
        newAvailable: Set<CallAudioRoute>,
        isVideoCall: Boolean
    ): CallAudioRoute {
        val bluetoothJustConnected =
            CallAudioRoute.BLUETOOTH !in previousAvailable && CallAudioRoute.BLUETOOTH in newAvailable
        if (bluetoothJustConnected) {
            return CallAudioRoute.BLUETOOTH
        }

        val wiredJustConnected =
            CallAudioRoute.WIRED_HEADSET !in previousAvailable &&
                CallAudioRoute.WIRED_HEADSET in newAvailable &&
                currentRoute != CallAudioRoute.BLUETOOTH
        if (wiredJustConnected) {
            return CallAudioRoute.WIRED_HEADSET
        }

        if (currentRoute in newAvailable) {
            return currentRoute
        }

        return resolveInitialRoute(newAvailable, isVideoCall)
    }

    fun nextRoute(
        currentRoute: CallAudioRoute,
        availableRoutes: List<CallAudioRoute>
    ): CallAudioRoute {
        if (availableRoutes.isEmpty()) return currentRoute
        val idx = availableRoutes.indexOf(currentRoute)
        return if (idx < 0) {
            availableRoutes.first()
        } else {
            availableRoutes[(idx + 1) % availableRoutes.size]
        }
    }
}

/**
 * Manages Android call audio routing (Bluetooth SCO/BLE Audio, Wired Headset, Earpiece, Speaker)
 * across API 24..36 without speakerphone overrides stealing Bluetooth routes.
 */
class CallAudioRouter(
    context: Context,
    private val isVideoCall: Boolean,
    private val onStateChanged: (CallAudioState) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mainExecutor = Executor { runnable -> mainHandler.post(runnable) }

    private val previousMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
    @Suppress("DEPRECATION")
    private val previousSpeaker = audioManager?.isSpeakerphoneOn ?: false
    private val previousMute = audioManager?.isMicrophoneMute ?: false

    private var active = false
    private var released = false
    private var currentMuted = false
    private var availableRouteSet: Set<CallAudioRoute> = emptySet()
    private var currentRoute: CallAudioRoute =
        if (isVideoCall) CallAudioRoute.SPEAKER else CallAudioRoute.EARPIECE
    private var bluetoothDeviceName: String? = null
    private var reassertCountForSelection = 0
    private var isApplyingRoute = false

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            if (!active || released) return
            mainHandler.post {
                refreshDevices(autoRouteNewExternalDevice = true)
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            if (!active || released) return
            mainHandler.post {
                refreshDevices(autoRouteNewExternalDevice = true)
            }
        }
    }

    private var communicationDeviceListener: Any? = null
    private var scoReceiverRegistered = false

    private val scoAndBluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!active || released) return
            val action = intent?.action ?: return
            Log.d(TAG, "Bluetooth/SCO broadcast action=$action")
            mainHandler.post {
                refreshDevices(autoRouteNewExternalDevice = true)
                if (currentRoute == CallAudioRoute.BLUETOOTH) {
                    applyCurrentRouteToSystem()
                }
            }
        }
    }

    fun startRouting(muted: Boolean) {
        if (released) return
        currentMuted = muted
        if (!active) {
            active = true
            registerCallbacks()
        }
        val am = audioManager ?: return
        try {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            am.isMicrophoneMute = currentMuted
        } catch (t: Throwable) {
            Log.w(TAG, "Failed setting MODE_IN_COMMUNICATION: ${t.message}")
        }

        val discovered = discoverAvailableRoutes()
        availableRouteSet = discovered.routes
        bluetoothDeviceName = discovered.btDeviceName
        currentRoute = CallAudioRoutingLogic.resolveInitialRoute(availableRouteSet, isVideoCall)
        reassertCountForSelection = 0
        applyCurrentRouteToSystem()
        emitState()
    }

    fun onBluetoothPermissionUpdated() {
        if (!active || released) return
        refreshDevices(autoRouteNewExternalDevice = true)
    }

    fun setMuted(muted: Boolean) {
        currentMuted = muted
        if (released || !active) return
        try {
            audioManager?.isMicrophoneMute = muted
        } catch (_: Throwable) {
        }
    }

    fun selectRoute(route: CallAudioRoute) {
        if (released) return
        refreshDevices(autoRouteNewExternalDevice = false)
        val target = if (route in availableRouteSet) route else CallAudioRoutingLogic.resolveInitialRoute(availableRouteSet, isVideoCall)
        currentRoute = target
        reassertCountForSelection = 0
        applyCurrentRouteToSystem()
        emitState()
    }

    fun cycleRoute() {
        if (released) return
        refreshDevices(autoRouteNewExternalDevice = false)
        val ordered = CallAudioRoutingLogic.orderedRoutes(availableRouteSet)
        val next = CallAudioRoutingLogic.nextRoute(currentRoute, ordered)
        currentRoute = next
        reassertCountForSelection = 0
        applyCurrentRouteToSystem()
        emitState()
    }

    fun reapplyCurrentRoute() {
        if (!active || released) return
        refreshDevices(autoRouteNewExternalDevice = false)
        applyCurrentRouteToSystem()
    }

    private fun refreshDevices(autoRouteNewExternalDevice: Boolean) {
        if (released) return
        val previous = availableRouteSet
        val discovered = discoverAvailableRoutes()
        availableRouteSet = discovered.routes
        bluetoothDeviceName = discovered.btDeviceName

        if (autoRouteNewExternalDevice && active) {
            val resolved = CallAudioRoutingLogic.resolveRouteOnDeviceChange(
                currentRoute = currentRoute,
                previousAvailable = previous,
                newAvailable = availableRouteSet,
                isVideoCall = isVideoCall
            )
            if (resolved != currentRoute) {
                currentRoute = resolved
                reassertCountForSelection = 0
                applyCurrentRouteToSystem()
            } else if (currentRoute !in availableRouteSet) {
                currentRoute = CallAudioRoutingLogic.resolveInitialRoute(availableRouteSet, isVideoCall)
                reassertCountForSelection = 0
                applyCurrentRouteToSystem()
            }
        }
        emitState()
    }

    private fun emitState() {
        val ordered = CallAudioRoutingLogic.orderedRoutes(availableRouteSet)
        onStateChanged(
            CallAudioState(
                activeRoute = currentRoute,
                availableRoutes = ordered,
                bluetoothDeviceName = bluetoothDeviceName,
                isBluetoothConnected = CallAudioRoute.BLUETOOTH in availableRouteSet
            )
        )
    }

    private fun registerCallbacks() {
        val am = audioManager ?: return
        try {
            am.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        } catch (t: Throwable) {
            Log.w(TAG, "registerAudioDeviceCallback failed: ${t.message}")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val listener = AudioManager.OnCommunicationDeviceChangedListener { device ->
                    if (!active || released || isApplyingRoute) return@OnCommunicationDeviceChangedListener
                    val deviceType = device?.type
                    // Guard against WebRTC/OS resetting Bluetooth or Headset back to Speaker on AudioTrack init
                    if ((currentRoute == CallAudioRoute.BLUETOOTH || currentRoute == CallAudioRoute.WIRED_HEADSET) &&
                        deviceType == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER &&
                        reassertCountForSelection < MAX_ROUTE_REASSERTS
                    ) {
                        reassertCountForSelection++
                        Log.d(TAG, "Communication device drifted to speaker while $currentRoute desired; re-asserting (#$reassertCountForSelection)")
                        mainHandler.postDelayed({
                            if (active && !released) {
                                applyCurrentRouteToSystem()
                            }
                        }, 120L)
                    }
                }
                communicationDeviceListener = listener
                am.addOnCommunicationDeviceChangedListener(mainExecutor, listener)
            } catch (t: Throwable) {
                Log.w(TAG, "addOnCommunicationDeviceChangedListener failed: ${t.message}")
            }
        }

        try {
            val filter = IntentFilter().apply {
                addAction(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED)
                addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")
                addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED")
            }
            ContextCompat.registerReceiver(
                appContext,
                scoAndBluetoothReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            scoReceiverRegistered = true
        } catch (t: Throwable) {
            Log.w(TAG, "registerReceiver failed: ${t.message}")
        }
    }

    private data class DiscoveredDevices(
        val routes: Set<CallAudioRoute>,
        val btDeviceName: String?
    )

    private fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun discoverAvailableRoutes(): DiscoveredDevices {
        val am = audioManager ?: return DiscoveredDevices(setOf(CallAudioRoute.SPEAKER), null)
        val routes = linkedSetOf<CallAudioRoute>()
        var btName: String? = null

        val outputDevices = try {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        } catch (_: Throwable) {
            emptyList()
        }

        val commDevices = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                am.availableCommunicationDevices
            } catch (_: Throwable) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val inspectList = (commDevices + outputDevices).distinctBy { it.id }
        for (dev in inspectList) {
            when (dev.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                    routes.add(CallAudioRoute.BLUETOOTH)
                    if (btName == null) {
                        btName = safeDeviceName(dev)
                    }
                }
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> {
                    // On pre-S devices or before SCO profile finishes switching, A2DP indicates paired Bluetooth audio
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || commDevices.any { isBluetoothCommType(it.type) }) {
                        routes.add(CallAudioRoute.BLUETOOTH)
                        if (btName == null) {
                            btName = safeDeviceName(dev)
                        }
                    }
                }
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> {
                    routes.add(CallAudioRoute.WIRED_HEADSET)
                }
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> {
                    routes.add(CallAudioRoute.EARPIECE)
                }
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> {
                    routes.add(CallAudioRoute.SPEAKER)
                }
                else -> {
                    if (isBluetoothCommType(dev.type)) {
                        routes.add(CallAudioRoute.BLUETOOTH)
                        if (btName == null) {
                            btName = safeDeviceName(dev)
                        }
                    }
                }
            }
        }

        if (routes.isEmpty()) {
            routes.add(CallAudioRoute.EARPIECE)
            routes.add(CallAudioRoute.SPEAKER)
        } else if (CallAudioRoute.SPEAKER !in routes) {
            routes.add(CallAudioRoute.SPEAKER)
        }
        return DiscoveredDevices(routes = routes, btDeviceName = btName)
    }

    @SuppressLint("MissingPermission")
    private fun safeDeviceName(device: AudioDeviceInfo): String? {
        return try {
            if (!hasBluetoothConnectPermission()) return null
            device.productName?.toString()?.trim()?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun isBluetoothCommType(type: Int): Boolean {
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && type == AudioDeviceInfo.TYPE_HEARING_AID) return true
        return false
    }

    private fun applyCurrentRouteToSystem() {
        val am = audioManager ?: return
        isApplyingRoute = true
        try {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            am.isMicrophoneMute = currentMuted

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val commDevices = am.availableCommunicationDevices
                val targetDevice = when (currentRoute) {
                    CallAudioRoute.BLUETOOTH -> commDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                            it.type == AudioDeviceInfo.TYPE_HEARING_AID
                    }
                    CallAudioRoute.WIRED_HEADSET -> commDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                            it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                    }
                    CallAudioRoute.EARPIECE -> commDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    }
                    CallAudioRoute.SPEAKER -> commDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                }

                if (targetDevice != null) {
                    val accepted = am.setCommunicationDevice(targetDevice)
                    Log.d(
                        TAG,
                        "setCommunicationDevice(route=$currentRoute, type=${targetDevice.type}) -> $accepted"
                    )
                    if (accepted) {
                        // On API 31+, do NOT toggle deprecated isSpeakerphoneOn after setCommunicationDevice
                        // succeeds, because setSpeakerphoneOn(false) can clear the active Bluetooth device on some ROMs.
                        return
                    }
                }
            }

            // Legacy routing path (API 24..30 or fallback if communication device was not directly exposed)
            @Suppress("DEPRECATION")
            when (currentRoute) {
                CallAudioRoute.BLUETOOTH -> {
                    am.isSpeakerphoneOn = false
                    if (!am.isBluetoothScoOn) {
                        am.startBluetoothSco()
                    }
                    am.isBluetoothScoOn = true
                }
                CallAudioRoute.SPEAKER -> {
                    if (am.isBluetoothScoOn) {
                        am.isBluetoothScoOn = false
                        am.stopBluetoothSco()
                    }
                    am.isSpeakerphoneOn = true
                }
                CallAudioRoute.WIRED_HEADSET,
                CallAudioRoute.EARPIECE -> {
                    if (am.isBluetoothScoOn) {
                        am.isBluetoothScoOn = false
                        am.stopBluetoothSco()
                    }
                    am.isSpeakerphoneOn = false
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "applyCurrentRouteToSystem($currentRoute) failed: ${t.message}")
        } finally {
            mainHandler.postDelayed({ isApplyingRoute = false }, 80L)
        }
    }

    fun release() {
        if (released) return
        released = true
        active = false
        val am = audioManager ?: return

        try {
            am.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Throwable) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val listener = communicationDeviceListener as? AudioManager.OnCommunicationDeviceChangedListener
                if (listener != null) {
                    am.removeOnCommunicationDeviceChangedListener(listener)
                }
            } catch (_: Throwable) {
            }
            communicationDeviceListener = null
            try {
                am.clearCommunicationDevice()
            } catch (_: Throwable) {
            }
        }

        if (scoReceiverRegistered) {
            try {
                appContext.unregisterReceiver(scoAndBluetoothReceiver)
            } catch (_: Throwable) {
            }
            scoReceiverRegistered = false
        }

        try {
            @Suppress("DEPRECATION")
            if (am.isBluetoothScoOn) {
                am.isBluetoothScoOn = false
                am.stopBluetoothSco()
            }
            am.isMicrophoneMute = previousMute
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = previousSpeaker
            am.mode = previousMode
        } catch (_: Throwable) {
        }
    }

    private companion object {
        const val TAG = "CallAudioRouter"
        const val MAX_ROUTE_REASSERTS = 3
    }
}
