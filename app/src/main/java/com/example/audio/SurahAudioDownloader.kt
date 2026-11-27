package com.example.audio

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Feature #17: save a whole surah's recitation for one reciter, so it plays offline.
 * Uses exactly the URLs the player uses and the same AudioCache, so the player finds the files.
 */
object SurahAudioDownloader {

    data class Progress(val done: Int, val total: Int, val failed: Int = 0, val running: Boolean = true) {
        val fraction get() = if (total == 0) 0f else done.toFloat() / total
        val complete get() = !running && done == total && failed == 0
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableMapOf<String, Job>()
    private val _progress = MutableStateFlow<Map<String, Progress>>(emptyMap())
    val progress: StateFlow<Map<String, Progress>> = _progress.asStateFlow()

    fun key(surah: Int, reciterId: String) = "$reciterId/$surah"

    /** How many ayat of this surah are already saved for this reciter. */
    fun savedCount(context: Context, player: QuranAudioPlayer, surah: Int, reciterId: String): Int {
        AudioCache.init(context)
        val total = player.getVerseCountForSurah(surah)
        return (1..total).count { AudioCache.isCached(player.ayahUrlFor(surah, it, reciterId)) }
    }

    @Synchronized
    fun start(context: Context, player: QuranAudioPlayer, surah: Int, reciterId: String) {
        val k = key(surah, reciterId)
        if (jobs[k]?.isActive == true) return
        AudioCache.init(context)
        val total = player.getVerseCountForSurah(surah)
        _progress.update { it + (k to Progress(0, total)) }
        jobs[k] = scope.launch {
            var done = 0
            var failed = 0
            for (a in 1..total) {
                ensureActive()
                val url = player.ayahUrlFor(surah, a, reciterId)
                val ok = AudioCache.isCached(url) || AudioCache.download(url) != null
                if (ok) done++ else failed++
                _progress.update { it + (k to Progress(done, total, failed)) }
            }
            _progress.update { it + (k to Progress(done, total, failed, running = false)) }
        }.also { job ->
            job.invokeOnCompletion { cause ->
                if (cause != null) _progress.update { m -> m[k]?.let { m + (k to it.copy(running = false)) } ?: m }
            }
        }
    }

    @Synchronized
    fun cancel(surah: Int, reciterId: String) {
        jobs.remove(key(surah, reciterId))?.cancel()
    }
}
