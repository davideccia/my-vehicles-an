package com.davideccia.myvehicles.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.dao.VehicleDao
import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceReminderDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceTypeDao

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `vehicle_refuels_new` (
                `id` TEXT NOT NULL,
                `vehicle_id` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `unit_price` REAL NOT NULL,
                `liters` REAL NOT NULL,
                `total_price` REAL NOT NULL,
                `tank_status` INTEGER,
                `place` TEXT,
                `odometer` INTEGER,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO `vehicle_refuels_new`
                (`id`, `vehicle_id`, `date`, `unit_price`, `liters`, `total_price`,
                 `tank_status`, `place`, `odometer`)
            SELECT `id`, `vehicle_id`, `date`, `unit_price`, `liters`, `total_price`,
                   `tank_status`, `place`, `odometer`
            FROM `vehicle_refuels`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `vehicle_refuels`")
        db.execSQL("ALTER TABLE `vehicle_refuels_new` RENAME TO `vehicle_refuels`")
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `fuel_unit` TEXT NOT NULL DEFAULT 'DIESEL'")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `color` TEXT NOT NULL DEFAULT '#4CAF50'")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `vehicle_service_reminders` (
                `id` TEXT NOT NULL,
                `vehicle_id` TEXT NOT NULL,
                `vehicle_service_type_id` TEXT NOT NULL,
                `every` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `vehicle_refuels` ADD COLUMN `odometer` INTEGER")
        db.execSQL("ALTER TABLE `vehicle_services` ADD COLUMN `odometer` INTEGER")
        db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `purchase_odometer` INTEGER")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `vehicle_services` (
                `id` TEXT NOT NULL,
                `vehicle_id` TEXT NOT NULL,
                `vehicle_service_type_id` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `amount` REAL NOT NULL,
                `place` TEXT,
                `notes` TEXT,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `vehicle_service_types` (
                `id` TEXT NOT NULL,
                `icon` TEXT NOT NULL,
                `label` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `vehicle_refuels` (
                `id` TEXT NOT NULL,
                `vehicle_id` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `unit_price` REAL NOT NULL,
                `liters` REAL NOT NULL,
                `total_price` REAL NOT NULL,
                `tank_status` INTEGER NOT NULL,
                `place` TEXT,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

@Database(entities = [Vehicle::class, VehicleRefuel::class, VehicleServiceType::class, VehicleService::class, VehicleServiceReminder::class], version = 9, exportSchema = false)
@TypeConverters(VehicleTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun vehicleRefuelDao(): VehicleRefuelDao
    abstract fun vehicleServiceTypeDao(): VehicleServiceTypeDao
    abstract fun vehicleServiceDao(): VehicleServiceDao
    abstract fun vehicleServiceReminderDao(): VehicleServiceReminderDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "myvehicles.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .build()
                    .also { instance = it }
            }
    }
}
