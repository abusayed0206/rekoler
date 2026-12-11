package com.chooloo.www.chooloolib.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * A row of the settings screen.
 */
sealed class SettingsItem {
    /** The title of the row. */
    abstract val titleRes: Int

    /** The secondary text shown under the title. */
    open val summary: CharSequence? get() = null

    /** The leading icon of the row. */
    open val iconRes: Int? get() = null

    /** A section title. */
    data class Header(@StringRes override val titleRes: Int) : SettingsItem()

    /** A preference that turns on or off straight away. */
    data class Toggle(
        @StringRes override val titleRes: Int,
        override val summary: CharSequence? = null,
        @DrawableRes override val iconRes: Int? = null,
        val action: String,
        val checked: Boolean,
    ) : SettingsItem()

    /** A preference that opens a dialog or another screen. */
    data class Action(
        @StringRes override val titleRes: Int,
        override val summary: CharSequence? = null,
        @DrawableRes override val iconRes: Int? = null,
        val action: String,
    ) : SettingsItem()

    /** A read-only row, e.g. the app version. */
    data class Info(
        @StringRes override val titleRes: Int,
        override val summary: CharSequence? = null,
        @DrawableRes override val iconRes: Int? = null,
    ) : SettingsItem()
}

/**
 * Ids of the settings rows. The toggle ids are the very same keys the preferences are
 * stored under, so a row and its preference can never drift apart.
 */
object SettingsActions {
    const val ANIMATIONS = "animations"
    const val THEME_MODE = "theme_mode"
    const val REPORT_BUGS = "report_bugs"
    const val RATE = "rate"
    const val EMAIL = "email"
    const val DEFAULT_PAGE = "default_page"
    const val DIALPAD_TONES = "dialpad_tones"
    const val DIALPAD_VIBRATE = "dialpad_vibrate"
    const val GROUP_RECENTS = "group_recents"
    const val CLEAR_RECENTS = "clear_recents"
    const val INCOMING_CALL_MODE = "incoming_call_mode"
    const val MANAGE_BLOCKED = "manage_blocked"
}
