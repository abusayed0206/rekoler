package com.chooloo.www.chooloolib.api.service

import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.InCallService
import androidx.annotation.RequiresApi
import com.chooloo.www.chooloolib.interactor.callaudio.CallAudiosInteractor
import com.chooloo.www.chooloolib.interactor.calls.CallsInteractor
import com.chooloo.www.chooloolib.data.model.Call
import com.chooloo.www.chooloolib.notification.CallNotification
import com.chooloo.www.chooloolib.data.repository.calls.CallsRepositoryImpl
import com.chooloo.www.chooloolib.ui.call.CallActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CallService : InCallService() {
    @Inject lateinit var callAudios: CallAudiosInteractor
    // concrete type: same @Singleton as the bound CallsRepository, plus its write side
    @Inject lateinit var callsRepository: CallsRepositoryImpl
    @Inject lateinit var callsInteractor: CallsInteractor
    @Inject lateinit var callNotification: CallNotification


    private val serviceCalls = mutableMapOf<android.telecom.Call, Call>()

    override fun onCreate() {
        super.onCreate()
        sInstance = this
        callNotification.attach(this)
    }

    override fun onDestroy() {
        callNotification.detach()
        serviceCalls.values.forEach(::removeCall)
        serviceCalls.clear()
        if (sInstance === this) {
            sInstance = null
            callAudios.resetAudioState()
        }
        super.onDestroy()
    }

    override fun onCallAdded(telecomCall: android.telecom.Call) {
        super.onCallAdded(telecomCall)
        if (telecomCall in serviceCalls) return
        val call = Call.from(telecomCall)
        serviceCalls[telecomCall] = call
        callsRepository.addCall(call)
        callsInteractor.entryAddCall(call)
        if (!sIsActivityActive &&
            (call.isDirectionOutgoing || (call.isIncoming && !callNotification.canNotifyIncoming()))
        ) {
            startCallActivity()
        }
    }


    override fun onCallRemoved(telecomCall: android.telecom.Call) {
        super.onCallRemoved(telecomCall)
        serviceCalls.remove(telecomCall)?.let(::removeCall)
    }

    private fun removeCall(call: Call) {
        callsRepository.removeCall(call)
        callsInteractor.entryRemoveCall(call)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        if (SDK_INT < UPSIDE_DOWN_CAKE) callAudios.entryCallAudioStateChanged(audioState)
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    override fun onCallEndpointChanged(callEndpoint: CallEndpoint) {
        callAudios.entryCallEndpointChanged(callEndpoint)
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    override fun onAvailableCallEndpointsChanged(availableEndpoints: List<CallEndpoint>) {
        callAudios.entryAvailableCallEndpointsChanged(availableEndpoints)
    }

    @RequiresApi(UPSIDE_DOWN_CAKE)
    override fun onMuteStateChanged(isMuted: Boolean) {
        callAudios.entryMuteStateChanged(isMuted)
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        if (callsInteractor.mainCall != null) startCallActivity(showDialpad)
    }

    private fun startCallActivity(showDialpad: Boolean = false) {
        startActivity(Intent(this, CallActivity::class.java).apply {
            addFlags(FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(CallActivity.EXTRA_SHOW_DIALPAD, showDialpad)
        })
    }


    companion object {
        var sIsActivityActive = false
        var sInstance: CallService? = null
    }
}
