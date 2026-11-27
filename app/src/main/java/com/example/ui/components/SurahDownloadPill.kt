package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.QuranAudioPlayer
import com.example.audio.SurahAudioDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Feature #17: "⬇ آف لائن" pill in the reader's surah header — downloads the whole surah for the
 * selected reciter, shows progress, and ✓ when everything is saved. Tap while running = cancel.
 */
@Composable
fun SurahDownloadPill(player: QuranAudioPlayer, surah: Int, reciterId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val all by SurahAudioDownloader.progress.collectAsState()
    val p = all[SurahAudioDownloader.key(surah, reciterId)]
    val total = player.getVerseCountForSurah(surah)
    // Re-count saved files when the surah/reciter changes or a download finishes
    val saved by produceState(initialValue = -1, surah, reciterId, p?.running) {
        value = withContext(Dispatchers.IO) { SurahAudioDownloader.savedCount(context, player, surah, reciterId) }
    }
    val running = p?.running == true
    val complete = !running && saved == total
    val label = when {
        running -> "⬇ ${p!!.done}/${p.total} • روکیں"
        complete -> "✓ آف لائن محفوظ"
        p != null && p.failed > 0 -> "⚠ ${p.failed} رہ گئیں • دوبارہ"
        saved > 0 -> "⬇ آف لائن ($saved/$total)"
        else -> "⬇ آف لائن کریں"
    }
    Surface(
        onClick = {
            when {
                running -> SurahAudioDownloader.cancel(surah, reciterId)
                complete -> Toast.makeText(context, "یہ سورت اس قاری کی آواز میں فون میں محفوظ ہے", Toast.LENGTH_SHORT).show()
                else -> SurahAudioDownloader.start(context, player, surah, reciterId)
            }
        },
        shape = RoundedCornerShape(9.dp),
        color = if (complete) Color(0xFF065F46) else Color(0xFF042817).copy(alpha = 0.85f),
        border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.75f)),
        modifier = modifier.testTag("surah_download_pill")
    ) {
        Text(
            text = label,
            color = Color(0xFFFFE082),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
