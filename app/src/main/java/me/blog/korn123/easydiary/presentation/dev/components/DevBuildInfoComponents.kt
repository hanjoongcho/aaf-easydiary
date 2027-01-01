package me.blog.korn123.easydiary.presentation.dev.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.ComposeConstants.CARD_ELEVATION_DP
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.ComposeConstants.VERTICAL_PADDING
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_L
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_S
import me.blog.korn123.easydiary.presentation.components.SimpleText

/**
 * The Build Info summary card at the top of the dev console.
 *
 * It replaces the top app bar of the dev console (which only carried the title, the version string and the close
 * icon) and the `Check Build Info` dialog card: the same build information is laid out here as a two-column
 * key-value grid so it can be read at a glance without tapping anything. The version and commit values come from
 * [BuildConfig], the device and OS values from [Build], the same fields the `Check Build Info` dialog showed.
 *
 * The card keeps the [me.blog.korn123.easydiary.presentation.settings.components.SimpleCard] look (background color,
 * corner radius, elevation and the card view policy padding) and draws every text with [SimpleText], so the global
 * font size, font family, line spacing and theme colors apply as they do to the other dev console cards.
 */
@Composable
fun DevBuildInfoCard(
    modifier: Modifier = Modifier,
) {
    val config = LocalContext.current.config
    val fontSize = config.settingFontSizeSp
    val entries =
        listOf(
            BuildInfoEntry("Version", "v${BuildConfig.VERSION_NAME}"),
            BuildInfoEntry("Version Code", "${BuildConfig.VERSION_CODE}"),
            BuildInfoEntry("Flavor", BuildConfig.FLAVOR),
            BuildInfoEntry("Build Type", BuildConfig.BUILD_TYPE),
            BuildInfoEntry("Commit", BuildConfig.GIT_COMMIT_HASH),
            BuildInfoEntry("Android", "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"),
            BuildInfoEntry("Manufacturer", Build.MANUFACTURER),
            BuildInfoEntry("Model", Build.MODEL),
        )
    Card(
        shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp),
        colors = CardDefaults.cardColors(Color(config.backgroundColor)),
        modifier =
            if (config.enableCardViewPolicy) {
                modifier.padding(HORIZONTAL_PADDING.dp, VERTICAL_PADDING.dp)
            } else {
                modifier.padding(1.dp, 1.dp)
            },
        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION_DP.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SimpleText(
                text = "Easy-Diary Dev Mode",
                fontWeight = FontWeight.Bold,
                fontSize = fontSize * FONT_SIZE_RATIO_L,
                modifier = Modifier.fillMaxWidth(),
            )
            SimpleText(
                text = "Build Info",
                alpha = 0.6f,
                fontSize = fontSize * FONT_SIZE_RATIO_S,
                modifier = Modifier.fillMaxWidth(),
            )
            entries.chunked(2).forEach { rowEntries ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowEntries.forEach { entry ->
                        BuildInfoEntryColumn(
                            entry = entry,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // A row with one entry keeps it in the left column instead of stretching it across both.
                    if (rowEntries.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            BuildInfoEntryColumn(
                entry = BuildInfoEntry("Commit Title", BuildConfig.GIT_COMMIT_TITLE),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private data class BuildInfoEntry(
    val label: String,
    val value: String,
)

@Composable
private fun BuildInfoEntryColumn(
    entry: BuildInfoEntry,
    modifier: Modifier = Modifier,
) {
    val fontSize = LocalContext.current.config.settingFontSizeSp
    Column(modifier = modifier) {
        SimpleText(
            text = entry.label,
            alpha = 0.6f,
            fontSize = fontSize * FONT_SIZE_RATIO_S,
        )
        SimpleText(
            text = entry.value,
            fontSize = fontSize,
        )
    }
}
