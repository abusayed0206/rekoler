package com.chooloo.www.koler.ui.settings

import android.Manifest
import android.content.Context
import com.chooloo.www.chooloolib.interactor.color.ColorsInteractor
import com.chooloo.www.chooloolib.interactor.navigation.NavigationsInteractor
import com.chooloo.www.chooloolib.interactor.permission.PermissionsInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor.Companion.IncomingCallMode
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor.Companion.Page
import com.chooloo.www.chooloolib.interactor.recents.RecentsInteractor
import com.chooloo.www.chooloolib.interactor.string.StringsInteractor
import com.chooloo.www.chooloolib.interactor.theme.ThemesInteractor
import com.chooloo.www.chooloolib.ui.settings.SettingsActions
import com.chooloo.www.chooloolib.ui.settings.SettingsItem
import com.chooloo.www.chooloolib.ui.settings.SettingsViewState
import com.chooloo.www.chooloolib.util.LiveEvent
import com.chooloo.www.chooloolib.util.MutableLiveEvent
import com.chooloo.www.koler.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import com.chooloo.www.chooloolib.R as ChoolooR

@HiltViewModel
class SettingsViewState @Inject constructor(
    colors: ColorsInteractor,
    themes: ThemesInteractor,
    strings: StringsInteractor,
    navigations: NavigationsInteractor,
    preferences: PreferencesInteractor,
    private val recents: RecentsInteractor,
    private val permissions: PermissionsInteractor,
    @ApplicationContext context: Context,
) :
    SettingsViewState(themes, colors, strings, navigations, preferences, context) {

    private val _askForDefaultPageEvent = MutableLiveEvent()
    private val _askForIncomingCallModeEvent = MutableLiveEvent()
    private val _clearRecentsEvent = MutableLiveEvent()

    val askForDefaultPageEvent = _askForDefaultPageEvent as LiveEvent
    val askForIncomingCallModeEvent = _askForIncomingCallModeEvent as LiveEvent
    val clearRecentsEvent = _clearRecentsEvent as LiveEvent

    override fun buildItems(): List<SettingsItem> = listOf(
        SettingsItem.Header(R.string.settings_section_dialpad),
        SettingsItem.Toggle(
            titleRes = R.string.pref_title_dialpad_tones,
            summary = strings.getString(R.string.summary_dialpad_tones),
            iconRes = ChoolooR.drawable.music_note,
            action = SettingsActions.DIALPAD_TONES,
            checked = preferences.isDialpadTones,
        ),
        SettingsItem.Toggle(
            titleRes = R.string.pref_title_dialpad_vibrate,
            summary = strings.getString(R.string.summary_dialpad_vibrate),
            iconRes = ChoolooR.drawable.vibration,
            action = SettingsActions.DIALPAD_VIBRATE,
            checked = preferences.isDialpadVibrate,
        ),
        SettingsItem.Header(R.string.settings_section_calls),
        SettingsItem.Toggle(
            titleRes = R.string.pref_title_group_recents,
            summary = strings.getString(R.string.summary_group_recents),
            iconRes = ChoolooR.drawable.recent_actors,
            action = SettingsActions.GROUP_RECENTS,
            checked = preferences.isGroupRecents,
        ),
        SettingsItem.Action(
            titleRes = ChoolooR.string.action_clear_recents,
            summary = strings.getString(R.string.summary_clear_recents),
            iconRes = ChoolooR.drawable.delete,
            action = SettingsActions.CLEAR_RECENTS,
        ),
        SettingsItem.Action(
            titleRes = R.string.pref_title_incoming_call_mode,
            summary = strings.getString(preferences.incomingCallMode.titleRes),
            iconRes = ChoolooR.drawable.phone_msg,
            action = SettingsActions.INCOMING_CALL_MODE,
        ),
        SettingsItem.Action(
            titleRes = R.string.pref_title_default_page,
            summary = strings.getString(preferences.defaultPage.titleRes),
            iconRes = ChoolooR.drawable.view_carousel,
            action = SettingsActions.DEFAULT_PAGE,
        ),
        SettingsItem.Action(
            titleRes = ChoolooR.string.pref_title_manage_blocked,
            summary = strings.getString(R.string.summary_manage_blocked),
            iconRes = ChoolooR.drawable.block,
            action = SettingsActions.MANAGE_BLOCKED,
        ),
    ) + super.buildItems()

    override fun onSettingsAction(action: String) {
        when (action) {
            SettingsActions.DEFAULT_PAGE -> _askForDefaultPageEvent.call()
            SettingsActions.INCOMING_CALL_MODE -> _askForIncomingCallModeEvent.call()
            SettingsActions.CLEAR_RECENTS -> _clearRecentsEvent.call()
            SettingsActions.MANAGE_BLOCKED -> navigations.manageBlockedNumber()
            else -> super.onSettingsAction(action)
        }
    }

    override fun onSettingsToggle(action: String, checked: Boolean) {
        when (action) {
            SettingsActions.DIALPAD_TONES -> preferences.isDialpadTones = checked
            SettingsActions.DIALPAD_VIBRATE -> preferences.isDialpadVibrate = checked
            SettingsActions.GROUP_RECENTS -> {
                preferences.isGroupRecents = checked
                // the recents list is built on start, so the app has to come back up
                navigations.goToLauncherActivity()
            }
            else -> super.onSettingsToggle(action, checked)
        }
    }

    fun onDefaultPageResponse(response: Page) {
        preferences.defaultPage = response
    }

    fun onIncomingCallModeResponse(response: IncomingCallMode) {
        preferences.incomingCallMode = response
    }

    fun onClearRecents() {
        permissions.runWithPermissions(arrayOf(Manifest.permission.WRITE_CALL_LOG), {
            recents.deleteAllRecents()
            onFinish()
        }, {
            onError(ChoolooR.string.error_no_permissions_edit_call_log)
        })
    }
}
