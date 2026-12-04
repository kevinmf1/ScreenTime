package vinz.studio.autolockdevice.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.R
import vinz.studio.autolockdevice.i18n.tr

private const val TAGLINE_ID = "Beri ruang untuk fokus."
private const val TAGLINE_EN = "Make room for focus."

@Composable
internal fun LaunchScreen(tagline: String = tr(TAGLINE_ID, TAGLINE_EN)) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Midnight).safeDrawingPadding().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val logoSize = minOf(288.dp, maxWidth, maxHeight * 0.65f)
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(logoSize))
        // The padded launcher drawable's lettering ends 15 units below center in its 108-unit viewport.
        Text(
            tagline,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = maxHeight / 2 + logoSize * (15f / 108f) + 20.dp),
            style = MaterialTheme.typography.titleMedium,
            color = Steel,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(name = "Splash Indonesia", widthDp = 393, heightDp = 852)
@Composable
private fun LaunchScreenIndonesianPreview() {
    PreviewSurface(ThemeMode.DARK) { LaunchScreen(TAGLINE_ID) }
}

@Preview(name = "Splash English", widthDp = 393, heightDp = 852)
@Composable
private fun LaunchScreenEnglishPreview() {
    PreviewSurface(ThemeMode.DARK) { LaunchScreen(TAGLINE_EN) }
}
