package me.blog.korn123.easydiary.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import me.blog.korn123.easydiary.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A [RecyclerView] with the section-aware fast scroller the app has always shown, implemented here
 * instead of on `com.simplecityapps:recyclerview-fastscroll`.
 *
 * Behaviour kept from the library the app used:
 * - a thumb that follows the scroll position, with the track and thumb colours taken from the
 *   `recycler_fast_scroll` style,
 * - auto hide of the thumb 1500 ms after the list stops scrolling (the style's
 *   `fastScrollAutoHideDelay`),
 * - grabbing the thumb at the right edge scrolls the list while the finger moves,
 * - while dragging, a rounded popup with the section name sits next to the thumb; the name comes
 *   from the adapter when it implements [SectionedAdapter].
 *
 * Drawing happens after `super.draw()`, so the scroller sits on top of the list content, and touch
 * handling only starts once a drag that began on the thumb passes the touch slop, so taps and list
 * scrolling keep working.
 */
open class FastScrollRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : RecyclerView(context, attrs, defStyleAttr) {
    /** An adapter that can name the section an item belongs to, for the popup next to the thumb. */
    interface SectionedAdapter {
        fun getSectionName(position: Int): String
    }

    private val densityScale = resources.displayMetrics.density

    /** Size of the thumb along the track, 52 dp as in the view this replaces. */
    private val thumbHeightSize = dpToPixel(DEFAULT_THUMB_HEIGHT_DP)

    /** Thickness of the thumb, 8 dp; the track is thinner so the thumb reads as the handle. */
    private val thumbWidth = dpToPixel(DEFAULT_THUMB_WIDTH_DP)

    /** Thickness of the track, 6 dp (transparent in the app, so only its hit area matters). */
    private val trackWidth = dpToPixel(DEFAULT_TRACK_WIDTH_DP)

    /** How far the touch area around the thumb reaches, 24 dp, so the thumb is easy to grab. */
    private val touchInset = dpToPixel(DEFAULT_TOUCH_INSET_DP)

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    /** Thumb is not shown at all when false. */
    var isThumbEnabled: Boolean = true

    /** Fast scrolling is off when false, both drawing and touch handling. */
    var isFastScrollEnabled: Boolean = true

    private var autoHideEnabled = true
    private var autoHideDelay = DEFAULT_AUTO_HIDE_DELAY
    private var thumbActiveColor = DEFAULT_THUMB_COLOR
    private var thumbInactiveColor = DEFAULT_THUMB_COLOR
    private var useThumbInactiveColor = true
    private var trackColor = DEFAULT_TRACK_COLOR
    private var popupBackgroundColor = Color.BLACK
    private var popupTextColor = Color.WHITE
    private var popupTextSize = spToPixel(DEFAULT_POPUP_TEXT_SIZE_SP)
    private var popupBackgroundSize = dpToPixel(DEFAULT_POPUP_BACKGROUND_SIZE_DP)
    private var popupCornerRadius = popupBackgroundSize / 2f
    private var popupPosition = POPUP_POSITION_ADJACENT
    private var useFontMetricsAlignment = false

    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val popupPath = Path()
    private val thumbBounds = RectF()
    private val trackBounds = RectF()
    private val popupBounds = RectF()
    private val thumbTouchBounds = Rect()
    private val textBounds = Rect()
    private val popupRadii = FloatArray(8)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { hideScrollBar() }

    private var fadeAnimator: ValueAnimator? = null

    /** `0f` when hidden, `1f` when fully drawn; animated when the scroller appears and disappears. */
    private var scrollerAlpha = 0f

    private var drawnThumbHeight = 0
    private var drawnThumbTop = 0

    private var dragging = false
    private var downOnThumb = false
    private var downY = 0f
    private var thumbGrabOffset = 0f

