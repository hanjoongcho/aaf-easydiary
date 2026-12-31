package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * The one-line input field of the dialogs drawn with Compose (issue #599 Phase 2), the counterpart of the underlined
 * `MyEditText` the XML dialogs carried.
 *
 * It takes its look from the same places as [SimpleText]: the text in the theme text color at the text size setting
 * (`config.settingFontSizeSp`, in sp) with the font chosen in Settings and the line spacing setting, the hint at half
 * the text color (`Context.updateTextColors` set the hint of `MyEditText` to `textColor.adjustAlpha(0.5f)`), and the
 * caret in the primary color. The underline follows the focused border of the other Compose fields of the app: primary
 * while the field has the focus and the text color at 0.4 alpha otherwise.
 *
 * Only what the dialogs of this phase need is offered: a hint, a [VisualTransformation] for a password, and the
 * keyboard options and actions of the field (the `imeOptions` and editor action listener of the XML field, such as
 * `Next` moving to the next field and `Done` confirming the dialog). The field is one line tall. It leaves the value
 * outside, so the host holds the text where the dialog needs it.
 *
 * The value is held as plain state by the caller and is never saved in the instance state, which is what
 * `android:saveEnabled="false"` kept for the backup password fields; a Compose text field that does not opt into
 * autofill (`contentType`) stays out of Android autofill as well, as `android:importantForAutofill="no"` did.
 *
 * @param value The text the field shows.
 * @param onValueChange Invoked with the new text on every change.
 * @param modifier The modifier of the field as a whole.
 * @param hint The placeholder shown while [value] is empty, or null for no placeholder.
 * @param visualTransformation Masks the text, `PasswordVisualTransformation` for a password field.
 * @param keyboardOptions The keyboard type and the IME action of the field.
 * @param keyboardActions What an IME action does, such as moving the focus or confirming the dialog.
 * @param interactionSource The interaction of the field, for a caller that needs its focus state.
 * @param fontFamily The font family the field is drawn with; the default is the font chosen in Settings.
 */
@Composable
fun EasyDiaryTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    val fontSize = context.config.settingFontSizeSp
    val lineSpacingScaleFactor = context.config.lineSpacingScaleFactor
    val isFocused by interactionSource.collectIsFocusedAsState()

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        textStyle =
            TextStyle(
                color = textColor,
                fontSize = fontSize.sp,
                fontFamily = fontFamily,
                lineHeight = (fontSize * lineSpacingScaleFactor).sp,
            ),
        singleLine = true,
        visualTransformation = visualTransformation,
        cursorBrush = SolidColor(primaryColor),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = TEXT_FIELD_MIN_HEIGHT_DP.dp)
                            .padding(vertical = TEXT_FIELD_VERTICAL_PADDING_DP.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty() && hint != null) {
                        SimpleText(
                            text = hint,
                            alpha = HINT_ALPHA,
                            fontColor = textColor,
                            fontSize = fontSize,
                            fontFamily = fontFamily,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
                // The underline of the XML `EditText` the field replaces, in the primary color while the field has
                // the focus as the focused border of the other Compose fields of the app.
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(TEXT_FIELD_UNDERLINE_THICKNESS_DP.dp)
                            .background(if (isFocused) primaryColor else textColor.copy(alpha = UNFOCUSED_UNDERLINE_ALPHA)),
                )
            }
        },
    )
}

/** The field stays at least this tall, the 48dp minimum height every Compose input field of the app shares. */
private const val TEXT_FIELD_MIN_HEIGHT_DP = 48

/** The room over and under the text inside the field. */
private const val TEXT_FIELD_VERTICAL_PADDING_DP = 8

/** The underline of the XML `EditText`. */
private const val TEXT_FIELD_UNDERLINE_THICKNESS_DP = 1

/** `Context.updateTextColors` set the hint of `MyEditText` to `textColor.adjustAlpha(0.5f)`. */
private const val HINT_ALPHA = 0.5F

/** The unfocused border alpha of the other Compose fields of the app (`unfocusedBorderColor = textColor.copy(0.4f)`). */
private const val UNFOCUSED_UNDERLINE_ALPHA = 0.4F
