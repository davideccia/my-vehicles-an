package com.davideccia.myvehicles.data

enum class AttachmentOwnerType(val collections: List<AttachmentCollection>) {
    VEHICLE(Vehicle.attachmentCollections),
    VEHICLE_SERVICE(VehicleService.attachmentCollections)
}
