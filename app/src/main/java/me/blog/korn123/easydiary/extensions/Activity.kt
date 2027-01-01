package me.blog.korn123.easydiary.extensions

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Point
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.EditText
import android.widget.GridView
import android.widget.ImageView
import android.widget.ListView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.AbstractComposeView
import androidx.core.app.ActivityCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.BaseSimpleActivity
import me.blog.korn123.easydiary.activities.EasyDiaryActivity
import me.blog.korn123.easydiary.adapters.DiaryWeatherItemAdapter
import me.blog.korn123.easydiary.adapters.OptionItemAdapter
import me.blog.korn123.easydiary.adapters.SymbolPagerAdapter
import me.blog.korn123.easydiary.databinding.DialogTitleBinding
import me.blog.korn123.easydiary.dialogs.Release
import me.blog.korn123.easydiary.dialogs.WhatsNewDialog
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import me.blog.korn123.easydiary.domain.model.DiarySymbol
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.enums.GridSpanMode
import me.blog.korn123.easydiary.helper.CommonSymbolItems
import me.blog.korn123.easydiary.helper.DIARY_EXECUTION_MODE
import me.blog.korn123.easydiary.helper.EXECUTION_MODE_ACCESS_FROM_OUTSIDE
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_M
import me.blog.korn123.easydiary.helper.FingerprintLockConstants
import me.blog.korn123.easydiary.helper.PERMISSION_ACCESS_COARSE_LOCATION
import me.blog.korn123.easydiary.helper.PERMISSION_ACCESS_FINE_LOCATION
import me.blog.korn123.easydiary.helper.PinLockConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.helper.startActivityWithAnimation
import me.blog.korn123.easydiary.presentation.fingerprintlock.FingerprintLockActivity
import me.blog.korn123.easydiary.presentation.pinlock.PinLockActivity
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategories
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategoryPage
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.views.MyTextView
import me.blog.korn123.easydiary.views.SymbolTabStrip

/***************************************************************************************************
 *   Hilt EntryPoint for Repository access in extensions
 ***************************************************************************************************/

/***************************************************************************************************
 *   Confirm Permissions
 *
 ***************************************************************************************************/
fun Activity.confirmPermission(
    permissions: Array<String>,
    requestCode: Int,
) {
    if (permissions.any { permission -> ActivityCompat.shouldShowRequestPermissionRationale(this, permission) }) {
        showAlertDialog(
            message = getString(R.string.permission_confirmation_dialog_message),
            positiveListener = { _, _ -> ActivityCompat.requestPermissions(this, permissions, requestCode) },
            negativeListener = null,
            dialogMode = DialogMode.DEFAULT,
            paramTitle = getString(R.string.permission_confirmation_dialog_title),
        )
    } else {
        ActivityCompat.requestPermissions(this, permissions, requestCode)
    }
}

/***************************************************************************************************
 *   Messages
 *
 ***************************************************************************************************/
fun Activity.makeSnackBar(
    message: String,
    duration: Int = Snackbar.LENGTH_SHORT,
) {
    Snackbar
        .make(findViewById(android.R.id.content), message, duration)
        .setBackgroundTint(config.primaryColor)
        .setTextColor(Color.WHITE)
        .setAction("Action", null)
        .show()
}

/***************************************************************************************************
 *   Screen Dimension
 *
 ***************************************************************************************************/

fun Activity.isLandScape(): Boolean = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

fun Activity.actionBarHeight(): Int {
    val typedValue = TypedValue()
    var actionBarHeight = 0
    if (theme.resolveAttribute(android.R.attr.actionBarSize, typedValue, true)) {
        actionBarHeight = TypedValue.complexToDimensionPixelSize(typedValue.data, resources.displayMetrics)
    }
    return actionBarHeight
}

fun Activity.statusBarHeight(): Int {
    var statusBarHeight = 0
    val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
    if (resourceId > 0) {
        statusBarHeight = resources.getDimensionPixelSize(resourceId)
    }
    return statusBarHeight
}

fun Activity.navigationBarHeight(): Int {
    var navigationBarHeight = 0
    val resourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
    if (resourceId > 0) {
        navigationBarHeight = resources.getDimensionPixelSize(resourceId)
    }
    return navigationBarHeight
}

fun Activity.getDefaultDisplay(): Point {
    val display = windowManager.defaultDisplay
    val size = Point()
    display.getSize(size)
    return size
}

/**
 * A ComposeView cannot keep a window insets listener of its own. Compose (from 1.9, the ComposeView of every Compose
 * screen here) registers its own insets listener (`androidx.compose.ui.layout.InsetsListener`, the source of the
 * `WindowInsets` values and animations of the composition) on the ComposeView when the AndroidComposeView inside it
 * attaches, which replaces any listener set on the ComposeView beforehand, and clears it again when that view detaches.
 * The margins a ComposeView takes ([applyBottomNavigationInsets], [applyHorizontalSystemBarMargins]) are therefore
 * applied by a listener on the view that holds it, which stays in the window's insets dispatch without competing with
 * Compose for the ComposeView's listener slot.
 */
private fun View.insetsHost(): View = if (this is AbstractComposeView) (parent as? View) ?: this else this

/**
 * Installs the single window insets listener an edge-to-edge view takes, applying whichever of the horizontal padding
 * ([applyHorizontalSystemBarInsets]), the horizontal margins ([applyHorizontalSystemBarMargins]), the bottom
 * margin ([applyBottomNavigationInsets]), the bottom padding ([applyBottomNavigationPadding]) and the bottom padding
 * that also keeps clear of the keyboard ([applyBottomImePadding]) the screen asked for on the same view. One listener
 * per view, so two of them can sit on the same view instead of the last call replacing the first.
 *
 * The view is also the host of the ComposeViews under it that take margins ([insetsHost]): that listener reads the
 * insets of the host and gives each of them their margins, because a listener on the ComposeView itself is replaced
 * by Compose.
 *
 * Each value the layout itself asks for is kept in a keyed tag, so an inset dispatched again (resize, rotation, bar
 * visibility change) does not stack the system bar a second time. The horizontal insets are consumed from the
 * insets handed to the children when the view takes them as padding or as margins: in either case the view itself
 * already sits inside the horizontal safe area, so its children (a Compose `navigationBarsPadding()` inside a
 * ComposeView included) must not apply the side bar again. A view that takes only one side of the horizontal insets
 * as padding (`applyHorizontalSystemBarInsets(applyLeft = false / applyRight = false)`) consumes only that side, so
 * the other side stays available to its children. A hosted ComposeView is the exception: the host consumes nothing,
 * so the siblings keep their insets and the Compose composition keeps its own insets; the screen consumes the
 * horizontal bar inside its composition where the content pads for the navigation bar as well. The bottom inset is
 * consumed the same way when the view takes it as bottom padding: its content is already above the navigation bar,
 * so a ComposeView inside must not pad for the bar a second time.
 *
 * The flags are read again on every dispatch, so a view whose insets change with the state of the screen (a pane that
 * starts or stops touching a screen edge when a sibling is shown or hidden) can call the helper again to update them.
 * A side whose flag was cleared goes back to the padding the layout itself asked for instead of keeping the inset of
 * the earlier state.
 */
