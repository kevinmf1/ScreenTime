package vinz.studio.autolockdevice.ui

import java.text.SimpleDateFormat
import java.util.Date
import vinz.studio.autolockdevice.i18n.appLocale
import vinz.studio.autolockdevice.i18n.tr

fun formatClock(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    else "%02d:%02d".format(s / 60, s % 60)
}

fun formatMinutes(m: Long): String {
    val h = m / 60
    val r = m % 60
    return listOfNotNull(if (h > 0) tr("$h jam", "$h h") else null, if (r > 0 || h == 0L) tr("$r menit", "$r min") else null)
        .joinToString(" ")
}

fun clockAt(t: Long) = SimpleDateFormat("HH:mm", appLocale).format(Date(t))

fun formatUsage(ms: Long) = if (ms < 60_000) tr("< 1 menit", "< 1 min") else formatMinutes(ms / 60_000)
