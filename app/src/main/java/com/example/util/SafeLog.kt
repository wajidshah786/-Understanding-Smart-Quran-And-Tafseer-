package com.example.util

/**
 * Replaces silent `catch (_: Exception) {}` blocks: the app still continues, but the error is written
 * to Logcat (tag "QuranApp") so hidden failures can be found while debugging.
 */
object SafeLog {
    fun ignored(where: String, e: Throwable) {
        try {
            android.util.Log.w("QuranApp", "Ignored error in $where: ${e.javaClass.simpleName}: ${e.message}")
        } catch (_: RuntimeException) {
            // android.util.Log is not available in plain JVM unit tests
        }
    }
}
