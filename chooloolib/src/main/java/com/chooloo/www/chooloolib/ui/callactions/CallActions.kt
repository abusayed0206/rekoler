package com.chooloo.www.chooloolib.ui.callactions

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.recyclerview.widget.GridLayoutManager
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.adapter.CallActionsAdapter
import com.chooloo.www.chooloolib.databinding.CallActionsBinding


class CallActions : FrameLayout {
    private var _callActionsListener: CallActionsListener? = null
    private val _adapter = CallActionsAdapter {
        when (it.idRes) {
            R.string.call_action_id_hold -> _callActionsListener?.onHoldClick()
            R.string.call_action_id_mute -> _callActionsListener?.onMuteClick()
            R.string.call_action_id_swap -> _callActionsListener?.onSwapClick()
            R.string.call_action_id_add -> _callActionsListener?.onAddCallClick()
            R.string.call_action_id_merge -> _callActionsListener?.onMergeClick()
            R.string.call_action_id_keypad -> _callActionsListener?.onKeypadClick()
            R.string.call_action_id_speaker -> _callActionsListener?.onSpeakerClick()
        }
    }

    constructor(context: Context) : this(context, null)
    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context,
        attrs,
        defStyleAttr
    ) {
        CallActionsBinding.inflate(LayoutInflater.from(context), this, true).root.apply {
            layoutManager = GridLayoutManager(context, CallActionsAdapter.GRID_SPANS).apply {
                spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                    override fun getSpanSize(position: Int) = _adapter.spanSize(position)
                }
            }
            adapter = _adapter
            itemAnimator = null
        }
    }

    var isHoldActivated: Boolean
        get() = callActionHold.isActivated
        set(value) = callActionHold.updateActivated(value)

    var isMuteActivated: Boolean
        get() = callActionMute.isActivated
        set(value) = callActionMute.updateActivated(value)

    var isSpeakerActivated: Boolean
        get() = callActionSpeaker.isActivated
        set(value) = callActionSpeaker.updateActivated(value)

    var isBluetoothActivated: Boolean
        get() = callActionSpeaker.tempIconRes != null
        set(value) {
            callActionSpeaker.tempIconRes = R.drawable.bluetooth_searching.takeIf { value }
            _adapter.updateAction(callActionSpeaker)
        }

    var isHoldEnabled: Boolean
        get() = callActionHold.isEnabled
        set(value) = callActionHold.updateEnabled(value)

    var isMuteEnabled: Boolean
        get() = callActionMute.isEnabled
        set(value) = callActionMute.updateEnabled(value)

    var isSwapEnabled: Boolean
        get() = callActionSwap.isEnabled
        set(value) = callActionSwap.updateEnabled(value)

    var isMergeEnabled: Boolean
        get() = callActionMerge.isEnabled
        set(value) = callActionMerge.updateEnabled(value)

    var isSpeakerEnabled: Boolean
        get() = callActionSpeaker.isEnabled
        set(value) = callActionSpeaker.updateEnabled(value)

    private fun CallAction.updateActivated(value: Boolean) {
        if (isActivated == value) return
        isActivated = value
        _adapter.updateAction(this)
    }

    private fun CallAction.updateEnabled(value: Boolean) {
        if (isEnabled == value) return
        isEnabled = value
        _adapter.updateAction(this)
    }

    fun showSingleCallUI() {
        // A half-width spacer centers the two controls in the second row.
        _adapter.showActions(
            listOf(
                callActionMute, callActionKeypad, callActionSpeaker,
                null, callActionAdd, callActionHold,
            ),
            spacerSpanSize = 1,
        )
    }

    fun showMultiCallUI() {
        // A full-width cell centers the remaining control in the third row.
        _adapter.showActions(
            listOf(
                callActionMute, callActionKeypad, callActionSpeaker,
                callActionAdd, callActionHold, callActionSwap,
                null, callActionMerge,
            ),
            spacerSpanSize = 2,
        )
    }

    fun setCallActionsListener(callActionsListener: CallActionsListener?) {
        _callActionsListener = callActionsListener
    }

    interface CallActionsListener {
        fun onHoldClick()
        fun onMuteClick()
        fun onSwapClick()
        fun onMergeClick()
        fun onKeypadClick()
        fun onSpeakerClick()
        fun onAddCallClick()
    }

    private val callActionKeypad by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.dialpad
            override val idRes = R.string.call_action_id_keypad
            override val labelRes = R.string.call_action_keypad
        }
    }

    private val callActionAdd by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.add
            override val idRes = R.string.call_action_id_add
            override val labelRes = R.string.call_action_add
        }
    }

    private val callActionMute by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.mic
            override val checkedIconRes = R.drawable.mic_off
            override val idRes = R.string.call_action_id_mute
            override val labelRes = R.string.call_action_mute
            override val activatedLabelRes = R.string.call_action_unmute
        }
    }
    private val callActionSpeaker by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.volume_down
            override val checkedIconRes = R.drawable.volume_up
            override val idRes = R.string.call_action_id_speaker
            override val labelRes = R.string.call_action_speaker
            override val activatedLabelRes = R.string.call_action_speaker_off
        }
    }

    private val callActionHold by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.pause
            override val idRes = R.string.call_action_id_hold
            override val labelRes = R.string.call_action_hold
            override val activatedLabelRes = R.string.call_action_unhold
            override val checkedIconRes = R.drawable.play_arrow
        }
    }

    private val callActionMerge by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.call_merge
            override val idRes = R.string.call_action_id_merge
            override val labelRes = R.string.call_action_merge
        }
    }

    private val callActionSwap by lazy {
        object : CallAction() {
            override val iconRes = R.drawable.swap_calls
            override val idRes = R.string.call_action_id_swap
            override val labelRes = R.string.call_action_swap
        }
    }
}