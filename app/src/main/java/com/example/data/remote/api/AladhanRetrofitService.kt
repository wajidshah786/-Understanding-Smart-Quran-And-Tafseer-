package com.example.data.remote.api

import com.example.data.remote.model.AladhanAsmaResponse
import com.example.data.remote.model.AladhanPrayerTimesResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for Aladhan API (api.aladhan.com/v1)
 * Provides prayer timings, Islamic calendar dates, and Asma Al-Husna data
 */
interface AladhanRetrofitService {

    @GET("timingsByCity")
    suspend fun getPrayerTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int = 1
    ): Response<AladhanPrayerTimesResponse>

    @GET("asmaAlHusna")
    suspend fun getAsmaAlHusna(): Response<AladhanAsmaResponse>
}
