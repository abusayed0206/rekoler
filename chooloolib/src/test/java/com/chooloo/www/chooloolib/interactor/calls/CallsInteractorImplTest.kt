package com.chooloo.www.chooloolib.interactor.calls

import com.chooloo.www.chooloolib.data.model.Call
import com.chooloo.www.chooloolib.data.model.Call.State
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class CallsInteractorImplTest {
    private val interactor = CallsInteractorImpl()
    private var nextId = 0

    private fun call(state: State, parent: Call? = null) = mockk<Call>(relaxed = true) {
        every { id } returns "c${nextId++}"
        every { this@mockk.state } returns state
        every { parentCall } returns parent
        every { isInConference } returns (parent != null)
    }

    @Test
    fun noCalls() {
        assertThat(interactor.mainCall).isNull()
    }

    @Test
    fun singleCallIsMain() {
        val a = call(State.HOLDING)
        interactor.entryAddCall(a)
        assertThat(interactor.mainCall).isSameInstanceAs(a)
    }

    @Test
    fun conferenceChildResolvesToParent() {
        val parent = call(State.ACTIVE)
        interactor.entryAddCall(call(State.ACTIVE, parent))
        assertThat(interactor.mainCall).isSameInstanceAs(parent)
    }

    @Test
    fun mainCallPriority() {
        val holding = call(State.HOLDING)
        val active = call(State.ACTIVE)
        val incoming = call(State.INCOMING)
        val dialing = call(State.DIALING)
        interactor.entryAddCall(holding)
        interactor.entryAddCall(active)
        assertThat(interactor.mainCall).isSameInstanceAs(active)
        interactor.entryAddCall(incoming)
        assertThat(interactor.mainCall).isSameInstanceAs(incoming)
        interactor.entryAddCall(dialing)
        assertThat(interactor.mainCall).isSameInstanceAs(incoming)
        interactor.entryRemoveCall(incoming)
        assertThat(interactor.mainCall).isSameInstanceAs(dialing)
    }

    @Test
    fun removingForegroundCallPublishesRemainingCall() {
        val active = call(State.ACTIVE)
        val holding = call(State.HOLDING)
        val listener = mockk<CallsInteractor.Listener>(relaxed = true)
        interactor.entryAddCall(holding)
        interactor.entryAddCall(active)
        interactor.registerListener(listener)

        interactor.entryRemoveCall(active)

        verify(exactly = 1) { listener.onMainCallChanged(holding) }
        verify(exactly = 0) { listener.onNoCalls() }
    }

    @Test
    fun foregroundCallChangingStatePublishesOtherCall() {
        val active = call(State.ACTIVE)
        val held = call(State.HOLDING)
        val listener = mockk<CallsInteractor.Listener>(relaxed = true)
        interactor.entryAddCall(active)
        interactor.entryAddCall(held)
        interactor.registerListener(listener)

        every { active.state } returns State.DISCONNECTED
        interactor.onCallChanged(active)

        verify(exactly = 1) { listener.onMainCallChanged(held) }
    }

    @Test
    fun selectingPhoneAccountTakesFocusFromActiveCall() {
        interactor.entryAddCall(call(State.ACTIVE))
        val selecting = call(State.SELECT_PHONE_ACCOUNT)
        interactor.entryAddCall(selecting)

        assertThat(interactor.mainCall).isSameInstanceAs(selecting)
    }

    @Test
    fun removeReleasesCallAndReportsNoCalls() {
        val a = call(State.ACTIVE)
        val listener = mockk<CallsInteractor.Listener>(relaxed = true)
        interactor.registerListener(listener)
        interactor.entryAddCall(a)
        interactor.entryRemoveCall(a)
        verify { a.release() }
        verify { listener.onNoCalls() }
        assertThat(interactor.mainCall).isNull()
    }
}
