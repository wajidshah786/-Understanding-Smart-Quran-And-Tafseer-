package com.example.data.remote.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Url

/**
 * Dedicated Multi-Source Online Tafseer API Service:
 * 1. Spa5k / FawazAhmed0 Global Tafsir CDN (https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/)
 *    Supports Urdu, English, and Arabic full classical Tafsir books (Ibn Kathir, Maariful Quran,
 *    Al-Jalalayn, As-Sa'di, Tazkirul Quran, Ibn Abbas).
 * 2. QuranEnc Exegetical Footnotes & Commentary API (https://quranenc.com/api/v1/)
 * 3. Direct URL dynamic JSON fetcher for multi-endpoint Tafsir aggregation.
 */
interface TafsirApiService {

    /**
     * Fetches a single Ayah's complete Tafsir JSON from the Global Tafsir CDN:
     * e.g. https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/{editionSlug}/{surah}/{ayah}.json
     */
    @GET("tafsir/{editionSlug}/{surahNumber}/{ayahNumber}.json")
    suspend fun getCdnAyahTafsir(
        @Path("editionSlug") editionSlug: String,
        @Path("surahNumber") surahNumber: Int,
        @Path("ayahNumber") ayahNumber: Int
    ): Response<CdnAyahTafsirResponse>

    /**
     * Fetches an entire Surah's Tafsir JSON from the Global Tafsir CDN:
     * e.g. https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/{editionSlug}/{surah}.json
     */
    @GET("tafsir/{editionSlug}/{surahNumber}.json")
    suspend fun getCdnSurahTafsir(
        @Path("editionSlug") editionSlug: String,
        @Path("surahNumber") surahNumber: Int
    ): Response<CdnSurahTafsirResponse>

    /**
     * Fetches verse translation and detailed exegetical footnotes from QuranEnc API:
     * e.g. https://quranenc.com/api/v1/translation/aya/{translationKey}/{surahNumber}/{ayahNumber}
     */
    @GET
    suspend fun getRawUrl(@Url url: String): Response<ResponseBody>
}

@JsonClass(generateAdapter = true)
data class CdnAyahTafsirResponse(
    @Json(name = "surah") val surah: Int? = null,
    @Json(name = "ayah") val ayah: Int? = null,
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class CdnSurahTafsirResponse(
    @Json(name = "ayahs") val ayahs: List<CdnAyahTafsirResponse>? = null
)
