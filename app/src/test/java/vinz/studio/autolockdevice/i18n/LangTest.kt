package vinz.studio.autolockdevice.i18n

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import vinz.studio.autolockdevice.ui.formatMinutes
import vinz.studio.autolockdevice.ui.formatUsage
import vinz.studio.autolockdevice.usage.Range

class LangTest {
    @After
    fun reset() = Lang.forceEnglish(false)

    @Test
    fun switchesTextsUnitsAndEnumLabels() {
        Lang.forceEnglish(true)
        assertEquals("Lock now", tr("Kunci sekarang", "Lock now"))
        assertEquals("1 h 30 min", formatMinutes(90))
        assertEquals("< 1 min", formatUsage(30_000))
        assertEquals("Week", Range.WEEK.label) // getter, so it follows a language change without restart

        Lang.forceEnglish(false)
        assertEquals("1 jam 30 menit", formatMinutes(90))
        assertEquals("Minggu", Range.WEEK.label)
    }
}
