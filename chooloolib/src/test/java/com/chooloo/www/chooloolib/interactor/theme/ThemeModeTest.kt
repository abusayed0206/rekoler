package com.chooloo.www.chooloolib.interactor.theme

import com.chooloo.www.chooloolib.interactor.theme.ThemesInteractor.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun savedAppearanceModesArePreserved() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("system"))
    }

    @Test
    fun legacyDynamicAndUnsetModesFollowSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("dynamic"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
    }
}
