package me.blog.korn123.easydiary.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.viewpager2.widget.ViewPager2
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * The tab strip above the symbol picker: the title of every page, the title of the page on screen underlined, and a
 * tap on a title opens its page.
 *
 * The picker used to drive the strip through ViewPager v1, with the AOSP 2013 `SlidingTabLayout` sample (issue #359
 * §2.1). The pages are on [ViewPager2] now, and its adapter carries no page titles, so the titles are handed over here
 * with the pages they belong to. What the strip draws is what it drew before: the underline of the selected tab, the
 * thin border along the bottom edge, the separators between the tabs, and the text color, the font and the font size
 * of the settings.
 *
 * Material `TabLayout` is not used here: its default style is written against a Material theme (`enforceMaterialTheme`,
 * `?attr/textAppearanceButton`), while `AppTheme` still inherits `Theme.AppCompat` — moving the app theme is the other,
 * screenshot-guarded item of #359 §2.1. A `TabLayout` would therefore either drag that migration into this change or
 * draw the tabs in a look of its own.
 */
class SymbolTabStrip
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0,
    ) : HorizontalScrollView(context, attrs, defStyleAttr) {
        private val tabStrip = TabStrip(context)
        private var viewPager: ViewPager2? = null
        private var pageChangeCallback: ViewPager2.OnPageChangeCallback? = null

        init {
            // Disable the Scroll Bar and make sure that the Tab Strips fills this View
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
            addView(tabStrip, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        }

        /**
         * Fills the strip with [titles] and follows the page [viewPager] shows.
         *
         * It is called again whenever the pages are built again — a custom symbol was added, renamed or removed — so
         * the callback of the pager watched before is removed first and the tabs are made again from the new titles.
         */
        fun attachTo(
            viewPager: ViewPager2,
            titles: List<CharSequence>,
        ) {
            detach()
            this.viewPager = viewPager
            buildTabs(titles)
            tabStrip.onPageSelected(viewPager.currentItem)

            val callback =
                object : ViewPager2.OnPageChangeCallback() {
                    override fun onPageScrolled(
                        position: Int,
                        positionOffset: Float,
                        positionOffsetPixels: Int,
                    ) {
                        tabStrip.onPageScrolled(position, positionOffset)
                        val selectedTab = tabStrip.getChildOrNull(position)
                        scrollToTab(position, (positionOffset * (selectedTab?.width ?: 0)).toInt())
                    }

                    override fun onPageSelected(position: Int) {
                        tabStrip.onPageSelected(position)
                        scrollToTab(position, 0)
                    }
                }
            pageChangeCallback = callback
            viewPager.registerOnPageChangeCallback(callback)
            // The tabs have no width until the strip is laid out, so the title of the page the picker opens on is
            // brought into view once it has one: the editor opens the tab the symbol of the diary is filed under.
            post { scrollToTab(viewPager.currentItem, 0) }
        }

        /** Stops following the pager, leaving the tabs the strip has on screen. */
        fun detach() {
            pageChangeCallback?.let { callback -> viewPager?.unregisterOnPageChangeCallback(callback) }
            pageChangeCallback = null
            viewPager = null
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            scrollToTab(tabStrip.selected, 0)
        }

        private fun buildTabs(titles: List<CharSequence>) {
            tabStrip.removeAllViews()
            setBackgroundColor(context.config.backgroundColor)
            tabStrip.setBackgroundColor(context.config.backgroundColor)
            titles.forEachIndexed { index, title ->
                tabStrip.addView(
                    createTabView(title).apply {
                        setOnClickListener { viewPager?.currentItem = index }
                    },
                )
            }
        }

        /**
         * The view of one tab, drawn the way the AOSP strip drew it: the title in the text color and font of the
         * settings, upper case, with the pressed state of the theme behind it.
         */
        private fun createTabView(title: CharSequence): TextView {
            val padding = (TAB_PADDING_DIPS * resources.displayMetrics.density).toInt()
            return TextView(context).apply {
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, context.config.settingFontSizeSp * TAB_TEXT_SIZE_RATIO)
                typeface = FontUtils.getTypeface(context, context.config.settingFontName)
                setTextColor(context.config.textColor)
                setAllCaps(true)
                setPadding(padding, padding, padding, padding)
                setBackgroundResource(selectableItemBackground())
                text = title
            }
        }

        private fun selectableItemBackground(): Int {
            val outValue = TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
            return outValue.resourceId
        }

        private fun scrollToTab(
            tabIndex: Int,
            positionOffset: Int,
        ) {
            val selectedTab = tabStrip.getChildOrNull(tabIndex) ?: return
            var targetScrollX = selectedTab.left + positionOffset
            if (tabIndex > 0 || positionOffset > 0) {
                // If we're not at the first child and are mid-scroll, make sure we obey the offset
                targetScrollX -= (TITLE_OFFSET_DIPS * resources.displayMetrics.density).toInt()
            }
            scrollTo(targetScrollX, 0)
        }

        /**
         * The row of tabs itself, which draws the underline of the selected tab, the separators between the tabs and
         * the border along the bottom edge.
         */
        private class TabStrip(context: Context) : LinearLayout(context) {
            private val selectedIndicatorPaint = Paint()
            private val dividerPaint = Paint()
            private val bottomBorderPaint = Paint()

            private val density = resources.displayMetrics.density
            private val selectedIndicatorThickness = (SELECTED_INDICATOR_THICKNESS_DIPS * density).toInt()
            private val bottomBorderThickness = (BOTTOM_BORDER_THICKNESS_DIPS * density).toInt()
            private val dividerThickness = DIVIDER_THICKNESS_DIPS * density

            private var selectedPosition = 0
            private var selectionOffset = 0f

            /** The tab the pager is showing. */
            val selected: Int get() = selectedPosition

            init {
                setWillNotDraw(false)
                orientation = LinearLayout.HORIZONTAL
                selectedIndicatorPaint.color = SELECTED_INDICATOR_COLOR
                dividerPaint.color = context.config.textColor
                dividerPaint.strokeWidth = dividerThickness
                bottomBorderPaint.color = setColorAlpha(themeForegroundColor(context), BOTTOM_BORDER_COLOR_ALPHA)
            }

            fun onPageSelected(position: Int) {
                selectedPosition = position
                selectionOffset = 0f
                invalidate()
            }

            fun onPageScrolled(
                position: Int,
                positionOffset: Float,
            ) {
                selectedPosition = position
                selectionOffset = positionOffset
                invalidate()
            }

            /** The tab at [index], or null when it is off the strip — the pager reports `-1` before its first page. */
            fun getChildOrNull(index: Int): View? = if (index in 0 until childCount) getChildAt(index) else null

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                val viewHeight = height
                val selection = selectedTab()
                if (selection != null) {
                    val (left, right) = selection
                    canvas.drawRect(
                        left.toFloat(),
                        (viewHeight - selectedIndicatorThickness).toFloat(),
                        right.toFloat(),
                        viewHeight.toFloat(),
                        selectedIndicatorPaint,
                    )
                }

                // The separators between the titles, drawn over the middle half of the strip
                val dividerHeight = (DIVIDER_HEIGHT * viewHeight).toInt()
                val separatorTop = ((viewHeight - dividerHeight) / 2).toFloat()
                for (index in 0 until childCount - 1) {
                    val right = getChildAt(index).right.toFloat()
                    canvas.drawLine(right, separatorTop, right, separatorTop + dividerHeight, dividerPaint)
                }
                canvas.drawRect(
                    0f,
                    (viewHeight - bottomBorderThickness).toFloat(),
                    width.toFloat(),
                    viewHeight.toFloat(),
                    bottomBorderPaint,
                )
            }

            /** The left and right edge of the selected tab, partway to the next one while the pager is scrolling. */
            private fun selectedTab(): Pair<Int, Int>? {
                val selected = getChildOrNull(selectedPosition) ?: return null
                if (selectionOffset <= 0f) return selected.left to selected.right

                val next = getChildOrNull(selectedPosition + 1) ?: return selected.left to selected.right
                val left = (selectionOffset * next.left + (1f - selectionOffset) * selected.left).toInt()
                val right = (selectionOffset * next.right + (1f - selectionOffset) * selected.right).toInt()
                return left to right
            }

            private fun themeForegroundColor(context: Context): Int {
                val outValue = TypedValue()
                return if (context.theme.resolveAttribute(android.R.attr.colorForeground, outValue, true)) {
                    outValue.data
                } else {
                    Color.BLACK
                }
            }

            private fun setColorAlpha(
                color: Int,
                alpha: Int,
            ): Int = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

            companion object {
                private const val BOTTOM_BORDER_THICKNESS_DIPS = 2
                private const val BOTTOM_BORDER_COLOR_ALPHA = 0x26
                private const val SELECTED_INDICATOR_THICKNESS_DIPS = 3
                private const val SELECTED_INDICATOR_COLOR = -0x363738
                private const val DIVIDER_THICKNESS_DIPS = 1
                private const val DIVIDER_HEIGHT = 0.5f
            }
        }

        companion object {
            private const val TITLE_OFFSET_DIPS = 24
            private const val TAB_PADDING_DIPS = 16

            /** The title of a tab is drawn smaller than the text of the settings, as the AOSP strip drew it. */
            private const val TAB_TEXT_SIZE_RATIO = 0.7f
        }
    }
