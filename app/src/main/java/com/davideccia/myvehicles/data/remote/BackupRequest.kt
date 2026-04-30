package com.davideccia.myvehicles.data.remote

import com.google.gson.annotations.SerializedName

data class TableBackupRequest(
    val version: String,
    val data: List<Any>
)

data class BackupResponse(
    @SerializedName("upsertedCount") val upsertedCount: Int
)

data class RestoreTableResponse<T>(
    val data: List<T>
)