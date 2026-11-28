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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.QuranAudioPlayer
import com.example.audio.isUrduTranslationReciter
import com.example.ui.i18n.tr

/**
 * "Arabic + Urdu" switch in the reader's header: when on, every ayah is recited in Arabic by the
 * selected qari and then its Urdu translation is read by Shamshad Ali Khan, then the next ayah.
 */
@Composable
fun UrduTranslationPill(player: QuranAudioPlayer, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val st by player.playbackState.collectAsState()
    val on = st.urduAfterArabic
    val en = com.example.ui.i18n.isEnglishUi()
    val label = when {
        st.isPlayingTranslation -> tr("🔊 اردو ترجمہ جاری", "🔊 Urdu playing")
        on -> tr("✓ عربی + اردو", "✓ Arabic + Urdu")
        else -> tr("+ اردو ترجمہ", "+ Urdu translation")
    }
    Surface(
        onClick = {
            player.toggleUrduAfterArabic()
            val nowOn = player.playbackState.value.urduAfterArabic
            val msg = when {
                nowOn && isUrduTranslationReciter(player.playbackState.value.reciterId) ->
                    if (en) "Choose an Arabic qari — then the Urdu translation follows each ayah"
                    else "پہلے کوئی عربی قاری منتخب کریں — پھر ہر آیت کے بعد اردو ترجمہ آئے گا"
                nowOn -> if (en) "Each ayah in Arabic, then its Urdu translation (Shamshad Ali Khan)"
                else "ہر آیت عربی میں، پھر اردو ترجمہ (شمشاد علی خان)"
                else -> if (en) "Arabic recitation only" else "صرف عربی تلاوت"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        },
        shape = RoundedCornerShape(9.dp),
        color = if (on) Color(0xFFB45309) else Color(0xFF042817).copy(alpha = 0.85f),
        border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.75f)),
        modifier = modifier.testTag("urdu_translation_pill")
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
