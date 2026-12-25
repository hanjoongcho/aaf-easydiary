package me.blog.korn123.easydiary.activities

import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ActivityCustomizationBinding
import me.blog.korn123.easydiary.dialogs.ColorPickerDialog
import me.blog.korn123.easydiary.dialogs.LineColorPickerDialog
import me.blog.korn123.easydiary.enums.Launcher
import me.blog.korn123.easydiary.extensions.*
import me.blog.korn123.easydiary.extensions.setBackgroundWithStroke
import me.blog.korn123.easydiary.helper.*
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * Created by CHO HANJOONG on 2018-02-06.
 * This code based 'Simple-Commons' package
 * You can see original 'Simple-Commons' from below link.
 * https://github.com/SimpleMobileTools/Simple-Commons
 */

class CustomizationActivity : BaseSimpleActivity() {
    private lateinit var activityCustomizationBinding: ActivityCustomizationBinding
    private var curTextColor = 0
    private var curBackgroundColor = 0
    private var curScreenBackgroundColor = 0
    private var curPrimaryColor = 0
    private var hasUnsavedChanges = false
    private var isLineColorPickerVisible = false
    private var curPrimaryLineColorPicker: LineColorPickerDialog? = null
    private var launcher: Launcher? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activityCustomizationBinding = ActivityCustomizationBinding.inflate(layoutInflater)
        activityCustomizationBinding.run {
            setContentView(this.root)
            // The status bar strip is the colored dummyStatusBar above the app bar, so the app bar only takes the
            // horizontal inset; main_holder carries the screen background color, which stays full-bleed behind the
            // cutout, the side navigation bar and the bottom navigation bar while the card stays inward.
            appBarLayout.applyHorizontalSystemBarInsets()
            mainHolder.applyHorizontalSystemBarInsets()
            mainHolder.applyBottomNavigationPadding()

            setSupportActionBar(toolbar)
            supportActionBar?.run {
                setDisplayHomeAsUpEnabled(true)
                setHomeAsUpIndicator(R.drawable.ic_cross)
            }

            updateTextColors(mainHolder)
            updateAppViews(mainHolder)
            updateCardViewPolicy(mainHolder)
            initTextSize(mainHolder)
            updateCustomThemeIcon(config.textColor)
            initColorVariables()
            setupColorsPickers()

            customizationTextColorHolder.setOnClickListener { pickTextColor() }
            customizationBackgroundColorHolder.setOnClickListener { pickBackgroundColor() }
            customizationScreenBackgroundColorHolder.setOnClickListener { pickScreenBackgroundColor() }
            customizationPrimaryColorHolder.setOnClickListener { pickPrimaryColor() }
            autoSetupEasyDiaryTheme.setOnClickListener {
                setCurrentPrimaryColor(Color.parseColor(EASYDIARY_THEME_PRIMARY_COLOR))
                setCurrentBackgroundColor(Color.parseColor(EASYDIARY_THEME_BACKGROUND_COLOR))
                setCurrentScreenBackgroundColor(Color.parseColor(EASYDIARY_THEME_SCREEN_BACKGROUND_COLOR))
                setCurrentTextColor(Color.parseColor(EASYDIARY_THEME_TEXT_COLOR))
                colorChanged()
                launcher = Launcher.EASY_DIARY
            }
            autoSetupDarkTheme.setOnClickListener {
                setCurrentPrimaryColor(Color.parseColor(DARK_THEME_PRIMARY_COLOR))
                setCurrentBackgroundColor(Color.parseColor(DARK_THEME_BACKGROUND_COLOR))
                setCurrentScreenBackgroundColor(Color.parseColor(DARK_THEME_SCREEN_BACKGROUND_COLOR))
                setCurrentTextColor(Color.parseColor(DARK_THEME_TEXT_COLOR))
                colorChanged()
                launcher = Launcher.DARK
            }
            autoSetupGreenTheme.setOnClickListener {
                setCurrentPrimaryColor(Color.parseColor(GREEN_THEME_PRIMARY_COLOR))
                setCurrentBackgroundColor(Color.parseColor(GREEN_THEME_BACKGROUND_COLOR))
                setCurrentScreenBackgroundColor(Color.parseColor(GREEN_THEME_SCREEN_BACKGROUND_COLOR))
                setCurrentTextColor(Color.parseColor(GREEN_THEME_TEXT_COLOR))
                colorChanged()
                launcher = Launcher.GREEN
            }
            autoSetupBrownTheme.setOnClickListener {
                setCurrentPrimaryColor(Color.parseColor(BROWN_THEME_PRIMARY_COLOR))
                setCurrentBackgroundColor(Color.parseColor(BROWN_THEME_BACKGROUND_COLOR))
                setCurrentScreenBackgroundColor(Color.parseColor(BROWN_THEME_SCREEN_BACKGROUND_COLOR))
                setCurrentTextColor(Color.parseColor(BROWN_THEME_TEXT_COLOR))
                colorChanged()
                launcher = Launcher.BROWN
            }

            //  Edge-to-Edge 정책이 활성화 상태가 아닌 경우 인셋 조정이 필요 없으나 방어 코드로 버전 체크를 추가함
            if (isVanillaIceCreamPlus()) {
                ViewCompat.setOnApplyWindowInsetsListener(dummyStatusBar) { v, insets ->
                    val systemBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
                    val layoutParams = v.layoutParams
                    if (layoutParams is ViewGroup.MarginLayoutParams) {
                        layoutParams.height = systemBars.top
                        v.layoutParams = layoutParams
                        v.setBackgroundColor(config.primaryColor)
                    }
                    insets
                }
            }
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!hasUnsavedChanges) finishActivityWithPauseLock()
                }
            },
        )
    }

    override fun onPause() {
        super.onPause()
        pauseLock()
    }

    override fun onResume() {
        super.onResume()
        updateBackgroundColor(curScreenBackgroundColor)
        updateActionbarColor(curPrimaryColor)
        setTheme(getThemeId(curPrimaryColor))

        curPrimaryLineColorPicker?.getSpecificColor()?.apply {
            updateActionbarColor(this)
            setTheme(getThemeId(this))
        }

        FontUtils.setFontsTypeface(applicationContext, null, findViewById(android.R.id.content))
        resumeLock()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_customization, menu)
        menu.findItem(R.id.save).isVisible = hasUnsavedChanges
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.save -> saveChanges()
            android.R.id.home -> finishActivityWithPauseLock()
