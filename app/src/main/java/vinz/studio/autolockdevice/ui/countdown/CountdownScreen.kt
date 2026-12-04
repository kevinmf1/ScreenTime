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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.Cornflower
import vinz.studio.autolockdevice.ui.Midnight
import vinz.studio.autolockdevice.ui.Steel
import vinz.studio.autolockdevice.ui.clockAt
import vinz.studio.autolockdevice.ui.formatClock

@Composable
fun CountdownScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var left by remember { mutableLongStateOf(LockState.remaining(ctx)) }
    val total = remember { LockState.total(ctx).coerceAtLeast(1) }
    val message = remember { LockState.message(ctx) }
    // During a focus session, say which block this is.
    val focus = remember {
        LockState.pomodoro(ctx)?.let { p -> p.focusNumber(System.currentTimeMillis())?.let { it to p.cycles } }
    }

    LaunchedEffect(Unit) {
        while (true) {
            left = LockState.remaining(ctx)
            if (left <= 0) {
                onDone()
                break
            }
            delay(1000)
        }
    }

    Box(
        Modifier.fillMaxSize().background(Midnight).safeDrawingPadding().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 440.dp).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
                Icon(
                    Icons.Filled.Lock, null, tint = Color.White,
                    modifier = Modifier.padding(12.dp).size(24.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                focus?.let { (n, of) -> tr("Fokus $n dari $of", "Focus $n of $of") } ?: tr("HP terkunci", "Phone locked"),
                color = Steel, style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(20.dp))
            Box(Modifier.widthIn(max = 264.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (left.toFloat() / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = Cornflower,
                    strokeWidth = 5.dp,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
                BasicText(
                    formatClock(left),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = Color.White, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 56.sp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                message, color = Color.White, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                tr("Bisa dipakai lagi pukul ${clockAt(System.currentTimeMillis() + left)}", "Usable again at ${clockAt(System.currentTimeMillis() + left)}"),
                color = Steel, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
        }
    }
}
