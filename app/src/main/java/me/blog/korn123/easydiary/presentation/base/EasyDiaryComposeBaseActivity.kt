package me.blog.korn123.easydiary.presentation.base

import android.content.Intent
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import me.blog.korn123.easydiary.activities.BaseSimpleActivity
import me.blog.korn123.easydiary.extensions.applyPolicyForRecentApps
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.getStatusBarColor
import me.blog.korn123.easydiary.extensions.isBelowVanillaIceCream
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.resumeLock
import me.blog.korn123.easydiary.helper.ShakeDetector
import me.blog.korn123.easydiary.helper.TransitionConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.settings.QuickSettingsActivity
import me.blog.korn123.easydiary.presentation.diary.DiaryViewModel
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel

open class EasyDiaryComposeBaseActivity :
    BaseSimpleActivity(),
    ShakeDetector.Listener {
    protected val settingsViewModel: SettingsViewModel by viewModels()
    protected val diaryViewModel: DiaryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (config.enableShakeDetector) setupMotionSensor()

        if (isBelowVanillaIceCream()) {
            // The status bar color is deprecated from API 35, where the system draws the bar edge to edge and ignores
            // the color, so it is only set below that version.
            @Suppress("DEPRECATION")
            window.statusBarColor = getStatusBarColor(config.primaryColor)
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    finishActivityWithTransition()
                }
            },
        )
    }

    override fun onResume() {
        super.onResume()

        updateShakeDetectorState()

        resumeLock()
        applyPolicyForRecentApps()
    }

    override fun onPause() {
        super.onPause()

        mShakeDetector?.stop()
        pauseLock()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
//        hideSystemBars()
    }

    override fun hearShake() {
        if (this is QuickSettingsActivity) {
            return
        } else {
            TransitionHelper.startActivityWithTransition(
                this,
                Intent(this, QuickSettingsActivity::class.java),
            )
        }
    }

    fun finishActivityWithTransition(type: Int = TransitionConstants.DEFAULT) {
        TransitionHelper.finishActivityWithTransition(this@EasyDiaryComposeBaseActivity, type)
    }

    private var mSensorManager: SensorManager? = null
    private var mShakeDetector: ShakeDetector? = null

    private fun setupMotionSensor() {
        mSensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        mShakeDetector =
            ShakeDetector(this).apply { sensitivity = ShakeDetector.Sensitivity.LIGHT }
    }

    /** Starts or stops the shake detector to match the current setting. Safe to call on every resume. */
    private fun updateShakeDetectorState() {
        if (config.enableShakeDetector) {
            if (mShakeDetector == null) setupMotionSensor()
            mSensorManager?.let { mShakeDetector?.start(it) }
        } else {
            mShakeDetector?.stop()
        }
    }
}
