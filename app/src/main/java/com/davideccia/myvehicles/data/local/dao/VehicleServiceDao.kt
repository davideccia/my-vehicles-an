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

    @Query("SELECT * FROM vehicle_services")
    suspend fun backupData(): List<VehicleService>

    @Query("DELETE FROM vehicle_services")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VehicleService>)
}
