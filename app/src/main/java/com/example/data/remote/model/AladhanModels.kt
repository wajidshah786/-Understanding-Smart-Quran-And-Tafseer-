package com.example.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AladhanPrayerTimesResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "data") val data: AladhanPrayerData? = null
)

@JsonClass(generateAdapter = true)
data class AladhanPrayerData(
    @Json(name = "timings") val timings: Map<String, String>? = null,
    @Json(name = "date") val date: AladhanDateMeta? = null
)

@JsonClass(generateAdapter = true)
data class AladhanDateMeta(
    @Json(name = "readable") val readable: String? = null,
    @Json(name = "timestamp") val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanAsmaResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "data") val data: List<AladhanAsmaItem>? = null
)

@JsonClass(generateAdapter = true)
data class AladhanAsmaItem(
    @Json(name = "name") val name: String? = null,
    @Json(name = "transliteration") val transliteration: String? = null,
    @Json(name = "number") val number: Int? = null
)
