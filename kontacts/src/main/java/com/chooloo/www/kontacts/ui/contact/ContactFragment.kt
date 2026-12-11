package com.chooloo.www.kontacts.ui.contact

import android.Manifest.permission.READ_CONTACTS
import android.Manifest.permission.WRITE_CONTACTS
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.interactor.dialog.DialogsInteractor
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import android.os.Bundle
import androidx.fragment.app.viewModels
import androidx.fragment.app.commit
import com.chooloo.www.chooloolib.interactor.prompt.PromptsInteractor
import com.chooloo.www.chooloolib.interactor.telecom.TelecomInteractor
import com.chooloo.www.chooloolib.ui.base.BaseFragment
import com.chooloo.www.kontacts.databinding.ContactBinding
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class ContactFragment : BaseFragment<ContactViewState>() {
    override val contentView by viewLazy { binding.root }
    override val viewState: ContactViewState by viewModels()

    private val binding by viewLazy { ContactBinding.inflate(layoutInflater) }

    @Inject
    lateinit var prompts: PromptsInteractor

    @Inject
    lateinit var telecomInteractor: TelecomInteractor


    @Inject lateinit var permissions: PermissionsInteractor
    @Inject lateinit var dialogs: DialogsInteractor

    override fun onSetup() {
        if (!permissions.hasSelfPermission(READ_CONTACTS)) {
            viewState.onError(R.string.error_no_permissions_contacts)
            viewState.onFinish()
            return
        }
        viewState.apply {
            contactId.observe(viewLifecycleOwner, ::setRawContactsFragment)

            callEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let(telecomInteractor::callNumber)
            }

            contactName.observe(viewLifecycleOwner) {
                binding.contactName.text = it
            }

            contactImage.observe(viewLifecycleOwner) {
                binding.contactImage.setImageURI(it)
            }

            showHistoryEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    prompts.showFragment(fragmentFactory.getRecentsFragment(it))
                }
            }
        }

        binding.apply {
            contactButtonSms.setOnClickListener { viewState.onSmsClick() }
            contactButtonEdit.setOnClickListener { viewState.onEditClick() }
            contactButtonDelete.contentDescription = getString(R.string.action_delete_contact)
            contactButtonDelete.setOnClickListener {
                val state = viewState
                dialogs.askForValidation(R.string.explain_delete_contact) { confirmed ->
                    if (confirmed && isAdded) {
                        permissions.runWithPermissions(WRITE_CONTACTS) { granted ->
                            if (granted && isAdded) state.onDeleteClick()
                        }
                    }
                }
            }
            contactButtonHistory.setOnClickListener { viewState.onHistoryClick() }
            contactButtonWhatsapp.setOnClickListener { viewState.onWhatsappClick() }
        }

        arguments?.getLong(ARG_CONTACT_ID)?.let { viewState.onContactId(it) }
    }

    private fun setRawContactsFragment(contactId: Long) {
        val accountsFragment = fragmentFactory.getAccountsFragment(contactId)
        childFragmentManager.commit {
            replace(binding.contactPhonesContainer.id, accountsFragment)
        }
    }

    companion object {
        private const val ARG_CONTACT_ID = "contact_id"

        fun newInstance(contactId: Long) = ContactFragment().apply {
            arguments = Bundle().apply {
                putLong(ARG_CONTACT_ID, contactId)
            }
        }
    }
}