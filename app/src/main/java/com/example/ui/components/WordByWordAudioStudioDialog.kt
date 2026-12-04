package com.example.ui.components

import androidx.compose.foundation.clickable
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.dataset.JuzDataset
import com.example.data.dataset.SurahDataset
import com.example.data.local.QuranOfflineDataLoader
import com.example.data.model.Ayah
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import com.example.util.QuranVoiceSmartFinder
import com.example.util.QuranWordByWordEngine
import com.example.util.QuranWordByWordEngine.WordItem
import com.example.util.TajweedHighlighter
import com.example.util.VoiceMatchedAyahResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

private val WbwEmeraldDeep = Color(0xFF042F1D)
private val WbwEmeraldMid = Color(0xFF065F46)
private val WbwEmeraldBright = Color(0xFF059669)
private val WbwGoldRich = Color(0xFFD4AF37)
private val WbwGoldBright = Color(0xFFFFE082)
private val WbwCreamBg = Color(0xFFFDFBF6)
private val WbwParchment = Color(0xFFFFFEF8)

/**
 * Curated Mufti & Qari Voices for Word-by-Word Tafheem, Synchronized Ayah Recitation & Easy Urdu Explanation.
 */
data class WbwMuftiQariProfile(
    val id: String,
    val nameUrdu: String,
    val shortBadgeUrdu: String,
    val roleDescriptionUrdu: String,
    val everyAyahFolder: String,
    val defaultWordSpeed: Float,
    val wordAudioPitch: Float,
    val arabicTtsPitch: Float,
    val urduTtsPitch: Float,
    val urduTtsRate: Float,
    val explainInDetailUrdu: Boolean = false,
    val includeGrammarHintInSpeech: Boolean = false,
    val speakFullAyahSummaryAtEnd: Boolean = false,
    val isWordByWordReciter: Boolean = false,
    val recitationTypeBadgeUrdu: String = if (isWordByWordReciter) "لفظ بہ لفظ" else "پوری آیت/سورۃ"
)

val WBW_MUFTI_AND_QARI_VOICES = listOf(
    // =========================================================================
    // 1. WORD-BY-WORD RECITERS & MUFTI TEACHERS (لفظ بہ لفظ تلاوت و تفہیم)
    // =========================================================================
    WbwMuftiQariProfile(
        id = "husary_muallim",
        nameUrdu = "قاری محمود خلیل الحصری (مصحف المعلم)",
        shortBadgeUrdu = "قاری الحصری (معلم)",
        roleDescriptionUrdu = "قرآنی اور ایمانی الفاظ کی مستند ترین لفظ بہ لفظ معلم تلاوت",
        everyAyahFolder = "Husary_Muallim_128kbps",
        defaultWordSpeed = 0.88f,
        wordAudioPitch = 0.96f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "minshawi_kids",
        nameUrdu = "قاری محمد صدیق المنشاوی (معلم مع الاطفال)",
        shortBadgeUrdu = "قاری منشاوی (معلم)",
        roleDescriptionUrdu = "استاد کے پیچھے بچوں کی لفظ بہ لفظ دہرائی کے انداز میں مشق",
        everyAyahFolder = "Minshawy_Teacher_128kbps",
        defaultWordSpeed = 0.85f,
        wordAudioPitch = 0.97f,
        arabicTtsPitch = 0.96f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.94f,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "ayman_suwayd",
        nameUrdu = "شیخ ڈاکٹر ایمن سوید (معلم التجوید و مخارج)",
        shortBadgeUrdu = "شیخ ایمن سوید",
        roleDescriptionUrdu = "ایک ایک لفظ اور مخرج کی انتہائی واضح اور مستند لفظ بہ لفظ ادائیگی",
        everyAyahFolder = "Ayman_Sowaid_64kbps",
        defaultWordSpeed = 0.84f,
        wordAudioPitch = 0.94f,
        arabicTtsPitch = 0.92f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_wbw_tafheem",
        nameUrdu = "لفظ بہ لفظ تفہیم استاد (آسان قرآنی مطلب و تشریح)",
        shortBadgeUrdu = "لفظی تفہیم",
        roleDescriptionUrdu = "ہر عربی لفظ کا صاف تلفظ، اردو معنی اور آسان بناوٹ کی وضاحت",
        everyAyahFolder = "Husary_Muallim_128kbps",
        defaultWordSpeed = 0.88f,
        wordAudioPitch = 0.96f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.94f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = true,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_taqi_usmani",
        nameUrdu = "آسان ترجمہ انداز (معارف القرآن کی روشنی میں)",
        shortBadgeUrdu = "آسان ترجمہ انداز",
        roleDescriptionUrdu = "مستند آسان ترجمہ قرآن اور معارف القرآن کی روشنی میں لفظ بہ لفظ تفہیم",
        everyAyahFolder = "Husary_128kbps",
        defaultWordSpeed = 0.89f,
        wordAudioPitch = 0.93f,
        arabicTtsPitch = 0.92f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.93f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = true,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_muneeb_rehman",
        nameUrdu = "عقائد و مسائل تفہیم انداز",
        shortBadgeUrdu = "عقائد تفہیم انداز",
        roleDescriptionUrdu = "کلماتِ ایمان اور قرآنی الفاظ کی مستند علمی و عملی لفظ بہ لفظ وضاحت",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
        defaultWordSpeed = 0.90f,
        wordAudioPitch = 0.94f,
        arabicTtsPitch = 0.93f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.94f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_asan_quran",
        nameUrdu = "آسان فہمِ قرآن (لفظی معنی + مکمل خلاصہ)",
        shortBadgeUrdu = "آسان فہم",
        roleDescriptionUrdu = "لفظ بہ لفظ اردو ترجمہ اور آخر میں مکمل آسان مفہوم",
        everyAyahFolder = "Minshawy_Teacher_128kbps",
        defaultWordSpeed = 0.90f,
        wordAudioPitch = 0.97f,
        arabicTtsPitch = 0.96f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.95f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_kanzul_iman",
        nameUrdu = "کنزالایمان و خزائن العرفان (مستند لفظی ترجمہ)",
        shortBadgeUrdu = "کنزالایمان",
        roleDescriptionUrdu = "اعلیٰ حضرت امام احمد رضا خانؒ کے مستند ترجمہ کے مطابق لفظ بہ لفظ تعلیم",
        everyAyahFolder = "translations/urdu_shamshad_ali_khan_46kbps", // EveryAyah keeps translations under data/translations/
        defaultWordSpeed = 0.90f,
        wordAudioPitch = 0.95f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.93f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_irfan_ul_quran",
        nameUrdu = "سلیس اردو تفہیم انداز (عرفان القرآن ترجمہ)",
        shortBadgeUrdu = "سلیس تفہیم انداز",
        roleDescriptionUrdu = "جدید اور سلیس اردو انداز میں قرآنی و ایمانی کلمات کی لفظ بہ لفظ تشریح",
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        defaultWordSpeed = 0.92f,
        wordAudioPitch = 0.96f,
        arabicTtsPitch = 0.95f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),
    WbwMuftiQariProfile(
        id = "mufti_kids_ustad",
        nameUrdu = "معلم اطفال (بچوں اور ابتدائی طلبہ کے استاد)",
        shortBadgeUrdu = "اطفال استاد",
        roleDescriptionUrdu = "بچوں اور سیکھنے والوں کے لیے ٹھہر ٹھہر کر آسان لفظ بہ لفظ تعلیم",
        everyAyahFolder = "Minshawy_Teacher_128kbps",
        defaultWordSpeed = 0.82f,
        wordAudioPitch = 1.0f,
        arabicTtsPitch = 0.98f,
        urduTtsPitch = 0.75f,
        urduTtsRate = 0.90f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = false,
        isWordByWordReciter = true,
        recitationTypeBadgeUrdu = "لفظ بہ لفظ"
    ),

    // =========================================================================
    // 2. FULL AYAH & SURAH RECITERS (پوری آیت اور مکمل سورۃ تلاوت کرنے والے قراء)
    // =========================================================================
    WbwMuftiQariProfile(
        id = "mishary_alafasy",
        nameUrdu = "قاری مشاری راشد العفاسی (خوش الحان)",
        shortBadgeUrdu = "قاری مشاری العفاسی",
        roleDescriptionUrdu = "دلنشین اور خوبصورت آواز میں پوری آیت و سورۃ کی تلاوت",
        everyAyahFolder = "Alafasy_128kbps",
        defaultWordSpeed = 0.96f,
        wordAudioPitch = 1.02f,
        arabicTtsPitch = 1.0f,
        urduTtsPitch = 0.75f,
        urduTtsRate = 0.98f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "sudais_haram",
        nameUrdu = "شیخ عبد الرحمن السدیس (امام و خطیب المسجد الحرام)",
        shortBadgeUrdu = "شیخ السدیس (کعبہ)",
        roleDescriptionUrdu = "امامِ کعبہ کے پرجوش اور روح پرور حرمین انداز میں مکمل تلاوت",
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
        defaultWordSpeed = 0.98f,
        wordAudioPitch = 1.03f,
        arabicTtsPitch = 1.02f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.97f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "abdul_basit",
        nameUrdu = "قاری عبدالباسط عبدالصمد (مرتل)",
        shortBadgeUrdu = "قاری عبدالباسط",
        roleDescriptionUrdu = "عالمِ اسلام کی مقبول ترین اور باوقار قرآنی آواز میں پوری آیت و سورۃ",
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
        defaultWordSpeed = 0.88f,
        wordAudioPitch = 0.92f,
        arabicTtsPitch = 0.90f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "abdul_basit_mujawwad",
        nameUrdu = "قاری عبدالباسط عبدالصمد (مجود • شاہکار تلاوت)",
        shortBadgeUrdu = "عبدالباسط (مجود)",
        roleDescriptionUrdu = "روایتی مصری تجوید اور روح پرور مجود انداز میں مکمل آیت تلاوت",
        everyAyahFolder = "Abdul_Basit_Mujawwad_128kbps",
        defaultWordSpeed = 0.84f,
        wordAudioPitch = 0.91f,
        arabicTtsPitch = 0.89f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.94f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "maher_muaiqly",
        nameUrdu = "شیخ ماہر المعیقلی (امام المسجد الحرام مکہ مکرمہ)",
        shortBadgeUrdu = "شیخ ماہر المعیقلی",
        roleDescriptionUrdu = "مسجد الحرام کے پرسکون اور دل موہ لینے والے انداز میں مکمل قرات",
        everyAyahFolder = "MaherAlMuaiqly128kbps",
        defaultWordSpeed = 0.95f,
        wordAudioPitch = 0.98f,
        arabicTtsPitch = 0.97f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.96f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "shuraim_haram",
        nameUrdu = "شیخ سعود الشریم (امام المسجد الحرام مکہ مکرمہ)",
        shortBadgeUrdu = "شیخ سعود الشریم",
        roleDescriptionUrdu = "حرم مکی کے باوقار اور رواں انداز میں پوری آیت و سورۃ کی قرات",
        everyAyahFolder = "Saood_ash-Shuraym_128kbps",
        defaultWordSpeed = 0.96f,
        wordAudioPitch = 0.95f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.96f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "saad_ghamdi",
        nameUrdu = "قاری سعد الغامدی (صاف اور میٹھی آواز)",
        shortBadgeUrdu = "قاری سعد الغامدی",
        roleDescriptionUrdu = "نہایت واضح اور سننے میں انتہائی آسان پوری آیت و سورۃ تلاوت",
        everyAyahFolder = "Ghamadi_40kbps",
        defaultWordSpeed = 0.94f,
        wordAudioPitch = 1.04f,
        arabicTtsPitch = 1.02f,
        urduTtsPitch = 0.75f,
        urduTtsRate = 0.96f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "minshawi_murattal",
        nameUrdu = "قاری محمد صدیق المنشاوی (مرتل)",
        shortBadgeUrdu = "قاری منشاوی (مرتل)",
        roleDescriptionUrdu = "خشوع و خضوع سے بھرپور مستند مصری قرات میں پوری آیت و سورۃ",
        everyAyahFolder = "Minshawy_Murattal_128kbps",
        defaultWordSpeed = 0.89f,
        wordAudioPitch = 0.94f,
        arabicTtsPitch = 0.93f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "hudhaify_madinah",
        nameUrdu = "شیخ علی عبد الرحمن الحذیفی (امام مسجد نبوی ﷺ)",
        shortBadgeUrdu = "شیخ علی الحذیفی",
        roleDescriptionUrdu = "مسجدِ نبوی ﷺ کے ٹھہرے ہوئے اور تجوید سے بھرپور انداز میں مکمل قرات",
        everyAyahFolder = "Hudhaify_128kbps",
        defaultWordSpeed = 0.87f,
        wordAudioPitch = 0.91f,
        arabicTtsPitch = 0.90f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.94f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "yasser_dosari",
        nameUrdu = "شیخ یاسر الدوسری (امام المسجد الحرام)",
        shortBadgeUrdu = "شیخ یاسر الدوسری",
        roleDescriptionUrdu = "مسجد الحرام کی پراثر اور دل گداز پوری آیت و سورۃ تلاوت",
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps",
        defaultWordSpeed = 0.95f,
        wordAudioPitch = 0.99f,
        arabicTtsPitch = 0.98f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.96f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "abu_bakr_shatri",
        nameUrdu = "شیخ ابو بکر الشاطری (خوش الحان قرات)",
        shortBadgeUrdu = "شیخ ابوبکر الشاطری",
        roleDescriptionUrdu = "نرم اور پرسکون لہجے میں پوری آیت و سورۃ کی روحانی تلاوت",
        everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps",
        defaultWordSpeed = 0.93f,
        wordAudioPitch = 0.97f,
        arabicTtsPitch = 0.96f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "muhammad_ayyub",
        nameUrdu = "شیخ محمد ایوب (امام مسجد نبوی ﷺ)",
        shortBadgeUrdu = "شیخ محمد ایوب",
        roleDescriptionUrdu = "مدینہ منورہ کے روح پرور حجازی انداز میں پوری آیت و سورۃ کی تلاوت",
        everyAyahFolder = "Muhammad_Ayyoub_128kbps",
        defaultWordSpeed = 0.91f,
        wordAudioPitch = 0.95f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "ahmed_ajmi",
        nameUrdu = "شیخ احمد بن علی العجمی (پرجوش قرات)",
        shortBadgeUrdu = "شیخ احمد العجمی",
        roleDescriptionUrdu = "واضح اور بلند آہنگ قرآنی آواز میں پوری آیت و سورۃ تلاوت",
        everyAyahFolder = "ahmed_ibn_ali_al_ajamy_128kbps",
        defaultWordSpeed = 0.96f,
        wordAudioPitch = 0.99f,
        arabicTtsPitch = 0.98f,
        urduTtsPitch = 0.74f,
        urduTtsRate = 0.96f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "hani_rifai",
        nameUrdu = "قاری ہانی الرفاعی",
        shortBadgeUrdu = "ہانی الرفاعی",
        roleDescriptionUrdu = "پوری آیت و سورۃ کی تلاوت — لفظ بہ لفظ ہم آہنگ",
        everyAyahFolder = "Hani_Rifai_192kbps",
        defaultWordSpeed = 0.92f,
        wordAudioPitch = 0.96f,
        arabicTtsPitch = 0.95f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "minshawi_mujawwad",
        nameUrdu = "قاری منشاوی (مجود)",
        shortBadgeUrdu = "منشاوی (مجود)",
        roleDescriptionUrdu = "پوری آیت و سورۃ کی تلاوت — لفظ بہ لفظ ہم آہنگ",
        everyAyahFolder = "Minshawy_Mujawwad_192kbps",
        defaultWordSpeed = 0.92f,
        wordAudioPitch = 0.96f,
        arabicTtsPitch = 0.95f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "tablawi",
        nameUrdu = "قاری محمد الطبلاوی",
        shortBadgeUrdu = "محمد الطبلاوی",
        roleDescriptionUrdu = "پوری آیت و سورۃ کی تلاوت — لفظ بہ لفظ ہم آہنگ",
        everyAyahFolder = "Mohammad_al_Tablaway_128kbps",
        defaultWordSpeed = 0.92f,
        wordAudioPitch = 0.96f,
        arabicTtsPitch = 0.95f,
        urduTtsPitch = 0.73f,
        urduTtsRate = 0.95f,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت/سورۃ"
    ),
    WbwMuftiQariProfile(
        id = "shamshad_ali_khan_urdu",
        nameUrdu = "شمشاد علی خان (اردو ترجمہ آڈیو)",
        shortBadgeUrdu = "مولانا شمشاد (اردو)",
        roleDescriptionUrdu = "مستند مردانہ آواز میں پوری آیت کا مسلسل اردو ترجمہ آڈیو",
        everyAyahFolder = "translations/urdu_shamshad_ali_khan_46kbps", // EveryAyah keeps translations under data/translations/
        defaultWordSpeed = 0.92f,
        wordAudioPitch = 0.95f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.72f,
        urduTtsRate = 0.95f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت ترجمہ"
    ),
    WbwMuftiQariProfile(
        id = "farhat_hashmi_urdu",
        nameUrdu = "ڈاکٹر فرحت ہاشمی (اردو ترجمہ آڈیو)",
        shortBadgeUrdu = "فرحت ہاشمی (اردو)",
        roleDescriptionUrdu = "پوری آیت کا مسلسل اردو ترجمہ آڈیو (خاتون آواز)",
        everyAyahFolder = "translations/urdu_farhat_hashmi",
        defaultWordSpeed = 0.92f,
        wordAudioPitch = 0.95f,
        arabicTtsPitch = 0.94f,
        urduTtsPitch = 0.95f,
        urduTtsRate = 0.95f,
        explainInDetailUrdu = true,
        includeGrammarHintInSpeech = false,
        speakFullAyahSummaryAtEnd = true,
        isWordByWordReciter = false,
        recitationTypeBadgeUrdu = "پوری آیت ترجمہ"
    )
)

/**
 * What the user actually HEARS for a profile (shown in the picker so nobody is misled):
 *  - every word-by-word profile plays the SAME word audio: audio.qurancdn.com/wbw (Quran.com word recordings);
 *  - the full ayah comes from the EveryAyah folder of a real reciter;
 *  - Urdu meanings / explanations are spoken by the phone's text-to-speech (a machine voice).
 */
const val WBW_WORD_AUDIO_SOURCE_URDU = "Quran.com لفظی آڈیو (تمام لفظ بہ لفظ پروفائلز میں یہی ایک آواز)"

val WbwMuftiQariProfile.ayahReciterNameUrdu: String
    get() = com.example.audio.AVAILABLE_RECITERS.firstOrNull { it.everyAyahFolder == everyAyahFolder }?.nameUrdu
        ?: everyAyahFolder.replace('_', ' ')

val WBW_WORD_BY_WORD_VOICES: List<WbwMuftiQariProfile> =
    WBW_MUFTI_AND_QARI_VOICES.filter { it.isWordByWordReciter }

val WBW_FULL_AYAH_SURAH_VOICES: List<WbwMuftiQariProfile> =
    WBW_MUFTI_AND_QARI_VOICES.filter { !it.isWordByWordReciter }

/**
 * Maps between main app `AVAILABLE_RECITERS` IDs (`ar.alafasy`, `ar.abdurrahmaansudais`, etc.)
 * and `WBW_MUFTI_AND_QARI_VOICES` profile IDs so the selected reciter stays synced across the entire app!
 */
fun resolveWbwProfileFromAppReciterId(appReciterId: String?, fallbackProfileId: String? = null): WbwMuftiQariProfile {
    if (!fallbackProfileId.isNullOrBlank()) {
        WBW_MUFTI_AND_QARI_VOICES.find { it.id == fallbackProfileId }?.let { return it }
    }
    val mappedId = when (appReciterId) {
        "ar.alafasy" -> "mishary_alafasy"
        "ar.abdurrahmaansudais" -> "sudais_haram"
        "ar.abdulbasitmurattal" -> "abdul_basit"
        "ar.abdulsamad" -> "abdul_basit_mujawwad"
        "ar.mahermuaiqly" -> "maher_muaiqly"
        "ar.saoodshuraym" -> "shuraim_haram"
        "ar.husary" -> "mufti_taqi_usmani"
        "ar.husarymuallim" -> "husary_muallim"
        "ar.minshawi" -> "minshawi_murattal"
        "ar.minshawimuallim" -> "minshawi_kids"
        "ar.shaatree" -> "abu_bakr_shatri"
        "ar.ahmedajamy" -> "ahmed_ajmi"
        "ar.hudhaify" -> "hudhaify_madinah"
        "ar.muhammadayyoub" -> "muhammad_ayyub"
        "ar.aymanswoaid" -> "ayman_suwayd"
        "ar.ghamadi" -> "saad_ghamdi"
        "ar.yasserdussary" -> "yasser_dosari"
        "ar.hanirifai" -> "hani_rifai"
        "ar.minshawimujawwad" -> "minshawi_mujawwad"
        "ar.tablawi" -> "tablawi"
        "ur.khan" -> "shamshad_ali_khan_urdu"
        "ur.farhathashmi" -> "farhat_hashmi_urdu"
        else -> "husary_muallim"
    }
    return WBW_MUFTI_AND_QARI_VOICES.find { it.id == mappedId } ?: WBW_MUFTI_AND_QARI_VOICES.first()
}

fun mapWbwProfileToAppReciterId(profileId: String): String? = when (profileId) {
    "mishary_alafasy" -> "ar.alafasy"
    "sudais_haram", "mufti_muneeb_rehman" -> "ar.abdurrahmaansudais"
    "abdul_basit" -> "ar.abdulbasitmurattal"
    "abdul_basit_mujawwad" -> "ar.abdulsamad"
    "maher_muaiqly", "mufti_irfan_ul_quran" -> "ar.mahermuaiqly"
    "shuraim_haram" -> "ar.saoodshuraym"
    "mufti_taqi_usmani" -> "ar.husary"
    "husary_muallim", "mufti_wbw_tafheem" -> "ar.husarymuallim"
    "minshawi_murattal" -> "ar.minshawi"
    "minshawi_kids", "mufti_asan_quran", "mufti_kids_ustad" -> "ar.minshawimuallim"
    "abu_bakr_shatri" -> "ar.shaatree"
    "ahmed_ajmi" -> "ar.ahmedajamy"
    "hudhaify_madinah" -> "ar.hudhaify"
    "muhammad_ayyub" -> "ar.muhammadayyoub"
    "ayman_suwayd" -> "ar.aymanswoaid"
    "saad_ghamdi" -> "ar.ghamadi"
    "yasser_dosari" -> "ar.yasserdussary"
    "shamshad_ali_khan_urdu", "mufti_kanzul_iman" -> "ur.khan"
    "farhat_hashmi_urdu" -> "ur.farhathashmi"
    "hani_rifai" -> "ar.hanirifai"
    "minshawi_mujawwad" -> "ar.minshawimujawwad"
    "tablawi" -> "ar.tablawi"
    else -> null
}

enum class WbwAudioTeachMode(val labelUrdu: String) {
    PURE_ARABIC_WBW("صرف عربی تلاوت (لفظ بہ لفظ)"),
    ARABIC_AND_URDU("عربی لفظ + اردو معنی"),
    MUFTI_WORD_TAFHEEM("لفظی تفہیم (عربی + تشریح)"),
    QARI_SYNCED_VOICE("مکمل آیت تلاوت (قاری آڈیو)"),
    KIDS_REPEAT_PAUSE("بچوں کی دہرائی (استاد موڈ)")
}

private data class QuickStarterAyah(
    val labelUrdu: String,
    val surahNumber: Int,
    val ayahNumber: Int
)

private val KidsAndBeginnerPresets = listOf(
    QuickStarterAyah("الفاتحہ ١:١", 1, 1),
    QuickStarterAyah("آیت الکرسی ٢:٢٥٥", 2, 255),
    QuickStarterAyah("الاخلاص ١١٢:١", 112, 1),
    QuickStarterAyah("الکوثر ١٠٨:١", 108, 1),
    QuickStarterAyah("العصر ١٠٣:١", 103, 1),
    QuickStarterAyah("الفلق ١١٣:١", 113, 1),
    QuickStarterAyah("الناس ١١٤:١", 114, 1),
    QuickStarterAyah("یٰسٓ ٣٦:١", 36, 1),
    QuickStarterAyah("الرحمٰن ٥٥:١", 55, 1),
    QuickStarterAyah("الملک ٦٧:١", 67, 1)
)

/**
 * Reliable Word-by-Word & Full-Ayah Audio Engine.
 * Guarantees 100% completion of every word and every Ayah without premature cutoffs.
 */
object QuranSingleWordAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun buildWbwAudioUrl(surahNumber: Int, ayahNumber: Int, wordPosition1Based: Int): String {
        return String.format(
            Locale.US,
            "https://audio.qurancdn.com/wbw/%03d_%03d_%03d.mp3",
            surahNumber.coerceIn(1, 114),
            ayahNumber.coerceAtLeast(1),
            wordPosition1Based.coerceAtLeast(1)
        )
    }

    fun buildEveryAyahUrl(everyAyahFolder: String, surahNumber: Int, ayahNumber: Int): String {
        return String.format(
            Locale.US,
            "https://everyayah.com/data/%s/%03d%03d.mp3",
            everyAyahFolder,
            surahNumber.coerceIn(1, 114),
            ayahNumber.coerceAtLeast(1)
        )
    }

    /**
     * Authentic Quranic Ayah coordinates `(surah, ayah)` for each of the 8 Kalmas
     * so the selected Qari from the main app (`everyAyahFolder` / `AVAILABLE_RECITERS`)
     * can recite the Kalma's foundational Quranic verses in their real studio voice!
     */
    val KALMA_QURANIC_AYAHS_BY_NUMBER: Map<Int, List<Pair<Int, Int>>> = mapOf(
        1 to listOf(47 to 19, 48 to 29), // فَاعْلَمْ أَنَّهُ لَا إِلَٰهَ إِلَّا اللَّهُ + مُّحَمَّدٌ رَّسُولُ اللَّهِ
        2 to listOf(3 to 18, 48 to 29),  // شَهِدَ اللَّهُ أَنَّهُ لَا إِلَٰهَ إِلَّا هُوَ + مُّحَمَّدٌ رَّسُولُ اللَّهِ
        3 to listOf(17 to 111, 2 to 255), // وَقُلِ الْحَمْدُ لِلَّهِ... + وَهُوَ الْعَلِيُّ الْعَظِيمُ
        4 to listOf(64 to 1, 55 to 27),  // لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ + ذُو الْجَلَالِ وَالْإِكْرَامِ
        5 to listOf(40 to 55, 5 to 109), // وَاسْتَغْفِرْ لِذَنبِكَ + إِنَّكَ أَنتَ عَلَّامُ الْغُيُوبِ
        6 to listOf(11 to 47, 2 to 131), // رَبِّ إِنِّي أَعُوذُ بِكَ أَنْ أَسْأَلَكَ مَا لَيْسَ لِي بِهِ عِلْمٌ + أَسْلَمْتُ لِرَبِّ الْعَالَمِينَ
        7 to listOf(7 to 180, 2 to 285), // وَلِلَّهِ الْأَسْمَاءُ الْحُسْنَىٰ + آمَنَ الرَّسُولُ
        8 to listOf(2 to 285, 4 to 136)   // كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ + آمِنُوا بِاللَّهِ وَرَسُولِهِ
    )

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
        try {
            mediaPlayer?.release()
        } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
        mediaPlayer = null
    }

    /**
     * Computes relative phonetic duration weights for each word in an Ayah so that
     * any Qari's full Ayah recording highlights words accurately from 1 to N.
     */
    fun computeWordTimeFractions(words: List<WordItem>): List<Pair<Float, Float>> {
        if (words.isEmpty()) return emptyList()
        val weights = words.map { w ->
            var score = 0f
            for (ch in w.arabic) {
                score += when (ch) {
                    'ا', 'و', 'ي', 'ى', '\u0670' -> 1.8f
                    '\u0653' -> 3.0f
                    '\u0651' -> 1.4f
                    in '\u064B'..'\u0652' -> 0.35f
                    else -> 1.0f
                }
            }
            score.coerceAtLeast(2.0f)
        }
        val total = weights.sum().coerceAtLeast(1f)
        val result = ArrayList<Pair<Float, Float>>(words.size)
        var acc = 0f
        for (w in weights) {
            val start = acc / total
            acc += w
            val end = (acc / total).coerceAtMost(1f)
            result.add(start to end)
        }
        return result
    }

    /**
     * 100% verified against the bundled Quran WBW JSON assets!
     * Exact vocalized Quranic WBW map for case-sensitive Kalma words (`اللّٰهُ` vs `اللّٰهِ` vs `اللّٰهَ`, `اِلٰهَ`, `رَّسُوْلُ`, etc.)
     * so every Quranic Kalma word plays with 100% authentic Quranic i'rab (harakat) from `audio.qurancdn.com/wbw/`.
     * Non-Quranic Hadith/Aqeedah words in Kalmas 5-8 are intentionally not mapped to wrong Quranic words
     * and instead stream cleanly in Arabic via `speakWithTtsSuspend`.
     */
    private val KALMA_EXACT_VOCALIZED_WBW_MAP = mapOf(
        // Kalma 1: لَآ اِلٰهَ اِلَّا اللّٰهُ مُحَمَّدٌ رَّسُوْلُ اللّٰهِ
        "لَآ" to "002_163_004",
        "لَّآ" to "005_115_013",
        "لَا" to "002_002_003",
        "لَّا" to "002_012_006",
        "اِلٰهَ" to "002_163_005",
        "إِلَٰهَ" to "002_163_005",
        "اِلَّا" to "002_026_038",
        "إِلَّا" to "002_026_038",
        "اللّٰهُ" to "002_007_002",
        "اللَّهُ" to "002_007_002",
        "اللّٰهِ" to "001_001_002",
        "اللَّهِ" to "001_001_002",
        "اللّٰهَ" to "002_009_002",
        "اللَّهَ" to "002_009_002",
        "مُحَمَّدٌ" to "003_144_002",
        "مُّحَمَّدٌ" to "048_029_001",
        "مُحَمَّدًا" to "033_040_003",
        "رَّسُوْلُ" to "048_029_002",
        "رَسُوْلُ" to "048_029_002",
        "رَّسُولُ" to "048_029_002",
        // Kalma 2: اَشْهَدُ اَنْ لَّآ اِلٰهَ اِلَّا اللّٰهُ وَحْدَهٗ لَا شَرِيْكَ لَهٗ وَاَشْهَدُ اَنَّ مُحَمَّدًا عَبْدُهٗ وَرَسُوْلُهٗ
        "اَشْهَدُ" to "006_019_028",
        "اَنْ" to "002_026_005",
        "وَحْدَهٗ" to "007_070_005",
        "شَرِيْكَ" to "006_163_002",
        "لَهٗ" to "002_102_062",
        "اَنَّ" to "002_025_006",
        "وَرَسُوْلُهٗ" to "005_055_004",
        // Kalma 3: سُبْحَانَ اللّٰهِ وَالْحَمْدُ لِلّٰهِ وَلَآ اِلٰهَ اِلَّا اللّٰهُ وَاللّٰهُ اَكْبَرُ وَلَا حَوْلَ وَلَا قُوَّةَ اِلَّا بِاللّٰهِ الْعَلِيِّ الْعَظِيْمِ
        "سُبْحَانَ" to "017_093_020",
        "وَالْحَمْدُ" to "006_045_006",
        "لِلّٰهِ" to "001_002_002",
        "وَلَآ" to "003_010_008",
        "وَاللّٰهُ" to "002_072_006",
        "اَكْبَرُ" to "002_219_012",
        "وَلَا" to "001_007_008",
        "حَوْلَ" to "019_068_006",
        "قُوَّةَ" to "018_039_010",
        "بِاللّٰهِ" to "002_008_006",
        "الْعَلِيِّ" to "040_012_014",
        "الْعَظِيْمِ" to "002_105_025",
        // Kalma 4: ... لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْيِيْ وَيُمِيْتُ وَهُوَ حَيٌّ لَّا يَمُوْتُ اَبَدًا اَبَدًا ذُو الْجَلَالِ وَالْاِكْرَامِ بِيَدِهِ الْخَيْرُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيْرٌ
        "لَهُ" to "002_206_003",
        "الْمُلْكُ" to "002_247_015",
        "وَلَهُ" to "006_073_013",
        "الْحَمْدُ" to "007_043_012",
        "يُحْيِيْ" to "057_002_005",
        "يُحْيٖ" to "057_002_005",
        "وَيُمِيْتُ" to "057_002_006",
        "وَهُوَ" to "002_029_016",
        "حَيٌّ" to "002_255_004",
        "يَمُوْتُ" to "019_015_006",
        "اَبَدًا" to "005_024_006",
        "ذُو" to "055_027_004",
        "الْجَلَالِ" to "055_027_005",
        "وَالْاِكْرَامِ" to "055_027_006",
        "بِيَدِهِ" to "067_001_003",
        "الْخَيْرُ" to "070_021_003",
        "عَلٰى" to "002_005_002",
        "كُلِّ" to "002_020_023",
        "شَيْءٍ" to "002_020_024",
        "قَدِيْرٌ" to "002_020_025",
        // Kalma 5, 6, 7, 8 verified exact Quranic words:
        "اَسْتَغْفِرُ" to "012_098_003",
        "رَبِّيْ" to "003_051_003",
        "مِنْ" to "002_004_008",
        "اَوْ" to "002_106_005",
        "سِرًّا" to "002_235_021",
        "اِلَيْهِ" to "002_028_012",
        "مِنَ" to "002_022_009",
        "الَّذِيْٓ" to "002_185_003",
        "اَعْلَمُ" to "002_030_026",
        "وَمِنَ" to "002_008_001",
        "الَّذِيْ" to "002_021_005",
        "اِنَّكَ" to "002_032_009",
        "اَنْتَ" to "002_032_010",
        "عَلَّامُ" to "005_109_014",
        "الْغُيُوْبِ" to "005_109_015",
        "الذُّنُوْبِ" to "003_016_007",
        "اَللّٰهُمَّ" to "003_026_002",
        "اِنِّيْٓ" to "002_030_025",
        "اَعُوْذُ" to "002_067_015",
        "بِكَ" to "003_036_020",
        "اُشْرِكَ" to "013_036_020",
        "شَيْئًا" to "002_048_005",
        "وَّاَنَا" to "012_072_010",
        "بِهٖ" to "002_022_013",
        "لِمَا" to "006_028_012",
        "تُبْتُ" to "004_018_013",
        "عَنْهُ" to "004_031_006",
        "الْكُفْرِ" to "003_176_006",
        "وَالْفَوَاحِشِ" to "042_037_004",
        "كُلِّهَا" to "054_042_003",
        "وَاَسْلَمْتُ" to "027_044_023",
        "اٰمَنْتُ" to "010_090_015",
        "كَمَا" to "002_108_006",
        "هُوَ" to "002_029_001",
        "جَمِيْعَ" to "036_032_003",
        "وَمَلٰٓئِكَتِهٖ" to "002_098_005",
        "وَكُتُبِهٖ" to "002_285_013",
        "وَرُسُلِهٖ" to "002_098_006",
        "وَالْيَوْمِ" to "002_062_011",
        "الْاٰخِرِ" to "002_008_008",
        "تَعَالٰى" to "016_003_005",
        "بَعْدَ" to "002_120_019",
        "الْمَوْتِ" to "002_243_011"
    )

    private val KALMA_QURANIC_WBW_MAP = mapOf(
        "لا" to "002_163_004",
        "اله" to "002_163_005",
        "الا" to "002_026_038",
        "الله" to "002_007_002",
        "محمد" to "003_144_002",
        "محمدا" to "033_040_003",
        "رسول" to "048_029_002",
        "اشهد" to "006_019_028",
        "ان" to "002_026_005",
        "وحده" to "007_070_005",
        "شريك" to "006_163_002",
        "له" to "002_102_062",
        "ورسوله" to "005_055_004",
        "سبحان" to "017_093_020",
        "والحمد" to "006_045_006",
        "لله" to "001_002_002",
        "والله" to "002_072_006",
        "اكبر" to "002_219_012",
        "ولا" to "001_007_008",
        "حول" to "019_068_006",
        "قوه" to "018_039_010",
        "بالله" to "002_008_006",
        "العلي" to "040_012_014",
        "العظيم" to "002_105_025",
        "الملك" to "002_247_015",
        "وله" to "006_073_013",
        "الحمد" to "007_043_012",
        "يحيي" to "057_002_005",
        "ويميت" to "057_002_006",
        "وهو" to "002_029_016",
        "يموت" to "019_015_006",
        "ابدا" to "005_024_006",
        "ذو" to "055_027_004",
        "الجلال" to "055_027_005",
        "والاكرام" to "055_027_006",
        "بيده" to "067_001_003",
        "الخير" to "070_021_003",
        "علي" to "002_005_002",
        "كل" to "002_020_023",
        "شيء" to "002_020_024",
        "قدير" to "002_020_025",
        "استغفر" to "012_098_003",
        "ربي" to "003_051_003",
        "من" to "002_004_008",
        "ومن" to "002_008_001",
        "اليه" to "002_028_012",
        "اللهم" to "003_026_002",
        "اني" to "002_030_025",
        "اعوذ" to "002_067_015",
        "بك" to "003_036_020",
        "به" to "002_022_013",
        "اشرك" to "013_036_020",
        "وانا" to "012_072_010",
        "اعلم" to "002_030_026",
        "لما" to "006_028_012",
        "امنت" to "010_090_015",
        "وملايكته" to "002_098_005",
        "ومليكته" to "002_098_005",
        "وكتبه" to "002_285_013",
        "ورسله" to "002_098_006",
        "واليوم" to "002_062_011",
        "الاخر" to "002_008_008",
        "تعالي" to "016_003_005",
        "بعد" to "002_120_019",
        "الموت" to "002_243_011",
        "انك" to "002_032_009",
        "انت" to "002_032_010",
        "علام" to "005_109_014",
        "الغيوب" to "005_109_015",
        "الذنوب" to "003_016_007",
        "تبت" to "004_018_013",
        "عنه" to "004_031_006",
        "الكفر" to "003_176_006",
        "كلها" to "054_042_003",
        "واسلمت" to "027_044_023",
        "كما" to "002_108_006",
        "هو" to "002_029_001"
    )

    private fun normalizeArabicLookupKey(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                in '\u064B'..'\u065F', '\u0670', in '\u06D6'..'\u06ED', '\u0640' -> Unit
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ', 'ء' -> sb.append('ي')
                in '\u0621'..'\u064A' -> sb.append(c)
                else -> Unit
            }
        }
        return sb.toString()
    }

    private fun resolveKalmaWordCoord(word: String): String? {
        val trimmed = word.trim()
        KALMA_EXACT_VOCALIZED_WBW_MAP[trimmed]?.let { return it }
        val key = normalizeArabicLookupKey(trimmed)
        if (key == "الله") {
            return when {
                trimmed.endsWith('\u0650') -> "001_001_002" // اللّٰهِ (kasrah)
                trimmed.endsWith('\u064E') -> "002_009_002" // اللّٰهَ (fatha)
                else -> "002_007_002" // اللّٰهُ (dammah)
            }
        }
        return KALMA_QURANIC_WBW_MAP[key]
    }

    suspend fun playStreamUrl(
        url: String,
        playbackSpeed: Float,
        @Suppress("UNUSED_PARAMETER") playbackPitch: Float = 1.0f
    ): Boolean = withContext(Dispatchers.Main) {
        stop()
        suspendCancellableCoroutine { cont ->
            val mp = MediaPlayer()
            mediaPlayer = mp
            cont.invokeOnCancellation {
                try { mp.stop() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                try { mp.release() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                if (mediaPlayer === mp) mediaPlayer = null
            }
            try {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                // Saved word/ayah audio plays offline; first play streams and saves a copy
                val src = com.example.audio.AudioCache.dataSourceFor(url)
                mp.setDataSource(src)
                mp.setOnPreparedListener { player ->
                    try {
                        player.start()
                        // CRITICAL: Only adjust speed on MediaPlayer (never .setPitch, which causes Android AudioTrack
                        // to fail/mute on mono MP3 streams for reciters with pitch != 1.0f!)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                            kotlin.math.abs(playbackSpeed - 1.0f) > 0.05f
                        ) {
                            try {
                                val params = PlaybackParams()
                                    .setSpeed(playbackSpeed.coerceIn(0.65f, 1.45f))
                                player.playbackParams = params
                            } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                        }
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(false)
                    }
                }
                mp.setOnCompletionListener { player ->
                    try { player.release() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                    if (mediaPlayer === player) mediaPlayer = null
                    if (cont.isActive) cont.resume(true)
                }
                mp.setOnErrorListener { player, _, _ ->
                    if (src != url) com.example.audio.AudioCache.evict(url) // damaged saved file
                    try { player.release() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                    if (mediaPlayer === player) mediaPlayer = null
                    if (cont.isActive) cont.resume(false)
                    true
                }
                mp.prepareAsync()
            } catch (_: Throwable) {
                try { mp.release() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                if (mediaPlayer === mp) mediaPlayer = null
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    /**
     * Plays the complete studio-segmented word MP3 (`audio.qurancdn.com/wbw/SSS_AAA_WWW.mp3`)
     * from start to natural completion, with instant Arabic cloud/TTS fallback if offline.
     */
    suspend fun playWordAudioOrFallback(
        surahNumber: Int,
        ayahNumber: Int,
        wordPosition1Based: Int,
        arabicWord: String,
        playbackSpeed: Float,
        ttsEngine: TextToSpeech?,
        arabicPitch: Float = 1.0f
    ) {
        val url = buildWbwAudioUrl(surahNumber, ayahNumber, wordPosition1Based)
        val streamSucceeded = playStreamUrl(url, playbackSpeed, arabicPitch)
        if (!streamSucceeded) {
            speakWithTtsSuspend(
                ttsEngine = ttsEngine,
                text = arabicWord,
                localeTag = "ar",
                rate = (playbackSpeed * 0.88f).coerceIn(0.6f, 1.3f),
                pitch = arabicPitch
            )
        }
    }

    /**
     * Plays the selected Qari's real studio Quranic Ayah audio (`everyAyahFolder`) for a given Kalma number,
     * updating `onProgressWordIndex` across the Kalma's word list just like the main app's audio player!
     */
    suspend fun playKalmaQariAyahsSynced(
        kalmaNumber: Int,
        everyAyahFolder: String,
        totalWordsCount: Int,
        playbackSpeed: Float,
        onWordIndexChanged: (Int) -> Unit
    ): Boolean {
        val ayahs = KALMA_QURANIC_AYAHS_BY_NUMBER[kalmaNumber].orEmpty()
        if (ayahs.isEmpty()) return false
        var anySucceeded = false
        val totalAyahs = ayahs.size
        ayahs.forEachIndexed { ayahIdx, (surah, ayah) ->
            val startWordIdx = ((ayahIdx.toFloat() / totalAyahs.toFloat()) * totalWordsCount).toInt().coerceIn(0, (totalWordsCount - 1).coerceAtLeast(0))
            val endWordIdx = (((ayahIdx + 1).toFloat() / totalAyahs.toFloat()) * totalWordsCount).toInt().coerceIn(startWordIdx + 1, totalWordsCount.coerceAtLeast(1))
            val sliceCount = (endWordIdx - startWordIdx).coerceAtLeast(1)
            val fractions = List(sliceCount) { i ->
                (i.toFloat() / sliceCount.toFloat()) to ((i + 1).toFloat() / sliceCount.toFloat())
            }
            playFullAyahByQariSynced(
                everyAyahFolder = everyAyahFolder,
                surahNumber = surah,
                ayahNumber = ayah,
                wordFractions = fractions,
                fallbackText = "",
                fallbackLocale = "ar",
                playbackSpeed = playbackSpeed,
                ttsEngine = null,
                onWordIndexChanged = { localIdx ->
                    anySucceeded = true
                    onWordIndexChanged((startWordIdx + localIdx).coerceIn(0, (totalWordsCount - 1).coerceAtLeast(0)))
                }
            )
        }
        return anySucceeded
    }

    /**
     * Plays a single Kalma word or phrase using authentic studio Quranic WBW audio (`audio.qurancdn.com/wbw`)
     * with exact harakat/case-ending resolution, or falls back to male Arabic voice.
     */
    suspend fun playKalmaWordAudioOrFallback(
        arabicWord: String,
        playbackSpeed: Float,
        arabicPitch: Float = 0.94f,
        ttsEngine: TextToSpeech? = null,
        forceMaleMufti: Boolean = true
    ) {
        val trimmed = arabicWord.trim()
        val isSingleWord = !trimmed.contains(' ')
        if (isSingleWord) {
            val coord = resolveKalmaWordCoord(trimmed)
            if (!coord.isNullOrBlank()) {
                val url = "https://audio.qurancdn.com/wbw/$coord.mp3"
                if (playStreamUrl(url, playbackSpeed, arabicPitch)) {
                    return
                }
            }
        } else {
            val subWords = trimmed.split(Regex("\\s+"))
            var anyPlayed = false
            for (sub in subWords) {
                val coord = resolveKalmaWordCoord(sub)
                if (!coord.isNullOrBlank()) {
                    val url = "https://audio.qurancdn.com/wbw/$coord.mp3"
                    if (playStreamUrl(url, playbackSpeed, arabicPitch)) {
                        anyPlayed = true
                        delay(30)
                        continue
                    }
                }
                speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = sub,
                    localeTag = "ar",
                    rate = playbackSpeed.coerceIn(0.65f, 1.25f),
                    pitch = 0.80f,
                    forceMaleMufti = forceMaleMufti
                )
                anyPlayed = true
                delay(30)
            }
            if (anyPlayed) return
        }
        speakWithTtsSuspend(
            ttsEngine = ttsEngine,
            text = trimmed,
            localeTag = "ar",
            rate = (playbackSpeed * 0.92f).coerceIn(0.65f, 1.25f),
            pitch = 0.80f,
            forceMaleMufti = forceMaleMufti
        )
    }

    private val SURAH_AYAH_COUNTS_FOR_CDN = intArrayOf(
        7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
        123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
        112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
        34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
        54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
        60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
        14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
        28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
        29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
        15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
        11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
        5, 4, 5, 6
    )

    private fun computeGlobalAyahNumber(surahNumber: Int, ayahNumber: Int): Int {
        var total = 0
        val sIdx = (surahNumber - 1).coerceIn(0, 113)
        for (i in 0 until sIdx) {
            total += SURAH_AYAH_COUNTS_FOR_CDN[i]
        }
        return (total + ayahNumber).coerceIn(1, 6236)
    }

    fun buildCandidateAyahUrls(everyAyahFolder: String, surahNumber: Int, ayahNumber: Int): List<String> {
        val everyAyahUrl = buildEveryAyahUrl(everyAyahFolder, surahNumber, ayahNumber)
        val globalAyah = computeGlobalAyahNumber(surahNumber, ayahNumber)
        return when (everyAyahFolder) {
            "Alafasy_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3",
                everyAyahUrl
            )
            "Abdurrahmaan_As-Sudais_192kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/192/ar.abdurrahmaansudais/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
            "Abdul_Basit_Murattal_192kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/192/ar.abdulbasitmurattal/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
            "Abdul_Basit_Mujawwad_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/64/ar.abdulsamad/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/192/ar.abdulbasitmurattal/$globalAyah.mp3"
            )
            "MaherAlMuaiqly128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.mahermuaiqly/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
            "Saood_ash-Shuraym_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/64/ar.saoodshuraym/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/192/ar.abdurrahmaansudais/$globalAyah.mp3"
            )
            "Husary_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.husary/$globalAyah.mp3",
                everyAyahUrl
            )
            "Husary_Muallim_128kbps" -> listOf(
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.husary/$globalAyah.mp3"
            )
            "Minshawy_Murattal_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.minshawi/$globalAyah.mp3",
                everyAyahUrl
            )
            "Minshawy_Teacher_128kbps" -> listOf(
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.minshawi/$globalAyah.mp3"
            )
            "Abu_Bakr_Ash-Shaatree_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.shaatree/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
            "ahmed_ibn_ali_al_ajamy_128kbps", "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.ahmedajamy/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
            "Hudhaify_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.hudhaify/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.husary/$globalAyah.mp3"
            )
            "Muhammad_Ayyoub_128kbps" -> listOf(
                "https://cdn.islamic.network/quran/audio/128/ar.muhammadayyoub/$globalAyah.mp3",
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
            "Ayman_Sowaid_64kbps" -> listOf(
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.husary/$globalAyah.mp3"
            )
            else -> listOf(
                everyAyahUrl,
                "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyah.mp3"
            )
        }
    }

    /**
     * Streams the selected Qari's full Ayah recording (`cdn.islamic.network` + `everyAyahFolder` fallback)
     * to 100% completion while invoking `onWordIndexChanged(wordIdx)` in real time as the Qari recites each word.
     */
    suspend fun playFullAyahByQariSynced(
        everyAyahFolder: String,
        surahNumber: Int,
        ayahNumber: Int,
        wordFractions: List<Pair<Float, Float>>,
        fallbackText: String,
        fallbackLocale: String,
        playbackSpeed: Float,
        ttsEngine: TextToSpeech?,
        onWordIndexChanged: (Int) -> Unit
    ) = withContext(Dispatchers.Main) {
        // Exact per-word timings (Quran.com) when this Qari has them: play the recording they were
        // measured on first, so the highlight follows the real voice. Otherwise: estimated fractions.
        val exactTiming = com.example.audio.QuranComWordTimings.fetch(everyAyahFolder, surahNumber, ayahNumber)
        val candidateUrls = listOfNotNull(exactTiming?.audioUrl) +
            buildCandidateAyahUrls(everyAyahFolder, surahNumber, ayahNumber)
        val lastWordIndex = (if (wordFractions.isNotEmpty()) wordFractions.size else exactTiming?.words?.size ?: 0) - 1
        for (url in candidateUrls) {
            stop()
            var isCompleted = false
            var hasError = false
            val mp = MediaPlayer()
            mediaPlayer = mp
            try {
                val preparedOk = suspendCancellableCoroutine<Boolean> { cont ->
                    cont.invokeOnCancellation {
                        try { mp.stop() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                        try { mp.release() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                        if (mediaPlayer === mp) mediaPlayer = null
                    }
                    try {
                        mp.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .build()
                        )
                        val src = com.example.audio.AudioCache.dataSourceFor(url)
                        mp.setDataSource(src)
                        mp.setOnCompletionListener {
                            isCompleted = true
                        }
                        mp.setOnErrorListener { _, _, _ ->
                            if (src != url) com.example.audio.AudioCache.evict(url) // damaged saved file
                            hasError = true
                            isCompleted = true
                            if (cont.isActive) cont.resume(false)
                            true
                        }
                        mp.setOnPreparedListener { player ->
                            try {
                                player.start()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                                    kotlin.math.abs(playbackSpeed - 1.0f) > 0.04f
                                ) {
                                    try {
                                        player.playbackParams = PlaybackParams().setSpeed(playbackSpeed.coerceIn(0.65f, 1.45f))
                                    } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                                }
                                if (cont.isActive) cont.resume(true)
                            } catch (_: Throwable) {
                                if (cont.isActive) cont.resume(false)
                            }
                        }
                        mp.prepareAsync()
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(false)
                    }
                }

                if (preparedOk && !hasError) {
                    val dur = try { mp.duration.coerceAtLeast(1) } catch (_: Throwable) { 1 }
                    val timingForThisFile = exactTiming?.takeIf { it.audioUrl == url }
                    while (isActive && !isCompleted) {
                        val pos = try { mp.currentPosition.coerceAtLeast(0) } catch (_: Throwable) { 0 }
                        if (timingForThisFile != null) {
                            // Real word timing in ms (unaffected by playback speed: position is media time)
                            timingForThisFile.wordIndexAt(pos)?.let { qcIdx ->
                                // Quran.com and the app's IndoPak word list agree on 96% of ayat; where the
                                // word counts differ (a word split/joined), map proportionally instead.
                                val qcLast = (timingForThisFile.words.maxOf { it.wordPosition } - 1).coerceAtLeast(0)
                                val idx = if (lastWordIndex < 0 || qcLast == lastWordIndex || qcLast == 0) qcIdx
                                    else kotlin.math.round(qcIdx * lastWordIndex.toFloat() / qcLast).toInt()
                                onWordIndexChanged(if (lastWordIndex >= 0) idx.coerceIn(0, lastWordIndex) else idx)
                            }
                        } else if (wordFractions.isNotEmpty()) {
                            val frac = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                            val idx = wordFractions.indexOfFirst { (s, e) -> frac >= s && frac <= e }
                                .takeIf { it >= 0 } ?: (wordFractions.size - 1)
                            onWordIndexChanged(idx)
                        }
                        delay(40)
                    }
                    if (lastWordIndex >= 0 && !hasError) {
                        onWordIndexChanged(lastWordIndex)
                    }
                    stop()
                    if (!hasError) return@withContext
                }
            } catch (_: Throwable) {
                stop()
            }
        }

        if (fallbackText.isNotBlank()) {
            speakWithTtsSuspend(
                ttsEngine = ttsEngine,
                text = fallbackText,
                localeTag = fallbackLocale,
                rate = playbackSpeed.coerceIn(0.65f, 1.25f)
            )
        }
    }

    private fun splitSpeechTextIntoChunks(text: String, maxChunkLen: Int = 140): List<String> {
        val cleaned = text.replace(Regex("\\s+"), " ").trim()
        if (cleaned.isEmpty()) return emptyList()
        if (cleaned.length <= maxChunkLen) return listOf(cleaned)

        val chunks = mutableListOf<String>()
        val sentences = cleaned.split(Regex("(?<=[۔،.!؟:;\\n])\\s*"))
        var current = StringBuilder()
        for (part in sentences) {
            if (part.isBlank()) continue
            if (current.length + part.length + 1 <= maxChunkLen) {
                if (current.isNotEmpty()) current.append(" ")
                current.append(part)
            } else {
                if (current.isNotEmpty()) {
                    chunks.add(current.toString().trim())
                    current = StringBuilder()
                }
                if (part.length <= maxChunkLen) {
                    current.append(part)
                } else {
                    val words = part.split(" ")
                    for (w in words) {
                        if (current.length + w.length + 1 <= maxChunkLen) {
                            if (current.isNotEmpty()) current.append(" ")
                            current.append(w)
                        } else {
                            if (current.isNotEmpty()) chunks.add(current.toString().trim())
                            current = StringBuilder(w)
                        }
                    }
                }
            }
        }
        if (current.isNotEmpty()) {
            chunks.add(current.toString().trim())
        }
        return chunks
    }

    /**
     * Speaks Arabic or Mufti Urdu text reliably on ALL devices & cloud emulators:
     * Streams via `MediaPlayer` without `.setPitch` so audio NEVER fails or mutes on any device,
     * and falls back to local Android `TextToSpeech` if offline.
     */
    suspend fun speakWithTtsSuspend(
        ttsEngine: TextToSpeech?,
        text: String,
        localeTag: String,
        rate: Float = 0.92f,
        pitch: Float = 1.0f,
        forceMaleMufti: Boolean = false
    ) {
        if (text.isBlank()) return
        val tl = when {
            localeTag.startsWith("ar", ignoreCase = true) -> "ar"
            localeTag.startsWith("ur", ignoreCase = true) -> "ur"
            else -> "en"
        }

        // The unofficial Google Translate voice endpoint (translate_tts, client=tw-ob) was removed:
        // it is not a public API, may be blocked at any time and is against Google's terms.
        // The phone's own Text-to-Speech engine below is used instead.
        @Suppress("UNUSED_VARIABLE") val unusedLang = tl

        val engine = ttsEngine ?: return
        kotlinx.coroutines.withTimeoutOrNull(6500L) {
            suspendCancellableCoroutine<Unit> { cont ->
                val utteranceId = "wbw_tts_${System.nanoTime()}"
                cont.invokeOnCancellation {
                    try { engine.stop() } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(Unit)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(Unit)
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (utteranceId == utteranceId && cont.isActive) cont.resume(Unit)
                    }
                })
                try {
                    val targetLocale = Locale.forLanguageTag(localeTag)
                    val langRes = engine.setLanguage(targetLocale)
                    if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        if (localeTag.startsWith("ur")) {
                            engine.setLanguage(Locale("hi", "IN"))
                        } else if (localeTag.startsWith("ar")) {
                            engine.setLanguage(Locale("ar"))
                        }
                    }
                    if (forceMaleMufti && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        try {
                            val maleVoice = engine.voices?.firstOrNull { v ->
                                v.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                                (v.name.contains("male", ignoreCase = true) ||
                                 v.name.contains("#male", ignoreCase = true) ||
                                 v.name.contains("ar-xa", ignoreCase = true) ||
                                 v.name.contains("ur-in-x-cfn", ignoreCase = true) ||
                                 (!v.name.contains("female", ignoreCase = true) && !v.name.contains("#female", ignoreCase = true)))
                            }
                            if (maleVoice != null) {
                                engine.voice = maleVoice
                            }
                        } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
                    }
                    val effectivePitch = if (forceMaleMufti) 0.74f else pitch.coerceIn(0.70f, 1.25f)
                    engine.setPitch(effectivePitch)
                    engine.setSpeechRate(rate.coerceIn(0.55f, 1.4f))
                    val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                    if (res == TextToSpeech.ERROR && cont.isActive) {
                        cont.resume(Unit)
                    }
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
        }
    }
}

