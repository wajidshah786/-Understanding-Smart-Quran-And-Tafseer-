package com.example.ui.components

import com.example.ui.i18n.hasRtlScript
import com.example.ui.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.TasbeehHistory
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import com.example.util.HijriDates

/**
 * Feature #22: today / this week / streak / best day, a 7- or 30-day bar chart and the total
 * for each dhikr. [dhikrLabels] maps the stored dhikr key (English name) to its Arabic text.
 */
@Composable
fun TasbeehHistoryDialog(dhikrLabels: Map<String, String>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val today = remember { HijriDates.todayEpochDay() }
    var range by remember { mutableIntStateOf(7) }
    val days = remember(range) { TasbeehHistory.lastDays(context, range, today) }
    val week = remember { TasbeehHistory.lastDays(context, 7, today).sumOf { it.second } }
    val streak = remember { TasbeehHistory.streak(context, today) }
    val best = remember { TasbeehHistory.bestDay(context) }
    val perDhikr = remember { TasbeehHistory.perDhikr(context) }
    val todayCount = days.last().second

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = IbadatColors.Ivory, modifier = Modifier.testTag("tasbeeh_history_dialog")) {
            Column(
                modifier = Modifier
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Label(tr("📊 ذکر کی تاریخ", "📊 Dhikr history"), 17, IbadatColors.EmeraldDark, bold = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Stat(tr("بہترین دن", "Best day"), best?.second?.toString() ?: "—", Modifier.weight(1f))
                    Stat(tr("🔥 لگاتار دن", "🔥 Streak"), "$streak", Modifier.weight(1f))
                    Stat(tr("7 دن", "7 days"), "$week", Modifier.weight(1f))
                    Stat(tr("آج", "Today"), "$todayCount", Modifier.weight(1f))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 7).forEach { r ->
                        Surface(
                            onClick = { range = r },
                            shape = RoundedCornerShape(8.dp),
                            color = if (range == r) IbadatColors.EmeraldDark else IbadatColors.Cream,
                            modifier = Modifier.testTag("tasbeeh_range_$r")
                        ) {
                            Label(
                                tr("$r دن", "$r days"), 12, if (range == r) IbadatColors.GoldBright else IbadatColors.Ink, bold = true,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Label(tr("روزانہ ذکر", "Daily dhikr"), 14, IbadatColors.EmeraldDark, bold = true)
                }

                BarChart(days, today, showValues = range == 7)

                if (perDhikr.isNotEmpty()) {
                    Label(tr("ہر ذکر کی کل تعداد", "Total for each dhikr"), 14, IbadatColors.EmeraldDark, bold = true, modifier = Modifier.fillMaxWidth())
                    perDhikr.forEach { (key, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("%,d".format(n), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = IbadatColors.EmeraldDark)
                            Spacer(Modifier.weight(1f))
                            Text(
                                dhikrLabels[key] ?: key,
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 17.sp,
                                color = IbadatColors.Ink,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Label(tr("ابھی کوئی ذکر محفوظ نہیں — تسبیح پڑھیں تو یہاں روزانہ کا ریکارڈ بنے گا", "No dhikr saved yet — count with the tasbeeh and your daily record appears here"), 12, IbadatColors.Muted, modifier = Modifier.fillMaxWidth())
                }

                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(tr("بند کریں", "Close"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            }
        }
    }
}

@Composable
private fun BarChart(days: List<Pair<Long, Int>>, today: Long, showValues: Boolean) {
    val max = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val density = LocalDensity.current
    val labelPx = with(density) { 9.sp.toPx() }
    val valuePx = with(density) { 9.5.sp.toPx() }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(0.8.dp, IbadatColors.Gold.copy(alpha = 0.4f))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .testTag("tasbeeh_chart")
        ) {
            val n = days.size
            val bottomPad = labelPx * 1.6f
            val topPad = if (showValues) valuePx * 1.5f else 4f
            val chartH = size.height - bottomPad - topPad
            val slot = size.width / n
            val barW = slot * if (n <= 7) 0.55f else 0.7f
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
            }
            // Oldest day on the left, today on the right (gold)
            days.forEachIndexed { i, (day, v) ->
                val cx = slot * i + slot / 2f
                val h = if (v == 0) 2f else (v.toFloat() / max) * chartH
                val isToday = day == today
                drawRoundRect(
                    color = when {
                        isToday -> IbadatColors.Gold
                        v == 0 -> Color(0xFFE5E7EB)
                        else -> IbadatColors.EmeraldLight
                    },
                    topLeft = Offset(cx - barW / 2f, topPad + chartH - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 4f, barW / 4f)
                )
                val (_, _, dom) = HijriDates.gregorianOf(day)
                // 30-day view: every 5th day and today, so the labels never overlap
                val showLabel = n <= 7 || (n - 1 - i) % 5 == 0
                if (showLabel) {
                    paint.textSize = labelPx
                    paint.color = if (isToday) 0xFF92400E.toInt() else 0xFF6B7280.toInt()
                    paint.isFakeBoldText = isToday
                    drawContext.canvas.nativeCanvas.drawText("$dom", cx, size.height - labelPx * 0.3f, paint)
                }
                if (showValues && v > 0) {
                    paint.textSize = valuePx
                    paint.color = 0xFF052417.toInt()
                    paint.isFakeBoldText = true
                    drawContext.canvas.nativeCanvas.drawText("$v", cx, topPad + chartH - h - valuePx * 0.4f, paint)
                }
            }
        }
    }
}

@Composable
private fun Stat(title: String, value: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = IbadatColors.EmeraldDark, modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = IbadatColors.GoldBright, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
            Label(title, 10, Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun Label(text: String, size: Int, color: Color, bold: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = if (text.hasRtlScript()) JameelNooriNastaleeqFontFamily else null,
        fontSize = size.sp,
        lineHeight = (size * 1.45f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        textAlign = if (text.hasRtlScript()) TextAlign.Right else TextAlign.Start,
        maxLines = 2,
        style = TextStyle(textDirection = if (text.hasRtlScript()) TextDirection.Rtl else TextDirection.Ltr)
    )
}
