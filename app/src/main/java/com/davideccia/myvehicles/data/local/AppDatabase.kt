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
import com.davideccia.myvehicles.data.Attachment
import com.davideccia.myvehicles.data.local.dao.AttachmentDao
import com.davideccia.myvehicles.data.local.dao.VehicleDao
import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceReminderDao
import com.davideccia.myvehicles.data.local.dao.VehicleServiceTypeDao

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
                `tank_status` INTEGER,
                `place` TEXT,
                `odometer` INTEGER,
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
                `odometer` INTEGER,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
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

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `attachments` (
                `id` TEXT NOT NULL,
                `owner_type` TEXT NOT NULL,
                `owner_id` TEXT NOT NULL,
                `collection` TEXT NOT NULL,
                `file_name` TEXT NOT NULL,
                `mime_type` TEXT NOT NULL,
                `size_bytes` INTEGER NOT NULL,
                `local_path` TEXT NOT NULL,
                `created_at` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_attachments_owner` ON `attachments`(`owner_type`, `owner_id`, `collection`)")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // vehicle_refuels.date moves from epoch-day to epoch-millis (LocalDate -> LocalDateTime).
        // Existing rows carry no time of day, so noon is assumed (43_200_000 ms).
        db.execSQL("UPDATE `vehicle_refuels` SET `date` = `date` * 86400000 + 43200000")
    }
}

const val DB_SCHEMA_VERSION = 7

@Database(entities = [Vehicle::class, VehicleRefuel::class, VehicleServiceType::class, VehicleService::class, VehicleServiceReminder::class, Attachment::class], version = DB_SCHEMA_VERSION, exportSchema = false)
@TypeConverters(VehicleTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun vehicleRefuelDao(): VehicleRefuelDao
    abstract fun vehicleServiceTypeDao(): VehicleServiceTypeDao
    abstract fun vehicleServiceDao(): VehicleServiceDao
    abstract fun vehicleServiceReminderDao(): VehicleServiceReminderDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "myvehicles.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { instance = it }
            }
    }
}
