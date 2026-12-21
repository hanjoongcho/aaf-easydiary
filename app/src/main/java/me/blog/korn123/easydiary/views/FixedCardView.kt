package me.blog.korn123.easydiary.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import androidx.cardview.widget.CardView
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.DashboardInnerCardStyle

open class FixedCardView : CardView {
    var fixedAppcompatPadding: Boolean = false
    var applyCardBackgroundColor: Boolean = false
    var dashboardInnerCard: Boolean = false

    /** Whether the card is a clickable dashboard inner card that carries the faint 1dp border (issue #488). */
    var dashboardInnerCardBorder: Boolean = false

    /**
     * The color of the faint border of a clickable dashboard inner card, handed over by
     * `Context.updateCardViewPolicy()` from [DashboardInnerCardStyle.borderColor]. Transparent draws no border.
     */
    private var dashboardInnerCardBorderColor: Int = Color.TRANSPARENT

    private val dashboardInnerCardBorderPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }

    constructor(context: Context) : super(context)
    constructor(context: Context, attrs: AttributeSet) : super(context, attrs) {
        context.obtainStyledAttributes(attrs, R.styleable.FixedCardView).apply {
            fixedAppcompatPadding = getBoolean(R.styleable.FixedCardView_fixedAppcompatPadding, false)
            applyCardBackgroundColor = getBoolean(R.styleable.FixedCardView_applyCardBackgroundColor, false)
            dashboardInnerCard = getBoolean(R.styleable.FixedCardView_dashboardInnerCard, false)
            dashboardInnerCardBorder = getBoolean(R.styleable.FixedCardView_dashboardInnerCardBorder, false)
            recycle()
        }
    }
    constructor(context: Context, attrs: AttributeSet, defStyleAttr: Int) : super(context, attrs, defStyleAttr)

    fun setDashboardInnerCardBorderColor(color: Int) {
        if (dashboardInnerCardBorderColor == color) return
        dashboardInnerCardBorderColor = color
        dashboardInnerCardBorderPaint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (fixedAppcompatPadding) useCompatPadding = true
    }

    /**
     * Draws the faint 1dp border of a clickable dashboard inner card over the card, following the card's rounded
     * corner. It is drawn as a stroke inside the card's own outline, so the CardView's outline clip keeps it within
     * the corner instead of taking a foreground drawable away from the card's ripple.
     */
    override fun onDrawForeground(canvas: Canvas) {
        super.onDrawForeground(canvas)
        if (!dashboardInnerCardBorder || dashboardInnerCardBorderColor == Color.TRANSPARENT || width <= 0 || height <= 0) return
        dashboardInnerCardBorderPaint.strokeWidth = resources.displayMetrics.density * DashboardInnerCardStyle.BORDER_WIDTH_DP
        val strokeWidth = dashboardInnerCardBorderPaint.strokeWidth
        val inset = strokeWidth / 2F
        val cornerRadius = (radius - inset).coerceAtLeast(0F)
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, cornerRadius, cornerRadius, dashboardInnerCardBorderPaint)
    }
}
