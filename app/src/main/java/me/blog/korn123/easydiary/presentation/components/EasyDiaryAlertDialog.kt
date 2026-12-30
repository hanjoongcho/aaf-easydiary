package me.blog.korn123.easydiary.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * The dialog every screen of the app shows, drawn with Compose so that a Compose screen can open a dialog
 * that looks like the XML ones instead of a Material 3 `AlertDialog`.
 *
 * It is the Compose counterpart of `Context.updateAlertDialog`, and takes its look from the same places that
 * function paints: the window is the background color of the theme rounded by 3dp and as wide as the AppCompat
 * dialog window the XML dialogs got (see [DIALOG_WIDTH_FRACTION_PORTRAIT]), the title bar above it the
 * primary color with the title in bold white at [TITLE_FONT_SIZE_SCALE] times the text size setting
 * (`config.settingFontSizeSp`, in sp: the setting scales the title as it scales the body; the bar is left out
 * when the dialog carries no title), the
 * optional icon in white at the start of the title, the content on the background color with the 15dp padding
 * of `dialog_message.xml` (or none, where the XML dialog put a custom view without that padding), and the
 * buttons at the bottom end of the dialog in the text color.
 *
 * ```
 * EasyDiaryAlertDialog(
 *     onDismissRequest = onDismiss,
 *     buttons = {
 *         EasyDiaryDialogButton(text = stringResource(R.string.cancel), onClick = onDismiss)
 *     },
 * ) {
 *     SimpleText(text = message)
 * }
 * ```
 *
 * The content is a slot on purpose: the app's dialogs carry a plain message, a list, or a small form, and the
 * slot lets each caller write what it needs with [SimpleText], which already follows the theme font, the text
 * color and the text size setting. The body takes the height the title and the buttons leave on screen and
 * only as much of it as the content needs (`weight(1f, fill = false)`), so a short body shrinks the dialog
 * around it while a tall one cannot push the title or the buttons off the screen. A caller whose content can
 * grow past that height scrolls it itself (see `WritingStreakCard`), because one scroll on top of another in
 * the same direction would not move.
 *
 * @param onDismissRequest Invoked on a tap outside the dialog and on the back key, the places the XML dialog
 * reports through its cancel listener. A button is expected to call it as well once it is done.
 * @param title The text of the title bar, the app name by default as in `DialogMode.DEFAULT`; null leaves the bar
 * out for a dialog that only tells something, the way the screen had it before it moved to this dialog.
 * @param titleIconResId The drawable at the start of the title bar, shown white as `updateAlertDialog` tinted
 * the XML title icon (`Color.WHITE`); the launcher icon by default, the one `DialogMode.DEFAULT` passes, or null
 * for no icon.
 * @param dismissible Whether a tap outside the dialog or the back key closes it, the `cancelable` of
 * `Context.showAlertDialog`.
 * @param buttons The row at the bottom end of the dialog. The buttons are given in the order they read from
 * the left, so a caller with all three writes the neutral one first and the positive one last; null leaves the
 * row out for a dialog that only tells something.
 * @param buttonsBottomPadding The room under the button row inside the window: the 4dp of the button panel, the
 * room the XML dialog leaves, unless a dialog whose body already ends in open space asks for more so its button
 * stands away from the bottom edge; every other dialog keeps the panel and looks unchanged.
 * @param contentPadding The padding around the body: the 15dp of `dialog_message.xml` by default, or 0dp for a
 * body that is a custom view the XML dialog set with `setView` and without that padding, where the rows pad
 * themselves.
 * @param fontFamily The font family the title is drawn with; the default is the font chosen in Settings. A caller
 * that holds the setting as Compose state passes it so a font change reaches the title as well.
 * @param content The body of the dialog, laid out in a column with [contentPadding].
 */
