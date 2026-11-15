package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.ScholarType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Full tafsir text supplied by us as JSON files (for scholars that no online API hosts, e.g.
 * Zia-ul-Quran, Tibyan-ul-Quran, Tafsir Mazhari — or to make any scholar work offline).
 *
 * Lookup order for one Surah file:
 *   1. Bundled in the APK:   assets/tafsir/<scholar>/<ur|en>/<surah>.json      (offline, quick drop-in)
 *   2. Bundled SQLite DB:    assets/databases/tafsir_database.db               (offline; scripts/build_tafsir_db.py)
 *   3. Downloaded earlier:   filesDir/tafsir/<scholar>/<ur|en>/<surah>.json    (offline after first use)
 *   4. Remote copy:          REMOTE_BASE_URL/<scholar>/<ur|en>/<surah>.json    (online; saved to step 3)
 *
 * <scholar> is [ScholarType.offlineKey], e.g. "zia_ul_quran". File format: see docs/TAFSIR_JSON_FORMAT.md
 */
object TafsirJsonStore {
    private const val TAG = "TafsirJsonStore"

    /**
     * Optional online location of the same folder structure, ending with "/".
     * Example: "https://raw.githubusercontent.com/<user>/<repo>/main/tafsir/"
     * Leave empty to use only the files bundled in assets.
     */
    @Volatile
    var REMOTE_BASE_URL: String = ""

    private var appContext: Context? = null

