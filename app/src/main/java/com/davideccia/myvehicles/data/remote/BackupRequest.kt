package com.davideccia.myvehicles.data.remote

data class TableBackupRequest(
    val version: String,
    val data: List<Any>
)

data class BackupResponse(
    val upsertedCount: Int,
    val deletedCount: Int = 0
)

data class RestoreTableResponse<T>(
    val data: List<T>
)