package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.IbadatColors
import com.example.ui.components.IbadatTopBar
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.i18n.hasRtlScript
import com.example.util.HijriDates
import com.example.util.HijriDates.HDate

private val WEEKDAYS_UR = listOf("اتوار", "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ")
private val WEEKDAYS_EN = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val GREG_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

internal fun gregorianLabel(epochDay: Long): String {
    val (y, m, d) = HijriDates.gregorianOf(epochDay)
    return "$d ${GREG_MONTHS[m - 1]} $y"
}

/** Feature #21: Hijri month view with Gregorian dates, important days and the moon-sighting adjustment. */
@Composable
fun HijriCalendarScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val en = com.example.ui.i18n.isEnglishUi()
    val weekdays = if (en) WEEKDAYS_EN else WEEKDAYS_UR
    var adjust by remember { mutableIntStateOf(HijriDates.adjustment(context)) }
    val todayEpoch = remember { HijriDates.todayEpochDay() }
    val todayH = remember(adjust) { HijriDates.fromEpochDay(todayEpoch, adjust) }

    var viewYear by remember(adjust) { mutableIntStateOf(todayH.year) }
    var viewMonth by remember(adjust) { mutableIntStateOf(todayH.month) }
    var selected by remember { mutableLongStateOf(todayEpoch) }

    val firstDay = remember(viewYear, viewMonth, adjust) { HijriDates.toEpochDay(HDate(viewYear, viewMonth, 1), adjust) }
    val monthLen = remember(viewYear, viewMonth, adjust) { HijriDates.monthLength(viewYear, viewMonth, adjust) }
    val upcoming = remember(adjust) { HijriDates.upcoming(todayEpoch, adjust, count = 7) }
    val daysToRamadan = remember(adjust) { HijriDates.daysUntilRamadan(todayEpoch, adjust) }

    fun shiftMonth(delta: Int) {
        var m = viewMonth + delta
        var y = viewYear
        if (m < 1) { m = 12; y-- }
        if (m > 12) { m = 1; y++ }
        viewMonth = m; viewYear = y
    }

    Column(modifier = Modifier.fillMaxSize().background(IbadatColors.Cream)) {
        IbadatTopBar(
            titleUr = com.example.ui.i18n.tr("اسلامی کیلنڈر • Hijri Calendar", "Hijri Calendar"),
            subtitle = "Today • ${gregorianLabel(todayEpoch)}",
            onBack = onNavigateBack,
            backTag = "hijri_back_button"
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("hijri_calendar_list"),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ── month header ──
            item(key = "month_header") {
                Surface(shape = RoundedCornerShape(14.dp), color = IbadatColors.EmeraldDark) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Urdu reads right-to-left, so the left arrow goes forward; in English it goes back
                        MonthArrow("‹", if (en) "hijri_prev_month" else "hijri_next_month") { shiftMonth(if (en) -1 else 1) }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (en) "${HijriDates.MONTHS_EN[viewMonth - 1]} $viewYear AH" else "${HijriDates.MONTHS_UR[viewMonth - 1]} ${viewYear}ھ",
                                color = IbadatColors.GoldBright,
                                fontFamily = if (en) null else JameelNooriNastaleeqFontFamily,
                                fontSize = if (en) 17.sp else 19.sp,
                                lineHeight = 26.sp,
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                            if (firstDay != null) {
                                Text(
                                    "${gregorianLabel(firstDay)} – ${gregorianLabel(firstDay + monthLen - 1)}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                        MonthArrow("›", if (en) "hijri_next_month" else "hijri_prev_month") { shiftMonth(if (en) 1 else -1) }
                    }
                }
            }

            // ── grid ──
            item(key = "grid") {
                // Urdu: Sunday on the right (right-to-left week); English: Sunday on the left
                CompositionLocalProvider(LocalLayoutDirection provides if (en) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = IbadatColors.Ivory,
                        border = BorderStroke(0.8.dp, IbadatColors.Gold.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            Row(Modifier.fillMaxWidth()) {
                                weekdays.forEachIndexed { i, w ->
                                    Text(
                                        w,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (i == 5) IbadatColors.EmeraldLight else IbadatColors.Muted
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            if (firstDay != null) {
                                val lead = HijriDates.dayOfWeek(firstDay) - 1
                                val cells = lead + monthLen
                                val rows = (cells + 6) / 7
                                for (r in 0 until rows) {
                                    Row(Modifier.fillMaxWidth()) {
                                        for (c in 0 until 7) {
                                            val dayNum = r * 7 + c - lead + 1
                                            Box(modifier = Modifier.weight(1f).padding(1.5.dp)) {
                                                if (dayNum in 1..monthLen) {
                                                    val epoch = firstDay + dayNum - 1
                                                    DayCell(
                                                        hijri = HDate(viewYear, viewMonth, dayNum),
                                                        epochDay = epoch,
                                                        isToday = epoch == todayEpoch,
                                                        isSelected = epoch == selected,
                                                        isFriday = c == 5,
                                                        onClick = { selected = epoch }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── selected day ──
            item(key = "selected") {
                val h = HijriDates.fromEpochDay(selected, adjust)
                val events = HijriDates.eventsOn(h)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, IbadatColors.EmeraldLight.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        UrduLine("${weekdays[HijriDates.dayOfWeek(selected) - 1]}${if (en) ", " else "، "}${HijriDates.format(h, en)}", 15, IbadatColors.EmeraldDark, bold = true)
                        Text(gregorianLabel(selected), fontSize = 11.sp, color = IbadatColors.Muted)
                        events.forEach { e ->
                            Spacer(Modifier.height(4.dp))
                            UrduLine("✦ ${e.title(en)}", 14, Color(0xFF92400E), bold = true)
                            UrduLine(e.note(en), 12, IbadatColors.Ink)
                        }
                        if (HijriDates.isAyyamulBeed(h)) {
                            Spacer(Modifier.height(4.dp))
                            UrduLine(com.example.ui.i18n.tr("ایامِ بیض (۱۳، ۱۴، ۱۵) — ان دنوں کے روزے سنت ہیں", "White days (13, 14, 15) — fasting on them is sunnah"), 12, IbadatColors.EmeraldLight)
                        }
                    }
                }
            }

            // ── Ramadan countdown ──
            if (daysToRamadan > 0) {
                item(key = "ramadan_countdown") {
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF0B3B2A)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$daysToRamadan", color = IbadatColors.GoldBright, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                UrduLine(com.example.ui.i18n.tr("🌙 رمضان المبارک آنے میں دن باقی", "🌙 days until Ramadan"), 14, IbadatColors.GoldBright, bold = true)
                                Text(
                                    "≈ ${gregorianLabel(todayEpoch + daysToRamadan)}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // ── upcoming ──
            item(key = "upcoming_title") {
                UrduLine(com.example.ui.i18n.tr("آنے والے اہم دن", "Upcoming important days"), 15, IbadatColors.EmeraldDark, bold = true, modifier = Modifier.fillMaxWidth())
            }
            upcoming.forEach { u ->
                item(key = "up_${u.hijri.year}_${u.event.month}_${u.event.day}") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth().clickable {
                            selected = u.epochDay; viewYear = u.hijri.year; viewMonth = u.hijri.month
                        }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(8.dp), color = if (u.daysLeft == 0L) IbadatColors.Gold else IbadatColors.Cream) {
                                Text(
                                    if (u.daysLeft == 0L) com.example.ui.i18n.tr("آج", "Today") else com.example.ui.i18n.tr("${u.daysLeft} دن", "${u.daysLeft} days"),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IbadatColors.EmeraldDark
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                UrduLine(u.event.title(en), 14, IbadatColors.Ink, bold = true)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(gregorianLabel(u.epochDay), fontSize = 10.sp, color = IbadatColors.Muted)
                                    Text("  •  ", fontSize = 10.sp, color = IbadatColors.Muted)
                                    Text(HijriDates.format(u.hijri, en), fontSize = 11.sp, color = IbadatColors.Muted)
                                }
                            }
                        }
                    }
                }
            }

            // ── moon-sighting adjustment ──
            item(key = "adjust") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, IbadatColors.Gold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        UrduLine(com.example.ui.i18n.tr("چاند کے مطابق تاریخ درست کریں", "Adjust the date to the moon sighting"), 14, IbadatColors.EmeraldDark, bold = true)
                        UrduLine(
                            com.example.ui.i18n.tr(
                                "یہ تاریخ ام القریٰ (مکہ) کے حساب سے ہے۔ پاکستان میں چاند اکثر ایک دن بعد نظر آتا ہے — اگر آپ کی مقامی تاریخ مختلف ہو تو یہاں درست کر لیں۔",
                                "Dates follow the Umm al-Qura (Makkah) calendar. In Pakistan the moon is often seen a day later — if your local date differs, adjust it here."
                            ),
                            11, IbadatColors.Muted
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (v in -2..2) {
                                val on = v == adjust
                                Surface(
                                    onClick = {
                                        HijriDates.setAdjustment(context, v)
                                        // Ramadan sehri/iftar reminders depend on the Hijri date
                                        com.example.notifications.DailyReminderScheduler.scheduleAll(context)
                                        adjust = v
                                        selected = todayEpoch
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (on) IbadatColors.EmeraldDark else IbadatColors.Cream,
                                    modifier = Modifier.testTag("hijri_adjust_$v")
                                ) {
                                    Text(
                                        if (v > 0) "+$v" else "$v",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        color = if (on) IbadatColors.GoldBright else IbadatColors.Ink,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item(key = "bottom_space") { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun MonthArrow(symbol: String, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.10f),
        border = BorderStroke(0.8.dp, IbadatColors.Gold.copy(alpha = 0.6f)),
        modifier = Modifier.size(36.dp).testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, color = IbadatColors.GoldBright, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DayCell(
    hijri: HDate,
    epochDay: Long,
    isToday: Boolean,
    isSelected: Boolean,
    isFriday: Boolean,
    onClick: () -> Unit
) {
    val hasEvent = HijriDates.eventsOn(hijri).isNotEmpty()
    val beed = HijriDates.isAyyamulBeed(hijri)
    val bg = when {
        isToday -> IbadatColors.Gold
        beed -> Color(0xFFE7F5EC)
        isFriday -> Color(0xFFF3F8F4)
        else -> Color.Transparent
    }
    val (_, gm, gd) = HijriDates.gregorianOf(epochDay)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .then(if (isSelected) Modifier.border(1.6.dp, IbadatColors.EmeraldDark, RoundedCornerShape(9.dp)) else Modifier)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "${hijri.day}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (isToday) IbadatColors.EmeraldDark else IbadatColors.Ink
        )
        Text(
            if (gd == 1 || hijri.day == 1) "$gd ${GREG_MONTHS[gm - 1]}" else "$gd",
            fontSize = 8.5.sp,
            color = if (isToday) IbadatColors.EmeraldDark else IbadatColors.Muted,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(if (hasEvent) Color(0xFFB45309) else Color.Transparent)
        )
    }
}

@Composable
internal fun UrduLine(
    text: String,
    size: Int,
    color: Color,
    bold: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Urdu: Nastaleeq, right-to-left, right-aligned. English (feature #31): normal font, left-to-right.
    val rtl = text.hasRtlScript()
    Text(
        text = text,
        modifier = modifier,
        fontFamily = if (rtl) JameelNooriNastaleeqFontFamily else null,
        fontSize = size.sp,
        lineHeight = (size * if (rtl) 1.55f else 1.3f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        // Right, not End: with right-to-left text "End" means the LEFT edge
        textAlign = if (rtl) TextAlign.Right else TextAlign.Start,
        style = androidx.compose.ui.text.TextStyle(
            textDirection = if (rtl) androidx.compose.ui.text.style.TextDirection.Rtl else androidx.compose.ui.text.style.TextDirection.Ltr
        )
    )
}
