package com.chooloo.www.chooloolib.ui.briefcontact

import android.os.Bundle
import android.view.View.LAYOUT_DIRECTION_LTR
import android.view.View.LAYOUT_DIRECTION_RTL
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commitNow
import androidx.fragment.app.viewModels
import coil3.load
import com.chooloo.www.chooloolib.databinding.BriefContactBinding
import com.chooloo.www.chooloolib.interactor.dialog.DialogsInteractor
import com.chooloo.www.chooloolib.interactor.prompt.PromptsInteractor
import com.chooloo.www.chooloolib.interactor.telecom.TelecomInteractor
import com.chooloo.www.chooloolib.ui.accounts.AccountsViewState
import com.chooloo.www.chooloolib.ui.base.BaseFragment
import com.chooloo.www.chooloolib.ui.briefcontact.menu.BriefContactMenuViewState
import com.chooloo.www.chooloolib.ui.list.LetterAvatar
import com.chooloo.www.chooloolib.ui.phones.PhonesViewState
import com.chooloo.www.chooloolib.util.initials
import com.chooloo.www.chooloolib.util.isRTL
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
open class BriefContactFragment @Inject constructor() : BaseFragment<BriefContactViewState>() {
    override val contentView by viewLazy { binding.root }
    override val viewState: BriefContactViewState by viewModels()

    protected val binding by viewLazy { BriefContactBinding.inflate(layoutInflater) }
    private val phonesViewState: PhonesViewState by activityViewModels()
    private val accountsViewState: AccountsViewState by activityViewModels()
    private val menuViewState: BriefContactMenuViewState by activityViewModels()
    private val phonesFragment by lazy { fragmentFactory.getPhonesFragment(viewState.contactId.value) }
    private val accountsFragment by lazy { fragmentFactory.getAccountsFragment(viewState.contactId.value) }

    @Inject lateinit var prompts: PromptsInteractor
    @Inject lateinit var dialogs: DialogsInteractor
    @Inject lateinit var telecomInteractor: TelecomInteractor


    override fun onSetup() {
        binding.briefContactImage.isVisible = false

        binding.apply {
            briefContactMainActions.apply {
                briefContactButtonMore.setOnClickListener {
                    viewState.onMoreClick()
                }

                briefContactButtonSms.setOnClickListener {
                    viewState.onSmsClick()
                }

                briefContactButtonCall.setOnClickListener {
                    viewState.onCallClick()
                }

                briefContactButtonEdit.setOnClickListener {
                    viewState.onEditClick()
                }
            }
        }

        viewState.apply {
            isFavorite.observe(viewLifecycleOwner) {
                menuViewState.onIsFavorite(it)
                binding.briefContactIconFav.isVisible = it
            }

            contactName.observe(viewLifecycleOwner) {
                binding.briefContactTextName.text = it
                binding.briefContactInitials.text = it?.initials()?.take(1) ?: ""
                LetterAvatar.tint(binding.briefContactInitials, it)
                it?.let(menuViewState::onContactName)
                binding.briefContactNameLayout.layoutDirection =
                    if (it?.isRTL() == true) LAYOUT_DIRECTION_RTL else LAYOUT_DIRECTION_LTR
            }

            contactImage.observe(viewLifecycleOwner) {
                binding.briefContactImage.isVisible = true
                binding.briefContactImage.load(it)
            }

            callEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let(telecomInteractor::callNumber)
            }

            showMoreEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    prompts.showFragment(fragmentFactory.getBriefContactMenuFragment())
                }
            }

            onContactId(args.getLong(ARG_CONTACT_ID))

            menuViewState.apply {
                finishEvent.observe(viewLifecycleOwner) {
                    viewState.onFinish()
                }

                onContactId(args.getLong(ARG_CONTACT_ID))
            }
        }

        childFragmentManager.commitNow {
            replace(binding.briefContactAccountsFragmentContainer.id, accountsFragment)
        }

        childFragmentManager.commitNow {
            replace(binding.briefContactPhonesFragmentContainer.id, phonesFragment)
        }

        accountsViewState.isEmpty.observe(viewLifecycleOwner) {
            binding.briefContactAccountsFragmentContainer.isVisible = !it
        }

        phonesViewState.isEmpty.observe(viewLifecycleOwner) {
            binding.briefContactPhonesFragmentContainer.isVisible = !it
        }
    }


    companion object {
        const val ARG_CONTACT_ID = "contact_id"

        fun newInstance(contactId: Long) = BriefContactFragment().apply {
            arguments = Bundle().apply {
                putLong(ARG_CONTACT_ID, contactId)
            }
        }
    }
}