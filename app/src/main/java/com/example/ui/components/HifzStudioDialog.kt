package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.DifficultWordsStore
import com.example.data.local.QuranOfflineDataLoader
import com.example.ui.theme.AlQuranIndoPakFontFamily
import com.example.util.QuranWordByWordEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val HzDeep = Color(0xFF032619)
private val HzGreen = Color(0xFF064E3B)
private val HzGold = Color(0xFFF6D77C)
private val HzCream = Color(0xFFFFFBEB)

private enum class HifzTab(val label: String) {
    REPEAT("🔁 تکرار"), LOOP("🔂 A–B"), TEST("🙈 چھپاؤ"), HARD("⭐ مشکل الفاظ")
}

/**
 * Batch 3 "حفظ اسٹوڈیو": #9 repeat an ayah range N times (Qari voice), #12 A–B word loop,
 * #10 hide & test, #15 review list of forgotten words. Uses the same word audio and Qari
 * recordings as the Word-by-Word page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HifzStudioDialog(
    surah: Int,
    startAyah: Int,
    ayahCount: Int,
    qariFolder: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(HifzTab.REPEAT) }
    var playJob by remember { mutableStateOf<Job?>(null) }
    var status by remember { mutableStateOf("") }

    fun stopAll() {
        playJob?.cancel(); playJob = null
        com.example.ui.components.QuranSingleWordAudioPlayer.stop()
        status = ""
    }
    DisposableEffect(Unit) { onDispose { stopAll() } }

    // ---- ayah + words of the selected ayah ----
    var ayahFrom by remember { mutableIntStateOf(startAyah.coerceIn(1, ayahCount)) }
    var ayahTo by remember { mutableIntStateOf(startAyah.coerceIn(1, ayahCount)) }
    var repeatTimes by remember { mutableIntStateOf(3) }
    var pauseForRecite by remember { mutableStateOf(true) }
    var words by remember { mutableStateOf<List<QuranWordByWordEngine.WordItem>>(emptyList()) }

    LaunchedEffect(surah, ayahFrom) {
        words = withContext(Dispatchers.IO) { loadWords(surah, ayahFrom) }
    }

    Dialog(onDismissRequest = { stopAll(); onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = HzCream, modifier = Modifier.fillMaxSize().testTag("hifz_studio")) {
            Column(Modifier.fillMaxSize()) {
                // Header
                Row(
                    Modifier.fillMaxWidth().background(HzGreen).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(onClick = { stopAll(); onDismiss() }, shape = RoundedCornerShape(10.dp), color = HzGold) {
                        Text("✕ بند", color = HzDeep, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text("🧠 حفظ اسٹوڈیو", color = HzGold, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                        Text("سورۃ $surah • آیت $ayahFrom" + if (ayahTo != ayahFrom) "–$ayahTo" else "", color = Color.White, fontSize = 12.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                    }
                }
                // Tabs
                Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HifzTab.entries.forEach { t ->
                        Surface(
                            onClick = { stopAll(); tab = t },
                            shape = RoundedCornerShape(10.dp),
                            color = if (tab == t) HzGreen else Color.White,
                            border = BorderStroke(1.dp, HzGreen),
                            modifier = Modifier.weight(1f).testTag("hifz_tab_${t.name}")
                        ) {
                            Text(t.label, color = if (tab == t) HzGold else HzGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
                if (status.isNotBlank()) {
                    Text(status, color = HzGreen, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(4.dp).testTag("hifz_status"))
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        HifzTab.REPEAT -> Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StepperRow("پہلی آیت", ayahFrom, 1, ayahCount) { ayahFrom = it; if (ayahTo < it) ayahTo = it }
                            StepperRow("آخری آیت", ayahTo, ayahFrom, (ayahFrom + 19).coerceAtMost(ayahCount)) { ayahTo = it }
                            ChoiceRow("ہر آیت کتنی بار", listOf(1, 3, 5, 7, 10), repeatTimes) { repeatTimes = it }
                            ToggleRow("ہر بار کے بعد خود دہرانے کا وقفہ", pauseForRecite) { pauseForRecite = it }
                            BigButton(if (playJob == null) "▶ تکرار شروع کریں" else "⏹ روکیں", "hifz_repeat_start") {
                                if (playJob != null) { stopAll(); return@BigButton }
                                playJob = scope.launch {
                                    try {
                                        for (a in ayahFrom..ayahTo) {
                                            for (r in 1..repeatTimes) {
                                                if (!isActive) return@launch
                                                status = "آیت $a • بار $r / $repeatTimes"
                                                QuranSingleWordAudioPlayer.playFullAyahByQariSynced(
                                                    everyAyahFolder = qariFolder, surahNumber = surah, ayahNumber = a,
                                                    wordFractions = emptyList(), fallbackText = "", fallbackLocale = "ar",
                                                    playbackSpeed = 1f, ttsEngine = null, onWordIndexChanged = {}
                                                )
                                                if (pauseForRecite && isActive) {
                                                    status = "🎙 اب آپ دہرائیں… (آیت $a)"
                                                    delay(4_000)
                                                }
                                            }
                                        }
                                        status = "✅ مکمل"
                                    } finally { playJob = null }
                                }
                            }
                        }

                        HifzTab.LOOP -> LoopTab(surah, ayahFrom, ayahCount, words, onAyah = { ayahFrom = it; ayahTo = it },
                            isPlaying = playJob != null,
                            onPlay = { a, b, times ->
                                if (playJob != null) { stopAll(); return@LoopTab }
                                playJob = scope.launch {
                                    try {
                                        for (r in 1..times) {
                                            for (i in a..b) {
                                                if (!isActive) return@launch
                                                status = "بار $r / $times • لفظ ${i + 1}"
                                                QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                                                    surah, ayahFrom, i + 1, words[i].arabic, 1f, null
                                                )
                                                delay(120)
                                            }
                                            delay(500)
                                        }
                                        status = "✅ مکمل"
                                    } finally { playJob = null }
                                }
                            })

                        HifzTab.TEST -> TestTab(surah, ayahFrom, ayahCount, words, onAyah = { ayahFrom = it; ayahTo = it },
                            onPlayWord = { i ->
                                scope.launch {
                                    QuranSingleWordAudioPlayer.playWordAudioOrFallback(surah, ayahFrom, i + 1, words[i].arabic, 1f, null)
                                }
                            })

                        HifzTab.HARD -> HardWordsTab(onPlay = { e ->
                            scope.launch { QuranSingleWordAudioPlayer.playWordAudioOrFallback(e.surah, e.ayah, e.position, e.arabic, 1f, null) }
                        })
                    }
                }
            }
        }
    }
}

private fun loadWords(surah: Int, ayah: Int): List<QuranWordByWordEngine.WordItem> {
    val a = QuranOfflineDataLoader.getAyahsForSurah(surah).firstOrNull { it.ayahNumber == ayah } ?: return emptyList()
    return QuranWordByWordEngine.getWordMeanings(surah, ayah, a.textArabic, a.translationUrdu, a.translation, "Urdu")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoopTab(
    surah: Int, ayah: Int, ayahCount: Int, words: List<QuranWordByWordEngine.WordItem>,
    onAyah: (Int) -> Unit, isPlaying: Boolean, onPlay: (Int, Int, Int) -> Unit
) {
    var a by remember(surah, ayah) { mutableIntStateOf(-1) }
    var b by remember(surah, ayah) { mutableIntStateOf(-1) }
    var times by remember { mutableIntStateOf(5) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepperRow("آیت", ayah, 1, ayahCount, onAyah)
        Text("پہلے شروع کا لفظ (A) دبائیں، پھر آخری لفظ (B)", color = HzGreen, fontSize = 13.sp, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            words.forEachIndexed { i, w ->
                val inRange = a >= 0 && b >= 0 && i in minOf(a, b)..maxOf(a, b)
                val label = when (i) { a -> "A"; b -> "B"; else -> "" }
                Surface(
                    onClick = { if (a < 0 || (a >= 0 && b >= 0)) { a = i; b = -1 } else b = i },
                    shape = RoundedCornerShape(10.dp),
                    color = if (inRange || i == a) HzGreen else Color.White,
                    border = BorderStroke(1.dp, HzGreen),
                    modifier = Modifier.testTag("loop_word_$i")
                ) {
                    Text((if (label.isNotEmpty()) "$label " else "") + w.arabic,
                        style = TextStyle(fontFamily = AlQuranIndoPakFontFamily, fontSize = 22.sp, textDirection = TextDirection.Rtl),
                        color = if (inRange || i == a) HzGold else HzDeep, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
        ChoiceRow("کتنی بار", listOf(3, 5, 10, 20), times) { times = it }
        val ready = a >= 0 && b >= 0
        BigButton(
            if (isPlaying) "⏹ روکیں" else if (ready) "▶ لفظ ${minOf(a, b) + 1} تا ${maxOf(a, b) + 1} دہرائیں" else "A اور B منتخب کریں",
            "loop_start", enabled = ready || isPlaying
        ) { onPlay(minOf(a, b), maxOf(a, b), times) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestTab(
    surah: Int, ayah: Int, ayahCount: Int, words: List<QuranWordByWordEngine.WordItem>,
    onAyah: (Int) -> Unit, onPlayWord: (Int) -> Unit
) {
    val context = LocalContext.current
    // per word: null = hidden, true = remembered, false = forgot
    var marks by remember(surah, ayah, words) { mutableStateOf(List<Boolean?>(words.size) { null }) }
    var revealed by remember(surah, ayah, words) { mutableStateOf(setOf<Int>()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepperRow("آیت", ayah, 1, ayahCount, onAyah)
        Text("ہر لفظ دل میں یاد کریں، پھر دبا کر دیکھیں اور بتائیں یاد تھا یا نہیں", color = HzGreen, fontSize = 13.sp,
            textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            words.forEachIndexed { i, w ->
                val shown = i in revealed
                val m = marks.getOrNull(i)
                Surface(
                    onClick = { revealed = revealed + i; onPlayWord(i) },
                    shape = RoundedCornerShape(12.dp),
                    color = when (m) { true -> Color(0xFFD1FAE5); false -> Color(0xFFFEE2E2); null -> Color.White },
                    border = BorderStroke(1.dp, HzGreen),
                    modifier = Modifier.testTag("test_word_$i")
                ) {
                    Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (shown) w.arabic else "• • •",
                            style = TextStyle(fontFamily = AlQuranIndoPakFontFamily, fontSize = 22.sp, textDirection = TextDirection.Rtl),
                            color = HzDeep)
                        if (shown && m == null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallChip("✗ بھولا", Color(0xFFB91C1C)) {
                                    marks = marks.toMutableList().also { it[i] = false }
                                    DifficultWordsStore.markMissed(context, surah, ayah, i + 1, w.arabic, w.urdu)
                                }
                                SmallChip("✓ یاد", HzGreen) {
                                    marks = marks.toMutableList().also { it[i] = true }
                                    DifficultWordsStore.markRemembered(context, surah, ayah, i + 1)
                                }
                            }
                        }
                    }
                }
            }
        }
        val done = marks.count { it != null }
        if (words.isNotEmpty() && done == words.size) {
            val ok = marks.count { it == true }
            Text("نتیجہ: ${words.size} میں سے $ok یاد • ${words.size - ok} مشکل الفاظ کی فہرست میں",
                color = HzGreen, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("test_result"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
            BigButton("🔄 دوبارہ آزمائیں", "test_again") { marks = List(words.size) { null }; revealed = emptySet() }
        }
    }
}

@Composable
private fun HardWordsTab(onPlay: (DifficultWordsStore.Entry) -> Unit) {
    val context = LocalContext.current
    var list by remember { mutableStateOf(DifficultWordsStore.all(context)) }
    if (list.isEmpty()) {
        Text("ابھی کوئی مشکل لفظ نہیں۔ \"چھپاؤ\" ٹیسٹ میں جو لفظ بھول جائیں وہ یہاں آئیں گے۔",
            color = HzGreen, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp).testTag("hard_empty"), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
        return
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list, key = { it.key }) { e ->
            Surface(shape = RoundedCornerShape(12.dp), color = Color.White, border = BorderStroke(1.dp, HzGold), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    SmallChip("🗑", Color(0xFF6B7280)) { DifficultWordsStore.remove(context, e); list = DifficultWordsStore.all(context) }
                    Spacer(Modifier.width(6.dp))
                    SmallChip("🔊", HzGreen) { onPlay(e) }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(e.arabic, style = TextStyle(fontFamily = AlQuranIndoPakFontFamily, fontSize = 24.sp, textDirection = TextDirection.Rtl), color = HzDeep)
                        Text(e.meaning, color = HzGreen, fontSize = 13.sp)
                        Text("${e.surah}:${e.ayah} • لفظ ${e.position} • ${e.misses} بار بھولا • ${e.streak}/${DifficultWordsStore.CLEAR_AFTER}",
                            color = Color(0xFF6B7280), fontSize = 11.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------- small building blocks ----------

@Composable
private fun StepperRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SmallChip("−", HzGreen) { if (value > min) onChange(value - 1) }
        Text("$value", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = HzDeep, modifier = Modifier.padding(horizontal = 14.dp))
        SmallChip("+", HzGreen) { if (value < max) onChange(value + 1) }
        Spacer(Modifier.weight(1f))
        Text(label, color = HzGreen, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ChoiceRow(label: String, options: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = HzGreen, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o ->
                Surface(onClick = { onPick(o) }, shape = RoundedCornerShape(10.dp),
                    color = if (o == selected) HzGreen else Color.White, border = BorderStroke(1.dp, HzGreen)) {
                    Text("${o}x", color = if (o == selected) HzGold else HzGreen, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Switch(checked = on, onCheckedChange = onChange)
        Spacer(Modifier.weight(1f))
        Text(label, color = HzGreen, fontSize = 13.sp)
    }
}

@Composable
private fun BigButton(text: String, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(onClick = { if (enabled) onClick() }, shape = RoundedCornerShape(14.dp),
        color = if (enabled) HzGreen else Color(0xFF9CA3AF), modifier = Modifier.fillMaxWidth().testTag(tag)) {
        Text(text, color = HzGold, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 14.dp))
    }
}

@Composable
private fun SmallChip(text: String, color: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(8.dp), color = color) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}