@Composable
fun EasyDiaryAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = stringResource(R.string.app_name),
    titleIconResId: Int? = R.drawable.ic_easydiary,
    dismissible: Boolean = true,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    buttonsBottomPadding: Dp = BUTTON_PANEL_VERTICAL_PADDING_DP.dp,
    contentPadding: Dp = CONTENT_PADDING_DP.dp,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val backgroundColor = Color(context.config.backgroundColor)
    val primaryColor = Color(context.config.primaryColor)
    val titleFontSize = context.config.settingFontSizeSp * TITLE_FONT_SIZE_SCALE
    val widthFraction =
        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            DIALOG_WIDTH_FRACTION_LANDSCAPE
        } else {
            DIALOG_WIDTH_FRACTION_PORTRAIT
        }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                dismissOnBackPress = dismissible,
                dismissOnClickOutside = dismissible,
                usePlatformDefaultWidth = false,
            ),
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(widthFraction),
            shape = RoundedCornerShape(DIALOG_CORNER_RADIUS_DP.dp),
            color = backgroundColor,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (title != null) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(primaryColor)
                                .padding(TITLE_BAR_PADDING_DP.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (titleIconResId != null) {
                            Icon(
                                painter = painterResource(id = titleIconResId),
                                contentDescription = null,
                                modifier =
                                    Modifier
                                        .padding(horizontal = TITLE_ICON_MARGIN_DP.dp)
                                        .size(TITLE_ICON_SIZE_DP.dp),
                                tint = Color.White,
                            )
                        }
                        SimpleText(
                            modifier = Modifier.padding(start = TITLE_TEXT_MARGIN_DP.dp).weight(1F),
                            text = title,
                            fontSize = titleFontSize,
                            fontWeight = FontWeight.Bold,
                            fontColor = Color.White,
                            fontFamily = fontFamily,
                        )
                    }
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(contentPadding),
                    content = content,
                )

                if (buttons != null) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = BUTTON_PANEL_HORIZONTAL_PADDING_DP.dp,
                                    top = BUTTON_PANEL_VERTICAL_PADDING_DP.dp,
                                    end = BUTTON_PANEL_HORIZONTAL_PADDING_DP.dp,
                                    bottom = buttonsBottomPadding,
                                ),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        content = buttons,
                    )
                }
            }
        }
    }
}

/**
 * A button of an [EasyDiaryAlertDialog], written in the text color of the theme at [BUTTON_FONT_SIZE_SCALE]
 * times the text size setting (`config.settingFontSizeSp`), with the app font and the ripple of a tappable
 * element.
 *
 * It is meant for the `buttons` row of [EasyDiaryAlertDialog], where [RowScope] places it after the button
 * written before it.
 *
 * [fontFamily] is the font family of [SimpleText]; the default is the font chosen in Settings. A caller that holds
 * the setting as Compose state passes it so a font change reaches the button already on screen.
 */
@Composable
fun RowScope.EasyDiaryDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
) {
    val context = LocalContext.current
    val fontSize = context.config.settingFontSizeSp * BUTTON_FONT_SIZE_SCALE

    Box(
        modifier =
            modifier
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = BUTTON_HORIZONTAL_PADDING_DP.dp, vertical = BUTTON_VERTICAL_PADDING_DP.dp),
        contentAlignment = Alignment.Center,
    ) {
        SimpleText(
            text = text,
            fontSize = fontSize,
            fontColor = Color(context.config.textColor),
            fontFamily = fontFamily,
            maxLines = 1,
        )
    }
}

/** The window of the XML dialog is a rectangle of the background color rounded by 3dp. */
private const val DIALOG_CORNER_RADIUS_DP = 3F

/**
 * The width of the dialog window as a share of the screen, the width the AppCompat dialog window the XML dialogs
 * used gets from its theme: `abc_dialog_min_width_minor` is 95% of the screen width in portrait and
 * `abc_dialog_min_width_major` is 65% in landscape. `updateAlertDialog` replaced the window background with a
 * plain rounded rectangle, so the visible XML dialog spans that whole window width without the 9-patch insets.
 * Compose's platform default width is narrower (about 89% on a 360dp-wide phone), which cut off long file names.
 */
private const val DIALOG_WIDTH_FRACTION_PORTRAIT = 0.95F
private const val DIALOG_WIDTH_FRACTION_LANDSCAPE = 0.65F

/** The title bar of `partial_dialog_title.xml` pads its title by 15dp and keeps the icon 5dp apart from it. */
private const val TITLE_BAR_PADDING_DP = 15F
private const val TITLE_ICON_MARGIN_DP = 5F
private const val TITLE_TEXT_MARGIN_DP = 5F

/** The title icons are drawn at 24dp, the height the XML title takes around the default text size. */
private const val TITLE_ICON_SIZE_DP = 24F

/**
 * The title is the same size as the text size setting (`config.settingFontSizeSp`, in sp), so the setting scales
 * it as it scales the body.
 */
private const val TITLE_FONT_SIZE_SCALE = 1.0F

/** `dialog_message.xml` carries the message with the 15dp padding of the app cards. */
private const val CONTENT_PADDING_DP = 15F

/** The dialog buttons follow the text size setting (`config.settingFontSizeSp`), as the dialog title does. */
private const val BUTTON_FONT_SIZE_SCALE = 1.0F

/** The buttons of the XML dialog sit in a panel that keeps them 48dp tall and inside the window edge. */
private const val BUTTON_PANEL_HORIZONTAL_PADDING_DP = 8F
private const val BUTTON_PANEL_VERTICAL_PADDING_DP = 4F
private const val BUTTON_HORIZONTAL_PADDING_DP = 16F
private const val BUTTON_VERTICAL_PADDING_DP = 12F
