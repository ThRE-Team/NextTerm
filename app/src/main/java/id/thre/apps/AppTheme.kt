package id.thre.apps

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import id.thre.apps.ui.*

private val ThreDarkColorScheme = darkColorScheme(
    primary = ThreAccentBlue,
    secondary = ThreAccentMint,
    tertiary = ThreAccentOrange,
    background = ThreBgDark,
    surface = ThreCardDark,
    onPrimary = ThreTextPrimary,
    onBackground = ThreTextPrimary,
    onSurface = ThreTextPrimary,
    error = ThreAccentRed
)

@Composable
fun ThreAppsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ThreDarkColorScheme,
        content = content
    )
}
