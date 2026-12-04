package vinz.studio.autolockdevice.ui.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.commitment.Commitment
import vinz.studio.autolockdevice.device.openUsageAccess
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.limit.ScreenLimit
import vinz.studio.autolockdevice.lock.LockState
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.SectionHeading
import vinz.studio.autolockdevice.ui.formatMinutes
import vinz.studio.autolockdevice.ui.formatUsage
import vinz.studio.autolockdevice.usage.Usage

private val LIMIT_CHOICES = listOf(30, 60, 120, 180, 240, 360)

private val LOCK_CHOICES = listOf(15, 30, 60, 120)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimitSection(resumeTick: Int) {
    val ctx = LocalContext.current
    var cfg by remember(resumeTick) { mutableStateOf(LockState.limit(ctx)) }
    var confirm by remember { mutableStateOf<LockState.Limit?>(null) }
    var pending by remember(resumeTick) { mutableStateOf(LockState.pendingLimit(ctx)) }
    var delayConfirm by remember { mutableStateOf<LockState.Limit?>(null) }
    val access = remember(resumeTick) { Usage.hasAccess(ctx) }
    val used = remember(resumeTick, cfg) {
        if (access) ScreenLimit.usedToday(ctx) else 0L
    }
    val lastLock = LockState.limitLastLockUsage(ctx, Usage.dayStart(System.currentTimeMillis()))

    fun apply(n: LockState.Limit) {
        cfg = n
        LockState.setLimit(ctx, n) // locks right away if today's use is already over
    }
    // Turning it on (or lowering it) below today's usage would lock instantly: ask first.
    fun update(n: LockState.Limit) {
        if (!Commitment.limitImmediate(cfg, n)) {
            delayConfirm = n // turning off, raising the limit or shortening the lock waits 24 hours
            return
        }
        // While off, picking values is free; turning on or tightening is a 24-hour commitment.
        if (n.enabled) confirm = n else apply(n)
    }

    val title = tr("Batas screen time harian", "Daily screen-time limit")
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    SectionHeading(title)
                    Text(
                        tr("Kunci otomatis kalau pemakaian hari ini melewati batas.", "Lock automatically when today's usage passes the limit."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = cfg.enabled,
                    onCheckedChange = { update(cfg.copy(enabled = it)) },
                    modifier = Modifier.semantics { contentDescription = title },
                )
            }
            pending?.let { (p, at) ->
                PendingBanner(
                    if (!p.enabled) tr("Mematikan batas", "Turning off the limit") else tr("Batas ${formatMinutes(p.limitMinutes.toLong())}, kunci ${formatMinutes(p.lockMinutes.toLong())}", "Limit ${formatMinutes(p.limitMinutes.toLong())}, lock ${formatMinutes(p.lockMinutes.toLong())}"),
                    at,
                ) { LockState.clearPendingLimit(ctx); pending = null }
            }
            if (cfg.enabled && !access) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Butuh izin akses penggunaan supaya batas bisa dihitung.", "Usage access is needed to measure the limit."),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = { openUsageAccess(ctx) }) { Text(tr("Izinkan akses penggunaan", "Allow usage access")) }
            } else if (cfg.enabled) {
                Spacer(Modifier.height(12.dp))
                Text(tr("Hari ini: ${formatUsage(used)} dari ${formatMinutes(cfg.limitMinutes.toLong())}", "Today: ${formatUsage(used)} of ${formatMinutes(cfg.limitMinutes.toLong())}"))
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (used.toFloat() / (cfg.limitMinutes * 60_000)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text(tr("Batas per hari", "Limit per day"), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LIMIT_CHOICES.forEach { m ->
                    ChoiceChip(
                        selected = cfg.limitMinutes == m, onClick = { update(cfg.copy(limitMinutes = m)) },
                        label = formatMinutes(m.toLong()),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(tr("Lama dikunci", "Lock duration"), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LOCK_CHOICES.forEach { m ->
                    ChoiceChip(
                        selected = cfg.lockMinutes == m, onClick = { update(cfg.copy(lockMinutes = m)) },
                        label = formatMinutes(m.toLong()),
                    )
                }
            }
            Text(
                tr("Setelah lock selesai, setiap ${ScreenLimit.BONUS / 60_000} menit pemakaian tambahan HP dikunci lagi.", "After the lock ends, every extra ${ScreenLimit.BONUS / 60_000} minutes of use locks the phone again."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    delayConfirm?.let { n ->
        DelayDialog(
            onDismiss = { delayConfirm = null },
            onConfirm = {
                val at = System.currentTimeMillis() + Commitment.DELAY
                LockState.setPendingLimit(ctx, n, at)
                pending = n to at
                delayConfirm = null
            },
        )
    }

    confirm?.let { n ->
        val over = access && used >= ScreenLimit.threshold(n.limitMinutes, lastLock) && !LockState.isLocked(ctx)
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (cfg.enabled) tr("Perketat batas?", "Tighten the limit?") else tr("Aktifkan batas?", "Turn on the limit?")) },
            text = {
                Text(
                    tr("Batas ${formatMinutes(n.limitMinutes.toLong())} per hari, lalu kunci ${formatMinutes(n.lockMinutes.toLong())}. ", "Limit ${formatMinutes(n.limitMinutes.toLong())} per day, then lock for ${formatMinutes(n.lockMinutes.toLong())}. ") +
                        tr("Setelah ini, mematikan atau melonggarkan batas baru berlaku 24 jam kemudian.", "After this, turning it off or loosening it only takes effect 24 hours later.") +
                        (if (over) tr("\n\nPemakaian hari ini (${formatUsage(used)}) sudah melewati batas: HP akan langsung terkunci.", "\n\nToday's usage (${formatUsage(used)}) is already over the limit: the phone will lock right away.") else "")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirm = null
                        if (pending != null) { // stricter change replaces any pending loosening
                            LockState.clearPendingLimit(ctx)
                            pending = null
                        }
                        apply(n)
                    },
                    shape = MaterialTheme.shapes.medium,
                ) { Text(if (over) tr("Aktifkan & kunci", "Turn on & lock") else tr("Aktifkan", "Turn on")) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(tr("Batal", "Cancel")) } },
        )
    }
}