private fun View.ensureEdgeToEdgeInsetsListener() {
    if (getTag(R.id.edge_to_edge_insets_listener) != null) return
    setTag(R.id.edge_to_edge_insets_listener, true)
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.edgeToEdgeInsets()
        val bottomBar = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        val bottomIme = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val padsLeft = v.getTag(R.id.edge_to_edge_horizontal_padding_left) != null
        val padsRight = v.getTag(R.id.edge_to_edge_horizontal_padding_right) != null
        val padsBottom = v.getTag(R.id.edge_to_edge_bottom_padding) != null
        val padsBottomIme = v.getTag(R.id.edge_to_edge_bottom_ime_padding) != null
        val bottomPaddingInset = if (padsBottomIme) maxOf(bottomBar, bottomIme) else bottomBar
        val baseLeft = v.getTag(R.id.base_padding_left) as? Int
        val baseRight = v.getTag(R.id.base_padding_right) as? Int
        val baseBottom = v.getTag(R.id.base_padding_bottom) as? Int
        if (padsLeft || padsRight || padsBottom || padsBottomIme || baseLeft != null || baseRight != null || baseBottom != null) {
            val left =
                when {
                    padsLeft ->
                        (baseLeft ?: v.startPaddingForInset().also { v.setTag(R.id.base_padding_left, it) }) +
                            bars.left
                    baseLeft != null -> baseLeft
                    else -> null
                }
            val right =
                when {
                    padsRight ->
                        (baseRight ?: v.endPaddingForInset().also { v.setTag(R.id.base_padding_right, it) }) +
                            bars.right
                    baseRight != null -> baseRight
                    else -> null
                }
            val bottom =
                if (padsBottom || padsBottomIme) {
                    (baseBottom ?: v.bottomPaddingForInset().also { v.setTag(R.id.base_padding_bottom, it) }) +
                        bottomPaddingInset
                } else {
                    baseBottom
                }
            v.updateInsetPadding(left = left, right = right, bottom = bottom)
        }
        val marginsHorizontally = v.getTag(R.id.edge_to_edge_horizontal_margin) != null
        val marginsBottom = v.getTag(R.id.edge_to_edge_bottom_margin) != null
        if (marginsHorizontally || marginsBottom) {
            v.applyInsetsMargins(bars, bottomBar, marginsHorizontally, marginsBottom)
        }
        (v.getTag(R.id.edge_to_edge_inset_targets) as? List<*>)?.forEach { target ->
            if (target is View) {
                target.applyInsetsMargins(
                    bars,
                    bottomBar,
                    target.getTag(R.id.edge_to_edge_horizontal_margin) != null,
                    target.getTag(R.id.edge_to_edge_bottom_margin) != null,
                )
            }
        }
        val consumeLeft = padsLeft || marginsHorizontally
        val consumeRight = padsRight || marginsHorizontally
        val padsBottomAny = padsBottom || padsBottomIme
        if (consumeLeft || consumeRight || padsBottomAny) {
            insets.inset(
                if (consumeLeft) bars.left else 0,
                0,
                if (consumeRight) bars.right else 0,
                if (padsBottomAny) bottomPaddingInset else 0,
            )
        } else {
            insets
        }
    }
}

/**
 * Adds the horizontal system bar insets to the view's left/right margins and the bottom navigation bar inset to its
 * bottom margin, as far as the view asked for them. The margin the layout itself asks for is remembered in a keyed
 * tag, so a later dispatch does not stack the inset a second time.
 */
private fun View.applyInsetsMargins(bars: Insets, bottomBar: Int, horizontal: Boolean, bottom: Boolean) {
    if (!(horizontal || bottom)) return
    val params = layoutParams
    if (params !is ViewGroup.MarginLayoutParams) return
    if (horizontal) {
        val baseLeftMargin =
            (getTag(R.id.base_left_margin) as? Int)
                ?: params.leftMargin.also { setTag(R.id.base_left_margin, it) }
        val baseRightMargin =
            (getTag(R.id.base_right_margin) as? Int)
                ?: params.rightMargin.also { setTag(R.id.base_right_margin, it) }
        params.leftMargin = baseLeftMargin + bars.left
        params.rightMargin = baseRightMargin + bars.right
    }
    if (bottom) {
        val baseBottomMargin =
            (getTag(R.id.base_bottom_margin) as? Int)
                ?: params.bottomMargin.also { setTag(R.id.base_bottom_margin, it) }
        params.bottomMargin = baseBottomMargin + bottomBar
    }
    layoutParams = params
}

/**
 * Has this view apply the margins of [target] from its own insets listener. Used for the ComposeViews, whose own
 * listener Compose replaces ([insetsHost]).
 */
@Suppress("UNCHECKED_CAST")
private fun View.registerInsetTarget(target: View) {
    val targets =
        getTag(R.id.edge_to_edge_inset_targets) as? MutableList<View>
            ?: mutableListOf<View>().also { setTag(R.id.edge_to_edge_inset_targets, it) }
    if (target !in targets) targets.add(target)
}

/**
 * The horizontal padding an edge-to-edge view starts from. A CardView draws its background behind its content padding
 * and ignores `setPadding()`, so for a card the content padding is where the inset belongs.
 */
private fun View.startPaddingForInset(): Int = if (this is CardView) contentPaddingLeft else paddingLeft

private fun View.endPaddingForInset(): Int = if (this is CardView) contentPaddingRight else paddingRight

private fun View.bottomPaddingForInset(): Int = if (this is CardView) contentPaddingBottom else paddingBottom

private fun View.updateInsetPadding(left: Int? = null, right: Int? = null, bottom: Int? = null) {
    if (this is CardView) {
        setContentPadding(
            left ?: contentPaddingLeft,
            contentPaddingTop,
            right ?: contentPaddingRight,
            bottom ?: contentPaddingBottom,
        )
    } else {
        updatePadding(
            left = left ?: paddingLeft,
            right = right ?: paddingRight,
            bottom = bottom ?: paddingBottom,
        )
    }
}

