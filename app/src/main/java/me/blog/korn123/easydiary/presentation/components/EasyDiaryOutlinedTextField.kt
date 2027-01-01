package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
 * The one-line outlined input field every Compose screen of the app shares (BasicTextField with the outline of
 * [OutlinedTextFieldDefaults.DecorationBox]).
 *
 * The app had the same input drawn at three heights (36dp, 44dp and Material's 56dp) and typed into with Material's
 * fixed 16sp default, so a search field looked different from screen to screen and ignored the global font size
 * setting. This field gives them one rule:
 *
 * - It is at least [FIELD_MIN_HEIGHT_DP] (48dp) tall. The minimum is a `heightIn`, not a fixed `height`, so the
 *   field grows with the text when the global font size is large and the text is never clipped.
 * - A field with a floating [label] is at least [LABELLED_FIELD_MIN_HEIGHT_DP] (56dp) tall. Material draws that
 *   label over the top border (the cutout), so the label needs the extra room above the text; at 48dp the label
 *   would ride onto the text. Material's own outlined field with a label is 56dp for the same reason.
 * - Both the text the writer types and the placeholder are drawn like [SimpleText]: `config.settingFontSizeSp` in
 *   sp, the line spacing setting and the font chosen in Settings, so a font size or font family change in Settings
 *   reaches the input text itself as well as the labels around it.
 * - The border is the app's: primary while focused and the text color at 40% otherwise, as [EasyDiaryTextField].
 * - The caller's [modifier] (padding, weight, ...) sits on a [Box] around the field, and the 48dp/56dp minimum on the
 *   [BasicTextField] inside it. Chaining the two on one node let an outer `padding` eat into the minimum height
 *   (a 48dp field with `vertical = 8.dp` padding drew a 32dp border), so the border now always gets the full height
 *   and the padding stays outside it. A modifier that has to reach the focusable text field itself, such as
 *   `focusRequester`, goes through [fieldModifier].
 *
 * The field is never filled with a container color unless the caller gives one ([containerColor]), so it sits on
 * the background of the screen or dialog that hosts it. [fontFamily] is null in a preview
 * (`LocalInspectionMode`), where reading the font setting would crash, the same guard [SimpleText] and
 * [EasyDiaryTextField] keep.
 *
 * @param value The text the field shows.
 * @param onValueChange Invoked with the new text on every change.
 * @param modifier The modifier of the field as a whole (width, padding, weight, ...), applied to the outer [Box].
 * @param fieldModifier The modifier applied directly to the [BasicTextField] inside the box, for a modifier that
 * must reach the focusable text field itself (`focusRequester`, ...); [modifier] covers the rest.
 * @param placeholder The hint shown while [value] is empty, or null for no placeholder.
 * @param label The floating label written into the top border, or null for a field without one.
 * @param leadingIcon The icon drawn before the text, such as a search glyph, or null for none.
 * @param trailingIcon The action drawn after the text, such as a clear or confirm button, or null for none.
 * @param singleLine Whether the field stays on one line; every field of the app is single line.
 * @param keyboardOptions The keyboard type and the IME action of the field.
 * @param keyboardActions What an IME action does, such as confirming the dialog or adding the tag.
 * @param interactionSource The interaction of the field, for a caller that needs its focus state.
 * @param containerColor The color inside the border, or null for the transparent background of the host.
 * @param textColor The color of the typed text; the default is the text color setting.
 * @param placeholderColor The color of the hint, alpha included; the default is the text color at [PLACEHOLDER_ALPHA].
 * @param cursorColor The color of the cursor; the default is the primary color.
 * @param focusedBorderColor The color of the border while focused; the default is the primary color.
 * @param unfocusedBorderColor The color of the border while unfocused; the default is the text color at
 * [UNFOCUSED_BORDER_ALPHA].
 * @param fontFamily The font family the field is drawn with; the default is the font chosen in Settings.
 * @param fontSize The global font size setting in sp; the default is the current setting.
 */
@Composable
fun EasyDiaryOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    containerColor: Color? = null,
    textColor: Color? = null,
    placeholderColor: Color? = null,
    cursorColor: Color? = null,
    focusedBorderColor: Color? = null,
    unfocusedBorderColor: Color? = null,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    fontSize: Float = LocalContext.current.config.settingFontSizeSp,
) {
    val context = LocalContext.current
    val defaultTextColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    val resolvedTextColor = textColor ?: defaultTextColor
    val resolvedPlaceholderColor = placeholderColor ?: defaultTextColor.copy(alpha = PLACEHOLDER_ALPHA)
    val resolvedCursorColor = cursorColor ?: primaryColor
    val resolvedFocusedBorderColor = focusedBorderColor ?: primaryColor
    val resolvedUnfocusedBorderColor = unfocusedBorderColor ?: defaultTextColor.copy(alpha = UNFOCUSED_BORDER_ALPHA)
    val lineSpacingScaleFactor = context.config.lineSpacingScaleFactor
    val resolvedContainerColor = containerColor ?: Color.Transparent
    val minHeight = if (label != null) LABELLED_FIELD_MIN_HEIGHT_DP.dp else FIELD_MIN_HEIGHT_DP.dp
    val labelContent: (@Composable () -> Unit)? =
        label?.let { text ->
            val content: @Composable () -> Unit = {
                SimpleText(
                    text = text,
                    fontColor = resolvedTextColor,
                    fontSize = fontSize,
                    fontFamily = fontFamily,
                    maxLines = 1,
                )
            }
            content
        }
    val placeholderContent: (@Composable () -> Unit)? =
        placeholder?.let { text ->
            val content: @Composable () -> Unit = {
                SimpleText(
                    text = text,
                    alpha = resolvedPlaceholderColor.alpha,
                    fontColor = resolvedPlaceholderColor,
                    fontSize = fontSize,
                    fontFamily = fontFamily,
                    maxLines = 1,
                )
            }
            content
        }

    Box(modifier = modifier) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier.fillMaxWidth().heightIn(min = minHeight),
            textStyle =
                TextStyle(
                    color = resolvedTextColor,
                    fontSize = fontSize.sp,
                    fontFamily = fontFamily,
                    lineHeight = (fontSize * lineSpacingScaleFactor).sp,
                ),
            singleLine = singleLine,
            cursorBrush = SolidColor(resolvedCursorColor),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                OutlinedTextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = innerTextField,
                    enabled = true,
                    singleLine = singleLine,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interactionSource,
                    label = labelContent,
                    placeholder = placeholderContent,
                    leadingIcon = leadingIcon,
                    trailingIcon = trailingIcon,
                    contentPadding = PaddingValues(horizontal = FIELD_HORIZONTAL_PADDING_DP.dp, vertical = FIELD_VERTICAL_PADDING_DP.dp),
                    container = {
                        OutlinedTextFieldDefaults.Container(
                            enabled = true,
                            isError = false,
                            interactionSource = interactionSource,
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = resolvedFocusedBorderColor,
                                    unfocusedBorderColor = resolvedUnfocusedBorderColor,
                                    focusedContainerColor = resolvedContainerColor,
                                    unfocusedContainerColor = resolvedContainerColor,
                                ),
                        )
                    },
                )
            },
        )
    }
}

/** The minimum height of every outlined input field without a floating label. */
private const val FIELD_MIN_HEIGHT_DP = 48

/** The minimum height of an outlined field with a floating label: 48dp of the field plus the room the cutout label needs. */
private const val LABELLED_FIELD_MIN_HEIGHT_DP = 56

/** The room between the text and the border (and the leading/trailing icons). */
private const val FIELD_HORIZONTAL_PADDING_DP = 12
private const val FIELD_VERTICAL_PADDING_DP = 8

/** The hint reads lighter than the text, like the placeholders the screens showed before. */
private const val PLACEHOLDER_ALPHA = 0.6F

/** The unfocused border alpha of the Compose fields of the app (`unfocusedBorderColor = textColor.copy(0.4f)`). */
private const val UNFOCUSED_BORDER_ALPHA = 0.4F
