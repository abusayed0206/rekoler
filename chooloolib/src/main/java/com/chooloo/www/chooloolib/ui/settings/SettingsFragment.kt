package com.chooloo.www.chooloolib.ui.settings

import androidx.fragment.app.viewModels
import com.chooloo.www.chooloolib.databinding.SettingsBinding
import com.chooloo.www.chooloolib.interactor.dialog.DialogsInteractor
import com.chooloo.www.chooloolib.ui.base.BaseFragment
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
open class SettingsFragment @Inject constructor() : BaseFragment<SettingsViewState>() {
    override val contentView by viewLazy { binding.root }
    override val viewState: SettingsViewState by viewModels()

    private val binding by viewLazy { SettingsBinding.inflate(layoutInflater) }
    private val adapter = SettingsAdapter()

    @Inject lateinit var dialogs: DialogsInteractor


    override fun onStart() {
        super.onStart()
        val sheet = (parentFragment as? BottomSheetDialogFragment)?.dialog as? BottomSheetDialog
        sheet?.behavior?.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onSetup() {
        adapter.apply {
            onItemClick = { item -> viewState.onSettingsAction(item.action) }
            onToggle = { item, checked -> viewState.onSettingsToggle(item.action, checked) }
        }
        binding.settingsRecyclerView.adapter = adapter

        viewState.apply {
            items.observe(viewLifecycleOwner) { adapter.items = it }

            askForThemeModeEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    dialogs.askForThemeMode { mode ->
                        viewState.onThemeModeResponse(mode)
                        true
                    }
                }
            }
        }

        viewState.loadItems()
    }
}
