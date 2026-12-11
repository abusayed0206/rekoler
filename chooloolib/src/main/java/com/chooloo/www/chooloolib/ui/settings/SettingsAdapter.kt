package com.chooloo.www.chooloolib.ui.settings

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.chooloo.www.chooloolib.databinding.SettingsHeaderBinding
import com.chooloo.www.chooloolib.databinding.SettingsItemBinding

/**
 * Renders the settings rows: section headers, switches, actions and read-only info.
 */
class SettingsAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var _items: List<SettingsItem> = emptyList()

    var onItemClick: (SettingsItem.Action) -> Unit = { }
    var onToggle: (SettingsItem.Toggle, Boolean) -> Unit = { _, _ -> }

    @SuppressLint("NotifyDataSetChanged")
    var items: List<SettingsItem> = emptyList()
        set(value) {
            field = value
            _items = value
            notifyDataSetChanged()
        }

    override fun getItemCount() = _items.size

    override fun getItemViewType(position: Int) = when (_items[position]) {
        is SettingsItem.Header -> TYPE_HEADER
        else -> TYPE_ITEM
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(SettingsHeaderBinding.inflate(inflater, parent, false))
        } else {
            ItemHolder(SettingsItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = _items[position]) {
            is SettingsItem.Header ->
                (holder as HeaderHolder).binding.settingsHeaderTitle.setText(item.titleRes)
            is SettingsItem.Toggle -> bind(holder as ItemHolder, item)
            is SettingsItem.Action -> bind(holder as ItemHolder, item)
            is SettingsItem.Info -> bind(holder as ItemHolder, item)
        }
    }

    private fun bind(holder: ItemHolder, item: SettingsItem) {
        val binding = holder.binding
        val title = binding.root.context.getString(item.titleRes)
        val label = listOfNotNull(title, item.summary).joinToString(". ")

        binding.settingsItemTitle.setText(item.titleRes)
        binding.settingsItemSummary.isVisible = item.summary != null
        binding.settingsItemSummary.text = item.summary
        // the icon slot is always kept, so every title starts at the same place
        binding.settingsItemIcon.visibility =
            if (item.iconRes != null) View.VISIBLE else View.INVISIBLE
        item.iconRes?.let { binding.settingsItemIcon.setImageResource(it) }

        // the row (or its switch) is the single node a screen reader announces
        binding.settingsItemTitle.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_NO
        binding.settingsItemSummary.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_NO
        binding.settingsItemIcon.importantForAccessibility =
            View.IMPORTANT_FOR_ACCESSIBILITY_NO

        val toggle = item as? SettingsItem.Toggle
        binding.settingsItemSwitch.isVisible = toggle != null
        binding.settingsItemSwitch.setOnCheckedChangeListener(null)

        if (toggle != null) {
            // the switch is the interactive element, so the row itself stays out of the way
            binding.root.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            binding.settingsItemSwitch.contentDescription = label
            binding.settingsItemSwitch.isChecked = toggle.checked
            binding.settingsItemSwitch.setOnCheckedChangeListener { _, checked ->
                onToggle.invoke(toggle, checked)
            }
            binding.root.setOnClickListener { binding.settingsItemSwitch.toggle() }
        } else {
            binding.root.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            binding.root.contentDescription = label
            binding.root.setOnClickListener {
                if (item is SettingsItem.Action) onItemClick.invoke(item)
            }
            // set after the listener, which would otherwise make the row clickable again
            binding.root.isClickable = item is SettingsItem.Action
            binding.root.isFocusable = item is SettingsItem.Action
        }
    }

    class HeaderHolder(val binding: SettingsHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    class ItemHolder(val binding: SettingsItemBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ITEM = 1
    }
}
