package com.example.ui.components

import com.example.ui.i18n.hasRtlScript
import com.example.ui.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.notifications.RamadanMode
import com.example.notifications.RamadanMode.Roza
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import kotlinx.coroutines.delay

private val RGold = Color(0xFFFFE082)
private val RGoldDim = Color(0xFFE9D9A6)
private val RDark = Color(0xFF07291C)
private val RMid = Color(0xFF0E4A31)
private val RTile = Color.White.copy(alpha = 0.08f)

private fun hm(ms: Long, en: Boolean): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0)
    val h = totalMin / 60
    val m = totalMin % 60
    return if (en) {
        if (h > 0) "${h}h ${m}m" else "${m} min"
    } else {
        if (h > 0) "$h گھنٹے $m منٹ" else "$m منٹ"
    }
}

/**
 * Feature #20: shown on Home during Ramadan (and as a short notice in the 10 days before it):
 * roza number, sehri / iftar times with a live countdown, today's roza record, iftar duas
 * and the reminder switches.
 */
@Composable
fun RamadanHomeCard(state: RamadanMode.CardState, onOpenCalendar: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val en = com.example.ui.i18n.isEnglishUi()
    if (state.mode == RamadanMode.CardMode.HIDDEN) return

    if (state.mode == RamadanMode.CardMode.UPCOMING) {
        Surface(
            onClick = onOpenCalendar,
            shape = RoundedCornerShape(16.dp),
            color = RDark,
            border = BorderStroke(1.dp, RGold.copy(alpha = 0.5f)),
            modifier = modifier.fillMaxWidth().testTag("ramadan_upcoming_card")
        ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${state.daysLeft}", color = RGold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.padding(start = 10.dp))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Urdu(tr("🌙 رمضان المبارک ${state.hijriYear}ھ آنے میں دن باقی", "🌙 days until Ramadan ${state.hijriYear} AH"), 14, RGold, bold = true)
                    Urdu(tr("سحری و افطار کی یاد دہانیاں رمضان میں خود بخود چلیں گی", "Sehri and iftar reminders start by themselves in Ramadan"), 11, RGoldDim)
                }
            }
        }
        return
    }

    // ── ACTIVE ──
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val today = remember(now / 600_000L) { RamadanMode.timesForDay(context, now) }
    val tomorrow = remember(now / 600_000L) { RamadanMode.timesForDay(context, now + 86_400_000L) }
    var todayRoza by remember(state.hijriYear, state.rozaNumber) {
        mutableStateOf(RamadanMode.roza(context, state.hijriYear, state.rozaNumber))
    }
    var kept by remember(state.hijriYear) { mutableIntStateOf(RamadanMode.count(context, state.hijriYear, Roza.KEPT)) }
    var missed by remember(state.hijriYear) { mutableIntStateOf(RamadanMode.count(context, state.hijriYear, Roza.MISSED)) }
    var showDuas by remember { mutableStateOf(false) }
    var showRecord by remember { mutableStateOf(false) }
    var sehriOn by remember { mutableStateOf(RamadanMode.isSehriReminderOn(context)) }
    var iftarOn by remember { mutableStateOf(RamadanMode.isIftarReminderOn(context)) }
    var sehriMin by remember { mutableIntStateOf(RamadanMode.sehriMinutesBefore(context)) }

    fun refreshCounts() {
        kept = RamadanMode.count(context, state.hijriYear, Roza.KEPT)
        missed = RamadanMode.count(context, state.hijriYear, Roza.MISSED)
        todayRoza = RamadanMode.roza(context, state.hijriYear, state.rozaNumber)
    }

    // Chips keep a 36 dp touch area instead of Material's 48 dp, so the card has no empty bands
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 36.dp
    ) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RDark,
        border = BorderStroke(1.dp, RGold.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth().testTag("ramadan_card")
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(RMid, RDark)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(10.dp), color = RGold) {
                    Urdu(tr("روزہ ${state.rozaNumber}", "Fast ${state.rozaNumber}"), 13, RDark, bold = true, modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp))
                }
                Spacer(Modifier.weight(1f))
                Urdu(tr("🌙 رمضان المبارک ${state.hijriYear}ھ", "🌙 Ramadan ${state.hijriYear} AH"), 16, RGold, bold = true)
            }

            // Sehri / iftar tiles + countdown
            if (today != null) {
                val sehriPassed = now >= today.sehriEnd
                val iftarPassed = now >= today.iftar
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeTile(tr("🌇 افطار", "🌇 Iftar"), today.iftarText, highlight = sehriPassed && !iftarPassed, modifier = Modifier.weight(1f))
                    TimeTile(
                        if (sehriPassed) tr("🌙 کل سحری ختم", "🌙 Sehri ends tomorrow") else tr("🌙 سحری ختم", "🌙 Sehri ends"),
                        if (sehriPassed) tomorrow?.sehriText ?: "—" else today.sehriText,
                        highlight = !sehriPassed || iftarPassed,
                        modifier = Modifier.weight(1f)
                    )
                }
                val line = when {
                    !sehriPassed -> if (en) "Sehri ends in ${hm(today.sehriEnd - now, true)}" else "سحری ختم ہونے میں ${hm(today.sehriEnd - now, false)} باقی"
                    !iftarPassed -> if (en) "Iftar in ${hm(today.iftar - now, true)}" else "افطار میں ${hm(today.iftar - now, false)} باقی"
                    tomorrow != null -> if (en) "Next sehri ends in ${hm(tomorrow.sehriEnd - now, true)}" else "اگلی سحری ختم ہونے میں ${hm(tomorrow.sehriEnd - now, false)} باقی"
                    else -> ""
                }
                if (line.isNotEmpty()) Urdu(line, 13, Color.White, bold = true, modifier = Modifier.fillMaxWidth())
            }

            // Today's roza record
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(tr("✗ قضا ہوا", "✗ Missed"), todayRoza == Roza.MISSED, "roza_missed_chip") {
                    val r = if (todayRoza == Roza.MISSED) Roza.NONE else Roza.MISSED
                    RamadanMode.setRoza(context, state.hijriYear, state.rozaNumber, r); refreshCounts()
                }
                Chip(tr("✓ رکھا", "✓ Kept"), todayRoza == Roza.KEPT, "roza_kept_chip") {
                    val r = if (todayRoza == Roza.KEPT) Roza.NONE else Roza.KEPT
                    RamadanMode.setRoza(context, state.hijriYear, state.rozaNumber, r); refreshCounts()
                }
                Spacer(Modifier.weight(1f))
                Urdu(tr("آج کا روزہ:", "Today's fast:"), 13, RGoldDim, lineFactor = 1.3f)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Chip(tr("📅 پورا ریکارڈ", "📅 Full record"), false, "roza_record_chip") { showRecord = true }
                Spacer(Modifier.weight(1f))
                Urdu(tr("رکھے: $kept  •  قضا: $missed", "Kept: $kept  •  missed: $missed"), 12, RGoldDim, lineFactor = 1.3f)
            }

            // Reminders
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(if (iftarOn) tr("🔔 افطار", "🔔 Iftar") else tr("🔕 افطار", "🔕 Iftar"), iftarOn, "iftar_reminder_chip") {
                    iftarOn = !iftarOn; RamadanMode.setIftarReminder(context, iftarOn)
                }
                Chip(if (sehriOn) tr("🔔 سحری", "🔔 Sehri") else tr("🔕 سحری", "🔕 Sehri"), sehriOn, "sehri_reminder_chip") {
                    sehriOn = !sehriOn; RamadanMode.setSehriReminder(context, sehriOn)
                }
                if (sehriOn) {
                    Chip(tr("$sehriMin منٹ پہلے", "$sehriMin min before"), false, "sehri_minutes_chip") {
                        val opts = RamadanMode.SEHRI_MINUTE_OPTIONS
                        sehriMin = opts[(opts.indexOf(sehriMin) + 1) % opts.size]
                        RamadanMode.setSehriMinutes(context, sehriMin)
                    }
                }
                Spacer(Modifier.weight(1f))
                Chip(if (showDuas) tr("دعا ▲", "Dua ▲") else tr("افطار کی دعا ▼", "Iftar dua ▼"), showDuas, "iftar_dua_chip") { showDuas = !showDuas }
            }

            if (showDuas) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (RamadanMode.IFTAR_DUAS + RamadanMode.SEHRI_HADITH).forEachIndexed { i, d ->
                        Surface(shape = RoundedCornerShape(12.dp), color = RTile) {
                            Column(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.End) {
                                if (i == RamadanMode.IFTAR_DUAS.size) Urdu(tr("سحری کے بارے میں حدیث", "Hadith about sehri"), 11, RGoldDim)
                                Text(
                                    d.arabic,
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 19.sp,
                                    lineHeight = 32.sp,
                                    color = RGold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Urdu(if (en) d.english else d.urdu, 12, Color.White)
                                Urdu(if (en) "— ${d.refEn}" else "— ${d.ref}", 10, RGoldDim)
                            }
                        }
                    }
                }
            }
        }
    }

    }

    if (showRecord) {
        RozaRecordDialog(state.hijriYear, onDismiss = { showRecord = false; refreshCounts() })
    }
}