/**
 * Adds bottom margin equal to the navigation bar height to the given view
 * when the application screen extends into the bottom navigation area.
 * Version check is omitted since Edge-to-Edge mode is not forced below SDK 35.
 *
 * The margin the layout itself asks for is kept: the inset is added to it, and the value read before the first
 * dispatch is remembered in a keyed tag, so an inset dispatched again (resize, rotation, bar visibility change)
 * does not stack the system bar a second time.
 *
 * A ComposeView takes the margin through its host's listener ([insetsHost]): Compose replaces the listener of the
 * ComposeView itself, so a listener set there would never run.
 */
fun Activity.applyBottomNavigationInsets(view: View) {
    view.setTag(R.id.edge_to_edge_bottom_margin, true)
    val host = view.insetsHost()
    if (host !== view) host.registerInsetTarget(view)
    host.ensureEdgeToEdgeInsetsListener()
    ViewCompat.requestApplyInsets(host)
}

/**
 * Adds the navigation bar height to the view's bottom padding (or to the bottom content padding of a CardView, which
 * ignores `setPadding()`) on Android 15+ edge-to-edge. Give this to a content container that carries a background
 * color (the screen background of `main_holder`, a colored card): its background is drawn across its padding, so the
 * color stays full-bleed behind the translucent navigation bar while the content stops above the bar. Unlike
 * [applyBottomNavigationInsets], which moves the view itself up with a margin and leaves the window background
 * showing as a flat strip behind the bar, the color the screen already shows continues behind the bar.
 *
 * The bottom padding the layout itself asks for is kept: the inset is added to it, and the value read before the
 * first dispatch is remembered in a keyed tag, so an inset dispatched again (resize, rotation, bar visibility
 * change) does not stack the system bar a second time. Can be combined with [applyHorizontalSystemBarInsets] on the
 * same view. The applied bottom inset is consumed from the insets handed to the children: the content already sits
 * above the bar, so a ComposeView inside must not pad for the bar a second time with `navigationBarsPadding()`.
 */
fun View.applyBottomNavigationPadding() {
    setTag(R.id.edge_to_edge_bottom_padding, true)
    ensureEdgeToEdgeInsetsListener()
    ViewCompat.requestApplyInsets(this)
}

/**
 * Keeps the content of a view above the keyboard and the navigation bar on Android 15+ edge-to-edge, where the window
 * is no longer resized for the keyboard (`adjustResize` is ignored), by adding whichever of the IME and the navigation
 * bar is taller to the view's bottom padding (or to the bottom content padding of a CardView, which ignores
 * `setPadding()`). Give this to a view that carries a background color (the diary editor's card): its background is
 * drawn across its padding, so the color stays full-bleed behind the gesture navigation bar while its content stops
 * above the bar and above the keyboard when it opens. A bottom margin on a transparent parent instead lifts the
 * colored view itself and leaves the window background showing as a white strip behind the bar.
 *
 * Can be combined with [applyHorizontalSystemBarInsets] on the same view: the shared listener adds the horizontal
 * insets and this bottom inset to the same padding. The bottom padding the layout itself asks for is kept in a keyed
 * tag, so an inset dispatched again (resize, rotation, keyboard show/hide) does not stack the bar a second time. The
 * applied bottom inset is consumed from the insets handed to the children. Below Android 15 the window fits the
 * system windows and resizes for the keyboard itself, so nothing is added.
 */
fun View.applyBottomImePadding() {
    if (!isVanillaIceCreamPlus()) return
    setTag(R.id.edge_to_edge_bottom_ime_padding, true)
    ensureEdgeToEdgeInsetsListener()
    ViewCompat.requestApplyInsets(this)
}

/**
 * The insets an edge-to-edge screen keeps its content clear of: the system bars (status bar, navigation bar and, in
 * landscape with 3 button navigation, the bar at one side of the screen) and the display cutout.
 */
private fun WindowInsetsCompat.edgeToEdgeInsets() =
    getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

/**
 * Turns on edge-to-edge drawing on Android 15 and up, where the app targets a recent SDK and the system draws every
 * window edge to edge anyway. Below Android 15 the window keeps fitting the system windows - and the
 * `window.statusBarColor` / `window.navigationBarColor` calls keep the bar colors of those releases - so the
 * appearance of older devices is left untouched.
 *
 * The icon colors of the bars are taken from the attributes of the current theme, which is what the framework applied
 * before this call existed, so a screen does not get its bar icons recolored by adopting edge to edge. Screens that
 * set their own appearance follow up with [applyFullScreenStatusBarTheme], [updateStatusBarAppearance] or
 * [updateNavigationBarAppearance].
 */
fun Activity.enableEdgeToEdgeCompat() {
    if (!isVanillaIceCreamPlus()) return
    val componentActivity = this as? ComponentActivity ?: return
    val typedValue = TypedValue()
    val lightStatusBarIcons =
        theme.resolveAttribute(android.R.attr.windowLightStatusBar, typedValue, true) && typedValue.data != 0
    val lightNavigationBarIcons =
        theme.resolveAttribute(android.R.attr.windowLightNavigationBar, typedValue, true) && typedValue.data != 0
    componentActivity.enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { !lightStatusBarIcons },
        navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { !lightNavigationBarIcons },
    )
}

/**
 * Keeps the content of an edge-to-edge screen between the display cutout and the navigation bar at the side of the
 * screen in landscape (3 button navigation places the bar at one side), by adding the horizontal insets to the view's
 * left/right padding. The view's own background is drawn across its padding, so give this to the view that carries a
 * screen's background color (content container, card): the color then stays full-bleed behind the cutout and the side
 * bar while the content moves inward. Padding an uncolored root layout would leave the window background showing as a
 * white strip instead.
 *
 * Only the horizontal insets are taken here: the status bar is handled by the app bar ([applyAppBarSystemBarInsets])
 * or the screen itself, and the bottom by [applyBottomNavigationInsets], [applyBottomNavigationPadding] or
 * [applyBottomImePadding], so a bar is never added twice. The applied insets are consumed from the insets handed to
 * the children.
 *
 * The padding the layout itself asks for is kept in a keyed tag, so an inset dispatched again (resize, rotation, bar
 * visibility change) does not stack the system bar a second time. Can be combined with [applyBottomNavigationInsets],
 * [applyBottomNavigationPadding] or [applyBottomImePadding] on the same view.
 *
 * [applyLeft] and [applyRight] let a layout of horizontal siblings give each screen edge to the block that touches
 * it: in landscape the blocks of the diary editor sit side by side, one at the left edge and one at the right edge,
 * and giving both the left and the right inset would add the cutout or the side navigation bar to the inner seam
 * between them as well. The sides not taken here are left unconsumed for the children. Calling this again with a side
 * turned off clears it, so the view returns to the padding the layout asked for on that side (a pane whose sibling
 * is shown or hidden can change which edges it touches).
 */
