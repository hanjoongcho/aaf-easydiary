package me.blog.korn123.easydiary.fragments

import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.DialogBackupPasswordBinding
import me.blog.korn123.easydiary.databinding.DialogRecoveryPasswordBinding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.updateAlertDialog
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.helper.ZipHelper
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * Asks for the optional zip password of a backup before the destination is chosen, and hands the answer to
 * [onConfirmed].
 *
 * An empty pair of fields is handed over as null, which keeps the plain archive the app has always produced. A
 * password has to be typed twice the same, because an archive whose password nobody knows can never be opened
 * again: two different values keep the dialog open and write nothing. Cancelling the dialog writes nothing at all.
 *
 * Shared by every backup that can be written encrypted — `Backup diary` and `[BETA] Backup full data` of the device
 * storage settings, and `Backup diary` of the Google Drive settings — so all of them ask in the same dialog and treat
 * a blank field the same way.
 */
internal fun Fragment.showBackupPasswordDialog(onConfirmed: (String?) -> Unit) {
    var alertDialog: AlertDialog? = null
    val dialogBinding = DialogBackupPasswordBinding.inflate(layoutInflater)

    val confirm =
        {
            val password = dialogBinding.editPassword.text?.toString().orEmpty()
            val confirmPassword = dialogBinding.editPasswordConfirm.text?.toString().orEmpty()
            when {
                password.isEmpty() && confirmPassword.isEmpty() -> {
                    alertDialog?.dismiss()
                    onConfirmed(null)
                }

                password == confirmPassword -> {
                    alertDialog?.dismiss()
                    onConfirmed(password)
                }

                else -> {
                    dialogBinding.textMismatch.visibility = View.VISIBLE
                }
            }
        }

    val clearMismatchMessage =
        object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int,
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int,
            ) {}

            override fun afterTextChanged(s: Editable?) {
                dialogBinding.textMismatch.visibility = View.GONE
            }
        }

    dialogBinding.root.run {
        setBackgroundColor(requireActivity().config.backgroundColor)
        requireActivity().initTextSize(this)
        requireActivity().updateTextColors(this)
        requireActivity().updateAppViews(this)
        FontUtils.setFontsTypeface(requireActivity(), null, this, true)
    }
    dialogBinding.textMismatch.setTextColor(requireActivity().config.primaryColor)
    val iconTint = requireActivity().config.textColor
    dialogBinding.editPassword.attachPasswordVisibilityToggle(dialogBinding.buttonPasswordVisibility, iconTint)
    dialogBinding.editPasswordConfirm.attachPasswordVisibilityToggle(dialogBinding.buttonPasswordConfirmVisibility, iconTint)
    dialogBinding.editPassword.addTextChangedListener(clearMismatchMessage)
    dialogBinding.editPasswordConfirm.addTextChangedListener(clearMismatchMessage)
    dialogBinding.editPassword.setOnEditorActionListener { _, actionId, _ ->
        when (actionId) {
            EditorInfo.IME_ACTION_NEXT -> {
                dialogBinding.editPasswordConfirm.requestFocus()
                true
            }

            else -> false
        }
    }
    dialogBinding.editPasswordConfirm.setOnEditorActionListener { _, actionId, _ ->
        when (actionId) {
            EditorInfo.IME_ACTION_DONE -> {
                confirm()
                true
            }

            else -> false
        }
    }

    val builder =
        AlertDialog.Builder(requireActivity()).apply {
            setPositiveButton(getString(R.string.backup_full_password_continue), null)
            setNegativeButton(getString(android.R.string.cancel), null)
        }
    alertDialog =
        builder.create().apply {
            requireActivity().updateAlertDialog(
                this,
                null,
                dialogBinding.root,
                getString(R.string.backup_full_password_title),
            )
            getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { confirm() }
        }
}

/**
 * Asks for the password of an encrypted backup archive before anything is imported or extracted.
 *
 * The password is checked against the archive while the dialog stays open, so a typo never starts a recovery and
 * the user can simply correct it. Cancelling the prompt leaves the current data untouched, because [onConfirmed]
 * is reached only with a password the archive accepted; [onCancelled] then runs for a caller that has to drop
 * something it prepared for the attempt, such as the temporary file of a Drive download.
 *
 * The dialog is shared by `[BETA] Recover full data`, `Recover diary` and the Drive `Restore diary`, whose archives
 * are written with the same AES-256 entry and read by the same [ZipHelper], so the wording of the existing strings
 * fits all of them.
 */
