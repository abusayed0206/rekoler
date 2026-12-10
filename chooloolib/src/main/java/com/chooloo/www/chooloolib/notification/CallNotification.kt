package com.chooloo.www.chooloolib.notification

import android.app.Notification
import android.app.Notification.CATEGORY_CALL
import android.app.NotificationManager.IMPORTANCE_DEFAULT
import android.app.NotificationManager.IMPORTANCE_HIGH
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.content.Context
import android.content.Intent
import android.content.Intent.*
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


    private fun action(call: Call, action: String, icon: Int, label: Int): NotificationCompat.Action {
        val intent = Intent(context, CallBroadcastReceiver::class.java).apply {
            this.action = action
            data = Uri.fromParts("koler-call", call.id, null)
        }
        val pendingIntent = PendingIntent.getBroadcast(context, 0, intent, FLAG_IMMUTABLE)
        return NotificationCompat.Action(icon, strings.getString(label), pendingIntent)
    }

    private fun buildNotification(call: Call, title: String?): Notification {
        val channel = if (call.isIncoming) _channelImportanceHigh else _channelImportanceLow
        val builder = NotificationCompat.Builder(context, channel.id)
            .setWhen(0)
            .setOngoing(true)
            .setColorized(true)
            .setPriority(PRIORITY)
            .setOnlyAlertOnce(true)
            .setCategory(CATEGORY_CALL)
            .setContentTitle(title)
            .setSmallIcon(R.drawable.icon_full_144)
            .setContentIntent(_contentPendingIntent)
            .setColor(colors.getAttrColor(MaterialR.attr.colorSecondary))
            .setContentText(strings.getString(call.state.stringRes))

        if (call.state !in arrayOf(DISCONNECTED, DISCONNECTING)) {
            builder.addAction(action(call, ACTION_HANGUP, R.drawable.call_end, R.string.action_hangup))
        }

        if (call.isIncoming) {
            if (!CallService.sIsActivityActive && preferences.incomingCallMode == IncomingCallMode.FULL_SCREEN) {
                builder.setFullScreenIntent(_contentPendingIntent, true)
            }
            builder.addAction(action(call, ACTION_ANSWER, R.drawable.call, R.string.action_answer))
        } else if (call.state !in arrayOf(DISCONNECTED, DISCONNECTING)) {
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
    fun attach() {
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
        postedNotificationId?.let(notificationManager::cancel)
        postedNotificationId = null
    }

    fun canNotify(): Boolean = notificationManager.areNotificationsEnabled()

    private fun refresh() {
        val call = _call ?: return
        _showJob?.cancel()
        if (!canNotify()) return
        val number = call.number
        val title = if (call.isConference) strings.getString(R.string.conference) else number
        val id = if (call.isIncoming) INCOMING_ID else ID
        postedNotificationId?.takeIf { it != id }?.let(notificationManager::cancel)
        postedNotificationId = id
        notificationManager.notify(id, buildNotification(call, title))
        if (call.isConference) return
        _showJob = ioScope.launch {
            val caller = phones.lookupAccount(number)?.displayString
            withContext(Dispatchers.Main) {
                if (_call === call && caller != null && caller != title && canNotify()) {
                    notificationManager.notify(id, buildNotification(call, caller))
                }
            }
        }
    }


    companion object {
        const val ID = 420
        private const val INCOMING_ID = 421
        const val PRIORITY = NotificationCompat.PRIORITY_HIGH
        const val CHANNEL_ID_PRIORITY_LOW = "cnc_priority_low"
        const val CHANNEL_ID_PRIORITY_HIGH = "cnc_priority_high"
    }
}