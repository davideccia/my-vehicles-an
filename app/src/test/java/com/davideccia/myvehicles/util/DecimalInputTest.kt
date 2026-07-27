package com.davideccia.myvehicles.util

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class DecimalInputTest {

    private val original: Locale = Locale.getDefault()

    @After
    fun restoreLocale() {
        Locale.setDefault(original)
    }

    /**
     * Regression: with an it-IT default locale `"%.2f".format(x)` emitted "12,34", which
     * `toDoubleOrNull()` then rejected — the auto-computed total silently became invalid.
     */
    @Test
    fun `formatted value round-trips under a comma-decimal locale`() {
        Locale.setDefault(Locale.ITALY)
        val formatted = formatDecimal(1.234 * 10, 2)
        assertEquals("12.34", formatted)
        assertEquals(12.34, formatted.parseDecimal()!!, 1e-9)
    }

    @Test
    fun `parseDecimal accepts both separators and rejects junk`() {
        assertEquals(12.34, "12,34".parseDecimal()!!, 1e-9)
        assertEquals(12.34, "12.34".parseDecimal()!!, 1e-9)
        assertEquals(12.34, " 12.34 ".parseDecimal()!!, 1e-9)
        assertNull("".parseDecimal())
        assertNull("abc".parseDecimal())
    }
}
