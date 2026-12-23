package me.blog.korn123.easydiary.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.viewpager2.widget.ViewPager2
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DotIndicatorPager2Adapter
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.fragments.SettingsAppInfoFragment
import me.blog.korn123.easydiary.fragments.SettingsBasicFragment
import me.blog.korn123.easydiary.fragments.SettingsFontFragment
import me.blog.korn123.easydiary.fragments.SettingsLocalBackupFragment
import me.blog.korn123.easydiary.fragments.SettingsLockFragment
import me.blog.korn123.easydiary.fragments.SettingsScheduleFragment
import me.blog.korn123.easydiary.helper.SettingConstants

class SettingsActivity : BaseSettingsActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val fragmentList =
            arrayListOf(
                SettingsBasicFragment(),
                SettingsFontFragment(),
                SettingsLockFragment(),
                SettingsLocalBackupFragment(),
                SettingsScheduleFragment(),
                SettingsAppInfoFragment(),
            )
        dotIndicatorPager2Adapter = DotIndicatorPager2Adapter(supportFragmentManager, lifecycle, fragmentList)
        binding.run {
            viewPager.adapter = dotIndicatorPager2Adapter
            val pageChangeCallback =
                object : ViewPager2.OnPageChangeCallback() {
                    override fun onPageSelected(position: Int) {
                        currentPosition = position
                        supportActionBar?.run {
                            when (position) {
                                0 -> {
                                    title = getString(R.string.preferences_category_settings)
                                    subtitle = String.EMPTY
                                    buttonAddSchedule.visibility = View.GONE
                                }

                                1 -> {
                                    title = getString(R.string.preferences_category_font)
                                    subtitle = String.EMPTY
                                    buttonAddSchedule.visibility = View.GONE
                                }

                                2 -> {
                                    title = getString(R.string.preferences_category_lock)
                                    subtitle = String.EMPTY
                                    buttonAddSchedule.visibility = View.GONE
                                }

                                3 -> {
                                    title = getString(R.string.preferences_category_backup_restore_device)
                                    subtitle = getString(R.string.preferences_category_backup_restore_device_sub)
                                    pauseLock()
                                    updateUI()
                                    buttonAddSchedule.visibility = View.GONE
                                }

                                4 -> {
                                    title = getString(R.string.preferences_category_schedule)
                                    subtitle = String.EMPTY
                                    buttonAddSchedule.visibility = View.VISIBLE
                                }

                                else -> {
                                    title = getString(R.string.preferences_category_information)
                                    subtitle = String.EMPTY
                                    buttonAddSchedule.visibility = View.GONE
                                }
                            }
                        }
                        invalidateOptionsMenu()
                    }
                }
            viewPager.registerOnPageChangeCallback(pageChangeCallback)
            pageChangeCallback.onPageSelected(viewPager.currentItem)
            dotsIndicator.attachTo(viewPager)
            getProgressContainer().setOnTouchListener { _, _ -> true }
            showSchedulePageIfRequested(intent)
        }
    }

    /**
     * A scheduled backup that could not reach its folder opens this screen on the schedule page, so the schedule whose
     * folder has to be picked again is one tap away. The page index is this flavor's list.
     */
    private fun showSchedulePageIfRequested(intent: Intent) {
        if (intent.getBooleanExtra(SettingConstants.OPEN_SCHEDULE_SETTINGS, false)) binding.viewPager.currentItem = 4
    }

    /**
     * That same tap can arrive while this screen is already open: `CLEAR_TOP or SINGLE_TOP` reuses this instance and
     * hands the intent here instead of stacking a second settings screen, so the page switch is repeated.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        showSchedulePageIfRequested(intent)
    }

    /**
     * The manual file (docs/manual/settings/<slug>.<ko|en>.md) for the page on screen, in this flavor's page order.
     */
    override fun manualSlug(): String =
        when (currentPosition) {
            0 -> "basic-settings"
            1 -> "font-settings"
            2 -> "lock-settings"
            3 -> "backup-and-restore-device"
            4 -> "schedule-settings"
            else -> "application-information"
        }

    /**
     * Shown as the viewer's title and used as its cache file name, so it has to differ from every other manual
     * page and from the FAQ / Privacy / Licenses titles in every locale.
     */
    override fun manualTitle(): String =
        when (currentPosition) {
            0 -> getString(R.string.preferences_category_settings)
            1 -> getString(R.string.preferences_category_font)
            2 -> getString(R.string.preferences_category_lock)
            3 -> getString(R.string.preferences_category_backup_restore_device)
            4 -> getString(R.string.preferences_category_schedule)
            else -> getString(R.string.preferences_category_information)
        }
}
