package vinz.studio.autolockdevice.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Terang", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Gelap", widthDp = 393, heightDp = 852, uiMode = Configuration.UI_MODE_NIGHT_YES)
internal annotation class ScreenPreviews

private val LocalSampleData = staticCompositionLocalOf { false }

@Composable
internal fun deviceContext(): Context? =
    if (LocalSampleData.current || LocalInspectionMode.current) null else LocalContext.current

@Composable
internal fun PreviewSurface(
    mode: ThemeMode = ThemeMode.SYSTEM,
    contentModifier: Modifier = Modifier.safeDrawingPadding(),
    content: @Composable () -> Unit,
) {
    // Run Preview uses the real Android context, so mark sample data explicitly as well.
    CompositionLocalProvider(LocalSampleData provides true) {
        AppTheme(mode) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(contentModifier) { content() }
            }
        }
    }
}
