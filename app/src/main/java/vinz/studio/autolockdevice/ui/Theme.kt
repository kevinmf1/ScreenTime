package vinz.studio.autolockdevice.ui

import android.view.Window
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

internal val Cobalt = Color(0xFF1763E8)
internal val Midnight = Color(0xFF071A3D)
internal val Steel = Color(0xFF8FA6D8)
internal val Cornflower = Color(0xFF6A96FF)
private val CobaltDeep = Color(0xFF104FBF)
private val BlueTint = Color(0xFFE8EFFF)
private val Mist = Color(0xFFF4F7FD)
private val Slate = Color(0xFF4A5B78)
private val Line = Color(0xFFD7E0F0)
private val Gold = Color(0xFFE3C58C)
private val DarkBackground = Color(0xFF10151E)
private val DarkRaisedSurface = Color(0xFF263751)

private val lightScheme = lightColorScheme(
    primary = Cobalt,
    onPrimary = Color.White,
    primaryContainer = BlueTint,
    onPrimaryContainer = Midnight,
    inversePrimary = Cornflower,
    secondary = CobaltDeep,
    onSecondary = Color.White,
    secondaryContainer = BlueTint,
    onSecondaryContainer = CobaltDeep,
    tertiary = Color(0xFF73521C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF8EDD7),
    onTertiaryContainer = Color(0xFF51390F),
    background = Mist,
    onBackground = Midnight,
    surface = Color.White,
    onSurface = Midnight,
    surfaceVariant = BlueTint,
    onSurfaceVariant = Slate,
    surfaceTint = Cobalt,
    inverseSurface = Midnight,
    inverseOnSurface = Mist,
    outline = Color(0xFF7483A0),
    outlineVariant = Line,
    surfaceDim = Line,
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Mist,
    surfaceContainer = Mist,
    surfaceContainerHigh = BlueTint,
    surfaceContainerHighest = Line,
)

private val darkScheme = darkColorScheme(
    primary = Color(0xFF8BABFF),
    onPrimary = Midnight,
    primaryContainer = Color(0xFF233F70),
    onPrimaryContainer = BlueTint,
    inversePrimary = Cobalt,
    secondary = Steel,
    onSecondary = Midnight,
    secondaryContainer = Color(0xFF233F70),
    onSecondaryContainer = BlueTint,
    tertiary = Gold,
    onTertiary = Midnight,
    tertiaryContainer = Color(0xFF503C1E),
    onTertiaryContainer = Color(0xFFF8EDD7),
    background = DarkBackground,
    onBackground = Mist,
    surface = Color(0xFF202C40),
    onSurface = Mist,
    surfaceVariant = DarkRaisedSurface,
    onSurfaceVariant = Color(0xFFBECDE9),
    surfaceTint = Cornflower,
    inverseSurface = Mist,
    inverseOnSurface = Midnight,
    outline = Steel,
    outlineVariant = Color(0xFF536987),
    surfaceDim = DarkBackground,
    surfaceBright = Color(0xFF304159),
    surfaceContainerLowest = Color(0xFF0C111A),
    surfaceContainerLow = Color(0xFF181F2D),
    surfaceContainer = Color(0xFF202A3B),
    surfaceContainerHigh = DarkRaisedSurface,
    surfaceContainerHighest = Color(0xFF304159),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val typography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFeatureSettings = "tnum"),
        displaySmall = base.displaySmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
internal fun AppTheme(
    mode: ThemeMode,
    window: Window? = null,
    darkNavigationBar: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    if (window != null) {
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark && !darkNavigationBar
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
