package com.chooloo.www.chooloolib.ui.list

import android.Manifest.permission.READ_CONTACTS
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.chooloo.www.chooloolib.data.repository.contacts.ContactsRepository
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.ui.contacts.suggestions.ContactsSuggestionsViewState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ListViewStateTest {
    @get:Rule val executor = InstantTaskExecutorRule()

    @Test
    fun dialerFilterBeforeContactPermissionDoesNotQueryContacts() {
        val permissions = mockk<PermissionsInteractor>()
        every { permissions.hasSelfPermission(READ_CONTACTS) } returns false
        val repository = mockk<ContactsRepository>()
        val state = ContactsSuggestionsViewState(permissions, repository)
        state.onFilterChanged("0490")
        verify(exactly = 0) { repository.getContacts(any()) }
        assertTrue(state.items.value?.isEmpty() == true)
    }
}
