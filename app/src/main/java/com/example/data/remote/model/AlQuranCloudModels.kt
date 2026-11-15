package com.example.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AlQuranCloudAyahResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "data") val data: AlQuranCloudAyahData? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranCloudEditionsResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "data") val data: List<AlQuranCloudAyahData>? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranCloudSurahResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "data") val data: List<AlQuranCloudSurahData>? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranCloudSurahData(
    @Json(name = "number") val number: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "englishName") val englishName: String? = null,
    @Json(name = "numberOfAyahs") val numberOfAyahs: Int? = null,
    @Json(name = "edition") val edition: AlQuranEditionMeta? = null,
    @Json(name = "ayahs") val ayahs: List<AlQuranCloudAyahData>? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranCloudAyahData(
    @Json(name = "number") val number: Int? = null,
    @Json(name = "text") val text: String? = null,
    @Json(name = "edition") val edition: AlQuranEditionMeta? = null,
    @Json(name = "surah") val surah: AlQuranSurahMeta? = null,
    @Json(name = "numberInSurah") val numberInSurah: Int? = null,
    @Json(name = "juz") val juz: Int? = null,
    @Json(name = "page") val page: Int? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionMeta(
    @Json(name = "identifier") val identifier: String? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "englishName") val englishName: String? = null,
    @Json(name = "format") val format: String? = null,
    @Json(name = "type") val type: String? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranSurahMeta(
    @Json(name = "number") val number: Int? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "englishName") val englishName: String? = null,
    @Json(name = "numberOfAyahs") val numberOfAyahs: Int? = null
)
