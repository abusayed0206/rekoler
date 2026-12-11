package com.chooloo.www.chooloolib.data.contentresolver

import android.app.Application
import android.database.MatrixCursor
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [31])
class MissingProviderDataTest {
    private val resolver = ApplicationProvider.getApplicationContext<Application>().contentResolver

    private fun <T> readEmptyRow(source: BaseContentResolver<T>): T =
        MatrixCursor(source.projection).use { cursor ->
            cursor.newRow()
            cursor.moveToFirst()
            source.convertCursorToItem(cursor)
        }

    @Test
    fun missingNumberUsesUnknownCallerFallback() {
        val recent = readEmptyRow(RecentsContentResolver(null, resolver, Dispatchers.IO))
        assertEquals("", recent.number)
    }

    @Test
    fun missingPhoneFieldsDoNotCrashContactLoading() {
        val phone = readEmptyRow(PhonesContentResolver(null, resolver, Dispatchers.IO))
        assertEquals("", phone.number)
        assertEquals("", phone.displayName)
    }
}
