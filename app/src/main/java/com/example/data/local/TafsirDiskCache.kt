package com.example.data.local

import android.content.Context
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Keeps tafsir text downloaded from the online tafsir APIs on the device, so an ayah opened once
 * is available later without internet (the in-memory cache is lost when the app closes).
 * Stores the raw API text; at most [MAX_FILES] files, oldest removed first.
 */
object TafsirDiskCache {
    private const val MAX_FILES = 3000
    private var dir: File? = null
    private val writesSinceTrim = AtomicInteger(0)

    fun init(context: Context) {
        dir = File(context.applicationContext.filesDir, "tafsir_live").apply { mkdirs() }
    }

    private fun fileFor(key: String): File? {
        val d = dir ?: return null
        val safe = key.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(d, "$safe.txt")
    }

    fun get(key: String): String? = try {
        fileFor(key)?.takeIf { it.isFile && it.length() > 0 }?.readText(Charsets.UTF_8)
    } catch (e: Exception) {
        com.example.util.SafeLog.ignored("TafsirDiskCache.get", e)
        null
    }

    fun put(key: String, text: String) {
        if (text.isBlank()) return
        try {
            val f = fileFor(key) ?: return
            val tmp = File(f.path + ".tmp")
            tmp.writeText(text, Charsets.UTF_8)
            if (!tmp.renameTo(f)) {
                f.delete()
                tmp.renameTo(f)
            }
            if (writesSinceTrim.incrementAndGet() >= 100) {
                writesSinceTrim.set(0)
                trim()
            }
        } catch (e: Exception) {
            com.example.util.SafeLog.ignored("TafsirDiskCache.put", e)
        }
    }

    private fun trim() {
        val files = dir?.listFiles { f -> f.isFile && f.name.endsWith(".txt") } ?: return
        if (files.size <= MAX_FILES) return
        files.sortedBy { it.lastModified() }.take(files.size - MAX_FILES).forEach { it.delete() }
    }
}
