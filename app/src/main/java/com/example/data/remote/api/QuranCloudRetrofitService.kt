package com.example.data.remote.api

import com.example.data.remote.model.AlQuranCloudAyahResponse
import com.example.data.remote.model.AlQuranCloudEditionsResponse
import com.example.data.remote.model.AlQuranCloudSurahResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Retrofit interface for Al-Quran Cloud API (api.alquran.cloud/v1)
 * Provides authentic, full Surah and Ayah-level Quranic text, translations,
 * and classical scholar tafsir commentary editions (e.g. ar.jalalayn, ar.muyassar, ar.qurtubi, etc.)
 */
interface QuranCloudRetrofitService {

    /**
     * Fetch a specific Ayah with a specific edition (e.g. "1:1", "ar.jalalayn")
     */
    @GET("ayah/{ayahKey}/{edition}")
    suspend fun getAyahTafsir(
        @Path("ayahKey") ayahKey: String,
        @Path("edition") edition: String
    ): Response<AlQuranCloudAyahResponse>

    /**
     * Fetch a specific Ayah across multiple editions simultaneously
     * (e.g. "quran-uthmani,ar.jalalayn,ar.muyassar,en.sahih,ur.jalandhry")
     */
    @GET("ayah/{ayahKey}/editions/{editions}")
    suspend fun getAyahMultiEditions(
        @Path("ayahKey") ayahKey: String,
        @Path("editions") editions: String
    ): Response<AlQuranCloudEditionsResponse>

    /**
     * Fetch an entire Surah with selected editions
     */
    @GET("surah/{surahNumber}/editions/{editions}")
    suspend fun getSurahEditions(
        @Path("surahNumber") surahNumber: Int,
        @Path("editions") editions: String
    ): Response<AlQuranCloudSurahResponse>
}
