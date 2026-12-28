package com.torjanan.tjchatt

import com.torjanan.tjchatt.call.CallAudioRoute
import com.torjanan.tjchatt.call.CallAudioRoutingLogic
import com.torjanan.tjchatt.call.WebRtcCallManager
import org.junit.Assert.assertEquals
import com.google.firebase.Timestamp
import com.torjanan.tjchatt.data.model.CallFreshness
import com.torjanan.tjchatt.data.model.CallSession
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallRoutingAndScreenShareTest {

    @Test
    fun resolveInitialRoute_prioritizesBluetoothEvenOnVideoCalls() {
        val availableWithBt = setOf(
            CallAudioRoute.SPEAKER,
            CallAudioRoute.EARPIECE,
            CallAudioRoute.BLUETOOTH
        )
        assertEquals(
            CallAudioRoute.BLUETOOTH,
            CallAudioRoutingLogic.resolveInitialRoute(availableWithBt, isVideoCall = true)
        )
        assertEquals(
            CallAudioRoute.BLUETOOTH,
            CallAudioRoutingLogic.resolveInitialRoute(availableWithBt, isVideoCall = false)
        )
    }

    @Test
    fun resolveInitialRoute_prioritizesWiredHeadsetOverSpeaker() {
        val availableWithHeadset = setOf(
            CallAudioRoute.SPEAKER,
            CallAudioRoute.WIRED_HEADSET
        )
        assertEquals(
            CallAudioRoute.WIRED_HEADSET,
            CallAudioRoutingLogic.resolveInitialRoute(availableWithHeadset, isVideoCall = true)
        )
    }

    @Test
    fun resolveInitialRoute_usesSpeakerForVideoAndEarpieceForVoiceWithoutExternalAudio() {
        val phoneOnly = setOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER)
        assertEquals(
            CallAudioRoute.SPEAKER,
            CallAudioRoutingLogic.resolveInitialRoute(phoneOnly, isVideoCall = true)
        )
        assertEquals(
            CallAudioRoute.EARPIECE,
            CallAudioRoutingLogic.resolveInitialRoute(phoneOnly, isVideoCall = false)
        )
    }

    @Test
    fun resolveRouteOnDeviceChange_switchesWhenBluetoothConnectsAndFallsBackWhenDisconnected() {
        val beforeBt = setOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER)
        val withBt = setOf(CallAudioRoute.EARPIECE, CallAudioRoute.SPEAKER, CallAudioRoute.BLUETOOTH)

        // Mid-call Bluetooth connection automatically switches from Speaker -> Bluetooth
        assertEquals(
            CallAudioRoute.BLUETOOTH,
            CallAudioRoutingLogic.resolveRouteOnDeviceChange(
                currentRoute = CallAudioRoute.SPEAKER,
                previousAvailable = beforeBt,
                newAvailable = withBt,
                isVideoCall = true
            )
        )

        // User explicitly switched to Speaker while Bluetooth remains connected -> respect Speaker
        assertEquals(
            CallAudioRoute.SPEAKER,
            CallAudioRoutingLogic.resolveRouteOnDeviceChange(
                currentRoute = CallAudioRoute.SPEAKER,
                previousAvailable = withBt,
                newAvailable = withBt,
                isVideoCall = true
            )
        )

        // Bluetooth disconnects while active -> fall back cleanly
        assertEquals(
            CallAudioRoute.SPEAKER,
            CallAudioRoutingLogic.resolveRouteOnDeviceChange(
                currentRoute = CallAudioRoute.BLUETOOTH,
                previousAvailable = withBt,
                newAvailable = beforeBt,
                isVideoCall = true
            )
        )
        assertEquals(
            CallAudioRoute.EARPIECE,
            CallAudioRoutingLogic.resolveRouteOnDeviceChange(
                currentRoute = CallAudioRoute.BLUETOOTH,
                previousAvailable = withBt,
                newAvailable = beforeBt,
                isVideoCall = false
            )
        )
    }

    @Test
    fun nextRoute_cyclesAcrossOrderedAvailableRoutes() {
        val ordered = CallAudioRoutingLogic.orderedRoutes(
            setOf(CallAudioRoute.EARPIECE, CallAudioRoute.BLUETOOTH, CallAudioRoute.SPEAKER)
        )
        assertEquals(
            listOf(CallAudioRoute.BLUETOOTH, CallAudioRoute.SPEAKER, CallAudioRoute.EARPIECE),
            ordered
        )
        assertEquals(CallAudioRoute.SPEAKER, CallAudioRoutingLogic.nextRoute(CallAudioRoute.BLUETOOTH, ordered))
        assertEquals(CallAudioRoute.EARPIECE, CallAudioRoutingLogic.nextRoute(CallAudioRoute.SPEAKER, ordered))
        assertEquals(CallAudioRoute.BLUETOOTH, CallAudioRoutingLogic.nextRoute(CallAudioRoute.EARPIECE, ordered))
    }

    @Test
    fun callFreshness_freshRingingShows_staleGhostHidden() {
        val nowMs = 1_800_000_000_000L
        fun call(status: String, ageMs: Long?) = CallSession(
            id = "call_x",
            callerId = "alice",
            calleeId = "bob",
            status = status,
            createdAt = ageMs?.let { Timestamp((nowMs - it) / 1000, 0) }
        )
        // Fresh ringing (inside the 90s window) is a real incoming call.
        assertTrue(CallFreshness.isFreshRinging(call("ringing", 5_000), nowMs))
        assertTrue(CallFreshness.isFreshRinging(call("ringing", 89_000), nowMs))
        // Ghost ringing (caller never ended it) must not resurface.
        assertFalse(CallFreshness.isFreshRinging(call("ringing", 91_000), nowMs))
        assertTrue(CallFreshness.isStaleRinging(call("ringing", 3_600_000), nowMs))
        // Pending server timestamp estimate counts as fresh, not ghost.
        assertTrue(CallFreshness.isFreshRinging(call("ringing", null), nowMs))
        // Non-ringing states are never "fresh ringing" / stale-ringing.
        assertFalse(CallFreshness.isFreshRinging(call("accepted", 5_000), nowMs))
        assertFalse(CallFreshness.isStaleRinging(call("accepted", 3_600_000), nowMs))
    }

    @Test
    fun computeScreenShareCaptureSize_clampsMaxDimensionAndAlignsTo16() {
        val (portraitW, portraitH) = WebRtcCallManager.computeScreenShareCaptureSize(1080, 2400)
        assertTrue(portraitW in 320..1280)
        assertTrue(portraitH in 320..1280)
        assertEquals(0, portraitW % 16)
        assertEquals(0, portraitH % 16)
        assertTrue(portraitH > portraitW)

        val (landscapeW, landscapeH) = WebRtcCallManager.computeScreenShareCaptureSize(2560, 1440)
        assertEquals(1280, landscapeW)
        assertEquals(720, landscapeH)
        assertEquals(0, landscapeW % 16)
        assertEquals(0, landscapeH % 16)
    }
}
