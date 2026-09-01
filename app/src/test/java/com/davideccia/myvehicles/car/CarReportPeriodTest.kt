package com.davideccia.myvehicles.car

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class CarReportPeriodTest {

    private val today = LocalDate.of(2026, 1, 15)

    @Test
    fun `this month maps to the current year and month`() {
        val filters = CarReportPeriod.THIS_MONTH.toFilters(vehicleId = "v1", today = today)

        assertEquals("v1", filters.vehicleId)
        assertEquals(2026, filters.year)
        assertEquals(1, filters.month)
    }

    @Test
    fun `this year maps to the current year with no month restriction`() {
        val filters = CarReportPeriod.THIS_YEAR.toFilters(vehicleId = null, today = today)

        assertEquals(null, filters.vehicleId)
        assertEquals(2026, filters.year)
        assertEquals(null, filters.month)
    }

    @Test
    fun `all time has no date restriction`() {
        val filters = CarReportPeriod.ALL_TIME.toFilters(vehicleId = "v2", today = today)

        assertEquals("v2", filters.vehicleId)
        assertEquals(null, filters.year)
        assertEquals(null, filters.month)
    }

    @Test
    fun `default period is this month`() {
        assertEquals(CarReportPeriod.THIS_MONTH, CarReportPeriod.DEFAULT)
    }
}
