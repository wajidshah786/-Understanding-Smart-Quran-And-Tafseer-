package com.example.util

import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

object TajweedHighlighter {

    // Distinctive Tajweed Colors
    val ColorGhunnah = Color(0xFF2E7D32)   // Vibrant Green
    val ColorQalqalah = Color(0xFF1565C0)  // Deep Blue
    val ColorMadd = Color(0xFFC2185B)      // Crimson / Rose Red
    val ColorIkhfa = Color(0xFFE65100)     // Amber / Deep Orange
    val ColorIdgham = Color(0xFF7B1FA2)    // Purple / Violet

    private val qalqalahLetters = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val maddChars = setOf('ٓ', 'ۤ', '~')
    private val sukun = 'ْ'
    private val shaddah = 'ّ'

    private val highlightCache = object : LruCache<String, AnnotatedString>(600) {}

    /**
     * Colorizes Arabic text according to Tajweed rules when enabled, with O(1) LruCache lookup.
     */
    fun highlight(text: String, enabled: Boolean, defaultTextColor: Color): AnnotatedString {
        if (!enabled || text.isEmpty()) {
            return AnnotatedString(text)
        }

        synchronized(highlightCache) {
            highlightCache.get(text)?.let { return it }
        }

        val computed = buildAnnotatedString {
            append(text)

            var i = 0
            val length = text.length
            while (i < length) {
                val char = text[i]

                // 1. Madd detection (ٓ or madd mark)
                if (char in maddChars) {
                    val start = (i - 1).coerceAtLeast(0)
                    val end = (i + 1).coerceAtMost(length)
                    addStyle(
                        SpanStyle(color = ColorMadd),
                        start,
                        end
                    )
                }

                // 2. Ghunnah detection (Noon with Shaddah, Meem with Shaddah)
                if ((char == 'ن' || char == 'م') && i + 1 < length && text[i + 1] == shaddah) {
                    val end = (i + 3).coerceAtMost(length)
                    addStyle(
                        SpanStyle(color = ColorGhunnah),
                        i,
                        end
                    )
                }

                // 3. Qalqalah detection (ق، ط، ب، ج، د with sukun or followed by space/end)
                if (char in qalqalahLetters) {
                    val hasSukunNext = i + 1 < length && text[i + 1] == sukun
                    val isWordEnd = i + 1 >= length || text[i + 1] == ' ' || (i + 2 < length && text[i + 2] == ' ')
                    if (hasSukunNext || isWordEnd) {
                        val end = if (hasSukunNext) (i + 2).coerceAtMost(length) else (i + 1).coerceAtMost(length)
                        addStyle(
                            SpanStyle(color = ColorQalqalah),
                            i,
                            end
                        )
                    }
                }

                // 4. Ikhfa Tanween detection (Tanween markings ً ٍ ٌ)
                if (char == 'ً' || char == 'ٍ' || char == 'ٌ') {
                    addStyle(
                        SpanStyle(color = ColorIkhfa),
                        (i - 1).coerceAtLeast(0),
                        (i + 1).coerceAtMost(length)
                    )
                }

                i++
            }
        }

        synchronized(highlightCache) {
            highlightCache.put(text, computed)
        }
        return computed
    }
}