    // Small LRU of parsed Surah files: key "<scholar>/<lang>/<surah>" -> (ayah -> text)
    private const val MAX_CACHED_SURAHS = 8
    private val cache = object : LinkedHashMap<String, Map<Int, String>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<Int, String>>?) =
            size > MAX_CACHED_SURAHS
    }

    // Surah files known not to exist locally, so we don't hit the disk again for every ayah
    private val missingLocal = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    // Surah files the remote server answered 404 for (this app session), so we don't re-request per ayah
    private val missingRemote = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    fun init(context: Context) {
        val newCtx = context.applicationContext
        if (appContext !== newCtx) {
            appContext = newCtx
            clearCache() // a different context means a different filesDir
        }
    }

    private fun lang(isEnglish: Boolean) = if (isEnglish) "en" else "ur"
    private fun key(scholar: ScholarType, isEnglish: Boolean, surah: Int) =
        "${scholar.offlineKey}/${lang(isEnglish)}/$surah"

    /** Offline only (assets or previously downloaded). Safe to call from any background thread. */
    fun getAyah(scholar: ScholarType, isEnglish: Boolean, surah: Int, ayah: Int): String? =
        getSurahLocal(scholar, isEnglish, surah)[ayah]?.takeIf { it.isNotBlank() }

    /** Offline first, then the remote copy (if REMOTE_BASE_URL is set). */
    suspend fun getAyahLocalOrRemote(scholar: ScholarType, isEnglish: Boolean, surah: Int, ayah: Int): String? =
        getSurah(scholar, isEnglish, surah)[ayah]?.takeIf { it.isNotBlank() }

    /** Whole Surah, offline first then remote. Empty map if we have no JSON for it. */
    suspend fun getSurah(scholar: ScholarType, isEnglish: Boolean, surah: Int): Map<Int, String> {
        val local = getSurahLocal(scholar, isEnglish, surah)
        if (local.isNotEmpty()) return local
        return downloadSurah(scholar, isEnglish, surah)
    }

    /** Tafsirs whose text needs JSON files that are not in the app yet (docs/TAFSIR_JSON_FORMAT.md). */
    private val dataPendingScholars = setOf(ScholarType.ZIA_UL_QURAN, ScholarType.TAFSIR_MAZHARI, ScholarType.TIBYAN_UL_QURAN)

    /**
     * Scholars to show in pickers: a tafsir with no text at all (it would only show "تفسیر درج نہیں")
     * stays hidden until its JSON is bundled or downloaded.
     */
    fun availableScholars(): List<ScholarType> = ScholarType.entries.filter { s ->
        s !in dataPendingScholars ||
            (appContext != null && (hasOfflineData(s, false) || hasOfflineData(s, true)) ) ||
            REMOTE_BASE_URL.isNotBlank()
    }

    /** True if at least Surah 1 of this scholar/language is bundled or downloaded. */
    fun hasOfflineData(scholar: ScholarType, isEnglish: Boolean): Boolean =
        getSurahLocal(scholar, isEnglish, 1).isNotEmpty() || listAssetSurahs(scholar, isEnglish).isNotEmpty()

    private fun listAssetSurahs(scholar: ScholarType, isEnglish: Boolean): List<String> = try {
        appContext?.assets?.list("tafsir/${scholar.offlineKey}/${lang(isEnglish)}")?.toList().orEmpty()
    } catch (_: Exception) {
        emptyList()
    }

    private fun getSurahLocal(scholar: ScholarType, isEnglish: Boolean, surah: Int): Map<Int, String> {
        val k = key(scholar, isEnglish, surah)
        synchronized(cache) { cache[k]?.let { return it } }
        if (k in missingLocal) return emptyMap()

        val ctx = appContext ?: return emptyMap()
        val json: String? = readAsset(ctx, "tafsir/$k.json")
        val parsed: Map<Int, String> = if (!json.isNullOrBlank()) {
            parseOrEmpty(json, isEnglish, k)
        } else {
            // Bundled SQLite DB (scripts/build_tafsir_db.py), then a copy downloaded earlier
            readFromTafsirDb(ctx, scholar, isEnglish, surah).ifEmpty {
                readDownloaded(ctx, k)?.let { parseOrEmpty(it, isEnglish, k) }.orEmpty()
            }
        }
        if (parsed.isEmpty()) missingLocal.add(k) else synchronized(cache) { cache[k] = parsed }
        return parsed
    }

    private fun parseOrEmpty(json: String, isEnglish: Boolean, k: String): Map<Int, String> = try {
        parseSurahJson(json, isEnglish)
    } catch (e: Exception) {
        Log.e(TAG, "Invalid tafsir JSON for $k: ${e.message}")
        emptyMap()
    }

    /** Only returns text when the book's stored language matches the language the user asked for. */
    private fun readFromTafsirDb(ctx: Context, scholar: ScholarType, isEnglish: Boolean, surah: Int): Map<Int, String> {
        val id = scholar.tafsirDbId ?: return emptyMap()
        return try {
            val dao = com.example.data.local.tafsirdb.TafsirDatabase.getInstance(ctx).tafsirDao()
            val lang = dao.getLanguageBlocking(id) ?: return emptyMap()
            if ((lang == "en") != isEnglish) return emptyMap()
            dao.getSurahEntriesBlocking(id, surah).associate { it.ayahNumber to it.tafsirText }
        } catch (e: Exception) {
            Log.w(TAG, "Tafsir DB read failed for $id surah $surah: ${e.message}")
            emptyMap()
        }
    }

    private fun readAsset(ctx: Context, path: String): String? = try {
        ctx.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (_: Exception) {
        null
    }

    private fun downloadedFile(ctx: Context, k: String) = File(ctx.filesDir, "tafsir/$k.json")

    private fun readDownloaded(ctx: Context, k: String): String? = try {
        downloadedFile(ctx, k).takeIf { it.isFile }?.readText(Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    private suspend fun downloadSurah(scholar: ScholarType, isEnglish: Boolean, surah: Int): Map<Int, String> =
        withContext(Dispatchers.IO) {
            val base = REMOTE_BASE_URL.trim()
            val ctx = appContext
            if (base.isEmpty() || ctx == null) return@withContext emptyMap()
            val k = key(scholar, isEnglish, surah)
            if (k in missingRemote) return@withContext emptyMap()
            val url = base.trimEnd('/') + "/$k.json"
            try {
                http.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        if (resp.code == 404) missingRemote.add(k) // not published; network errors are retried later
                        return@withContext emptyMap()
                    }
                    val body = resp.body?.string().orEmpty()
                    val parsed = parseSurahJson(body, isEnglish)
                    if (parsed.isNotEmpty()) {
                        // Save so the next read is offline
                        val file = downloadedFile(ctx, k)
                        file.parentFile?.mkdirs()
                        file.writeText(body, Charsets.UTF_8)
                        missingLocal.remove(k)
                        synchronized(cache) { cache[k] = parsed }
                    }
                    parsed
                }
            } catch (e: Exception) {
                Log.w(TAG, "Remote tafsir download failed for $url: ${e.message}")
                emptyMap()
            }
        }

    /**
     * Accepts either
     *   {"ayahs":[{"ayah":1,"text":"..."},{"ayah":2,"to":4,"text":"..."}]}   (preferred; "to" = grouped verses)
     * or a plain object {"1":"...","2":"..."}.
     */
    fun parseSurahJson(json: String, isEnglish: Boolean): Map<Int, String> {
        val trimmed = json.trim().removePrefix("﻿")
        if (trimmed.isEmpty()) return emptyMap()
        val result = sortedMapOf<Int, String>()

        val root: Any = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
        val items: JSONArray? = when (root) {
            is JSONArray -> root
            is JSONObject -> root.optJSONArray("ayahs")
            else -> null
        }

        if (items != null) {
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                val from = o.optInt("ayah", -1)
                val text = o.optString("text", "").trim()
                if (from <= 0 || text.isEmpty()) continue
                val to = o.optInt("to", from).coerceAtLeast(from)
                for (a in from..to) {
                    result[a] = if (to > from && a != from) groupedNote(from, to, isEnglish) + text else text
                }
            }
        } else if (root is JSONObject) {
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val a = k.toIntOrNull() ?: continue
                val text = root.optString(k, "").trim()
                if (a > 0 && text.isNotEmpty()) result[a] = text
            }
        }
        return result
    }

    private fun groupedNote(from: Int, to: Int, isEnglish: Boolean) = if (isEnglish) {
        "(Note: the source explains verses $from–$to together.)\n\n"
    } else {
        "(نوٹ: اصل تفسیر میں آیات $from تا $to کی تفسیر یکجا بیان کی گئی ہے۔)\n\n"
    }

    /** Call after adding/removing files at runtime. */
    fun clearCache() {
        synchronized(cache) { cache.clear() }
        missingLocal.clear()
        missingRemote.clear()
    }
}
