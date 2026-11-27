package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.AlQuranIndoPakFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Feature #2: "آج کی آیت" on the Home screen — the same ayah as the morning notification.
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
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFD4AF37)),
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth().testTag("daily_ayah_home_card")
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF0B3D2E))))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${a.surahNameUrdu} • ${a.surah}:${a.ayah}", color = Color(0xFFFDE68A), fontSize = 13.sp)
                Text("📖 آج کی آیت", color = Color(0xFFFDE68A), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Text(
                text = a.arabic,
                style = TextStyle(
                    fontFamily = AlQuranIndoPakFontFamily,
                    fontSize = 24.sp,
                    lineHeight = 44.sp,
                    textDirection = TextDirection.Rtl
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            if (a.urdu.isNotBlank()) {
                Text(
                    text = a.urdu,
                    style = TextStyle(textDirection = TextDirection.Rtl, fontSize = 14.sp, lineHeight = 24.sp),
                    color = Color(0xFFE7F5EE),
                    textAlign = TextAlign.Right,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                "پڑھنے کے لیے ٹیپ کریں ←",
                color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Left
            )
        }
    }
}
