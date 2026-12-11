package me.blog.korn123.easydiary.presentation.statistics

import android.content.Intent
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.StatisticsActivity
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * The frame the chart cards share: the card itself, the title a dashboard card is handed, and the icon that opens the
 * chart on the whole screen.
 *
 * The statistics screen opens a chart as the whole screen and passes no [title]: the card then loses its padding and
 * radius and fills the chart area. The dashboard shows the same card as a page of its own row, so it passes the title
 * and gets the icon that opens it full screen. The card is hosted by a fragment when the statistics screen opens it and
 * by a page of the dashboard's pager otherwise, so the frame is bound here rather than kept twice.
 */
class ChartCardShell(
    private val activity: FragmentActivity,
    private val card: View,
    private val title: String?,
    private val chartMode: String,
) {
    /** Whether the card is a page of the dashboard, which is what the title it was handed says. */
    val isOnDashboard: Boolean = title != null

    /**
     * Draws the frame, and calls [onTitleShown] once the title is in place so a card that states something beside the
     * title (the weight card's symbol) can add it there.
     */
    fun bind(onTitleShown: (() -> Unit)? = null) {
        if (title == null) {
            (card as? FixedCardView)?.run {
                fixedAppcompatPadding = false
                radius = 0f
            }
            return
        }

        card.findViewById<TextView>(R.id.chartTitle)?.run {
            text = title
            visibility = View.VISIBLE
        }
        onTitleShown?.invoke()
        card.findViewById<ImageView>(R.id.image_expend_chart)?.run {
            visibility = View.VISIBLE
            activity.updateDrawableColorInnerCardView(this, card.context.config.textColor)
            setOnClickListener { expandIcon ->
                expandIcon.postDelayed({
                    TransitionHelper.startActivityWithTransition(
                        activity,
                        Intent(activity, StatisticsActivity::class.java)
                            .putExtra(StatisticsConstants.CHART_MODE, chartMode),
                    )
                }, 300)
            }
        }
    }
}