@Composable
private fun TimeTile(label: String, time: String, highlight: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) RGold.copy(alpha = 0.16f) else RTile,
        border = if (highlight) BorderStroke(1.dp, RGold.copy(alpha = 0.8f)) else null,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Urdu(label, 12, RGoldDim)
            Text(time, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) RGold else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(0.8.dp, RGold.copy(alpha = 0.6f)),
        modifier = Modifier.testTag(tag)
    ) {
        Urdu(
            text, 12, if (selected) RDark else RGold, bold = true,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 1.dp),
            lineFactor = 1.3f
        )
    }
}

/** 30 days; tap a day to cycle: empty → ✓ kept → ✗ missed (qaza) → empty. */
@Composable
private fun RozaRecordDialog(year: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("ٹھیک ہے", "OK"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) } },
        title = { Urdu(tr("روزوں کا ریکارڈ • رمضان ${year}ھ", "Fasting record • Ramadan $year AH"), 16, Color(0xFF052417), bold = true, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Urdu(tr("دن پر ٹیپ کریں: ✓ رکھا → ✗ قضا → خالی", "Tap a day: ✓ kept → ✗ missed → empty"), 12, Color(0xFF6B7280), modifier = Modifier.fillMaxWidth())
                key(version) {
                    (1..30).chunked(6).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            row.forEach { day ->
                                val r = RamadanMode.roza(context, year, day)
                                Surface(
                                    onClick = {
                                        val next = Roza.entries[(r.ordinal + 1) % Roza.entries.size]
                                        RamadanMode.setRoza(context, year, day, next)
                                        version++
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = when (r) {
                                        Roza.KEPT -> Color(0xFF065F46)
                                        Roza.MISSED -> Color(0xFFB91C1C)
                                        Roza.NONE -> Color(0xFFF3F4F6)
                                    },
                                    modifier = Modifier.weight(1f).aspectRatio(1f).testTag("roza_day_$day")
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Text(
                                            "$day",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (r == Roza.NONE) Color(0xFF1F2937) else Color.White
                                        )
                                        if (r != Roza.NONE) {
                                            Text(if (r == Roza.KEPT) "✓" else "✗", fontSize = 10.sp, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Urdu(tr("قضا روزے \"قضا نمازیں\" والے صفحے میں بھی گنے جاتے ہیں", "Missed fasts are also counted on the Qaza page"), 11, Color(0xFF6B7280), modifier = Modifier.fillMaxWidth())
            }
        }
    )
}

@Composable
private fun Urdu(
    text: String,
    size: Int,
    color: Color,
    bold: Boolean = false,
    modifier: Modifier = Modifier,
    lineFactor: Float = 1.6f
) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = if (text.hasRtlScript()) JameelNooriNastaleeqFontFamily else null,
        fontSize = size.sp,
        lineHeight = (size * lineFactor).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        // Right, not End: with right-to-left text "End" means the LEFT edge
        textAlign = if (text.hasRtlScript()) TextAlign.Right else TextAlign.Start,
        style = TextStyle(textDirection = if (text.hasRtlScript()) TextDirection.Rtl else TextDirection.Ltr)
    )
}
