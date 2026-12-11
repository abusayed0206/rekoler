package com.chooloo.www.chooloolib.ui.dialer

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.chooloo.www.chooloolib.data.model.SimAccount
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.interactor.sim.SimsInteractor
import com.chooloo.www.chooloolib.interactor.recents.RecentsInteractor
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DialerViewStateTest {
    @get:Rule val executor = InstantTaskExecutorRule()

    @Test
    fun onlyAKeypressRequestsSpecialCodeHandling() {
        val state = DialerViewState(
            mockk(), mockk(relaxed = true), mockk(), mockk(), mockk(), mockk(), mockk(), mockk()
        )
        state.onTextChanged("*0490#")
        assertNull(state.typedNumber.value)
        state.onTextChanged("0490")
        state.onCharClick('#')
        assertEquals("0490#", state.typedNumber.value?.ifNew)
    }

    @Test
    fun redialKeepsTheDialpadEmptyWhenCallLogAccessIsDenied() {
        val permissions = mockk<PermissionsInteractor>()
        val recents = mockk<RecentsInteractor>()
        val state = DialerViewState(
            mockk(), mockk(), mockk(), permissions, recents, mockk(), mockk(), permissions
        )
        every { permissions.hasSelfPermission(android.Manifest.permission.READ_CALL_LOG) } returns false
        state.onCallClick()
        assertEquals("", state.text.value)

        every { permissions.hasSelfPermission(android.Manifest.permission.READ_CALL_LOG) } returns true
        every { recents.getLastOutgoingCall() } throws SecurityException()
        state.onCallClick()
        assertEquals("", state.text.value)
        assertNull(state.callNumberEvent.value)
    }

    @Test
    fun onlyAnExplicitChoiceOverridesTelecomForOneCall() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            val first = mockk<SimAccount>()
            val sims = mockk<SimsInteractor>()
            coEvery { sims.getSimAccounts() } returns listOf(first, mockk<SimAccount>())
            val permissions = mockk<PermissionsInteractor>()
            every { permissions.hasSelfPermission(any()) } returns true
            val state = DialerViewState(
                mockk(), mockk(), mockk(), permissions, mockk(), mockk(), sims, permissions
            )
            state.attach()
            state.onTextChanged("0490")
            fun dial(): SimAccount? {
                state.onCallClick()
                return requireNotNull(state.callNumberEvent.value?.ifNew).simAccount
            }
            assertNull(dial())
            state.onSimSelected(first)
            assertSame(first, dial())
            assertNull(dial())
        } finally {
            Dispatchers.resetMain()
        }
    }
}
