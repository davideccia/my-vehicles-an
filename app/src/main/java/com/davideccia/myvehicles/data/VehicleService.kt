package com.davideccia.myvehicles.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.davideccia.myvehicles.R
import java.time.LocalDate

@Entity(tableName = "vehicle_services")
data class VehicleService(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "vehicle_service_type_id") val vehicleServiceTypeId: String,
    val date: LocalDate,
    val amount: Double,
    val place: String? = null,
    val notes: String? = null,
    val odometer: Long? = null
) {
    companion object {
        val attachmentCollections = listOf(
            AttachmentCollection(
                label = R.string.attachment_collection_vehicle_services_receipt,
                key = "vehicle_services:receipt",
                singleFile = true
            ),
            AttachmentCollection(
                label = R.string.attachment_collection_vehicle_services_attachments,
                key = "vehicle_services:attachments",
                singleFile = false
            )
        )
    }
}
