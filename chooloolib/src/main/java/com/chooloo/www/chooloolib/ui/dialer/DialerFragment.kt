package com.chooloo.www.chooloolib.ui.dialer

import android.os.Bundle
import android.telephony.PhoneNumberFormattingTextWatcher
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_LONG_CLICK
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commitNow
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.interactor.dialog.DialogsInteractor
import com.chooloo.www.chooloolib.interactor.telecom.TelecomInteractor
import com.chooloo.www.chooloolib.ui.contacts.suggestions.ContactsSuggestionsViewState
import com.chooloo.www.chooloolib.ui.dialpad.DialpadFragment
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class DialerFragment @Inject constructor() : DialpadFragment() {
    override val viewState: DialerViewState by activityViewModels()

    private val suggestionsViewState: ContactsSuggestionsViewState by activityViewModels()
    private val _suggestionsFragment by lazy { fragmentFactory.getContactsSuggestionsFragment() }

    @Inject lateinit var telecomInteractor: TelecomInteractor
    @Inject lateinit var dialogs: DialogsInteractor


    override fun onSetup() {
        super.onSetup()
        binding.apply {
            key0.setOnLongClickListener { viewState.onLongKeyClick(key0.char) }
            key1.setOnLongClickListener { viewState.onLongKeyClick(key1.char) }
            labelLongClick(key0, R.string.dialpad_insert_plus)
            labelLongClick(key1, R.string.dialpad_1_letters)

            dialpadButtonDelete.apply {
                setOnClickListener {
                    viewState.onDeleteClick()
                }
                setOnLongClickListener {
                    viewState.onLongDeleteClick()
                }
                labelLongClick(this, R.string.dialpad_clear_number)
            }

            dialpadButtonAddContact.setOnClickListener {
                viewState.onAddContactClick()
            }

            dialpadButtonSim.setOnClickListener {
                viewState.onSimClick()
            }

            dialpadButtonCall.apply {
                visibility = View.VISIBLE
                setOnClickListener { viewState.onCallClick() }
            }

            dialpadEditText.apply {
                setHint(R.string.dialpad_phone_number)
                isClickable = true
                isCursorVisible = true
                isLongClickable = true
                isFocusableInTouchMode = true

                addTextChangedListener(PhoneNumberFormattingTextWatcher())
            }
        }

        viewState.apply {
            text.observe(viewLifecycleOwner) {
                suggestionsViewState.onFilterChanged(it)
            }
            typedNumber.observe(viewLifecycleOwner) {
                it.ifNew?.let(telecomInteractor::handleSpecialChars)
            }

            isSuggestionsVisible.observe(viewLifecycleOwner) {
                if (it && !binding.dialpadSuggestionsScrollView.isVisible) {
                    animationsInteractor.show(binding.dialpadSuggestionsScrollView, true)
                } else if (!it && binding.dialpadSuggestionsScrollView.isVisible) {
                    animationsInteractor.hide(
                        binding.dialpadSuggestionsScrollView,
                        ifVisible = true,
                        true
                    )
                }
            }

            isAddContactButtonVisible.observe(viewLifecycleOwner) {
                if (it && !binding.dialpadButtonAddContact.isVisible) {
                    animationsInteractor.show(binding.dialpadButtonAddContact, true)
                } else if (!it && binding.dialpadButtonAddContact.isVisible) {
                    animationsInteractor.hide(
                        binding.dialpadButtonAddContact,
                        ifVisible = true,
                        false
                    )
                }
            }

            isDeleteButtonVisible.observe(viewLifecycleOwner) {
                if (it && !binding.dialpadButtonDelete.isVisible) {
                    animationsInteractor.show(binding.dialpadButtonDelete, true)
                } else if (!it && binding.dialpadButtonDelete.isVisible) {
                    animationsInteractor.hide(
                        binding.dialpadButtonDelete,
                        ifVisible = true,
                        goneOrInvisible = false
                    )
                }
            }

            // a SIM can only be picked when the device has more than one
            simAccounts.observe(viewLifecycleOwner) {
                binding.dialpadButtonSim.isVisible = it.size > 1
            }

            askForSimEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    val accounts = viewState.simAccounts.value.orEmpty()
                    dialogs.askForChoice(
                        choices = accounts,
                        choiceToString = { sim -> sim.label },
                        titleRes = R.string.hint_sim_account,
                        subtitleRes = R.string.explain_choose_sim_account,
                        selectedChoice = viewState.selectedSim.value,
                        choiceCallback = { sim ->
                            viewState.onSimSelected(sim)
                            true
                        }
                    )
                }
            }

            callNumberEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let { target ->
                    telecomInteractor.callNumber(target.number, target.simAccount)
                }
            }

            callVoicemailEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let { telecomInteractor.callVoicemail() }
            }
        }

        suggestionsViewState.items.observe(viewLifecycleOwner, viewState::onSuggestionsChanged)

        // Intent data is display input only. Never simulate special-code keypresses.
        args.getString(ARG_NUMBER)?.takeIf { it.isNotEmpty() }?.let(viewState::onTextChanged)
        arguments?.remove(ARG_NUMBER)

        // child fragments survive view destruction; adding again would throw
        if (childFragmentManager.findFragmentById(binding.dialpadSuggestionsContainer.id) == null) {
            childFragmentManager.commitNow {
                add(binding.dialpadSuggestionsContainer.id, _suggestionsFragment)
            }
        }
    }

    private fun labelLongClick(view: View, label: Int) {
        ViewCompat.replaceAccessibilityAction(view, ACTION_LONG_CLICK, getString(label)) { target, _ ->
            target.performLongClick()
        }
    }

    companion object {
        private const val ARG_NUMBER = "number"

        fun newInstance(text: String? = null) = DialerFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_NUMBER, text)
            }
        }
    }
}
