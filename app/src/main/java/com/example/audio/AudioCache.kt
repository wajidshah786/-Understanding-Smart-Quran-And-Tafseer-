package com.example.audio

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * "Play once online, then offline forever" for every recitation in the app.
 *
 * Each audio URL is saved under filesDir/audio_cache/<host>/<path>, e.g.
 *   audio_cache/everyayah.com/data/Alafasy_128kbps/001001.mp3
 *   audio_cache/audio.qurancdn.com/wbw/001_001_001.mp3
 * so every reciter has its own folder. filesDir (not cacheDir) is used so Android does not delete the files
 * when storage runs low — only the user can, via [clearAll] or the app's storage settings.
 *
 * Usage at any MediaPlayer:  mp.setDataSource(AudioCache.dataSourceFor(url))
 * It returns the local file path if we have it; otherwise the URL (to stream now) and saves a copy in the
 * background so the next play needs no internet.
 */
object AudioCache {
    private const val TAG = "AudioCache"
    private const val DIR = "audio_cache"

    /** Upper limit for saved recitations; above it the least-recently-played files are deleted. */
    const val MAX_CACHE_BYTES: Long = 800L * 1024 * 1024
    private const val TRIM_TARGET_BYTES: Long = 600L * 1024 * 1024

    // Running total so the folder is not walked after every download (null = not measured yet)
    @Volatile private var knownSizeBytes: Long? = null
    private val trimLock = Any()

    private var root: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap.newKeySet<String>()
    private val downloadSlots = Semaphore(3) // don't flood a slow connection

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun init(context: Context) {
        root = File(context.applicationContext.filesDir, DIR).apply { mkdirs() }
    }

    /** Local file for this URL (may not exist yet), or null if the URL can't be mapped / not initialised. */
    fun fileFor(url: String): File? {
        val base = root ?: return null
        val noScheme = url.substringAfter("://", "").substringBefore('?').substringBefore('#')
        if (noScheme.isBlank() || noScheme.contains("..")) return null
        val safe = noScheme.split('/').filter { it.isNotBlank() }
            .joinToString(File.separator) { it.replace(Regex("[^A-Za-z0-9._-]"), "_") }
        return if (safe.isBlank()) null else File(base, safe)
    }

    fun cachedFile(url: String): File? = fileFor(url)?.takeIf { it.isFile && it.length() > 1024 }?.also {
        // Mark as recently used, so trimming removes audio that was not played for the longest time
        val now = System.currentTimeMillis()
        if (now - it.lastModified() > 60_000L) it.setLastModified(now)
    }

    fun isCached(url: String): Boolean = cachedFile(url) != null

    /**
     * What to pass to MediaPlayer.setDataSource: the saved file if present, else the URL.
     * When [saveForOffline] is true (default) a missing file is downloaded in the background.
     */
    fun dataSourceFor(url: String, saveForOffline: Boolean = true): String {
        if (!url.startsWith("http")) return url
        cachedFile(url)?.let { return it.absolutePath }
        if (saveForOffline) prefetch(url)
        return url
    }

    /** Download in the background if not already saved (e.g. the next ayah during continuous play). */
    fun prefetch(url: String) {
        if (!url.startsWith("http") || isCached(url) || !inFlight.add(url)) return
        scope.launch {
            try {
                downloadSlots.withPermit { download(url) }
            } finally {
                inFlight.remove(url)
            }
        }
    }

    /** Blocking download; returns the file or null. Writes to .part first so a cut connection never leaves a broken mp3. */
    fun download(url: String): File? {
        val target = fileFor(url) ?: return null
        if (target.isFile && target.length() > 1024) return target
        val part = File(target.path + ".part")
        return try {
            http.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                target.parentFile?.mkdirs()
                part.outputStream().use { out -> body.byteStream().copyTo(out) }
            }
            if (part.length() <= 1024 || !part.renameTo(target)) {
                part.delete()
                null
            } else {
                onFileAdded(target.length())
                target
            }
        } catch (e: Exception) {
            part.delete()
            Log.w(TAG, "Download failed $url: ${e.message}")
            null
        }
    }

    /** Remove a saved file (e.g. MediaPlayer could not play it). */
    fun evict(url: String) {
        fileFor(url)?.delete()
    }

    fun sizeBytes(): Long = root?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L

    fun clearAll() {
        root?.listFiles()?.forEach { it.deleteRecursively() }
        knownSizeBytes = 0L
    }

    private fun onFileAdded(bytes: Long) {
        val total = synchronized(trimLock) {
            val t = (knownSizeBytes ?: sizeBytes()) + bytes
            knownSizeBytes = t
            t
        }
        if (total > MAX_CACHE_BYTES) trimToSize(TRIM_TARGET_BYTES)
    }

    /** Deletes the least-recently-played files until the cache is at most [targetBytes]. */
    fun trimToSize(targetBytes: Long) {
        val base = root ?: return
        synchronized(trimLock) {
            val files = base.walkTopDown().filter { it.isFile && !it.name.endsWith(".part") }.toList()
            var total = files.sumOf { it.length() }
            if (total <= targetBytes) {
                knownSizeBytes = total
                return
            }
            for (f in files.sortedBy { it.lastModified() }) {
                if (total <= targetBytes) break
                val len = f.length()
                if (f.delete()) total -= len
            }
            knownSizeBytes = total
            Log.i(TAG, "Audio cache trimmed to ${total / (1024 * 1024)} MB")
        }
    }
}
