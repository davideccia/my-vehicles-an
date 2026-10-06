package com.davideccia.myvehicles.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun `formatDate zero-pads day and month`() {
        assertEquals("07/04/2026", LocalDate.of(2026, 4, 7).formatDate())
    }

    @Test
    fun `currency symbol is euro`() {
        assertEquals("€", CURRENCY_SYMBOL)
    }
}
