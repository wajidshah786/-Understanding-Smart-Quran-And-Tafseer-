package com.example.data.local

import android.content.Context
import android.net.ConnectivityManager
import com.example.util.SafeLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Feature #33: the 620-page Madinah Mushaf PDF (15 MB) is not inside the APK (that made it 15 MB
 * bigger). It is downloaded once — quietly on Wi-Fi after the app starts, or when the Mushaf is
 * opened — from [URLS], and kept on the phone. A build that does carry
 * assets/quran_mushaf_full.pdf copies it from there instead. Either way the file is checked
 * (exact size + SHA-256) before use.
 *
 * Phones updating from an older version already have it (the old build copied it to the same
 * file name), so they never download it. Until it is there, the Mushaf screen shows the
 * text-based 15-line Mushaf.
 */
object MushafPdfStore {
    const val FILE_NAME = "quran_mushaf_full_v1.pdf"
    /**
     * Tried in order. Hugging Face (fast CDN) first; archive.org (slow, ~30 KB/s) if the mirror is
     * missing or down. The size + SHA-256 check below makes every source safe to use.
     */
    val URLS = listOf(
        "https://huggingface.co/datasets/Usama-Ayoub/zia-ul-quran-pdf/resolve/main/mushaf/$FILE_NAME",
        "https://archive.org/download/DOC20161125WA0000/DOC-20161125-WA0000.pdf"
    )
    const val EXPECTED_BYTES = 15_096_479L
    const val SHA256 = "a2ec174227acc993dd856186e58c6312b1ed6bd0b4b3d008357823a4af5422ed"
    const val ASSET_NAME = "quran_mushaf_full.pdf"

    /** True when this build carries the PDF inside the APK. */
    fun hasBundledCopy(context: Context): Boolean =
        try { context.assets.list("")?.contains(ASSET_NAME) == true } catch (e: Exception) { false }

    data class Progress(val running: Boolean = false, val done: Long = 0, val total: Long = EXPECTED_BYTES, val failed: Boolean = false) {
        val percent: Int get() = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
    }

    private val _progress = MutableStateFlow(Progress())
    val progress: StateFlow<Progress> = _progress.asStateFlow()

    /** Bumped by "try again" so screens that wait for the PDF start a new attempt. */
    private val _attempt = MutableStateFlow(0)
    val attempt: StateFlow<Int> = _attempt.asStateFlow()

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun file(context: Context) = File(context.applicationContext.filesDir, FILE_NAME)

    /** Fully downloaded (or copied by an older version of the app). */
    fun isReady(context: Context): Boolean = file(context).let { it.isFile && it.length() == EXPECTED_BYTES }

    fun retry() {
        _progress.value = Progress()
        _attempt.value = _attempt.value + 1
    }

    /** On Wi-Fi (unmetered), fetch the PDF in the background so the Mushaf is ready offline. */
    fun prefetchIfUnmetered(context: Context) {
        val ctx = context.applicationContext
        if (isReady(ctx)) return
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return
        val unmetered = try { cm.activeNetwork != null && !cm.isActiveNetworkMetered } catch (e: Exception) { false }
        if (unmetered) scope.launch { ensureDownloaded(ctx) }
    }

    /** Downloads the PDF if needed. Returns true when the verified file is on the phone. */
    suspend fun ensureDownloaded(context: Context): Boolean {
        val ctx = context.applicationContext
        if (isReady(ctx)) return true
        return mutex.withLock {
            if (isReady(ctx)) return@withLock true
            val out = file(ctx)
            val tmp = File(out.parentFile, "$FILE_NAME.part")
            _progress.value = Progress(running = true)
            try {
                if (hasBundledCopy(ctx)) {
                    ctx.assets.open(ASSET_NAME).use { input -> tmp.outputStream().use { input.copyTo(it, 256 * 1024) } }
                } else {
                    downloadFromAnySource(tmp)
                }
                if (tmp.length() != EXPECTED_BYTES || sha256(tmp) != SHA256) {
                    throw IllegalStateException("downloaded Mushaf PDF is incomplete or changed (${tmp.length()} bytes)")
                }
                if (out.exists()) out.delete()
                if (!tmp.renameTo(out)) throw IllegalStateException("could not save the Mushaf PDF")
                _progress.value = Progress(running = false, done = EXPECTED_BYTES)
                true
            } catch (e: Exception) {
                SafeLog.ignored("MushafPdfStore", e)
                tmp.delete()
                _progress.value = Progress(running = false, failed = true)
                false
            }
        }
    }

    /** First source that gives the exact, unchanged file wins. */
    private fun downloadFromAnySource(target: File) {
        var last: Exception? = null
        for (source in URLS) {
            try {
                target.delete()
                _progress.value = Progress(running = true)
                download(source, target)
                if (target.length() == EXPECTED_BYTES && sha256(target) == SHA256) return
                last = IllegalStateException("$source gave a different file (${target.length()} bytes)")
            } catch (e: Exception) {
                last = e
            }
            last?.let { SafeLog.ignored("MushafPdfStore", it) }
        }
        throw last ?: IllegalStateException("no download source")
    }

    private fun download(source: String, target: File) {
        var url = URL(source)
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = false // archive.org redirects http(s) → its storage server
                setRequestProperty("User-Agent", "QuranTafsirApp")
            }
            val code = conn.responseCode
            if (code in 300..399 && redirects < 5) {
                val loc = conn.getHeaderField("Location") ?: break
                url = URL(url, loc)
                conn.disconnect()
                redirects++
                continue
            }
            if (code != 200) throw IllegalStateException("HTTP $code")
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: EXPECTED_BYTES
        conn.inputStream.use { input ->
            target.outputStream().use { output ->
                val buf = ByteArray(128 * 1024)
                var done = 0L
                var lastReport = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    if (done - lastReport >= 256 * 1024) {
                        lastReport = done
                        _progress.value = Progress(running = true, done = done, total = total)
                    }
                }
            }
        }
        conn.disconnect()
    }

    internal fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(256 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
