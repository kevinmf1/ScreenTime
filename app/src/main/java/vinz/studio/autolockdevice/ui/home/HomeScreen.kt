package vinz.studio.autolockdevice.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vinz.studio.autolockdevice.device.Brand
import vinz.studio.autolockdevice.device.permissions
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.Cornflower
import vinz.studio.autolockdevice.ui.Midnight
import vinz.studio.autolockdevice.ui.PreviewSurface
import vinz.studio.autolockdevice.ui.ScreenColumn
import vinz.studio.autolockdevice.ui.ScreenHeading
import vinz.studio.autolockdevice.ui.ScreenPreviews
import vinz.studio.autolockdevice.ui.Steel
import vinz.studio.autolockdevice.ui.clockAt
import vinz.studio.autolockdevice.ui.deviceContext
import vinz.studio.autolockdevice.ui.formatMinutes

private val PRESETS = listOf(5L, 10L, 15L, 30L, 60L, 120L)

@Composable
fun HomeScreen(resumeTick: Int, onSetup: () -> Unit) {
    val ctx = deviceContext()
    val missing = remember(ctx, resumeTick) {
        ctx?.let { permissions(it).filter { permission -> permission.required && !permission.granted } }.orEmpty()
    }
    val brand = remember(ctx) { ctx?.let { Brand.current() } }
    var minutes by rememberSaveable { mutableLongStateOf(10L) }
    var confirm by remember { mutableStateOf(false) }

    ScreenColumn {
        ScreenHeading(tr("Jeda dari HP", "Take a phone break"))
        Spacer(Modifier.height(18.dp))
        DurationPanel(minutes, onChange = { minutes = it })
        Spacer(Modifier.height(16.dp))
        Text(tr("Pilihan cepat", "Quick durations"), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PRESETS.forEach { preset ->
                ChoiceChip(
                    selected = minutes == preset,
                    onClick = { minutes = preset },
                    label = formatMinutes(preset),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { confirm = true }, enabled = missing.isEmpty(),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
            shape = MaterialTheme.shapes.medium,
        ) {
            Icon(Icons.Filled.Lock, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Kunci sekarang", "Lock now"))
        }

        Spacer(Modifier.height(28.dp))
        FocusSection(resumeTick, enabled = missing.isEmpty())

        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr("Selesaikan setup dulu", "Finish setup first"), fontWeight = FontWeight.Bold)
                    Text(tr("Belum diizinkan: ", "Not allowed yet: ") + missing.joinToString { it.title })
                    TextButton(
                        onClick = onSetup,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    ) { Text(tr("Buka pengaturan izin", "Open permission settings")) }
                }
            }
        } else if (ctx != null && brand != null && !LockState.vendorSeen(ctx)) {
            // Shown until the brand checklist has been opened once (its state can't be read).
            Spacer(Modifier.height(16.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr("Pengaturan tambahan untuk HP ${brand.label}", "Extra settings for ${brand.label} phones"), fontWeight = FontWeight.Bold)
                    Text(tr("Supaya countdown dan lock tetap jalan dengan andal di HP ini.", "So the countdown and lock keep working reliably on this phone."))
                    TextButton(onClick = onSetup) { Text(tr("Lihat pengaturan", "View settings")) }
                }
            }
        }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text(tr("Kunci HP ${formatMinutes(minutes)}?", "Lock the phone for ${formatMinutes(minutes)}?")) },
        text = { Text(tr("Selama timer berjalan HP tidak bisa dipakai dan lock tidak bisa dibatalkan.", "While the timer runs the phone can't be used and the lock can't be cancelled.")) },
        confirmButton = {
            Button(
                onClick = {
                    confirm = false
                    ctx?.let { LockState.start(it, minutes) }
                },
                shape = MaterialTheme.shapes.medium,
            ) { Text(tr("Kunci", "Lock")) }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text(tr("Batal", "Cancel")) } },
    )
}

@ScreenPreviews
@Composable
private fun HomeScreenPreview() {
    PreviewSurface { HomeScreen(resumeTick = 0, onSetup = {}) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurationPanel(minutes: Long, onChange: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val darkBackground = colors.background.luminance() < 0.5f
    val unlockAt = clockAt(System.currentTimeMillis() + minutes * 60_000)
    val decrease = tr("Kurangi satu menit", "Decrease by one minute")
    val increase = tr("Tambah satu menit", "Increase by one minute")
    val max = LockState.MAX_MINUTES.toLong()
    val buttonColors = IconButtonDefaults.outlinedIconButtonColors(
        contentColor = Color.White,
        disabledContentColor = Steel.copy(alpha = 0.55f),
    )
    val sliderInteractions = remember { MutableInteractionSource() }
    val sliderColors = SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = if (darkBackground) colors.primary else Cornflower,
        inactiveTrackColor = Steel.copy(alpha = if (darkBackground) 0.72f else 0.58f),
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (darkBackground) colors.surfaceContainerHigh else Midnight,
        contentColor = Color.White,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, Steel.copy(alpha = 0.4f)),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(tr("Durasi kunci", "Lock duration"), color = Steel, style = MaterialTheme.typography.labelLarge)
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedIconButton(
                    onClick = { onChange(minutes - 1) },
                    enabled = minutes > 1,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = decrease },
                    shape = MaterialTheme.shapes.medium,
                    colors = buttonColors,
                    border = BorderStroke(1.dp, Steel),
                ) { Text("−", fontSize = 22.sp) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        "$minutes",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                        ),
                        softWrap = false,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 57.sp),
                    )
                    Text(
                        if (minutes < 60) tr("menit", "minutes") else formatMinutes(minutes),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = Steel,
                    )
                }
                OutlinedIconButton(
                    onClick = { onChange(minutes + 1) },
                    enabled = minutes < max,
                    modifier = Modifier.size(48.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = buttonColors,
                    border = BorderStroke(1.dp, Steel),
                ) { Icon(Icons.Filled.Add, increase) }
            }
            val duration = tr("Durasi kunci dalam menit", "Lock duration in minutes")
            Slider(
                value = minutes.toFloat(),
                onValueChange = { onChange(it.toLong().coerceIn(1, max)) },
                valueRange = 1f..max.toFloat(),
                modifier = Modifier.semantics { contentDescription = duration },
                interactionSource = sliderInteractions,
                thumb = {
                    SliderDefaults.Thumb(sliderInteractions, colors = sliderColors, thumbSize = DpSize(18.dp, 18.dp))
                },
                track = {
                    SliderDefaults.Track(
                        sliderState = it,
                        modifier = Modifier.height(4.dp),
                        colors = sliderColors,
                        drawStopIndicator = null,
                        thumbTrackGapSize = 0.dp,
                    )
                },
            )
            HorizontalDivider(Modifier.padding(bottom = 12.dp), color = Steel.copy(alpha = 0.4f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Bisa dipakai lagi sekitar", "Usable again around"),
                    modifier = Modifier.weight(1f),
                    color = Steel,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(unlockAt, style = MaterialTheme.typography.labelLarge, softWrap = false)
            }
        }
    }
}
