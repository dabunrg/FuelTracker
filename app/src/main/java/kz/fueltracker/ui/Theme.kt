package kz.fueltracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF006A6B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEFEE),
    onPrimaryContainer = Color(0xFF00302F),
    secondary = Color(0xFF9A5B00),
    secondaryContainer = Color(0xFFCDEFEE),
    onSecondaryContainer = Color(0xFF00302F),
    tertiary = Color(0xFFE08A00),
    background = Color(0xFFF1F5F6),
    onBackground = Color(0xFF172022),
    surface = Color(0xFFF1F5F6),
    onSurface = Color(0xFF172022),
    onSurfaceVariant = Color(0xFF526064),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7AD6D5),
    onPrimary = Color(0xFF003736),
    primaryContainer = Color(0xFF0B4F4F),
    onPrimaryContainer = Color(0xFFCDEFEE),
    secondary = Color(0xFFFFB95C),
    secondaryContainer = Color(0xFF0B4F4F),
    onSecondaryContainer = Color(0xFFCDEFEE),
    tertiary = Color(0xFFFFB95C),
    background = Color(0xFF0E1516),
    onBackground = Color(0xFFE0E6E7),
    surface = Color(0xFF0E1516),
    onSurface = Color(0xFFE0E6E7),
    onSurfaceVariant = Color(0xFFA9B6B9),
    surfaceContainer = Color(0xFF182123),
    surfaceContainerHigh = Color(0xFF1E292B),
    surfaceContainerHighest = Color(0xFF1C2628),
)

/** Басты карточканың градиенті. Үстіндегі мәтін екі тақырыпта да ақ. */
val HeroColors = listOf(Color(0xFF00494D), Color(0xFF007D7A))

@Composable
fun FuelTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
