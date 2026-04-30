package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.VehicleServiceReminder

@Dao
interface VehicleServiceReminderDao {
    @Query("SELECT * FROM vehicle_service_reminders WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)")
    fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleServiceReminder>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reminder: VehicleServiceReminder)

    @Update
    suspend fun update(reminder: VehicleServiceReminder)

    @Delete
    suspend fun delete(reminder: VehicleServiceReminder)

    @Query("SELECT COUNT(*) FROM vehicle_service_reminders WHERE vehicle_id = :vehicleId")
    suspend fun countByVehicleId(vehicleId: String): Int

    @Query("SELECT * FROM vehicle_service_reminders")
    suspend fun backupData(): List<VehicleServiceReminder>

    @Query("DELETE FROM vehicle_service_reminders")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VehicleServiceReminder>)
}
