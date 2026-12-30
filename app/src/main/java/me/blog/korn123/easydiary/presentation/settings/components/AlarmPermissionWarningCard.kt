package me.blog.korn123.easydiary.presentation.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.ComposeConstants.CARD_ELEVATION_DP
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.ComposeConstants.VERTICAL_PADDING
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.utils.FontUtils

/***************************************************************************************************
 *   Permission Warning Card
 *
 *   A condition of the app as a whole that stops the cards below it from doing what they say, with the way out of it
 *   in the same place: the settings screen renders it above the schedules when Android is not allowing exact alarms, so
 *   a schedule that is on is not left looking like one that will run.
 *
 ***************************************************************************************************/

@Composable
fun AlarmPermissionWarningCard(
    title: String,
    message: String,
    actionLabel: String,
    modifier: Modifier,
    lineSpacingScaleFactor: Float = LocalContext.current.config.lineSpacingScaleFactor,
    onActionClick: () -> Unit,
) {
    val fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        }

    Card(
        shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp),
        colors = CardDefaults.cardColors(Color(LocalContext.current.config.backgroundColor)),
        modifier =
            modifier.padding(HORIZONTAL_PADDING.dp, VERTICAL_PADDING.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION_DP.dp),
    ) {
        Column(
            modifier = Modifier.padding(start = 15.dp, top = 15.dp, end = 15.dp, bottom = 3.dp),
        ) {
            SimpleText(
                text = title,
                fontWeight = FontWeight.Bold,
                fontColor = Color(LocalContext.current.config.primaryColor),
                fontFamily = fontFamily,
                lineSpacingScaleFactor = lineSpacingScaleFactor,
            )
            Row(
                modifier = Modifier.padding(top = 5.dp),
            ) {
                SimpleText(
                    text = message,
                    alpha = 0.7f,
                    fontFamily = fontFamily,
                    lineSpacingScaleFactor = lineSpacingScaleFactor,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onActionClick,
                ) {
                    SimpleText(
                        text = actionLabel,
                        fontFamily = fontFamily,
                        fontColor = Color(LocalContext.current.config.primaryColor),
                        fontWeight = FontWeight.Bold,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    )
                }
            }
        }
    }
}
