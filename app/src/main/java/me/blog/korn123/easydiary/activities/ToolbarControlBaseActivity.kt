package me.blog.korn123.easydiary.activities

import android.animation.ValueAnimator
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.viewModels
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.recyclerview.widget.RecyclerView
import me.blog.korn123.easydiary.databinding.ActivityDiaryMainBinding
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.updateStatusBarAppearance
import me.blog.korn123.easydiary.helper.AAF_TEST
import me.blog.korn123.easydiary.presentation.main.DiaryMainViewModel
import kotlin.math.abs

/**
 * Base activity for the diary list screen that hides the app bar while the list is scrolled up and
 * brings it back when the list is scrolled down.
 *
 * The direction is read from a standard [RecyclerView.OnScrollListener]: the scroll distance of the
 * current gesture is summed in `onScrolled()` and used once the list comes to rest in
 * `onScrollStateChanged()`, which covers both a drag released in place and a fling that keeps going
 * after the finger is lifted.
 */
abstract class ToolbarControlBaseActivity<S : RecyclerView> : EasyDiaryActivity() {
    protected lateinit var binding: ActivityDiaryMainBinding
    protected val viewModel: DiaryMainViewModel by viewModels()

    protected var navigationBarHeight = 0
    private var scrollableView: S? = null
    private var valueAnimator: ValueAnimator? = null

    /** Pixels the list moved during the current gesture; positive means the content moved up. */
    private var scrolledDistance = 0

    private val toolbarScrollListener =
        object : RecyclerView.OnScrollListener() {
            override fun onScrolled(
                recyclerView: RecyclerView,
                dx: Int,
                dy: Int,
            ) {
                scrolledDistance += dy
            }

            override fun onScrollStateChanged(
                recyclerView: RecyclerView,
                newState: Int,
            ) {
                when (newState) {
                    RecyclerView.SCROLL_STATE_DRAGGING -> scrolledDistance = 0
                    RecyclerView.SCROLL_STATE_IDLE -> {
                        updateToolbarVisibility(scrolledDistance)
                        scrolledDistance = 0
                    }
                }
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
        scrollableView?.addOnScrollListener(toolbarScrollListener)
    }

    protected abstract fun createScrollable(): S

    /**
     * Hides the toolbar after a gesture that moved the list up, and shows it again after a gesture
     * that moved the list down or did not move it at all. Scrolling with the keyboard open does not
     * change the toolbar, which would look like a jump while the list is resized.
     */
    private fun updateToolbarVisibility(scrolledDistance: Int) {
        Log.d(AAF_TEST, "updateToolbarVisibility scrolledDistance: $scrolledDistance")
        if (keypadIsShown()) return
        when {
            scrolledDistance > 0 -> if (toolbarIsShown()) hideToolbar()
            else -> if (toolbarIsHidden()) showToolbar()
        }
    }

    private fun toolbarIsShown(): Boolean = binding.appBar.translationY >= 0f

    private fun toolbarIsHidden(): Boolean = binding.appBar.translationY < 0f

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
//        if (config.enableCardViewPolicy) binding.searchCard.useCompatPadding = true
        updateStatusBarAppearance()
    }

    private fun hideToolbar() {
        val translationY = -(binding.appBar.height).toFloat()
        moveToolbar(translationY)
//        binding.searchCard.useCompatPadding = false
        updateStatusBarAppearance(android.graphics.Color.WHITE)
    }

    private fun moveToolbar(toTranslationY: Float) {
        if (abs(binding.appBar.translationY - toTranslationY) < 0.1f) {
            return
        }

        valueAnimator?.cancel()

        valueAnimator =
            ValueAnimator.ofFloat(binding.appBar.translationY, toTranslationY).apply {
                duration = 500
                addUpdateListener { animation ->
                    val translationY = animation.animatedValue as Float
                    binding.appBar.translationY = translationY
                    binding.mainHolder.translationY = translationY
                    val lp = binding.mainHolder.layoutParams as CoordinatorLayout.LayoutParams
                    lp.height = (-translationY).toInt() + getScreenHeight() - lp.topMargin - binding.appBar.height
                    binding.mainHolder.requestLayout()
                }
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
        Log.i("keypadIsShown", "$heightDiff, ${dpToPixel(200F)}")

        return isShow
    }

    fun updateSymbolSequence(symbolSequence: Int) {
        viewModel.updateSymbolSequence(symbolSequence)
    }
}
