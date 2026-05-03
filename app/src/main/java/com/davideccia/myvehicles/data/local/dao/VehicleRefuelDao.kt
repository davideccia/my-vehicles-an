package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleRefuel
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleRefuelDao {
    @Query("SELECT * FROM vehicle_refuels WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId) ORDER BY date DESC")
    fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleRefuel>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(refuel: VehicleRefuel)

    @Update
    suspend fun update(refuel: VehicleRefuel)

    @Delete
    suspend fun delete(refuel: VehicleRefuel)

    @Query("SELECT COUNT(*) FROM vehicle_refuels WHERE vehicle_id = :vehicleId")
    suspend fun countByVehicleId(vehicleId: String): Int

    @Query("SELECT vehicle_id AS vehicleId, MAX(odometer) AS maxOdometer FROM vehicle_refuels WHERE odometer IS NOT NULL GROUP BY vehicle_id")
    fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>>

    @Query("SELECT MAX(odometer) FROM vehicle_refuels WHERE vehicle_id = :vehicleId AND odometer IS NOT NULL")
    suspend fun getMaxOdometerForVehicle(vehicleId: String): Long?

    @Query("SELECT * FROM vehicle_refuels")
    suspend fun backupData(): List<VehicleRefuel>

    @Query("DELETE FROM vehicle_refuels")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VehicleRefuel>)
}
