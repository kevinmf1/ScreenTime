package vinz.studio.autolockdevice.device

import org.junit.Assert.assertEquals
import org.junit.Test

class BrandTest {
    @Test
    fun mapsManufacturers() {
        assertEquals(Brand.XIAOMI, Brand.of("Xiaomi"))
        assertEquals(Brand.XIAOMI, Brand.of("POCO"))
        assertEquals(Brand.SAMSUNG, Brand.of("samsung"))
        assertEquals(Brand.OPPO, Brand.of("realme"))
        assertEquals(Brand.OPPO, Brand.of("OnePlus"))
        assertEquals(Brand.VIVO, Brand.of("vivo"))
        assertEquals(Brand.HUAWEI, Brand.of("HONOR"))
        assertEquals(null, Brand.of("Google"))
        Brand.entries.forEach { assert(vendorSteps(it).isNotEmpty()) }
        assert(vendorSteps(null).isEmpty())
    }
}
