package uk.co.zac_h.spacex.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DarkThemeConfigTest {

    @Test
    fun `reads every stored value back`() {
        DarkThemeConfig.entries.forEach { assertEquals(it, DarkThemeConfig.fromValue(it.value)) }
    }

    @Test
    fun `follows the system when nothing or something unknown is stored`() {
        assertEquals(DarkThemeConfig.FOLLOW_SYSTEM, DarkThemeConfig.fromValue(null))
        assertEquals(DarkThemeConfig.FOLLOW_SYSTEM, DarkThemeConfig.fromValue(7))
    }
}
