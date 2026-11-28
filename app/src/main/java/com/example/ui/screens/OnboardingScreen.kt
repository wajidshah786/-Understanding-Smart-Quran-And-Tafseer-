package com.example.ui.screens

import com.example.ui.i18n.hasRtlScript
import com.example.ui.i18n.tr
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.audio.AVAILABLE_RECITERS
import com.example.audio.QuranAudioPlayer
import com.example.data.local.OnboardingState
import com.example.data.preferences.AppSettingsManager
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily

private val ODark = Color(0xFF052417)
private val OMid = Color(0xFF0B3D29)
private val OGold = Color(0xFFFFE082)
private val OGoldDim = Color(0xFFE9D9A6)
private val OTile = Color.White.copy(alpha = 0.07f)

/** Reciters offered on the first screen (all play from the same sources as the reader). */
private val ONBOARDING_RECITERS = listOf(
    "ar.alafasy", "ar.abdurrahmaansudais", "ar.abdulbasitmurattal", "ar.husary",
    "ar.minshawi", "ar.mahermuaiqly", "ar.saoodshuraym", "ar.ghamadi"
)

private data class TransOption(val key: String, val labelUr: String, val sub: String, val labelEn: String, val subEn: String)

private val TRANSLATION_OPTIONS = listOf(
    TransOption("Kanzul Iman", "اردو — کنزالایمان", "امام احمد رضا خانؒ", "Urdu — Kanzul Iman", "Imam Ahmad Raza Khan"),
    TransOption("Dinpuri", "براہوئی — دین پوری", "مولانا محمد عمر دین پوریؒ", "Brahui — Dinpuri", "Maulana Muhammad Umar Dinpuri"),
    TransOption("English", "English", "Sahih International", "English", "Sahih International"),
    TransOption("Both", "اردو + English", "دونوں ترجمے ساتھ ساتھ", "Urdu + English", "Both translations together")
)

/**
 * Feature #27: four short steps on the very first launch — welcome, translation, qari, and
 * Arabic font / text size (+ notifications permission). Everything can be changed later.
 */
