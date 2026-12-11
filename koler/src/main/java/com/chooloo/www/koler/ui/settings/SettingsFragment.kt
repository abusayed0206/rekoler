package com.chooloo.www.koler.ui.settings

import androidx.fragment.app.activityViewModels
import com.chooloo.www.koler.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.chooloo.www.chooloolib.R as ChoolooR
import com.chooloo.www.chooloolib.ui.settings.SettingsFragment as ChoolooSettingsFragment

@AndroidEntryPoint
class SettingsFragment @Inject constructor() : ChoolooSettingsFragment() {
    override val viewState: SettingsViewState by activityViewModels()

    override fun onSetup() {
        super.onSetup()

        viewState.apply {
            askForDefaultPageEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    dialogs.askForDefaultPage {
                        viewState.onDefaultPageResponse(it)
                        true
                    }
                }
            }

            askForIncomingCallModeEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    dialogs.askForIncomingCallMode {
                        viewState.onIncomingCallModeResponse(it)
                        true
                    }
                }
            }

            clearRecentsEvent.observe(viewLifecycleOwner) {
                it.ifNew?.let {
                    dialogs.askForValidation(ChoolooR.string.explain_clear_recents) { bl ->
                        if (bl) viewState.onClearRecents()
                    }
                }
            }
        }
    }
}
