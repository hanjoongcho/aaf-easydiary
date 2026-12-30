package me.blog.korn123.easydiary.extensions

import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.EditText
import android.widget.ImageView
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.utils.EditCursorUtils

/**
 * Paints the insertion cursor of this [EditText] with [color].
 *
 * The editing screen layouts declare `android:textCursorDrawable="@null"`, which makes the platform
 * draw the caret with the text color on Android 8.0 ~ 9.0 (API 26 ~ 28). From Android 10 (API 29)
 * a custom caret is set explicitly so that the color is confirmed on devices whose theme or
 * manufacturer skin substitutes the caret with the primary color (#156, #224).
 *
 * The drawable only declares an intrinsic width, the height is left to the platform which fits
 * every caret to the line height. Do nothing below API 29, where `setTextCursorDrawable` is not
 * public; the xml attribute covers these versions.
 */
fun EditText.applyTextCursorColor(color: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return

    val currentCursor = textCursorDrawable
    if (currentCursor is GradientDrawable) {
        // The editor keeps the first cursor drawable it has loaded and does not load a replacement,
        // so an already applied caret is recolored in place instead of being assigned a new one.
        currentCursor.mutate()
        currentCursor.setColor(color)
        return
    }

    val cursorWidth = EditCursorUtils.cursorWidthPx(resources.displayMetrics.density)
    textCursorDrawable =
        GradientDrawable().apply {
            setColor(color)
            setSize(cursorWidth, -1)
        }
}

/**
 * Turns [toggleButton] into a switch that shows and hides the password typed into this field.
 *
 * The field starts hidden, the way `textPassword` inflates it, and [iconTint] paints the eye in the color of the
 * current theme. Showing the password only swaps the transformation for one that keeps returns, because that is the
 * whole difference a reader needs, but changing the transformation resets the caret and the typeface, so both are put
 * back afterwards and a password typed or corrected in the middle of the field keeps the position of the caret.
 *
 * Still used by the XML schedule dialog of `SettingsScheduleFragment`; the backup password prompts draw their eye with
 * Compose (`presentation/settings/components/BackupPasswordDialogs.kt`).
 */
fun EditText.attachPasswordVisibilityToggle(
    toggleButton: ImageView,
    iconTint: Int,
) {
    var isPasswordVisible = false
    toggleButton.setColorFilter(iconTint)
    setPasswordVisible(false, toggleButton)
    toggleButton.setOnClickListener {
        isPasswordVisible = !isPasswordVisible
        setPasswordVisible(isPasswordVisible, toggleButton)
    }
}

/**
 * Swaps the transformation for [visible] and puts the eye on the same state.
 *
 * The caret and the typeface are restored afterwards, because a swap resets both and would otherwise move the caret to
 * the end of the field.
 */
private fun EditText.setPasswordVisible(
    visible: Boolean,
    toggleButton: ImageView,
) {
    val selectionStart = selectionStart
    val selectionEnd = selectionEnd
    val currentTypeface = typeface
    transformationMethod =
        when (visible) {
            true -> HideReturnsTransformationMethod.getInstance()
            false -> PasswordTransformationMethod.getInstance()
        }
    typeface = currentTypeface
    val textLength = text?.length ?: 0
    setSelection(selectionStart.coerceIn(0, textLength), selectionEnd.coerceIn(0, textLength))
    toggleButton.setImageResource(if (visible) R.drawable.ic_visibility else R.drawable.ic_visibility_off)
}
