package com.example.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class QuranComTafsirResponse(
    @Json(name = "tafsir") val tafsir: QuranComTafsirData? = null
)

@JsonClass(generateAdapter = true)
data class QuranComTafsirData(
    @Json(name = "resource_id") val resourceId: Int? = null,
    @Json(name = "text") val text: String? = null,
    @Json(name = "resource_name") val resourceName: String? = null,
    @Json(name = "language_name") val languageName: String? = null
)

@JsonClass(generateAdapter = true)
data class QuranComChapterTafsirResponse(
    @Json(name = "tafsirs") val tafsirs: List<QuranComChapterTafsirItem>? = null
)

@JsonClass(generateAdapter = true)
data class QuranComChapterTafsirItem(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "resource_id") val resourceId: Int? = null,
    @Json(name = "verse_key") val verseKey: String? = null,
    @Json(name = "text") val text: String? = null
)
