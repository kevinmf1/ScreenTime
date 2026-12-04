package vinz.studio.autolockdevice.ui.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.i18n.AppLanguage
import vinz.studio.autolockdevice.i18n.Lang
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.quick.QuickLockWidget
import vinz.studio.autolockdevice.ui.ChoiceChip
import vinz.studio.autolockdevice.ui.deviceContext

/** System / Indonesian / English. Picking one recreates the screen so every string is rebuilt. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageSection() {
    val ctx = deviceContext()
    var current by remember(ctx) { mutableStateOf(ctx?.let(Lang::setting) ?: AppLanguage.SYSTEM) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { lang ->
            ChoiceChip(
                selected = lang == current,
                onClick = {
                    if (lang != current) {
                        if (ctx == null) {
                            current = lang
                        } else {
                            Lang.set(ctx, lang)
                            QuickLockWidget.refresh(ctx) // the widget label is rendered outside the app
                            (ctx as? Activity)?.recreate()
                        }
                    }
                },
                // Each language names itself, so it can be found even when the UI is in the other one.
                label = when (lang) {
                    AppLanguage.SYSTEM -> tr("Ikuti sistem", "Follow system")
                    AppLanguage.INDONESIAN -> "Bahasa Indonesia"
                    AppLanguage.ENGLISH -> "English"
                },
            )
        }
    }
}
