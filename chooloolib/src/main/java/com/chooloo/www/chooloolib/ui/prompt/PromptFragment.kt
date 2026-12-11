package com.chooloo.www.chooloolib.ui.prompt

import android.content.res.ColorStateList
import android.os.Bundle
import androidx.fragment.app.viewModels
import com.chooloo.www.chooloolib.databinding.PromptBinding
import com.chooloo.www.chooloolib.ui.base.BaseFragment
import com.chooloo.www.chooloolib.util.getAttrColor
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint
import com.google.android.material.R as MaterialR
import javax.inject.Inject

@AndroidEntryPoint
class PromptFragment @Inject constructor() : BaseFragment<PromptViewState>() {
    private var _onItemClickListener: (Boolean) -> Boolean = { true }

    override val contentView by viewLazy { binding.root }
    override val viewState: PromptViewState by viewModels()

    private val binding by viewLazy { PromptBinding.inflate(layoutInflater) }


    override fun onSetup() {
        binding.apply {

            promptButtonNo.setOnClickListener {
                viewState.onActivated(!_onItemClickListener.invoke(false))
            }

            promptButtonYes.setOnClickListener {
                viewState.onActivated(_onItemClickListener.invoke(true))
            }
        }

        viewState.apply {
            onTitle(args.getString(ARG_TITLE))
            onSubtitle(args.getString(ARG_SUBTITLE))
            onActivated(args.getBoolean(ARG_IS_ACTIVATED, true))


            title.observe(viewLifecycleOwner) {
                binding.promptTitle.text = it
            }

            subtitle.observe(viewLifecycleOwner) {
                binding.promptSubtitle.text = it
            }

            isActivated.observe(viewLifecycleOwner) {
                binding.promptButtonNo.isActivated = !it
                binding.promptButtonYes.isActivated = it
                // the answer in use is filled, the other one stays quiet
                styleButton(binding.promptButtonNo, !it)
                styleButton(binding.promptButtonYes, it)
            }
        }
    }

    private fun styleButton(button: MaterialButton, isActivated: Boolean) {
        val context = button.context
        button.backgroundTintList = ColorStateList.valueOf(
            context.getAttrColor(
                if (isActivated) MaterialR.attr.colorPrimaryContainer
                else MaterialR.attr.colorSurfaceVariant
            )
        )
        button.setTextColor(
            context.getAttrColor(
                if (isActivated) MaterialR.attr.colorOnPrimaryContainer
                else MaterialR.attr.colorOnSurfaceVariant
            )
        )
    }

    fun setOnItemClickListener(onItemClickListener: (Boolean) -> Boolean) {
        _onItemClickListener = onItemClickListener
    }


    companion object {
        const val ARG_TITLE = "title"
        const val ARG_SUBTITLE = "subtitle"
        const val ARG_IS_ACTIVATED = "is_activated"

        fun newInstance(title: String, subtitle: String, isActivated: Boolean) =
            PromptFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_SUBTITLE, subtitle)
                    putBoolean(ARG_IS_ACTIVATED, isActivated)
                }
            }
    }
}
