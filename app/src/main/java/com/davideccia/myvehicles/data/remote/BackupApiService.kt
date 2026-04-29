package com.davideccia.myvehicles.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface BackupApiService {
    @GET("ping")
    suspend fun ping(): PingResponse

    @POST("backup/vehicles")
    suspend fun backupVehicles(@Body request: TableBackupRequest): Response<BackupResponse>

    @POST("backup/vehicle_refuels")
    suspend fun backupVehicleRefuels(@Body request: TableBackupRequest): Response<BackupResponse>

    @POST("backup/vehicle_services")
    suspend fun backupVehicleServices(@Body request: TableBackupRequest): Response<BackupResponse>

    @POST("backup/vehicle_service_types")
    suspend fun backupVehicleServiceTypes(@Body request: TableBackupRequest): Response<BackupResponse>

    @POST("backup/vehicle_service_reminders")
    suspend fun backupVehicleServiceReminders(@Body request: TableBackupRequest): Response<BackupResponse>
}