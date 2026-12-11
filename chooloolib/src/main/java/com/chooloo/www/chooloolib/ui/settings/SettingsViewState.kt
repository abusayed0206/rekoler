package com.chooloo.www.chooloolib.ui.settings

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.interactor.color.ColorsInteractor
import com.chooloo.www.chooloolib.interactor.navigation.NavigationsInteractor
import com.chooloo.www.chooloolib.interactor.preferences.PreferencesInteractor
import com.chooloo.www.chooloolib.interactor.string.StringsInteractor
import com.chooloo.www.chooloolib.interactor.theme.ThemesInteractor
import com.chooloo.www.chooloolib.interactor.theme.ThemesInteractor.ThemeMode
import com.chooloo.www.chooloolib.ui.base.BaseViewState
import com.chooloo.www.chooloolib.util.LiveEvent
import com.chooloo.www.chooloolib.util.MutableLiveEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

@HiltViewModel
open class SettingsViewState @Inject constructor(
    protected val themes: ThemesInteractor,
    protected val colors: ColorsInteractor,
    protected val strings: StringsInteractor,
    protected val navigations: NavigationsInteractor,
    protected val preferences: PreferencesInteractor,
    @ApplicationContext private val context: Context,
) :
    BaseViewState() {

    private val _askForThemeModeEvent = MutableLiveEvent()
    private val _items = MutableLiveData<List<SettingsItem>>()

    val askForThemeModeEvent = _askForThemeModeEvent as LiveEvent
    val items: LiveData<List<SettingsItem>> = _items

    /** (Re)builds the rows; called once the view state is fully built. */
    fun loadItems() {
        _items.value = buildItems()
    }

    protected open fun buildItems(): List<SettingsItem> = listOf(
        SettingsItem.Header(R.string.settings_section_appearance),
        SettingsItem.Action(
            titleRes = R.string.pref_title_theme_mode,
            summary = strings.getString(themeMode.titleRes),
            iconRes = R.drawable.invert_colors,
            action = SettingsActions.THEME_MODE,
        ),
        SettingsItem.Toggle(
            titleRes = R.string.pref_title_animations,
            summary = strings.getString(R.string.summary_animations),
            iconRes = R.drawable.animation,
            action = SettingsActions.ANIMATIONS,
            checked = preferences.isAnimations,
        ),
        SettingsItem.Header(R.string.settings_section_support),
        SettingsItem.Action(
            titleRes = R.string.pref_title_report_bugs,
            summary = strings.getString(R.string.summary_report_bugs),
            iconRes = R.drawable.bug_report,
            action = SettingsActions.REPORT_BUGS,
        ),
        SettingsItem.Action(
            titleRes = R.string.pref_title_rate,
            summary = strings.getString(R.string.summary_rate),
            iconRes = R.drawable.grade,
            action = SettingsActions.RATE,
        ),
        SettingsItem.Action(
            titleRes = R.string.pref_title_email,
            summary = strings.getString(R.string.summary_email),
            iconRes = R.drawable.mail,
            action = SettingsActions.EMAIL,
        ),
        SettingsItem.Header(R.string.settings_section_about),
        SettingsItem.Info(
            titleRes = R.string.settings_about_version,
            summary = versionName(),
        ),
    )

    open fun onSettingsAction(action: String) {
        when (action) {
            SettingsActions.THEME_MODE -> _askForThemeModeEvent.call()
            SettingsActions.REPORT_BUGS -> navigations.reportBug()
            SettingsActions.RATE -> navigations.rateApp()
            SettingsActions.EMAIL -> navigations.sendEmail()
        }
    }

    open fun onSettingsToggle(action: String, checked: Boolean) {
        when (action) {
            SettingsActions.ANIMATIONS -> preferences.isAnimations = checked
        }
    }

    fun onThemeModeResponse(response: ThemeMode) {
        preferences.themeMode = response
        themes.applyThemeMode(response)
        navigations.goToLauncherActivity()
    }

    protected val themeMode get() = preferences.themeMode

    private fun versionName(): String = try {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    } catch (e: PackageManager.NameNotFoundException) {
        ""
    }
}
