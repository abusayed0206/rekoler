package com.chooloo.www.chooloolib.ui.dialer

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipboardManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.chooloo.www.chooloolib.data.model.ContactAccount
import com.chooloo.www.chooloolib.data.model.SimAccount
import com.chooloo.www.chooloolib.interactor.audio.AudiosInteractor
import com.chooloo.www.chooloolib.interactor.navigation.NavigationsInteractor
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor
import com.chooloo.www.chooloolib.interactor.recents.RecentsInteractor
import com.chooloo.www.chooloolib.interactor.sim.SimsInteractor
import com.chooloo.www.chooloolib.ui.dialpad.DialpadViewState
import com.chooloo.www.chooloolib.util.DataLiveEvent
import com.chooloo.www.chooloolib.util.LiveEvent
import com.chooloo.www.chooloolib.util.MutableDataLiveEvent
import com.chooloo.www.chooloolib.util.MutableLiveEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DialerViewState @Inject constructor(
    audios: AudiosInteractor,
    preferences: PreferencesInteractor,
    clipboardManager: ClipboardManager,
    permissions: PermissionsInteractor,
    private val recents: RecentsInteractor,
    private val navigations: NavigationsInteractor,
    private val sims: SimsInteractor,
    private val permissionsInteractor: PermissionsInteractor,
) :
    DialpadViewState(permissions, audios, preferences, clipboardManager) {

    override val requiredPermissions = listOf(Manifest.permission.CALL_PHONE)

    private val _isSuggestionsVisible = MutableLiveData(false)
    private val _isDeleteButtonVisible = MutableLiveData<Boolean>()
    private val _isAddContactButtonVisible = MutableLiveData<Boolean>()
    private val _callVoicemailEvent = MutableLiveEvent()
    private val _callNumberEvent = MutableDataLiveEvent<CallTarget>()
    private val _simAccounts = MutableLiveData<List<SimAccount>>(emptyList())
    private val _selectedSim = MutableLiveData<SimAccount?>(null)
    private val _askForSimEvent = MutableLiveEvent()

    val isSuggestionsVisible = _isSuggestionsVisible as MutableLiveData<Boolean>
    val isDeleteButtonVisible = _isDeleteButtonVisible as MutableLiveData<Boolean>
    val isAddContactButtonVisible = _isAddContactButtonVisible as MutableLiveData<Boolean>
    val callVoicemailEvent = _callVoicemailEvent as LiveEvent
    val callNumberEvent = _callNumberEvent as DataLiveEvent<CallTarget>
    val simAccounts: LiveData<List<SimAccount>> = _simAccounts
    val selectedSim: LiveData<SimAccount?> = _selectedSim
    val askForSimEvent = _askForSimEvent as LiveEvent


    private val _typedNumber = MutableDataLiveEvent<String>()
    val typedNumber: DataLiveEvent<String> = _typedNumber

    override fun onCharClick(char: Char) {
        super.onCharClick(char)
        _typedNumber.call(text.value.orEmpty())
    }

    override fun attach() {
        super.attach()
        // This ViewState is activity-scoped. Only an explicit choice overrides Telecom.
        _selectedSim.value = null
        loadSimAccounts()
    }

    /** SIMs are only offered when the device really has more than one to choose from. */
    @SuppressLint("MissingPermission") // guarded by the permission check below
    private fun loadSimAccounts() {
        viewModelScope.launch {
            val accounts = if (permissionsInteractor.hasSelfPermission(Manifest.permission.READ_PHONE_STATE)) {
                runCatching { sims.getSimAccounts() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            _simAccounts.value = accounts
        }
    }

    fun onLongKeyClick(char: Char) = when (char) {
        '0' -> {
            onTextChanged(text.value + "+")
            true
        }
        '1' -> {
            _callVoicemailEvent.call()
            true
        }
        else -> false
    }

    override fun onTextChanged(text: String) {
        isDeleteButtonVisible.value = text.isNotEmpty()
        isAddContactButtonVisible.value = text.isNotEmpty()
        if (text.isEmpty()) isSuggestionsVisible.value = false
        super.onTextChanged(text)
    }

    fun onDeleteClick() {
        _text.value?.dropLast(1)?.let(this::onTextChanged)
    }

    fun onLongDeleteClick(): Boolean {
        onTextChanged("")
        _text.value = ""
        return true
    }

    fun onCallClick() {
        if (text.value?.isEmpty() == true) {
            if (!permissionsInteractor.hasSelfPermission(Manifest.permission.READ_CALL_LOG)) return
            _text.value = try {
                recents.getLastOutgoingCall()
            } catch (_: SecurityException) {
                // The provider can deny access even after the permission check.
                return
            }
        } else {
            _text.value?.let { _callNumberEvent.call(CallTarget(it, _selectedSim.value)) }
            _selectedSim.value = null
            onFinish()
        }
    }

    fun onAddContactClick() {
        _text.value?.let(navigations::addContact)
    }

    fun onSimClick() {
        _askForSimEvent.call()
    }

    fun onSimSelected(simAccount: SimAccount) {
        _selectedSim.value = simAccount
    }

    fun onSuggestionsChanged(contacts: List<ContactAccount>) {
        isSuggestionsVisible.value = contacts.isNotEmpty() && _text.value?.isNotEmpty() == true
    }

    /** The number to call and the SIM to call it with. */
    data class CallTarget(val number: String, val simAccount: SimAccount?)
}
