package com.example.audio

import com.example.util.SafeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Exact word timings for a reciter's ayah recording, from the Quran.com API
 * (`/verses/by_key/{s}:{a}?audio={recitationId}` -> audio url + per-word [start, end] in ms).
 *
 * With these the word highlight follows the Qari's real voice, instead of being estimated from
 * word length (which drifts badly in Mujawwad / Muallim recitations that pause or repeat words).
 * The audio file used is the one the timings were measured on, so they always match.
 */
object QuranComWordTimings {

    /** One word: 1-based word position in the ayah and its time span in the recording (ms). */
    data class WordSpan(val wordPosition: Int, val startMs: Int, val endMs: Int)

    data class AyahTiming(val audioUrl: String, val words: List<WordSpan>) {
        /** 0-based word index being recited at [positionMs], or null before the first word. */
        fun wordIndexAt(positionMs: Int): Int? {
            words.firstOrNull { positionMs >= it.startMs && positionMs <= it.endMs }?.let { return it.wordPosition - 1 }
            return words.lastOrNull { it.startMs <= positionMs }?.let { it.wordPosition - 1 }
        }
    }

    /**
     * Quran.com recitation id for an EveryAyah folder, or null when Quran.com has no word timings
     * for that reciter (those keep the estimated highlighting).
     */
    fun recitationIdFor(everyAyahFolder: String): Int? = when (everyAyahFolder) {
        "Abdul_Basit_Mujawwad_128kbps" -> 1
        "Abdul_Basit_Murattal_192kbps" -> 2
        "Abdurrahmaan_As-Sudais_192kbps" -> 3
        "Abu_Bakr_Ash-Shaatree_128kbps" -> 4
        "Husary_128kbps" -> 6
        "Alafasy_128kbps" -> 7
        "Minshawy_Murattal_128kbps" -> 9
        "Saood_ash-Shuraym_128kbps" -> 10
        "Husary_Muallim_128kbps" -> 12
        "Hani_Rifai_192kbps" -> 5
        "Minshawy_Mujawwad_192kbps" -> 8
        "Mohammad_al_Tablaway_128kbps" -> 11
        else -> null
    }

    fun hasExactTimings(everyAyahFolder: String): Boolean = recitationIdFor(everyAyahFolder) != null

    private val memory = ConcurrentHashMap<String, AyahTiming>()

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /** Timings for this ayah (memory -> device cache -> network), or null if unavailable / offline. */
    suspend fun fetch(everyAyahFolder: String, surah: Int, ayah: Int): AyahTiming? {
        val rid = recitationIdFor(everyAyahFolder) ?: return null
        val key = "timing-$rid-$surah-$ayah"
        memory[key]?.let { return it }
        return withContext(Dispatchers.IO) {
            val json = com.example.data.local.TafsirDiskCache.get(key) ?: try {
                val req = Request.Builder()
                    .url("https://api.quran.com/api/v4/verses/by_key/$surah:$ayah?audio=$rid&words=false")
                    .header("Accept", "application/json")
                    .build()
                http.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
                    ?.also { com.example.data.local.TafsirDiskCache.put(key, it) }
            } catch (e: Exception) {
                SafeLog.ignored("QuranComWordTimings", e)
                null
            }
            json?.let { parse(it) }?.also { memory[key] = it }
        }
    }

    internal fun parse(json: String): AyahTiming? = try {
        val audio = JSONObject(json).optJSONObject("verse")?.optJSONObject("audio")
        val rawUrl = audio?.optString("url").orEmpty()
        val segs = audio?.optJSONArray("segments")
        if (rawUrl.isBlank() || segs == null || segs.length() == 0) {
            null
        } else {
            val url = when {
                rawUrl.startsWith("http") -> rawUrl
                rawUrl.startsWith("//") -> "https:$rawUrl"
                else -> "https://verses.quran.com/" + rawUrl.trimStart('/')
            }
            val words = (0 until segs.length()).mapNotNull { i ->
                val s = segs.optJSONArray(i) ?: return@mapNotNull null
                // [index, wordPosition, startMs, endMs] (current API) or [wordPosition, startMs, endMs]
                when {
                    s.length() >= 4 -> WordSpan(s.optInt(1), s.optInt(2), s.optInt(3))
                    s.length() == 3 -> WordSpan(s.optInt(0), s.optInt(1), s.optInt(2))
                    else -> null
                }
            }.filter { it.wordPosition >= 1 && it.endMs >= it.startMs }
            if (words.isEmpty()) null else AyahTiming(url, words)
        }
    } catch (e: Exception) {
        SafeLog.ignored("QuranComWordTimings.parse", e)
        null
    }
}