@Composable
fun OnboardingScreen(settingsManager: AppSettingsManager, player: QuranAudioPlayer, onFinished: () -> Unit) {
    val context = LocalContext.current
    val settings by settingsManager.settings.collectAsState()
    var step by remember { mutableIntStateOf(0) }
    var translation by remember { mutableStateOf("Kanzul Iman") }
    var previewing by remember { mutableStateOf<String?>(null) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    DisposableEffect(Unit) { onDispose { if (previewing != null) player.stop() } }

    fun applyTranslation(key: String) {
        translation = key
        settingsManager.setShowTranslation(true)
        when (key) {
            "English" -> settingsManager.setTranslationLanguage("English")
            "Both" -> { settingsManager.setUrduTranslator("Kanzul Iman"); settingsManager.setTranslationLanguage("Both") }
            else -> { settingsManager.setUrduTranslator(key); settingsManager.setTranslationLanguage("Urdu") }
        }
    }

    fun finish() {
        if (previewing != null) player.stop()
        OnboardingState.markDone(context)
        onFinished()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(OMid, ODark)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("onboarding_screen")
    ) {
        // top: skip + step dots
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(onClick = { finish() }, shape = RoundedCornerShape(10.dp), color = OTile, modifier = Modifier.testTag("onboarding_skip")) {
                ORText(tr("چھوڑیں", "Skip"), 13, OGoldDim, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 3 downTo 0) {
                    Box(
                        Modifier
                            .size(if (i == step) 22.dp else 8.dp, 8.dp)
                            .background(if (i <= step) OGold else OGold.copy(alpha = 0.3f), CircleShape)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (step) {
                0 -> {
                    // Feature #31: choose the app language first
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("ur" to "اردو", "en" to "English").forEach { (code, label) ->
                            val on = settings.uiLanguage == code
                            Surface(
                                onClick = { settingsManager.setUiLanguage(code) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (on) OGold else OTile,
                                border = BorderStroke(1.dp, OGold),
                                modifier = Modifier.weight(1f).testTag("onboarding_lang_$code")
                            ) {
                                ORText(label, 16, if (on) ODark else OGold, bold = true, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), center = true)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                        fontFamily = UthmanicHafsFontFamily,
                        fontSize = 28.sp,
                        color = OGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ORText(tr("قرآن و تفسیر میں خوش آمدید", "Welcome to Quran & Tafsir"), 24, Color.White, bold = true, modifier = Modifier.fillMaxWidth())
                    ORText(tr("چند لمحوں میں ایپ اپنی پسند کے مطابق ترتیب دیں — یہ سب بعد میں بھی بدلا جا سکتا ہے۔", "Set the app up your way in a few moments — you can change all of it later."), 14, OGoldDim, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    (if (settings.uiLanguage == "en") listOf(
                        "📖  The whole Quran, translations and 7 tafsirs — offline too",
                        "🔤  Word-by-word meaning, tajweed colours, hifz studio",
                        "🎧  20+ reciters, recitation keeps playing with the screen off",
                        "🕌  Prayer times, Qibla, Ramadan, Hijri calendar",
                        "🤖  AI assistant — questions about the Quran and hadith"
                    ) else listOf(
                        "📖  پورا قرآن، ترجمہ اور 7 تفاسیر — آف لائن بھی",
                        "🔤  لفظ بہ لفظ ترجمہ، تجوید کے رنگ، حفظ اسٹوڈیو",
                        "🎧  20 سے زیادہ قراء، اسکرین بند ہونے پر بھی تلاوت",
                        "🕌  نماز کے اوقات، قبلہ، رمضان، اسلامی کیلنڈر",
                        "🤖  AI اسسٹنٹ — قرآن و حدیث کے سوالات"
                    )).forEach { line ->
                        Surface(shape = RoundedCornerShape(12.dp), color = OTile, modifier = Modifier.fillMaxWidth()) {
                            ORText(line, 14, Color.White, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }

                1 -> {
                    ORText(tr("ترجمہ منتخب کریں", "Choose a translation"), 22, Color.White, bold = true, modifier = Modifier.fillMaxWidth())
                    ORText(tr("قرآن پڑھتے وقت ہر آیت کے نیچے یہ ترجمہ دکھایا جائے گا", "Shown under every ayah while you read"), 13, OGoldDim, modifier = Modifier.fillMaxWidth())
                    TRANSLATION_OPTIONS.forEach { opt ->
                        OptionCard(
                            title = tr(opt.labelUr, opt.labelEn),
                            sub = tr(opt.sub, opt.subEn),
                            selected = translation == opt.key,
                            tag = "onboarding_trans_${opt.key}"
                        ) { applyTranslation(opt.key) }
                    }
                }

                2 -> {
                    ORText(tr("پسندیدہ قاری", "Favourite reciter"), 22, Color.White, bold = true, modifier = Modifier.fillMaxWidth())
                    ORText(tr("▶ دبا کر آواز سنیں، پھر منتخب کریں", "Tap ▶ to listen, then choose"), 13, OGoldDim, modifier = Modifier.fillMaxWidth())
                    ONBOARDING_RECITERS.mapNotNull { id -> AVAILABLE_RECITERS.firstOrNull { it.id == id } }.forEach { r ->
                        val selected = settings.reciterId == r.id
                        Surface(
                            onClick = { settingsManager.setReciterId(r.id); player.setReciter(r.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) OGold.copy(alpha = 0.16f) else OTile,
                            border = BorderStroke(1.dp, if (selected) OGold else OGold.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().testTag("onboarding_qari_${r.id}")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = {
                                        if (previewing == r.id) {
                                            player.stop(); previewing = null
                                        } else {
                                            previewing = r.id
                                            player.playAyah(1, 1, reciterIdOverride = r.id)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = OGold,
                                    modifier = Modifier.size(34.dp).testTag("onboarding_preview_${r.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(if (previewing == r.id) "■" else "▶", color = ODark, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(r.styleBadge.substringBefore(" •"), color = OGoldDim, fontSize = 10.sp)
                                Spacer(Modifier.weight(1f))
                                Column(horizontalAlignment = Alignment.End) {
                                    ORText(if (settings.uiLanguage == "en") r.nameEnglish else r.nameUrdu.ifBlank { r.nameEnglish }, 15, Color.White, bold = true)
                                    Text(r.nameEnglish, color = OGoldDim, fontSize = 10.sp)
                                }
                                if (selected) {
                                    Spacer(Modifier.width(8.dp))
                                    Text("✓", color = OGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    ORText(tr("لکھائی", "Text"), 22, Color.White, bold = true, modifier = Modifier.fillMaxWidth())
                    Surface(shape = RoundedCornerShape(14.dp), color = OTile, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                            ORText(tr("عربی متن کا سائز: ${settings.arabicFontSize}", "Arabic text size: ${settings.arabicFontSize}"), 14, OGoldDim)
                            Text(
                                "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ",
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = settings.arabicFontSize.sp,
                                lineHeight = (settings.arabicFontSize * 1.7f).sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Slider(
                                value = settings.arabicFontSize.toFloat(),
                                onValueChange = { settingsManager.setArabicFontSize(it.toInt()) },
                                valueRange = 20f..40f,
                                colors = SliderDefaults.colors(thumbColor = OGold, activeTrackColor = OGold),
                                modifier = Modifier.testTag("onboarding_font_slider")
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = OTile, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                            ORText(tr("پوری ایپ کی لکھائی", "Text size in the whole app"), 14, OGoldDim)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TEXT_SCALE_OPTIONS.forEach { (scale, label) ->
                                    val on = kotlin.math.abs(settings.textScale - scale) < 0.01f
                                    Surface(
                                        onClick = { settingsManager.setTextScale(scale) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (on) OGold else Color.Transparent,
                                        border = BorderStroke(1.dp, OGold),
                                        modifier = Modifier.weight(1f).testTag("onboarding_scale_$label")
                                    ) {
                                        ORText(
                                            textScaleLabel(label, settings.uiLanguage == "en"), 14, if (on) ODark else OGold, bold = true,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), center = true
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= 33) {
                        OptionCard(
                            title = tr("🔔 اطلاعات کی اجازت دیں", "🔔 Allow notifications"),
                            sub = tr("نماز کے اوقات، آج کی آیت اور رمضان میں سحری و افطار کی یاد دہانی", "Prayer times, ayah of the day, and sehri / iftar reminders in Ramadan"),
                            selected = false,
                            tag = "onboarding_notifications"
                        ) { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // bottom buttons
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) {
                Surface(onClick = { step-- }, shape = RoundedCornerShape(14.dp), color = OTile, modifier = Modifier.testTag("onboarding_back")) {
                    ORText(tr("پیچھے", "Back"), 15, OGoldDim, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(
                onClick = {
                    if (previewing != null) { player.stop(); previewing = null }
                    if (step < 3) step++ else finish()
                },
                shape = RoundedCornerShape(14.dp),
                color = OGold,
                modifier = Modifier.testTag("onboarding_next")
            ) {
                ORText(
                    if (step < 3) tr("آگے  ←", "Next  →") else tr("شروع کریں ✓", "Start ✓"), 16, ODark, bold = true,
                    modifier = Modifier.padding(horizontal = 26.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun OptionCard(title: String, sub: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) OGold.copy(alpha = 0.16f) else OTile,
        border = BorderStroke(1.dp, if (selected) OGold else OGold.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected) Text("✓", color = OGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                ORText(title, 16, Color.White, bold = true)
                ORText(sub, 12, OGoldDim)
            }
        }
    }
}

@Composable
private fun ORText(
    text: String,
    size: Int,
    color: Color,
    bold: Boolean = false,
    modifier: Modifier = Modifier,
    center: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = if (text.hasRtlScript()) JameelNooriNastaleeqFontFamily else null,
        fontSize = size.sp,
        lineHeight = (size * 1.55f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        textAlign = if (center) TextAlign.Center else if (text.hasRtlScript()) TextAlign.Right else TextAlign.Start,
        style = TextStyle(textDirection = if (text.hasRtlScript()) TextDirection.Rtl else TextDirection.Ltr)
    )
}
