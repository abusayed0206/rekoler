package com.chooloo.www.chooloolib.ui.list

import android.content.res.ColorStateList
import android.widget.TextView
import com.chooloo.www.chooloolib.util.getAttrColor
import com.google.android.material.R as MaterialR

/** Tints a letter avatar with one of the M3 container/on-container pairs, stable per name. */
object LetterAvatar {
    private val CONTAINERS = intArrayOf(
        MaterialR.attr.colorPrimaryContainer,
        MaterialR.attr.colorSecondaryContainer,
        MaterialR.attr.colorTertiaryContainer
    )
    private val ON_CONTAINERS = intArrayOf(
        MaterialR.attr.colorOnPrimaryContainer,
        MaterialR.attr.colorOnSecondaryContainer,
        MaterialR.attr.colorOnTertiaryContainer
    )

    /** Index into the container pairs, or -1 for a missing name (neutral surface variant). */
    fun colorIndex(name: String?): Int =
        if (name.isNullOrBlank()) -1 else Math.floorMod(name.trim().lowercase().hashCode(), CONTAINERS.size)

    fun tint(view: TextView, name: String?) {
        val index = colorIndex(name)
        val container = if (index < 0) MaterialR.attr.colorSurfaceVariant else CONTAINERS[index]
        val onContainer = if (index < 0) MaterialR.attr.colorOnSurfaceVariant else ON_CONTAINERS[index]
        view.backgroundTintList = ColorStateList.valueOf(view.context.getAttrColor(container))
        view.setTextColor(view.context.getAttrColor(onContainer))
    }
}