fun View.applyHorizontalSystemBarInsets(applyLeft: Boolean = true, applyRight: Boolean = true) {
    setTag(R.id.edge_to_edge_horizontal_padding_left, if (applyLeft) true else null)
    setTag(R.id.edge_to_edge_horizontal_padding_right, if (applyRight) true else null)
    ensureEdgeToEdgeInsetsListener()
    ViewCompat.requestApplyInsets(this)
}

/**
 * Keeps an overlay view with no background of its own (a floating button in a corner of the screen) inside the
 * horizontal safe area by adding the horizontal insets to its left/right margins. Can be combined with
 * [applyBottomNavigationInsets] on the same view. The applied insets are consumed from the insets handed to the
 * children, so a ComposeView inside it does not pad for the side bar a second time through `navigationBarsPadding()`.
 *
 * A ComposeView takes the margins through its host's listener ([insetsHost]): Compose registers its own insets
 * listener on the ComposeView when the composition attaches, replacing any listener set there beforehand, so a
 * listener set on the ComposeView itself would never run.
 */
fun View.applyHorizontalSystemBarMargins() {
    setTag(R.id.edge_to_edge_horizontal_margin, true)
    val host = insetsHost()
    if (host !== this) host.registerInsetTarget(this)
    host.ensureEdgeToEdgeInsetsListener()
    ViewCompat.requestApplyInsets(host)
}

/**
 * Lets an app bar extend its background behind the status bar and, in landscape, behind the display cutout and the
 * navigation bar at the side of the screen, and keeps its content clear of them by adding the insets to the app bar's
 * padding. An AppBarLayout carries `?attr/colorPrimary` as its background, which is drawn across its padding, so the
 * bar stays full-bleed behind the cutout while the toolbar and its title move inward. It replaces
 * `android:fitsSystemWindows="true"`, so the app bar and the screen's own inset handling do not contend for the same
 * inset.
 *
 * The applied insets are consumed from the insets handed to the children, as `fitsSystemWindows` did, so a
 * [CollapsingToolbarLayout] inside the app bar does not add the status bar height a second time to its title.
 */
fun View.applyAppBarSystemBarInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.edgeToEdgeInsets()
        val baseLeft = (v.getTag(R.id.base_padding_left) as? Int) ?: v.paddingLeft.also { v.setTag(R.id.base_padding_left, it) }
        val baseTop = (v.getTag(R.id.base_padding_top) as? Int) ?: v.paddingTop.also { v.setTag(R.id.base_padding_top, it) }
        val baseRight = (v.getTag(R.id.base_padding_right) as? Int) ?: v.paddingRight.also { v.setTag(R.id.base_padding_right, it) }
        v.updatePadding(left = baseLeft + bars.left, top = baseTop + bars.top, right = baseRight + bars.right)
        insets.inset(bars.left, bars.top, bars.right, 0)
    }
    ViewCompat.requestApplyInsets(this)
}

/**
 * Changes the system status bar background color or text (icon) color.
 * - SDK 35+: Changes text (icon) color.
 * - Below SDK 35: Makes background color translucent.
 * - Typically called when the screen extends fullscreen without a top action bar.
 */
fun Activity.applyFullScreenStatusBarTheme(checkColor: Int = config.screenBackgroundColor) {
    if (isVanillaIceCreamPlus()) {
        // true: Light background -> Dark text (light status bar icons)
        // false: Dark background -> White text
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = isColorLight(checkColor)
    } else {
        // The bar colors are deprecated from API 35: from Android 15 the system draws both bars edge to edge and
        // ignores the color, so this branch is the only place where setting them still has an effect.
        @Suppress("DEPRECATION")
        window.statusBarColor = ColorUtils.setAlphaComponent(config.primaryColor, 150)

        val color =
            if (isColorLight(config.primaryColor)) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black
        // Same API 35 guard as the status bar color above.
        @Suppress("DEPRECATION")
        window.navigationBarColor = ColorUtils.setAlphaComponent(color.toArgb(), 150)
    }
}

fun Activity.updateStatusBarAppearance(checkColor: Int = config.primaryColor) {
    WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = isColorLight(checkColor)
}

fun Activity.updateNavigationBarAppearance(checkColor: Int = config.primaryColor) {
    if (isBelowVanillaIceCream()) {
        // The navigation bar color is deprecated from API 35, where the system draws the bar edge to edge and ignores
        // the color, so it is only set below that version.
        val color =
            if (isColorLight(checkColor)) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black
        @Suppress("DEPRECATION")
        window.navigationBarColor = color.toArgb()
    }

    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightNavigationBars = isColorLight(checkColor)
    }
}

/***************************************************************************************************
 *   etc functions
 *
 ***************************************************************************************************/
fun Activity.resumeLock() {
    if (config.aafPinLockPauseMillis > 0L && System.currentTimeMillis() - config.aafPinLockPauseMillis > 1000) {
        when {
            config.fingerprintLockEnable -> {
                startActivity(
                    Intent(this, FingerprintLockActivity::class.java).apply {
                        putExtra(FingerprintLockConstants.LAUNCHING_MODE, FingerprintLockConstants.ACTIVITY_UNLOCK)
                    },
                )
            }

            config.aafPinLockEnable -> {
                startActivity(
                    Intent(this, PinLockActivity::class.java).apply {
                        putExtra(PinLockConstants.LAUNCHING_MODE, PinLockConstants.ACTIVITY_UNLOCK)
                    },
                )
            }
        }
    }
}

fun Activity.applyPolicyForRecentApps() {
    if (config.aafPinLockEnable || config.fingerprintLockEnable) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}

fun Activity.openGooglePlayBy(targetAppId: String) {
    val uri = Uri.parse("market://details?id=$targetAppId")
    val goToMarket = Intent(Intent.ACTION_VIEW, uri)
    // To count with Play market backstack, After pressing back button,
    // to taken back to our application, we need to add following flags to intent.
    goToMarket.addFlags(
        Intent.FLAG_ACTIVITY_NO_HISTORY or
            Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK,
    )
    try {
        startActivity(goToMarket)
    } catch (_: ActivityNotFoundException) {
        startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("http://play.google.com/store/apps/details?id=$targetAppId"),
            ),
        )
    }
}

