package com.chooloo.www.chooloolib.adapter

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.view.View
import com.chooloo.www.chooloolib.R
import com.chooloo.www.chooloolib.data.model.ListData
import com.chooloo.www.chooloolib.data.model.PhoneAccount
import com.chooloo.www.chooloolib.interactor.animation.AnimationsInteractor
import com.chooloo.www.chooloolib.ui.widgets.listitemholder.ListItemHolder
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PhonesAdapter @Inject constructor(
    animationsInteractor: AnimationsInteractor,
    @ApplicationContext private val context: Context
) : ListAdapter<PhoneAccount>(animationsInteractor) {
    override fun onBindListItem(listItemHolder: ListItemHolder, item: PhoneAccount, position: Int) {
        listItemHolder.apply {
            isImageVisible = false
            titleText = item.number
            isRightButtonVisible = true
            isRightButtonEnabled = true
            val label = Phone.getTypeLabel(context.resources, item.type, item.label).toString()
            captionText = label

            setRightButtonIcon(R.drawable.call)
            itemView.findViewById<View>(R.id.list_item_right_button).contentDescription =
                context.getString(R.string.content_description_call_number, label, item.number)
        }
    }

    override fun convertDataToListData(items: List<PhoneAccount>) =
        ListData.fromPhones(items, withHeader = false)
}