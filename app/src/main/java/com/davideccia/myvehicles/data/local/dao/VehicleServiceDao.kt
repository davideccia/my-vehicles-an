package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.VehicleService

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
}
