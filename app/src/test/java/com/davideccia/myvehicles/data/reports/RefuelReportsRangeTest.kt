package com.davideccia.myvehicles.data.reports

import com.davideccia.myvehicles.data.local.VehicleTypeConverters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class RefuelReportsRangeTest {

    private val converters = VehicleTypeConverters()

    private fun millisOf(dateTime: LocalDateTime): Long = converters.localDateTimeToLong(dateTime)!!

    @Test
    fun `no year means no date restriction`() {
        assertNull(toEpochMillisRange(null, null))
        assertNull(toEpochMillisRange(null, 3))
    }

    @Test
    fun `month range spans exactly that month`() {
        val (from, toExclusive) = toEpochMillisRange(2024, 1)!!
        assertEquals(millisOf(LocalDateTime.of(2024, 1, 1, 0, 0)), from)
        assertEquals(millisOf(LocalDateTime.of(2024, 2, 1, 0, 0)), toExclusive)
    }

    @Test
    fun `year range spans exactly that year`() {
        val (from, toExclusive) = toEpochMillisRange(2024, null)!!
        assertEquals(millisOf(LocalDateTime.of(2024, 1, 1, 0, 0)), from)
        assertEquals(millisOf(LocalDateTime.of(2025, 1, 1, 0, 0)), toExclusive)
    }

    /**
     * The regression this guards: with an inclusive upper bound every refuel on the last day of the
     * period would fall outside the range once `date` carries a time of day.
     */
    @Test
    fun `last instant of the period is still inside the range`() {
        val (from, toExclusive) = toEpochMillisRange(2024, 1)!!
        val lastDayLate = millisOf(LocalDateTime.of(2024, 1, 31, 23, 59))
        assertTrue(lastDayLate >= from)
        assertTrue(lastDayLate < toExclusive)
    }

    @Test
    fun `first instant of the next period is outside the range`() {
        val (_, toExclusive) = toEpochMillisRange(2024, 1)!!
        assertTrue(millisOf(LocalDateTime.of(2024, 2, 1, 0, 0)) >= toExclusive)
    }

    @Test
    fun `filters extension delegates to year and month`() {
        assertEquals(
            toEpochMillisRange(2024, 5),
            ReportFilters(vehicleId = "v1", year = 2024, month = 5).toEpochMillisRange()
        )
    }

    /** Round-trip through the Room converter, including the noon assumed by MIGRATION_6_7. */
    @Test
    fun `converter round trips a datetime`() {
        val noon = LocalDateTime.of(2024, 1, 15, 12, 0)
        assertEquals(1705320000000L, millisOf(noon))
        assertEquals(noon, converters.longToLocalDateTime(1705320000000L))
    }

    /** The value MIGRATION_6_7 must produce for an existing epoch-day row. */
    @Test
    fun `migration arithmetic maps an epoch day to that day at noon`() {
        val epochDay = LocalDateTime.of(2024, 1, 15, 0, 0).toLocalDate().toEpochDay()
        val migrated = epochDay * 86400000 + 43200000
        assertEquals(LocalDateTime.of(2024, 1, 15, 12, 0), converters.longToLocalDateTime(migrated))
    }
}