fun Activity.checkWhatsNew(
    releases: List<Release>,
    currVersion: Int,
    applyFilter: Boolean = true,
) {
    when (applyFilter) {
        true -> {
            if (config.lastVersion == 0) {
                config.lastVersion = currVersion
                return
            }

            val newReleases = arrayListOf<Release>()
            releases.filterTo(newReleases) { it.id > config.lastVersion }

            if (newReleases.isNotEmpty() && !config.avoidWhatsNew) {
                WhatsNewDialog(this, newReleases)
            }

            config.lastVersion = currVersion
        }

        false -> {
            WhatsNewDialog(this, releases)
        }
    }
}

fun Activity.startActivityWithTransition(intent: Intent) {
    startActivityWithAnimation(intent, R.anim.fade_in, R.anim.fade_out)
}

fun Activity.refreshApp() {
    // Notifications are not cleared here: the restore screens call this on the success callback after the import has
    // posted its notices for the restored schedules, so a clear-all here would wipe them. `Context.importRoomData`
    // clears them before it posts anything.
    val readDiaryIntent = mainActivityIntent()
    readDiaryIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
    TransitionHelper.startActivityWithTransition(this, readDiaryIntent)
}

fun Activity.startMainActivityWithClearTask() {
    val intent =
        mainActivityIntent().apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    startActivityWithAnimation(intent, 0, 0)
}

fun Activity.isAccessFromOutside(): Boolean = intent.getStringExtra(DIARY_EXECUTION_MODE) == EXECUTION_MODE_ACCESS_FROM_OUTSIDE

/**
 * Opens the symbol picker: the ten category tabs, each ending with the `+` tile that adds a picture as a symbol of
 * that tab, and a long press on a custom symbol that opens its editor (issue #352).
 *
 * The tabs are built by [SymbolCategories], the same builder the symbol filter picker reads, so a symbol added here
 * is in the filter picker as well. Adding, renaming, moving and deleting happen in `CustomSymbolEditorActivity`,
 * which the host activity starts and reports back to through [BaseSimpleActivity]; when it returns, the tabs are
 * built again from the database and the tab the change belongs to is shown, so the new symbol is on screen without
 * reopening the picker.
 *
 * The bar above the tabs is a search field as well (issue #412): a name typed there replaces the tabs with one grid of
 * every symbol whose name contains it, from all ten category tabs including the custom symbols, and emptying the field
 * brings the tabs back. The field opens with the keyboard down - the sheet takes the focus instead - so a user who
 * came to pick a symbol from its tab is not pushed through the keyboard.
 *
 * @param guideMessage what the picker is choosing for, which the bar said before it became a search field (#412). The
 * bar's hint is now the same line in every picker - [R.string.diary_symbol_search_hint], which says that a symbol can be
 * named as well as picked - so this parameter is no longer read. It is kept so the call sites that still pass their
 * message do not have to change.
 * @param selectedSymbolSequence the symbol of the diary being edited: its tab is opened and its tile scrolled into
 * view. The tab is the one the symbol is filed under - the block of a built-in number, or the tab a custom symbol was
 * added to - so a diary carrying a picture of the `Weather` tab opens that tab and not the last `Custom` one
 * (`CustomSymbolCategory.ofSymbolOrNull`, issue #352). A number that names no symbol - the empty symbol,
 * `SYMBOL_SELECT_ALL` of a screen that is not filtered, or a custom symbol that was deleted - opens the first tab,
 * `Recently used` (issue #353).
 * @param symbolUsedCountMap how often each symbol is used, which builds the `Recently used` tab.
 * @param callback receives the sequence the user tapped.
 */