internal fun Fragment.showRecoveryPasswordDialog(
    uri: Uri,
    onConfirmed: (String) -> Unit,
    onCancelled: (() -> Unit)? = null,
) {
    var alertDialog: AlertDialog? = null
    val dialogBinding = DialogRecoveryPasswordBinding.inflate(layoutInflater)
    var isVerifying = false
    var isCancelled = false

    fun showError(messageResId: Int) {
        dialogBinding.textInvalidPassword.setText(messageResId)
        dialogBinding.textInvalidPassword.visibility = View.VISIBLE
    }

    val submit: () -> Unit =
        {
            val password = dialogBinding.editPassword.text?.toString().orEmpty()
            when {
                isVerifying -> {}

                password.isEmpty() -> {
                    showError(R.string.recovery_full_password_empty)
                }

                else -> {
                    isVerifying = true
                    val currentDialog = alertDialog
                    currentDialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = false
                    val zipHelper = ZipHelper(requireContext())
                    lifecycleScope.launch {
                        val status =
                            withContext(Dispatchers.IO) {
                                zipHelper.verifyPassword(uri, password)
                            }
                        isVerifying = false
                        if (isCancelled) return@launch
                        currentDialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = true
                        when (status) {
                            ZipHelper.PasswordStatus.CORRECT -> {
                                currentDialog?.dismiss()
                                if (isAdded) onConfirmed(password)
                            }

                            ZipHelper.PasswordStatus.WRONG -> {
                                showError(R.string.recovery_full_password_wrong)
                            }

                            ZipHelper.PasswordStatus.INVALID_ARCHIVE -> {
                                currentDialog?.dismiss()
                                activity?.let { it.makeSnackBar(it.getString(R.string.recovery_full_invalid_archive)) }
                            }
                        }
                    }
                }
            }
        }

    val clearErrorMessage =
        object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int,
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int,
            ) {}

            override fun afterTextChanged(s: Editable?) {
                dialogBinding.textInvalidPassword.visibility = View.GONE
            }
        }

    dialogBinding.root.run {
        setBackgroundColor(requireActivity().config.backgroundColor)
        requireActivity().initTextSize(this)
        requireActivity().updateTextColors(this)
        requireActivity().updateAppViews(this)
        FontUtils.setFontsTypeface(requireActivity(), null, this, true)
    }
    dialogBinding.textInvalidPassword.setTextColor(requireActivity().config.primaryColor)
    dialogBinding.editPassword.attachPasswordVisibilityToggle(
        dialogBinding.buttonPasswordVisibility,
        requireActivity().config.textColor,
    )
    dialogBinding.editPassword.addTextChangedListener(clearErrorMessage)
    dialogBinding.editPassword.setOnEditorActionListener { _, actionId, _ ->
        when (actionId) {
            EditorInfo.IME_ACTION_DONE -> {
                submit()
                true
            }

            else -> false
        }
    }

    val builder =
        AlertDialog.Builder(requireActivity()).apply {
            setPositiveButton(getString(R.string.recovery_full_password_continue), null)
            setNegativeButton(getString(android.R.string.cancel), null)
        }
    alertDialog =
        builder.create().apply {
            requireActivity().updateAlertDialog(
                this,
                null,
                dialogBinding.root,
                getString(R.string.recovery_full_password_title),
            )
            getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { submit() }
            getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                isCancelled = true
                dismiss()
                onCancelled?.invoke()
            }
            setOnCancelListener {
                isCancelled = true
                onCancelled?.invoke()
            }
        }
}

/**
 * Turns [toggleButton] into a switch that shows and hides the password typed into this field.
 *
 * The field starts hidden, the way `textPassword` inflates it, and [iconTint] paints the eye in the color of the
 * current theme. Showing the password only swaps the transformation for one that keeps returns, because that is the
 * whole difference a reader needs, but changing the transformation resets the caret and the typeface, so both are put
 * back afterwards and a password typed or corrected in the middle of the field keeps the position of the caret.
 */
internal fun EditText.attachPasswordVisibilityToggle(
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
