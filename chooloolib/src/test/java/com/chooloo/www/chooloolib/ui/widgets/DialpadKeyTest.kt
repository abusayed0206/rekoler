package com.chooloo.www.chooloolib.ui.widgets

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DialpadKeyTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun dialpadPlacesCursorAfterFilteredText() {
        val field = DialpadEditText(context)
        field.setText("04-90")
        assertThat(field.text.toString()).isEqualTo("0490")
        assertThat(field.selectionStart).isEqualTo(4)
    }

    @Test
    fun digitIsSpokenWithItsLetters() {
        val key = DialpadKey(context)
        key.char = '2'
        assertThat(key.contentDescription.toString()).isEqualTo("2, ABC")
    }

    @Test
    fun starAndPoundAreSpokenByName() {
        val key = DialpadKey(context)
        key.char = '*'
        assertThat(key.contentDescription.toString()).isEqualTo("Star")
        key.char = '#'
        assertThat(key.contentDescription.toString()).isEqualTo("Pound")
    }

    @Test
    fun digitWithoutLettersIsSpokenAlone() {
        val key = DialpadKey(context)
        key.char = '0'
        assertThat(key.contentDescription.toString()).isEqualTo("0")
    }
}