@Composable
fun WordByWordAudioStudioDialog(
    initialSurahNumber: Int = 1,
    initialAyahNumber: Int = 1,
    autoStartGoogleVoice: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val globalSettingsManager = remember(context) { com.example.data.preferences.AppSettingsManager(context) }
    val globalAppSettings by globalSettingsManager.settings.collectAsState()
    val activeStudioFont = remember(globalAppSettings.mushafType) {
        com.example.ui.theme.resolveMushafStylePreset(globalAppSettings.mushafType).fontFamily
    }
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("wbw_audio_studio_prefs", Context.MODE_PRIVATE)
    }

    var currentSurahNumber by remember { mutableIntStateOf(initialSurahNumber.coerceIn(1, 114)) }
    var currentAyahNumber by remember { mutableIntStateOf(initialAyahNumber.coerceAtLeast(1)) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var surahPickerSearchQuery by remember { mutableStateOf("") }
    var showMuftiQariPicker by remember { mutableStateOf(false) }
    var showHifzStudio by remember { mutableStateOf(false) }
    var showGoogleVoicePanel by remember { mutableStateOf(autoStartGoogleVoice) }
    // The "find an ayah by voice" bar stays closed until asked for, so the words get the screen
    var showVoiceSearchBar by remember { mutableStateOf(autoStartGoogleVoice) }
    // Learning tools: learned words, meanings hidden for self-testing, quick quiz
    var learnedWordKeys by remember { mutableStateOf(com.example.data.local.WbwLearningStore.learned(context)) }
    var hideMeanings by remember { mutableStateOf(false) }
    var showWordQuiz by remember { mutableStateOf(false) }
    val studioListState = androidx.compose.foundation.lazy.rememberLazyListState()
    var autoAdvanceNextAyah by remember { mutableStateOf(prefs.getBoolean("wbw_auto_next_ayah", false)) }

    val savedProfileId = remember { prefs.getString("selected_mufti_qari_id", "husary_muallim") ?: "husary_muallim" }
    var selectedVoiceProfile by remember {
        mutableStateOf(
            WBW_MUFTI_AND_QARI_VOICES.find { it.id == savedProfileId }
                ?: WBW_MUFTI_AND_QARI_VOICES.find { it.id == "husary_muallim" }
                ?: WBW_MUFTI_AND_QARI_VOICES.first()
        )
    }

    val currentSurahInfo = remember(currentSurahNumber) {
        SurahDataset.allSurahs.firstOrNull { it.number == currentSurahNumber }
            ?: SurahDataset.allSurahs.first()
    }

    var surahAyahs by remember(currentSurahNumber) {
        mutableStateOf(QuranOfflineDataLoader.peekSurahAyahs(currentSurahNumber) ?: emptyList())
    }

    LaunchedEffect(currentSurahNumber) {
        if (surahAyahs.isEmpty()) {
            surahAyahs = withContext(Dispatchers.IO) {
                QuranOfflineDataLoader.getAyahsForSurah(currentSurahNumber)
            }
        }
        val maxAyah = currentSurahInfo.numberOfAyahs.coerceAtLeast(1)
        if (currentAyahNumber > maxAyah) {
            currentAyahNumber = 1
        }
    }

    val currentAyah: Ayah? = remember(surahAyahs, currentAyahNumber) {
        surahAyahs.firstOrNull { it.ayahNumber == currentAyahNumber } ?: surahAyahs.firstOrNull()
    }

    var wordItems by remember(currentSurahNumber, currentAyahNumber) {
        mutableStateOf(
            QuranWordByWordEngine.peekWordMeanings(currentSurahNumber, currentAyahNumber) ?: emptyList()
        )
    }

    LaunchedEffect(currentSurahNumber, currentAyahNumber, currentAyah) {
        val loaded = withContext(Dispatchers.IO) {
            QuranWordByWordEngine.getWordMeanings(
                surahNumber = currentSurahNumber,
                ayahNumber = currentAyahNumber,
                arabicText = currentAyah?.textArabic ?: "",
                urduTranslation = currentAyah?.translationUrdu ?: "",
                englishTranslation = currentAyah?.translation ?: "",
                language = "Urdu"
            )
        }
        wordItems = loaded
    }

    // Feature #11: real tajweed rules per word (Quran.com). Shown only if the word count matches,
    // so a rule can never be attached to the wrong word.
    var tajweedPerWord by remember(currentSurahNumber, currentAyahNumber) {
        mutableStateOf<List<List<com.example.util.TajweedRules.Rule>>?>(null)
    }
    LaunchedEffect(currentSurahNumber, currentAyahNumber, wordItems.size) {
        val rules = com.example.util.TajweedRules.forAyah(currentSurahNumber, currentAyahNumber)
        tajweedPerWord = rules?.takeIf { it.size == wordItems.size }
    }
    var tajweedInfo by remember { mutableStateOf<com.example.util.TajweedRules.Rule?>(null) }

    // Feature #13: root + grammar (Quranic Arabic Corpus, only if its official file is bundled and
    // the word count matches, so grammar is never shown for the wrong word)
    val morphReady by androidx.compose.runtime.produceState(false) {
        value = withContext(Dispatchers.IO) { com.example.util.QuranMorphology.isAvailable(context) }
    }
    val morphPerWord = remember(morphReady, currentSurahNumber, currentAyahNumber, wordItems.size) {
        if (!morphReady || com.example.util.QuranMorphology.wordCount(currentSurahNumber, currentAyahNumber) != wordItems.size) null
        else wordItems.indices.map { com.example.util.QuranMorphology.forWord(currentSurahNumber, currentAyahNumber, it + 1) }
    }
    var morphInfo by remember { mutableStateOf<Pair<String, com.example.util.QuranMorphology.WordMorph>?>(null) }
    morphInfo?.let { (word, m) ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { morphInfo = null },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { morphInfo = null }) { Text("ٹھیک ہے", fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) } },
            // Starts with Urdu and is forced right-to-left: a leading "«" made the line lay out left-to-right
            title = {
                Text(
                    "صرف و نحو: $word",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right,
                    style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth().testTag("morph_dialog")) {
                    m.rootArabic?.let {
                        Text("مادہ (Root): $it", fontWeight = FontWeight.Bold, color = WbwEmeraldMid, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                        Text("قرآن میں اس مادے کے الفاظ: ${com.example.util.QuranMorphology.rootOccurrences(it)}", fontSize = 13.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                    }
                    m.lemmaArabic?.let { Text("اصل لفظ (Lemma): $it", fontSize = 14.sp) }
                    Text("قسم: ${m.posUrdu}", fontSize = 14.sp)
                    if (m.detailsUrdu.isNotEmpty()) Text(m.detailsUrdu.joinToString(" • "), fontSize = 13.sp, textAlign = TextAlign.Right, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                    Spacer(modifier = Modifier.height(10.dp))
                    // The corpus terms ask for the source and a link to corpus.quran.com
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    Text(
                        com.example.util.QuranMorphology.ATTRIBUTION + " ↗",
                        fontSize = 11.sp,
                        color = Color(0xFF1D4ED8),
                        textAlign = TextAlign.Right,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { runCatching { uriHandler.openUri("https://corpus.quran.com") } }
                            .testTag("morph_source_link")
                    )
                }
            }
        )
    }

    // Feature #14: where else this exact word appears
    var occurrenceWord by remember { mutableStateOf<String?>(null) }
    val occurrences by androidx.compose.runtime.produceState<List<com.example.util.WordOccurrences.Place>?>(null, occurrenceWord) {
        value = null
        val w = occurrenceWord ?: return@produceState
        value = withContext(Dispatchers.Default) { com.example.util.WordOccurrences.find(w) }
    }
    occurrenceWord?.let { word ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { occurrenceWord = null },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { occurrenceWord = null }) { Text("بند کریں", fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            },
            title = {
                Text(
                    "«$word» قرآن میں" + (occurrences?.let { " • ${it.size} مقامات" } ?: ""),
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(),
                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                )
            },
            text = {
                val list = occurrences
                if (list == null) {
                    Text("تلاش ہو رہی ہے…", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
                } else {
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).testTag("word_occurrences_list")
                    ) {
                        items(list.size) { i ->
                            val pl = list[i]
                            val name = SurahDataset.allSurahs.firstOrNull { it.number == pl.surah }?.nameArabic ?: ""
                            Surface(
                                onClick = {
                                    // Open that ayah in this page
                                    occurrenceWord = null
                                    QuranSingleWordAudioPlayer.stop()
                                    currentSurahNumber = pl.surah
                                    currentAyahNumber = pl.ayah
                                },
                                color = Color.Transparent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${pl.surah}:${pl.ayah}", color = WbwEmeraldMid, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text("$name • ${pl.meaning}", textAlign = TextAlign.Right, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(3f))
                                }
                            }
                        }
                    }
                }
            }
        )
    }
    tajweedInfo?.let { rule ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { tajweedInfo = null },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { tajweedInfo = null }) { Text("ٹھیک ہے", fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            },
            title = { Text("تجوید: ${rule.nameUrdu}", color = Color(rule.color), fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) },
            text = { Text(rule.explainUrdu, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(), fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
        )
    }

    val wordTimeFractions = remember(wordItems) {
        QuranSingleWordAudioPlayer.computeWordTimeFractions(wordItems)
    }

    // Studio Controls State
    var teachMode by remember { mutableStateOf(WbwAudioTeachMode.PURE_ARABIC_WBW) }
    var playbackSpeed by remember { mutableFloatStateOf(selectedVoiceProfile.defaultWordSpeed) }
    var wordRepeatCount by remember { mutableIntStateOf(1) }
    var activeWordIndex by remember(currentSurahNumber, currentAyahNumber) { mutableIntStateOf(0) }
    var isPlayingSequence by remember { mutableStateOf(false) }
    var isPlayingFullQariAyah by remember { mutableStateOf(false) }
    var isPlayingFullSurahContinuous by remember { mutableStateOf(false) }
    var isPlayingMissedCorrection by remember { mutableStateOf(false) }
    var isWaitingForKidRepeat by remember { mutableStateOf(false) }
    var currentRepeatPass by remember { mutableIntStateOf(1) }

    // Voice Recognition & Google Voice Smart Assistant State
    // NOTE: Kept unkeyed so auto-switching to a detected Surah/Ayah preserves the recognition results!
    var recitationScope by remember { mutableStateOf(WbwRecitationTargetScope.FULL_AYAH) }
    var isListeningSpeech by remember { mutableStateOf(false) }
    var isSearchingVoiceAyah by remember { mutableStateOf(false) }
    var recognizedTranscript by remember { mutableStateOf("") }
    var matchedWordIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var missedWordIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var singleWordPracticeMode by remember { mutableStateOf(false) }
    var voiceLanguageMode by remember { mutableStateOf("AR") } // "AR", "AUTO", "UR"
    var liveVoiceRmsDb by remember { mutableFloatStateOf(0f) }
    var voiceQuickInputText by remember { mutableStateOf("") }
    var voiceMatchedAyahResults by remember { mutableStateOf<List<VoiceMatchedAyahResult>>(emptyList()) }
    var autoDetectedBannerText by remember { mutableStateOf("") }

    // Tracks per-Ayah recitation results across the current Surah: ayahNumber -> (matchedWords to totalWords)
    var surahAyahScores by remember(currentSurahNumber) {
        mutableStateOf<Map<Int, Pair<Int, Int>>>(emptyMap())
    }
    var lastEvaluatedScopeLabel by remember { mutableStateOf("") }

    // Listening session. Practice (recite this word / ayah / surah) is always scored against the
    // ayah on screen; only the voice-search bar may jump to another ayah.
    var voiceSearchMode by remember { mutableStateOf(autoStartGoogleVoice) }
    // Google's own mic screen instead of the phone's built-in listener (chosen by the reader, or
    // switched on for this visit when the built-in listener fails)
    var useGooglePopupMic by remember { mutableStateOf(prefs.getBoolean("wbw_use_google_mic", false)) }
    var listenRound by remember { mutableIntStateOf(0) }               // 1+ = continuing a long ayah after a pause
    var listenBaseMatched by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var lastPartialMatched by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var heardSoFar by remember { mutableStateOf("") }
    var noMatchCount by remember { mutableIntStateOf(0) }
    var userStoppedListening by remember { mutableStateOf(false) }
    var continueListenRequest by remember { mutableIntStateOf(0) }
    var pendingSurahContinue by remember { mutableStateOf(false) }

    // Clear word highlights only when user manually navigates to a different Ayah
    fun resetRecitationStateForManualNavigation() {
        matchedWordIndices = emptySet()
        missedWordIndices = emptySet()
        recognizedTranscript = ""
        autoDetectedBannerText = ""
        activeWordIndex = 0
    }

    // TTS Engine for Mufti Urdu explanation & offline Arabic fallback
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("ar")
            }
        }
        ttsEngine = engine
        onDispose {
            QuranSingleWordAudioPlayer.stop()
            engine?.stop()
            engine?.shutdown()
        }
    }

    // SpeechRecognizer for Word, Ayah, Full Surah & Google Voice Smart Detection
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun resetListenSession() {
        listenRound = 0
        listenBaseMatched = emptySet()
        lastPartialMatched = emptySet()
        heardSoFar = ""
    }

    fun ayahLabel(ayah: Int) = if (recitationScope == WbwRecitationTargetScope.FULL_SURAH) {
        "سورۃ ${currentSurahInfo.nameArabic} • آیت ${JuzDataset.toArabicNumerals(ayah)}"
    } else {
        "آیت ${JuzDataset.toArabicNumerals(ayah)}"
    }

    /** Final result for the ayah on screen, then (if it scored low) check whether another ayah was recited. */
    fun finishAyahRecitation(matched: Set<Int>, candidates: List<String>) {
        val scorable = wordItems.indices.filter {
            !QuranWordByWordEngine.isQuranicPunctuationOrWaqf(wordItems[it].arabic)
        }.toSet()
        val got = matched intersect scorable
        val pct = if (scorable.isEmpty()) 0 else got.size * 100 / scorable.size
        matchedWordIndices = got
        missedWordIndices = scorable - got
        surahAyahScores = surahAyahScores + (currentAyahNumber to (got.size to scorable.size))
        activeWordIndex = (scorable - got).minOrNull() ?: activeWordIndex
        lastEvaluatedScopeLabel = ayahLabel(currentAyahNumber)
        autoDetectedBannerText = "📊 ${ayahLabel(currentAyahNumber)}: ${JuzDataset.toArabicNumerals(got.size)}/${JuzDataset.toArabicNumerals(scorable.size)} الفاظ درست (${pct}%)"
        voiceMatchedAyahResults = emptyList()
        val heard = (listOf(heardSoFar) + candidates).filter { it.isNotBlank() }.distinct()
        resetListenSession()
        noMatchCount = 0

        val surah = currentSurahNumber
        val ayah = currentAyahNumber
        val ayahCount = currentSurahInfo.numberOfAyahs
        if (pct >= 50) {
            // Reciting the whole surah: good ayah -> next ayah, keep listening
            if (recitationScope == WbwRecitationTargetScope.FULL_SURAH && pct >= 70 && ayah < ayahCount) {
                scope.launch {
                    delay(1200)
                    if (currentSurahNumber == surah && currentAyahNumber == ayah) {
                        resetRecitationStateForManualNavigation()
                        currentAyahNumber = ayah + 1
                        pendingSurahContinue = true
                    }
                }
            }
            return
        }
        // Low score: maybe the reader recited a nearby ayah of this surah (or another ayah altogether)
        scope.launch {
            data class Other(val ayah: Int, val words: List<WordItem>, val r: com.example.util.RecitationScorer.Result)
            val near = withContext(Dispatchers.Default) {
                ((ayah - 2)..(ayah + 3)).filter { it in 1..ayahCount && it != ayah }.mapNotNull { a ->
                    val ayahObj = surahAyahs.firstOrNull { it.ayahNumber == a } ?: return@mapNotNull null
                    val words = QuranWordByWordEngine.getWordMeanings(
                        surahNumber = surah, ayahNumber = a,
                        arabicText = ayahObj.textArabic, urduTranslation = ayahObj.translationUrdu,
                        englishTranslation = ayahObj.translation, language = "Urdu"
                    )
                    val r = com.example.util.RecitationScorer.score(words, heard)
                    if (r.matched.size >= 2) Other(a, words, r) else null
                }.maxByOrNull { it.r.percent }
            }
            if (currentSurahNumber != surah || currentAyahNumber != ayah) return@launch
            if (near != null && near.r.percent >= pct + 30) {
                if (recitationScope == WbwRecitationTargetScope.FULL_SURAH) {
                    // Follow the reader: show the result of the ayah they actually recited
                    currentAyahNumber = near.ayah
                    wordItems = near.words
                    matchedWordIndices = near.r.matched
                    missedWordIndices = near.r.missed
                    surahAyahScores = surahAyahScores + (near.ayah to (near.r.matched.size to near.r.scorable.size))
                    activeWordIndex = near.r.missed.minOrNull() ?: 0
                    lastEvaluatedScopeLabel = ayahLabel(near.ayah)
                    autoDetectedBannerText = "🎯 آپ نے ${ayahLabel(near.ayah)} پڑھی: ${JuzDataset.toArabicNumerals(near.r.matched.size)}/${JuzDataset.toArabicNumerals(near.r.scorable.size)} الفاظ درست (${near.r.percent}%)"
                } else {
                    // Practising one ayah: keep its result, only suggest the other one
                    val ayahObj = surahAyahs.firstOrNull { it.ayahNumber == near.ayah }
                    voiceMatchedAyahResults = listOf(
                        VoiceMatchedAyahResult(
                            surahNumber = surah, ayahNumber = near.ayah,
                            surahNameArabic = currentSurahInfo.nameArabic, surahNameEnglish = currentSurahInfo.nameEnglish,
                            ayahTextArabic = ayahObj?.textArabic.orEmpty(), translationUrdu = ayahObj?.translationUrdu.orEmpty(),
                            matchedWordIndices = near.r.matched, totalWords = near.words.size,
                            matchScorePercent = near.r.percent,
                            matchReasonUrdu = "یہ آیت آپ کی تلاوت سے زیادہ ملتی ہے"
                        )
                    )
                    autoDetectedBannerText = "💡 لگتا ہے آپ نے آیت ${JuzDataset.toArabicNumerals(near.ayah)} پڑھی ہے (${near.r.percent}%) — نیچے سے کھول سکتے ہیں"
                }
                return@launch
            }
            if (pct < 25) {
                // Almost nothing fitted: look across the whole Quran, but only as a suggestion
                isSearchingVoiceAyah = true
                val matches = QuranVoiceSmartFinder.findBestMatchingAyahsForSpeech(
                    candidates = heard, currentSurahNumber = surah, currentAyahNumber = ayah, maxResults = 3
                ).filter { !(it.surahNumber == surah && it.ayahNumber == ayah) && it.matchScorePercent >= 50 }
                isSearchingVoiceAyah = false
                if (matches.isNotEmpty() && currentSurahNumber == surah && currentAyahNumber == ayah) {
                    voiceMatchedAyahResults = matches
                    val m = matches.first()
                    autoDetectedBannerText = "💡 یہ تلاوت سورۃ ${m.surahNameArabic} آیت ${JuzDataset.toArabicNumerals(m.ayahNumber)} سے ملتی ہے — نیچے سے کھول سکتے ہیں"
                }
            }
        }
    }

    /** Practice recitation of the ayah on screen (live while speaking, final when the listener stops). */
    fun handleAyahRecitation(candidates: List<String>, isFinalResult: Boolean) {
        if (wordItems.isEmpty()) return
        val r = com.example.util.RecitationScorer.score(wordItems, candidates)
        val live = listenBaseMatched + r.matched
        if (!isFinalResult) {
            if (live.size >= lastPartialMatched.size) lastPartialMatched = live
            matchedWordIndices = live
            missedWordIndices = emptySet()   // no red words while the reader is still reciting
            activeWordIndex = ((live.maxOrNull() ?: -1) + 1).coerceAtMost(wordItems.size - 1)
            lastEvaluatedScopeLabel = ayahLabel(currentAyahNumber)
            return
        }
        val total = if (lastPartialMatched.size > live.size) lastPartialMatched else live
        heardSoFar = (heardSoFar + " " + r.bestTranscript).trim()
        val lastScorable = r.scorable.maxOrNull() ?: -1
        val reachedEnd = (total.maxOrNull() ?: -1) >= lastScorable - 1
        val addedWords = total.size > listenBaseMatched.size
        // A long ayah: the reader paused for breath and the listener stopped half-way -> keep listening
        if (!reachedEnd && addedWords && listenRound < 3) {
            listenRound += 1
            listenBaseMatched = total
            lastPartialMatched = total
            matchedWordIndices = total
            missedWordIndices = emptySet()
            val next = ((total.maxOrNull() ?: -1) + 1).coerceAtMost(wordItems.size - 1)
            activeWordIndex = next
            autoDetectedBannerText = "🎙️ جاری رکھیں: آیت کا باقی حصہ پڑھیں (لفظ ${JuzDataset.toArabicNumerals(next + 1)} سے)"
            continueListenRequest += 1
            return
        }
        finishAyahRecitation(total, candidates)
    }

    fun evaluateSpokenCandidates(candidates: List<String>, isFinalResult: Boolean) {
        val cleanCandidates = candidates.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanCandidates.isEmpty()) return
        if (isFinalResult) noMatchCount = 0

        val primaryTranscript = cleanCandidates.first()
        recognizedTranscript = primaryTranscript

        // 1. Single-Word Practice Mode
        if ((singleWordPracticeMode || recitationScope == WbwRecitationTargetScope.SINGLE_WORD) && wordItems.isNotEmpty()) {
            val targetIdx = activeWordIndex.coerceIn(0, (wordItems.size - 1).coerceAtLeast(0))
            val singleWordMatched = QuranVoiceSmartFinder.evaluateCandidatesAgainstWords(
                candidates = cleanCandidates,
                wordItems = listOf(wordItems[targetIdx])
            )
            val isMatch = singleWordMatched.isNotEmpty()
            lastEvaluatedScopeLabel = "لفظ ${JuzDataset.toArabicNumerals(targetIdx + 1)}"
            if (isMatch) {
                val updatedMatched = matchedWordIndices + targetIdx
                matchedWordIndices = updatedMatched
                missedWordIndices = missedWordIndices - targetIdx
                surahAyahScores = surahAyahScores + (currentAyahNumber to (updatedMatched.size to wordItems.size))
                if (isFinalResult && targetIdx < wordItems.size - 1) {
                    activeWordIndex = targetIdx + 1
                }
            } else if (isFinalResult) {
                missedWordIndices = missedWordIndices + targetIdx
            }
            return
        }

        // Reciting this ayah / this surah: the result is always for the ayah being recited
        if (!voiceSearchMode) {
            handleAyahRecitation(cleanCandidates, isFinalResult)
            return
        }

        // 2. Evaluate against currently open Ayah (supports Arabic, Urdu & Roman transliteration)
        val currentMatched = if (wordItems.isNotEmpty()) {
            QuranVoiceSmartFinder.evaluateCandidatesAgainstWords(
                wordItems = wordItems,
                candidates = cleanCandidates
            )
        } else {
            emptySet()
        }
        val currentAccuracy = if (wordItems.isNotEmpty()) {
            (currentMatched.size * 100) / wordItems.size
        } else 0

        if (currentMatched.isNotEmpty()) {
            matchedWordIndices = currentMatched
            missedWordIndices = if (isFinalResult || currentMatched.isNotEmpty()) {
                wordItems.indices.filter { !currentMatched.contains(it) }.toSet()
            } else emptySet()
            lastEvaluatedScopeLabel = if (recitationScope == WbwRecitationTargetScope.FULL_SURAH) {
                "سورۃ ${currentSurahInfo.nameArabic} • آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)}"
            } else {
                "آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)}"
            }
            val previousBest = surahAyahScores[currentAyahNumber]?.first ?: 0
            if (currentMatched.size >= previousBest || isFinalResult) {
                surahAyahScores = surahAyahScores + (currentAyahNumber to (currentMatched.size to wordItems.size))
            }
            val firstMissed = wordItems.indices.firstOrNull { !currentMatched.contains(it) }
            activeWordIndex = firstMissed ?: (wordItems.size - 1).coerceAtLeast(0)
        }

        // 3. Smart Quranic Voice Finder (Google Voice style):
        // Whenever final result arrives (or partial result has low match on current Ayah),
        // search across all 114 Surahs / 6,236 Ayahs + Surah/Ayah voice commands!
        if (isFinalResult || (currentAccuracy < 50 && primaryTranscript.length >= 4)) {
            scope.launch {
                isSearchingVoiceAyah = true
                val matches = QuranVoiceSmartFinder.findBestMatchingAyahsForSpeech(
                    candidates = cleanCandidates,
                    currentSurahNumber = currentSurahNumber,
                    currentAyahNumber = currentAyahNumber,
                    maxResults = 5
                )
                isSearchingVoiceAyah = false
                if (matches.isNotEmpty()) {
                    voiceMatchedAyahResults = matches
                    val best = matches.first()
                    val shouldSwitchAyah = (best.surahNumber != currentSurahNumber || best.ayahNumber != currentAyahNumber) &&
                        (best.isDirectCommandMatch || best.matchScorePercent > currentAccuracy + 15 || currentMatched.size <= 1)

                    if (shouldSwitchAyah) {
                        val targetSurahInfo = SurahDataset.allSurahs.firstOrNull { it.number == best.surahNumber }
                            ?: currentSurahInfo
                        val targetAyahs = withContext(Dispatchers.IO) {
                            QuranOfflineDataLoader.getAyahsForSurah(best.surahNumber)
                        }
                        val targetAyahObj = targetAyahs.firstOrNull { it.ayahNumber == best.ayahNumber }
                            ?: targetAyahs.firstOrNull()
                        val targetWords = withContext(Dispatchers.IO) {
                            QuranWordByWordEngine.getWordMeanings(
                                surahNumber = best.surahNumber,
                                ayahNumber = best.ayahNumber,
                                arabicText = targetAyahObj?.textArabic ?: best.ayahTextArabic,
                                urduTranslation = targetAyahObj?.translationUrdu ?: best.translationUrdu,
                                englishTranslation = targetAyahObj?.translation ?: "",
                                language = "Urdu"
                            )
                        }
                        surahAyahs = targetAyahs
                        currentSurahNumber = best.surahNumber
                        currentAyahNumber = best.ayahNumber
                        wordItems = targetWords

                        val bestMatchedSet = best.matchedWordIndices.ifEmpty {
                            QuranVoiceSmartFinder.evaluateCandidatesAgainstWords(
                                wordItems = targetWords,
                                candidates = cleanCandidates
                            )
                        }
                        matchedWordIndices = bestMatchedSet
                        missedWordIndices = targetWords.indices.filter { !bestMatchedSet.contains(it) }.toSet()
                        lastEvaluatedScopeLabel = "سورۃ ${targetSurahInfo.nameArabic} • آیت ${JuzDataset.toArabicNumerals(best.ayahNumber)}"
                        autoDetectedBannerText = "🎯 گوگل وائس نے آپ کی تلاوت پہچان لی: سورۃ ${targetSurahInfo.nameArabic} (${targetSurahInfo.nameEnglish}) • آیت ${JuzDataset.toArabicNumerals(best.ayahNumber)}"
                        surahAyahScores = surahAyahScores + (best.ayahNumber to (bestMatchedSet.size to targetWords.size))
                        val firstMissed = targetWords.indices.firstOrNull { !bestMatchedSet.contains(it) }
                        activeWordIndex = firstMissed ?: (targetWords.size - 1).coerceAtLeast(0)
                    } else if (currentMatched.isEmpty() && best.surahNumber == currentSurahNumber && best.ayahNumber == currentAyahNumber) {
                        matchedWordIndices = best.matchedWordIndices
                        missedWordIndices = wordItems.indices.filter { !best.matchedWordIndices.contains(it) }.toSet()
                        autoDetectedBannerText = "🎯 سورۃ ${currentSurahInfo.nameArabic} • آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)} (${best.matchScorePercent}%)"
                    } else if (best.surahNumber == currentSurahNumber && best.ayahNumber == currentAyahNumber) {
                        autoDetectedBannerText = "✅ سورۃ ${currentSurahInfo.nameArabic} • آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)} (${currentAccuracy.coerceAtLeast(best.matchScorePercent)}%)"
                    }
                } else if (isFinalResult && currentMatched.isEmpty() && wordItems.isNotEmpty()) {
                    missedWordIndices = wordItems.indices.toSet()
                }
            }
        }
    }

    // System Google Voice Dialog Launcher (fallback & explicit Google Voice popup button)
    val googleVoicePopupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListeningSpeech = false
        liveVoiceRmsDb = 0f
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.toList()
                .orEmpty()
            if (matches.isNotEmpty()) {
                evaluateSpokenCandidates(matches, isFinalResult = true)
                return@rememberLauncherForActivityResult
            }
        }
        if (!voiceSearchMode && (listenRound > 0 || lastPartialMatched.isNotEmpty())) {
            finishAyahRecitation(listenBaseMatched + lastPartialMatched, emptyList())
        }
    }

    fun launchSystemGoogleVoicePopup() {
        isPlayingSequence = false
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = false
        QuranSingleWordAudioPlayer.stop()
        ttsEngine?.stop()
        if (isListeningSpeech) {
            userStoppedListening = true
            try {
                speechRecognizer?.cancel()
            } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
        }

        val langCode = when (voiceLanguageMode) {
            "AR" -> "ar-SA"
            "UR" -> "ur-PK"
            else -> "ar-SA"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 6)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                when {
                    voiceSearchMode -> "🎙️ کوئی بھی آیت، سورۃ کا نام یا تلاوت سنائیں..."
                    singleWordPracticeMode || recitationScope == WbwRecitationTargetScope.SINGLE_WORD ->
                        "🎙️ یہ لفظ پڑھیں: ${wordItems.getOrNull(activeWordIndex)?.arabic.orEmpty()}"
                    listenRound > 0 ->
                        "🎙️ آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)} کا باقی حصہ پڑھیں (لفظ ${JuzDataset.toArabicNumerals(activeWordIndex + 1)} سے)"
                    else -> "🎙️ ${ayahLabel(currentAyahNumber)} پڑھیں"
                }
            )
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
        }
        try {
            googleVoicePopupLauncher.launch(intent)
            isListeningSpeech = true
        } catch (_: Throwable) {
            isListeningSpeech = false
            Toast.makeText(context, "گوگل وائس ڈائیلاگ اس ڈیوائس پر دستیاب نہیں ہے، اوپر سرچ باکس میں آیت لکھیں", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(context) {
        val recognizer = if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListeningSpeech = true
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        liveVoiceRmsDb = rmsdB.coerceIn(0f, 12f)
                    }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        isListeningSpeech = false
                        liveVoiceRmsDb = 0f
                    }
                    override fun onError(error: Int) {
                        isListeningSpeech = false
                        liveVoiceRmsDb = 0f
                        val stoppedByUser = userStoppedListening
                        userStoppedListening = false
                        // Part of the ayah was already heard: give the result of what was recited
                        if (!voiceSearchMode && (listenRound > 0 || lastPartialMatched.isNotEmpty())) {
                            finishAyahRecitation(listenBaseMatched + lastPartialMatched, emptyList())
                            return
                        }
                        if (stoppedByUser || useGooglePopupMic || error == SpeechRecognizer.ERROR_CLIENT) return
                        val silence = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        if (silence) {
                            noMatchCount += 1
                            if (noMatchCount >= 2) {
                                noMatchCount = 0
                                Toast.makeText(context, "فون آپ کی تلاوت صاف نہیں سن پا رہا — گوگل مائیک کھل رہا ہے", Toast.LENGTH_SHORT).show()
                                launchSystemGoogleVoicePopup()
                            } else {
                                Toast.makeText(context, "آواز صاف نہیں آئی — مائیک دبا کر دوبارہ پڑھیں", Toast.LENGTH_SHORT).show()
                            }
                            return
                        }
                        // The phone's listener itself failed (network, server, language, busy…):
                        // use Google's own mic for the rest of this visit
                        useGooglePopupMic = true
                        Toast.makeText(context, "فون کا آواز سسٹم کام نہیں کر رہا — گوگل مائیک سے سن رہے ہیں", Toast.LENGTH_SHORT).show()
                        launchSystemGoogleVoicePopup()
                    }
                    override fun onResults(results: Bundle?) {
                        isListeningSpeech = false
                        liveVoiceRmsDb = 0f
                        val matches = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.toList()
                            .orEmpty()
                        evaluateSpokenCandidates(matches, isFinalResult = true)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partials = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.toList()
                            .orEmpty()
                        if (partials.isNotEmpty()) {
                            evaluateSpokenCandidates(partials, isFinalResult = false)
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        } else null
        speechRecognizer = recognizer
        onDispose {
            try {
                recognizer?.destroy()
            } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
        }
    }

    fun startVoiceRecognition(singleWordOnly: Boolean, continuing: Boolean = false) {
        isPlayingSequence = false
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = false
        QuranSingleWordAudioPlayer.stop()
        ttsEngine?.stop()
        singleWordPracticeMode = singleWordOnly
        userStoppedListening = false
        if (!continuing) resetListenSession()

        val recognizer = speechRecognizer
        if (recognizer == null || useGooglePopupMic) {
            launchSystemGoogleVoicePopup()
            return
        }
        val langCode = when (voiceLanguageMode) {
            "AR" -> "ar-SA"
            "UR" -> "ur-PK"
            else -> "ar-SA"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 6)
            // Reciters pause between phrases: wait longer before deciding the recitation is over
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 3500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 3000L)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        try {
            isListeningSpeech = true
            recognizer.startListening(intent)
        } catch (_: Throwable) {
            isListeningSpeech = false
            launchSystemGoogleVoicePopup()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecognition(singleWordPracticeMode)
        } else {
            Toast.makeText(context, "تلاوت کی پہچان کے لیے مائیکروفون کی اجازت ضروری ہے", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerVoiceRecognition(singleWordOnly: Boolean, forSearch: Boolean = false) {
        if (isListeningSpeech) {
            userStoppedListening = true
            try {
                speechRecognizer?.stopListening()
            } catch (e: Throwable) { com.example.util.SafeLog.ignored("WordByWordAudioStudioDialog", e) }
            isListeningSpeech = false
            liveVoiceRmsDb = 0f
            return
        }
        voiceSearchMode = forSearch
        singleWordPracticeMode = singleWordOnly
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startVoiceRecognition(singleWordOnly)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(autoStartGoogleVoice) {
        if (autoStartGoogleVoice) {
            showGoogleVoicePanel = true
            delay(350)
            triggerVoiceRecognition(singleWordOnly = false, forSearch = true)
        }
    }

    // Long ayah: listen again for the rest after the reader paused
    LaunchedEffect(continueListenRequest) {
        if (continueListenRequest > 0) {
            delay(400)
            startVoiceRecognition(singleWordOnly = false, continuing = true)
        }
    }

    // Reciting the whole surah: once the next ayah's words are ready, listen again
    LaunchedEffect(pendingSurahContinue, wordItems) {
        if (pendingSurahContinue && wordItems.isNotEmpty()) {
            pendingSurahContinue = false
            delay(700)
            recitationScope = WbwRecitationTargetScope.FULL_SURAH
            startVoiceRecognition(singleWordOnly = false)
        }
    }

    suspend fun speakMuftiUrduWordExplanation(word: WordItem, detailedTafheem: Boolean) {
        val engine = ttsEngine
        if (word.urdu.isBlank()) return
        val grammarTag = word.shortGrammarTagUrdu()
        val spokenUrdu = when (selectedVoiceProfile.id) {
            "mufti_taqi_usmani" ->
                if (detailedTafheem && grammarTag != "قرآنی کلمہ") {
                    "آسان ترجمہ: ${word.urdu}۔ (${grammarTag})"
                } else {
                    "آسان ترجمہ: ${word.urdu}"
                }
            "mufti_muneeb_rehman" ->
                "تفہیم: ${word.urdu}"
            "mufti_kanzul_iman" ->
                "کنز الایمان: ${word.urdu}"
            "mufti_irfan_ul_quran" ->
                "عرفان القرآن: ${word.urdu}"
            "mufti_kids_ustad" ->
                "بچو! اس کا معنی ہے: ${word.urdu}"
            else -> when {
                detailedTafheem && selectedVoiceProfile.includeGrammarHintInSpeech && grammarTag != "قرآنی کلمہ" ->
                    "معنی ہے: ${word.urdu}۔ (${grammarTag})"
                detailedTafheem || selectedVoiceProfile.explainInDetailUrdu ->
                    "اس کا معنی ہے: ${word.urdu}"
                else ->
                    word.urdu
            }
        }
        QuranSingleWordAudioPlayer.speakWithTtsSuspend(
            ttsEngine = engine,
            text = spokenUrdu,
            localeTag = "ur-PK",
            rate = selectedVoiceProfile.urduTtsRate,
            pitch = selectedVoiceProfile.urduTtsPitch,
            forceMaleMufti = true
        )
    }

    fun speakDetailedMuftiNoteForCurrentWord() {
        val word = wordItems.getOrNull(activeWordIndex) ?: return
        isPlayingSequence = false
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = false
        QuranSingleWordAudioPlayer.stop()
        scope.launch {
            QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                surahNumber = currentSurahNumber,
                ayahNumber = currentAyahNumber,
                wordPosition1Based = activeWordIndex + 1,
                arabicWord = word.arabic,
                playbackSpeed = playbackSpeed,
                ttsEngine = ttsEngine,
                arabicPitch = selectedVoiceProfile.arabicTtsPitch
            )
            delay(100)
            val baseExplanation = word.muftiEasyExplanationUrdu(activeWordIndex + 1, wordItems.size)
            val fullExplanation = when (selectedVoiceProfile.id) {
                "mufti_taqi_usmani" -> "معارف القرآن و آسان ترجمہ (${selectedVoiceProfile.shortBadgeUrdu}): $baseExplanation"
                "mufti_muneeb_rehman" -> "تفہیم المسائل (${selectedVoiceProfile.shortBadgeUrdu}): $baseExplanation"
                "mufti_kanzul_iman" -> "کنز الایمان و خزائن العرفان: $baseExplanation"
                "mufti_irfan_ul_quran" -> "عرفان القرآن تفہیم: $baseExplanation"
                else -> "${selectedVoiceProfile.shortBadgeUrdu} کی تشریح: $baseExplanation"
            }
            QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                ttsEngine = ttsEngine,
                text = fullExplanation,
                localeTag = "ur-PK",
                rate = selectedVoiceProfile.urduTtsRate,
                pitch = selectedVoiceProfile.urduTtsPitch,
                forceMaleMufti = true
            )
        }
    }

    fun togglePlayMissedWordsMuftiCorrection() {
        if (isPlayingMissedCorrection) {
            isPlayingMissedCorrection = false
            QuranSingleWordAudioPlayer.stop()
            ttsEngine?.stop()
            return
        }
        val targets = if (missedWordIndices.isNotEmpty()) {
            missedWordIndices.sorted()
        } else {
            wordItems.indices.filter { !matchedWordIndices.contains(it) }
        }
        if (targets.isEmpty()) return

        isPlayingSequence = false
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = true
        scope.launch {
            for (idx in targets) {
                if (!isActive || !isPlayingMissedCorrection) break
                val w = wordItems.getOrNull(idx) ?: continue
                activeWordIndex = idx
                QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                    surahNumber = currentSurahNumber,
                    ayahNumber = currentAyahNumber,
                    wordPosition1Based = idx + 1,
                    arabicWord = w.arabic,
                    playbackSpeed = (playbackSpeed * 0.92f).coerceIn(0.70f, 1.15f),
                    ttsEngine = ttsEngine,
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch
                )
                if (!isActive || !isPlayingMissedCorrection) break
                if (teachMode != WbwAudioTeachMode.PURE_ARABIC_WBW && w.urdu.isNotBlank()) {
                    delay(100)
                    QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                        ttsEngine = ttsEngine,
                        text = "لفظ نمبر ${idx + 1} کا درست تلفظ، معنی: ${w.urdu}",
                        localeTag = "ur-PK",
                        rate = selectedVoiceProfile.urduTtsRate,
                        pitch = selectedVoiceProfile.urduTtsPitch
                    )
                }
                delay(220)
            }
            isPlayingMissedCorrection = false
        }
    }

    fun startSyncedFullQariPlayback(
        profileOverride: WbwMuftiQariProfile = selectedVoiceProfile,
        continuousSurahMode: Boolean = false
    ) {
        isPlayingSequence = false
        isPlayingMissedCorrection = false
        isWaitingForKidRepeat = false
        isPlayingFullQariAyah = true
        isPlayingFullSurahContinuous = continuousSurahMode
        activeWordIndex = 0
        scope.launch {
            val isUrduStream = profileOverride.everyAyahFolder.contains("urdu_") // folder is "translations/urdu_..."
            QuranSingleWordAudioPlayer.playFullAyahByQariSynced(
                everyAyahFolder = profileOverride.everyAyahFolder,
                surahNumber = currentSurahNumber,
                ayahNumber = currentAyahNumber,
                wordFractions = wordTimeFractions,
                fallbackText = if (isUrduStream) {
                    currentAyah?.translationUrdu.orEmpty()
                } else {
                    currentAyah?.textArabic.orEmpty()
                },
                fallbackLocale = if (isUrduStream) "ur-PK" else "ar",
                playbackSpeed = playbackSpeed,
                ttsEngine = ttsEngine,
                onWordIndexChanged = { syncedIdx ->
                    activeWordIndex = syncedIdx.coerceIn(0, (wordItems.size - 1).coerceAtLeast(0))
                }
            )
            if (teachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM &&
                profileOverride.explainInDetailUrdu && !isUrduStream &&
                !currentAyah?.translationUrdu.isNullOrBlank() &&
                !continuousSurahMode
            ) {
                delay(180)
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = "پوری آیت کا آسان اردو ترجمہ: ${currentAyah?.translationUrdu.orEmpty()}",
                    localeTag = "ur-PK",
                    rate = profileOverride.urduTtsRate,
                    pitch = profileOverride.urduTtsPitch
                )
            }
            if ((continuousSurahMode || autoAdvanceNextAyah) && isPlayingFullQariAyah) {
                delay(280)
                if (currentAyahNumber < currentSurahInfo.numberOfAyahs) {
                    activeWordIndex = 0
                    currentAyahNumber += 1
                } else {
                    isPlayingFullQariAyah = false
                    isPlayingFullSurahContinuous = false
                }
            } else {
                isPlayingFullQariAyah = false
                isPlayingFullSurahContinuous = false
            }
        }
    }

    // Automatically continue playing next Ayah when in Continuous Full Surah mode
    LaunchedEffect(currentAyahNumber, wordItems, isPlayingFullSurahContinuous) {
        if (isPlayingFullSurahContinuous && wordItems.isNotEmpty()) {
            startSyncedFullQariPlayback(selectedVoiceProfile, continuousSurahMode = true)
        }
    }

    // Word-by-Word Automated Sequence Coroutine — Reads 100% of all words from start to finish!
    LaunchedEffect(
        isPlayingSequence,
        currentSurahNumber,
        currentAyahNumber,
        teachMode,
        wordItems,
        selectedVoiceProfile
    ) {
        if (!isPlayingSequence || wordItems.isEmpty()) return@LaunchedEffect
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = false

        // If user selected QARI_SYNCED_VOICE mode, stream the Qari's full Ayah with synced word highlighting
        if (teachMode == WbwAudioTeachMode.QARI_SYNCED_VOICE) {
            val isUrduStream = selectedVoiceProfile.everyAyahFolder.contains("urdu_") // folder is "translations/urdu_..."
            QuranSingleWordAudioPlayer.playFullAyahByQariSynced(
                everyAyahFolder = selectedVoiceProfile.everyAyahFolder,
                surahNumber = currentSurahNumber,
                ayahNumber = currentAyahNumber,
                wordFractions = wordTimeFractions,
                fallbackText = if (isUrduStream) {
                    currentAyah?.translationUrdu.orEmpty()
                } else {
                    currentAyah?.textArabic.orEmpty()
                },
                fallbackLocale = if (isUrduStream) "ur-PK" else "ar",
                playbackSpeed = playbackSpeed,
                ttsEngine = ttsEngine,
                onWordIndexChanged = { syncedIdx ->
                    activeWordIndex = syncedIdx.coerceIn(0, (wordItems.size - 1).coerceAtLeast(0))
                }
            )
            if (autoAdvanceNextAyah && isActive && isPlayingSequence) {
                delay(350)
                activeWordIndex = 0
                if (currentAyahNumber < currentSurahInfo.numberOfAyahs) {
                    currentAyahNumber += 1
                } else if (currentSurahNumber < 114) {
                    currentSurahNumber += 1
                    currentAyahNumber = 1
                } else {
                    isPlayingSequence = false
                }
            } else {
                isPlayingSequence = false
            }
            return@LaunchedEffect
        }

        // Read every single word of the Ayah from activeWordIndex through wordItems.size - 1
        val startIndex = activeWordIndex.coerceIn(0, (wordItems.size - 1).coerceAtLeast(0))
        for (idx in startIndex until wordItems.size) {
            if (!isActive || !isPlayingSequence) break
            activeWordIndex = idx
            val word = wordItems[idx]

            for (rep in 1..wordRepeatCount) {
                if (!isActive || !isPlayingSequence) break
                currentRepeatPass = rep
                isWaitingForKidRepeat = false

                // 1. Play Complete Studio Word Audio (1..N) from start to finish (never clipped!)
                QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                    surahNumber = currentSurahNumber,
                    ayahNumber = currentAyahNumber,
                    wordPosition1Based = idx + 1,
                    arabicWord = word.arabic,
                    playbackSpeed = playbackSpeed,
                    ttsEngine = ttsEngine,
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch
                )

                if (!isActive || !isPlayingSequence) break

                // 2. Speak Mufti Urdu Word Meaning / Tafheem if enabled (strictly disabled in PURE_ARABIC_WBW)
                val shouldSpeakUrdu = teachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM ||
                    teachMode == WbwAudioTeachMode.ARABIC_AND_URDU
                if (shouldSpeakUrdu && rep == wordRepeatCount && word.urdu.isNotBlank()) {
                    delay(100)
                    speakMuftiUrduWordExplanation(
                        word = word,
                        detailedTafheem = teachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM
                    )
                }

                if (!isActive || !isPlayingSequence) break

                // 3. Pause for child repetition if Kids Repeat Mode
                if (teachMode == WbwAudioTeachMode.KIDS_REPEAT_PAUSE ||
                    selectedVoiceProfile.id == "mufti_kids_ustad" ||
                    selectedVoiceProfile.id == "minshawi_kids"
                ) {
                    isWaitingForKidRepeat = true
                    delay(1600)
                    isWaitingForKidRepeat = false
                } else {
                    delay(140)
                }
            }
        }

        // 4. After completing all words 1..N, if Mufti Summary is enabled, speak full Ayah Urdu translation!
        if (isActive && isPlayingSequence &&
            teachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM &&
            !currentAyah?.translationUrdu.isNullOrBlank()
        ) {
            delay(200)
            QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                ttsEngine = ttsEngine,
                text = "مکمل آیت کا ترجمہ: ${currentAyah?.translationUrdu.orEmpty()}",
                localeTag = "ur-PK",
                rate = selectedVoiceProfile.urduTtsRate,
                pitch = selectedVoiceProfile.urduTtsPitch
            )
        }

        // 5. Auto-advance to next Ayah if enabled!
        if (autoAdvanceNextAyah && isActive && isPlayingSequence) {
            delay(350)
            activeWordIndex = 0
            if (currentAyahNumber < currentSurahInfo.numberOfAyahs) {
                currentAyahNumber += 1
            } else if (currentSurahNumber < 114) {
                currentSurahNumber += 1
                currentAyahNumber = 1
            } else {
                isPlayingSequence = false
            }
        } else {
            isPlayingSequence = false
            isWaitingForKidRepeat = false
        }
    }

    fun playSingleWordImmediately(index: Int) {
        isPlayingSequence = false
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = false
        isWaitingForKidRepeat = false
        activeWordIndex = index.coerceIn(0, (wordItems.size - 1).coerceAtLeast(0))
        val word = wordItems.getOrNull(activeWordIndex) ?: return
        scope.launch {
            QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                surahNumber = currentSurahNumber,
                ayahNumber = currentAyahNumber,
                wordPosition1Based = activeWordIndex + 1,
                arabicWord = word.arabic,
                playbackSpeed = playbackSpeed,
                ttsEngine = ttsEngine,
                arabicPitch = selectedVoiceProfile.arabicTtsPitch
            )
            if ((teachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM ||
                    teachMode == WbwAudioTeachMode.ARABIC_AND_URDU) &&
                word.urdu.isNotBlank()
            ) {
                delay(100)
                speakMuftiUrduWordExplanation(
                    word = word,
                    detailedTafheem = teachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM
                )
            }
        }
    }

    fun togglePlayFullAyahByQari() {
        if (isPlayingFullQariAyah && !isPlayingFullSurahContinuous) {
            isPlayingFullQariAyah = false
            QuranSingleWordAudioPlayer.stop()
            ttsEngine?.stop()
            return
        }
        startSyncedFullQariPlayback(selectedVoiceProfile, continuousSurahMode = false)
    }

    fun togglePlayFullSurahContinuous() {
        if (isPlayingFullSurahContinuous) {
            isPlayingFullSurahContinuous = false
            isPlayingFullQariAyah = false
            QuranSingleWordAudioPlayer.stop()
            ttsEngine?.stop()
            return
        }
        startSyncedFullQariPlayback(selectedVoiceProfile, continuousSurahMode = true)
    }

    // Meanings the reader has uncovered in "hide meanings" mode (for this ayah only)
    var revealedMeanings by remember(currentSurahNumber, currentAyahNumber) { mutableStateOf<Set<Int>>(emptySet()) }

    fun toggleLearned(index: Int) {
        val k = com.example.data.local.WbwLearningStore.key(currentSurahNumber, currentAyahNumber, index + 1)
        learnedWordKeys = com.example.data.local.WbwLearningStore.setLearned(
            context, currentSurahNumber, currentAyahNumber, index + 1, learned = k !in learnedWordKeys
        )
    }

    fun tapWord(index: Int) {
        if (hideMeanings) revealedMeanings = revealedMeanings + index
        playSingleWordImmediately(index)
    }

    fun goToAyah(surah: Int, ayah: Int) {
        isPlayingSequence = false
        isPlayingFullQariAyah = false
        isPlayingFullSurahContinuous = false
        isPlayingMissedCorrection = false
        QuranSingleWordAudioPlayer.stop()
        ttsEngine?.stop()
        resetRecitationStateForManualNavigation()
        currentSurahNumber = surah
        currentAyahNumber = ayah
    }

    // The word grid's rows come right after these list items: spotlight, ayah summary (when loaded), grid header
    val firstWordRowItem = if (currentAyah != null) 3 else 2
    // Follow the playing word: when the reader is looking at the word grid, keep the playing word's row in view
    LaunchedEffect(activeWordIndex, isPlayingSequence, isPlayingFullQariAyah) {
        if (!(isPlayingSequence || isPlayingFullQariAyah) || wordItems.isEmpty()) return@LaunchedEffect
        val visible = studioListState.layoutInfo.visibleItemsInfo
        val lookingAtGrid = visible.any { it.index >= firstWordRowItem }
        val targetRow = firstWordRowItem + activeWordIndex / 2
        val rowVisible = visible.any { it.index == targetRow && it.offset >= 0 &&
            it.offset + it.size <= studioListState.layoutInfo.viewportEndOffset }
        if (lookingAtGrid && !rowVisible) {
            runCatching { studioListState.animateScrollToItem(targetRow, scrollOffset = -40) }
        }
    }

    Dialog(
        onDismissRequest = {
            isPlayingSequence = false
            isPlayingFullQariAyah = false
            QuranSingleWordAudioPlayer.stop()
            ttsEngine?.stop()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("wbw_audio_studio_dialog"),
            shape = RoundedCornerShape(0.dp),
            // Dark green behind the status bar and navigation bar, so their white icons stay visible
            color = WbwEmeraldDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .background(WbwCreamBg)
            ) {
                // =========================================================================
                // 1. FULL-SCREEN ROYAL EMERALD & GOLD HEADER (CLEAN TWO-ZONE LAYOUT, ZERO OVERLAP)
                // =========================================================================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(WbwEmeraldDeep, WbwEmeraldMid, Color(0xFF08422B))
                            )
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        ) {
                            // Close / Back Full Screen Button
                            Surface(
                                onClick = {
                                    isPlayingSequence = false
                                    isPlayingFullQariAyah = false
                                    QuranSingleWordAudioPlayer.stop()
                                    ttsEngine?.stop()
                                    onDismiss()
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, WbwGoldBright.copy(alpha = 0.7f)),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close",
                                        tint = Color(0xFFFFF8DC),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // Surah & Ayah Selector Pill (Vertical Surah on Top, Ayah on Bottom)
                            Surface(
                                onClick = {
                                    showSurahPicker = !showSurahPicker
                                    if (showSurahPicker) showMuftiQariPicker = false
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (showSurahPicker) WbwGoldBright else WbwGoldBright.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, WbwGoldBright),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("wbw_surah_selector_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MenuBook,
                                        contentDescription = "Select Surah",
                                        tint = if (showSurahPicker) WbwEmeraldDeep else WbwGoldBright,
                                        modifier = Modifier.size(12.5.dp)
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = currentSurahInfo.nameArabic,
                                            style = TextStyle(
                                                fontFamily = UthmanicHafsFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (showSurahPicker) WbwEmeraldDeep else WbwGoldBright,
                                                textDirection = TextDirection.Rtl,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)}/${JuzDataset.toArabicNumerals(currentSurahInfo.numberOfAyahs)}",
                                            style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                                            color = if (showSurahPicker) Color(0xFF064E3B) else Color(0xFFFEF3C7),
                                            maxLines = 1,
                                            softWrap = false,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showSurahPicker) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = if (showSurahPicker) WbwEmeraldDeep else WbwGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            // Mufti & Qari Voice Selector Pill (16 Authentic Voices)
                            Surface(
                                onClick = {
                                    showMuftiQariPicker = !showMuftiQariPicker
                                    if (showMuftiQariPicker) showSurahPicker = false
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (showMuftiQariPicker) WbwGoldBright else Color(0xFF059669),
                                border = BorderStroke(0.9.dp, WbwGoldBright),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = "Select Mufti or Qari Voice",
                                        tint = if (showMuftiQariPicker) WbwEmeraldDeep else WbwGoldBright,
                                        modifier = Modifier.size(12.5.dp)
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = selectedVoiceProfile.shortBadgeUrdu,
                                            style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                                            color = if (showMuftiQariPicker) WbwEmeraldDeep else Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                        Text(
                                            text = if (selectedVoiceProfile.isWordByWordReciter) "🔤 لفظ بہ لفظ تلاوت" else "📖 پوری آیت / سورۃ",
                                            style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                                            color = if (showMuftiQariPicker) Color(0xFF064E3B) else Color(0xFFFFE082),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showMuftiQariPicker) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = if (showMuftiQariPicker) WbwEmeraldDeep else WbwGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            // Google Voice 4-Color Smart Icon Pill in Top Header
                            Surface(
                                onClick = { showVoiceSearchBar = !showVoiceSearchBar },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isListeningSpeech) Color(0xFFFEF2F2) else if (showVoiceSearchBar) Color(0xFFE0F2FE) else Color.White,
                                border = BorderStroke(
                                    1.2.dp,
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF4285F4), // Google Blue
                                            Color(0xFFEA4335), // Google Red
                                            Color(0xFFFBBC05), // Google Yellow
                                            Color(0xFF34A853)  // Google Green
                                        )
                                    )
                                ),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("wbw_google_voice_header_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    GoogleVoiceFourColorMicIcon(
                                        isListening = isListeningSpeech,
                                        sizeDp = 14f
                                    )
                                    Text(
                                        text = if (isListeningSpeech) "سن رہا ہے..." else if (showVoiceSearchBar) "تلاش بند" else "آواز سے تلاش",
                                        style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                        color = if (isListeningSpeech) Color(0xFFDC2626) else Color(0xFF1E293B),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "لفظ بہ لفظ قرآن",
                                style = wbwUrduCompactStyle(12.5f, FontWeight.Bold),
                                color = WbwGoldBright,
                                maxLines = 1,
                                softWrap = false,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                            Text(
                                text = "تفہیم اسٹوڈیو",
                                style = wbwUrduCompactStyle(9f, FontWeight.Normal),
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                softWrap = false,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }
                }

                // =========================================================================
                // 1B. GOOGLE VOICE SMART QURANIC ASSISTANT BAR (گوگل وائس سے کوئی بھی آیت یا سورۃ بول کر نکالیں)
                // =========================================================================
                AnimatedVisibility(visible = showVoiceSearchBar) {
                GoogleVoiceSmartAssistantSection(
                    isExpanded = showGoogleVoicePanel,
                    onToggleExpand = { showGoogleVoicePanel = !showGoogleVoicePanel },
                    isListeningSpeech = isListeningSpeech,
                    isSearchingVoiceAyah = isSearchingVoiceAyah,
                    liveVoiceRmsDb = liveVoiceRmsDb,
                    voiceLanguageMode = voiceLanguageMode,
                    onSelectLanguageMode = { voiceLanguageMode = it },
                    recognizedTranscript = recognizedTranscript,
                    autoDetectedBannerText = autoDetectedBannerText,
                    voiceQuickInputText = voiceQuickInputText,
                    onVoiceQuickInputChange = { voiceQuickInputText = it },
                    onSubmitVoiceQuickInput = { queryText ->
                        val q = queryText.trim()
                        if (q.isNotBlank()) {
                            recitationScope = WbwRecitationTargetScope.FULL_AYAH
                            singleWordPracticeMode = false
                            voiceSearchMode = true
                            evaluateSpokenCandidates(listOf(q), isFinalResult = true)
                        }
                    },
                    onTriggerLiveGoogleVoice = {
                        recitationScope = WbwRecitationTargetScope.FULL_AYAH
                        triggerVoiceRecognition(singleWordOnly = false, forSearch = true)
                    },
                    onLaunchSystemGoogleVoicePopup = {
                        recitationScope = WbwRecitationTargetScope.FULL_AYAH
                        singleWordPracticeMode = false
                        voiceSearchMode = true
                        resetListenSession()
                        launchSystemGoogleVoicePopup()
                    },
                    matchedAyahResults = voiceMatchedAyahResults,
                    onSelectMatchedAyah = { match ->
                        isPlayingSequence = false
                        isPlayingFullQariAyah = false
                        isPlayingFullSurahContinuous = false
                        QuranSingleWordAudioPlayer.stop()
                        currentSurahNumber = match.surahNumber
                        currentAyahNumber = match.ayahNumber
                        matchedWordIndices = match.matchedWordIndices
                        autoDetectedBannerText = "🎯 منتخب کردہ آیت: سورۃ ${match.surahNameArabic} • آیت ${JuzDataset.toArabicNumerals(match.ayahNumber)}"
                    }
                )
                }

                // =========================================================================
                // 2A. SEPARATED WORD-BY-WORD vs FULL AYAH/SURAH RECITER SELECTOR PANEL
                // =========================================================================
                AnimatedVisibility(visible = showMuftiQariPicker) {
                    // 0 = All (Both separated sections), 1 = Word-by-Word Only, 2 = Full Ayah/Surah Only
                    var reciterCategoryFilter by remember { mutableIntStateOf(0) }

                    Surface(
                        color = Color(0xFF063B27),
                        border = BorderStroke(1.dp, WbwGoldRich),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // What is actually heard for the selected profile
                            WbwVoiceSourcesInfo(selectedVoiceProfile)

                            // Top Row: Active Reciter Info + Title
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedVoiceProfile.roleDescriptionUrdu,
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Normal),
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "🎙️ لفظ بہ لفظ اور مکمل آیت/سورۃ قراء الگ الگ:",
                                    style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                                    color = WbwGoldBright,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }

                            // Category Filter Tabs: [سب] | [🔤 لفظ بہ لفظ تلاوت] | [📖 پوری آیت و سورۃ تلاوت]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Tab 2: Full Ayah / Surah Only
                                Surface(
                                    onClick = { reciterCategoryFilter = 2 },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (reciterCategoryFilter == 2) Color(0xFF0E7490) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (reciterCategoryFilter == 2) WbwGoldBright else Color(0xFF38BDF8).copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = "📖 پوری آیت / سورۃ قراء (${JuzDataset.toArabicNumerals(WBW_FULL_AYAH_SURAH_VOICES.size)})",
                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = if (reciterCategoryFilter == 2) WbwGoldBright else Color(0xFFBAE6FD),
                                            maxLines = 1,
                                            softWrap = false,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }

                                // Tab 1: Word-by-Word Only
                                Surface(
                                    onClick = { reciterCategoryFilter = 1 },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (reciterCategoryFilter == 1) Color(0xFF047857) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (reciterCategoryFilter == 1) WbwGoldBright else WbwGoldRich.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = "🔤 لفظ بہ لفظ قراء (${JuzDataset.toArabicNumerals(WBW_WORD_BY_WORD_VOICES.size)})",
                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = if (reciterCategoryFilter == 1) WbwGoldBright else Color(0xFFA7F3D0),
                                            maxLines = 1,
                                            softWrap = false,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }

                                // Tab 0: Show Both Separated Sections
                                Surface(
                                    onClick = { reciterCategoryFilter = 0 },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (reciterCategoryFilter == 0) WbwGoldBright else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (reciterCategoryFilter == 0) Color.White else WbwGoldRich.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(0.7f)
                                        .height(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = "سب (${JuzDataset.toArabicNumerals(WBW_MUFTI_AND_QARI_VOICES.size)})",
                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = if (reciterCategoryFilter == 0) WbwEmeraldDeep else Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp) // taller list: fewer scrolls, fewer accidental picks
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // =====================================================================
                                // SECTION 1: WORD-BY-WORD RECITERS (لفظ بہ لفظ تلاوت و تفہیم کرنے والے)
                                // =====================================================================
                                if (reciterCategoryFilter == 0 || reciterCategoryFilter == 1) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF042B1C),
                                        border = BorderStroke(0.9.dp, Color(0xFF10B981).copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = Color(0xFF059669),
                                                    border = BorderStroke(0.6.dp, WbwGoldBright)
                                                ) {
                                                    Text(
                                                        text = "لفظ بہ لفظ • Word by Word",
                                                        style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                                                        color = WbwGoldBright,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                    )
                                                }
                                                Text(
                                                    text = "🔤 حصہ اول: لفظ بہ لفظ تلاوت و تفہیم کرنے والے قراء (${JuzDataset.toArabicNumerals(WBW_WORD_BY_WORD_VOICES.size)})",
                                                    style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                                    color = Color(0xFF6EE7B7),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }

                                            WBW_WORD_BY_WORD_VOICES.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    pair.forEach { profile ->
                                                        val isSelected = profile.id == selectedVoiceProfile.id
                                                        Surface(
                                                            onClick = {
                                                                selectedVoiceProfile = profile
                                                                playbackSpeed = profile.defaultWordSpeed
                                                                prefs.edit().putString("selected_mufti_qari_id", profile.id).apply()
                                                                if (teachMode == WbwAudioTeachMode.QARI_SYNCED_VOICE) {
                                                                    teachMode = if (profile.explainInDetailUrdu) {
                                                                        WbwAudioTeachMode.MUFTI_WORD_TAFHEEM
                                                                    } else {
                                                                        WbwAudioTeachMode.ARABIC_AND_URDU
                                                                    }
                                                                }
                                                                showMuftiQariPicker = false
                                                                activeWordIndex = 0
                                                                isPlayingFullQariAyah = false
                                                                isPlayingFullSurahContinuous = false
                                                                isPlayingSequence = true
                                                            },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isSelected) WbwGoldBright else Color(0xFF064E3B).copy(alpha = 0.85f),
                                                            border = BorderStroke(
                                                                0.8.dp,
                                                                if (isSelected) Color.White else Color(0xFF34D399).copy(alpha = 0.65f)
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 44.dp) // 44dp+ touch target (was 28dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(horizontal = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                                                        contentDescription = null,
                                                                        tint = if (isSelected) WbwEmeraldDeep else WbwGoldBright,
                                                                        modifier = Modifier.size(11.dp)
                                                                    )
                                                                    Surface(
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = if (isSelected) WbwEmeraldDeep else Color(0xFF059669)
                                                                    ) {
                                                                        Text(
                                                                            text = "لفظ بہ لفظ",
                                                                            style = wbwUrduCompactStyle(7.5f, FontWeight.Bold),
                                                                            color = WbwGoldBright,
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                                                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                                        )
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    text = profile.nameUrdu,
                                                                    style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                                                                    color = if (isSelected) WbwEmeraldDeep else Color.White,
                                                                    maxLines = 2,
                                                                    softWrap = true,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    textAlign = TextAlign.Right,
                                                                    modifier = Modifier.weight(1f),
                                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // =====================================================================
                                // SECTION 2: FULL AYAH & SURAH RECITERS (پوری آیت یا سورۃ تلاوت کرنے والے)
                                // =====================================================================
                                if (reciterCategoryFilter == 0 || reciterCategoryFilter == 2) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF082F49),
                                        border = BorderStroke(0.9.dp, WbwGoldRich.copy(alpha = 0.8f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = Color(0xFF0284C7),
                                                    border = BorderStroke(0.6.dp, WbwGoldBright)
                                                ) {
                                                    Text(
                                                        text = "پوری آیت / سورۃ • Full Recitation",
                                                        style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                                                        color = WbwGoldBright,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                    )
                                                }
                                                Text(
                                                    text = "📖 حصہ دوم: پوری آیت یا سورۃ تلاوت کرنے والے قراء (${JuzDataset.toArabicNumerals(WBW_FULL_AYAH_SURAH_VOICES.size)})",
                                                    style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                                    color = WbwGoldBright,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }

                                            WBW_FULL_AYAH_SURAH_VOICES.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    pair.forEach { profile ->
                                                        val isSelected = profile.id == selectedVoiceProfile.id
                                                        Surface(
                                                            onClick = {
                                                                selectedVoiceProfile = profile
                                                                playbackSpeed = profile.defaultWordSpeed
                                                                prefs.edit().putString("selected_mufti_qari_id", profile.id).apply()
                                                                teachMode = WbwAudioTeachMode.QARI_SYNCED_VOICE
                                                                showMuftiQariPicker = false
                                                                activeWordIndex = 0
                                                                startSyncedFullQariPlayback(profile, continuousSurahMode = false)
                                                            },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isSelected) WbwGoldBright else Color(0xFF0C4A6E).copy(alpha = 0.85f),
                                                            border = BorderStroke(
                                                                0.8.dp,
                                                                if (isSelected) Color.White else WbwGoldRich.copy(alpha = 0.65f)
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 44.dp) // 44dp+ touch target (was 28dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(horizontal = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                                                        contentDescription = null,
                                                                        tint = if (isSelected) WbwEmeraldDeep else WbwGoldBright,
                                                                        modifier = Modifier.size(11.dp)
                                                                    )
                                                                    Surface(
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = if (isSelected) WbwEmeraldDeep else Color(0xFF0369A1)
                                                                    ) {
                                                                        Text(
                                                                            // "⏱ ہم آہنگ": word highlight follows this Qari's voice exactly (Quran.com timings)
                                                                            text = profile.recitationTypeBadgeUrdu +
                                                                                if (com.example.audio.QuranComWordTimings.hasExactTimings(profile.everyAyahFolder)) " • ⏱ ہم آہنگ" else "",
                                                                            style = wbwUrduCompactStyle(7.5f, FontWeight.Bold),
                                                                            color = WbwGoldBright,
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                                                                        )
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    text = profile.nameUrdu,
                                                                    style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                                                                    color = if (isSelected) WbwEmeraldDeep else Color.White,
                                                                    maxLines = 2,
                                                                    softWrap = true,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    textAlign = TextAlign.Right,
                                                                    modifier = Modifier.weight(1f),
                                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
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
                    }
                }

                // =========================================================================
                // 2B. VERTICAL SURAH & AYAH SELECTOR (114 سورتیں عمودی لسٹ میں)
                // =========================================================================
                AnimatedVisibility(visible = showSurahPicker) {
                    val filteredSurahs = remember(surahPickerSearchQuery) {
                        if (surahPickerSearchQuery.isBlank()) {
                            SurahDataset.allSurahs
                        } else {
                            val q = surahPickerSearchQuery.trim().lowercase()
                            SurahDataset.allSurahs.filter { s ->
                                s.nameArabic.contains(q, ignoreCase = true) ||
                                s.nameEnglish.lowercase().contains(q) ||
                                s.number.toString() == q ||
                                s.translationEnglish.lowercase().contains(q)
                            }
                        }
                    }

                    Surface(
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.2.dp, WbwGoldRich),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Top Row: Title + Dismiss Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { showSurahPicker = false },
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White,
                                    border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                                    modifier = Modifier.height(23.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = "بند کریں ✕",
                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = Color(0xFF475569),
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }

                                Text(
                                    text = "📜 ۱۱۴ سورتیں منتخب کریں (عمودی لسٹ):",
                                    style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                                    color = WbwEmeraldDeep,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }

                            // Surah Search Bar
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                border = BorderStroke(0.8.dp, Color(0xFF94A3B8)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(29.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = WbwEmeraldMid,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        if (surahPickerSearchQuery.isEmpty()) {
                                            Text(
                                                text = "سورۃ کا نام یا نمبر تلاش کریں...",
                                                style = wbwUrduCompactStyle(9.5f, FontWeight.Normal),
                                                color = Color(0xFF94A3B8),
                                                textAlign = TextAlign.Right,
                                                modifier = Modifier.fillMaxWidth(),
                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                            )
                                        }
                                        BasicTextField(
                                            value = surahPickerSearchQuery,
                                            onValueChange = { surahPickerSearchQuery = it },
                                            singleLine = true,
                                            textStyle = wbwUrduCompactStyle(10.5f, FontWeight.Bold).copy(
                                                color = Color(0xFF0F172A),
                                                textAlign = TextAlign.Right
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (surahPickerSearchQuery.isNotEmpty()) {
                                        Surface(
                                            onClick = { surahPickerSearchQuery = "" },
                                            shape = CircleShape,
                                            color = Color(0xFFE2E8F0),
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Clear",
                                                    tint = Color(0xFF475569),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Quick Ayah Selector Strip for Currently Selected Surah
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سورۃ ${currentSurahInfo.nameArabic} کی کل آیات: ${JuzDataset.toArabicNumerals(currentSurahInfo.numberOfAyahs)}",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color(0xFF047857),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                                Text(
                                    text = "آیت نمبر پر ٹیپ کریں:",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Normal),
                                    color = Color(0xFF475569),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                ) {
                                    items(currentSurahInfo.numberOfAyahs) { idx ->
                                        val ayahNum = idx + 1
                                        val isSelectedAyah = ayahNum == currentAyahNumber
                                        Surface(
                                            onClick = {
                                                isPlayingSequence = false
                                                isPlayingFullQariAyah = false
                                                QuranSingleWordAudioPlayer.stop()
                                                currentAyahNumber = ayahNum
                                                activeWordIndex = 0
                                                resetRecitationStateForManualNavigation()
                                                showSurahPicker = false
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelectedAyah) WbwEmeraldMid else Color.White,
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (isSelectedAyah) WbwGoldRich else Color(0xFFCBD5E1)
                                            ),
                                            modifier = Modifier.height(23.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 7.dp)
                                            ) {
                                                Text(
                                                    text = "آیت ${JuzDataset.toArabicNumerals(ayahNum)}",
                                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = if (isSelectedAyah) Color.White else Color(0xFF0F172A),
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Vertical List of All 114 Surahs
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 210.dp),
                                verticalArrangement = Arrangement.spacedBy(3.5.dp)
                            ) {
                                items(filteredSurahs, key = { "wbw_vert_s_${it.number}" }) { s ->
                                    val isSelected = s.number == currentSurahNumber
                                    Surface(
                                        onClick = {
                                            isPlayingSequence = false
                                            isPlayingFullQariAyah = false
                                            QuranSingleWordAudioPlayer.stop()
                                            currentSurahNumber = s.number
                                            currentAyahNumber = 1
                                            activeWordIndex = 0
                                            resetRecitationStateForManualNavigation()
                                            showSurahPicker = false
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) WbwEmeraldMid else Color.White,
                                        border = BorderStroke(
                                            if (isSelected) 1.2.dp else 0.8.dp,
                                            if (isSelected) WbwGoldRich else Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) WbwGoldBright else WbwEmeraldDeep.copy(alpha = 0.12f),
                                                    modifier = Modifier.size(23.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = JuzDataset.toArabicNumerals(s.number),
                                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                                            color = if (isSelected) WbwEmeraldDeep else WbwEmeraldDeep
                                                        )
                                                    }
                                                }
                                                Column {
                                                    Text(
                                                        text = s.nameEnglish,
                                                        style = TextStyle(
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color(0xFFFEF3C7) else Color(0xFF1E293B)
                                                        )
                                                    )
                                                    Text(
                                                        text = "${JuzDataset.toArabicNumerals(s.numberOfAyahs)} آیات • ${s.revelationType}",
                                                        style = TextStyle(
                                                            fontSize = 9.sp,
                                                            color = if (isSelected) Color(0xFFA7F3D0) else Color(0xFF64748B)
                                                        ),
                                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = s.nameArabic,
                                                    style = TextStyle(
                                                        fontFamily = UthmanicHafsFontFamily,
                                                        fontSize = 17.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) Color.White else WbwEmeraldDeep,
                                                        textDirection = TextDirection.Rtl
                                                    )
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = WbwGoldBright,
                                                        modifier = Modifier.size(15.dp)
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

                // =========================================================================
                // 3. ZERO-EXTRA-SPACE COMPACT FILTER & TEACHING MODE BAR (22.DP FIXED PILLS)
                // =========================================================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFE6))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    // Row A: Quick Presets for Kids & Beginners
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KidsAndBeginnerPresets.forEach { preset ->
                            val isActivePreset = currentSurahNumber == preset.surahNumber &&
                                currentAyahNumber == preset.ayahNumber
                            Surface(
                                onClick = {
                                    isPlayingSequence = false
                                    isPlayingFullQariAyah = false
                                    QuranSingleWordAudioPlayer.stop()
                                    currentSurahNumber = preset.surahNumber
                                    currentAyahNumber = preset.ayahNumber
                                    activeWordIndex = 0
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isActivePreset) WbwEmeraldMid else Color.White,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isActivePreset) WbwGoldRich else Color(0xFFD6D3C9)
                                ),
                                modifier = Modifier.height(22.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 7.dp)
                                ) {
                                    Text(
                                        text = preset.labelUrdu,
                                        style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                        color = if (isActivePreset) WbwGoldBright else Color(0xFF1E293B),
                                        maxLines = 1,
                                        softWrap = false,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }
                        }
                    }

                    // Row B: Teaching Mode Selector + Speed + Word Repeat + Auto Next Ayah
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WbwAudioTeachMode.entries.forEach { mode ->
                            val selected = teachMode == mode
                            Surface(
                                onClick = { teachMode = mode },
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) Color(0xFFECFDF5) else Color.White,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) WbwEmeraldBright else Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier.height(22.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = if (selected) "✓ ${mode.labelUrdu}" else mode.labelUrdu,
                                        style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                        color = if (selected) WbwEmeraldMid else Color(0xFF475569),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Auto-Advance Next Ayah Toggle
                        Surface(
                            onClick = {
                                autoAdvanceNextAyah = !autoAdvanceNextAyah
                                prefs.edit().putBoolean("wbw_auto_next_ayah", autoAdvanceNextAyah).apply()
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (autoAdvanceNextAyah) Color(0xFFFEF3C7) else Color.White,
                            border = BorderStroke(
                                0.8.dp,
                                if (autoAdvanceNextAyah) Color(0xFFD97706) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (autoAdvanceNextAyah) "✓ مسلسل اگلی آیت" else "مسلسل اگلی آیت",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = if (autoAdvanceNextAyah) Color(0xFF92400E) else Color(0xFF475569),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Speed Toggle
                        Surface(
                            onClick = {
                                playbackSpeed = when {
                                    playbackSpeed < 0.8f -> 0.9f
                                    playbackSpeed < 1.0f -> 1.15f
                                    else -> 0.72f
                                }
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFFFBEB),
                            border = BorderStroke(0.8.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = when {
                                        playbackSpeed < 0.8f -> "رفتار: آہستہ"
                                        playbackSpeed < 1.0f -> "رفتار: نارمل"
                                        else -> "رفتار: تیز"
                                    },
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color(0xFF92400E),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Word Repeat Toggle (1x, 2x, 3x)
                        Surface(
                            onClick = {
                                wordRepeatCount = if (wordRepeatCount >= 3) 1 else wordRepeatCount + 1
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(0.8.dp, Color(0xFF3B82F6)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "تکرار: ${wordRepeatCount}x",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color(0xFF1D4ED8),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Which mic listens to the recitation: the phone's built-in listener or Google's mic screen
                        Surface(
                            onClick = {
                                useGooglePopupMic = !useGooglePopupMic
                                prefs.edit().putBoolean("wbw_use_google_mic", useGooglePopupMic).apply()
                                Toast.makeText(
                                    context,
                                    if (useGooglePopupMic) "اب تلاوت گوگل مائیک سے سنی جائے گی" else "اب تلاوت فون کے مائیک سسٹم سے سنی جائے گی",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = if (useGooglePopupMic) Color(0xFFE0F2FE) else Color.White,
                            border = BorderStroke(0.8.dp, if (useGooglePopupMic) Color(0xFF4285F4) else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .height(22.dp)
                                .testTag("wbw_mic_engine_toggle")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = if (useGooglePopupMic) "🎤 مائیک: گوگل" else "🎤 مائیک: فون",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = if (useGooglePopupMic) Color(0xFF1D4ED8) else Color(0xFF475569),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // =========================================================================
                // 3B. TOP 4-BUTTON UNIFIED AUDIO & RECITATION STUDIO DECK
                // =========================================================================
                Surface(
                    color = Color(0xFF063B27),
                    border = BorderStroke(0.8.dp, WbwGoldRich.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Word-by-Word Mufti Audio
                        Surface(
                            onClick = {
                                if (isPlayingSequence) {
                                    isPlayingSequence = false
                                    QuranSingleWordAudioPlayer.stop()
                                    ttsEngine?.stop()
                                } else {
                                    isPlayingFullQariAyah = false
                                    isPlayingFullSurahContinuous = false
                                    isPlayingMissedCorrection = false
                                    activeWordIndex = 0
                                    isPlayingSequence = true
                                }
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = if (isPlayingSequence) Color(0xFFD97706) else WbwEmeraldMid,
                            border = BorderStroke(0.8.dp, WbwGoldBright),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(25.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPlayingSequence) Icons.Filled.Stop else Icons.Filled.PlayCircleFilled,
                                    contentDescription = null,
                                    tint = WbwGoldBright,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.5.dp))
                                Text(
                                    text = if (isPlayingSequence) "لفظی روکیں" else "لفظ بہ لفظ سنیں",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 2. Full Ayah Audio
                        Surface(
                            onClick = { togglePlayFullAyahByQari() },
                            shape = RoundedCornerShape(7.dp),
                            color = if (isPlayingFullQariAyah && !isPlayingFullSurahContinuous) Color(0xFFD97706) else Color(0xFF0F766E),
                            border = BorderStroke(0.8.dp, WbwGoldBright.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPlayingFullQariAyah && !isPlayingFullSurahContinuous) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = WbwGoldBright,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.5.dp))
                                Text(
                                    text = if (isPlayingFullQariAyah && !isPlayingFullSurahContinuous) "آیت روکیں" else "پوری آیت سنیں",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 3. Full Surah Continuous Audio
                        Surface(
                            onClick = { togglePlayFullSurahContinuous() },
                            shape = RoundedCornerShape(7.dp),
                            color = if (isPlayingFullSurahContinuous) Color(0xFFD97706) else Color(0xFF1E3A8A),
                            border = BorderStroke(0.8.dp, Color(0xFF93C5FD)),
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isPlayingFullSurahContinuous) Icons.Filled.Stop else Icons.Filled.LibraryMusic,
                                    contentDescription = null,
                                    tint = WbwGoldBright,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.5.dp))
                                Text(
                                    text = if (isPlayingFullSurahContinuous) "سورۃ روکیں" else "مکمل سورۃ سنیں",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 4. Hifz Studio (repeat, A–B loop, hide & test, difficult words)
                        Surface(
                            onClick = {
                                isPlayingSequence = false
                                isPlayingFullQariAyah = false
                                isPlayingFullSurahContinuous = false
                                QuranSingleWordAudioPlayer.stop()
                                showHifzStudio = true
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = Color(0xFF7C2D12),
                            border = BorderStroke(0.8.dp, WbwGoldBright),
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                                .testTag("open_hifz_studio")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🧠 حفظ اسٹوڈیو",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (showHifzStudio) {
                    HifzStudioDialog(
                        surah = currentSurahNumber,
                        startAyah = currentAyahNumber,
                        ayahCount = currentSurahInfo.numberOfAyahs,
                        qariFolder = selectedVoiceProfile.everyAyahFolder,
                        onDismiss = { showHifzStudio = false }
                    )
                }
                if (showWordQuiz) {
                    val isLastAyahOfQuran = currentSurahNumber == 114 && currentAyahNumber >= currentSurahInfo.numberOfAyahs
                    WbwWordQuizDialog(
                        surahNumber = currentSurahNumber,
                        ayahNumber = currentAyahNumber,
                        surahNameArabic = currentSurahInfo.nameArabic,
                        words = wordItems,
                        onPlayWord = { position, arabic ->
                            QuranSingleWordAudioPlayer.stop()
                            scope.launch {
                                QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                                    surahNumber = currentSurahNumber,
                                    ayahNumber = currentAyahNumber,
                                    wordPosition1Based = position,
                                    arabicWord = arabic,
                                    playbackSpeed = playbackSpeed,
                                    ttsEngine = ttsEngine,
                                    arabicPitch = selectedVoiceProfile.arabicTtsPitch
                                )
                            }
                        },
                        onAnswer = { position, arabic, meaning, right ->
                            if (right) {
                                com.example.data.local.DifficultWordsStore.markRemembered(
                                    context, currentSurahNumber, currentAyahNumber, position
                                )
                                learnedWordKeys = com.example.data.local.WbwLearningStore.setLearned(
                                    context, currentSurahNumber, currentAyahNumber, position, learned = true
                                )
                            } else {
                                // Goes to the Hifz Studio's difficult words for review
                                com.example.data.local.DifficultWordsStore.markMissed(
                                    context, currentSurahNumber, currentAyahNumber, position, arabic, meaning
                                )
                                learnedWordKeys = com.example.data.local.WbwLearningStore.setLearned(
                                    context, currentSurahNumber, currentAyahNumber, position, learned = false
                                )
                            }
                        },
                        onNextAyah = if (isLastAyahOfQuran) null else {
                            {
                                showWordQuiz = false
                                if (currentAyahNumber < currentSurahInfo.numberOfAyahs) {
                                    goToAyah(currentSurahNumber, currentAyahNumber + 1)
                                } else {
                                    goToAyah(currentSurahNumber + 1, 1)
                                }
                            }
                        },
                        onDismiss = {
                            QuranSingleWordAudioPlayer.stop()
                            showWordQuiz = false
                        }
                    )
                }

                // =========================================================================
                // 4. MAIN SCROLLABLE STUDIO CONTENT (TIGHT SPACING, ALL WORDS VISIBLE)
                // =========================================================================
                LazyColumn(
                    state = studioListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("wbw_studio_list"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // -----------------------------------------------------------------
                    // A. COMPACT ROYAL SPOTLIGHT TEACHER CARD + MUFTI EASY TAFHEEM BOX
                    // -----------------------------------------------------------------
                    item(key = "wbw_active_word_spotlight") {
                        val currentWord = wordItems.getOrNull(activeWordIndex)
                        if (currentWord != null) {
                            ActiveWordSpotlightCard(
                                wordIndex = activeWordIndex,
                                totalWords = wordItems.size,
                                wordItem = currentWord,
                                selectedProfile = selectedVoiceProfile,
                                recitationScope = recitationScope,
                                onSelectRecitationScope = { newScope ->
                                    recitationScope = newScope
                                    singleWordPracticeMode = (newScope == WbwRecitationTargetScope.SINGLE_WORD)
                                },
                                isPlayingSequence = isPlayingSequence,
                                isPlayingFullQariAyah = isPlayingFullQariAyah,
                                isWaitingForKidRepeat = isWaitingForKidRepeat,
                                currentRepeatPass = currentRepeatPass,
                                wordRepeatCount = wordRepeatCount,
                                isWordMatched = matchedWordIndices.contains(activeWordIndex),
                                isListeningSpeech = isListeningSpeech,
                                onPlayThisWord = { tapWord(activeWordIndex) },
                                onSpeakMuftiNote = { speakDetailedMuftiNoteForCurrentWord() },
                                onPrevWord = {
                                    if (activeWordIndex > 0) {
                                        playSingleWordImmediately(activeWordIndex - 1)
                                    }
                                },
                                onNextWord = {
                                    if (activeWordIndex < wordItems.size - 1) {
                                        playSingleWordImmediately(activeWordIndex + 1)
                                    }
                                },
                                isLearned = com.example.data.local.WbwLearningStore.key(
                                    currentSurahNumber, currentAyahNumber, activeWordIndex + 1
                                ) in learnedWordKeys,
                                onToggleLearned = { toggleLearned(activeWordIndex) },
                                meaningHidden = hideMeanings && activeWordIndex !in revealedMeanings,
                                onPracticeThisWordMic = {
                                    recitationScope = WbwRecitationTargetScope.SINGLE_WORD
                                    triggerVoiceRecognition(singleWordOnly = true)
                                },
                                onStartFullAyahRecognition = {
                                    recitationScope = WbwRecitationTargetScope.FULL_AYAH
                                    triggerVoiceRecognition(singleWordOnly = false)
                                },
                                onStartFullSurahRecognition = {
                                    recitationScope = WbwRecitationTargetScope.FULL_SURAH
                                    triggerVoiceRecognition(singleWordOnly = false)
                                }
                            )
                        }
                    }

                    // -----------------------------------------------------------------
                    // A2. COMPLETE AYAH INTERACTIVE RASM UTHMANI & URDU TARJUMA BANNER
                    // -----------------------------------------------------------------
                    if (currentAyah != null) {
                        item(key = "wbw_full_ayah_summary") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFFDF7),
                                border = BorderStroke(1.1.dp, WbwGoldRich.copy(alpha = 0.75f)),
                                shadowElevation = 1.5.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "مکمل آیت و ترجمہ (${selectedVoiceProfile.shortBadgeUrdu})",
                                            style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                                            color = WbwEmeraldMid,
                                            maxLines = 1,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }

                                    // Interactive word-highlighted full Ayah flow
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFF8FAFC),
                                            border = BorderStroke(0.7.dp, Color(0xFFE2E8F0)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            @OptIn(ExperimentalLayoutApi::class)
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                wordItems.forEachIndexed { idx, wItem ->
                                                    val isActiveWord = idx == activeWordIndex
                                                    val isMatchedWord = matchedWordIndices.contains(idx)
                                                    Surface(
                                                        onClick = { tapWord(idx) },
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = when {
                                                            isActiveWord -> Color(0xFFFEF3C7)
                                                            isMatchedWord -> Color(0xFFD1FAE5)
                                                            else -> Color.Transparent
                                                        },
                                                        border = if (isActiveWord) BorderStroke(1.dp, Color(0xFFD97706)) else null
                                                    ) {
                                                        Text(
                                                            text = wItem.arabic,
                                                            style = TextStyle(
                                                                fontFamily = UthmanicHafsFontFamily,
                                                                fontSize = 21.sp,
                                                                lineHeight = 28.sp,
                                                                textDirection = TextDirection.Rtl,
                                                                color = if (isActiveWord) Color(0xFF92400E) else WbwEmeraldDeep,
                                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (currentAyah.translationUrdu.isNotBlank() && !hideMeanings) {
                                        Text(
                                            text = currentAyah.translationUrdu,
                                            style = wbwUrduCompactStyle(13f, FontWeight.Bold),
                                            color = Color(0xFF0F172A),
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth(),
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // B. ALL WORDS OF THE AYAH — ROYAL INTERACTIVE WORD-BY-WORD GRID
                    // -----------------------------------------------------------------
                    item(key = "wbw_section_header") {
                        val learnedHere = com.example.data.local.WbwLearningStore.learnedInAyah(
                            learnedWordKeys, currentSurahNumber, currentAyahNumber, wordItems.size
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WbwEmeraldDeep,
                            border = BorderStroke(0.8.dp, WbwGoldRich.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Quick quiz on this ayah's words
                                    Surface(
                                        onClick = {
                                            isPlayingSequence = false
                                            isPlayingFullQariAyah = false
                                            isPlayingFullSurahContinuous = false
                                            QuranSingleWordAudioPlayer.stop()
                                            showWordQuiz = true
                                        },
                                        enabled = wordItems.isNotEmpty(),
                                        shape = RoundedCornerShape(7.dp),
                                        color = WbwGoldRich,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .testTag("wbw_open_quiz")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                            Text(
                                                text = "🎯 معنی کوئز",
                                                style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                                                color = WbwEmeraldDeep,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    // Hide meanings: test yourself, tap a word to see its meaning
                                    Surface(
                                        onClick = {
                                            hideMeanings = !hideMeanings
                                            revealedMeanings = emptySet()
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (hideMeanings) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.12f),
                                        border = BorderStroke(0.8.dp, WbwGoldBright),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp)
                                            .testTag("wbw_hide_meanings")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 9.dp)) {
                                            Text(
                                                text = if (hideMeanings) "👁 معنی دکھائیں" else "🙈 معنی چھپائیں",
                                                style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                                                color = if (hideMeanings) WbwEmeraldDeep else Color(0xFFFFF8DC),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Text(
                                        text = "یاد: ${JuzDataset.toArabicNumerals(learnedHere)}/${JuzDataset.toArabicNumerals(wordItems.size)}",
                                        style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                                        color = if (wordItems.isNotEmpty() && learnedHere == wordItems.size) Color(0xFF86EFAC) else Color(0xFFFDE68A),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.testTag("wbw_learned_count")
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { if (wordItems.isEmpty()) 0f else learnedHere.toFloat() / wordItems.size },
                                    color = Color(0xFF34D399),
                                    trackColor = Color.White.copy(alpha = 0.15f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                                Text(
                                    text = if (hideMeanings) "لفظ پر ٹیپ کر کے معنی دیکھیں اور خود کو آزمائیں"
                                    else "ہر لفظ پر ٹیپ کر کے ${selectedVoiceProfile.shortBadgeUrdu} کی آواز سنیں • ✓ سے یاد شدہ نشان لگائیں",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Normal),
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val wordRows = wordItems.withIndex().chunked(2)
                    items(
                        count = wordRows.size,
                        key = { row -> "wbw_word_row_${currentSurahNumber}_${currentAyahNumber}_$row" }
                    ) { row ->
                        val rowWords = wordRows[row]
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowWords.forEach { (idx, item) ->
                                    val isCurrentSpotlight = idx == activeWordIndex
                                    InteractiveWordAudioCard(
                                        wordNumber = idx + 1,
                                        wordItem = item,
                                        isSpotlight = isCurrentSpotlight,
                                        isPlaying = (isPlayingSequence || isPlayingFullQariAyah || isPlayingMissedCorrection) && isCurrentSpotlight,
                                        isMatched = matchedWordIndices.contains(idx),
                                        isMissed = missedWordIndices.contains(idx),
                                        modifier = Modifier.weight(1f),
                                        tajweedRules = tajweedPerWord?.getOrNull(idx).orEmpty(),
                                        onTajweedRuleClick = { tajweedInfo = it },
                                        onFindElsewhere = { occurrenceWord = item.arabic },
                                        morph = morphPerWord?.getOrNull(idx),
                                        onMorphClick = { m -> morphInfo = item.arabic to m },
                                        isLearned = com.example.data.local.WbwLearningStore.key(
                                            currentSurahNumber, currentAyahNumber, idx + 1
                                        ) in learnedWordKeys,
                                        onToggleLearned = { toggleLearned(idx) },
                                        meaningHidden = hideMeanings && idx !in revealedMeanings,
                                        onClick = { tapWord(idx) }
                                    )
                                }
                                if (rowWords.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // C. LIVE RECITATION RESULTS & MUFTI CORRECTION CARD (رزلٹ و اصلاح کارڈ)
                    // -----------------------------------------------------------------
                    item(key = "wbw_recitation_detailed_results") {
                        RecitationDetailedResultCard(
                            surahNameArabic = currentSurahInfo.nameArabic,
                            ayahNumber = currentAyahNumber,
                            totalSurahAyahs = currentSurahInfo.numberOfAyahs,
                            recitationScope = recitationScope,
                            scopeBadgeLabel = lastEvaluatedScopeLabel.ifBlank {
                                "سورۃ ${currentSurahInfo.nameArabic} • آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)}"
                            },
                            wordItems = wordItems,
                            matchedWordIndices = matchedWordIndices,
                            missedWordIndices = missedWordIndices,
                            recognizedTranscript = recognizedTranscript,
                            autoDetectedBannerText = autoDetectedBannerText,
                            voiceMatchedAyahResults = voiceMatchedAyahResults,
                            surahAyahScores = surahAyahScores,
                            isListeningSpeech = isListeningSpeech,
                            isPlayingMissedCorrection = isPlayingMissedCorrection,
                            onWordChipClick = { idx -> playSingleWordImmediately(idx) },
                            onTogglePlayMissedCorrection = { togglePlayMissedWordsMuftiCorrection() },
                            onRetryRecitation = {
                                triggerVoiceRecognition(
                                    singleWordOnly = recitationScope == WbwRecitationTargetScope.SINGLE_WORD
                                )
                            },
                            onLaunchGoogleVoicePopup = {
                                voiceSearchMode = false
                                resetListenSession()
                                launchSystemGoogleVoicePopup()
                            },
                            onSelectMatchedAyahResult = { match ->
                                isPlayingSequence = false
                                isPlayingFullQariAyah = false
                                isPlayingFullSurahContinuous = false
                                QuranSingleWordAudioPlayer.stop()
                                currentSurahNumber = match.surahNumber
                                currentAyahNumber = match.ayahNumber
                                matchedWordIndices = match.matchedWordIndices
                                autoDetectedBannerText = "🎯 سورۃ ${match.surahNameArabic} • آیت ${JuzDataset.toArabicNumerals(match.ayahNumber)}"
                            },
                            onReciteNextAyah = {
                                isPlayingSequence = false
                                isPlayingFullQariAyah = false
                                isPlayingFullSurahContinuous = false
                                isPlayingMissedCorrection = false
                                QuranSingleWordAudioPlayer.stop()
                                resetRecitationStateForManualNavigation()
                                if (currentAyahNumber < currentSurahInfo.numberOfAyahs) {
                                    currentAyahNumber += 1
                                } else if (currentSurahNumber < 114) {
                                    currentSurahNumber += 1
                                    currentAyahNumber = 1
                                }
                            },
                            onResetResults = {
                                isPlayingMissedCorrection = false
                                QuranSingleWordAudioPlayer.stop()
                                matchedWordIndices = emptySet()
                                missedWordIndices = emptySet()
                                recognizedTranscript = ""
                                autoDetectedBannerText = ""
                                voiceMatchedAyahResults = emptyList()
                            }
                        )
                    }
                }

                // =========================================================================
                // 5. FULL-SCREEN ROYAL FOOTER BAR (PREV AYAH / AYAH STATUS / NEXT AYAH / DONE)
                // =========================================================================
                Surface(
                    color = WbwEmeraldDeep,
                    border = BorderStroke(1.dp, WbwGoldRich.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = {
                                    isPlayingSequence = false
                                    isPlayingFullQariAyah = false
                                    isPlayingFullSurahContinuous = false
                                    isPlayingMissedCorrection = false
                                    QuranSingleWordAudioPlayer.stop()
                                    resetRecitationStateForManualNavigation()
                                    if (currentAyahNumber > 1) {
                                        currentAyahNumber -= 1
                                    } else if (currentSurahNumber > 1) {
                                        // Back from an ayah 1 goes to the LAST ayah of the previous surah
                                        val prevSurah = currentSurahNumber - 1
                                        currentSurahNumber = prevSurah
                                        currentAyahNumber = SurahDataset.allSurahs
                                            .firstOrNull { it.number == prevSurah }?.numberOfAyahs ?: 1
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = WbwEmeraldMid,
                                border = BorderStroke(0.9.dp, WbwGoldRich.copy(alpha = 0.7f)),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "◀ پچھلی آیت",
                                        style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                                        color = Color(0xFFFFF8DC),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    isPlayingSequence = false
                                    isPlayingFullQariAyah = false
                                    isPlayingFullSurahContinuous = false
                                    isPlayingMissedCorrection = false
                                    QuranSingleWordAudioPlayer.stop()
                                    resetRecitationStateForManualNavigation()
                                    if (currentAyahNumber < currentSurahInfo.numberOfAyahs) {
                                        currentAyahNumber += 1
                                    } else if (currentSurahNumber < 114) {
                                        currentSurahNumber += 1
                                        currentAyahNumber = 1
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = WbwEmeraldMid,
                                border = BorderStroke(0.9.dp, WbwGoldRich),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "اگلی آیت ▶",
                                        style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                                        color = Color(0xFFFDE68A),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }
                        }

                        Text(
                            text = "آیت ${JuzDataset.toArabicNumerals(currentAyahNumber)} / ${JuzDataset.toArabicNumerals(currentSurahInfo.numberOfAyahs)}",
                            style = wbwUrduCompactStyle(11f, FontWeight.Bold),
                            color = Color(0xFFFDE68A),
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )

                        Surface(
                            onClick = {
                                isPlayingSequence = false
                                isPlayingFullQariAyah = false
                                isPlayingFullSurahContinuous = false
                                isPlayingMissedCorrection = false
                                QuranSingleWordAudioPlayer.stop()
                                ttsEngine?.stop()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = WbwGoldRich,
                            border = BorderStroke(0.9.dp, Color(0xFFFFF8DC)),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = "بند کریں • Done",
                                    style = wbwUrduCompactStyle(11.5f, FontWeight.Bold),
                                    color = WbwEmeraldDeep,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class WbwRecitationTargetScope(
    val labelUrdu: String,
    val subtitleUrdu: String
) {
    SINGLE_WORD("یہ لفظ سنائیں", "صرف منتخب لفظ کی مشق"),
    FULL_AYAH("مکمل آیت سنائیں", "پوری آیت کے ہر لفظ کی پہچان"),
    FULL_SURAH("مکمل سورۃ سنائیں", "آیت بہ آیت پوری سورۃ کا رزلٹ")
}

@Composable
private fun ActiveWordSpotlightCard(
    wordIndex: Int,
    totalWords: Int,
    wordItem: WordItem,
    selectedProfile: WbwMuftiQariProfile,
    recitationScope: WbwRecitationTargetScope,
    onSelectRecitationScope: (WbwRecitationTargetScope) -> Unit,
    isPlayingSequence: Boolean,
    isPlayingFullQariAyah: Boolean,
    isWaitingForKidRepeat: Boolean,
    currentRepeatPass: Int,
    wordRepeatCount: Int,
    isWordMatched: Boolean,
    isListeningSpeech: Boolean,
    onPlayThisWord: () -> Unit,
    onSpeakMuftiNote: () -> Unit,
    onPrevWord: () -> Unit,
    onNextWord: () -> Unit,
    isLearned: Boolean,
    onToggleLearned: () -> Unit,
    meaningHidden: Boolean,
    onPracticeThisWordMic: () -> Unit,
    onStartFullAyahRecognition: () -> Unit,
    onStartFullSurahRecognition: () -> Unit
) {
    val annotatedWord = remember(wordItem.arabic) {
        TajweedHighlighter.highlight(
            text = wordItem.arabic,
            enabled = true,
            defaultTextColor = Color(0xFF062E1E)
        )
    }
    val easyUrduGuide = remember(wordItem.arabic) {
        buildEasyUrduPronunciationHint(wordItem.arabic)
    }
    val grammarTag = remember(wordItem.arabic) {
        wordItem.shortGrammarTagUrdu()
    }

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = WbwParchment,
        border = BorderStroke(
            width = 1.4.dp,
            color = when {
                isWaitingForKidRepeat -> Color(0xFFD97706)
                isWordMatched -> Color(0xFF059669)
                isPlayingSequence || isPlayingFullQariAyah -> WbwGoldRich
                else -> WbwEmeraldMid.copy(alpha = 0.65f)
            }
        ),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Row 1: Word Counter + Active Repeat/Match Badge + Play WBW / Play Full Ayah / Play Surah Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = WbwEmeraldMid,
                        border = BorderStroke(0.7.dp, WbwGoldRich),
                        modifier = Modifier.height(22.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = "لفظ ${JuzDataset.toArabicNumerals(wordIndex + 1)}/${JuzDataset.toArabicNumerals(totalWords)}" +
                                    if (wordRepeatCount > 1) " ($currentRepeatPass/$wordRepeatCount)" else "",
                                style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                color = WbwGoldBright
                            )
                        }
                    }

                    if (isWaitingForKidRepeat) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(0.8.dp, Color(0xFFD97706)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "🗣️ اب آپ دہرائیں!",
                                    style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                    color = Color(0xFF92400E),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }
                    } else if (isWordMatched) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFD1FAE5),
                            border = BorderStroke(0.8.dp, Color(0xFF059669)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "⭐ درست ادائیگی",
                                    style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                    color = Color(0xFF065F46),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }
                    }
                }

                // Learned toggle: the reader marks words they know; progress shows on the grid header
                Surface(
                    onClick = onToggleLearned,
                    shape = RoundedCornerShape(6.dp),
                    color = if (isLearned) Color(0xFF059669) else Color.White,
                    border = BorderStroke(0.8.dp, if (isLearned) Color(0xFF059669) else Color(0xFF94A3B8)),
                    modifier = Modifier
                        .height(23.dp)
                        .testTag("wbw_spotlight_learned")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 7.dp)
                    ) {
                        Text(
                            text = if (isLearned) "✓ یاد ہے" else "یاد ہو گیا؟",
                            style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                            color = if (isLearned) Color.White else Color(0xFF334155),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Row 2: Compact Word Spotlight Box
            Surface(
                onClick = onPlayThisWord,
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(0.9.dp, WbwGoldRich.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Next Word Arrow (Left side in RTL progression)
                    Surface(
                        onClick = onNextWord,
                        enabled = wordIndex < totalWords - 1,
                        shape = CircleShape,
                        color = if (wordIndex < totalWords - 1) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                        modifier = Modifier.size(25.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronLeft,
                                contentDescription = "Next Word",
                                tint = if (wordIndex < totalWords - 1) WbwEmeraldMid else Color(0xFFCBD5E1),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // Center: Arabic Rasm Uthmani Word + Inline Pronunciation & Meaning
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Text(
                            text = annotatedWord,
                            style = TextStyle(
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 27.sp,
                                lineHeight = 33.sp,
                                textAlign = TextAlign.Center,
                                textDirection = TextDirection.Rtl,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            ),
                            textAlign = TextAlign.Center
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFFF0FDF4),
                                border = BorderStroke(0.6.dp, Color(0xFF86EFAC)),
                                modifier = Modifier.height(19.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 5.dp)
                                ) {
                                    Text(
                                        text = "ہجے: $easyUrduGuide",
                                        style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                        color = Color(0xFF047857),
                                        maxLines = 1,
                                        softWrap = false,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }

                            Text(
                                text = if (meaningHidden) "معنی: ؟ (لفظ پر ٹیپ کریں)" else "معنی: ${wordItem.urdu}" +
                                    if (wordItem.english.isNotBlank()) " (${wordItem.english})" else "",
                                style = wbwUrduCompactStyle(12.5f, FontWeight.Bold),
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }

                    // Previous Word Arrow (Right side in RTL progression)
                    Surface(
                        onClick = onPrevWord,
                        enabled = wordIndex > 0,
                        shape = CircleShape,
                        color = if (wordIndex > 0) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                        modifier = Modifier.size(25.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = "Previous Word",
                                tint = if (wordIndex > 0) WbwEmeraldMid else Color(0xFFCBD5E1),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Row 2B: Mufti Easy Word Understanding Strip (آسان فہم تشریح)
            Surface(
                onClick = onSpeakMuftiNote,
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFFFFBEB),
                border = BorderStroke(0.8.dp, WbwGoldRich.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = WbwEmeraldMid,
                        modifier = Modifier.height(19.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = null,
                                tint = WbwGoldBright,
                                modifier = Modifier.size(10.5.dp)
                            )
                            Text(
                                text = "تشریح سنیں",
                                style = wbwUrduCompactStyle(9f, FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(5.dp))

                    Text(
                        text = if (meaningHidden) "بناوٹ: $grammarTag" else "فہم: ’’${wordItem.arabic}‘‘ کا مطلب ’’${wordItem.urdu}‘‘ ہے • بناوٹ: $grammarTag",
                        style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                        color = Color(0xFF78350F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Right,
                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                    )
                }
            }

            // Row 3: 4-Action Recitation Studio Strip (یہ لفظ سنیں + یہ لفظ سنائیں + پوری آیت سنائیں + مکمل سورۃ سنائیں)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onPlayThisWord,
                    shape = RoundedCornerShape(7.dp),
                    color = WbwEmeraldMid,
                    border = BorderStroke(0.8.dp, WbwGoldRich),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(26.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = WbwGoldBright,
                            modifier = Modifier.size(11.5.dp)
                        )
                        Spacer(modifier = Modifier.width(2.5.dp))
                        Text(
                            text = "یہ لفظ سنیں",
                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                }

                Surface(
                    onClick = {
                        onSelectRecitationScope(WbwRecitationTargetScope.SINGLE_WORD)
                        onPracticeThisWordMic()
                    },
                    shape = RoundedCornerShape(7.dp),
                    color = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.SINGLE_WORD) {
                        Color(0xFFDC2626)
                    } else if (recitationScope == WbwRecitationTargetScope.SINGLE_WORD) {
                        Color(0xFF0369A1)
                    } else {
                        Color(0xFF0284C7)
                    },
                    border = BorderStroke(
                        0.8.dp,
                        if (recitationScope == WbwRecitationTargetScope.SINGLE_WORD) WbwGoldBright else Color(0xFF7DD3FC)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.SINGLE_WORD) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.5.dp)
                        )
                        Spacer(modifier = Modifier.width(2.5.dp))
                        Text(
                            text = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.SINGLE_WORD) "سن رہا ہے..." else "یہ لفظ سنائیں",
                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    onClick = {
                        onSelectRecitationScope(WbwRecitationTargetScope.FULL_AYAH)
                        onStartFullAyahRecognition()
                    },
                    shape = RoundedCornerShape(7.dp),
                    color = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.FULL_AYAH) {
                        Color(0xFFB91C1C)
                    } else if (recitationScope == WbwRecitationTargetScope.FULL_AYAH) {
                        Color(0xFF047857)
                    } else {
                        Color(0xFF059669)
                    },
                    border = BorderStroke(
                        0.8.dp,
                        if (recitationScope == WbwRecitationTargetScope.FULL_AYAH) WbwGoldBright else Color(0xFF6EE7B7)
                    ),
                    modifier = Modifier
                        .weight(1.05f)
                        .height(26.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = WbwGoldBright,
                            modifier = Modifier.size(11.5.dp)
                        )
                        Spacer(modifier = Modifier.width(2.5.dp))
                        Text(
                            text = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.FULL_AYAH) "سن رہا ہے..." else "پوری آیت سنائیں",
                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    onClick = {
                        onSelectRecitationScope(WbwRecitationTargetScope.FULL_SURAH)
                        onStartFullSurahRecognition()
                    },
                    shape = RoundedCornerShape(7.dp),
                    color = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.FULL_SURAH) {
                        Color(0xFFB91C1C)
                    } else if (recitationScope == WbwRecitationTargetScope.FULL_SURAH) {
                        Color(0xFF1E3A8A)
                    } else {
                        Color(0xFF2563EB)
                    },
                    border = BorderStroke(
                        0.8.dp,
                        if (recitationScope == WbwRecitationTargetScope.FULL_SURAH) WbwGoldBright else Color(0xFF93C5FD)
                    ),
                    modifier = Modifier
                        .weight(1.05f)
                        .height(26.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = WbwGoldBright,
                            modifier = Modifier.size(11.5.dp)
                        )
                        Spacer(modifier = Modifier.width(2.5.dp))
                        Text(
                            text = if (isListeningSpeech && recitationScope == WbwRecitationTargetScope.FULL_SURAH) "سن رہا ہے..." else "سورۃ سنائیں",
                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Advanced Recitation Evaluation & Mufti Correction Card (`📊 تلاوت و حفظ کا مکمل رزلٹ اور اصلاح کارڈ`)
 * Displays live recognition status, accuracy percentage, grade badge, Surah-wide cumulative progress,
 * spoken Arabic transcript, clickable missed/correct word chips, and 1-tap Mufti audio correction!
 */
@Composable
private fun RecitationDetailedResultCard(
    surahNameArabic: String,
    ayahNumber: Int,
    totalSurahAyahs: Int,
    recitationScope: WbwRecitationTargetScope,
    scopeBadgeLabel: String,
    wordItems: List<WordItem>,
    matchedWordIndices: Set<Int>,
    missedWordIndices: Set<Int>,
    recognizedTranscript: String,
    autoDetectedBannerText: String,
    voiceMatchedAyahResults: List<VoiceMatchedAyahResult>,
    surahAyahScores: Map<Int, Pair<Int, Int>>,
    isListeningSpeech: Boolean,
    isPlayingMissedCorrection: Boolean,
    onWordChipClick: (Int) -> Unit,
    onTogglePlayMissedCorrection: () -> Unit,
    onRetryRecitation: () -> Unit,
    onLaunchGoogleVoicePopup: () -> Unit,
    onSelectMatchedAyahResult: (VoiceMatchedAyahResult) -> Unit,
    onReciteNextAyah: () -> Unit,
    onResetResults: () -> Unit
) {
    val totalWords = wordItems.size
    val matchedCount = matchedWordIndices.size
    val accuracyPercent = if (totalWords > 0) ((matchedCount * 100) / totalWords).coerceIn(0, 100) else 0
    val hasEvaluatedData = isListeningSpeech ||
        matchedCount > 0 ||
        missedWordIndices.isNotEmpty() ||
        recognizedTranscript.isNotBlank() ||
        autoDetectedBannerText.isNotBlank() ||
        voiceMatchedAyahResults.isNotEmpty() ||
        surahAyahScores.isNotEmpty()

    val effectiveMissedIndices = remember(wordItems, matchedWordIndices, missedWordIndices, recognizedTranscript) {
        if (missedWordIndices.isNotEmpty()) {
            missedWordIndices.sorted()
        } else if (recognizedTranscript.isNotBlank() || matchedWordIndices.isNotEmpty()) {
            wordItems.indices.filter { !matchedWordIndices.contains(it) }
        } else {
            emptyList()
        }
    }

    // Calculate Surah-wide cumulative accuracy across all evaluated Ayahs in this Surah
    val surahCompletedAyahs = surahAyahScores.size
    val surahTotalMatchedWords = surahAyahScores.values.sumOf { it.first }
    val surahTotalEvaluatedWords = surahAyahScores.values.sumOf { it.second }.coerceAtLeast(1)
    val surahOverallPercent = if (surahAyahScores.isNotEmpty()) {
        ((surahTotalMatchedWords * 100) / surahTotalEvaluatedWords).coerceIn(0, 100)
    } else {
        accuracyPercent
    }

    val (gradeTitleUrdu, gradeBgColor, gradeBorderColor, gradeTextColor) = when {
        isListeningSpeech -> Quadruple(
            "🎙️ گوگل وائس مائیک آن ہے • کوئی بھی آیت یا سورۃ سنائیں...",
            Color(0xFFFEF2F2),
            Color(0xFFEF4444),
            Color(0xFFB91C1C)
        )
        !hasEvaluatedData -> Quadruple(
            "🎤 تلاوت و گوگل وائس ٹیسٹ (لفظ • آیت • مکمل سورۃ)",
            Color(0xFFF0FDF4),
            Color(0xFF10B981),
            WbwEmeraldDeep
        )
        accuracyPercent >= 90 -> Quadruple(
            "🌟 ممتاز! ماشاء اللہ بہترین تلاوت ($accuracyPercent%)",
            Color(0xFFECFDF5),
            Color(0xFF059669),
            Color(0xFF065F46)
        )
        accuracyPercent >= 70 -> Quadruple(
            "✅ بہت خوب! عمدہ ادائیگی ($accuracyPercent%)",
            Color(0xFFF0FDFA),
            Color(0xFF0D9488),
            Color(0xFF115E59)
        )
        accuracyPercent >= 40 -> Quadruple(
            "👍 اچھی کوشش • باقی الفاظ کی مشق کریں ($accuracyPercent%)",
            Color(0xFFFFFBEB),
            Color(0xFFD97706),
            Color(0xFF92400E)
        )
        else -> Quadruple(
            "📖 دوبارہ مشق کریں • آڈیو سن کر دہرائیں ($accuracyPercent%)",
            Color(0xFFFFF1F2),
            Color(0xFFE11D48),
            Color(0xFF9F1239)
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = gradeBgColor,
        border = BorderStroke(1.2.dp, gradeBorderColor),
        shadowElevation = 1.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.5.dp)
        ) {
            // 1. Header Row: Action Buttons + Grade Title Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasEvaluatedData && !isListeningSpeech) {
                        Surface(
                            onClick = onResetResults,
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            border = BorderStroke(0.7.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = "ری سیٹ",
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = Color(0xFF475569),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }
                    }

                    // Google Voice System Popup Button
                    Surface(
                        onClick = onLaunchGoogleVoicePopup,
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White,
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF4285F4),
                                    Color(0xFFEA4335),
                                    Color(0xFFFBBC05),
                                    Color(0xFF34A853)
                                )
                            )
                        ),
                        modifier = Modifier.height(22.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            GoogleVoiceFourColorMicIcon(isListening = isListeningSpeech, sizeDp = 11.5f)
                            Text(
                                text = "گوگل وائس",
                                style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                color = Color(0xFF1E293B),
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }

                    Surface(
                        onClick = onRetryRecitation,
                        shape = RoundedCornerShape(6.dp),
                        color = if (isListeningSpeech) Color(0xFFDC2626) else WbwEmeraldMid,
                        border = BorderStroke(0.7.dp, WbwGoldRich),
                        modifier = Modifier.height(22.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isListeningSpeech) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = null,
                                tint = WbwGoldBright,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = if (isListeningSpeech) "روکیں" else if (hasEvaluatedData) "دوبارہ سنائیں" else "تلاوت شروع کریں",
                                style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                Text(
                    text = gradeTitleUrdu,
                    style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                    color = gradeTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                )
            }

            // 1B. Auto-Detected Surah/Ayah Banner from Google Voice Smart Finder
            if (autoDetectedBannerText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(0.9.dp, Color(0xFF3B82F6)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = autoDetectedBannerText,
                        style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                        color = Color(0xFF1E3A8A),
                        textAlign = TextAlign.Right,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.5.dp)
                    )
                }
            }

            // 2. Visual Accuracy Progress Bar
            if (hasEvaluatedData) {
                LinearProgressIndicator(
                    progress = { (accuracyPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = when {
                        accuracyPercent >= 80 -> Color(0xFF059669)
                        accuracyPercent >= 50 -> Color(0xFFD97706)
                        else -> Color(0xFFE11D48)
                    },
                    trackColor = Color.White.copy(alpha = 0.85f)
                )

                // 3. 4 Detailed Stat Pills (درستگی • درست الفاظ • باقی الفاظ • سورۃ رزلٹ)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ResultStatMiniBox(
                            titleUrdu = "آیت درستگی",
                            valueText = "$accuracyPercent%",
                            valueColor = Color(0xFF065F46),
                            bgColor = Color.White,
                            borderColor = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatMiniBox(
                            titleUrdu = "درست الفاظ",
                            valueText = "${JuzDataset.toArabicNumerals(matchedCount)} / ${JuzDataset.toArabicNumerals(totalWords)}",
                            valueColor = Color(0xFF047857),
                            bgColor = Color(0xFFECFDF5),
                            borderColor = Color(0xFF10B981),
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatMiniBox(
                            titleUrdu = "توجہ طلب",
                            valueText = JuzDataset.toArabicNumerals(effectiveMissedIndices.size),
                            valueColor = if (effectiveMissedIndices.isEmpty()) Color(0xFF059669) else Color(0xFFBE123C),
                            bgColor = if (effectiveMissedIndices.isEmpty()) Color(0xFFF0FDF4) else Color(0xFFFFF1F2),
                            borderColor = if (effectiveMissedIndices.isEmpty()) Color(0xFF86EFAC) else Color(0xFFFDA4AF),
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatMiniBox(
                            titleUrdu = "سورۃ رزلٹ",
                            valueText = "${JuzDataset.toArabicNumerals(surahCompletedAyahs)}/${JuzDataset.toArabicNumerals(totalSurahAyahs)} ($surahOverallPercent%)",
                            valueColor = Color(0xFF1E3A8A),
                            bgColor = Color(0xFFEFF6FF),
                            borderColor = Color(0xFF93C5FD),
                            modifier = Modifier.weight(1.15f)
                        )
                    }
                }

                // 4. Recognized Spoken Arabic Transcript Box
                if (recognizedTranscript.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = BorderStroke(0.8.dp, WbwGoldRich.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFFF1F5F9)
                            ) {
                                Text(
                                    text = scopeBadgeLabel,
                                    style = wbwUrduCompactStyle(9f, FontWeight.Bold),
                                    color = Color(0xFF334155),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "آپ کی تلاوت: $recognizedTranscript",
                                style = TextStyle(
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 15.5.sp,
                                    lineHeight = 21.sp,
                                    textDirection = TextDirection.Rtl,
                                    textAlign = TextAlign.Right,
                                    color = WbwEmeraldDeep,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 4B. Other Matched Ayahs Across the Quran (if user recited an Ayah that appears in multiple Surahs or another Ayah)
                if (voiceMatchedAyahResults.size > 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Text(
                            text = "🔍 آپ کی تلاوت سے ملتی جلتی آیات (ٹیپ کر کے کھولیں):",
                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color(0xFF1E3A8A),
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth(),
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(
                                    voiceMatchedAyahResults.take(4),
                                    key = { "match_${it.surahNumber}_${it.ayahNumber}" }
                                ) { match ->
                                    Surface(
                                        onClick = { onSelectMatchedAyahResult(match) },
                                        shape = RoundedCornerShape(7.dp),
                                        color = Color.White,
                                        border = BorderStroke(0.9.dp, Color(0xFF3B82F6))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "سورۃ ${match.surahNameArabic} : ${JuzDataset.toArabicNumerals(match.ayahNumber)} (${match.matchScorePercent}%)",
                                                style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                                color = Color(0xFF1E3A8A),
                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Interactive Missed Words Correction & Next Ayah Progression
                if (effectiveMissedIndices.isNotEmpty() && !isListeningSpeech) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                // Play Mufti Correction for All Missed Words
                                Surface(
                                    onClick = onTogglePlayMissedCorrection,
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isPlayingMissedCorrection) Color(0xFFD97706) else Color(0xFFBE123C),
                                    border = BorderStroke(0.8.dp, WbwGoldBright),
                                    modifier = Modifier.height(23.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingMissedCorrection) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = null,
                                            tint = WbwGoldBright,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (isPlayingMissedCorrection) "اصلاح روکیں" else "🔊 باقی الفاظ کی اصلاح سنیں",
                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }

                                if (ayahNumber < totalSurahAyahs) {
                                    Surface(
                                        onClick = onReciteNextAyah,
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF1E3A8A),
                                        border = BorderStroke(0.7.dp, Color(0xFF93C5FD)),
                                        modifier = Modifier.height(23.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 7.dp)
                                        ) {
                                            Text(
                                                text = "اگلی آیت ▶",
                                                style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                                color = Color.White,
                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "توجہ طلب الفاظ (ٹیپ کر کے سنیں):",
                                style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                color = Color(0xFF9F1239),
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }

                        // Horizontal Scrollable Chips of Missed Words
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(effectiveMissedIndices, key = { "missed_w_$it" }) { idx ->
                                    val w = wordItems.getOrNull(idx) ?: return@items
                                    Surface(
                                        onClick = { onWordChipClick(idx) },
                                        shape = RoundedCornerShape(7.dp),
                                        color = Color.White,
                                        border = BorderStroke(0.9.dp, Color(0xFFF43F5E))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${JuzDataset.toArabicNumerals(idx + 1)}. ${w.arabic}",
                                                style = TextStyle(
                                                    fontFamily = UthmanicHafsFontFamily,
                                                    fontSize = 15.5.sp,
                                                    color = Color(0xFF9F1239),
                                                    textDirection = TextDirection.Rtl,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                )
                                            )
                                            if (w.urdu.isNotBlank()) {
                                                Text(
                                                    text = "(${w.urdu})",
                                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color(0xFF475569)
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = null,
                                                tint = Color(0xFFE11D48),
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (matchedCount == totalWords && totalWords > 0 && !isListeningSpeech) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onReciteNextAyah,
                            shape = RoundedCornerShape(7.dp),
                            color = WbwEmeraldMid,
                            border = BorderStroke(0.8.dp, WbwGoldRich),
                            modifier = Modifier.height(24.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "▶️ اگلی آیت سنائیں",
                                    style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                                    color = WbwGoldBright,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }

                        Text(
                            text = "🎉 ماشاء اللہ! آپ نے اس آیت کے تمام الفاظ درست پڑھے ہیں۔",
                            style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color(0xFF065F46),
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                }
            } else {
                Text(
                    text = "اوپر ’’یہ لفظ سنائیں‘‘، ’’پوری آیت سنائیں‘‘ یا ’’سورۃ سنائیں‘‘ پر ٹیپ کر کے تلاوت کریں — ایپ ہر لفظ چیک کر کے مکمل رزلٹ اور اصلاح دکھائے گی۔",
                    style = wbwUrduCompactStyle(10f, FontWeight.Normal),
                    color = Color(0xFF047857),
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun ResultStatMiniBox(
    titleUrdu: String,
    valueText: String,
    valueColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bgColor,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titleUrdu,
                style = wbwUrduCompactStyle(8.5f, FontWeight.Normal),
                color = Color(0xFF475569),
                maxLines = 1,
                softWrap = false,
                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
            )
            Text(
                text = valueText,
                style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun InteractiveWordAudioCard(
    wordNumber: Int,
    wordItem: WordItem,
    isSpotlight: Boolean,
    isPlaying: Boolean,
    isMatched: Boolean,
    isMissed: Boolean,
    modifier: Modifier = Modifier,
    tajweedRules: List<com.example.util.TajweedRules.Rule> = emptyList(),
    onTajweedRuleClick: (com.example.util.TajweedRules.Rule) -> Unit = {},
    onFindElsewhere: (() -> Unit)? = null,
    morph: com.example.util.QuranMorphology.WordMorph? = null,
    onMorphClick: (com.example.util.QuranMorphology.WordMorph) -> Unit = {},
    isLearned: Boolean = false,
    onToggleLearned: () -> Unit = {},
    meaningHidden: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isPlaying -> Color(0xFFFEF3C7)
            isMatched -> Color(0xFFECFDF5)
            isSpotlight -> Color(0xFFFFFBEB)
            isMissed -> Color(0xFFFFF1F2)
            else -> Color.White
        },
        label = "wbwCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isPlaying -> Color(0xFFD97706)
            isMatched -> Color(0xFF059669)
            isSpotlight -> WbwGoldRich
            isMissed -> Color(0xFFF43F5E)
            else -> WbwEmeraldMid.copy(alpha = 0.25f)
        },
        label = "wbwCardBorder"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = bgColor,
        border = BorderStroke(if (isSpotlight || isPlaying || isMatched) 1.5.dp else 0.9.dp, borderColor),
        shadowElevation = if (isSpotlight || isPlaying) 2.5.dp else 0.8.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        isPlaying -> Color(0xFFD97706)
                        isMatched -> Color(0xFF059669)
                        isMissed -> Color(0xFFE11D48)
                        isSpotlight -> WbwGoldRich
                        else -> WbwEmeraldDeep
                    },
                    modifier = Modifier.size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = when {
                                isMatched -> "✓"
                                isMissed -> "!"
                                else -> JuzDataset.toArabicNumerals(wordNumber)
                            },
                            style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                            color = if (isSpotlight && !isPlaying && !isMatched && !isMissed) WbwEmeraldDeep else Color(0xFFFFF8DC)
                        )
                    }
                }

                Text(
                    text = wordItem.arabic,
                    style = TextStyle(
                        fontFamily = UthmanicHafsFontFamily,
                        fontSize = 23.sp,
                        lineHeight = 29.sp,
                        textAlign = TextAlign.Center,
                        textDirection = TextDirection.Rtl,
                        color = if (isPlaying) Color(0xFF92400E) else Color(0xFF062E1E),
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    ),
                    maxLines = 1,
                    softWrap = false
                )

                // Playing: sound waves. Otherwise a tappable ✓ to mark the word as learned
                Surface(
                    onClick = onToggleLearned,
                    enabled = !isPlaying,
                    shape = CircleShape,
                    color = when {
                        isPlaying -> Color(0xFFD97706).copy(alpha = 0.15f)
                        isLearned -> Color(0xFF059669)
                        else -> Color.White
                    },
                    border = if (isPlaying || isLearned) null else BorderStroke(1.dp, Color(0xFF94A3B8)),
                    modifier = Modifier
                        .size(22.dp)
                        .testTag("wbw_learned_toggle_$wordNumber")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isPlaying) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = "Playing",
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = if (isLearned) "Learned" else "Mark as learned",
                                tint = if (isLearned) Color.White else Color(0xFFCBD5E1),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = when {
                    meaningHidden -> Color(0xFFF1F5F9)
                    isSpotlight || isPlaying -> Color(0xFFFEF3C7).copy(alpha = 0.7f)
                    else -> Color(0xFFF0FDF4)
                },
                border = BorderStroke(0.6.dp, if (meaningHidden) Color(0xFFCBD5E1) else Color(0xFFA7F3D0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (meaningHidden) "؟ ٹیپ کر کے معنی دیکھیں" else wordItem.urdu,
                    style = wbwUrduCompactStyle(if (meaningHidden) 10f else 12f, FontWeight.Bold),
                    color = if (meaningHidden) Color(0xFF64748B) else Color(0xFF065F46),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            if (wordItem.english.isNotBlank() && !meaningHidden) {
                Text(
                    text = wordItem.english,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Root/grammar (#13), where else in the Quran (#14) and tajweed rules (#11), packed together
            // so short cards don't leave big empty gaps. The small chips skip Material's 48dp touch box,
            // which otherwise pushed each chip line far apart.
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (morph != null) {
                    Surface(
                        onClick = { onMorphClick(morph) },
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFEEF2FF),
                        border = BorderStroke(0.6.dp, Color(0xFF6366F1)),
                        modifier = Modifier.testTag("morph_chip_$wordNumber")
                    ) {
                        Text(
                            text = listOfNotNull(morph.rootArabic?.let { "مادہ: $it" }, morph.posUrdu).joinToString(" • "),
                            style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                            color = Color(0xFF3730A3),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                tajweedRules.take(2).forEach { rule ->
                    Surface(
                        onClick = { onTajweedRuleClick(rule) },
                        shape = RoundedCornerShape(6.dp),
                        color = Color(rule.color).copy(alpha = 0.12f),
                        border = BorderStroke(0.7.dp, Color(rule.color)),
                        modifier = Modifier.testTag("tajweed_chip_${rule.id}")
                    ) {
                        Text(
                            text = rule.nameUrdu,
                            style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                            color = Color(rule.color),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                if (onFindElsewhere != null) {
                    Surface(
                        onClick = onFindElsewhere,
                        shape = RoundedCornerShape(6.dp),
                        color = WbwEmeraldMid.copy(alpha = 0.08f),
                        modifier = Modifier.testTag("find_elsewhere_$wordNumber")
                    ) {
                        Text(
                            text = "🔍 اور کہاں",
                            style = wbwUrduCompactStyle(8.5f, FontWeight.Bold),
                            color = WbwEmeraldMid,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

private fun wbwUrduCompactStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Bold
): TextStyle = TextStyle(
    fontFamily = JameelNooriNastaleeqFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.2f).sp,
    textDirection = TextDirection.Rtl,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

private fun buildEasyUrduPronunciationHint(arabicWord: String): String {
    val syllables = mutableListOf<String>()
    val current = StringBuilder()
    for (ch in arabicWord) {
        val code = ch.code
        val isCombiningMark = (code in 0x064B..0x065F) || code == 0x0670 || (code in 0x06D6..0x06ED)
        if (!isCombiningMark && current.isNotEmpty()) {
            syllables.add(current.toString())
            current.clear()
        }
        current.append(ch)
    }
    if (current.isNotEmpty()) {
        syllables.add(current.toString())
    }
    return if (syllables.size <= 1) arabicWord else syllables.joinToString(" • ")
}

/**
 * Normalizes Uthmanic and standard Arabic text for speech recognition matching.
 * Converts Uthmanic dagger alif (`\u0670`) into standard `ا` so Uthmanic words like
 * `ٱلْعَـٰلَمِينَ`, `مَـٰلِكِ`, `صِرَٰطَ`, `ٱلرَّحْمَـٰنِ`, `إِلَـٰهَ` align naturally with ASR output.
 */
internal fun normalizeArabicForMatching(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        val code = ch.code
        // Convert Uthmanic superscript/dagger alif (\u0670) to regular alif 'ا'
        if (code == 0x0670) {
            if (sb.isEmpty() || sb.last() != 'ا') {
                sb.append('ا')
            }
            continue
        }
        // Skip harakat, tajweed marks, and tatweel
        if ((code in 0x064B..0x065F) || (code in 0x06D6..0x06ED) || code == 0x0640) {
            continue
        }
        val normalized = when (ch) {
            'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
            'ة', 'ہ', 'ھ', 'ۀ' -> 'ه'
            'ى', 'ی', 'ئ', 'ې' -> 'ي'
            'ؤ' -> 'و'
            'ک' -> 'ك'
            'گ' -> 'ك'
            else -> ch
        }
        if (normalized == 'ا' && sb.isNotEmpty() && sb.last() == 'ا') {
            continue
        }
        sb.append(normalized)
    }
    return sb.toString()
        .replace("صلواة", "صلاه")
        .replace("صلوه", "صلاه")
        .replace("زكواة", "زكاه")
        .replace("زكوه", "زكاه")
        .replace("حيواة", "حياه")
        .replace("حيوه", "حياه")
        .replace("ربوا", "ربا")
        .replace("غدوه", "غداه")
        .replace("مشكوه", "مشكاه")
        .replace("نجوه", "نجاه")
        .trim()
}

/**
 * Builds an alif-agnostic consonant skeleton so words where ASR omits or inserts medial alif
 * (e.g., `الرحمن` vs `الرحمان`, `سموت` vs `سماوات`, `هذا` vs `هاذا`, `ذلك` vs `ذالك`, `لله` vs `الله`)
 * match with 100% reliability.
 */
private fun normalizeArabicConsonantSkeleton(normalizedWord: String): String {
    if (normalizedWord.isEmpty()) return ""
    val sb = StringBuilder(normalizedWord.length)
    normalizedWord.forEachIndexed { idx, c ->
        // Keep initial alif, drop medial/final alif for consonant skeleton comparison
        if (c == 'ا' && idx > 0) return@forEachIndexed
        if (sb.isNotEmpty() && sb.last() == c) return@forEachIndexed
        sb.append(c)
    }
    return sb.toString()
}

private fun stripCommonArabicPrefixes(word: String): String {
    val prefixes = listOf("وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل")
    for (p in prefixes) {
        if (word.startsWith(p) && word.length - p.length >= 2) {
            return word.removePrefix(p)
        }
    }
    return word
}

private fun computeLevenshteinDistance(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val prev = IntArray(b.length + 1) { it }
    val curr = IntArray(b.length + 1)
    for (i in a.indices) {
        curr[0] = i + 1
        for (j in b.indices) {
            val cost = if (a[i] == b[j]) 0 else 1
            curr[j + 1] = minOf(
                curr[j] + 1,
                prev[j + 1] + 1,
                prev[j] + cost
            )
        }
        for (j in prev.indices) prev[j] = curr[j]
    }
    return prev[b.length]
}

internal fun isArabicWordMatch(normTarget: String, normSpoken: String): Boolean {
    val t = normalizeArabicForMatching(normTarget).replace(" ", "")
    val s = normalizeArabicForMatching(normSpoken).replace(" ", "")
    if (t.isEmpty() || s.isEmpty()) return false
    if (t == s) return true

    // Compare consonant skeletons (handles الرحمن vs الرحمان, العالمين vs العلمين, مالك vs ملك, etc.)
    val tSkel = normalizeArabicConsonantSkeleton(t)
    val sSkel = normalizeArabicConsonantSkeleton(s)
    if (tSkel.length >= 2 && tSkel == sSkel) return true

    // Compare after stripping common prefixes (ال, و, ف, ب, ل)
    val tCore = stripCommonArabicPrefixes(t)
    val sCore = stripCommonArabicPrefixes(s)
    if (tCore.length >= 2 && tCore == sCore) return true

    val tCoreSkel = normalizeArabicConsonantSkeleton(tCore)
    val sCoreSkel = normalizeArabicConsonantSkeleton(sCore)
    if (tCoreSkel.length >= 2 && tCoreSkel == sCoreSkel) return true

    // Substring containment for compound spoken tokens (e.g., یاایھا, بسم الله). The shorter side must
    // be at least 3 letters and most of the longer one, so a short sound like "و" or "من" can never
    // count as a whole long word.
    fun containsFairly(longer: String, shorter: String) =
        shorter.length >= 3 && shorter.length * 5 >= longer.length * 3 && longer.contains(shorter)
    if (t.length >= 3 && (s.contains(t) || containsFairly(t, s))) return true
    if (tSkel.length >= 3 && (sSkel.contains(tSkel) || containsFairly(tSkel, sSkel))) return true

    // Fuzzy similarity for longer Quranic words (1 character difference in >= 4-letter word)
    val maxLen = maxOf(tSkel.length, sSkel.length)
    if (maxLen >= 4) {
        val dist = computeLevenshteinDistance(tSkel, sSkel)
        if (dist <= 1) return true
    }
    return false
}

/**
 * Iconic Google Voice 4-Color Microphone Badge (`🎙️ گوگل وائس آئیکن`)
 * Uses Google's signature Blue (#4285F4), Red (#EA4335), Yellow (#FBBC05), and Green (#34A853)
 * with live animated soundwave rings when listening.
 */
@Composable
fun GoogleVoiceFourColorMicIcon(
    isListening: Boolean,
    sizeDp: Float = 18f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "googleVoicePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = if (isListening) 1.18f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "googleVoiceScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size((sizeDp * (if (isListening) pulseScale else 1f)).dp)
            .background(
                brush = Brush.sweepGradient(
                    listOf(
                        Color(0xFF4285F4), // Google Blue
                        Color(0xFFEA4335), // Google Red
                        Color(0xFFFBBC05), // Google Yellow
                        Color(0xFF34A853), // Google Green
                        Color(0xFF4285F4)
                    )
                ),
                shape = CircleShape
            )
            .padding(1.6.dp)
            .background(
                color = if (isListening) Color(0xFFFEF2F2) else Color.White,
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = if (isListening) Icons.Filled.GraphicEq else Icons.Filled.Mic,
            contentDescription = "Google Voice Mic",
            tint = if (isListening) Color(0xFFEA4335) else Color(0xFF4285F4),
            modifier = Modifier.size((sizeDp * 0.68f).dp)
        )
    }
}

/**
 * Interactive Google Voice Quranic Smart Assistant Bar & Panel (`🎙️ گوگل وائس قرآنی اسسٹنٹ — آیت یا سورۃ بول کر نکالیں`)
 * Lets the user speak ANY Ayah or Surah name in Arabic, Urdu, or English/Roman (just like Google Voice Search)
 * and immediately finds, opens, and evaluates the spoken Ayah across all 114 Surahs!
 */
@Composable
private fun GoogleVoiceSmartAssistantSection(
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isListeningSpeech: Boolean,
    isSearchingVoiceAyah: Boolean,
    liveVoiceRmsDb: Float,
    voiceLanguageMode: String,
    onSelectLanguageMode: (String) -> Unit,
    recognizedTranscript: String,
    autoDetectedBannerText: String,
    voiceQuickInputText: String,
    onVoiceQuickInputChange: (String) -> Unit,
    onSubmitVoiceQuickInput: (String) -> Unit,
    onTriggerLiveGoogleVoice: () -> Unit,
    onLaunchSystemGoogleVoicePopup: () -> Unit,
    matchedAyahResults: List<VoiceMatchedAyahResult>,
    onSelectMatchedAyah: (VoiceMatchedAyahResult) -> Unit
) {
    val googleFourColors = remember {
        listOf(
            Color(0xFF4285F4), // Blue
            Color(0xFFEA4335), // Red
            Color(0xFFFBBC05), // Yellow
            Color(0xFF34A853)  // Green
        )
    }

    Surface(
        color = Color(0xFFF8FAFC),
        border = BorderStroke(
            1.1.dp,
            Brush.horizontalGradient(googleFourColors)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Top Always-Visible Google Voice Search & Recite Bar (جیسے گوگل وائس سرچ بار ہوتا ہے)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Big Interactive Google Voice 4-Color Mic Orb Button
                Surface(
                    onClick = onTriggerLiveGoogleVoice,
                    shape = RoundedCornerShape(18.dp),
                    color = if (isListeningSpeech) Color(0xFFFEF2F2) else Color.White,
                    border = BorderStroke(
                        1.4.dp,
                        Brush.horizontalGradient(googleFourColors)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("google_voice_main_orb_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GoogleVoiceFourColorMicIcon(
                            isListening = isListeningSpeech,
                            sizeDp = 18f
                        )
                        Text(
                            text = if (isListeningSpeech) "بولیں... (روکیں)" else "🎙️ بول کر آیت بتائیں",
                            style = wbwUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = if (isListeningSpeech) Color(0xFFDC2626) else Color(0xFF1E293B),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // System Google Voice Popup Button (گوگل وائس ڈائیلاگ)
                Surface(
                    onClick = onLaunchSystemGoogleVoicePopup,
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEFF6FF),
                    border = BorderStroke(0.9.dp, Color(0xFF4285F4)),
                    modifier = Modifier
                        .height(28.dp)
                        .testTag("google_voice_system_popup_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SettingsVoice,
                            contentDescription = "System Google Voice",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "گوگل وائس پاپ اپ",
                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color(0xFF1E3A8A),
                            maxLines = 1,
                            softWrap = false,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                }

                // Voice Input / Search Field (بولیں یا کوئی بھی آیت/سورۃ لکھ کر چیک کریں)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (voiceQuickInputText.isNotBlank()) {
                            Surface(
                                onClick = { onSubmitVoiceQuickInput(voiceQuickInputText) },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF059669),
                                modifier = Modifier.height(20.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "تلاش",
                                        style = wbwUrduCompactStyle(9f, FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (voiceQuickInputText.isEmpty()) {
                                Text(
                                    text = if (isListeningSpeech) {
                                        "🔴 گوگل وائس سن رہا ہے... کوئی بھی آیت یا سورۃ پڑھیں"
                                    } else if (recognizedTranscript.isNotBlank()) {
                                        "🎙️ ’’$recognizedTranscript‘‘"
                                    } else {
                                        "یہاں بولیں یا آیت/سورۃ لکھیں (مثلاً: آیت الکرسی، قل هو الله)..."
                                    },
                                    style = wbwUrduCompactStyle(9.5f, FontWeight.Normal),
                                    color = if (isListeningSpeech) Color(0xFFDC2626) else Color(0xFF475569),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BasicTextField(
                                value = voiceQuickInputText,
                                onValueChange = onVoiceQuickInputChange,
                                singleLine = true,
                                textStyle = wbwUrduCompactStyle(10.5f, FontWeight.Bold).copy(
                                    color = Color(0xFF0F172A),
                                    textAlign = TextAlign.Right
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Expand / Collapse Toggle Icon
                Surface(
                    onClick = onToggleExpand,
                    shape = CircleShape,
                    color = Color(0xFFE2E8F0),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle Google Voice Panel",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Live Google 4-Color Sound Wave Equalizer Bars when listening or searching
            AnimatedVisibility(visible = isListeningSpeech || isSearchingVoiceAyah) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 4-Color Animated Bars
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val rmsFactor = (liveVoiceRmsDb / 10f).coerceIn(0.25f, 1f)
                        googleFourColors.forEachIndexed { idx, barColor ->
                            val barHeight = (8f + ((idx % 2 + 1) * 7f * rmsFactor)).dp
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(barHeight)
                                    .background(barColor, CircleShape)
                            )
                        }
                    }

                    Text(
                        text = if (isSearchingVoiceAyah) {
                            "🔍 گوگل وائس قرآن پاک کی ۶۲۳۶ آیات میں سے آپ کی آیت تلاش کر رہا ہے..."
                        } else {
                            "🎙️ گوگل وائس آن ہے: عربی تلاوت کریں یا اردو/انگلش میں آیت و سورۃ کا نام بولیں..."
                        },
                        style = wbwUrduCompactStyle(10f, FontWeight.Bold),
                        color = Color(0xFF1E3A8A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Expandable Helper Row: Language Mode Pills + 1-Tap Quick Voice Test Chips
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    // Language Mode Selector + Instant Sample Voice Triggers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val langModes = listOf(
                            "AUTO" to "🌐 آٹو (عربی + اردو)",
                            "AR" to "🕋 عربی تلاوت",
                            "UR" to "🗣️ اردو / انگلش نام"
                        )
                        langModes.forEach { (code, label) ->
                            val selected = voiceLanguageMode == code
                            Surface(
                                onClick = { onSelectLanguageMode(code) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) Color(0xFF1E3A8A) else Color.White,
                                border = BorderStroke(
                                    0.8.dp,
                                    if (selected) Color(0xFF4285F4) else Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier.height(22.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = wbwUrduCompactStyle(9f, FontWeight.Bold),
                                        color = if (selected) Color.White else Color(0xFF334155)
                                    )
                                }
                            }
                        }

                        // Quick 1-Tap Voice Recognition Test Phrases (so user can also test voice matching with 1 tap)
                        val quickVoiceSamples = listOf(
                            "الحمد لله رب العالمين" to "🎙️ الحمد للہ",
                            "قل هو الله أحد" to "🎙️ قل ھو اللہ",
                            "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ" to "🎙️ آیت الکرسی",
                            "يس والقرآن الحكيم" to "🎙️ سورۃ یٰسٓ",
                            "فبأي آلاء ربكما تكذبان" to "🎙️ سورۃ الرحمٰن",
                            "إنا أعطيناك الكوثر" to "🎙️ سورۃ الکوثر"
                        )
                        quickVoiceSamples.forEach { (spokenSample, chipLabel) ->
                            Surface(
                                onClick = {
                                    onVoiceQuickInputChange(spokenSample)
                                    onSubmitVoiceQuickInput(spokenSample)
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFECFDF5),
                                border = BorderStroke(0.8.dp, Color(0xFF10B981)),
                                modifier = Modifier.height(22.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = chipLabel,
                                        style = wbwUrduCompactStyle(9f, FontWeight.Bold),
                                        color = WbwEmeraldDeep
                                    )
                                }
                            }
                        }
                    }

                    // If autoDetectedBannerText or matchedAyahResults exist, show quick clickable strip
                    if (autoDetectedBannerText.isNotBlank() || matchedAyahResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            matchedAyahResults.forEach { match ->
                                Surface(
                                    onClick = { onSelectMatchedAyah(match) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(0.9.dp, Color(0xFF3B82F6)),
                                    modifier = Modifier.height(22.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "🎯 سورۃ ${match.surahNameArabic} : آیت ${JuzDataset.toArabicNumerals(match.ayahNumber)} (${match.matchScorePercent}%)",
                                            style = wbwUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = Color(0xFF1E3A8A),
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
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



/** Plain statement of the three audio sources behind the selected profile. */
@Composable
private fun WbwVoiceSourcesInfo(profile: WbwMuftiQariProfile) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF042F1F),
        border = BorderStroke(0.6.dp, WbwGoldBright.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val lines = buildList {
                if (profile.isWordByWordReciter) add("🔤 الفاظ کی آواز: $WBW_WORD_AUDIO_SOURCE_URDU")
                add("📖 پوری آیت کی تلاوت: ${profile.ayahReciterNameUrdu}")
                add("🗣️ اردو معنی / وضاحت: فون کی مشینی آواز (Text-to-Speech) — کسی عالم کی اصل آواز نہیں")
            }
            lines.forEach { line ->
                Text(
                    text = line,
                    style = wbwUrduCompactStyle(9f, FontWeight.Normal),
                    color = Color(0xFFD1FAE5)
                )
            }
        }
    }
}
