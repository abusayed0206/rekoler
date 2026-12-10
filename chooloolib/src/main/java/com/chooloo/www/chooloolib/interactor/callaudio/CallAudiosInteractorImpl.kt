package com.chooloo.www.chooloolib.interactor.callaudio

import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE
import android.os.OutcomeReceiver
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.util.Log
import androidx.annotation.RequiresApi
import com.chooloo.www.chooloolib.api.service.CallService
import com.chooloo.www.chooloolib.interactor.callaudio.CallAudiosInteractor.AudioRoute
import com.chooloo.www.chooloolib.interactor.callaudio.CallAudiosInteractor.AudioRoute.*
import com.chooloo.www.chooloolib.util.baseobservable.BaseObservable
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class CallAudiosInteractorImpl @Inject constructor() :
    BaseObservable<CallAudiosInteractor.Listener>(),
    CallAudiosInteractor {

    private var currentMute: Boolean? = null
    private var currentRoute: AudioRoute? = null
    private var availableRoutes: List<AudioRoute> = emptyList()
    private var availableEndpoints: List<CallEndpoint> = emptyList()

    override var isMuted: Boolean?
        get() = currentMute
        set(value) {
            value?.let { CallService.sInstance?.setMuted(it) }
        }

    override var isSpeakerOn: Boolean?
        get() = currentRoute?.let { it == SPEAKER }
        set(value) {
            if (value == true) {
                audioRoute = SPEAKER
            } else if (value == false && audioRoute != BLUETOOTH) {
                audioRoute = WIRED_OR_EARPIECE
            }
        }

    override var audioRoute: AudioRoute?
        get() = currentRoute
        set(value) {
            val service = CallService.sInstance ?: return
            val route = value ?: return
            if (route == currentRoute) return
            if (SDK_INT >= UPSIDE_DOWN_CAKE) {
                requestEndpoint(service, route)
            } else {
                @Suppress("DEPRECATION")
                service.setAudioRoute(route.route)
            }
        }

    override val supportedAudioRoutes: Array<AudioRoute>
        get() = availableRoutes.toTypedArray()

    override fun entryCallAudioStateChanged(audioState: CallAudioState) {
        availableRoutes = AudioRoute.entries.filter { audioState.supportedRouteMask and it.route == it.route }
        entryMuteStateChanged(audioState.isMuted)
        updateRoute(AudioRoute.fromRoute(audioState.route))
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    override fun entryCallEndpointChanged(endpoint: CallEndpoint) {
        updateRoute(endpoint.toAudioRoute())
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    override fun entryAvailableCallEndpointsChanged(endpoints: List<CallEndpoint>) {
        availableEndpoints = endpoints.toList()
        val routes = endpoints.mapNotNull { it.toAudioRoute() }.toSet()
        availableRoutes = AudioRoute.entries.filter { it in routes }
    }

    override fun entryMuteStateChanged(isMuted: Boolean) {
        if (currentMute == isMuted) return
        currentMute = isMuted
        invokeListeners { it.onMuteChanged(isMuted) }
    }

    override fun resetAudioState() {
        currentMute = null
        currentRoute = null
        availableRoutes = emptyList()
        availableEndpoints = emptyList()
    }

    private fun updateRoute(route: AudioRoute?) {
        if (currentRoute == route) return
        currentRoute = route
        invokeListeners { it.onAudioRouteChanged(route) }
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    internal fun endpointFor(route: AudioRoute): CallEndpoint? =
        if (route == WIRED_OR_EARPIECE) {
            availableEndpoints.firstOrNull { it.endpointType == CallEndpoint.TYPE_WIRED_HEADSET }
                ?: availableEndpoints.firstOrNull { it.endpointType == CallEndpoint.TYPE_EARPIECE }
        } else {
            availableEndpoints.firstOrNull { it.toAudioRoute() == route }
        }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    private fun requestEndpoint(service: CallService, route: AudioRoute) {
        val endpoint = endpointFor(route) ?: return
        service.requestCallEndpointChange(
            endpoint,
            service.mainExecutor,
            object : OutcomeReceiver<Void, CallEndpointException> {
                override fun onResult(result: Void?) = Unit

                override fun onError(error: CallEndpointException) {
                    Log.w("CallAudio", "Telecom rejected the audio route change", error)
                }
            },
        )
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    private fun CallEndpoint.toAudioRoute(): AudioRoute? = when (endpointType) {
        CallEndpoint.TYPE_EARPIECE -> EARPIECE
        CallEndpoint.TYPE_BLUETOOTH -> BLUETOOTH
        CallEndpoint.TYPE_WIRED_HEADSET -> WIRED_HEADSET
        CallEndpoint.TYPE_SPEAKER -> SPEAKER
        else -> null
    }
}
