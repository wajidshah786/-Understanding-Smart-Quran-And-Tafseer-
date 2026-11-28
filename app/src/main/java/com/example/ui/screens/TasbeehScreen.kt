package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private val TasbeehEmeraldDark = Color(0xFF052417)
private val TasbeehEmeraldMid = Color(0xFF0A3D28)
private val TasbeehEmeraldLight = Color(0xFF146342)
private val TasbeehGold = Color(0xFFD4AF37)
private val TasbeehGoldBright = Color(0xFFFFE082)
private val TasbeehWarmIvory = Color(0xFFFFFDF8)
private val TasbeehCreamBg = Color(0xFFF6F1E3)

data class DhikrPreset(
    val arabic: String,
    val english: String,
    val meaning: String,
    val urduTranslation: String = "",
    val fazilatUrdu: String = "",
    val recommendedTarget: Int = 33
)

val DHIKR_PRESETS = listOf(
    DhikrPreset(
        arabic = "سُبْحَانَ اللَّهِ",
        english = "SubhanAllah",
        meaning = "Glory be to Allah",
        urduTranslation = "اللہ ہر عیب سے پاک ہے",
        fazilatUrdu = "فضیلت: جنت میں آپ کے لیے ایک کھجور کا درخت لگایا جاتا ہے",
        recommendedTarget = 33
    ),
    DhikrPreset(
        arabic = "الْحَمْدُ لِلَّهِ",
        english = "Alhamdulillah",
        meaning = "All praise belongs to Allah",
        urduTranslation = "تمام تعریفیں اللہ ہی کے لیے ہیں",
        fazilatUrdu = "فضیلت: الحمد للہ میزانِ اعمال کو نور و برکت سے بھر دیتا ہے",
        recommendedTarget = 33
    ),
    DhikrPreset(
        arabic = "اللَّهُ أَكْبَرُ",
        english = "Allahu Akbar",
        meaning = "Allah is the Greatest",
        urduTranslation = "اللہ سب سے بڑا ہے",
        fazilatUrdu = "فضیلت: آسمانوں اور زمین کے درمیان خلا کو ثواب سے بھر دیتا ہے",
        recommendedTarget = 34
    ),
    DhikrPreset(
        arabic = "لَا إِلٰهَ إِلَّا اللَّهُ",
        english = "La ilaha illallah",
        meaning = "There is no deity worthy of worship except Allah",
        urduTranslation = "اللہ کے سوا کوئی عبادت کے لائق نہیں",
        fazilatUrdu = "فضیلت: افضل الذکر لا إله إلا الله (سب سے افضل ذکر)",
        recommendedTarget = 100
    ),
    DhikrPreset(
        arabic = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
        english = "Astaghfirullah",
        meaning = "I seek forgiveness from Allah and repent to Him",
        urduTranslation = "میں اللہ سے بخشش مانگتا ہوں اور اسی کی طرف رجوع کرتا ہوں",
        fazilatUrdu = "فضیلت: ہر غم سے نجات اور غیر متوقع جگہ سے رزق کی کشادگی",
        recommendedTarget = 100
    ),
    DhikrPreset(
        arabic = "اللَّهُمَّ صَلِّ عَلٰى مُحَمَّدٍ",
        english = "Salawat / Durood Shareef",
        meaning = "O Allah, send blessings upon Prophet Muhammad ﷺ",
        urduTranslation = "اے اللہ! حضرت محمد ﷺ پر رحمتیں اور درود نازل فرما",
        fazilatUrdu = "فضیلت: ایک بار درود پڑھنے پر اللہ تعالیٰ دس رحمتیں نازل فرماتا ہے",
        recommendedTarget = 100
    ),
    DhikrPreset(
        arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ",
        english = "SubhanAllahi wa bihamdihi",
        meaning = "Glory and praise be to Allah, Glory be to Allah the Supreme",
        urduTranslation = "اللہ پاک ہے اپنی تعریف کے ساتھ، اللہ پاک ہے جو عظمت والا ہے",
        fazilatUrdu = "فضیلت: زبان پر ہلکے، میزان میں بھاری اور رحمٰن کو محبوب کلمات",
        recommendedTarget = 100
    ),
    DhikrPreset(
        arabic = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        english = "La hawla wa la quwwata illa billah",
        meaning = "There is no might or power except with Allah",
        urduTranslation = "نیکی کرنے کی طاقت اور برائی سے بچنے کی قوت اللہ ہی کی توفیق سے ہے",
        fazilatUrdu = "فضیلت: جنت کے خزانوں میں سے ایک عظیم خزانہ",
        recommendedTarget = 33
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbeehScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember { context.getSharedPreferences("tasbeeh_prefs", Context.MODE_PRIVATE) }

    var selectedDhikrIndex by remember { mutableIntStateOf(prefs.getInt("selected_dhikr_idx", 0).coerceIn(0, DHIKR_PRESETS.lastIndex)) }
    var count by remember { mutableIntStateOf(prefs.getInt("current_count", 0)) }
    var target by remember { mutableIntStateOf(prefs.getInt("current_target", 33)) }
    var totalLaps by remember { mutableIntStateOf(prefs.getInt("total_laps", 0)) }
    var lifetimeCount by remember { mutableIntStateOf(prefs.getInt("lifetime_count", 0)) }
    var hapticEnabled by remember { mutableStateOf(prefs.getBoolean("haptic_enabled", true)) }
    var fatimahAutoChain by remember { mutableStateOf(prefs.getBoolean("fatimah_auto_chain", true)) }
    var isAutoCounting by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    // Feature #22: daily history (today's count shown in the stats row, chart in a dialog)
    var todayCount by remember {
        mutableIntStateOf(com.example.data.local.TasbeehHistory.countOn(context, com.example.util.HijriDates.todayEpochDay()))
    }
    var showHistory by remember { mutableStateOf(false) }

    // Tap scale animation
    var isPressed by remember { mutableStateOf(false) }
    val scaleAnim by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 700f),
        label = "tasbeeh_tap_scale"
    )

    val currentDhikr = DHIKR_PRESETS.getOrElse(selectedDhikrIndex) { DHIKR_PRESETS[0] }
    val progressFraction = if (target > 0) {
        (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    } else {
        ((count % 33).toFloat() / 33f).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "tasbeeh_progress_ring"
    )

    fun vibrateDevice(isMilestone: Boolean = false) {
        if (!hapticEnabled) return
        try {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    if (isMilestone) {
                        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 70, 60, 140), -1))
                    } else {
                        vibrator.vibrate(VibrationEffect.createOneShot(26, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (isMilestone) 120 else 26)
                }
            }
        } catch (e: Exception) { com.example.util.SafeLog.ignored("TasbeehScreen", e) }
    }

    fun selectDhikrAtIndex(newIndex: Int) {
        val coerced = (newIndex + DHIKR_PRESETS.size) % DHIKR_PRESETS.size
        selectedDhikrIndex = coerced
        val preset = DHIKR_PRESETS[coerced]
        target = preset.recommendedTarget
        count = 0
        prefs.edit()
            .putInt("selected_dhikr_idx", coerced)
            .putInt("current_target", target)
            .putInt("current_count", 0)
            .apply()
    }

    fun onCounterTap() {
        val newCount = count + 1
        val newLifetime = lifetimeCount + 1
        lifetimeCount = newLifetime
        prefs.edit().putInt("lifetime_count", newLifetime).apply()
        val tappedDhikr = DHIKR_PRESETS.getOrElse(selectedDhikrIndex) { DHIKR_PRESETS[0] }
        com.example.data.local.TasbeehHistory.record(context, tappedDhikr.english, 1)
        todayCount = com.example.data.local.TasbeehHistory.countOn(context, com.example.util.HijriDates.todayEpochDay())

        if (target > 0 && newCount >= target) {
            vibrateDevice(isMilestone = true)
            count = 0
            val newLaps = totalLaps + 1
            totalLaps = newLaps

            // Smart Tasbeeh-e-Fatimah Auto-Advance (SubhanAllah 33 -> Alhamdulillah 33 -> Allahu Akbar 34)
            if (fatimahAutoChain && selectedDhikrIndex in 0..2) {
                val nextFatimahIdx = (selectedDhikrIndex + 1) % 3
                selectedDhikrIndex = nextFatimahIdx
                target = DHIKR_PRESETS[nextFatimahIdx].recommendedTarget
                prefs.edit()
                    .putInt("selected_dhikr_idx", nextFatimahIdx)
                    .putInt("current_target", target)
                    .putInt("total_laps", newLaps)
                    .putInt("current_count", 0)
                    .apply()
            } else {
                prefs.edit()
                    .putInt("total_laps", newLaps)
                    .putInt("current_count", 0)
                    .apply()
            }
        } else {
            vibrateDevice(isMilestone = false)
            count = newCount
            prefs.edit().putInt("current_count", newCount).apply()
        }
    }

    // Hands-free Auto-Tasbeeh Mode
    LaunchedEffect(isAutoCounting) {
        while (isAutoCounting) {
            delay(1800L)
            onCounterTap()
        }
    }

    fun onUndoTap() {
        if (count > 0) {
            val newCount = count - 1
            count = newCount
            com.example.data.local.TasbeehHistory.record(
                context, DHIKR_PRESETS.getOrElse(selectedDhikrIndex) { DHIKR_PRESETS[0] }.english, -1
            )
            todayCount = com.example.data.local.TasbeehHistory.countOn(context, com.example.util.HijriDates.todayEpochDay())
            if (lifetimeCount > 0) {
                lifetimeCount -= 1
                prefs.edit().putInt("lifetime_count", lifetimeCount).apply()
            }
            prefs.edit().putInt("current_count", newCount).apply()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = TasbeehCreamBg,
        topBar = {
            // Compact Royal Emerald & Gold Header Bar
            Surface(
                color = TasbeehEmeraldDark,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(TasbeehEmeraldDark, TasbeehEmeraldMid, TasbeehEmeraldDark)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    ) {
                        Surface(
                            onClick = onNavigateBack,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(0.9.dp, TasbeehGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("tasbeeh_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = TasbeehGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تسبیح و اذکار • Digital Tasbeeh",
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = TasbeehGoldBright,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Masnoon Adhkar & Smart Counter",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Hands-free Auto-Tasbeeh Toggle Pill
                        Surface(
                            onClick = { isAutoCounting = !isAutoCounting },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAutoCounting) TasbeehGoldBright else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(
                                0.8.dp,
                                if (isAutoCounting) Color.White else TasbeehGold.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = "Auto Tasbeeh",
                                    tint = if (isAutoCounting) TasbeehEmeraldDark else TasbeehGoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Auto",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isAutoCounting) TasbeehEmeraldDark else TasbeehGoldBright,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Undo -1 Step Button
                        Surface(
                            onClick = { onUndoTap() },
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(0.8.dp, TasbeehGold.copy(alpha = 0.5f)),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo Step",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Haptic Vibration Toggle
                        Surface(
                            onClick = {
                                hapticEnabled = !hapticEnabled
                                prefs.edit().putBoolean("haptic_enabled", hapticEnabled).apply()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (hapticEnabled) TasbeehGold.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                0.8.dp,
                                if (hapticEnabled) TasbeehGold else Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = "Vibration Toggle",
                                    tint = if (hapticEnabled) TasbeehGoldBright else Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Reset Counter Button
                        Surface(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFB71C1C).copy(alpha = 0.28f),
                            border = BorderStroke(0.8.dp, Color(0xFFFF8A80).copy(alpha = 0.6f)),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Count",
                                    tint = Color(0xFFFFCDD2),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Masnoon Dhikr Selector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DHIKR_PRESETS.forEachIndexed { index, preset ->
                    val isSelected = selectedDhikrIndex == index
                    Surface(
                        onClick = { selectDhikrAtIndex(index) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) TasbeehEmeraldDark else TasbeehWarmIvory,
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.8.dp,
                            color = if (isSelected) TasbeehGold else TasbeehGold.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = TasbeehGoldBright,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = preset.arabic,
                                style = TextStyle(
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = if (isSelected) TasbeehGoldBright else TasbeehEmeraldDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 2. Royal Illuminated Active Dhikr Card (Arabic + Urdu + Fazilat + Quick Prev/Next)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TasbeehEmeraldDark),
                border = BorderStroke(1.3.dp, TasbeehGold),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(TasbeehEmeraldMid, TasbeehEmeraldDark)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Top Micro Bar inside Card: Dhikr Index & Tasbeeh-e-Fatimah Auto-Chain Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(0.6.dp, TasbeehGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "ذکر ${selectedDhikrIndex + 1} از ${DHIKR_PRESETS.size}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = TasbeehGoldBright,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Surface(
                            onClick = {
                                fatimahAutoChain = !fatimahAutoChain
                                prefs.edit().putBoolean("fatimah_auto_chain", fatimahAutoChain).apply()
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = if (fatimahAutoChain) TasbeehGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                0.6.dp,
                                if (fatimahAutoChain) TasbeehGold else Color.White.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = if (fatimahAutoChain) TasbeehGoldBright else Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (fatimahAutoChain) "تسبیحِ فاطمہ ؓ آٹو چین: آن" else "تسبیحِ فاطمہ ؓ آٹو چین: آف",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (fatimahAutoChain) TasbeehGoldBright else Color.White.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Arabic Calligraphy with Prev/Next Switchers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = { selectDhikrAtIndex(selectedDhikrIndex - 1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.7.dp, TasbeehGold.copy(alpha = 0.45f)),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Dhikr",
                                    tint = TasbeehGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = currentDhikr.arabic,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            style = TextStyle(
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 25.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = TasbeehGoldBright,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            onClick = { selectDhikrAtIndex(selectedDhikrIndex + 1) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.7.dp, TasbeehGold.copy(alpha = 0.45f)),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Dhikr",
                                    tint = TasbeehGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (currentDhikr.urduTranslation.isNotBlank()) {
                        Text(
                            text = currentDhikr.urduTranslation,
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "${currentDhikr.english} • ${currentDhikr.meaning}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (currentDhikr.fazilatUrdu.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(0.7.dp, TasbeehGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = TasbeehGoldBright,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = currentDhikr.fazilatUrdu,
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = TasbeehGoldBright,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 3. Compact Single-Line Target Selector Strip (33, 100, 313, 1000, ∞) — Zero Extra Space
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TasbeehWarmIvory,
                border = BorderStroke(1.1.dp, TasbeehGold.copy(alpha = 0.6f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ہدف • Target:",
                        style = TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = TasbeehEmeraldDark,
                        maxLines = 1,
                        softWrap = false
                    )

                    Spacer(modifier = Modifier.width(2.dp))

                    listOf(33, 100, 313, 1000, 0).forEach { tgt ->
                        val label = if (tgt == 0) "∞" else "$tgt"
                        val isTgtSelected = target == tgt
                        Surface(
                            onClick = {
                                target = tgt
                                prefs.edit().putInt("current_target", tgt).apply()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isTgtSelected) TasbeehEmeraldDark else TasbeehGold.copy(alpha = 0.14f),
                            border = BorderStroke(
                                width = if (isTgtSelected) 1.dp else 0.7.dp,
                                color = if (isTgtSelected) TasbeehGold else TasbeehGold.copy(alpha = 0.45f)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isTgtSelected) TasbeehGoldBright else TasbeehEmeraldDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 4. Illuminated 33-Bead Ring + Interactive Tap Medallion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(220.dp)
                    .scale(scaleAnim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isPressed = true
                        onCounterTap()
                        isPressed = false
                    }
                    .testTag("tasbeeh_tap_circle")
            ) {
                // Outer 33-Bead & Progress Arc Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx()
                    val radius = (size.minDimension - strokeWidth * 3.2f) / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Background track circle
                    drawCircle(
                        color = TasbeehGold.copy(alpha = 0.22f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = strokeWidth)
                    )

                    // Active Gold Progress Arc
                    if (animatedProgress > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(TasbeehGold, TasbeehGoldBright, TasbeehGold)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
                        )
                    }

                    // 33 Illuminated Tasbeeh Beads around the outer rim
                    val beadRingRadius = (size.minDimension / 2f) - 4.dp.toPx()
                    val activeBeadIndex = count % 33
                    for (i in 0 until 33) {
                        val angleRad = Math.toRadians((i * (360.0 / 33.0)) - 90.0)
                        val bx = center.x + (beadRingRadius * cos(angleRad)).toFloat()
                        val by = center.y + (beadRingRadius * sin(angleRad)).toFloat()
                        val isPassed = i < activeBeadIndex || (count > 0 && activeBeadIndex == 0)
                        drawCircle(
                            color = if (isPassed) TasbeehGold else TasbeehEmeraldMid.copy(alpha = 0.25f),
                            radius = if (i == activeBeadIndex) 4.2.dp.toPx() else 2.8.dp.toPx(),
                            center = Offset(bx, by)
                        )
                    }
                }

                // Inner Royal Emerald & Gold Tap Medallion
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(172.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    TasbeehEmeraldLight,
                                    TasbeehEmeraldMid,
                                    TasbeehEmeraldDark
                                )
                            )
                        )
                        .border(2.dp, TasbeehGold, CircleShape)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "$count",
                            fontSize = 50.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TasbeehGoldBright,
                            style = TextStyle(
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = if (target > 0) "از $target • باقی ${(target - count).coerceAtLeast(0)}" else "لا محدود ذکر • Loop ∞",
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TasbeehGold.copy(alpha = 0.22f),
                            border = BorderStroke(0.8.dp, TasbeehGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TouchApp,
                                    contentDescription = null,
                                    tint = TasbeehGoldBright,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isAutoCounting) "خودکار ذکر جاری • AUTO" else "تسبیح پڑھیں • TAP",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = TasbeehGoldBright,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 5. 3 Compact Royal KPI Summary Cards (Rounds, Goal Progress %, Total Dhikr) — Zero Extra Space
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TasbeehStatCard(
                    modifier = Modifier.weight(1f),
                    titleUrdu = "مکمل چکر",
                    titleEn = "Completed Rounds",
                    value = "$totalLaps",
                    accentColor = TasbeehEmeraldDark
                )
                TasbeehStatCard(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showHistory = true }
                        .testTag("tasbeeh_today_card"),
                    titleUrdu = "آج کا ذکر 📊",
                    titleEn = "Today • tap for chart",
                    value = "$todayCount",
                    accentColor = TasbeehEmeraldMid
                )
                TasbeehStatCard(
                    modifier = Modifier.weight(1f),
                    titleUrdu = "مجموعی تسبیحات",
                    titleEn = "Total Dhikr",
                    value = "$lifetimeCount",
                    accentColor = TasbeehEmeraldDark
                )
            }
        }
    }

    if (showHistory) {
        com.example.ui.components.TasbeehHistoryDialog(
            dhikrLabels = remember { DHIKR_PRESETS.associate { it.english to it.arabic } },
            onDismiss = { showHistory = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "تسبیح ری سیٹ کریں • Reset Counter",
                    style = TextStyle(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            },
            text = {
                Text("کیا آپ موجودہ تسبیح کا شمار صفر (0) کرنا چاہتے ہیں؟", fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        count = 0
                        prefs.edit().putInt("current_count", 0).apply()
                        showResetDialog = false
                    }
                ) {
                    Text("ری سیٹ کریں • Reset", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("واپس • Cancel")
                }
            }
        )
    }
}

@Composable
private fun TasbeehStatCard(
    modifier: Modifier = Modifier,
    titleUrdu: String,
    titleEn: String,
    value: String,
    accentColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TasbeehWarmIvory),
        border = BorderStroke(1.1.dp, TasbeehGold.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accentColor)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = titleUrdu,
                    style = TextStyle(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = TasbeehGoldBright,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = TasbeehEmeraldDark,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = titleEn,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5A655E),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
