package com.chooloo.www.chooloolib.ui.dialpad

import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import com.chooloo.www.chooloolib.databinding.DialpadBinding
import com.chooloo.www.chooloolib.interactor.animation.AnimationsInteractor
import com.chooloo.www.chooloolib.ui.permissioned.PermissionedFragment
import com.chooloo.www.chooloolib.ui.widgets.DialpadKey
import com.chooloo.www.chooloolib.ui.widgets.TextContextMenuItemListener
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
open class DialpadFragment @Inject constructor() : PermissionedFragment<DialpadViewState>(), TextContextMenuItemListener {
    override val mainContentView by viewLazy { binding.root }
    override val viewState: DialpadViewState by activityViewModels()

    @Inject lateinit var animationsInteractor: AnimationsInteractor

    protected val binding by viewLazy { DialpadBinding.inflate(layoutInflater) }

    override fun onSetup() {
        binding.apply {
            dialpadButtonCall.isVisible = false
            dialpadButtonDelete.isVisible = false

            dialpadEditText.apply {
                isClickable = false
                isLongClickable = false
                isCursorVisible = false
                isFocusableInTouchMode = false

                addTextContextMenuItemListener(this@DialpadFragment)
            }

            View.OnClickListener {
                viewState.onCharClick((it as DialpadKey).char)
            }
                .also {
                    key0.setOnClickListener(it)
                    key1.setOnClickListener(it)
                    key2.setOnClickListener(it)
                    key3.setOnClickListener(it)
                    key4.setOnClickListener(it)
                    key5.setOnClickListener(it)
                    key6.setOnClickListener(it)
                    key7.setOnClickListener(it)
                    key8.setOnClickListener(it)
                    key9.setOnClickListener(it)
                    keyHex.setOnClickListener(it)
                    keyStar.setOnClickListener(it)
                }
        }

        viewState.text.observe(viewLifecycleOwner, binding.dialpadEditText::setText)
    }

    override fun onPaste() {
        viewState.onTextPasted()
    }
}
