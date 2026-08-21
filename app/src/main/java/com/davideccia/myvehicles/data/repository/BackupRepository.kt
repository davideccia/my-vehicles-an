package com.davideccia.myvehicles.data.repository

import android.content.Context
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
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
import com.davideccia.myvehicles.data.remote.TableBackupRequest
import com.davideccia.myvehicles.util.runCatchingCancellable
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonNull
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import androidx.room.withTransaction
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.LocalDateTime

class BackupRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val vehicleDao: VehicleDao,
    private val vehicleRefuelDao: VehicleRefuelDao,
    private val vehicleServiceDao: VehicleServiceDao,
    private val vehicleServiceTypeDao: VehicleServiceTypeDao,
    private val vehicleServiceReminderDao: VehicleServiceReminderDao,
    private val attachmentDao: AttachmentDao
) {
    suspend fun ping(baseUrl: String, apiKey: String): Result<PingResponse> = runCatchingCancellable {
        ensureSuccess(buildService(baseUrl, apiKey).ping(DB_SCHEMA_VERSION.toString()))
    }

    suspend fun dashboardStats(baseUrl: String, apiKey: String): Result<DashboardStatsResponse> = runCatchingCancellable {
        ensureSuccess(buildService(baseUrl, apiKey).dashboardStats(DB_SCHEMA_VERSION.toString()))
    }

    suspend fun backup(baseUrl: String, apiKey: String): Result<BackupResponse> = runCatchingCancellable {
        val service = buildService(baseUrl, apiKey)
        val version = DB_SCHEMA_VERSION.toString()
        val tables: List<Pair<String, suspend () -> List<Any>>> = listOf(
            "backup/vehicles"                  to { vehicleDao.backupData() },
            "backup/vehicle_refuels"           to { vehicleRefuelDao.backupData() },
            "backup/vehicle_services"          to { vehicleServiceDao.backupData() },
            "backup/vehicle_service_types"     to { vehicleServiceTypeDao.backupData() },
            "backup/vehicle_service_reminders" to { vehicleServiceReminderDao.backupData() },
        )
        val total = tables.sumOf { (path, load) -> postTable(service, path, version, load()) }
        BackupResponse(upsertedCount = total)
    }

    suspend fun restore(baseUrl: String, apiKey: String): Result<Int> = runCatchingCancellable {
        val service = buildService(baseUrl, apiKey)
        val version = DB_SCHEMA_VERSION.toString()
        val gson = buildGson()

        val vehicles  = getTable<Vehicle>(service, "backup/vehicles", version, gson)
        val refuels   = getTable<VehicleRefuel>(service, "backup/vehicle_refuels", version, gson)
        val services  = getTable<VehicleService>(service, "backup/vehicle_services", version, gson)
        val types     = getTable<VehicleServiceType>(service, "backup/vehicle_service_types", version, gson)
        val reminders = getTable<VehicleServiceReminder>(service, "backup/vehicle_service_reminders", version, gson)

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

    private suspend fun postTable(
        service: BackupApiService,
        path: String,
        version: String,
        data: List<Any>
    ): Int = ensureSuccess(service.backupTable(path, TableBackupRequest(version, data))).upsertedCount

    private suspend inline fun <reified T> getTable(
        service: BackupApiService,
        path: String,
        version: String,
        gson: Gson
    ): List<T> {
        val body = ensureSuccess(service.restoreTable(path, version))
        val type = TypeToken.getParameterized(List::class.java, T::class.java).type
        return gson.fromJson(gson.toJson(body.data), type) ?: emptyList()
    }

    private fun <T> ensureSuccess(response: Response<T>): T {
        if (!response.isSuccessful) {
            if (response.code() == 409) throw Exception(context.getString(R.string.error_backup_version_mismatch))
            throw Exception(context.getString(R.string.error_backup_server, response.code().toString()))
        }
        return response.body() ?: throw Exception(context.getString(R.string.error_backup_empty_response))
    }

    private fun buildGson(): Gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, JsonSerializer<LocalDate> { src, _, _ ->
            if (src == null) JsonNull.INSTANCE else JsonPrimitive(src.toString())
        })
        .registerTypeAdapter(LocalDate::class.java, JsonDeserializer<LocalDate> { json, _, _ ->
            if (json.isJsonNull) null else LocalDate.parse(json.asString)
        })
        .registerTypeAdapter(LocalDateTime::class.java, JsonSerializer<LocalDateTime> { src, _, _ ->
            if (src == null) JsonNull.INSTANCE else JsonPrimitive(src.toString())
        })
        .registerTypeAdapter(LocalDateTime::class.java, JsonDeserializer<LocalDateTime> { json, _, _ ->
            if (json.isJsonNull) null else LocalDateTime.parse(json.asString)
        })
        .create()

    private fun buildService(baseUrl: String, apiKey: String): BackupApiService {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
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
            .addConverterFactory(GsonConverterFactory.create(buildGson()))
            .build()
            .create(BackupApiService::class.java)
    }
}
