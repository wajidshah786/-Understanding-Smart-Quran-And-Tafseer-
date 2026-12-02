package com.example.data.local

import android.content.Context
import com.example.data.model.ScholarType
import com.example.util.SafeLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Scanned tafsir books shown page by page (not as text), one small PDF per surah.
 *
 * The PDFs are made from the printed volumes by tools/split_pdf_by_surah.py and kept online
 * (Hugging Face dataset). The app downloads only the surah the reader opens, checks its exact
 * size against the bundled index (assets/tafsir_pdf/<book>_index.json) and keeps it in
 * filesDir/tafsir_pdf/<book>/, so every surah opened once works offline afterwards.
 */
object TafsirPdfStore {

    data class Book(
        val key: String,
        val titleUrdu: String,
        val titleEnglish: String,
        /** Folder URL ending in "/"; the surah file name from the index is added to it. */
        val baseUrl: String,
        val indexAsset: String
    )

    /** Zia-ul-Quran (5 printed volumes, 3,239 pages) split into zia_001.pdf ... zia_114.pdf. */
    val ZIA = Book(
        key = "zia",
        titleUrdu = "تفسیر ضیاء القرآن",
        titleEnglish = "Tafsir Zia-ul-Quran",
        baseUrl = "https://huggingface.co/datasets/Usama-Ayoub/zia-ul-quran-pdf/resolve/main/",
        indexAsset = "tafsir_pdf/zia_index.json"
    )

    private val books = listOf(ZIA)

    fun bookFor(scholar: ScholarType): Book? = when (scholar) {
        ScholarType.ZIA_UL_QURAN -> ZIA
        else -> null
    }

    fun bookByKey(key: String): Book? = books.firstOrNull { it.key == key }

    data class Entry(
        val surah: Int,
        val file: String,
        val bytes: Long,
        val pages: Int,
        val fromJild: Int,
        val fromPage: Int,
        val sharedWith: List<Int>
    )

    private val indexCache = HashMap<String, Map<Int, Entry>>()

    fun entry(context: Context, book: Book, surah: Int): Entry? = index(context, book)[surah]

    private fun index(context: Context, book: Book): Map<Int, Entry> = synchronized(indexCache) {
        indexCache.getOrPut(book.key) {
            try {
                val json = context.assets.open(book.indexAsset).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val surahs = JSONObject(json).getJSONObject("surahs")
                val out = HashMap<Int, Entry>()
                for (k in surahs.keys()) {
                    val o = surahs.getJSONObject(k)
                    val from = o.getJSONObject("from")
                    val shared = o.optJSONArray("shared_with")
                    out[k.toInt()] = Entry(
                        surah = k.toInt(),
                        file = o.getString("file"),
                        bytes = o.getLong("bytes"),
                        pages = o.getInt("pages"),
                        fromJild = from.getInt("jild"),
                        fromPage = from.getInt("safha"),
                        sharedWith = if (shared == null) emptyList() else List(shared.length()) { shared.getInt(it) }
                    )
                }
                out
            } catch (e: Exception) {
                SafeLog.ignored("TafsirPdfStore", e)
                emptyMap()
            }
        }
    }

    fun file(context: Context, book: Book, entry: Entry): File =
        File(File(context.applicationContext.filesDir, "tafsir_pdf/${book.key}"), entry.file)

    fun isReady(context: Context, book: Book, entry: Entry): Boolean =
        file(context, book, entry).let { it.isFile && it.length() == entry.bytes }

    data class Progress(
        val key: String = "",
        val running: Boolean = false,
        val done: Long = 0,
        val total: Long = 0,
        val failed: Boolean = false,
        val message: String = "",
        /** The server does not have this file (yet): not an internet problem on the phone. */
        val notOnServer: Boolean = false
    ) {
        val percent: Int get() = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
    }

    private val _progress = MutableStateFlow(Progress())
    val progress: StateFlow<Progress> = _progress.asStateFlow()

    private val mutex = Mutex()

    /** Returns the verified PDF of this surah, downloading it first if needed; null if that failed. */
    suspend fun ensureDownloaded(context: Context, book: Book, surah: Int): File? = withContext(Dispatchers.IO) {
        val ctx = context.applicationContext
        val e = entry(ctx, book, surah) ?: return@withContext null
        val out = file(ctx, book, e)
        if (isReady(ctx, book, e)) return@withContext out
        mutex.withLock {
            if (isReady(ctx, book, e)) return@withLock out
            val key = "${book.key}/${e.file}"
            out.parentFile?.mkdirs()
            val tmp = File(out.parentFile, "${e.file}.part")
            _progress.value = Progress(key = key, running = true, total = e.bytes)
            try {
                download(book.baseUrl + e.file, tmp, key, e.bytes)
                if (tmp.length() != e.bytes) {
                    throw IllegalStateException("incomplete download (${tmp.length()} of ${e.bytes} bytes)")
                }
                if (out.exists()) out.delete()
                if (!tmp.renameTo(out)) throw IllegalStateException("could not save ${e.file}")
                _progress.value = Progress(key = key, running = false, done = e.bytes, total = e.bytes)
                out
            } catch (ex: Exception) {
                SafeLog.ignored("TafsirPdfStore", ex)
                tmp.delete()
                _progress.value = Progress(key = key, running = false, total = e.bytes, failed = true,
                    message = ex.message ?: ex.javaClass.simpleName, notOnServer = ex is NotOnServerException)
                null
            }
        }
    }

    private fun download(urlString: String, target: File, key: String, expected: Long) {
        var url = URL(urlString)
        var conn: HttpURLConnection
        var redirects = 0
        while (true) {
            conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = false // Hugging Face sends files from another host (CDN)
                setRequestProperty("User-Agent", "QuranTafsirApp")
            }
            val code = conn.responseCode
            if (code in 300..399 && redirects < 6) {
                val loc = conn.getHeaderField("Location") ?: break
                url = URL(url, loc)
                conn.disconnect()
                redirects++
                continue
            }
            // Hugging Face answers 401 for a dataset that is missing or still private, 404 for a missing file
            if (code == 401 || code == 403 || code == 404) throw NotOnServerException(code)
            if (code != 200) throw IllegalStateException("HTTP $code")
            break
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: expected
        conn.inputStream.use { input ->
            target.outputStream().use { output ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                var lastReport = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    if (done - lastReport >= 128 * 1024) {
                        lastReport = done
                        _progress.value = Progress(key = key, running = true, done = done, total = total)
                    }
                }
            }
        }
        conn.disconnect()
    }

    class NotOnServerException(code: Int) : IllegalStateException("HTTP $code: file not on the server yet")

    /** Surahs of this book already on the phone (for an "offline" badge or a cleanup screen). */
    fun downloadedSurahs(context: Context, book: Book): List<Int> =
        index(context, book).values.filter { isReady(context, book, it) }.map { it.surah }.sorted()
}
