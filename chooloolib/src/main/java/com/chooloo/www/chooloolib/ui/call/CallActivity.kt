package com.chooloo.www.chooloolib.ui.call

import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.databinding.CallBinding
import com.chooloo.www.chooloolib.di.factory.fragment.FragmentFactory
import com.chooloo.www.chooloolib.interactor.dialog.DialogsInteractor
import com.chooloo.www.chooloolib.interactor.prompt.PromptsInteractor
import com.chooloo.www.chooloolib.interactor.screen.ScreensInteractor
import com.chooloo.www.chooloolib.ui.base.BaseActivity
import com.chooloo.www.chooloolib.ui.call.CallViewState.UIState
import com.chooloo.www.chooloolib.ui.dialpad.DialpadViewState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CallActivity : BaseActivity<CallViewState>() {
    override val contentView by lazy { binding.root }
    override val viewState: CallViewState by viewModels()

    private val dialpadViewState: DialpadViewState by viewModels()
    private val binding by lazy { CallBinding.inflate(layoutInflater) }

    @Inject lateinit var screens: ScreensInteractor
    @Inject lateinit var dialogs: DialogsInteractor
    @Inject lateinit var prompts: PromptsInteractor
    @Inject lateinit var fragmentFactory: FragmentFactory


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ViewCompat.requestApplyInsets(binding.root)
        if (savedInstanceState == null) showRequestedDialpad(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        showRequestedDialpad(intent)
    }

    private fun showRequestedDialpad(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_SHOW_DIALPAD, false)) viewState.onKeypadClick()
    }

    override fun onSetup() {
        screens.showWhenLocked()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }

        viewState.apply {
            name.observe(this@CallActivity) { updateIdentity() }
            number.observe(this@CallActivity) { updateIdentity() }
            avatarInitial.observe(this@CallActivity) {
                binding.callInitial.text = it
                updateAvatarFallback()
            }
            imageURI.observe(this@CallActivity) { updatePhoto() }
            imageRes.observe(this@CallActivity) { updatePhoto() }

            elapsedTime.observe(this@CallActivity) { elapsed ->
                binding.callTimeText.text = elapsed?.let { DateUtils.formatElapsedTime(it / 1000) }
                binding.callTimeText.isVisible = elapsed != null
            }

            bannerText.observe(this@CallActivity) {
                binding.callBanner.text = it
                binding.callBanner.isVisible = !it.isNullOrBlank()
            }

            stateText.observe(this@CallActivity) { binding.callStateText.text = it }

            uiState.observe(this@CallActivity) {
                val incoming = it == UIState.INCOMING
                binding.callAnswerButton.isVisible = incoming
                binding.callDeclineButton.isVisible = incoming
                binding.callRejectButton.isVisible = !incoming
                binding.callActions.isVisible = !incoming
                if (it == UIState.MULTI) binding.callActions.showMultiCallUI()
                else binding.callActions.showSingleCallUI()
            }

            isHoldEnabled.observe(this@CallActivity) {
                binding.callActions.isHoldEnabled = it
            }

            isMuteEnabled.observe(this@CallActivity) {
                binding.callActions.isMuteEnabled = it
            }

            isSwapEnabled.observe(this@CallActivity) {
                binding.callActions.isSwapEnabled = it
            }

            isMergeEnabled.observe(this@CallActivity) {
                binding.callActions.isMergeEnabled = it
            }

            isManageEnabled.observe(this@CallActivity) {
                binding.callManageButton.isVisible = it
            }

            isSpeakerEnabled.observe(this@CallActivity) {
                binding.callActions.isSpeakerEnabled = it
            }

            isMuteActivated.observe(this@CallActivity) {
                binding.callActions.isMuteActivated = it
            }

            isHoldActivated.observe(this@CallActivity) {
                binding.callActions.isHoldActivated = it
            }

            isSpeakerActivated.observe(this@CallActivity) {
                binding.callActions.isSpeakerActivated = it
            }

            isBluetoothActivated.observe(this@CallActivity) {
                binding.callActions.isBluetoothActivated = it
            }

            askForRouteEvent.observe(this@CallActivity) {
                it.ifNew?.let {
                    dialogs.askForRoute {
                        viewState.onAudioRoutePicked(it)
                        true
                    }
                }
            }

            showDialerEvent.observe(this@CallActivity) {
                it.ifNew?.let { prompts.showFragment(fragmentFactory.getDialerFragment()) }
            }

            showDialpadEvent.observe(this@CallActivity) {
                it.ifNew?.let { prompts.showFragment(fragmentFactory.getDialpadFragment()) }
            }

            showCallManagerEvent.observe(this@CallActivity) {
                it.ifNew?.let { prompts.showFragment(fragmentFactory.getCallItemsFragment()) }
            }

            selectPhoneHandleEvent.observe(this@CallActivity) {
                it.ifNew?.let { (callId, accounts) ->
                    dialogs.askForPhoneAccountHandle(accounts) { account ->
                        viewState.onPhoneAccountHandleSelected(callId, account)
                        true
                    }
                }
            }
        }


        binding.apply {
            callActions.setCallActionsListener(viewState)

            callAnswerButton.setOnClickListener {
                viewState.onAnswerClick()
            }

            callDeclineButton.setOnClickListener {
                viewState.onRejectClick()
            }

            callRejectButton.setOnClickListener {
                viewState.onRejectClick()
            }

            callManageButton.setOnClickListener {
                viewState.onManageClick()
            }
        }

        dialpadViewState.char.observe(this) { it.ifNew?.let(viewState::onCharKey) }
    }

    private fun updateIdentity() = binding.run {
        val name = viewState.name.value
        val number = viewState.number.value
        val displayName = name?.takeUnless(String::isBlank)
            ?: getString(R.string.recents_unknown_caller)
        callNameText.text = displayName
        callNumberText.text = number
        callNumberText.isVisible = !number.isNullOrBlank() && number != displayName
    }

    private fun updatePhoto() {
        val uri = viewState.imageURI.value
        val resource = viewState.imageRes.value
        binding.callImage.apply {
            if (uri != null) setImageURI(uri)
            else setImageResource(resource ?: 0)
            isVisible = drawable != null
        }
        updateAvatarFallback()
    }

    private fun updateAvatarFallback() = binding.run {
        val showFallback = !callImage.isVisible
        callInitial.isVisible = showFallback && callInitial.text.isNotEmpty()
        callPersonIcon.isVisible = showFallback && callInitial.text.isEmpty()
    }

    companion object {
        const val EXTRA_SHOW_DIALPAD = "show_dialpad"
    }
}
