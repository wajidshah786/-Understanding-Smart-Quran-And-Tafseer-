package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.theme.AlQuranIndoPakFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

private val HeroDeep = Color(0xFF032619)
private val HeroGreen = Color(0xFF0B5D3F)
private val HeroGold = Color(0xFFF6D77C)
private val HeroGoldSoft = Color(0xFFFDE68A)

/**
 * Home hero: greeting for the time of day, Hijri + Gregorian date, and the next prayer with a live
 * countdown (same calculation as the prayer screen and the prayer notifications). Tap → prayer screen.
 */
@Composable
fun HomeHeroCard(
    hijriDate: String,
    gregorianDate: String,
    onOpenPrayerTimes: () -> Unit,
    onOpenMushaf: () -> Unit,
    onOpenCalendar: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Ticks every 30 s so the countdown and "next prayer" stay current while the screen is open
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val next by produceState<PrayerAlarmScheduler.Upcoming?>(initialValue = null, now / 60_000) {
        value = withContext(Dispatchers.Default) {
            PrayerAlarmScheduler.upcoming(context, now).filter { it.prayerId != "Sunrise" }.minByOrNull { it.atMillis }
        }
    }
    val en = com.example.ui.i18n.isEnglishUi()
    val cityName by produceState(initialValue = "", en) {
        value = withContext(Dispatchers.Default) {
            val city = PrayerAlarmScheduler.activeCity(context)
            (if (en) city.name else city.nameUrdu).substringBefore(" (")
        }
    }

    val greeting = when (Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)) {
        in 4..11 -> if (en) "Good morning" else "صبح بخیر"
        in 12..15 -> if (en) "Good afternoon" else "دوپہر بخیر"
        in 16..19 -> if (en) "Good evening" else "شام بخیر"
        else -> if (en) "Good night" else "شب بخیر"
    }

    Surface(
        onClick = onOpenPrayerTimes,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, HeroGold.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth().testTag("home_hero_card")
    ) {
        Box(
            modifier = Modifier.background(
                Brush.linearGradient(listOf(HeroGreen, HeroDeep))
            )
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                // Row 1: Bismillah + Mushaf shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        onClick = onOpenMushaf,
                        shape = RoundedCornerShape(12.dp),
                        color = HeroGold,
                        modifier = Modifier.testTag("home_hero_mushaf_button")
                    ) {
                        Text(
                            if (en) "📖 Mushaf" else "📖 مصحف",
                            color = HeroDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontFamily = com.example.ui.i18n.urduFont()
                        )
                    }
                    Text(
                        "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                        style = TextStyle(fontFamily = AlQuranIndoPakFontFamily, fontSize = 20.sp, textDirection = TextDirection.Rtl),
                        color = HeroGold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Row 2: greeting + dates
                Text(
                    if (en) "Assalamu Alaikum • $greeting" else "السلام علیکم • $greeting",
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(),
                    fontFamily = com.example.ui.i18n.urduFont()
                )
                // Tap the date → Hijri calendar (feature #21)
                // (Urdu and English dates are separate Texts so the bidi algorithm cannot mix them up)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCalendar)
                        .testTag("home_hijri_date"),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(gregorianDate, color = HeroGoldSoft.copy(alpha = 0.9f), fontSize = 12.5.sp)
                    Text("  •  ", color = HeroGoldSoft.copy(alpha = 0.6f), fontSize = 12.5.sp)
                    Text(hijriDate, color = HeroGoldSoft.copy(alpha = 0.9f), fontSize = 12.5.sp, fontFamily = com.example.ui.i18n.urduFont())
                    Text(" 📅", fontSize = 12.sp)
                }

                Spacer(Modifier.height(12.dp))

                // Row 3: next prayer + countdown
                val n = next
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(0.8.dp, HeroGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                n?.let { remainingText(it.atMillis - now, en) } ?: "—",
                                color = HeroGold, fontWeight = FontWeight.Bold, fontSize = 15.sp
                            )
                            Text(if (en) "left" else "باقی", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, fontFamily = com.example.ui.i18n.urduFont())
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(
                                if (en) n?.let { "Next prayer: ${it.prayerId}" } ?: "Prayer times"
                                else n?.let { "اگلی نماز: ${it.nameUrdu}" } ?: "نماز کے اوقات",
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                                fontFamily = com.example.ui.i18n.urduFont()
                            )
                            Text(
                                listOfNotNull(n?.timeFormatted, cityName.takeIf { it.isNotBlank() }).joinToString(" • "),
                                fontFamily = com.example.ui.i18n.urduFont(),
                                color = HeroGoldSoft, fontSize = 12.sp,
                                maxLines = 1, // long city names wrapped and made the card taller
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("🕌", fontSize = 26.sp)
                    }
                }
            }
        }
    }
}

/** "2 گھنٹے 15 منٹ" / "15 منٹ" / "ابھی" (English interface: "2h 15m" / "15 min" / "now") */
internal fun remainingText(millis: Long, en: Boolean = false): String {
    val totalMin = (millis / 60_000L).coerceAtLeast(0)
    val h = totalMin / 60
    val m = totalMin % 60
    if (en) {
        return when {
            totalMin < 1 -> "now"
            h == 0L -> "$m min"
            m == 0L -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }
    return when {
        totalMin < 1 -> "ابھی"
        h == 0L -> "$m منٹ"
        m == 0L -> "$h گھنٹے"
        else -> "$h گھنٹے $m منٹ"
    }
}
