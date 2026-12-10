package com.chooloo.www.chooloolib.interactor.calls

import android.telecom.Call.Details.CAPABILITY_SWAP_CONFERENCE
import com.chooloo.www.chooloolib.data.model.Call
import com.chooloo.www.chooloolib.data.model.Call.State.*
import com.chooloo.www.chooloolib.data.model.CallList
import com.chooloo.www.chooloolib.util.baseobservable.BaseObservable
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallsInteractorImpl @Inject constructor() :
    BaseObservable<CallsInteractor.Listener>(),
    CallsInteractor {

    private val _callList: CallList = CallList()

    override val mainCall: Call?
        get() {
            val calls = _callList.calls.filterNot { it.isInConference }
            return sequenceOf(INCOMING, DIALING, CONNECTING, SELECT_PHONE_ACCOUNT, PULLING_CALL, ACTIVE, HOLDING)
                .firstNotNullOfOrNull { state -> calls.firstOrNull { it.state == state } }
                ?: calls.firstOrNull()
                ?: _callList.getIndex(0)?.let { it.parentCall ?: it }
        }

    override val callsCount: Int
        get() = _callList.size

    override val isMultiCall: Boolean
        get() = _callList.conferenceCalls.size + _callList.nonConferenceCalls.size > 1


    override fun getStateCount(state: Call.State) =
        _callList.getState(state).size

    override fun getFirstState(state: Call.State) =
        _callList.getFirstState(state)

    override fun getCallByTelecomCall(telecomCall: android.telecom.Call) =
        _callList.getByTelecomCall(telecomCall)


    override fun swapCall(callId: String) {
        val call = _callList[callId] ?: return
        val heldCall = _callList.getState(HOLDING).firstOrNull { !it.isInConference }
        if (!call.isCapable(CAPABILITY_SWAP_CONFERENCE) && call.isActive && heldCall != null) {
            heldCall.unHold()
        } else {
            call.swapConference()
        }
    }

    override fun mergeCall(callId: String) {
        _callList[callId]?.merge()
    }

    override fun holdCall(callId: String) {
        _callList[callId]?.hold()
    }

    override fun unHoldCall(callId: String) {
        _callList[callId]?.unHold()
    }

    override fun toggleHold(callId: String) {
        _callList[callId]?.let {
            if (it.isHolding) {
                it.unHold()
            } else {
                it.hold()
            }
        }
    }

    override fun answerCall(callId: String) {
        _callList[callId]?.answer()
    }

    override fun rejectCall(callId: String) {
        _callList[callId]?.reject()
    }

    override fun invokeCallKey(callId: String, c: Char) {
        _callList[callId]?.invokeKey(c)
    }

    @Synchronized
    override fun onCallChanged(call: Call) {
        invokeListeners { l -> l.onCallChanged(call) }

        publishMainCall()
    }

    private fun publishMainCall() {
        val current = mainCall
        if (current != null) {
            invokeListeners { it.onMainCallChanged(current) }
        } else {
            invokeListeners { it.onNoCalls() }
        }
    }


    override fun entryAddCall(call: Call) {
        _callList.update(call)
        call.registerListener(this)
        onCallChanged(call)
    }

    override fun entryRemoveCall(call: Call) {
        _callList.remove(call)
        call.unregisterListener(this)
        call.release()
        publishMainCall()
    }
}