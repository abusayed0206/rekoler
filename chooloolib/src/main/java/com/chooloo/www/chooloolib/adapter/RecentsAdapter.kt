package com.chooloo.www.chooloolib.adapter

import android.content.Context
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.updateLayoutParams
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.data.model.ListData
import com.chooloo.www.chooloolib.data.model.RecentAccount
import com.chooloo.www.chooloolib.di.module.IoScope
import com.chooloo.www.chooloolib.di.module.MainScope
import com.chooloo.www.chooloolib.interactor.animation.AnimationsInteractor
import com.chooloo.www.chooloolib.interactor.drawable.DrawablesInteractor
import com.chooloo.www.chooloolib.interactor.phoneaccounts.PhonesInteractor
import com.chooloo.www.chooloolib.ui.widgets.listitemholder.ListItemHolder
import com.chooloo.www.chooloolib.util.getHoursString
import com.chooloo.www.chooloolib.util.initials
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.WeakHashMap
import javax.inject.Inject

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
            itemView.findViewById<View>(R.id.list_item_initials)
                .importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            ViewCompat.setAccessibilityHeading(itemView.findViewById(R.id.list_item_header), true)
            ViewCompat.setScreenReaderFocusable(itemView.findViewById(R.id.list_item_main_layout), true)
            for (id in intArrayOf(R.id.list_item_title, R.id.list_item_caption)) {
                itemView.findViewById<View>(id).updateLayoutParams<ConstraintLayout.LayoutParams> {
                    endToEnd = ConstraintLayout.LayoutParams.PARENT_ID
                    constrainedWidth = true
                    horizontalBias = 0f
                    marginEnd = itemView.resources.getDimensionPixelSize(R.dimen.default_spacing_medium)
                }
            }
        }

    override fun onBindListItem(
        listItemHolder: ListItemHolder,
        item: RecentAccount,
        position: Int
    ) {
        listItemHolder.apply {
            accountLookups.remove(this)?.cancel()
            val date = context.getHoursString(item.date)
            val typeLabel = when (item.type) {
                RecentAccount.TYPE_INCOMING -> R.string.call_status_incoming
                RecentAccount.TYPE_OUTGOING -> R.string.recents_type_outgoing
                RecentAccount.TYPE_MISSED -> R.string.recents_type_missed
                RecentAccount.TYPE_REJECTED -> R.string.recents_type_rejected
                RecentAccount.TYPE_BLOCKED -> R.string.recents_type_blocked
                RecentAccount.TYPE_VOICEMAIL -> R.string.dialpad_1_letters
                else -> R.string.call_status_unknown
            }

            val summary = context.getString(R.string.recents_type_and_time, context.getString(typeLabel), date)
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
            if (cachedName == null) {
                drawables.getDrawable(R.drawable.person)?.let(::setImageIcon)
            } else {
                imageInitials = cachedName.initials()
            }

            accountLookups[this] = mainScope.launch {
                val account = withContext(ioScope.coroutineContext.minusKey(Job)) {
                    phones.lookupAccount(item.number)
                } ?: return@launch
                val name = account.name?.takeIf { it.isNotBlank() } ?: cachedName ?: return@launch
                titleText = name
                imageInitials = name.initials()
                setImageUri(account.photoUri?.let(Uri::parse))
            }
        }
    }

    override fun onViewRecycled(holder: ListItemHolder) {
        accountLookups.remove(holder)?.cancel()
        super.onViewRecycled(holder)
    }

    override fun convertDataToListData(items: List<RecentAccount>) =
        ListData.fromRecents(items, groupSimilar)
}