@Suppress("UNUSED_PARAMETER")
suspend fun Activity.openFeelingSymbolDialog(
    guideMessage: String,
    selectedSymbolSequence: Int = 0,
    symbolUsedCountMap: Map<Int, Int>,
    callback: (Int) -> Unit,
) {
    // The keyboard is closed before the picker is put together, not after the sheet is on screen: a sheet that opens
    // while the keyboard is still up is laid out in the room left above it and can keep that height once the keyboard
    // has gone, floating above a gap the height of the keyboard (issue #426). Clearing the focus of a field alone does
    // not close an IME that is already shown, so it is hidden from the window of the screen behind the sheet. Reading
    // the symbols and building the pages below gives the IME the time of its closing animation.
    val focusedView = currentFocus
    val inputMethodManager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    inputMethodManager.hideSoftInputFromWindow((focusedView ?: window.decorView).windowToken, 0)
    focusedView?.clearFocus()

    val host = this as? BaseSimpleActivity
    var dialog: Dialog? = null
    var currentTab = 0

    val symbolDialog = layoutInflater.inflate(R.layout.dialog_feeling_pager, null)
    val viewPager =
        symbolDialog.findViewById<ViewPager2>(R.id.viewpager).apply {
            setBackgroundColor(config.backgroundColor)
        }
    val tabStrip = symbolDialog.findViewById<SymbolTabStrip>(R.id.symbol_tabs)
    val searchResultsGrid =
        symbolDialog.findViewById<GridView>(R.id.searchResultsGrid).apply {
            setBackgroundColor(config.backgroundColor)
        }
    // The hint of the field says what the bar can be used for rather than what the picker is choosing for (#412): a user
    // who came to pick a symbol from its tab read the guide message of the caller as a line about the tabs and did not
    // see that the bar takes a name. The magnifier says that the line takes text, and what the user types replaces the
    // hint.
    val searchHint = getString(R.string.diary_symbol_search_hint)
    val searchField =
        symbolDialog.findViewById<EditText>(R.id.diarySymbolGuide).apply {
            hint = searchHint
            // The picker is a dialog, outside the activity's `initTextSize` walk, so its search field reads the M
            // step of the font size setting itself instead of the fixed 14sp of `dialog_feeling_pager.xml` (#615).
            setTextSize(TypedValue.COMPLEX_UNIT_SP, config.settingFontSizeSp * FONT_SIZE_RATIO_M)
        }
    // The app font reaches the sheet as well, starting with the search field in the bar.
    FontUtils.setFontsTypeface(this, null, symbolDialog as? ViewGroup)

    // The pages on screen, so a search reads the tabs as they are: a symbol added, renamed or removed while a name is
    // typed is found by the same query when the picker is rebuilt (issue #412).
    var symbolPages: List<SymbolCategoryPage> = emptyList()

    /**
     * The symbols whose name contains [keyword], from every category tab.
     *
     * The `Recently used` page is left out, because it is a view of symbols other tabs own and every symbol on it is
     * found on its own tab. So are the items of a grid that are not a symbol to pick: the empty symbol (`sequence` 0,
     * which every tab carries in front of its own items) and the `+` tile that adds a picture. A custom symbol saved
     * without a name is left out too - it has nothing to match, and a query of spaces is trimmed away before this is
     * asked.
     *
     * A sequence is listed once, in the order of the tabs, so a symbol stored under two tabs is still one tile.
     */
    fun symbolsMatching(keyword: String): List<DiarySymbol> {
        val query = keyword.trim()
        if (query.isEmpty()) return emptyList()

        val matchedSequences = hashSetOf<Int>()
        val matchedSymbols = arrayListOf<DiarySymbol>()
        for (page in symbolPages) {
            // The `Recently used` page owns no symbol of its own: every symbol on it is on the tab it is filed under.
            if (page.category == null) continue
            for (symbol in page.symbols) {
                if (symbol.sequence == 0 || symbol.sequence == SymbolCategories.ADD_SYMBOL_SEQUENCE) continue
                if (symbol.description.isBlank()) continue
                if (!symbol.description.contains(query, ignoreCase = true)) continue
                if (matchedSequences.add(symbol.sequence)) matchedSymbols.add(symbol)
            }
        }
        return matchedSymbols
    }

    /**
     * Shows the tabs of the picker or, once a name is typed in the search field, the one grid that name matches.
     *
     * The results are drawn by the adapter of a tab, so a result is picked, rippled and edited exactly like the same
     * symbol on its tab: the tap closes the sheet after the ripple has been seen, and the mark of a custom symbol
     * opens its editor. Emptying the field - by deleting the text or by the sheet opening again after the editor came
     * back - puts the tabs back on the tab the picker was on.
     */
    fun showSearchResults(keyword: String) {
        val isSearching = keyword.trim().isNotEmpty()
        tabStrip.visibility = if (isSearching) View.GONE else View.VISIBLE
        viewPager.visibility = if (isSearching) View.GONE else View.VISIBLE
        searchResultsGrid.visibility = if (isSearching) View.VISIBLE else View.GONE
        if (!isSearching) {
            // The results are dropped rather than hidden, so no tap of a stale list changes the symbol of the diary.
            searchResultsGrid.adapter = null
            return
        }

        searchResultsGrid.adapter =
            DiaryWeatherItemAdapter(
                context = this,
                layoutResourceId = R.layout.item_weather,
                mList = symbolsMatching(keyword),
                onSymbolClick = { symbol ->
                    callback.invoke(symbol.sequence)
                    dialog?.dismiss()
                },
                onEditSymbol = { sequence -> host?.editCustomSymbol(sequence) },
                selectionDelayMs = SymbolPagerAdapter.SYMBOL_PICK_RIPPLE_DELAY_MS,
            )
    }

    searchField.doAfterTextChanged { text -> showSearchResults(text?.toString().orEmpty()) }

    fun bindPages(
        pages: List<SymbolCategoryPage>,
        tabIndex: Int,
        smoothScroll: Boolean,
    ) {
        symbolPages = pages
        currentTab = tabIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        viewPager.adapter =
            SymbolPagerAdapter(
                activity = this,
                pages = pages,
                selectedSymbolSequence = selectedSymbolSequence,
                onSymbolSelected = { symbolSequence ->
                    callback.invoke(symbolSequence)
                    dialog?.dismiss()
                },
                onAddSymbol = { category -> host?.addCustomSymbol(category) },
                onEditSymbol = { sequence -> host?.editCustomSymbol(sequence) },
                // The tap on a symbol closes this sheet, so the symbol is reported once its ripple has been seen
                // (issue #353); the `+` tile and the edit mark are answered at once, because the editor they open
                // covers the picker and its own ripple plays underneath.
                selectionDelayMs = SymbolPagerAdapter.SYMBOL_PICK_RIPPLE_DELAY_MS,
            )
        // The tab strip is filled from the pages, so it is attached again with every new adapter: that is what makes
        // the strip follow the tabs of a picker that was rebuilt after a symbol was added or removed.
        tabStrip.attachTo(viewPager, pages.map { it.title })
        viewPager.setCurrentItem(currentTab, smoothScroll)
    }

    fun reloadPages(openCategory: String?) {
        // The screen the picker stands on owns the reload: it is still alive when the symbol editor in front of it
        // returns, and the picker is gone when it is not.
        host?.lifecycleScope?.launch {
            val pages =
                SymbolCategories.build(
                    context = this@openFeelingSymbolDialog,
                    customSymbols = customSymbolRepository.getAllCustomSymbols(),
                    usedSymbolCountMap = symbolUsedCountMap,
                    includeAddTile = true,
                )
            val targetTab =
                openCategory
                    ?.let { category -> pages.indexOfFirst { it.category == category } }
                    ?.takeIf { it >= 0 }
                    ?: currentTab
            bindPages(pages, targetTab, smoothScroll = true)
            // A name typed in the search field stays typed: the results follow the tabs that were just rebuilt, so a
            // custom symbol that was renamed is found under its new name and one that was deleted is gone (issue #412).
            showSearchResults(searchField.text?.toString().orEmpty())
        }
    }

    val customSymbols = customSymbolRepository.getAllCustomSymbols()
    val pages =
        SymbolCategories.build(
            context = this,
            customSymbols = customSymbols,
            usedSymbolCountMap = symbolUsedCountMap,
            includeAddTile = true,
        )
    // The custom symbols are read once and handed to the resolver as well: a stored picture is numbered above the
    // built-in blocks whatever tab it was added to, so only the table says which tab the picker opens for it.
    val targetCategory = CustomSymbolCategory.ofSymbolOrNull(selectedSymbolSequence, customSymbols)
    // The picker opens on the tab of the symbol being edited without a slide: the sheet is not on screen yet, so a
    // scroll of the pager from its first page would be seen as the picker opening on the wrong tab (#353).
    bindPages(pages, pages.indexOfFirst { it.category == targetCategory }.takeIf { it >= 0 } ?: 0, smoothScroll = false)

    val dismissButton = symbolDialog.findViewById(R.id.closeBottomSheet) as ImageView
    dismissButton.setOnClickListener { dialog?.dismiss() }

    if (isLandScape()) {
        val builder = AlertDialog.Builder(this)
        builder.setView(symbolDialog)
        dialog = builder.create()
    } else {
        dialog = BottomSheetDialog(this)
        dialog.run {
            setContentView(symbolDialog)
            setCancelable(false)
            setCanceledOnTouchOutside(true)
        }
    }
    // The sheet opens with the keyboard down: the root of the layout takes the focus, so the search field is not the
    // focused view of a window that opens, and the window is told to hide the keyboard as well, because a sheet that
    // opens over a focused text field would still show it. Tapping the field is what raises the keyboard (issue #412).
    symbolDialog.requestFocus()
    dialog.window?.setSoftInputMode(
        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
    )
    // A sheet that opened at half height would hide the results behind the keyboard, so it opens expanded.
    val bottomSheetDialog = dialog as? BottomSheetDialog
    bottomSheetDialog?.let { sheetDialog ->
        sheetDialog.behavior.skipCollapsed = true
        sheetDialog.setOnShowListener {
            sheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    var imeWatcher: Pair<ViewTreeObserver, ViewTreeObserver.OnGlobalLayoutListener>? = null
    dialog.setOnDismissListener {
        imeWatcher?.let { (observer, listener) ->
            if (observer.isAlive) observer.removeOnGlobalLayoutListener(listener)
        }
        // The picker is gone, so the screen behind it has nothing to refresh.
        host?.onCustomSymbolChanged = null
    }
    host?.onCustomSymbolChanged = { category -> reloadPages(category) }

    dialog.show()

    // A picker that was opened while the keyboard was still going down can be laid out in the room above the keyboard
    // and keep that height after the keyboard has gone (issue #426). The IME inset is read on every layout of the
    // sheet window: the moment it changes from visible to gone, the insets are handed to the window again and the
    // sheet is laid out against the whole window, and the expanded state is checked again. A keyboard the user raises
    // later by tapping the search field is left alone here - the resize it asks for is what lifts the sheet above it.
    bottomSheetDialog?.window?.decorView?.let { decorView ->
        val observer = decorView.viewTreeObserver
        var imeWasVisible = false
        val listener =
            ViewTreeObserver.OnGlobalLayoutListener {
                val insets = ViewCompat.getRootWindowInsets(decorView) ?: return@OnGlobalLayoutListener
                if (insets.isVisible(WindowInsetsCompat.Type.ime())) {
                    imeWasVisible = true
                } else if (imeWasVisible) {
                    imeWasVisible = false
                    // The keyboard has finished going down: put the sheet back on the bottom of the window.
                    bottomSheetDialog.window?.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    ViewCompat.requestApplyInsets(decorView)
                    decorView.requestLayout()
                    symbolDialog.requestLayout()
                    if (bottomSheetDialog.behavior.state != BottomSheetBehavior.STATE_EXPANDED) {
                        bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
                    }
                }
            }
        observer.addOnGlobalLayoutListener(listener)
        imeWatcher = observer to listener
    }
}

fun Context.getUncheckedSymbolItem(): String = CommonSymbolItems.notSelectedItem(this)

fun Activity.openGridSettingDialog(
    rootView: ViewGroup,
    gridSpanMode: GridSpanMode,
    callback: (spanCount: Int) -> Unit,
) {
    var alertDialog: AlertDialog? = null
    val builder = AlertDialog.Builder(this)
    builder.setNegativeButton(getString(android.R.string.cancel), null)
    val inflater = getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
    val containerView = inflater.inflate(R.layout.dialog_option_item, rootView, false)
    val listView = containerView.findViewById<ListView>(R.id.listView)

    val maxSpanCount =
        when {
            isLandScape() && gridSpanMode == GridSpanMode.DIARY_MAIN -> 5
            !isLandScape() && gridSpanMode == GridSpanMode.DIARY_MAIN -> 3
            isLandScape() && (gridSpanMode == GridSpanMode.POSTCARD || gridSpanMode == GridSpanMode.GALLERY) -> 10
            !isLandScape() && (gridSpanMode == GridSpanMode.POSTCARD || gridSpanMode == GridSpanMode.GALLERY) -> 5
            else -> 2
        }
    val optionItems = mutableListOf<Map<String, String>>()
    for (i in 1..maxSpanCount) {
        optionItems.add(mapOf("optionTitle" to getString(R.string.postcard_grid_option_column_number, i), "optionValue" to i.toString()))
    }

    var spanCount = 0
    var selectedIndex = 0
    optionItems.mapIndexed { index, map ->
        val size = map["optionValue"] ?: "0"
        when (isLandScape()) {
            true -> {
                when {
                    gridSpanMode == GridSpanMode.POSTCARD && config.postcardSpanCountLandscape == size.toInt() -> {
                        spanCount = config.postcardSpanCountLandscape
                        selectedIndex = index
                    }

                    gridSpanMode == GridSpanMode.DIARY_MAIN && config.diaryMainSpanCountLandscape == size.toInt() -> {
                        spanCount = config.diaryMainSpanCountLandscape
                        selectedIndex = index
                    }

                    gridSpanMode == GridSpanMode.GALLERY && config.gallerySpanCountLandscape == size.toInt() -> {
                        spanCount = config.gallerySpanCountLandscape
                        selectedIndex = index
                    }
                }
            }

            false -> {
                when {
                    gridSpanMode == GridSpanMode.POSTCARD && config.postcardSpanCountPortrait == size.toInt() -> {
                        spanCount = config.postcardSpanCountPortrait
                        selectedIndex = index
                    }

                    gridSpanMode == GridSpanMode.DIARY_MAIN && config.diaryMainSpanCountPortrait == size.toInt() -> {
                        spanCount = config.diaryMainSpanCountPortrait
                        selectedIndex = index
                    }

                    gridSpanMode == GridSpanMode.GALLERY && config.gallerySpanCountPortrait == size.toInt() -> {
                        spanCount = config.gallerySpanCountPortrait
                        selectedIndex = index
                    }
                }
            }
        }
    }

    val arrayAdapter = OptionItemAdapter(this, R.layout.item_check_label, optionItems, spanCount.toFloat())
    listView.adapter = arrayAdapter
    listView.onItemClickListener =
        AdapterView.OnItemClickListener { parent, _, position, _ ->
            @Suppress("UNCHECKED_CAST")
            val optionInfo = parent.adapter.getItem(position) as HashMap<String, String>
            optionInfo["optionValue"]?.let {
//                config.summaryMaxLines = it.toInt()
//                initPreference()
                when (isLandScape()) {
                    true -> {
                        when (gridSpanMode) {
                            GridSpanMode.POSTCARD -> config.postcardSpanCountLandscape = it.toInt()
                            GridSpanMode.DIARY_MAIN -> config.diaryMainSpanCountLandscape = it.toInt()
                            GridSpanMode.GALLERY -> config.gallerySpanCountLandscape = it.toInt()
                        }
                    }

                    false -> {
                        when (gridSpanMode) {
                            GridSpanMode.POSTCARD -> config.postcardSpanCountPortrait = it.toInt()
                            GridSpanMode.DIARY_MAIN -> config.diaryMainSpanCountPortrait = it.toInt()
                            GridSpanMode.GALLERY -> config.gallerySpanCountPortrait = it.toInt()
                        }
                    }
                }
                callback.invoke(it.toInt())
            }
            alertDialog?.cancel()
        }

    alertDialog = builder.create().apply { updateAlertDialog(this, null, containerView, getString(R.string.postcard_grid_option_title)) }
    listView.setSelection(selectedIndex)
}

fun Activity.diaryMainSpanCount(): Int = if (isLandScape()) config.diaryMainSpanCountLandscape else config.diaryMainSpanCountPortrait

fun Activity.postcardViewerSpanCount(): Int = if (isLandScape()) config.postcardSpanCountLandscape else config.postcardSpanCountPortrait

fun Activity.getStatusBarColor(color: Int) = if (config.enableStatusBarDarkenColor) color.darkenColor() else color

fun Activity.updateStatusBarColor(color: Int) {
    if (isBelowVanillaIceCream()) {
        // The status bar color is deprecated from API 35, where the system draws the bar edge to edge and ignores
        // the color, so it is only set below that version.
        @Suppress("DEPRECATION")
        window.statusBarColor = getStatusBarColor(color)
    }

    // Since status bar control cannot be done directly on SDK 35+, a dummy view is used.
    if (isVanillaIceCreamPlus()) findViewById<View>(R.id.dummyStatusBar)?.setBackgroundColor(getStatusBarColor(color))
}

/**
 * Colors the header of a screen built from a collapsible app bar, which `activity_gallery.xml` and
 * `activity_postcard_viewer.xml` are.
 *
 * Material fills the strip above the tool bar with the theme's `colorPrimaryDark`, a `md_*_dark` literal per
 * primary color that matches neither the primary color the app bar and the collapsed tool bar are filled with
 * nor what the rest of the app shows in that strip, so these two screens alone looked darker above the tool
 * bar. Filling the app bar, the content scrim and the status bar scrim with the primary color keeps the header
 * continuous up to the top of the screen, and the status bar icons follow the brightness of that color so they
 * stay readable. Call it from `onCreate` and again from `onResume`, because the primary and screen colors can
 * change while the screen waits in the back stack.
 */
fun Activity.applyCollapsibleHeaderColors(
    appBar: AppBarLayout,
    toolbarLayout: CollapsingToolbarLayout,
) {
    val primaryColor = config.primaryColor
    appBar.setBackgroundColor(primaryColor)
    toolbarLayout.setContentScrimColor(primaryColor)
    toolbarLayout.setStatusBarScrimColor(primaryColor)
    updateStatusBarAppearance(primaryColor)
}

fun EasyDiaryActivity.acquireGPSPermissions(
    activityResultLauncher: ActivityResultLauncher<Intent>,
    callback: () -> Unit,
) {
    when (
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ).any { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                permission,
            )
        }
    ) {
        true -> {
            // If authorization is denied
            val intent =
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
            startActivity(intent)
        }

        false -> {
            // If authorization request is possible
            handlePermission(PERMISSION_ACCESS_COARSE_LOCATION) { hasCoarseLocation ->
                if (hasCoarseLocation) {
                    handlePermission(PERMISSION_ACCESS_FINE_LOCATION) { hasFineLocation ->
                        if (hasFineLocation) {
                            if (isLocationEnabled()) {
                                callback()
                            } else {
//                        startActivityForResult(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), REQUEST_CODE_ACTION_LOCATION_SOURCE_SETTINGS)
                                activityResultLauncher.launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SourceLockedOrientationActivity")
fun Activity.holdCurrentOrientation() {
    when (resources.configuration.orientation) {
        Configuration.ORIENTATION_PORTRAIT -> {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        Configuration.ORIENTATION_LANDSCAPE -> {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        else -> {}
    }
}

fun Activity.clearHoldOrientation() {
    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
}

fun Activity.isGmsOrLabFlavor(): Boolean = !BuildConfig.IS_FOSS

fun Activity.isFossFlavor(): Boolean = BuildConfig.IS_FOSS

fun Activity.isLabFlavor(): Boolean = BuildConfig.IS_LAB

fun Activity.toast(
    id: Int,
    length: Int = Toast.LENGTH_SHORT,
) {
    if (isOnMainThread()) {
        showToast(this, id, length)
    } else {
        runOnUiThread {
            showToast(this, id, length)
        }
    }
}

fun Activity.toast(
    msg: String,
    length: Int = Toast.LENGTH_SHORT,
) {
    if (isOnMainThread()) {
        showToast(this, msg, length)
    } else {
        runOnUiThread {
            showToast(this, msg, length)
        }
    }
}

private fun showToast(
    activity: Activity,
    messageId: Int,
    length: Int,
) {
    if (!activity.isActivityDestroyed()) {
        Toast.makeText(activity.applicationContext, messageId, length).show()
    }
}

private fun showToast(
    activity: Activity,
    message: String,
    length: Int,
) {
    if (!activity.isActivityDestroyed()) {
        Toast.makeText(activity.applicationContext, message, length).show()
    }
}

fun Activity.isActivityDestroyed() = isDestroyed

fun isOnMainThread() = Looper.myLooper() == Looper.getMainLooper()

fun Activity.copyToClipboard(text: String) {
    val clip = ClipData.newPlainText(getString(R.string.simple_commons), text)
    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
    toast(R.string.value_copied_to_clipboard)
}

fun Activity.setupDialogStuff(
    view: View,
    dialog: AlertDialog,
    titleId: Int = 0,
    callback: (() -> Unit)? = null,
) {
    if (isActivityDestroyed()) {
        return
    }

    if (view is ViewGroup) {
        updateTextColors(view)
    } else if (view is MyTextView) {
        view.setColors(config.textColor, getAdjustedPrimaryColor(), config.backgroundColor)
    }

    dialog.apply {
        setView(view)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        if (titleId != 0) {
            val binding = DialogTitleBinding.inflate(layoutInflater)
            binding.dialogTitleTextview.apply {
                setText(titleId)
                setTextColor(config.textColor)
                // `dialog_title.xml` keeps a fixed 14sp; the custom dialog title reads the M step of the font size
                // setting as the shared dialog title does (issue #615).
                setTextSize(TypedValue.COMPLEX_UNIT_SP, config.settingFontSizeSp * FONT_SIZE_RATIO_M)
            }
            setCustomTitle(binding.dialogTitleTextview)
        }
        setCanceledOnTouchOutside(true)
        show()
        getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(config.textColor)
        getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(config.textColor)
        getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(config.textColor)
        window!!.setBackgroundDrawable(ColorDrawable(config.backgroundColor))
    }
    callback?.invoke()
}