    init {
        val typedArray =
            context.theme.obtainStyledAttributes(attrs, R.styleable.FastScrollRecyclerView, defStyleAttr, 0)
        try {
            autoHideEnabled = typedArray.getBoolean(R.styleable.FastScrollRecyclerView_fastScrollAutoHide, true)
            autoHideDelay =
                typedArray.getInteger(R.styleable.FastScrollRecyclerView_fastScrollAutoHideDelay, DEFAULT_AUTO_HIDE_DELAY)
            useThumbInactiveColor =
                typedArray.getBoolean(R.styleable.FastScrollRecyclerView_fastScrollEnableThumbInactiveColor, true)
            thumbActiveColor =
                typedArray.getColor(R.styleable.FastScrollRecyclerView_fastScrollThumbColor, DEFAULT_THUMB_COLOR)
            thumbInactiveColor =
                typedArray.getColor(R.styleable.FastScrollRecyclerView_fastScrollThumbInactiveColor, DEFAULT_THUMB_COLOR)
            trackColor = typedArray.getColor(R.styleable.FastScrollRecyclerView_fastScrollTrackColor, DEFAULT_TRACK_COLOR)
            popupBackgroundColor =
                typedArray.getColor(R.styleable.FastScrollRecyclerView_fastScrollPopupBgColor, Color.BLACK)
            popupTextColor = typedArray.getColor(R.styleable.FastScrollRecyclerView_fastScrollPopupTextColor, Color.WHITE)
            popupTextSize =
                typedArray.getDimensionPixelSize(
                    R.styleable.FastScrollRecyclerView_fastScrollPopupTextSize,
                    spToPixel(DEFAULT_POPUP_TEXT_SIZE_SP),
                )
            popupBackgroundSize =
                typedArray.getDimensionPixelSize(
                    R.styleable.FastScrollRecyclerView_fastScrollPopupBackgroundSize,
                    dpToPixel(DEFAULT_POPUP_BACKGROUND_SIZE_DP),
                )
            useFontMetricsAlignment =
                typedArray.getInteger(
                    R.styleable.FastScrollRecyclerView_fastScrollPopupTextVerticalAlignmentMode,
                    TEXT_ALIGNMENT_TEXT_BOUNDS,
                ) == TEXT_ALIGNMENT_FONT_METRICS
            popupPosition =
                typedArray.getInteger(R.styleable.FastScrollRecyclerView_fastScrollPopupPosition, POPUP_POSITION_ADJACENT)
            isThumbEnabled = typedArray.getBoolean(R.styleable.FastScrollRecyclerView_fastScrollThumbEnabled, true)
        } finally {
            typedArray.recycle()
        }

        popupCornerRadius = popupBackgroundSize / 2f
        popupTextPaint.textSize = popupTextSize.toFloat()
        popupTextPaint.color = popupTextColor
        popupPaint.color = popupBackgroundColor
        trackPaint.color = trackColor
        thumbPaint.color = inactiveThumbColor()

        addOnScrollListener(
            object : OnScrollListener() {
                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int,
                ) {
                    if (!dragging) {
                        showScrollBar()
                    }
                }

                override fun onScrollStateChanged(
                    recyclerView: RecyclerView,
                    newState: Int,
                ) {
                    if (newState == SCROLL_STATE_IDLE && !dragging) {
                        scheduleHide()
                    }
                }
            },
        )
    }

    private fun dpToPixel(dp: Float): Int = (dp * densityScale).roundToInt()

    private fun spToPixel(sp: Float): Int =
        TypedValue
            .applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
            .roundToInt()

    /** Font of the popup text; the app passes its global typeface so the popup follows the setting. */
    fun setPopUpTypeface(typeface: Typeface?) {
        popupTextPaint.typeface = typeface
        invalidate()
    }

    /**
     * Shows the thumb at once and hides it again [autoHideDelay] ms later, which is what the app has
     * always done while the list scrolls.
     */
    fun showScrollBar() {
        mainHandler.removeCallbacks(hideRunnable)
        animateVisibility(VISIBLE)
        scheduleHide()
    }

    private fun hideScrollBar() {
        if (!dragging) {
            animateVisibility(HIDDEN)
        }
    }

    private fun scheduleHide() {
        mainHandler.removeCallbacks(hideRunnable)
        if (autoHideEnabled) {
            mainHandler.postDelayed(hideRunnable, autoHideDelay.toLong())
        }
    }

    private fun animateVisibility(target: Float) {
        if (scrollerAlpha == target) return
        fadeAnimator?.cancel()
        fadeAnimator =
            ValueAnimator.ofFloat(scrollerAlpha, target).apply {
                duration = FADE_DURATION
                addUpdateListener { animation ->
                    scrollerAlpha = animation.animatedValue as Float
                    invalidate()
                }
                start()
            }
    }

    override fun draw(c: Canvas) {
        super.draw(c)
        drawFastScroller(c)
    }

    private fun drawFastScroller(c: Canvas) {
        if (!isFastScrollerDrawable()) return
        updateGeometry()

        val alpha = (scrollerAlpha * OPAQUE).roundToInt().coerceIn(0, OPAQUE)
        if (alpha == 0 || drawnThumbHeight <= 0) return

        val right = (width - paddingRight).toFloat()
        val trackTop = paddingTop.toFloat()
        val trackBottom = (height - paddingBottom).toFloat()

        if (Color.alpha(trackColor) != 0) {
            trackBounds.set(right - trackWidth, trackTop, right, trackBottom)
            trackPaint.alpha = alpha
            c.drawRoundRect(trackBounds, trackWidth / 2f, trackWidth / 2f, trackPaint)
        }

        thumbBounds.set(
            right - thumbWidth,
            drawnThumbTop.toFloat(),
            right,
            (drawnThumbTop + drawnThumbHeight).toFloat(),
        )
        thumbPaint.color = if (dragging) thumbActiveColor else inactiveThumbColor()
        thumbPaint.alpha = alpha
        c.drawRoundRect(thumbBounds, thumbWidth / 2f, thumbWidth / 2f, thumbPaint)

        if (dragging) {
            drawSectionPopup(c, alpha)
        }
    }

    private fun drawSectionPopup(
        c: Canvas,
        alpha: Int,
    ) {
        val sectionName = currentSectionName() ?: return
        popupTextPaint.getTextBounds(sectionName, 0, sectionName.length, textBounds)

        // Padding left inside the popup: the background is a square of `popupBackgroundSize`, so a
        // longer section name widens it into a rounded rectangle instead of clipping the text.
        val horizontalPadding = ((popupBackgroundSize - textBounds.height()) / 10f).roundToInt() * 5
        val popupWidth = max(popupBackgroundSize, textBounds.width() + horizontalPadding * 2)
        val popupHeight = popupBackgroundSize
        val popupRight = (width - paddingRight - scrollBarThickness() * 2).toFloat()
        val popupLeft = popupRight - popupWidth
        val popupTop =
            (drawnThumbTop + (drawnThumbHeight - popupHeight) / 2)
                .coerceIn(paddingTop, max(paddingTop, height - paddingBottom - popupHeight))

        popupBounds.set(popupLeft, popupTop.toFloat(), popupRight, (popupTop + popupHeight).toFloat())
        popupPath.reset()
        popupPath.addRoundRect(popupBounds, popupRadii(), Path.Direction.CW)

        popupPaint.alpha = alpha
        c.drawPath(popupPath, popupPaint)

        val baseline =
            if (useFontMetricsAlignment) {
                val fontMetrics = popupTextPaint.fontMetrics
                (popupHeight - fontMetrics.ascent - fontMetrics.descent) / 2f
            } else {
                (popupHeight + textBounds.height()) / 2f
            }
        popupTextPaint.alpha = alpha
        c.drawText(
            sectionName,
            popupLeft + (popupWidth - textBounds.width()) / 2f - textBounds.left,
            popupTop + baseline,
            popupTextPaint,
        )
    }

    /**
     * Corner radii of the popup, in the order `addRoundRect` expects. In the adjacent position the
     * corner facing the thumb (bottom right, since the scroller sits on the right edge) stays square,
     * so the popup reads as a speech bubble attached to it.
     */
    private fun popupRadii(): FloatArray {
        val radius = popupCornerRadius
        if (popupPosition == POPUP_POSITION_CENTER) {
            popupRadii.fill(radius)
            return popupRadii
        }
        popupRadii[0] = radius
        popupRadii[1] = radius
        popupRadii[2] = radius
        popupRadii[3] = radius
        popupRadii[4] = 0f
        popupRadii[5] = 0f
        popupRadii[6] = radius
        popupRadii[7] = radius
        return popupRadii
    }

    private fun currentSectionName(): String? {
        val currentAdapter = adapter ?: return null
        val sectionedAdapter = currentAdapter as? SectionedAdapter ?: return null
        val itemCount = currentAdapter.itemCount
        if (itemCount <= 0) return null

        // The list has already been scrolled to the thumb position, so the first visible item is the
        // section under the thumb; the proportional position is the fallback before the first layout.
        val firstVisiblePosition =
            (layoutManager as? LinearLayoutManager)
                ?.findFirstVisibleItemPosition()
                ?.takeIf { it in 0 until itemCount }
        val position = firstVisiblePosition ?: FastScrollMath.sectionPosition(currentProgress(), itemCount)
        return sectionedAdapter.getSectionName(position).takeIf { it.isNotEmpty() }
    }

    private fun isFastScrollerDrawable(): Boolean {
        if (!isFastScrollEnabled || !isThumbEnabled) return false
        if (childCount == 0 || (adapter?.itemCount ?: 0) <= 0) return false
        return computeVerticalScrollRange() - computeVerticalScrollExtent() > 0
    }

    private fun currentProgress(): Float =
        FastScrollMath.progress(
            computeVerticalScrollOffset(),
            computeVerticalScrollRange(),
            computeVerticalScrollExtent(),
        )

    private fun scrollBarThickness(): Int = max(trackWidth, thumbWidth)

    private fun updateGeometry() {
        val trackHeight = height - paddingTop - paddingBottom
        if (trackHeight <= 0) {
            drawnThumbHeight = 0
            drawnThumbTop = paddingTop
            return
        }
        drawnThumbHeight =
            FastScrollMath.thumbHeight(
                trackHeight = trackHeight,
                range = computeVerticalScrollRange(),
                extent = computeVerticalScrollExtent(),
                minThumbHeight = thumbHeightSize,
            )
        drawnThumbTop =
            FastScrollMath.thumbTop(
                trackTop = paddingTop,
                trackHeight = trackHeight,
                thumbHeight = drawnThumbHeight,
                progress = currentProgress(),
            )
    }

    private fun inactiveThumbColor(): Int = if (useThumbInactiveColor) thumbInactiveColor else thumbActiveColor

    private fun isNearThumb(
        x: Float,
        y: Float,
    ): Boolean {
        if (scrollerAlpha <= 0f) return false
        updateGeometry()
        val right = width - paddingRight
        thumbTouchBounds.set(
            right - scrollBarThickness() - touchInset,
            drawnThumbTop - touchInset,
            right + touchInset,
            drawnThumbTop + drawnThumbHeight + touchInset,
        )
        return thumbTouchBounds.contains(x.roundToInt(), y.roundToInt())
    }

    override fun onInterceptTouchEvent(e: MotionEvent): Boolean {
        if (isFastScrollerDrawable()) {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downOnThumb = isNearThumb(e.x, e.y)
                    downY = e.y
                }

                MotionEvent.ACTION_MOVE -> {
                    if (downOnThumb && abs(e.y - downY) > touchSlop) {
                        dragging = true
                        thumbGrabOffset = downY - drawnThumbTop
                        mainHandler.removeCallbacks(hideRunnable)
                        parent?.requestDisallowInterceptTouchEvent(true)
                        invalidate()
                        return true
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> downOnThumb = false
            }
        }
        return super.onInterceptTouchEvent(e)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (dragging) {
            when (e.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    scrollToThumb(e.y - thumbGrabOffset)
                    return true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    downOnThumb = false
                    scheduleHide()
                    invalidate()
                    return true
                }
            }
        }
        return super.onTouchEvent(e)
    }

    /** Moves the list so the thumb sits at [thumbTop]. */
    private fun scrollToThumb(thumbTop: Float) {
        val trackHeight = height - paddingTop - paddingBottom
        if (trackHeight <= 0) return
        val travel = max(trackHeight - drawnThumbHeight, 1)
        val progress = ((thumbTop - paddingTop) / travel).coerceIn(0f, 1f)
        val range = computeVerticalScrollRange()
        val extent = computeVerticalScrollExtent()
        val delta = FastScrollMath.scrollTarget(progress, range, extent) - computeVerticalScrollOffset()
        if (delta != 0) {
            scrollBy(0, delta)
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        mainHandler.removeCallbacks(hideRunnable)
        fadeAnimator?.cancel()
        fadeAnimator = null
        super.onDetachedFromWindow()
    }

    private companion object {
        const val DEFAULT_AUTO_HIDE_DELAY = 1500
        const val FADE_DURATION = 150L
        const val OPAQUE = 255
        const val VISIBLE = 1f
        const val HIDDEN = 0f

        const val DEFAULT_THUMB_HEIGHT_DP = 52f
        const val DEFAULT_THUMB_WIDTH_DP = 8f
        const val DEFAULT_TRACK_WIDTH_DP = 6f
        const val DEFAULT_TOUCH_INSET_DP = 24f
        const val DEFAULT_POPUP_TEXT_SIZE_SP = 32f
        const val DEFAULT_POPUP_BACKGROUND_SIZE_DP = 62f

        const val DEFAULT_THUMB_COLOR = 0x79000000
        const val DEFAULT_TRACK_COLOR = 0x28000000

        const val POPUP_POSITION_ADJACENT = 0
        const val POPUP_POSITION_CENTER = 1
        const val TEXT_ALIGNMENT_TEXT_BOUNDS = 0
        const val TEXT_ALIGNMENT_FONT_METRICS = 1
    }
}
