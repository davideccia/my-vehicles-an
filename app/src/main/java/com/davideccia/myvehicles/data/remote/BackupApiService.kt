package com.davideccia.myvehicles.data.remote

import retrofit2.http.GET

interface BackupApiService {
    @GET("ping")
    suspend fun ping(): PingResponse
}
