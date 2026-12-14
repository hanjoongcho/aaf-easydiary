package me.blog.korn123.easydiary.activities

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.recyclerview.widget.RecyclerView
import me.blog.korn123.easydiary.databinding.ActivityDiaryMainBinding
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.updateStatusBarAppearance
import me.blog.korn123.easydiary.presentation.main.DiaryMainViewModel
import kotlin.math.abs

/**
 * Base activity for the diary list screen that hides the app bar while the list is scrolled up and
 * brings it back when the list is scrolled down.
 *
 * The direction is read from every [RecyclerView.OnScrollListener.onScrolled] report, so the app bar
 * starts sliding away once the content has moved up under the finger and slides back in once the list
 * has travelled down a little the other way, before the gesture ends.
 */
abstract class ToolbarControlBaseActivity<S : RecyclerView> : EasyDiaryActivity() {
    protected lateinit var binding: ActivityDiaryMainBinding
    protected val viewModel: DiaryMainViewModel by viewModels()

    protected var navigationBarHeight = 0
    private var scrollableView: S? = null
    private var valueAnimator: ValueAnimator? = null

    /** Where the running (or finished) animation is heading; `null` until the bar first moves. */
    private var targetTranslationY: Float? = null

    /**
     * Distance the list has to travel one way before the bar follows it (see [updateToolbarVisibility]).
     * Twice the 8 dp touch slop a finger has to cover before a list scrolls at all, so neither the
     * pixels a resting finger moves nor a drag that is slowly coming to a stop toggles the bar.
     */
    private val toolbarToggleDistance: Float by lazy { dpToPixel(16F).toFloat() }

    /** Distance the list has travelled in the direction it is moving now; a turn of the direction drops it. */
    private var scrollDelta = 0F

    private val toolbarScrollListener =
        object : RecyclerView.OnScrollListener() {
            override fun onScrolled(
                recyclerView: RecyclerView,
                dx: Int,
                dy: Int,
            ) {
                updateToolbarVisibility(dy)
            }

            override fun onScrollStateChanged(
                recyclerView: RecyclerView,
                newState: Int,
            ) {
                // A gesture can end on a screen where the bar can no longer come back on its own
                // (see ensureToolbarVisibleIfAtTop()), so the end of every gesture checks for it.
                if (newState == RecyclerView.SCROLL_STATE_IDLE) ensureToolbarVisibleIfAtTop()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding =
            ActivityDiaryMainBinding.inflate(layoutInflater).apply {
                setContentView(root)
                setSupportActionBar(toolBar)
            }
        scrollableView = createScrollable()
        scrollableView?.run {
            addOnScrollListener(toolbarScrollListener)
            // Searching, filtering and deleting shrink the list while the bar may be hidden. The
            // post puts the check after the layout pass that changed the content, so the bar is not
            // moved from inside the layout of the list.
            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                post { ensureToolbarVisibleIfAtTop() }
            }
        }
    }

    protected abstract fun createScrollable(): S

    /**
     * Hides the toolbar while the list keeps moving up and shows it again when the list moves down
     * ([dy]). Scrolling with the keyboard open does not change the toolbar, which would look like a
     * jump while the list is resized.
     *
     * `onScrolled` runs on every frame of a scroll, including the one or two pixels a finger resting
     * on a list moves it back and forth, and following every one of those reports made the bar hide
     * and show again every other frame (issue #410). Only the distance the list travels one way
     * counts, a turn of the direction drops the distance gathered so far, and the bar moves once that
     * distance passes [toolbarToggleDistance]. A touch that stays in place therefore never moves the
     * bar, and with it never recolours the status bar.
     *
     * Both directions only start an animation when the bar is not already on its way to that side, so
     * the 500 ms slide a deliberate scroll starts runs uninterrupted.
     *
     * Nothing is measured while that slide runs. `moveToolbar()` moves `mainHolder` under the finger
     * the list is scrolled against, so a list that is still being touched reports the content moving
     * the other way although the gesture never turned around. Following those reports made the bar
     * come back the moment the slide had passed the threshold and slide away again right after, with
     * the fast scrollbar going along with it. The slide ends with a clean [scrollDelta], and the next
     * toggle is measured from there (issue #410).
     */
    private fun updateToolbarVisibility(dy: Int) {
        if (keypadIsShown()) {
            scrollDelta = 0F
            return
        }
        if (valueAnimator?.isRunning == true) {
            scrollDelta = 0F
            return
        }
        if (dy == 0) return
        if ((scrollDelta > 0F) != (dy > 0)) scrollDelta = 0F
        scrollDelta += dy
        when {
            scrollDelta > toolbarToggleDistance -> if (toolbarIsShown()) hideToolbar()
            scrollDelta < -toolbarToggleDistance -> if (toolbarIsHidden()) showToolbar()
        }
    }

