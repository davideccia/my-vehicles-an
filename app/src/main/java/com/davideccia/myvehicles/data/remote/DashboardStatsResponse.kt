package com.davideccia.myvehicles.data.remote

data class DashboardStatsResponse(val data: DashboardStatsData)

data class DashboardStatsData(
    val vehicles: Int,
    val refuels: Int,
    val services: Int,
    val serviceTypes: Int,
    val serviceReminders: Int,
)
