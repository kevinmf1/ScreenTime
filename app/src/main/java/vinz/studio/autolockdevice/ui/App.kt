package vinz.studio.autolockdevice.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import vinz.studio.autolockdevice.i18n.tr
import vinz.studio.autolockdevice.ui.home.HomeScreen
import vinz.studio.autolockdevice.ui.schedule.ScheduleScreen
import vinz.studio.autolockdevice.ui.settings.SettingsScreen
import vinz.studio.autolockdevice.ui.stats.StatsScreen

private enum class Tab(val icon: ImageVector) {
    Home(Icons.Outlined.Home),
    Schedule(Icons.Outlined.DateRange),
    Stats(Icons.AutoMirrored.Outlined.List),
    Settings(Icons.Outlined.Settings);

    // A getter, not a constructor value: enum constants are built once per process, the language can change.
    val label
        get() = when (this) {
            Home -> tr("Beranda", "Home")
            Schedule -> tr("Jadwal", "Schedule")
            Stats -> tr("Statistik", "Statistics")
            Settings -> tr("Pengaturan", "Settings")
        }
}

/** [resumeTick] changes on every onResume so permission status is re-read after returning from Settings. */
@Composable
internal fun App(resumeTick: Int, themeMode: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    Scaffold(
        bottomBar = { AppNavigation(selected = tab, onSelect = { tab = it }) },
    ) { pad ->
        Box(
            Modifier.padding(pad).consumeWindowInsets(pad).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (tab) {
                Tab.Home -> HomeScreen(resumeTick, onSetup = { tab = Tab.Settings })
                Tab.Schedule -> ScheduleScreen(resumeTick)
                Tab.Stats -> StatsScreen(resumeTick)
                Tab.Settings -> SettingsScreen(resumeTick, themeMode, onThemeChange)
            }
        }
    }
}

@Preview(name = "Mode coba", widthDp = 393, heightDp = 852)
@Composable
private fun AppPreview() {
    var mode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    PreviewSurface(mode, contentModifier = Modifier) {
        App(resumeTick = 0, themeMode = mode, onThemeChange = { mode = it })
    }
}

@Composable
private fun AppNavigation(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Midnight),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f))
        BoxWithConstraints(
            Modifier.windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ).widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val tabs = Tab.entries.map { it to it.label }
            val labelStyle = MaterialTheme.typography.labelMedium
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val labelWidth = (maxWidth - 12.dp) / 4 - 4.dp
            val columns = if (tabs.any { (_, label) ->
                val width = measurer.measure(AnnotatedString(label), style = labelStyle).size.width
                with(density) { width.toDp() } > labelWidth
            }) 2 else 4

            FlowRow(
                Modifier.fillMaxWidth().selectableGroup(),
                maxItemsInEachRow = columns,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEach { (tab, label) ->
                    AppNavigationItem(
                        label = label,
                        icon = tab.icon,
                        active = selected == tab,
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppNavigationItem(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.medium
    val tint = if (active) Color.White else Steel
    Column(
        modifier.heightIn(min = 56.dp).clip(shape)
            .background(if (active) Cobalt else Color.Transparent)
            .border(2.dp, if (focused) Color.White else Color.Transparent, shape)
            .selectable(
                selected = active,
                role = Role.Tab,
                interactionSource = interactions,
                indication = ripple(color = Color.White),
                onClick = onClick,
            ).padding(horizontal = 2.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = tint)
        Text(label, color = tint, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}
