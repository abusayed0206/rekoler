package com.chooloo.www.chooloolib.adapter

import android.net.Uri
import android.widget.TextView
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.data.model.ContactAccount
import com.chooloo.www.chooloolib.data.model.ListData
import com.chooloo.www.chooloolib.di.module.IoScope
import com.chooloo.www.chooloolib.di.module.MainScope
import com.chooloo.www.chooloolib.interactor.animation.AnimationsInteractor
import com.chooloo.www.chooloolib.interactor.phoneaccounts.PhonesInteractor
import com.chooloo.www.chooloolib.ui.list.LetterAvatar
import com.chooloo.www.chooloolib.ui.widgets.listitemholder.ListItemHolder
import com.chooloo.www.chooloolib.util.initials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.WeakHashMap
import javax.inject.Inject


open class ContactsAdapter @Inject constructor(
    animations: AnimationsInteractor,
    private val phones: PhonesInteractor,
    @IoScope private val ioScope: CoroutineScope,
    @MainScope private val mainScope: CoroutineScope
) : ListAdapter<ContactAccount>(animations) {
    private var _withFavs: Boolean = true
    private var _withHeaders: Boolean = true
    private val numberLookups = WeakHashMap<ListItemHolder, Job>()

    var withFavs: Boolean
        get() = _withFavs
        set(value) {
            _withFavs = value
        }

    var withHeaders: Boolean
        get() = _withHeaders
        set(value) {
            _withHeaders = value
        }


    override fun onBindListItem(
        listItemHolder: ListItemHolder,
        item: ContactAccount,
        position: Int
    ) {
        listItemHolder.apply {
            // ListData labels the favourites section with a star; give it a readable name
            if (headerText == FAVORITES_HEADER) headerText = itemView.context.getString(R.string.favorites)
            titleText = item.name
            imageInitials = item.name?.initials()
            itemView.findViewById<TextView>(R.id.list_item_initials)?.let { LetterAvatar.tint(it, item.name) }

            // a recycled row must not keep, or later receive, another contact's number
            numberLookups.remove(this)?.cancel()
            captionText = null
            numberLookups[this] = mainScope.launch {
                captionText = withContext(ioScope.coroutineContext.minusKey(Job)) {
                    phones.getContactAccounts(item.id).firstOrNull()?.number
                }
            }

            setImageUri(if (item.photoUri != null) Uri.parse(item.photoUri) else null)
        }
    }

    override fun onViewRecycled(holder: ListItemHolder) {
        numberLookups.remove(holder)?.cancel()
        super.onViewRecycled(holder)
    }

    override fun convertDataToListData(items: List<ContactAccount>) =
        if (_withHeaders) ListData.fromContacts(items, _withFavs) else ListData(items)

    private companion object {
        const val FAVORITES_HEADER = "★"
    }
}
