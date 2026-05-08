package com.davideccia.myvehicles.data.remote

import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface BackupApiService {
    @GET("ping")
    suspend fun ping(): PingResponse

    @GET("dashboard/stats")
    suspend fun dashboardStats(): DashboardStatsResponse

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

    @GET("backup/vehicles")
    suspend fun restoreVehicles(@Query("version") version: String): Response<RestoreTableResponse<Vehicle>>

    @GET("backup/vehicle_refuels")
    suspend fun restoreVehicleRefuels(@Query("version") version: String): Response<RestoreTableResponse<VehicleRefuel>>

    @GET("backup/vehicle_services")
    suspend fun restoreVehicleServices(@Query("version") version: String): Response<RestoreTableResponse<VehicleService>>

    @GET("backup/vehicle_service_types")
    suspend fun restoreVehicleServiceTypes(@Query("version") version: String): Response<RestoreTableResponse<VehicleServiceType>>

    @GET("backup/vehicle_service_reminders")
    suspend fun restoreVehicleServiceReminders(@Query("version") version: String): Response<RestoreTableResponse<VehicleServiceReminder>>
}