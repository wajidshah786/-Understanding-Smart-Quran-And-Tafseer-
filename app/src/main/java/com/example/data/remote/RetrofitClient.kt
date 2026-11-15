package com.example.data.remote

import com.example.data.remote.api.AladhanRetrofitService
import com.example.data.remote.api.QuranCloudRetrofitService
import com.example.data.remote.api.QuranComRetrofitService
import com.example.data.remote.api.TafsirApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit client network provider for Quran Cloud, Aladhan, Quran.com, and Global Tafsir CDN APIs.
 */
object RetrofitClient {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "Al-Huda-Quran-App/2.0 (Android)")
                .header("Accept", "application/json")
                .build()
            chain.proceed(req)
        }
        .build()

    /**
     * Retrofit instance for Al-Quran Cloud API (https://api.alquran.cloud/v1/)
     */
    val quranCloudService: QuranCloudRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.alquran.cloud/v1/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(QuranCloudRetrofitService::class.java)
    }

    /**
     * Retrofit instance for Aladhan API (https://api.aladhan.com/v1/)
     */
    val aladhanService: AladhanRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/v1/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AladhanRetrofitService::class.java)
    }

    /**
     * Retrofit instance for Quran.com API v4 (https://api.quran.com/api/v4/)
     */
    val quranComService: QuranComRetrofitService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.quran.com/api/v4/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(QuranComRetrofitService::class.java)
    }

    /**
     * Retrofit instance for Global Tafsir CDN API (https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/)
     */
    val tafsirCdnService: TafsirApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TafsirApiService::class.java)
    }
}
