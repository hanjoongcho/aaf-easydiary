package me.blog.korn123.easydiary.views

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_L
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_M
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_S
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_XL
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_XS

class FixedTextView : AppCompatTextView {
    var applyGlobalSize: Boolean = true
    var applyGlobalColor: Boolean = true
    var applyHighLight: Boolean = false
    var applyBoldStyle: Boolean = false

    /**
     * The shared font size ratio (`FONT_SIZE_RATIO_*`) this view draws at, or 0 when it takes none. A view with
     * `app:fontSizeRatio` (`xs`, `s`, `m`, `l` or `xl`) is drawn by `Context.initTextSize` at
     * `settingFontSizeSp × fontSizeRatio` in sp instead of the fixed `android:textSize` of its layout, so a dashboard
     * card title or a D-Day badge follows the font size setting (issue #615). A view with only
     * `applyGlobalSize = false` keeps its fixed layout size (the alarm clock of `dialog_alarm.xml`).
     */
    var fontSizeRatio: Float = 0F

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        val typedArray = context.obtainStyledAttributes(attrs, R.styleable.FixedTextView)
        applyGlobalSize = typedArray.getBoolean(R.styleable.FixedTextView_applyGlobalSize, true)
        applyGlobalColor = typedArray.getBoolean(R.styleable.FixedTextView_applyGlobalColor, true)
        applyHighLight = typedArray.getBoolean(R.styleable.FixedTextView_applyHighLight, false)
        applyBoldStyle = typedArray.getBoolean(R.styleable.FixedTextView_applyBoldStyle, false)
        // The values are the enum values of `fontSizeRatio` in `attrs.xml`, in the order of the five steps.
        fontSizeRatio =
            when (typedArray.getInt(R.styleable.FixedTextView_fontSizeRatio, -1)) {
                0 -> FONT_SIZE_RATIO_XS
                1 -> FONT_SIZE_RATIO_S
                2 -> FONT_SIZE_RATIO_M
                3 -> FONT_SIZE_RATIO_L
                4 -> FONT_SIZE_RATIO_XL
                else -> 0F
            }
        typedArray.recycle()
    }

    fun setColors(textColor: Int, accentColor: Int, backgroundColor: Int) {
        setTextColor(textColor)
        setLinkTextColor(accentColor)
    }
}