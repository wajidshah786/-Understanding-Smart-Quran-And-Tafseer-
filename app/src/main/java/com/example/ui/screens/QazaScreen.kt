package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QazaStore
import com.example.notifications.RamadanMode
import com.example.ui.components.IbadatColors
import com.example.ui.components.IbadatTopBar

private const val ROZA_ID = "roza"

/** Feature #19: qaza namaz (and roza) count, "ادا کی" button, calculator and a daily plan. */
@Composable
fun QazaScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val en = com.example.ui.i18n.isEnglishUi()
    // Bumped after every change so the counts below are read again from the store
    var version by remember { mutableIntStateOf(0) }
    val prayers = remember { QazaStore.prayersFor(context) }
    var editId by remember { mutableStateOf<String?>(null) }
    var showReset by remember { mutableStateOf(false) }
    var calcYears by remember { mutableIntStateOf(0) }
    var calcMonths by remember { mutableIntStateOf(0) }
    var calcFasts by remember { mutableStateOf(true) }
    var confirmCalc by remember { mutableStateOf(false) }

    val today = remember { com.example.util.HijriDates.todayEpochDay() }
    val total = remember(version) { QazaStore.totalRemaining(context) }
    val doneToday = remember(version) { QazaStore.doneOn(context, today) }
    val doneAll = remember(version) { QazaStore.totalDone(context) }
    val target = remember(version) { QazaStore.dailyTarget(context) }
    val days = remember(version) { QazaStore.daysToFinish(context) }

    Column(modifier = Modifier.fillMaxSize().background(IbadatColors.Cream)) {
        IbadatTopBar(
            titleUr = com.example.ui.i18n.tr("قضا نمازیں • Qaza Tracker", "Qaza Tracker"),
            subtitle = "Missed prayers & fasts — saved only on this phone",
            onBack = onNavigateBack,
            backTag = "qaza_back_button"
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("qaza_list"),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // ── summary ──
            item(key = "summary") {
                Surface(shape = RoundedCornerShape(16.dp), color = IbadatColors.EmeraldDark) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "%,d".format(total),
                                color = IbadatColors.GoldBright,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("qaza_total")
                            )
                            Spacer(Modifier.weight(1f))
                            UrduLine(com.example.ui.i18n.tr("کل باقی قضا نمازیں", "Qaza prayers remaining"), 16, IbadatColors.GoldBright, bold = true)
                        }
                        UrduLine(com.example.ui.i18n.tr("آج ادا کیں: $doneToday  •  اب تک ادا: $doneAll", "Prayed today: $doneToday  •  all time: $doneAll"), 12, Color.White)
                        if (total > 0) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(1, 2, 3, 5).forEach { n ->
                                    Surface(
                                        onClick = { QazaStore.setDailyTarget(context, n); version++ },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (n == target) IbadatColors.GoldBright else Color.White.copy(alpha = 0.1f),
                                        modifier = Modifier.testTag("qaza_target_$n")
                                    ) {
                                        Text(
                                            "$n",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                            color = if (n == target) IbadatColors.EmeraldDark else IbadatColors.GoldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                UrduLine(com.example.ui.i18n.tr("روزانہ ہر نماز کی:", "Per prayer each day:"), 12, IbadatColors.GoldBright)
                            }
                            UrduLine(com.example.ui.i18n.tr("اس رفتار سے تقریباً ${QazaStore.durationUr(days)} میں مکمل", "At this pace: about ${QazaStore.durationEn(days)}"), 13, Color.White, bold = true)
                        }
                    }
                }
            }

            // ── one row per prayer ──
            prayers.forEach { pr ->
                item(key = "row_${pr.id}") {
                    val n = remember(version) { QazaStore.remaining(context, pr.id) }
                    QazaRow(
                        id = pr.id,
                        nameUr = if (en) pr.nameEn else pr.nameUr,
                        noteUr = if (en) pr.noteEn else pr.noteUr,
                        count = n,
                        onPrayed = {
                            if (QazaStore.markPrayed(context, pr.id)) {
                                version++
                                Toast.makeText(context, if (en) "One ${pr.nameEn} qaza prayed — may Allah accept it" else "${pr.nameUr} کی ایک قضا ادا — اللہ قبول فرمائے", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onPlus = { QazaStore.add(context, pr.id, 1); version++ },
                        onMinus = { QazaStore.add(context, pr.id, -1); version++ },
                        onEdit = { editId = pr.id }
                    )
                }
            }

            // ── fasts ──
            item(key = "row_roza") {
                val n = remember(version) { QazaStore.rozaRemaining(context) }
                val fromRamadan = remember(version) { RamadanMode.allMissed(context) }
                QazaRow(
                    id = ROZA_ID,
                    nameUr = com.example.ui.i18n.tr("روزے", "Fasts"),
                    noteUr = if (fromRamadan > 0) com.example.ui.i18n.tr("رمضان ریکارڈ سے: $fromRamadan", "From Ramadan record: $fromRamadan") else "",
                    count = n,
                    doneLabel = com.example.ui.i18n.tr("✓ رکھا", "✓ Kept"),
                    onPrayed = { if (QazaStore.markRozaKept(context)) version++ },
                    onPlus = { QazaStore.addRoza(context, 1); version++ },
                    onMinus = { QazaStore.addRoza(context, -1); version++ },
                    onEdit = null
                )
            }

            // ── calculator ──
            item(key = "calc") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, IbadatColors.Gold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        UrduLine(com.example.ui.i18n.tr("حساب لگائیں", "Calculate"), 15, IbadatColors.EmeraldDark, bold = true)
                        UrduLine(com.example.ui.i18n.tr("کتنے عرصے کی نمازیں قضا ہوئیں؟ (مثلاً بالغ ہونے کے بعد کے سال)", "How long were prayers missed? (e.g. years after reaching puberty)"), 12, IbadatColors.Muted)
                        Spacer(Modifier.height(4.dp))
                        Stepper(com.example.ui.i18n.tr("سال", "Years"), calcYears, 0..60, "calc_years") { calcYears = it }
                        Stepper(com.example.ui.i18n.tr("ماہ", "Months"), calcMonths, 0..11, "calc_months") { calcMonths = it }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UrduLine(com.example.ui.i18n.tr("ہر سال کے رمضان کے 30 روزے بھی شامل کریں", "Also add 30 Ramadan fasts per year"), 12, IbadatColors.Ink)
                            Checkbox(checked = calcFasts, onCheckedChange = { calcFasts = it }, modifier = Modifier.testTag("calc_fasts"))
                        }
                        Surface(
                            onClick = { if (calcYears + calcMonths > 0) confirmCalc = true },
                            shape = RoundedCornerShape(10.dp),
                            color = if (calcYears + calcMonths > 0) IbadatColors.EmeraldDark else Color(0xFFD1D5DB),
                            modifier = Modifier.testTag("calc_add")
                        ) {
                            UrduLine(
                                com.example.ui.i18n.tr("+ ہر نماز میں ${calcYears * 365 + calcMonths * 30} شامل کریں", "+ Add ${calcYears * 365 + calcMonths * 30} to each prayer"),
                                13, IbadatColors.GoldBright, bold = true,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // ── guidance ──
            item(key = "note") {
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFFFF8E1)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                        UrduLine(com.example.ui.i18n.tr("رہنمائی", "Guidance"), 14, Color(0xFF92400E), bold = true)
                        UrduLine(
                            com.example.ui.i18n.tr(
                                "جب قضا نمازیں زیادہ ہوں اور دن یاد نہ ہوں تو نیت میں یوں کہا جا سکتا ہے: \"میرے ذمے جو سب سے پہلی فجر (یا ظہر وغیرہ) کی قضا ہے، وہ ادا کرتا/کرتی ہوں\"۔ مزید مسائل کے لیے کسی مستند عالم سے رجوع کریں۔",
                                "When there are many qaza prayers and the days are not remembered, one may intend: 'the first Fajr (or Dhuhr etc.) qaza that I owe'. For other questions ask a qualified scholar."
                            ),
                            12, IbadatColors.Ink
                        )
                    }
                }
            }

            item(key = "reset") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = { showReset = true }, modifier = Modifier.testTag("qaza_reset")) {
                        Text(com.example.ui.i18n.tr("سب صفر کریں", "Reset all"), color = Color(0xFFB91C1C), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                    }
                }
            }
            item(key = "bottom_space") { Spacer(Modifier.navigationBarsPadding()) }
        }
    }

    editId?.let { id ->
        var text by remember(id) { mutableStateOf(QazaStore.remaining(context, id).toString()) }
        val name = QazaStore.PRAYERS.firstOrNull { it.id == id }?.let { if (en) it.nameEn else it.nameUr }.orEmpty()
        AlertDialog(
            onDismissRequest = { editId = null },
            title = { UrduLine(com.example.ui.i18n.tr("$name — باقی قضا لکھیں", "$name — enter qaza remaining"), 15, IbadatColors.EmeraldDark, bold = true, modifier = Modifier.fillMaxWidth()) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> text = v.filter { it.isDigit() }.take(6) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.testTag("qaza_edit_field")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    QazaStore.setRemaining(context, id, text.toIntOrNull() ?: 0)
                    editId = null; version++
                }) { Text(com.example.ui.i18n.tr("محفوظ کریں", "Save"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            },
            dismissButton = { TextButton(onClick = { editId = null }) { Text(com.example.ui.i18n.tr("واپس", "Back"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) } }
        )
    }

    if (confirmCalc) {
        val perPrayer = calcYears * 365 + calcMonths * 30
        AlertDialog(
            onDismissRequest = { confirmCalc = false },
            title = { UrduLine(com.example.ui.i18n.tr("تصدیق کریں", "Confirm"), 15, IbadatColors.EmeraldDark, bold = true, modifier = Modifier.fillMaxWidth()) },
            text = {
                UrduLine(
                    if (en) {
                        "$perPrayer qaza will be added to each prayer (${prayers.joinToString(", ") { it.nameEn }})" +
                            if (calcFasts && calcYears > 0) ", and ${calcYears * 30} fasts." else "."
                    } else {
                        "ہر نماز (${prayers.joinToString("، ") { it.nameUr }}) میں $perPrayer قضا شامل ہوں گی" +
                            if (calcFasts && calcYears > 0) "، اور ${calcYears * 30} روزے۔" else "۔"
                    },
                    13, IbadatColors.Ink, modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    QazaStore.addPeriod(context, calcYears, calcMonths, calcFasts)
                    calcYears = 0; calcMonths = 0; confirmCalc = false; version++
                }, modifier = Modifier.testTag("calc_confirm")) { Text(com.example.ui.i18n.tr("شامل کریں", "Add"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            },
            dismissButton = { TextButton(onClick = { confirmCalc = false }) { Text(com.example.ui.i18n.tr("واپس", "Back"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) } }
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { UrduLine(com.example.ui.i18n.tr("سب صفر کریں؟", "Reset everything?"), 15, Color(0xFFB91C1C), bold = true, modifier = Modifier.fillMaxWidth()) },
            text = { UrduLine(com.example.ui.i18n.tr("تمام نمازوں اور ہاتھ سے لکھے روزوں کی گنتی صفر ہو جائے گی (رمضان ریکارڈ کے قضا روزے وہیں سے بدلیں)۔ یہ واپس نہیں ہو سکتا۔", "All prayer counts and hand-added fasts go back to zero (fasts from the Ramadan record are changed there). This cannot be undone."), 13, IbadatColors.Ink, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    QazaStore.resetAll(context)
                    showReset = false; version++
                }) { Text(com.example.ui.i18n.tr("ہاں، صفر کریں", "Yes, reset"), color = Color(0xFFB91C1C), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text(com.example.ui.i18n.tr("واپس", "Back"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) } }
        )
    }
}

@Composable
private fun QazaRow(
    id: String,
    nameUr: String,
    noteUr: String,
    count: Int,
    doneLabel: String = com.example.ui.i18n.tr("✓ ادا کی", "✓ Prayed"),
    onPrayed: () -> Unit,
    onPlus: () -> Unit,
    onMinus: () -> Unit,
    onEdit: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(0.8.dp, IbadatColors.EmeraldLight.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onPrayed,
                enabled = count > 0,
                shape = RoundedCornerShape(10.dp),
                color = if (count > 0) IbadatColors.EmeraldDark else Color(0xFFE5E7EB),
                modifier = Modifier.testTag("qaza_done_$id")
            ) {
                UrduLine(
                    doneLabel, 13, if (count > 0) IbadatColors.GoldBright else IbadatColors.Muted, bold = true,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            RoundBtn("−", "qaza_minus_$id", enabled = count > 0, onClick = onMinus)
            Text(
                "%,d".format(count),
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .then(if (onEdit != null) Modifier.clickable(onClick = onEdit) else Modifier)
                    .testTag("qaza_count_$id"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (count > 0) IbadatColors.Ink else IbadatColors.Muted
            )
            RoundBtn("+", "qaza_plus_$id", onClick = onPlus)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                UrduLine(nameUr, 17, IbadatColors.EmeraldDark, bold = true)
                if (noteUr.isNotEmpty()) UrduLine(noteUr, 10, IbadatColors.Muted)
            }
        }
    }
}

@Composable
private fun RoundBtn(symbol: String, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = IbadatColors.Cream,
        border = BorderStroke(0.8.dp, IbadatColors.Gold.copy(alpha = if (enabled) 0.7f else 0.25f)),
        modifier = Modifier.size(30.dp).testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (enabled) IbadatColors.EmeraldDark else IbadatColors.Muted)
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, tag: String, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundBtn("−", "${tag}_minus", enabled = value > range.first) { onChange((value - 1).coerceIn(range)) }
        Text("$value", modifier = Modifier.padding(horizontal = 12.dp).testTag("${tag}_value"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        RoundBtn("+", "${tag}_plus", enabled = value < range.last) { onChange((value + 1).coerceIn(range)) }
        Spacer(Modifier.width(10.dp))
        // fixed width so the year and month steppers line up
        UrduLine(label, 14, IbadatColors.Ink, modifier = Modifier.width(36.dp))
    }
}
