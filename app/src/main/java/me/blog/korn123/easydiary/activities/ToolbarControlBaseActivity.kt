package me.blog.korn123.easydiary.activities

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
 * starts sliding away as soon as the content moves up under the finger and slides back in on the
 * first movement the other way, before the gesture ends.
 */
abstract class ToolbarControlBaseActivity<S : RecyclerView> : EasyDiaryActivity() {
    protected lateinit var binding: ActivityDiaryMainBinding
    protected val viewModel: DiaryMainViewModel by viewModels()

    protected var navigationBarHeight = 0
    private var scrollableView: S? = null
    private var valueAnimator: ValueAnimator? = null

    /** Where the running (or finished) animation is heading; `null` until the bar first moves. */
    private var targetTranslationY: Float? = null

    private val toolbarScrollListener =
        object : RecyclerView.OnScrollListener() {
            override fun onScrolled(
                recyclerView: RecyclerView,
                dx: Int,
                dy: Int,
            ) {
                updateToolbarVisibility(dy)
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
     * Hides the toolbar while the list keeps moving up and shows it again as soon as the list moves
     * down ([dy]). Scrolling with the keyboard open does not change the toolbar, which would look
     * like a jump while the list is resized.
     *
     * `onScrolled` runs on every frame of a scroll, so both directions only start an animation when
     * the bar is not already on its way to that side; the 500 ms slide then runs uninterrupted.
     */
    private fun updateToolbarVisibility(dy: Int) {
        if (keypadIsShown()) return
        when {
            dy > 0 -> if (toolbarIsShown()) hideToolbar()
            dy < 0 -> if (toolbarIsHidden()) showToolbar()
        }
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
        // The bar is already sliding to (or resting at) this position: leave the running animation
        // alone so a scroll that reports the same direction every frame does not restart it.
        if (targetTranslationY == toTranslationY) {
            return
        }

        targetTranslationY = toTranslationY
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

        return isShow
    }

    fun updateSymbolSequence(symbolSequence: Int) {
        viewModel.updateSymbolSequence(symbolSequence)
    }
}
