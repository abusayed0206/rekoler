package com.chooloo.www.chooloolib.ui.call

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CallerInitialTest {
    @Test
    fun blankOrNumericCallerUsesPersonIcon() {
        assertThat(callerInitial(null, "1234")).isNull()
        assertThat(callerInitial("  ", "1234")).isNull()
        assertThat(callerInitial("04..90", null)).isNull()
        assertThat(callerInitial("+٤٩ (١٢٣) ٤٥٦", null)).isNull()
        assertThat(callerInitial("123-4567 ext. 89", null)).isNull()
        assertThat(callerInitial("1-800-FLOWERS", "1-800-FLOWERS")).isNull()
    }

    @Test
    fun namedCallerUsesFirstLetterIncludingSupplementaryUnicode() {
        assertThat(callerInitial("  Ada", "1234")).isEqualTo("A")
        assertThat(callerInitial("2Pac", "1234")).isEqualTo("P")
        assertThat(callerInitial("𐐀da", null)).isEqualTo("𐐀")
    }
}
