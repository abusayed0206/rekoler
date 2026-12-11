package com.chooloo.www.chooloolib.ui.widgets

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.setPadding
import com.chooloo.www.chooloolib.R
import com.google.android.material.R as MaterialR
import com.chooloo.www.chooloolib.util.getAttrColor
import com.chooloo.www.chooloolib.util.getSizeInDp


@SuppressLint("Recycle", "CustomViewStyleable")
class DialpadKey : LinearLayout {
    private val _digitTextView: TextView
    private val _lettersTextView: TextView


    constructor(context: Context) : this(context, null)
    constructor(context: Context, attrs: AttributeSet?) : this(context, attrs, 0)
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleRes: Int = 0
    ) : super(context, attrs, defStyleRes) {
        gravity = Gravity.CENTER
        orientation = VERTICAL

        _digitTextView = TextView(context).apply {
            layoutParams = LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO

            setTextAppearance(MaterialR.style.TextAppearance_Material3_HeadlineMedium)
            setTextColor(context.getAttrColor(MaterialR.attr.colorOnSurface))
            typeface = ResourcesCompat.getFont(context, R.font.google_sans_bold)
        }.also {
            addView(it)
        }

        _lettersTextView = TextView(context).apply {
            layoutParams = LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO

            setTextAppearance(MaterialR.style.TextAppearance_Material3_LabelSmall)
            setTextColor(context.getAttrColor(MaterialR.attr.colorOnSurfaceVariant))
            setPadding(0, context.getSizeInDp(2), 0, 0)
            typeface = ResourcesCompat.getFont(context, R.font.google_sans_medium)
        }.also {
            addView(it)
        }

        char = context.obtainStyledAttributes(attrs, R.styleable.Chooloo_DialpadKey)
            .getString(R.styleable.Chooloo_DialpadKey_digit)?.get(0) ?: '0'

        minimumWidth = context.getSizeInDp(48)
        minimumHeight = context.getSizeInDp(48)
        isFocusable = true
    }

    override fun getAccessibilityClassName(): CharSequence = Button::class.java.name

    var char: Char
        get() = _digitTextView.text.toString().toCharArray()[0]
        set(value) {
            _digitTextView.text = value.toString()
            if (value == '1') {
                _lettersTextView.setBackgroundResource(R.drawable.voicemail)
            } else {
                _lettersTextView.background = null
                _lettersTextView.text = when (value) {
                    '0' -> context.getString(R.string.dialpad_0_letters)
                    '2' -> context.getString(R.string.dialpad_2_letters)
                    '3' -> context.getString(R.string.dialpad_3_letters)
                    '4' -> context.getString(R.string.dialpad_4_letters)
                    '5' -> context.getString(R.string.dialpad_5_letters)
                    '6' -> context.getString(R.string.dialpad_6_letters)
                    '7' -> context.getString(R.string.dialpad_7_letters)
                    '8' -> context.getString(R.string.dialpad_8_letters)
                    '9' -> context.getString(R.string.dialpad_9_letters)
                    '*' -> context.getString(R.string.dialpad_star_letters)
                    '#' -> context.getString(R.string.dialpad_pound_letters)
                    else -> ""
                }
            }
            contentDescription = when {
                value == '*' -> context.getString(R.string.dialpad_star)
                value == '#' -> context.getString(R.string.dialpad_pound)
                else -> spokenLabel(value)
            }
        }

    /** The digit followed by its letters, so TalkBack reads "2, ABC" instead of "2". */
    private fun spokenLabel(value: Char): String {
        val letters = when (value) {
            '1' -> context.getString(R.string.dialpad_1_letters)
            '2' -> context.getString(R.string.dialpad_2_letters)
            '3' -> context.getString(R.string.dialpad_3_letters)
            '4' -> context.getString(R.string.dialpad_4_letters)
            '5' -> context.getString(R.string.dialpad_5_letters)
            '6' -> context.getString(R.string.dialpad_6_letters)
            '7' -> context.getString(R.string.dialpad_7_letters)
            '8' -> context.getString(R.string.dialpad_8_letters)
            '9' -> context.getString(R.string.dialpad_9_letters)
            else -> ""
        }
        return if (letters.isEmpty()) value.toString() else "$value, $letters"
    }
}
