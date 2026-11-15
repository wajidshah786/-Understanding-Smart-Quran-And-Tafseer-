package com.example.data.remote.api

import com.example.data.remote.model.QuranComChapterTafsirResponse
import com.example.data.remote.model.QuranComTafsirResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface for Quran.com API v4 (api.quran.com/api/v4)
 * Provides authentic, scholar-specific Tafsir commentaries for Ibn Kathir,
 * Maariful Quran, Sa'di, Muyassar, etc.
 */
interface QuranComRetrofitService {

    @GET("tafsirs/{resourceId}/by_ayah/{ayahKey}")
    suspend fun getTafsirByAyah(
        @Path("resourceId") resourceId: Int,
        @Path("ayahKey") ayahKey: String
    ): Response<QuranComTafsirResponse>

    @GET("tafsirs/{resourceId}/by_chapter/{chapterId}")
    suspend fun getTafsirByChapter(
        @Path("resourceId") resourceId: Int,
        @Path("chapterId") chapterId: Int,
        @Query("per_page") perPage: Int = 300
    ): Response<QuranComChapterTafsirResponse>
}
