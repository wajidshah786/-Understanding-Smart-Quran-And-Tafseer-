package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.AlQuranIndoPakFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AyahCream = Color(0xFFFFFBEB)
private val AyahGold = Color(0xFFD4AF37)
private val AyahGreen = Color(0xFF064E3B)

/**
 * Feature #2: "آج کی آیت" on the Home screen — the same ayah as the morning notification.
 * Light card (cream + gold) so it stands apart from the dark "continue reading" card.
 * Text comes from the app's own Quran data. Tap opens the ayah in the reader.
 */
@Composable
fun DailyAyahHomeCard(onOpenAyah: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    val ayah by produceState<DailyReminderScheduler.DailyAyah?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { DailyReminderScheduler.todaysAyah() }
    }
    val a = ayah ?: return // not loaded yet (or data missing): show nothing rather than a blank card

    Surface(
        onClick = { onOpenAyah(a.surah, a.ayah) },
        shape = RoundedCornerShape(18.dp),
        color = AyahCream,
        border = BorderStroke(1.2.dp, AyahGold),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth().testTag("daily_ayah_home_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = AyahGreen) {
                    Text(
                        "${a.surahName(com.example.ui.i18n.isEnglishUi())} ${a.surah}:${a.ayah}",
                        color = Color(0xFFFDE68A), fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(com.example.ui.i18n.tr("📖 آج کی آیت", "📖 Ayah of the day"), color = AyahGreen, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
            }
            Text(
                text = a.arabic,
                style = TextStyle(
                    fontFamily = AlQuranIndoPakFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 40.sp,
                    textDirection = TextDirection.Rtl
                ),
                color = AyahGreen,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            val englishUi = com.example.ui.i18n.isEnglishUi()
            val meaning = a.translation(englishUi)
            val meaningRtl = meaning == a.urdu
            if (meaning.isNotBlank()) {
                Text(
                    text = meaning,
                    style = TextStyle(
                        textDirection = if (meaningRtl) TextDirection.Rtl else TextDirection.Ltr,
                        fontFamily = if (meaningRtl) com.example.ui.theme.JameelNooriNastaleeqFontFamily else null,
                        fontSize = if (meaningRtl) 14.5.sp else 13.5.sp,
                        lineHeight = if (meaningRtl) 25.sp else 19.sp
                    ),
                    color = Color(0xFF3F3F2E),
                    textAlign = if (meaningRtl) TextAlign.Right else TextAlign.Left,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                com.example.ui.i18n.tr("مکمل پڑھیں ←", "Read in full →"),
                color = AyahGold, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Left,
                fontFamily = com.example.ui.i18n.urduFont()
            )
        }
    }
}
