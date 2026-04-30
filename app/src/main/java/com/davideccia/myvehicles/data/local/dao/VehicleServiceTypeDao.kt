package com.davideccia.myvehicles.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.VehicleServiceType
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleServiceTypeDao {
    @Query("SELECT * FROM vehicle_service_types ORDER BY label ASC")
    fun getAll(): Flow<List<VehicleServiceType>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(type: VehicleServiceType)

    @Update
    suspend fun update(type: VehicleServiceType)

    @Delete
    suspend fun delete(type: VehicleServiceType)

    @Query("SELECT * FROM vehicle_service_types")
    suspend fun backupData(): List<VehicleServiceType>

    @Query("DELETE FROM vehicle_service_types")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VehicleServiceType>)
}
