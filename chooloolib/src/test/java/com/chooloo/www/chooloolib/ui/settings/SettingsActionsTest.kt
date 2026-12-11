package com.chooloo.www.chooloolib.ui.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.chooloo.www.chooloolib.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SettingsActionsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun toggleIdsAreThePreferenceKeys() {
        assertThat(context.getString(R.string.pref_key_animations))
            .isEqualTo(SettingsActions.ANIMATIONS)
        assertThat(context.getString(R.string.pref_key_dialpad_tones))
            .isEqualTo(SettingsActions.DIALPAD_TONES)
        assertThat(context.getString(R.string.pref_key_dialpad_vibrate))
            .isEqualTo(SettingsActions.DIALPAD_VIBRATE)
        assertThat(context.getString(R.string.pref_key_group_recents))
            .isEqualTo(SettingsActions.GROUP_RECENTS)
    }

    @Test
    fun actionIdsAreThePreferenceKeys() {
        assertThat(context.getString(R.string.pref_key_theme_mode))
            .isEqualTo(SettingsActions.THEME_MODE)
        assertThat(context.getString(R.string.pref_key_default_page))
            .isEqualTo(SettingsActions.DEFAULT_PAGE)
        assertThat(context.getString(R.string.pref_key_incoming_call_mode))
            .isEqualTo(SettingsActions.INCOMING_CALL_MODE)
        assertThat(context.getString(R.string.pref_key_manage_blocked))
            .isEqualTo(SettingsActions.MANAGE_BLOCKED)
        assertThat(context.getString(R.string.pref_key_report_bugs))
            .isEqualTo(SettingsActions.REPORT_BUGS)
        assertThat(context.getString(R.string.pref_key_rate))
            .isEqualTo(SettingsActions.RATE)
    }
}
