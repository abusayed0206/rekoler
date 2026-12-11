package com.chooloo.www.chooloolib.adapter

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.data.model.RecentAccount
import com.chooloo.www.chooloolib.databinding.ListItemBinding
import com.chooloo.www.chooloolib.interactor.drawable.DrawablesInteractor
import com.chooloo.www.chooloolib.interactor.phoneaccounts.PhonesInteractor
import com.chooloo.www.chooloolib.ui.list.LetterAvatar
import com.chooloo.www.chooloolib.ui.widgets.listitemholder.ListItemHolder
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RecentsAdapterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val themed = ContextThemeWrapper(context, R.style.ChoolooTheme)
    private val person = ColorDrawable()
    private val phones = mockk<PhonesInteractor> { coEvery { lookupAccount(any()) } returns null }
    private val drawables = mockk<DrawablesInteractor> { every { getDrawable(R.drawable.person) } returns person }
    private val holder = spyk(ListItemHolder(ListItemBinding.inflate(LayoutInflater.from(themed))))
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val adapter = RecentsAdapter(mockk(relaxed = true), phones, drawables, scope, scope, context)

    private fun bind(
        cachedName: String?,
        number: String = "0501234567",
        type: Int = RecentAccount.TYPE_INCOMING
    ) = adapter.onBindListItem(
        holder,
        RecentAccount(Date(), number = number, type = type, cachedName = cachedName),
        0
    )

    @Test
    fun unknownCallerGetsPersonDrawableNotInitials() {
        bind(cachedName = "")
        verify(exactly = 0) { holder.setImageIcon(any<android.graphics.drawable.Drawable>()) }
        verify(exactly = 0) { holder.imageInitials = any() }
        assertFullSizePersonAvatar()
    }

    @Test
    fun numericCachedNameAlsoGetsPersonAvatar() {
        bind(cachedName = "04..90", number = "04..90")
        verify(exactly = 0) { holder.imageInitials = any() }
        assertFullSizePersonAvatar()
    }

    private fun assertFullSizePersonAvatar() {
        val image = holder.itemView.findViewById<com.google.android.material.imageview.ShapeableImageView>(
            R.id.list_item_image
        )
        assertThat(image.visibility).isEqualTo(View.VISIBLE)
        // any padding shrinks ShapeableImageView's circle mask and clears the avatar background
        assertThat(listOf(image.paddingLeft, image.paddingTop, image.paddingRight, image.paddingBottom))
            .containsExactly(0, 0, 0, 0)
        assertThat(image.background).isNotNull()
        val inset = image.drawable as android.graphics.drawable.InsetDrawable
        assertThat(inset.drawable).isSameInstanceAs(person)
    }

    @Test
    fun cachedNameGetsInitials() {
        bind(cachedName = "John Doe")
        verify { holder.imageInitials = "J" }
        verify(exactly = 0) { holder.setImageIcon(any<android.graphics.drawable.Drawable>()) }
    }

    @Test
    fun captionShowsCallTypeAsTextAndIcon() {
        bind(cachedName = null, type = RecentAccount.TYPE_MISSED)
        val caption = holder.itemView.findViewById<TextView>(R.id.list_item_caption)
        assertThat(caption.text.toString()).startsWith("Missed call · ")
        assertThat(caption.compoundDrawablesRelative[0]).isNotNull()
    }

    @Test
    fun callBackButtonIsLabelledAndHiddenForPrivateNumbers() {
        bind(cachedName = "John Doe")
        val button = holder.itemView.findViewById<View>(R.id.list_item_right_button)
        assertThat(button.visibility).isEqualTo(View.VISIBLE)
        assertThat(button.contentDescription.toString()).isEqualTo("Call back John Doe")

        bind(cachedName = null, number = "-2")
        assertThat(button.visibility).isEqualTo(View.GONE)
    }

    @Test
    fun missedCallsUseTheErrorColour() {
        assertThat(RecentsAdapter.typeColorAttr(RecentAccount.TYPE_MISSED))
            .isEqualTo(androidx.appcompat.R.attr.colorError)
        assertThat(RecentsAdapter.typeColorAttr(RecentAccount.TYPE_INCOMING))
            .isNotEqualTo(androidx.appcompat.R.attr.colorError)
    }

    @Test
    fun daysAgoCountsCalendarDaysInTheZone() {
        val utc = TimeZone.getTimeZone("UTC")
        val hour = 3_600_000L
        val now = 10 * 24 * hour + 1 * hour // 01:00 on day 10
        assertThat(RecentsAdapter.daysAgo(now - 30 * 60_000L, now, utc)).isEqualTo(0) // 00:30 same day
        assertThat(RecentsAdapter.daysAgo(now - 2 * hour, now, utc)).isEqualTo(1) // 23:00 day before
        assertThat(RecentsAdapter.daysAgo(now - 50 * hour, now, utc)).isEqualTo(3) // 23:00 on day 7
    }

    @Test
    fun headersGroupTodayYesterdayThenDates() {
        val now = System.currentTimeMillis()
        assertThat(RecentsAdapter.dayHeader(context, Date(now), now)).isEqualTo("Today")
        assertThat(RecentsAdapter.dayHeader(context, Date(now - 86_400_000L), now)).isEqualTo("Yesterday")
        assertThat(RecentsAdapter.dayHeader(context, Date(now - 5 * 86_400_000L), now))
            .isNotIn(listOf("Today", "Yesterday"))
    }

    @Test
    fun letterAvatarColourIsStablePerName() {
        assertThat(LetterAvatar.colorIndex(null)).isEqualTo(-1)
        assertThat(LetterAvatar.colorIndex(" ")).isEqualTo(-1)
        assertThat(LetterAvatar.colorIndex("Anna")).isEqualTo(LetterAvatar.colorIndex(" anna "))
        assertThat(LetterAvatar.colorIndex("Anna")).isIn(0..2)
    }
}
