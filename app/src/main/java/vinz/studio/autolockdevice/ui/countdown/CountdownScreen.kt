package vinz.studio.autolockdevice.ui.countdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.clockAt
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatClock

@Composable
fun CountdownScreen(onDone: () -> Unit) {
    val ctx = deviceContext()
    var left by remember(ctx) { mutableLongStateOf(ctx?.let(LockState::remaining) ?: 90_000L) }
    val total = remember(ctx) { (ctx?.let(LockState::total) ?: 180_000L).coerceAtLeast(1) }
    val message = remember(ctx) {
        ctx?.let(LockState::message) ?: tr("Istirahat dulu dari HP.", "Take a break from your phone.")
    }
    // During a focus session, say which block this is.
    val focus = remember(ctx) {
        ctx?.let(LockState::pomodoro)?.let { p -> p.focusNumber(System.currentTimeMillis())?.let { it to p.cycles } }
    }

    LaunchedEffect(ctx) {
        val previewEnd = System.currentTimeMillis() + left
        while (true) {
            left = ctx?.let(LockState::remaining) ?: (previewEnd - System.currentTimeMillis()).coerceAtLeast(0)
            if (left <= 0) {
                onDone()
                break
            }
            delay(1000)
        }
    }

    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 440.dp).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(color = colors.primaryContainer, shape = MaterialTheme.shapes.medium) {
                Icon(
                    Icons.Filled.Lock, null,
                    modifier = Modifier.padding(12.dp).size(24.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                focus?.let { (n, of) -> tr("Fokus $n dari $of", "Focus $n of $of") } ?: tr("HP terkunci", "Phone locked"),
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(20.dp))
            Box(Modifier.widthIn(max = 264.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (left.toFloat() / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = colors.primary,
                    strokeWidth = 5.dp,
                    trackColor = colors.outlineVariant,
                )
                BasicText(
                    formatClock(left),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = colors.onBackground, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 56.sp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                message, color = colors.onBackground, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Bisa dipakai lagi pukul ${clockAt(System.currentTimeMillis() + left)}", "Usable again at ${clockAt(System.currentTimeMillis() + left)}"),
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun CountdownScreenPreview() {
    PreviewSurface { CountdownScreen(onDone = {}) }
}
