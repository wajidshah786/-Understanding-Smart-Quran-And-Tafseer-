package com.example.data.local

import android.content.Context
import com.example.util.SafeLog
import org.json.JSONObject

/**
 * Feature #7: Ruku and Hizb boundaries (from api.alquran.cloud/v1/meta, bundled in
 * assets/quran/divisions.json: 556 rukus, 240 hizb quarters = 60 hizb). Juz comes from the ayah data.
 */
object QuranDivisions {

    /** Marker for an ayah where a new ruku and/or hizb quarter begins. */
    data class Marker(
        val rukuInSurah: Int?,     // ruku number counted inside the surah (as printed in IndoPak Mushafs)
        val rukuOverall: Int?,     // 1..556
        val hizb: Int?,            // 1..60, set when a hizb quarter starts
        val quarter: Int?          // 1..4 (1 = hizb start, 2 = ¼, 3 = ½, 4 = ¾)
    ) {
        val isEmpty get() = rukuOverall == null && hizb == null
    }

    @Volatile private var rukuStarts: List<Pair<Int, Int>> = emptyList()
    @Volatile private var hizbQuarterStarts: List<Pair<Int, Int>> = emptyList()
    @Volatile private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        try {
            val text = context.assets.open("quran/divisions.json").bufferedReader().use { it.readText() }
            load(text)
        } catch (e: Exception) {
            SafeLog.ignored("QuranDivisions", e)
        }
    }

    internal fun load(json: String) {
        val o = JSONObject(json)
        fun pairs(key: String): List<Pair<Int, Int>> {
            val a = o.getJSONArray(key)
            return (0 until a.length()).map { i -> a.getJSONArray(i).let { it.getInt(0) to it.getInt(1) } }
        }
        rukuStarts = pairs("rukus")
        hizbQuarterStarts = pairs("hizbQuarters")
        loaded = true
    }

    /** Marker for surah:ayah, or null when nothing starts there. */
    fun markerFor(surah: Int, ayah: Int): Marker? {
        if (!loaded) return null
        val key = surah to ayah
        val rIdx = rukuStarts.indexOf(key)
        val qIdx = hizbQuarterStarts.indexOf(key)
        if (rIdx < 0 && qIdx < 0) return null
        val rukuInSurah = if (rIdx >= 0) rukuStarts.subList(0, rIdx + 1).count { it.first == surah } else null
        return Marker(
            rukuInSurah = rukuInSurah,
            rukuOverall = if (rIdx >= 0) rIdx + 1 else null,
            hizb = if (qIdx >= 0) qIdx / 4 + 1 else null,
            quarter = if (qIdx >= 0) qIdx % 4 + 1 else null
        ).takeIf { !it.isEmpty }
    }

    /** Short Urdu label for the marker, e.g. "رکوع ۲ • حزب ۳ (نصف)". */
    fun labelUrdu(m: Marker): String {
        val parts = mutableListOf<String>()
        m.rukuInSurah?.let { parts += "رکوع ${toUrduDigits(it)}" }
        if (m.hizb != null && m.quarter != null) {
            parts += when (m.quarter) {
                1 -> "حزب ${toUrduDigits(m.hizb)}"
                2 -> "حزب ${toUrduDigits(m.hizb)} (ربع)"
                3 -> "حزب ${toUrduDigits(m.hizb)} (نصف)"
                else -> "حزب ${toUrduDigits(m.hizb)} (ثلاثة ارباع)"
            }
        }
        return parts.joinToString(" • ")
    }

    private fun toUrduDigits(n: Int) = n.toString().map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
}
