package com.chooloo.www.chooloolib.interactor.theme

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.chooloo.www.chooloolib.interactor.theme.ThemesInteractor.ThemeMode
import com.chooloo.www.chooloolib.util.baseobservable.BaseObservable
import com.google.android.material.color.DynamicColors
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemesInteractorImpl @Inject constructor(
    private val uiManager: UiModeManager,
    @ApplicationContext private val context: Context,
) : BaseObservable<ThemesInteractor.Listener>(), ThemesInteractor {
    private var dynamicColorsRegistered = false

    override fun applyThemeMode(themeMode: ThemeMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!dynamicColorsRegistered) {
                DynamicColors.applyToActivitiesIfAvailable(context as Application)
                dynamicColorsRegistered = true
            }
            uiManager.setApplicationNightMode(
                when (themeMode) {
                    ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                    ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                }
            )
        } else {
            AppCompatDelegate.setDefaultNightMode(themeMode.mode)
        }
    }
}
