package me.blog.korn123.easydiary.extensions

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.EasyDiaryActivity
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.helper.Config
import me.blog.korn123.easydiary.helper.PERMISSION_POST_NOTIFICATIONS
import me.blog.korn123.easydiary.utils.FontUtils

val Fragment.config: Config get() = Config.newInstance(requireContext().applicationContext)

fun Fragment.updateFragmentUI(rootView: ViewGroup) {
    rootView.let {
        context?.run {
            initTextSize(it)
            updateTextColors(it, 0, 0)
            updateAppViews(it)
            updateCardViewPolicy(it)
            FontUtils.setFontsTypeface(this, null, it, true)
        }
    }
}

fun Fragment.scaledDrawable(
    id: Int,
    width: Int,
    height: Int,
): Drawable? {
    val drawable = AppCompatResources.getDrawable(context!!, id)

    val bitmap = Bitmap.createBitmap(drawable!!.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return BitmapDrawable(resources, Bitmap.createScaledBitmap(bitmap, width, height, false))
}

/**
 * Runs [onGranted] once Android lets the app post a notification, asking for the permission first when it does not.
 *
 * `POST_NOTIFICATIONS` is a runtime permission since Android 13, and a notice posted without it is dropped by the
 * system without a word: a backup or recovery started without it runs with nothing shown, and the result is easy to
 * miss. Below Android 13 the permission does not exist and [onGranted] runs straight away, the way it always did.
 *
 * A refusal is answered the way the schedules and the overdue-task setting answer it: a snackbar while Android still
 * puts its dialog up, and the app's own notification settings once it will not, which is the only way left to turn
 * the permission on. [permissionTitle] and [permissionMessage] explain the state in the dialog of that case.
 */
fun Fragment.runWithNotificationPermission(
    permissionTitle: String,
    permissionMessage: String,
    onGranted: () -> Unit,
) {
    val activity = activity ?: return
    if (activity.canPostNotifications()) {
        onGranted()
        return
    }

    val easyDiaryActivity = activity as? EasyDiaryActivity
    if (easyDiaryActivity == null) {
        showNotificationPermissionSettingsDialog(permissionTitle, permissionMessage)
        return
    }

    easyDiaryActivity.handlePermission(PERMISSION_POST_NOTIFICATIONS) { granted ->
        if (!isAdded) return@handlePermission
        when {
            granted -> onGranted()
            ActivityCompat.shouldShowRequestPermissionRationale(easyDiaryActivity, Manifest.permission.POST_NOTIFICATIONS) ->
                requireContext().makeSnackBar(requireView(), getString(R.string.guide_message_3))
            else -> showNotificationPermissionSettingsDialog(permissionTitle, permissionMessage)
        }
    }
}

/**
 * Explains that Android is not allowing notifications for this app and offers the screen that allows them.
 */
private fun Fragment.showNotificationPermissionSettingsDialog(
    permissionTitle: String,
    permissionMessage: String,
) {
    if (!isAdded) return
    requireActivity().showAlertDialog(
        message = permissionMessage,
        positiveListener = { _, _ -> requireContext().openAppNotificationSettings() },
        negativeListener = { _, _ -> },
        dialogMode = DialogMode.WARNING,
        paramTitle = permissionTitle,
        positiveButtonLabel = getString(R.string.settings),
        negativeButtonLabel = getString(android.R.string.cancel),
    )
}
