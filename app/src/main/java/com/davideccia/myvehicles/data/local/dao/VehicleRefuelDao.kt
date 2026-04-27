package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.VehicleRefuel

@Dao
interface VehicleRefuelDao {
    @Query("SELECT * FROM vehicle_refuels ORDER BY date DESC")
    fun getAllPaged(): PagingSource<Int, VehicleRefuel>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(refuel: VehicleRefuel)

    @Update
    suspend fun update(refuel: VehicleRefuel)

    @Delete
    suspend fun delete(refuel: VehicleRefuel)

    @Query("SELECT COUNT(*) FROM vehicle_refuels WHERE vehicle_id = :vehicleId")
    suspend fun countByVehicleId(vehicleId: String): Int
}
