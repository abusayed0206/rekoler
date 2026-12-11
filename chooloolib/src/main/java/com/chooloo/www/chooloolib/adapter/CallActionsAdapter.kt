package com.chooloo.www.chooloolib.adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Space
import androidx.appcompat.R as AppCompatR
import androidx.recyclerview.widget.RecyclerView
import com.chooloo.www.chooloolib.databinding.CallActionBinding
import com.chooloo.www.chooloolib.ui.callactions.CallAction
import com.chooloo.www.chooloolib.util.getAttrColor
import com.google.android.material.R as MaterialR

class CallActionsAdapter(
    private val onActionClick: (CallAction) -> Unit,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var actions: List<CallAction?> = emptyList()
    private var spacerSpanSize = 1

    override fun getItemCount() = actions.size

    override fun getItemViewType(position: Int) =
        if (actions[position] == null) VIEW_TYPE_SPACER else VIEW_TYPE_ACTION

    fun spanSize(position: Int) = if (actions[position] == null) spacerSpanSize else ACTION_SPANS

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        when (viewType) {
            VIEW_TYPE_SPACER -> SpacerHolder(Space(parent.context))
            else -> ActionHolder(
                CallActionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            )
        }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is ActionHolder) {
            holder.bind(requireNotNull(actions[position]), onActionClick)
        }
    }

    fun showActions(actions: List<CallAction?>, spacerSpanSize: Int) {
        if (this.actions == actions && this.spacerSpanSize == spacerSpanSize) return
        this.actions = actions
        this.spacerSpanSize = spacerSpanSize
        notifyDataSetChanged()
    }

    fun updateAction(action: CallAction) {
        val position = actions.indexOf(action)
        if (position >= 0) notifyItemChanged(position)
    }

    private class SpacerHolder(view: Space) : RecyclerView.ViewHolder(view) {
        init {
            view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            view.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
            )
        }
    }

    private class ActionHolder(private val binding: CallActionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val tonalBackground = color(MaterialR.attr.colorSecondaryContainer)
        private val tonalIcon = color(MaterialR.attr.colorOnSecondaryContainer)
        private val filledBackground = color(AppCompatR.attr.colorPrimary)
        private val filledIcon = color(MaterialR.attr.colorOnPrimary)

        private fun color(attribute: Int) = ColorStateList.valueOf(
            binding.root.context.getAttrColor(attribute)
        )

        fun bind(action: CallAction, onClick: (CallAction) -> Unit) {
            val label = binding.root.context.getString(
                if (action.isActivated) action.activatedLabelRes ?: action.labelRes
                else action.labelRes
            )
            binding.callActionLabel.text = label

            binding.callActionRoot.apply {
                val checkedIcon = action.checkedIconRes.takeIf { action.isActivated }
                setIconResource(action.tempIconRes ?: checkedIcon ?: action.iconRes)
                isEnabled = action.isEnabled
                isSelected = action.isActivated
                alpha = if (isEnabled) 1f else 0.38f
                backgroundTintList = if (isSelected) filledBackground else tonalBackground
                iconTint = if (isSelected) filledIcon else tonalIcon
                contentDescription = label
                setOnClickListener { onClick(action) }
            }
        }
    }

    companion object {
        const val GRID_SPANS = 6
        private const val ACTION_SPANS = 2
        private const val VIEW_TYPE_ACTION = 0
        private const val VIEW_TYPE_SPACER = 1
    }
}
