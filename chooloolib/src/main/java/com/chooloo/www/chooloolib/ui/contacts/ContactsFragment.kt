package com.chooloo.www.chooloolib.ui.contacts

import androidx.fragment.app.activityViewModels
import com.chooloo.www.chooloolib.adapter.ContactsAdapter
import com.chooloo.www.chooloolib.interactor.prompt.PromptsInteractor
import com.chooloo.www.chooloolib.data.model.ContactAccount
import com.chooloo.www.chooloolib.ui.list.ListFragment
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
open class ContactsFragment @Inject constructor() :
    ListFragment<ContactAccount, ContactsViewState>() {
    override val viewState: ContactsViewState by activityViewModels()

    @Inject lateinit var prompts: PromptsInteractor
    @Inject override lateinit var adapter: ContactsAdapter


    override fun onSetup() {
        super.onSetup()

        viewState.showContactEvent.observe(viewLifecycleOwner) { ev ->
            ev.ifNew?.let {
                // show() commits later, so flush pending commits before checking: a double tap must not stack two cards
                val fragmentManager = requireActivity().supportFragmentManager
                fragmentManager.executePendingTransactions()
                if (fragmentManager.findFragmentByTag(BRIEF_CONTACT_TAG) == null) {
                    prompts.showFragment(fragmentFactory.getBriefContactFragment(it), BRIEF_CONTACT_TAG)
                }
            }
        }
    }

    private companion object {
        const val BRIEF_CONTACT_TAG = "brief_contact"
    }
}