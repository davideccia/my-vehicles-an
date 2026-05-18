package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.local.dao.AttachmentDao
import com.davideccia.myvehicles.data.local.dao.VehicleDao
import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceReminderDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceTypeDao
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.local.DB_SCHEMA_VERSION
import com.davideccia.myvehicles.data.remote.BackupApiService
import com.davideccia.myvehicles.data.remote.BackupResponse
import com.davideccia.myvehicles.data.remote.DashboardStatsResponse
import com.davideccia.myvehicles.data.remote.PingResponse
import com.davideccia.myvehicles.data.remote.RestoreTableResponse
import com.davideccia.myvehicles.data.remote.TableBackupRequest
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonNull
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import androidx.room.withTransaction
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate

class BackupRepository(
    private val db: AppDatabase,
    private val vehicleDao: VehicleDao,
    private val vehicleRefuelDao: VehicleRefuelDao,
    private val vehicleServiceDao: VehicleServiceDao,
    private val vehicleServiceTypeDao: VehicleServiceTypeDao,
    private val vehicleServiceReminderDao: VehicleServiceReminderDao,
    private val attachmentDao: AttachmentDao
) {
    suspend fun ping(baseUrl: String, apiKey: String): Result<PingResponse> = runCatching {
        buildService(baseUrl, apiKey).ping()
    }

    suspend fun dashboardStats(baseUrl: String, apiKey: String): Result<DashboardStatsResponse> = runCatching {
        buildService(baseUrl, apiKey).dashboardStats()
    }

    suspend fun backup(baseUrl: String, apiKey: String): Result<BackupResponse> = runCatching {
        val service = buildService(baseUrl, apiKey)
        val version = DB_SCHEMA_VERSION.toString()
        var totalUpserted = 0

        totalUpserted += postTable(service.backupVehicles(TableBackupRequest(version, vehicleDao.backupData())))
        totalUpserted += postTable(service.backupVehicleRefuels(TableBackupRequest(version, vehicleRefuelDao.backupData())))
        totalUpserted += postTable(service.backupVehicleServices(TableBackupRequest(version, vehicleServiceDao.backupData())))
        totalUpserted += postTable(service.backupVehicleServiceTypes(TableBackupRequest(version, vehicleServiceTypeDao.backupData())))
        totalUpserted += postTable(service.backupVehicleServiceReminders(TableBackupRequest(version, vehicleServiceReminderDao.backupData())))

        BackupResponse(upsertedCount = totalUpserted)
    }

    suspend fun restore(baseUrl: String, apiKey: String): Result<Int> = runCatching {
        val service = buildService(baseUrl, apiKey)
        val version = DB_SCHEMA_VERSION.toString()

        val vehicles  = getTable(service.restoreVehicles(version))
        val refuels   = getTable(service.restoreVehicleRefuels(version))
        val services  = getTable(service.restoreVehicleServices(version))
        val types     = getTable(service.restoreVehicleServiceTypes(version))
        val reminders = getTable(service.restoreVehicleServiceReminders(version))

        db.withTransaction {
            vehicleServiceReminderDao.deleteAll()
            attachmentDao.deleteByType(AttachmentOwnerType.VEHICLE_SERVICE.name)
            vehicleServiceDao.deleteAll()
            vehicleRefuelDao.deleteAll()
            attachmentDao.deleteByType(AttachmentOwnerType.VEHICLE.name)
            vehicleDao.deleteAll()
            vehicleServiceTypeDao.deleteAll()

            vehicleServiceTypeDao.insertAll(types)
            vehicleDao.insertAll(vehicles)
            vehicleRefuelDao.insertAll(refuels)
            vehicleServiceDao.insertAll(services)
            vehicleServiceReminderDao.insertAll(reminders)
        }

        vehicles.size + refuels.size + services.size + types.size + reminders.size
    }

    private fun postTable(response: Response<BackupResponse>): Int {
        if (!response.isSuccessful) {
            if (response.code() == 409) throw Exception("Versione payload non compatibile con il server")
            throw Exception("Errore server: ${response.code()}")
        }
        return response.body()?.upsertedCount ?: 0
    }

    private fun <T> getTable(response: Response<RestoreTableResponse<T>>): List<T> {
        if (!response.isSuccessful) {
            if (response.code() == 409) throw Exception("Versione payload non compatibile con il server")
            throw Exception("Errore server: ${response.code()}")
        }
        return response.body()?.data ?: emptyList()
    }

    private fun buildService(baseUrl: String, apiKey: String): BackupApiService {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val gson = GsonBuilder()
            .registerTypeAdapter(LocalDate::class.java, JsonSerializer<LocalDate> { src, _, _ ->
                if (src == null) JsonNull.INSTANCE else JsonPrimitive(src.toString())
            })
            .registerTypeAdapter(LocalDate::class.java, JsonDeserializer<LocalDate> { json, _, _ ->
                if (json.isJsonNull) null else LocalDate.parse(json.asString)
            })
            .create()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .addHeader("x-api-key", apiKey)
                        .build()
                )
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(BackupApiService::class.java)
    }
}
