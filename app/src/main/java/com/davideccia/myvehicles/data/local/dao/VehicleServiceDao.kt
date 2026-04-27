package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.ServiceTypeLastOdometer
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleService
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleServiceDao {
    @Query("SELECT * FROM vehicle_services ORDER BY date DESC")
    fun getAllPaged(): PagingSource<Int, VehicleService>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(service: VehicleService)

    @Update
    suspend fun update(service: VehicleService)

    @Delete
    suspend fun delete(service: VehicleService)

    @Query("SELECT vehicle_id AS vehicleId, MAX(odometer) AS maxOdometer FROM vehicle_services WHERE odometer IS NOT NULL GROUP BY vehicle_id")
    fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>>

    @Query("SELECT vehicle_id AS vehicleId, vehicle_service_type_id AS vehicleServiceTypeId, MAX(odometer) AS lastOdometer FROM vehicle_services WHERE odometer IS NOT NULL GROUP BY vehicle_id, vehicle_service_type_id")
    fun getLastOdometerByVehicleAndType(): Flow<List<ServiceTypeLastOdometer>>
}
