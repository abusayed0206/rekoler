package com.chooloo.www.koler.ui.main

import android.content.Intent
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor
import com.chooloo.www.chooloolib.ui.base.BaseViewState
import com.chooloo.www.chooloolib.util.DataLiveEvent
import com.chooloo.www.chooloolib.util.LiveEvent
import com.chooloo.www.chooloolib.util.MutableDataLiveEvent
import com.chooloo.www.chooloolib.util.MutableLiveEvent
import com.chooloo.www.chooloolib.util.PhoneNumberUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainViewState @Inject constructor(
    private val permissions: PermissionsInteractor,
    private val preferences: PreferencesInteractor,
) :
    BaseViewState() {

    private val _currentPageIndex = MutableLiveData(0)
    private val _showMenuEvent = MutableLiveEvent()
    private val _showDialerEvent = MutableDataLiveEvent<String>()

    val currentPageIndex = _currentPageIndex as LiveData<Int>
    val showMenuEvent = _showMenuEvent as LiveEvent
    val showDialerEvent = _showDialerEvent as DataLiveEvent<String>


    override fun attach() {
        super.attach()
        permissions.checkDefaultDialer {}
        _currentPageIndex.value = preferences.defaultPage.index
    }

    fun onMenuClick() {
        _showMenuEvent.call()
    }

    fun onDialpadFabClick() {
        _showDialerEvent.call("")
    }

    fun onViewIntent(intent: Intent) {
        try {
            // URLDecoder would turn a literal "+" into a space (#534/#562)
            _showDialerEvent.call(PhoneNumberUtils.numberFromTelUri(intent.data))
        } catch (e: Exception) {
            onError(com.chooloo.www.chooloolib.R.string.error_couldnt_get_number_from_intent)
        }
    }

    fun onPageSelected(pageIndex: Int) {
        _currentPageIndex.value = pageIndex
    }
}
