package me.blog.korn123.easydiary.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DotIndicatorPager2Adapter
import me.blog.korn123.easydiary.databinding.ActivityBaseSettingsBinding
import me.blog.korn123.easydiary.extensions.applyAppBarSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyBottomNavigationInsets
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarMargins
import me.blog.korn123.easydiary.fragments.SettingsScheduleFragment
import me.blog.korn123.easydiary.helper.MarkdownConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.alarm.AlarmViewModel
import me.blog.korn123.easydiary.presentation.components.CustomElevatedButton
import me.blog.korn123.easydiary.presentation.markdown.MarkDownViewerActivity

abstract class BaseSettingsActivity : EasyDiaryActivity() {
    protected lateinit var binding: ActivityBaseSettingsBinding
    protected val alarmViewModel: AlarmViewModel by viewModels()
    lateinit var dotIndicatorPager2Adapter: DotIndicatorPager2Adapter

    var currentPosition = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.appBarLayout.applyAppBarSystemBarInsets()
        // main_holder carries the screen background color, so its padding keeps that color full-bleed behind the cutout
        // and the side navigation bar while the pager pages stay inward. Its bottom stays edge to edge: each settings
        // page applies applyBottomNavigationPadding() to its own scroll view (with clipToPadding="false"), so the cards
        // scroll under the translucent bottom navigation bar and stop above it at the end, the way the diary reading
        // body does. The floating button and the dots indicator take the bottom inset as margins to stay above the bar.
        binding.mainHolder.applyHorizontalSystemBarInsets()
        applyBottomNavigationInsets(binding.buttonAddSchedule)
        binding.buttonAddSchedule.applyHorizontalSystemBarMargins()
        setSupportActionBar(binding.toolbar)
        supportActionBar?.run {
            setTitle(R.string.preferences_category_settings)
            setDisplayHomeAsUpEnabled(true)
        }

        // The dots that tell how many pages this screen has sit at the bottom of the window, and from Android 15
        // the window is drawn edge to edge, so without the navigation bar height they end up behind the gesture
        // handle or the button bar. Both flavors share this screen, so the inset is handled here, once.
        applyBottomNavigationInsets(binding.dotsIndicator)

        binding.run {
            buttonAddSchedule.setContent {
                // The temporary alarm is read from the database, so the screen opens it once the answer is in
                // rather than blocking the main thread while the schedule page waits.
                val scope = rememberCoroutineScope()
                CustomElevatedButton(
                    text = getString(R.string.schedule_new),
                    iconResourceId = R.drawable.ic_outline_schedule_24,
                    iconSize = 18.dp,
                ) {
                    // ViewPager2 keeps the page fragments in its own view holders, so the live schedule page has to be
                    // looked up instead of instantiated: the pager already added that fragment, and creating a second
                    // one for the same position would throw. The button only appears on the schedule page, which is the
                    // page the pager holds while the button is visible.
                    val schedulePage =
                        supportFragmentManager.fragments
                            .filterIsInstance<SettingsScheduleFragment>()
                            .firstOrNull()
                    schedulePage?.let { fragment ->
                        scope.launch {
                            fragment.openAlarmDialog(alarmViewModel.makeTemporaryAlarm(), null)
                        }
                    }
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.fragment_settings_schedule, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.openManual -> openSettingsManual()
        }
        return super.onOptionsItemSelected(item)
    }

    /**
     * Opens the manual page for the settings page on screen in the in-app markdown viewer.
     *
     * The app ships one Korean and one English manual (`docs/manual/settings/<slug>.<ko|en>.md`), so every
     * other locale falls back to English. The page title is also the cache file name in
     * [MarkDownViewerActivity], so each page passes a title that is unique among the manual pages and does not
     * collide with the FAQ / Privacy / Licenses pages.
     */
    private fun openSettingsManual() {
        val manualLanguage = if (resources.configuration.locales[0].language == "ko") "ko" else "en"
        val manualUrl = "${MarkdownConstants.SETTINGS_MANUAL_BASE_URL}/${manualSlug()}.$manualLanguage.md"
        TransitionHelper.startActivityWithTransition(
            this,
            Intent(this, MarkDownViewerActivity::class.java).apply {
                putExtra(MarkdownConstants.OPEN_URL_INFO, manualUrl)
                putExtra(MarkdownConstants.OPEN_URL_DESCRIPTION, manualTitle())
                putExtra(MarkdownConstants.FORCE_APPEND_CODE_BLOCK, false)
            },
        )
    }

    abstract fun manualSlug(): String

    abstract fun manualTitle(): String

    fun updateUI() {
        super.onResume()
    }

    fun getProgressContainer() = binding.partialSettingsProgress.progressContainer
}
