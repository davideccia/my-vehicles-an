package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.reports.MostExpensiveServiceRow
import com.davideccia.myvehicles.data.reports.ServiceTypeSpendRow
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleServiceDao {
    @Query("SELECT * FROM vehicle_services WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId) ORDER BY date DESC")
    fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleService>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(service: VehicleService)

    @Update
    suspend fun update(service: VehicleService)

    @Delete
    suspend fun delete(service: VehicleService)

    @Query("SELECT COUNT(*) FROM vehicle_services WHERE vehicle_id = :vehicleId")
    suspend fun countByVehicleId(vehicleId: String): Int

    @Query("SELECT vehicle_id AS vehicleId, MAX(odometer) AS maxOdometer FROM vehicle_services WHERE odometer IS NOT NULL GROUP BY vehicle_id")
    fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>>

    @Query("""
        SELECT vs.vehicle_id AS vehicleId,
               vs.vehicle_service_type_id AS vehicleServiceTypeId,
               COALESCE(vs.odometer, 0) AS lastOdometer,
               vs.date AS lastDate,
               vs.amount AS lastAmount
        FROM vehicle_services vs
        WHERE vs.date = (
            SELECT MAX(s2.date)
            FROM vehicle_services s2
            WHERE s2.vehicle_id = vs.vehicle_id
              AND s2.vehicle_service_type_id = vs.vehicle_service_type_id
        )
        GROUP BY vs.vehicle_id, vs.vehicle_service_type_id
    """)
    fun getLastServiceByVehicleAndType(): Flow<List<ServiceTypeLastService>>

    @Query("SELECT MAX(odometer) FROM vehicle_services WHERE vehicle_id = :vehicleId AND odometer IS NOT NULL")
    suspend fun getMaxOdometerForVehicle(vehicleId: String): Long?

    // Reports queries — read-only, returns snapshots (not Flow)

    @Query("""
        SELECT vehicle_service_type_id AS vehicleServiceTypeId, SUM(amount) AS total
        FROM vehicle_services
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
          AND (:fromEpochDay IS NULL OR date >= :fromEpochDay)
          AND (:toEpochDay   IS NULL OR date <= :toEpochDay)
        GROUP BY vehicle_service_type_id
        ORDER BY total DESC
    """)
    suspend fun getSpendByServiceType(
        vehicleId: String?,
        fromEpochDay: Long?,
        toEpochDay: Long?,
    ): List<ServiceTypeSpendRow>

    @Query("""
        SELECT vehicle_id AS vehicleId, SUM(amount) AS total
        FROM vehicle_services
        WHERE (:fromEpochDay IS NULL OR date >= :fromEpochDay)
          AND (:toEpochDay   IS NULL OR date <= :toEpochDay)
        GROUP BY vehicle_id
        ORDER BY total DESC
    """)
    suspend fun getTotalSpendByVehicle(
        fromEpochDay: Long?,
        toEpochDay: Long?,
    ): List<VehicleServiceSpendRow>

    @Query("""
        SELECT vehicle_id AS vehicleId, vehicle_service_type_id AS vehicleServiceTypeId, date, place, amount
        FROM vehicle_services
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
        ORDER BY amount DESC
        LIMIT 1
    """)
    suspend fun getMostExpensiveService(vehicleId: String?): MostExpensiveServiceRow?

    @Query("""
        SELECT vs.vehicle_id AS vehicleId,
               vs.vehicle_service_type_id AS vehicleServiceTypeId,
               COALESCE(vs.odometer, 0) AS lastOdometer,
               vs.date AS lastDate,
               vs.amount AS lastAmount
        FROM vehicle_services vs
        WHERE vs.date = (
            SELECT MAX(s2.date)
            FROM vehicle_services s2
            WHERE s2.vehicle_id = vs.vehicle_id
              AND s2.vehicle_service_type_id = vs.vehicle_service_type_id
        )
        GROUP BY vs.vehicle_id, vs.vehicle_service_type_id
    """)
    suspend fun getLastServiceByVehicleAndTypeSnapshot(): List<ServiceTypeLastService>

    @Query("SELECT * FROM vehicle_services")
    suspend fun backupData(): List<VehicleService>

    @Query("DELETE FROM vehicle_services")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VehicleService>)
}
