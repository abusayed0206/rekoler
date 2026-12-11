package com.chooloo.www.chooloolib.interactor.telecom

import android.telecom.TelecomManager
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelecomInteractorImplTest {
    private val telecom = mockk<TelecomManager>()
    private val interactor = TelecomInteractorImpl(telecom, mockk(), mockk())

    @Test
    fun returnsTrueWhenTelecomHandlesMmi() {
        every { telecom.handleMmi("*#21#") } returns true
        assertTrue(interactor.handleMmi("*#21#"))
    }

    @Test
    fun handlesMmiPermissionDenial() {
        every { telecom.handleMmi("*#21#") } throws SecurityException()
        assertFalse(interactor.handleMmi("*#21#"))
    }
}
