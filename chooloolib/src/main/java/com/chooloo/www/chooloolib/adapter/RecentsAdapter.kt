package com.chooloo.www.chooloolib.adapter

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.net.Uri
import android.text.format.DateUtils
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.data.model.ListData
import com.chooloo.www.chooloolib.data.model.RecentAccount
import com.chooloo.www.chooloolib.di.module.IoScope
import com.chooloo.www.chooloolib.di.module.MainScope
import com.chooloo.www.chooloolib.interactor.animation.AnimationsInteractor
import com.chooloo.www.chooloolib.interactor.drawable.DrawablesInteractor
import com.chooloo.www.chooloolib.interactor.phoneaccounts.PhonesInteractor
import com.chooloo.www.chooloolib.ui.call.callerInitial
import com.chooloo.www.chooloolib.ui.list.LetterAvatar
import com.google.android.material.imageview.ShapeableImageView
import com.chooloo.www.chooloolib.ui.widgets.listitemholder.ListItemHolder
import com.chooloo.www.chooloolib.util.getAttrColor
import com.chooloo.www.chooloolib.util.getHoursString
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import com.google.android.material.R as MaterialR
import androidx.appcompat.R as AppCompatR

class RecentsAdapter @Inject constructor(
    animations: AnimationsInteractor,
    private val phones: PhonesInteractor,
    private val drawables: DrawablesInteractor,
    @IoScope private val ioScope: CoroutineScope,
    @MainScope private val mainScope: CoroutineScope,
    @ApplicationContext private val context: Context
) : ListAdapter<RecentAccount>(animations) {

    private var _groupSimilar: Boolean = false
    private val accountLookups = WeakHashMap<ListItemHolder, Job>()

    var groupSimilar: Boolean
        get() = _groupSimilar
        set(value) {
            _groupSimilar = value
        }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        super.onCreateViewHolder(parent, viewType).apply {
            ViewCompat.setAccessibilityHeading(itemView.findViewById(R.id.list_item_header), true)
            ViewCompat.setScreenReaderFocusable(itemView.findViewById(R.id.list_item_main_layout), true)
        }

    override fun onBindListItem(
        listItemHolder: ListItemHolder,
        item: RecentAccount,
        position: Int
    ) {
        listItemHolder.apply {
            accountLookups.remove(this)?.cancel()
            val date = context.getHoursString(item.date)
            val summary = context.getString(R.string.recents_type_and_time, context.getString(typeLabel(item.type)), date)
            captionText = if (item.groupCount > 1) {
                context.resources.getQuantityString(
                    R.plurals.recents_group_summary, item.groupCount, item.groupCount, summary
                )
            } else {
                summary
            }

            val cachedName = item.cachedName?.takeIf { it.isNotBlank() }
            val fallback = item.number.ifBlank { context.getString(R.string.recents_unknown_caller) }
            titleText = cachedName ?: fallback
            // same rule as the call screen: no letter for a blank or number-like name
            val initial = callerInitial(cachedName, item.number)
            if (initial == null) {
                drawables.getDrawable(R.drawable.person)?.let { showPersonAvatar(this, it) }
            } else {
                imageInitials = initial
            }

            // a hidden or private number cannot be called back
            isRightButtonVisible = isCallable(item.number)
            setRightButtonIcon(R.drawable.call)
            decorate(this, item, titleText)

            accountLookups[this] = mainScope.launch {
                val account = withContext(ioScope.coroutineContext.minusKey(Job)) {
                    phones.lookupAccount(item.number)
                } ?: return@launch
                val name = account.name?.takeIf { it.isNotBlank() } ?: cachedName ?: return@launch
                titleText = name
                callerInitial(name, item.number)?.let { imageInitials = it }
                decorate(this@apply, item, name)
                setImageUri(account.photoUri?.let(Uri::parse))
            }
        }
    }

    /**
     * Full-size 40dp person avatar like the call screen's: the icon is inset by half its size.
     * ListItemHolder.setImageIcon pads the view instead, and ShapeableImageView clips its circle
     * to the padded area, which left a tiny glyph with no circle.
     */
    private fun showPersonAvatar(holder: ListItemHolder, person: Drawable) {
        holder.itemView.findViewById<ShapeableImageView>(R.id.list_item_image).apply {
            setContentPadding(0, 0, 0, 0)
            setBackgroundResource(R.drawable.circle_background)
            backgroundTintList = ColorStateList.valueOf(context.getAttrColor(MaterialR.attr.colorSurfaceVariant))
            imageTintList = ColorStateList.valueOf(context.getAttrColor(MaterialR.attr.colorOnSurfaceVariant))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        holder.setImageDrawable(
            InsetDrawable(person, person.intrinsicWidth / 2, person.intrinsicHeight / 2,
                person.intrinsicWidth / 2, person.intrinsicHeight / 2)
        )
    }

    /** Call-type icon and colour, avatar tint and the call-back label. */
    private fun decorate(holder: ListItemHolder, item: RecentAccount, name: String?) {
        val root = holder.itemView
        val viewContext = root.context
        root.findViewById<TextView>(R.id.list_item_initials)?.let { LetterAvatar.tint(it, item.cachedName ?: name) }
        root.findViewById<View>(R.id.list_item_right_button)?.contentDescription =
            viewContext.getString(R.string.content_description_call_back, name)
        root.findViewById<TextView>(R.id.list_item_caption)?.let { caption ->
            val icon = AppCompatResources.getDrawable(viewContext, typeIcon(item.type))?.mutate()?.apply {
                setTint(viewContext.getAttrColor(typeColorAttr(item.type)))
                val size = caption.lineHeight
                setBounds(0, 0, size, size)
            }
            caption.setCompoundDrawablesRelative(icon, null, null, null)
        }
    }

    override fun onViewRecycled(holder: ListItemHolder) {
        accountLookups.remove(holder)?.cancel()
        super.onViewRecycled(holder)
    }

    override fun convertDataToListData(items: List<RecentAccount>): ListData<RecentAccount> {
        val recents = ListData.fromRecents(items, groupSimilar).items
        val now = System.currentTimeMillis()
        return ListData(recents, recents.groupingBy { dayHeader(context, it.date, now) }.eachCount())
    }

    companion object {
        fun typeLabel(type: Int) = when (type) {
            RecentAccount.TYPE_INCOMING -> R.string.call_status_incoming
            RecentAccount.TYPE_OUTGOING -> R.string.recents_type_outgoing
            RecentAccount.TYPE_MISSED -> R.string.recents_type_missed
            RecentAccount.TYPE_REJECTED -> R.string.recents_type_rejected
            RecentAccount.TYPE_BLOCKED -> R.string.recents_type_blocked
            RecentAccount.TYPE_VOICEMAIL -> R.string.dialpad_1_letters
            else -> R.string.call_status_unknown
        }

        fun typeIcon(type: Int) = when (type) {
            RecentAccount.TYPE_INCOMING -> R.drawable.call_received
            RecentAccount.TYPE_OUTGOING -> R.drawable.call_made
            RecentAccount.TYPE_MISSED, RecentAccount.TYPE_REJECTED -> R.drawable.call_missed
            RecentAccount.TYPE_BLOCKED -> R.drawable.block
            RecentAccount.TYPE_VOICEMAIL -> R.drawable.voicemail
            else -> R.drawable.call
        }

        fun typeColorAttr(type: Int) = when (type) {
            RecentAccount.TYPE_MISSED, RecentAccount.TYPE_REJECTED -> AppCompatR.attr.colorError
            RecentAccount.TYPE_INCOMING -> AppCompatR.attr.colorPrimary
            RecentAccount.TYPE_OUTGOING -> MaterialR.attr.colorTertiary
            else -> MaterialR.attr.colorOnSurfaceVariant
        }

        /** Call log numbers for private/unknown callers are blank or negative presentation codes. */
        fun isCallable(number: String?) = !number.isNullOrBlank() && !number.startsWith("-")

        /** Whole calendar days from [time] back to [now] in [zone]; 0 is today, 1 yesterday. */
        fun daysAgo(time: Long, now: Long, zone: TimeZone = TimeZone.getDefault()): Long =
            TimeUnit.MILLISECONDS.toDays(now + zone.getOffset(now)) -
                TimeUnit.MILLISECONDS.toDays(time + zone.getOffset(time))

        fun dayHeader(context: Context, date: Date, now: Long): String =
            when (daysAgo(date.time, now)) {
                0L -> context.getString(R.string.recents_header_today)
                1L -> context.getString(R.string.recents_header_yesterday)
                else -> {
                    val sameYear = Calendar.getInstance().run {
                        timeInMillis = now
                        val year = get(Calendar.YEAR)
                        timeInMillis = date.time
                        get(Calendar.YEAR) == year
                    }
                    DateUtils.formatDateTime(
                        context, date.time,
                        DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY or
                            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or
                            if (sameYear) DateUtils.FORMAT_NO_YEAR else DateUtils.FORMAT_SHOW_YEAR
                    )
                }
            }
    }
}
