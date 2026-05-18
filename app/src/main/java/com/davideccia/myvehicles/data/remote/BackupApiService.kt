package com.davideccia.myvehicles.data.remote

import com.google.gson.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

interface BackupApiService {
    @GET("ping")
    suspend fun ping(@Query("version") version: String): Response<PingResponse>

    @GET("dashboard/stats")
    suspend fun dashboardStats(@Query("version") version: String): Response<DashboardStatsResponse>

    @POST
    suspend fun backupTable(
        @Url path: String,
        @Body request: TableBackupRequest
    ): Response<BackupResponse>

    @GET
    suspend fun restoreTable(
        @Url path: String,
        @Query("version") version: String
    ): Response<RestoreTableResponse<JsonElement>>
}