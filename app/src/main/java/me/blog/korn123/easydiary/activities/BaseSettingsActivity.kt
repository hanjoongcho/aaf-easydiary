package me.blog.korn123.easydiary.activities

import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DotIndicatorPager2Adapter
import me.blog.korn123.easydiary.databinding.ActivityBaseSettingsBinding
import me.blog.korn123.easydiary.extensions.applyBottomNavigationInsets
import me.blog.korn123.easydiary.fragments.SettingsScheduleFragment
import me.blog.korn123.easydiary.presentation.alarm.AlarmViewModel
import me.blog.korn123.easydiary.presentation.components.CustomElevatedButton

abstract class BaseSettingsActivity : EasyDiaryActivity() {
    protected lateinit var binding: ActivityBaseSettingsBinding
    protected val alarmViewModel: AlarmViewModel by viewModels()
    lateinit var dotIndicatorPager2Adapter: DotIndicatorPager2Adapter

    var currentPosition = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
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
                    val schedulePage =
                        dotIndicatorPager2Adapter.instantiateItem(binding.viewPager, binding.viewPager.currentItem) as? SettingsScheduleFragment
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
            R.id.openManual -> {
                val customTabsIntent =
                    CustomTabsIntent.Builder().setUrlBarHidingEnabled(false).build()
                customTabsIntent.launchUrl(
                    this@BaseSettingsActivity,
                    Uri.parse(manualUrl()),
                )
            }
        }
        return super.onOptionsItemSelected(item)
    }

    abstract fun manualUrl(): String

    fun updateUI() {
        super.onResume()
    }

    fun getProgressContainer() = binding.partialSettingsProgress.progressContainer
}