//            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    override fun getMainViewGroup(): ViewGroup? = findViewById<ViewGroup>(R.id.main_holder)

    private fun updateCustomThemeIcon(color: Int) {
        activityCustomizationBinding.run {
            updateDrawableColorInnerCardView(imageAutoSetupEasyDiaryTheme, color)
            updateDrawableColorInnerCardView(imageAutoSetupDarkTheme, color)
            updateDrawableColorInnerCardView(imageAutoSetupGreenTheme, color)
            updateDrawableColorInnerCardView(imageAutoSetupBrownTheme, color)
        }
    }

    private fun saveChanges() {
        config.apply {
            textColor = curTextColor
            backgroundColor = curBackgroundColor
            screenBackgroundColor = curScreenBackgroundColor
            primaryColor = curPrimaryColor
            isThemeChanged = true
        }
        finish()
        launcher?.let { toggleLauncher(it) }
    }

    private fun initColorVariables() {
        curTextColor = config.textColor
        curBackgroundColor = config.backgroundColor
        curScreenBackgroundColor = config.screenBackgroundColor
        curPrimaryColor = config.primaryColor
    }

    private fun setupColorsPickers() {
        activityCustomizationBinding.run {
            customizationTextColor.setBackgroundWithStroke(curTextColor, curBackgroundColor)
            customizationPrimaryColor.setBackgroundWithStroke(curPrimaryColor, curBackgroundColor)
            customizationBackgroundColor.setBackgroundWithStroke(curBackgroundColor, curBackgroundColor)
            customizationScreenBackgroundColor.setBackgroundWithStroke(curScreenBackgroundColor, curBackgroundColor)
        }
    }

    private fun hasColorChanged(
        old: Int,
        new: Int,
    ) = Math.abs(old - new) > 1

    private fun colorChanged() {
        hasUnsavedChanges = true
        setupColorsPickers()
        invalidateOptionsMenu()
    }

    private fun setCurrentTextColor(color: Int) {
        curTextColor = color
        updateTextColors(activityCustomizationBinding.mainHolder, curTextColor)
        updateCustomThemeIcon(curTextColor)
    }

    private fun setCurrentBackgroundColor(color: Int) {
        curBackgroundColor = color
        updateAppViews(activityCustomizationBinding.mainHolder, curBackgroundColor)
    }

    private fun setCurrentScreenBackgroundColor(color: Int) {
        curScreenBackgroundColor = color
        updateBackgroundColor(color)
    }

    private fun setCurrentPrimaryColor(color: Int) {
        curPrimaryColor = color
        setCurrentScreenBackgroundColor(color.darkenColor(AUTO_SETUP_SCREEN_BACKGROUND_DARKEN_COLOR))
        updateActionbarColor(color)
    }

    private fun pickTextColor() {
        ColorPickerDialog(this, curTextColor) {
            if (hasColorChanged(curTextColor, it)) {
                setCurrentTextColor(it)
                colorChanged()
            }
        }
    }

    private fun pickBackgroundColor() {
        ColorPickerDialog(this, curBackgroundColor) {
            if (hasColorChanged(curBackgroundColor, it)) {
                setCurrentBackgroundColor(it)
                colorChanged()
            }
        }
    }

    private fun pickScreenBackgroundColor() {
        ColorPickerDialog(this, curScreenBackgroundColor) {
            if (hasColorChanged(curScreenBackgroundColor, it)) {
                setCurrentScreenBackgroundColor(it)
                colorChanged()
            }
        }
    }

    private fun pickPrimaryColor() {
        isLineColorPickerVisible = true
        curPrimaryLineColorPicker =
            LineColorPickerDialog(this, curPrimaryColor) { wasPositivePressed, color ->
                curPrimaryLineColorPicker = null
                isLineColorPickerVisible = false
                if (wasPositivePressed) {
                    if (hasColorChanged(curPrimaryColor, color)) {
                        setCurrentPrimaryColor(color)
                        colorChanged()
                        setTheme(getThemeId(color))
                    }
                } else {
                    updateActionbarColor(curPrimaryColor)
                    setTheme(getThemeId(curPrimaryColor))
                    updateBackgroundColor(curScreenBackgroundColor)
                }
            }.apply {
                setDarkenColorOptionChangeListener(config.enableStatusBarDarkenColor) { enableStatusBarDarkenColor, color ->
                    config.enableStatusBarDarkenColor = enableStatusBarDarkenColor
                    updateStatusBarColor(color)
                }
            }
    }
}
