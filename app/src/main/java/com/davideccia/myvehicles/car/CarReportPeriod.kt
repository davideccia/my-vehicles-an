package com.davideccia.myvehicles.car

import androidx.annotation.StringRes
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.reports.ReportFilters
import java.time.LocalDate

/**
 * The three time buckets shown as clickable clusters on Android Auto. All three are
 * expressible with the phone's existing `year`/`month` filter pair, so no change to
 * [ReportFilters] or the report queries is needed.
 */
enum class CarReportPeriod(@StringRes val labelRes: Int) {
    THIS_MONTH(R.string.car_period_this_month),
    THIS_YEAR(R.string.car_period_this_year),
    ALL_TIME(R.string.car_period_all_time);

    fun toFilters(vehicleId: String?, today: LocalDate = LocalDate.now()): ReportFilters = when (this) {
        THIS_MONTH -> ReportFilters(vehicleId, today.year, today.monthValue)
        THIS_YEAR -> ReportFilters(vehicleId, today.year, null)
        ALL_TIME -> ReportFilters(vehicleId, null, null)
    }

    companion object {
        val DEFAULT = THIS_MONTH
    }
}
