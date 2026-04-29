package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.remote.BackupApiService
import com.davideccia.myvehicles.data.remote.PingResponse
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class BackupRepository {
    suspend fun ping(baseUrl: String): Result<PingResponse> = runCatching {
        val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BackupApiService::class.java)
            .ping()
    }
}
