package com.chooloo.www.chooloolib.notification

import android.app.Application
import android.app.Notification
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.test.core.app.ApplicationProvider
import com.chooloo.www.chooloolib.data.model.Call
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [31])
class CallNotificationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val notifications = CallNotification(
        calls = mockk(),
        colors = mockk(relaxed = true),
        phones = mockk(),
        strings = mockk { every { getString(any()) } answers { context.getString(firstArg()) } },
        ioScope = CoroutineScope(Dispatchers.Unconfined),
        callAudios = mockk {
            every { isMuted } returns null
            every { isSpeakerOn } returns null
        },
        preferences = mockk {
            every { incomingCallMode } returns PreferencesInteractor.Companion.IncomingCallMode.FULL_SCREEN
        },
        context = context,
        notificationManager = NotificationManagerCompat.from(context)
    )

    @Test
    fun incomingCallUsesNativeStyleWithCallSpecificActionsAndFullScreenIntent() {
        val notification = notifications.buildNotification(call(incoming = true), "Caller")

        assertEquals(Notification.CallStyle::class.java.name, notification.extras.getString(Notification.EXTRA_TEMPLATE))
        assertEquals(
            listOf(CallBroadcastReceiver.ACTION_HANGUP, CallBroadcastReceiver.ACTION_ANSWER),
            requireNotNull(notification.actions).map { shadowOf(requireNotNull(it.actionIntent)).savedIntent.action }
        )
        requireNotNull(notification.actions).forEach {
            assertEquals("call-id", shadowOf(requireNotNull(it.actionIntent)).savedIntent.data?.schemeSpecificPart)
        }
        assertNotNull(notification.fullScreenIntent)
    }

    @Test
    fun ongoingCallUsesNativeStyleWithHangUpAction() {
        val notification = notifications.buildNotification(call(incoming = false), "Caller")

        assertEquals(Notification.CallStyle::class.java.name, notification.extras.getString(Notification.EXTRA_TEMPLATE))
        assertEquals(
            listOf(CallBroadcastReceiver.ACTION_HANGUP),
            requireNotNull(notification.actions).map { shadowOf(requireNotNull(it.actionIntent)).savedIntent.action }
        )
    }

    private fun call(incoming: Boolean): Call = mockk {
        every { id } returns "call-id"
        every { isIncoming } returns incoming
        every { state } returns if (incoming) Call.State.INCOMING else Call.State.ACTIVE
    }
}
