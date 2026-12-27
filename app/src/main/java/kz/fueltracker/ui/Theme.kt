package kz.fueltracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0F3D39),
    secondary = Color(0xFFD97706),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0F3D39),
    tertiary = Color(0xFFF59E0B),
    background = Color(0xFFF4F7F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF4F7F9),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF475569),
    surfaceVariant = Color(0xFFE2E8F0),
    outlineVariant = Color(0xFFCBD5E1),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF8FAFC),
    surfaceContainerHighest = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF14B8A6),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFF59E0B),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFF59E0B),
    background = Color(0xFF0F151F),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F151F),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceVariant = Color(0xFF1E293B),
    outlineVariant = Color(0xFF263344),
    surfaceContainer = Color(0xFF161F2E),
    surfaceContainerHigh = Color(0xFF1B2638),
    surfaceContainerHighest = Color(0xFF222E42),
)

/** Басты карточканың градиенті. Үстіндегі мәтін екі тақырыпта да ақ. */
val HeroColors = listOf(Color(0xFF0D4F4B), Color(0xFF14B8A6))

@Composable
fun FuelTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