    /**
     * Brings the bar back when it can no longer come back on its own.
     *
     * Hiding the bar hands its height to [ActivityDiaryMainBinding.mainHolder], so a list that was
     * just long enough to scroll can fit on the screen completely. Nothing scrolls any more, no
     * `dy < 0` ever arrives, and the bar stays hidden above a list that is cut off at the bottom.
     * Fewer items after a search, a filter or a delete leave the same state. Both come down to one
     * test: the bar is hidden and the list cannot move towards its top, either because it already is
     * at the top or because it cannot scroll at all. Scrolling with the keyboard open stays out of
     * it, as it does for the bar's direction.
     */
    private fun ensureToolbarVisibleIfAtTop() {
        if (keypadIsShown() || !toolbarIsHidden()) return
        if (scrollableView?.canScrollVertically(-1) == false) showToolbar()
    }

    private fun toolbarIsShown(): Boolean = (targetTranslationY ?: binding.appBar.translationY) >= 0f

    private fun toolbarIsHidden(): Boolean = (targetTranslationY ?: binding.appBar.translationY) < 0f

    protected fun showBottomToolbar() {
        binding.run {
            composeView.run {
                animate()
                    .alpha(1F)
                    .setDuration(300)
                    .withStartAction {
                        visibility = View.VISIBLE
                    }
            }
        }
    }

    protected fun hideBottomToolbar() {
        binding.run {
            composeView.run {
                animate()
                    .alpha(0F)
                    .setDuration(300)
                    .withEndAction {
                        visibility = View.GONE
                    }
            }
        }
    }

    private fun showToolbar() {
        moveToolbar(0F)
    }

    private fun hideToolbar() {
        moveToolbar(-(binding.appBar.height).toFloat())
    }

    /**
     * Whether the bar has slid so far that the list shows through the status bar area.
     *
     * The bar takes the status bar room as its top padding, so its colour still covers the status
     * bar until only the toolbar part of it is left ([translationY] past the height left below that
     * padding). That is where the status bar has to switch to the colour it takes over the list.
     */
    private fun toolbarIsAwayFromStatusBar(translationY: Float): Boolean =
        -translationY >= (binding.appBar.height - binding.appBar.paddingTop).toFloat()

    private fun moveToolbar(toTranslationY: Float) {
        // The bar is already sliding to (or resting at) this position: leave the running animation
        // alone so a scroll that reports the same direction every frame does not restart it.
        if (targetTranslationY == toTranslationY) {
            return
        }

        targetTranslationY = toTranslationY
        // The bar has taken this move; the distance for the next one is measured from here.
        scrollDelta = 0F
        if (abs(binding.appBar.translationY - toTranslationY) < 0.1f) {
            return
        }

        valueAnimator?.cancel()

        valueAnimator =
            ValueAnimator.ofFloat(binding.appBar.translationY, toTranslationY).apply {
                duration = 500

                // The status bar colour of this slide. The bar recolours the status bar when it is
                // actually past the status bar area (see toolbarIsAwayFromStatusBar()), not when it
                // starts moving to hide, so a slide that is turned around before it gets there
                // leaves the status bar as it was. The value stays inside the animator, so every
                // slide applies the colour for where the bar is when it starts.
                var statusBarFollowsHiddenToolbar: Boolean? = null
                addUpdateListener { animation ->
                    val translationY = animation.animatedValue as Float
                    binding.appBar.translationY = translationY
                    binding.mainHolder.translationY = translationY
                    val lp = binding.mainHolder.layoutParams as CoordinatorLayout.LayoutParams
                    lp.height = (-translationY).toInt() + getScreenHeight() - lp.topMargin - binding.appBar.height
                    binding.mainHolder.requestLayout()
                    val toolbarIsAway = toolbarIsAwayFromStatusBar(translationY)
                    if (toolbarIsAway != statusBarFollowsHiddenToolbar) {
                        statusBarFollowsHiddenToolbar = toolbarIsAway
                        if (toolbarIsAway) {
                            updateStatusBarAppearance(android.graphics.Color.WHITE)
                        } else {
                            updateStatusBarAppearance()
                        }
                    }
                }
                addListener(
                    object : AnimatorListenerAdapter() {
                        /** `cancel()` ends the animation too; only a run that reaches its end may recover the bar. */
                        private var canceled = false

                        override fun onAnimationCancel(animation: Animator) {
                            canceled = true
                        }

                        override fun onAnimationEnd(animation: Animator) {
                            // A bar that has just slid away over a list too short to scroll is the state
                            // ensureToolbarVisibleIfAtTop() exists for.
                            if (!canceled) ensureToolbarVisibleIfAtTop()
                        }
                    },
                )
                start()
            }
    }

    private fun getScreenHeight(): Int = (findViewById<View>(android.R.id.content).height).minus(navigationBarHeight)

    private fun keypadIsShown(): Boolean {
        var isShow = false
        val rootView = findViewById<View>(android.R.id.content)
        val heightDiff = rootView.rootView.height - rootView.height
        if (heightDiff > dpToPixel(200F)) {
            isShow = true
        }

        return isShow
    }

    fun updateSymbolSequence(symbolSequence: Int) {
        viewModel.updateSymbolSequence(symbolSequence)
    }
}
