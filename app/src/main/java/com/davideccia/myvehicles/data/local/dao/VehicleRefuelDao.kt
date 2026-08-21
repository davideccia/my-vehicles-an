package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.davideccia.myvehicles.data.VehicleCount
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.reports.AveragePriceByFuelUnitRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.RefuelDateRow
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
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

    @Query("SELECT vehicle_id AS vehicleId, COUNT(*) AS count FROM vehicle_refuels GROUP BY vehicle_id")
    fun getCountByVehicle(): Flow<List<VehicleCount>>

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

    // Reports queries — read-only, returns snapshots (not Flow)

    @Query("""
        SELECT * FROM vehicle_refuels
        WHERE odometer IS NOT NULL
          AND (:vehicleId IS NULL OR vehicle_id = :vehicleId)
        ORDER BY vehicle_id ASC, date ASC
    """)
    suspend fun getRefuelsWithOdometer(vehicleId: String?): List<VehicleRefuel>

    @Query("""
        SELECT v.fuel_unit AS fuelUnit,
               CAST(SUM(r.total_price) AS REAL) * 1.0 / NULLIF(CAST(SUM(r.liters) AS REAL), 0) AS avgPrice
        FROM vehicle_refuels r
        INNER JOIN vehicles v ON v.id = r.vehicle_id
        WHERE (:vehicleId IS NULL OR r.vehicle_id = :vehicleId)
          AND (:fromMillis IS NULL OR r.date >= :fromMillis)
          AND (:toMillisExclusive IS NULL OR r.date < :toMillisExclusive)
        GROUP BY v.fuel_unit
        HAVING SUM(r.liters) > 0
    """)
    suspend fun getAveragePriceByFuelUnit(vehicleId: String?, fromMillis: Long?, toMillisExclusive: Long?): List<AveragePriceByFuelUnitRow>

    @Query("""
        SELECT vehicle_id AS vehicleId, SUM(total_price) AS total
        FROM vehicle_refuels
        WHERE (:fromMillis IS NULL OR date >= :fromMillis)
          AND (:toMillisExclusive IS NULL OR date < :toMillisExclusive)
        GROUP BY vehicle_id
    """)
    suspend fun getTotalSpendByVehicle(fromMillis: Long?, toMillisExclusive: Long?): List<VehicleSpendRow>

    @Query("""
        SELECT vehicle_id AS vehicleId, date, place, unit_price AS unitPrice
        FROM vehicle_refuels
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
          AND (:fromMillis IS NULL OR date >= :fromMillis)
          AND (:toMillisExclusive IS NULL OR date < :toMillisExclusive)
        ORDER BY unit_price DESC
        LIMIT 1
    """)
    suspend fun getMostExpensiveRefuel(vehicleId: String?, fromMillis: Long?, toMillisExclusive: Long?): MostExpensiveRefuelRow?

    @Query("""
        SELECT vehicle_id AS vehicleId, date
        FROM vehicle_refuels
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
        ORDER BY vehicle_id ASC, date ASC
    """)
    suspend fun getRefuelDates(vehicleId: String?): List<RefuelDateRow>
}
