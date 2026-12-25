package me.blog.korn123.easydiary.activities

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.graphics.drawable.toDrawable
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.enableEdgeToEdgeCompat
import me.blog.korn123.easydiary.extensions.getPermissionString
import me.blog.korn123.easydiary.extensions.getThemeId
import me.blog.korn123.easydiary.extensions.hasPermission
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.updateStatusBarColor
import me.blog.korn123.easydiary.helper.SettingConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.symbol.CustomSymbolEditorActivity

/**
 * Created by CHO HANJOONG on 2017-11-25.
 * This code based 'Simple-Commons' package
 * You can see original 'Simple-Commons' from below link.
 * https://github.com/SimpleMobileTools/Simple-Commons
 */

open class BaseSimpleActivity : AppCompatActivity() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    var actionOnPermission: ((granted: Boolean) -> Unit)? = null
    var isAskingPermissions = false
    var useDynamicTheme = true

    /**
     * Called with the tab of the custom symbol the symbol editor finished with (issue #352).
     *
     * The symbol picker is a dialog on top of the screen that opened it, and the editor is an activity in front of
     * both, so the picker cannot read the result itself: it leaves this callback here while it is open and builds its
     * tabs again when a symbol was added, renamed, moved or deleted. `null` keeps a screen that never opened the
     * picker from holding anything.
     */
    var onCustomSymbolChanged: ((category: String?) -> Unit)? = null

    /** The symbol the editor in front of this screen was opened for, read back when it returns. */
    private var editedCustomSymbolCategory: String? = null

    private val customSymbolEditor =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val category = result.data?.getStringExtra(CustomSymbolEditorActivity.EXTRA_RESULT_CATEGORY) ?: editedCustomSymbolCategory
            editedCustomSymbolCategory = null
            if (result.resultCode == Activity.RESULT_OK) onCustomSymbolChanged?.invoke(category)
        }

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreate(savedInstanceState: Bundle?) {
        if (useDynamicTheme) {
            setTheme(getThemeId())
//            setTheme(R.style.AppTheme_AAF)
        }

        super.onCreate(savedInstanceState)

        // The common edge-to-edge entry point (issue #547): Android 15+ draws the window edge to edge for every
        // activity of the app, so every screen gets its system bar insets handled from this one place. Below Android
        // 15 this is a no-op and the window keeps fitting the system windows as before.
        enableEdgeToEdgeCompat()
    }

    override fun onResume() {
        super.onResume()
        if (useDynamicTheme) {
            setTheme(getThemeId())
            updateBackgroundColor(config.screenBackgroundColor)
        }
        updateActionbarColor()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                finishActivityWithPauseLock()
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        isAskingPermissions = false
        if (requestCode == SettingConstants.GENERIC_PERM_HANDLER && grantResults.isNotEmpty()) {
            actionOnPermission?.invoke(grantResults[0] == 0)
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    open fun updateBackgroundColor(color: Int = config.screenBackgroundColor) {
        val mainView: ViewGroup? = getMainViewGroup()
        mainView?.run {
//            setBackgroundColor(ColorUtils.setAlphaComponent(color, 255))
            setBackgroundColor(color)
        }
    }

    open fun getMainViewGroup(): ViewGroup? = null
    //    open fun getBackgroundAlpha(): Int = 255

    fun updateActionbarColor(color: Int = config.primaryColor) {
        supportActionBar?.setBackgroundDrawable(color.toDrawable())
//        supportActionBar?.title = Html.fromHtml("<font color='${color.getContrastColor().toHex()}'>${supportActionBar?.title}</font>")
        updateStatusBarColor(color)

        setTaskDescription(ActivityManager.TaskDescription(null, null, color))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val taskDescription =
                ActivityManager.TaskDescription
                    .Builder()
                    .setPrimaryColor(color)
                    .build()
            setTaskDescription(taskDescription)
        } else {
            setTaskDescription(ActivityManager.TaskDescription(null, null, color))
        }
    }

    fun handlePermission(
        permissionId: Int,
        callback: (granted: Boolean) -> Unit,
    ) {
        actionOnPermission = null
        if (hasPermission(permissionId)) {
            callback(true)
        } else {
            isAskingPermissions = true
            actionOnPermission = callback
            ActivityCompat.requestPermissions(
                this,
                arrayOf(getPermissionString(permissionId)),
                SettingConstants.GENERIC_PERM_HANDLER,
            )
        }
    }

    protected fun finishActivityWithPauseLock() {
        pauseLock()
        TransitionHelper.finishActivityWithTransition(this@BaseSimpleActivity)
    }

    /**
     * Opens the editor that adds a picture as a symbol of [category], the tab whose `+` tile was tapped (issue #352).
     */
    fun addCustomSymbol(category: String) {
        editedCustomSymbolCategory = category
        customSymbolEditor.launch(CustomSymbolEditorActivity.newIntent(this, category))
    }

    /** Opens the editor of the stored symbol [sequence], where its name, tab and deletion are changed (issue #352). */
    fun editCustomSymbol(sequence: Int) {
        editedCustomSymbolCategory = null
        customSymbolEditor.launch(CustomSymbolEditorActivity.editIntent(this, sequence))
    }
}
