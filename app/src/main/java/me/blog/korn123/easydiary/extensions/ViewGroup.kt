package me.blog.korn123.easydiary.extensions

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.cardview.widget.CardView
import androidx.core.view.updateLayoutParams
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * Applies the colors, the card background and shadow, the text size and the font the writer chose to a dashboard card
 * that a pager binds.
 *
 * A card the dashboard places itself is styled once when the screen is drawn. A card bound by a pager page — the
 * ranking and chart rows of the dashboard, whose pages a `BannerViewPager` inflates and rebinds — is not on screen
 * when the screen styles its views, and a page rebuilt after `EasyDiaryActivity.onResume()` (or paged back to) would
 * otherwise fall back to the layout's own colors. Binding the page goes through here, so every card of the dashboard
 * keeps the same background, shadow, margin and text color whatever moment it was bound in.
 */
fun ViewGroup.applyDashboardCardStyle(context: Context = this.context) {
    setOnClickListener(null)
    isClickable = false
    foreground = null
    if (!context.isNightMode()) {
        when (this) {
            is FixedCardView -> {
                if (applyCardBackgroundColor) setCardBackgroundColor(context.config.backgroundColor)
                if (dashboardInnerCard) context.updateDashboardInnerCard(this)
                if (fixedAppcompatPadding) {
                    useCompatPadding = true
                    cardElevation = context.dpToPixelFloatValue(3F)
                    updateLayoutParams<ViewGroup.MarginLayoutParams> {
                        val margin = context.dpToPixel(3F)
                        setMargins(margin, margin, margin, margin)
                    }
                } else {
                    useCompatPadding = false
                    cardElevation = 0F
                }
            }

            is CardView -> {
                setCardBackgroundColor(context.config.backgroundColor)
            }
        }
    }
    context.updateTextColors(this, 0, 0)
    context.updateAppViews(this)
    context.initTextSize(this)
    context.updateCardViewPolicy(this)
    FontUtils.setFontsTypeface(context, null, this)
}

/**
 * States both dimensions of a pager page as `match_parent`, which is what `ViewPager2` asks of every page it attaches
 * and turns into `IllegalStateException: Pages must fill the whole ViewPager2 (use match_parent)` for a page that does
 * not.
 *
 * A page is a card layout whose size comes from its own attributes and from the style it inherits, and a card meant to
 * wrap its content for a screen that places it by hand can leave a dimension at `wrap_content` here. The page states
 * its size when it is created, so a card layout can keep the size it needs elsewhere.
 */
fun View.fillPagerPage() {
    val params =
        layoutParams as? ViewGroup.MarginLayoutParams
            ?: ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
    params.width = ViewGroup.LayoutParams.MATCH_PARENT
    params.height = ViewGroup.LayoutParams.MATCH_PARENT
    layoutParams = params
}
