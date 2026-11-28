package me.blog.korn123.easydiary.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import me.blog.korn123.easydiary.extensions.adjustAlpha
import me.blog.korn123.easydiary.extensions.config

/**
 * The theme every Compose screen of the app is drawn in.
 *
 * The colors come from the customization the writer saved (`Config.primaryColor`, `Config.backgroundColor` and
 * `Config.textColor`, the same ones the XML screens read), not from the Material 3 template palette: a screen
 * that is handed from an XML screen to a Compose one keeps the theme it was drawn in. The dark scheme keeps the
 * dark default of the parts that are left unset, so a screen drawn with [darkTheme] set does not fall back to a
 * light surface or a dark outline.
 *
 * `darkTheme` stays false by default because the app carries its dark theme in the saved colors themselves (the
 * launcher's dark theme saves a black primary color, a dark background and a light text color) rather than in a
 * separate night mode.
 */
@Composable
fun AppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val config = LocalContext.current.config
    val primaryColor = Color(config.primaryColor.adjustAlpha(1f))
    val backgroundColor = Color(config.backgroundColor.adjustAlpha(1f))
    val textColor = Color(config.textColor.adjustAlpha(1f))

    val colorScheme =
        when {
            darkTheme -> darkColorScheme()
            else -> lightColorScheme()
        }.copy(
            primary = primaryColor,
            secondary = primaryColor,
            tertiary = primaryColor,
            background = backgroundColor,
            surface = backgroundColor,
            onBackground = textColor,
            onSurface = textColor,
        )

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
