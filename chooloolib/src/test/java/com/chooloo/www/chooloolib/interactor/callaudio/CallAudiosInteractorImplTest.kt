package com.chooloo.www.chooloolib.interactor.callaudio

import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpoint.*
import com.google.common.truth.Truth.assertThat
import com.chooloo.www.chooloolib.interactor.callaudio.CallAudiosInteractor.AudioRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class CallAudiosInteractorImplTest {
    private val interactor = CallAudiosInteractorImpl()
    private val listener = mockk<CallAudiosInteractor.Listener>(relaxed = true)

    private fun state(muted: Boolean, route: Int) = mockk<CallAudioState> {
        every { isMuted } returns muted
        every { supportedRouteMask } returns (CallAudioState.ROUTE_WIRED_OR_EARPIECE or CallAudioState.ROUTE_SPEAKER)
        every { this@mockk.route } returns route
    }

    @Test
    fun firesOnlyWhatChanged() {
        interactor.registerListener(listener)
        interactor.entryCallAudioStateChanged(state(false, AudioRoute.EARPIECE.route))
        verify(exactly = 1) { listener.onMuteChanged(false) }
        verify(exactly = 1) { listener.onAudioRouteChanged(AudioRoute.EARPIECE) }

        interactor.entryCallAudioStateChanged(state(true, AudioRoute.EARPIECE.route))
        verify(exactly = 1) { listener.onMuteChanged(true) }

        interactor.entryCallAudioStateChanged(state(true, AudioRoute.SPEAKER.route))
        verify(exactly = 1) { listener.onAudioRouteChanged(AudioRoute.SPEAKER) }

        assertThat(interactor.isMuted).isTrue()
        assertThat(interactor.isSpeakerOn).isTrue()
        assertThat(interactor.supportedAudioRoutes.asList()).containsExactly(
            AudioRoute.EARPIECE, AudioRoute.WIRED_HEADSET, AudioRoute.WIRED_OR_EARPIECE, AudioRoute.SPEAKER,
        )

        // unchanged values never re-fire: two mute changes, two route changes in total
        verify(exactly = 2) { listener.onMuteChanged(any()) }
        verify(exactly = 2) { listener.onAudioRouteChanged(any()) }
    }

    @Test
    fun modernRouteAndMuteStateFollowTheirOwnTelecomCallbacks() {
        val speaker = endpoint(TYPE_SPEAKER)
        val wired = endpoint(TYPE_WIRED_HEADSET)
        interactor.registerListener(listener)
        interactor.entryAvailableCallEndpointsChanged(listOf(speaker, wired))
        assertThat(interactor.audioRoute).isNull()
        assertThat(interactor.isMuted).isNull()

        interactor.entryCallEndpointChanged(wired)
        interactor.entryMuteStateChanged(true)
        interactor.entryMuteStateChanged(true)
        interactor.entryCallEndpointChanged(wired)
        assertThat(interactor.audioRoute).isEqualTo(AudioRoute.WIRED_HEADSET)
        assertThat(interactor.isMuted).isTrue()
        verify(exactly = 1) { listener.onAudioRouteChanged(AudioRoute.WIRED_HEADSET) }
        verify(exactly = 1) { listener.onMuteChanged(true) }

        interactor.entryCallEndpointChanged(endpoint(TYPE_STREAMING))
        assertThat(interactor.audioRoute).isNull()
        verify(exactly = 1) { listener.onAudioRouteChanged(null) }
    }

    @Test
    fun endpointRequestsUseTheLatestAdvertisedObjectsAndPreferWiredWhenAvailable() {
        val speaker = endpoint(TYPE_SPEAKER)
        val earpiece = endpoint(TYPE_EARPIECE)
        val wired = endpoint(TYPE_WIRED_HEADSET)
        val bluetooth = endpoint(TYPE_BLUETOOTH)
        interactor.entryAvailableCallEndpointsChanged(listOf(earpiece, wired, speaker, bluetooth))
        assertThat(interactor.supportedAudioRoutes.asList()).containsExactly(
            AudioRoute.EARPIECE, AudioRoute.WIRED_HEADSET, AudioRoute.SPEAKER, AudioRoute.BLUETOOTH,
        )
        assertThat(interactor.endpointFor(AudioRoute.WIRED_OR_EARPIECE)).isSameInstanceAs(wired)
        assertThat(interactor.endpointFor(AudioRoute.BLUETOOTH)).isSameInstanceAs(bluetooth)

        interactor.entryAvailableCallEndpointsChanged(listOf(speaker, earpiece))
        assertThat(interactor.endpointFor(AudioRoute.WIRED_OR_EARPIECE)).isSameInstanceAs(earpiece)
        assertThat(interactor.endpointFor(AudioRoute.BLUETOOTH)).isNull()
    }

    @Test
    fun resettingAudioStateClearsThePreviousSession() {
        val speaker = endpoint(TYPE_SPEAKER)
        interactor.entryAvailableCallEndpointsChanged(listOf(speaker))
        interactor.entryCallEndpointChanged(speaker)
        interactor.entryMuteStateChanged(true)

        interactor.resetAudioState()

        assertThat(interactor.audioRoute).isNull()
        assertThat(interactor.isMuted).isNull()
        assertThat(interactor.supportedAudioRoutes.asList()).isEmpty()
        assertThat(interactor.endpointFor(AudioRoute.SPEAKER)).isNull()
    }

    private fun endpoint(type: Int) = mockk<CallEndpoint> {
        every { endpointType } returns type
    }
}
