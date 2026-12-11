package com.chooloo.www.chooloolib.notification

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Notification
import android.app.Notification.CATEGORY_CALL
import android.app.NotificationManager
import android.app.NotificationManager.IMPORTANCE_DEFAULT
import android.app.NotificationManager.IMPORTANCE_HIGH
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.content.Context
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES
import android.util.Log
import androidx.core.app.Person
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import android.net.Uri
import android.telecom.Call.Details.CAPABILITY_MUTE
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.chooloo.www.chooloolib.R
import com.google.android.material.R as MaterialR
import com.chooloo.www.chooloolib.api.service.CallService
import com.chooloo.www.chooloolib.data.model.Call
import com.chooloo.www.chooloolib.data.model.Call.State.DISCONNECTED
import com.chooloo.www.chooloolib.data.model.Call.State.DISCONNECTING
import com.chooloo.www.chooloolib.di.module.IoScope
import com.chooloo.www.chooloolib.interactor.callaudio.CallAudiosInteractor
import com.chooloo.www.chooloolib.interactor.calls.CallsInteractor
import com.chooloo.www.chooloolib.interactor.color.ColorsInteractor
import com.chooloo.www.chooloolib.interactor.phoneaccounts.PhonesInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor.Companion.IncomingCallMode
import com.chooloo.www.chooloolib.interactor.string.StringsInteractor
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver.Companion.ACTION_ANSWER
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver.Companion.ACTION_HANGUP
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver.Companion.ACTION_MUTE
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver.Companion.ACTION_SPEAKER
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver.Companion.ACTION_UNMUTE
import com.chooloo.www.chooloolib.receiver.CallBroadcastReceiver.Companion.ACTION_UNSPEAKER
import com.chooloo.www.chooloolib.ui.call.CallActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallNotification @Inject constructor(
    private val calls: CallsInteractor,
    private val colors: ColorsInteractor,
    private val phones: PhonesInteractor,
    private val strings: StringsInteractor,
    @IoScope private val ioScope: CoroutineScope,
    private val callAudios: CallAudiosInteractor,
    private val preferences: PreferencesInteractor,
    @ApplicationContext private val context: Context,
    private val notificationManager: NotificationManagerCompat
) : CallsInteractor.Listener, CallAudiosInteractor.Listener {

    // _call and _showJob are only touched on the main thread (telecom/listener callbacks)
    private var _call: Call? = null
    private var _showJob: Job? = null
    private var postedNotificationId: Int? = null
    private var foregroundNotificationId: Int? = null
    private var service: CallService? = null

    private val _channelImportanceLow by lazy {
        NotificationChannelCompat.Builder(CHANNEL_ID_PRIORITY_LOW, IMPORTANCE_DEFAULT)
            .setName(strings.getString(R.string.call_notification_channel_name))
            .setDescription(strings.getString(R.string.call_notification_channel_description))
            .build()
            .also(notificationManager::createNotificationChannel)
    }

    private val _channelImportanceHigh by lazy {
        NotificationChannelCompat.Builder(CHANNEL_ID_PRIORITY_HIGH, IMPORTANCE_HIGH)
            .setName(strings.getString(R.string.call_notification_channel_name))
            .setDescription(strings.getString(R.string.call_notification_channel_description))
            .build()
            .also(notificationManager::createNotificationChannel)
    }

    private val _contentPendingIntent by lazy {
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, CallActivity::class.java).apply {
                flags = FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_SINGLE_TOP
            },
            FLAG_IMMUTABLE
        )
    }

    override fun onNoCalls() {
        cancel()
    }

    override fun onCallChanged(call: Call) {
    }

    override fun onMainCallChanged(call: Call) {
        _call = call
        refresh()
    }

    override fun onMuteChanged(isMuted: Boolean) {
        refresh()
    }

    override fun onAudioRouteChanged(audioRoute: CallAudiosInteractor.AudioRoute?) {
        refresh()
    }


    private fun actionIntent(call: Call, action: String): PendingIntent {
        val intent = Intent(context, CallBroadcastReceiver::class.java).apply {
            this.action = action
            data = Uri.fromParts("koler-call", call.id, null)
        }
        return PendingIntent.getBroadcast(context, 0, intent, FLAG_IMMUTABLE)
    }

    private fun action(call: Call, action: String, icon: Int, label: Int) =
        NotificationCompat.Action(icon, strings.getString(label), actionIntent(call, action))

    internal fun buildNotification(call: Call, title: String?): Notification {
        val channel = if (call.isIncoming) _channelImportanceHigh else _channelImportanceLow
        val builder = NotificationCompat.Builder(context, channel.id)
            .setWhen(0)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setColorized(true)
            .setPriority(PRIORITY)
            .setOnlyAlertOnce(true)
            .setCategory(CATEGORY_CALL)
            .setContentTitle(title)
            .setSmallIcon(R.drawable.icon_full_144)
            .setContentIntent(_contentPendingIntent)
            .setColor(colors.getAttrColor(MaterialR.attr.colorSecondary))
            .setContentText(strings.getString(call.state.stringRes))

        val person = Person.Builder()
            .setName(title?.takeIf(String::isNotBlank) ?: strings.getString(R.string.recents_unknown_caller))
            .setImportant(true)
            .build()
        val end = actionIntent(call, ACTION_HANGUP)
        if (call.isIncoming) {
            if (!CallService.sIsActivityActive && preferences.incomingCallMode == IncomingCallMode.FULL_SCREEN &&
                canUseFullScreenIntent()
            ) {
                builder.setFullScreenIntent(_contentPendingIntent, true)
            }
            val answer = actionIntent(call, ACTION_ANSWER)
            builder.setStyle(NotificationCompat.CallStyle.forIncomingCall(person, end, answer))
        } else {
            builder.setStyle(NotificationCompat.CallStyle.forOngoingCall(person, end))
            callAudios.isMuted?.let { isMuted ->
                if (call.isCapable(CAPABILITY_MUTE)) {
                    builder.addAction(
                        if (isMuted) action(call, ACTION_UNMUTE, R.drawable.mic_off, R.string.call_action_unmute)
                        else action(call, ACTION_MUTE, R.drawable.mic, R.string.call_action_mute)
                    )
                }
            }

            callAudios.isSpeakerOn?.let { isSpeakerOn ->
                builder.addAction(
                    if (isSpeakerOn) action(call, ACTION_UNSPEAKER, R.drawable.volume_up, R.string.call_action_speaker_off)
                    else action(call, ACTION_SPEAKER, R.drawable.volume_down, R.string.call_action_speaker)
                )
            }
        }

        return builder.build()
    }


    /** Called from CallService.onCreate; stays attached until CallService.onDestroy. */
    fun attach(service: CallService) {
        this.service = service
        calls.registerListener(this)
        callAudios.registerListener(this)
    }

    fun detach() {
        calls.unregisterListener(this)
        callAudios.unregisterListener(this)
        cancel()
    }

    private fun cancel() {
        _call = null
        _showJob?.cancel()
        clearNotification()
    }

    private fun clearNotification() {
        if (foregroundNotificationId != null) {
            service?.let { ServiceCompat.stopForeground(it, ServiceCompat.STOP_FOREGROUND_REMOVE) }
            foregroundNotificationId = null
        }
        postedNotificationId?.let(notificationManager::cancel)
        postedNotificationId = null
    }

    fun canNotifyIncoming(): Boolean = notificationManager.areNotificationsEnabled() &&
        (notificationManager.getNotificationChannelCompat(_channelImportanceHigh.id)?.importance
            ?: IMPORTANCE_HIGH) != NotificationManager.IMPORTANCE_NONE

    private fun canUseFullScreenIntent(): Boolean =
        SDK_INT < VERSION_CODES.UPSIDE_DOWN_CAKE ||
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true

    private fun refresh() {
        val call = _call ?: return
        _showJob?.cancel()
        if (call.state == DISCONNECTED || call.state == DISCONNECTING) {
            clearNotification()
            return
        }
        val number = call.number
        val title = if (call.isConference) strings.getString(R.string.conference) else number
        val id = if (call.isIncoming) INCOMING_ID else ID
        if (postedNotificationId != id) clearNotification()
        post(id, buildNotification(call, title))
        if (call.isConference) return
        _showJob = ioScope.launch {
            val caller = phones.lookupAccount(number)?.displayString
            withContext(Dispatchers.Main) {
                if (_call === call && caller != null && caller != title) {
                    post(id, buildNotification(call, caller))
                }
            }
        }
    }


    private fun post(id: Int, notification: Notification) {
        val callService = service ?: return

        // Telecom binds the service. Promotion can still be rejected if the dialer role
        // changes or the system blocks a background start.
        if (foregroundNotificationId == null) {
            try {
                val type = if (SDK_INT >= VERSION_CODES.Q) FOREGROUND_SERVICE_TYPE_PHONE_CALL else 0
                ServiceCompat.startForeground(callService, id, notification, type)
                foregroundNotificationId = id
                postedNotificationId = id
                return
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Call foreground promotion unavailable", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "Call foreground promotion denied", e)
            }
        }

        if (!notificationManager.areNotificationsEnabled()) return
        if (SDK_INT >= VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) != PERMISSION_GRANTED
        ) return
        try {
            notificationManager.notify(id, notification)
            postedNotificationId = id
        } catch (e: SecurityException) {
            Log.w(TAG, "Call notification permission changed", e)
        }
    }

    companion object {
        private const val TAG = "CallNotification"
        const val ID = 420
        private const val INCOMING_ID = 421
        const val PRIORITY = NotificationCompat.PRIORITY_HIGH
        const val CHANNEL_ID_PRIORITY_LOW = "cnc_priority_low"
        const val CHANNEL_ID_PRIORITY_HIGH = "cnc_priority_high"
    }
}
