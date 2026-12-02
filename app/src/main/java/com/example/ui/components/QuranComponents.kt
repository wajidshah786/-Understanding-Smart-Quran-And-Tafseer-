package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlaybackState
import com.example.data.dataset.TafsirDataset
import com.example.data.model.Ayah
import com.example.data.model.RevelationType
import com.example.data.model.ScholarType
import com.example.data.model.Surah
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val InlineSurahPrefixRegex = Regex("""^سور[ۃة]\s*(?:نمبر)?\s*\d+\s*[،,:-]?\s*آیت\s*(?:نمبر)?\s*\d+\s*[:۔-]?\s*""")

private val SurahCardBorderBrush = Brush.horizontalGradient(
    listOf(
        Color(0xFFD4AF37).copy(alpha = 0.55f),
        Emerald700.copy(alpha = 0.35f),
        Color(0xFFD4AF37).copy(alpha = 0.55f)
    )
)
private val SurahCardBorderStroke = androidx.compose.foundation.BorderStroke(1.1.dp, SurahCardBorderBrush)
private val SurahBadgeBgBrush = Brush.linearGradient(
    listOf(
        Color(0xFF052417),
        Color(0xFF0E4429)
    )
)
private val SurahWarmIvory = Color(0xFFFFFDF8)
private val MakkiBadgeBg = Color(0xFFE2EFE5)
private val MadaniBadgeBg = Color(0xFFE0F2FE)
private val MadaniBadgeColor = Color(0xFF0369A1)

@Composable
fun SurahCard(
    surah: Surah,
    isBookmarked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlayingSurah: Boolean = false,
    onPlaySurahAudio: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("surah_card_${surah.number}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isPlayingSurah) Color(0xFFEDF7F0) else SurahWarmIvory,
        border = if (isPlayingSurah) {
            androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFD4AF37))
        } else {
            SurahCardBorderStroke
        },
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Surah Number Badge with Royal Emerald & Gold Double-Ring Medallion
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurahBadgeBgBrush)
                    .border(
                        width = if (isPlayingSurah) 1.5.dp else 1.1.dp,
                        color = if (isPlayingSurah) Gold300 else Color(0xFFD4AF37).copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${surah.number}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = Color(0xFFFFE082),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "سورۃ",
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 9.5.sp,
                            lineHeight = 10.sp,
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = Color(0xFFA7F3D0),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right Full-Width Content Column:
            // Tier 1: Surah English Name + Full Translation on Left | Arabic Calligraphy + Play Button on Right
            // Tier 2: Full-Width Unobstructed Row for Makki/Madani, Ayahs, and Para Badges (Zero Cutoff!)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Tier 1: Title & Meaning + Arabic Calligraphy + Play Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = surah.nameEnglish,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xFF052417),
                                maxLines = 1,
                                softWrap = false
                            )
                            if (isBookmarked) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "Bookmarked",
                                    tint = Color(0xFFD4AF37),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (isPlayingSurah) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = Color(0xFF052417),
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, Color(0xFFD4AF37))
                                ) {
                                    Text(
                                        text = "🔊 جاری",
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        style = androidx.compose.ui.text.TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFFFFE082),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Full English Translation on its own dedicated line so it never truncates
                        Text(
                            text = surah.translationEnglish,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFF4B6356),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Right Side: Authentic Quran Surah Calligraphy Pill + Play Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val calligraphicTitle = remember(surah.number) { getSurahCalligraphyGlyph(surah.number) }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFD4AF37).copy(alpha = 0.10f))
                                .border(
                                    width = 0.8.dp,
                                    color = Color(0xFFD4AF37).copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 2.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (calligraphicTitle.isNotBlank()) {
                                Text(
                                    text = calligraphicTitle,
                                    fontFamily = SurahNamesFontFamily,
                                    fontSize = 22.sp,
                                    color = Color(0xFF052417),
                                    textAlign = TextAlign.Right,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else {
                                Text(
                                    text = surah.nameArabic,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 17.sp,
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFF052417),
                                    textAlign = TextAlign.Right,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (onPlaySurahAudio != null) {
                            Surface(
                                onClick = onPlaySurahAudio,
                                shape = CircleShape,
                                color = if (isPlayingSurah) Color(0xFF052417) else Color(0xFFD4AF37).copy(alpha = 0.18f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isPlayingSurah) 1.2.dp else 1.dp,
                                    color = if (isPlayingSurah) Color(0xFFFFE082) else Color(0xFFD4AF37).copy(alpha = 0.85f)
                                ),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlayingSurah) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingSurah) "Pause Surah Audio" else "Play Full Surah Audio",
                                        tint = if (isPlayingSurah) Color(0xFFFFE082) else Color(0xFF052417),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Tier 2: Full-Width Non-Truncating Makki/Madani + Ayahs + Para Pills Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isMeccan = surah.revelationType == RevelationType.MECCAN
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isMeccan) MakkiBadgeBg else MadaniBadgeBg)
                            .border(
                                width = 0.6.dp,
                                color = if (isMeccan) Color(0xFF1B5E20).copy(alpha = 0.3f) else MadaniBadgeColor.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isMeccan) "Makki • مکی" else "Madani • مدنی",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = if (isMeccan) Color(0xFF1B5E20) else MadaniBadgeColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFD4AF37).copy(alpha = 0.16f))
                            .border(
                                width = 0.6.dp,
                                color = Color(0xFFD4AF37).copy(alpha = 0.45f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${surah.numberOfAyahs} Ayahs • آیات",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFF78530D),
                            maxLines = 1,
                            softWrap = false,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF052417).copy(alpha = 0.08f))
                            .border(
                                width = 0.6.dp,
                                color = Color(0xFF052417).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Para ${surah.juzStart} • پارہ ${surah.juzStart}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFF0A3D28),
                            maxLines = 1,
                            softWrap = false,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyahItemCard(
    ayah: Ayah,
    surahName: String,
    isBookmarked: Boolean,
    isPlayingAudio: Boolean,
    showTransliteration: Boolean,
    showKeyLessons: Boolean,
    arabicFontSize: Float,
    translationFontSize: Float,
    onPlayAudio: () -> Unit,
    onOpenTafsir: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddNote: () -> Unit,
    modifier: Modifier = Modifier,
    showArabic: Boolean = true,
    showTranslation: Boolean = true,
    showWordByWord: Boolean = false,
    wordByWordLanguage: String = "Urdu",
    mushafType: String = "Mushaf Unicode Text",
    translationLanguageMode: String = "Both",
    urduTranslator: String = "Dinpuri",
    onAskAiAboutAyah: (() -> Unit)? = null,
    showTajweed: Boolean = false,
    hifzMode: Boolean = false
) {
    val context = LocalContext.current
    val liveSettings by com.example.data.preferences.AppSettingsManager.getSharedFlow(context).collectAsState()

    val effectiveMushafType = liveSettings.mushafType.ifBlank { mushafType }
    val effectiveArabicFontSize = liveSettings.arabicFontSize.toFloat().takeIf { it > 0f } ?: arabicFontSize
    val effectiveShowTajweed = liveSettings.tajweedColors
    val effectiveHifzMode = liveSettings.hifzMode
    val effectiveShowWordByWord = liveSettings.wordByWord
    val effectiveShowTranslation = liveSettings.showTranslation
    val irabSpacingMode = liveSettings.irabSpacingMode
    val isBoldArabic = liveSettings.arabicBoldMode

    var isHifzRevealed by remember { mutableStateOf(!effectiveHifzMode) }
    var showInlineTafsir by remember { mutableStateOf(false) }
    var inlineScholar by remember { mutableStateOf(ScholarType.ZIA_UL_QURAN) }

    val mushafPreset = remember(effectiveMushafType) { resolveMushafStylePreset(effectiveMushafType) }
    val paperStyle = remember(liveSettings.mushafPaperId, mushafPreset.paperBgHex) {
        resolveMushafPaperStyle(liveSettings.mushafPaperId, mushafPreset.paperBgHex)
    }
    val presetAccentColor = remember(mushafPreset.accentColorHex) { Color(mushafPreset.accentColorHex) }
    val presetBorderGold = remember(mushafPreset.borderGoldHex, paperStyle.borderHex) {
        Color(paperStyle.borderHex)
    }

    LaunchedEffect(effectiveHifzMode) {
        isHifzRevealed = !effectiveHifzMode
    }

    val isUrduKanzulSelected = urduTranslator.contains("Kanzul", ignoreCase = true) ||
        urduTranslator.contains("کنز", ignoreCase = true)

    val resolvedUrdu = remember(ayah.surahNumber, ayah.ayahNumber, ayah.translationUrdu, isUrduKanzulSelected) {
        val targetTranslator = if (isUrduKanzulSelected) "Kanzul Iman" else "Dinpuri"
        com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
            surahNumber = ayah.surahNumber,
            ayahNumber = ayah.ayahNumber,
            translator = targetTranslator,
            fallback = ayah.translationUrdu
        ).trim()
    }

    val cardBorderStroke = remember(isPlayingAudio, presetAccentColor, presetBorderGold) {
        if (isPlayingAudio) {
            androidx.compose.foundation.BorderStroke(1.6.dp, Gold500)
        } else {
            androidx.compose.foundation.BorderStroke(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        presetAccentColor.copy(alpha = 0.32f),
                        presetBorderGold.copy(alpha = 0.45f),
                        presetAccentColor.copy(alpha = 0.25f)
                    )
                )
            )
        }
    }

    val arabicBoxBorderStroke = remember(presetAccentColor, presetBorderGold) {
        androidx.compose.foundation.BorderStroke(
            1.1.dp,
            Brush.horizontalGradient(
                listOf(
                    presetBorderGold.copy(alpha = 0.78f),
                    presetAccentColor.copy(alpha = 0.42f),
                    presetBorderGold.copy(alpha = 0.65f)
                )
            )
        )
    }

    val inlineTafsirText by produceState(
        initialValue = "",
        showInlineTafsir,
        ayah.surahNumber,
        ayah.ayahNumber,
        inlineScholar,
        resolvedUrdu
    ) {
        if (!showInlineTafsir) {
            value = ""
        } else {
            value = withContext(Dispatchers.Default) {
                val raw = TafsirDataset.getCuratedUrduTafsir(ayah.surahNumber, ayah.ayahNumber, inlineScholar)
                    ?: TafsirDataset.buildOfflineMainScholarTafsir(
                        surahNumber = ayah.surahNumber,
                        ayahNumber = ayah.ayahNumber,
                        scholar = inlineScholar,
                        language = "Urdu",
                        arabicText = ayah.textArabic,
                        translationUrdu = resolvedUrdu,
                        translationEn = ayah.translation
                    )
                TafsirDataset.cleanUpTafsirText(raw)
                    .replace(InlineSurahPrefixRegex, "")
                    .trim()
            }
        }
    }

    fun buildShareCopyText(): String = buildString {
        append("﴿ ${ayah.textArabic} ۝${ayah.ayahNumber} ﴾")
        if (resolvedUrdu.isNotBlank()) {
            append("\n\nترجمہ: $resolvedUrdu")
        }
        if (ayah.translation.isNotBlank()) {
            append("\n\nEnglish: ${ayah.translation}")
        }
        append("\n— ($surahName ${ayah.surahNumber}:${ayah.ayahNumber})")
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlayingAudio)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            else
                MaterialTheme.colorScheme.surface
        ),
        border = cardBorderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPlayingAudio) 4.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Feature #7: a new Ruku / Hizb starts at this ayah
            val divisionMarker = remember(ayah.surahNumber, ayah.ayahNumber) {
                com.example.data.local.QuranDivisions.markerFor(ayah.surahNumber, ayah.ayahNumber)
            }
            if (divisionMarker != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFD4AF37).copy(alpha = 0.16f),
                    border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFFD4AF37)),
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(bottom = 4.dp)
                        .testTag("division_marker_${ayah.ayahNumber}")
                ) {
                    Text(
                        text = "۞ " + com.example.data.local.QuranDivisions.labelUrdu(divisionMarker),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }

            // Header: Ornate Ayah Badge + Quick WBW Studio Pill + Clean Non-Overlapping Action Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Ayah marker pill
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = presetAccentColor,
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, presetBorderGold.copy(alpha = 0.85f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "۞",
                                fontSize = 10.sp,
                                color = Gold400
                            )
                            Text(
                                text = "$surahName ${ayah.surahNumber}:${ayah.ayahNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFF8DC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (ayah.juz > 0) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = presetBorderGold.copy(alpha = 0.14f),
                            border = androidx.compose.foundation.BorderStroke(0.7.dp, presetBorderGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "پارہ ${ayah.juz}",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = presetAccentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Strictly Non-Overlapping Custom Surface Action Pills
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 1. Play / Pause Audio
                    Surface(
                        onClick = onPlayAudio,
                        shape = CircleShape,
                        color = if (isPlayingAudio) Gold500 else presetAccentColor.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.9.dp,
                            if (isPlayingAudio) Gold700 else presetAccentColor.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("play_audio_${ayah.ayahNumber}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Recite Ayah",
                                tint = if (isPlayingAudio) Color(0xFF072B19) else presetAccentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // 2. Open Full Tafsir Sheet
                    Surface(
                        onClick = onOpenTafsir,
                        shape = CircleShape,
                        color = Gold500.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, Gold500.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("open_tafsir_${ayah.ayahNumber}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.MenuBook,
                                contentDescription = "Read Tafsir",
                                tint = Gold700,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // 3. Bookmark Toggle
                    Surface(
                        onClick = onToggleBookmark,
                        shape = CircleShape,
                        color = if (isBookmarked) Gold500.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.9.dp,
                            if (isBookmarked) Gold500 else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("bookmark_${ayah.ayahNumber}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) Gold700 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // 4. Add Note
                    Surface(
                        onClick = onAddNote,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("note_${ayah.ayahNumber}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = "Add Reflection Note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // 5. Copy Ayah
                    Surface(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Quran Ayah", buildShareCopyText()))
                            Toast.makeText(context, "آیت مع ترجمہ کاپی ہو گئی", Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy Ayah",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 6. Share Ayah — as a picture (feature #4), with the text as caption
                    Surface(
                        onClick = {
                            com.example.share.AyahImageShare.share(
                                context,
                                com.example.share.AyahImageShare.Content(
                                    arabic = ayah.textArabic,
                                    ayahNumber = ayah.ayahNumber,
                                    translation = resolvedUrdu.ifBlank { ayah.translation },
                                    translationLabel = if (resolvedUrdu.isNotBlank()) "ترجمہ" else "Translation",
                                    reference = "$surahName • ${ayah.surahNumber}:${ayah.ayahNumber}"
                                ),
                                fallbackText = buildShareCopyText()
                            )
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share Ayah",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Arabic Quranic Verse Text (RTL display with selected Mushaf Script & Medallion)
            if (showArabic) {
                if (effectiveHifzMode && !isHifzRevealed) {
                    Surface(
                        onClick = { isHifzRevealed = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "Reveal Ayah",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "حفظ موڈ: آیت دیکھنے کے لیے یہاں ٹیپ کریں",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.sp,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    val irabLineHeightBoost = remember(irabSpacingMode) {
                        resolveIrabLineHeightBoost(irabSpacingMode)
                    }
                    val irabWordSpace = remember(irabSpacingMode) {
                        when (irabSpacingMode) {
                            "extra_clear" -> "   "
                            "spacious" -> "  "
                            else -> " "
                        }
                    }

                    val defaultTextColor = Color(paperStyle.textHex)
                    val verseWithMedallion = remember(ayah.textArabic, ayah.ayahNumber, irabWordSpace, mushafPreset.id) {
                        val trimmed = com.example.ui.theme.formatArabicTextForFont(ayah.textArabic.trim(), mushafPreset.fontFamily)
                        val marker = com.example.ui.theme.formatArabicVerseNumberForFont(ayah.ayahNumber, mushafPreset.fontFamily)
                        val base = if (trimmed.endsWith("﴾")) trimmed else "$trimmed $marker"
                        if (irabWordSpace == " ") base else base.replace(Regex("\\s+"), irabWordSpace)
                    }
                    val annotatedArabic = remember(verseWithMedallion, effectiveShowTajweed, defaultTextColor) {
                        com.example.util.TajweedHighlighter.highlight(
                            text = verseWithMedallion,
                            enabled = effectiveShowTajweed,
                            defaultTextColor = defaultTextColor
                        )
                    }
                    val effectiveFontSize = effectiveArabicFontSize * mushafPreset.fontSizeScale
                    var arabicLayoutResult by remember(mushafPreset.id, effectiveFontSize, annotatedArabic, irabSpacingMode, isBoldArabic) {
                        mutableStateOf<TextLayoutResult?>(null)
                    }
                    val ruledLineColor = if (paperStyle.isDark) {
                        Color(paperStyle.borderHex).copy(alpha = 0.28f)
                    } else {
                        presetAccentColor.copy(alpha = 0.22f)
                    }
                    val paperBgColor = Color(paperStyle.bgHex)
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = paperBgColor,
                            border = arabicBoxBorderStroke,
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start
                            ) {
                                // Royal Illuminated Right-Side Accent Pillar (Start in RTL = Right edge!)
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(presetBorderGold, presetAccentColor, presetBorderGold)
                                            )
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = annotatedArabic,
                                    onTextLayout = { arabicLayoutResult = it },
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontSize = effectiveFontSize.sp,
                                        // ×0.88: the presets give ~2× the font size per line, which left big empty
                                        // gaps in the reader; ~1.75× still keeps harakat clear of the next line
                                        lineHeight = (effectiveFontSize * mushafPreset.lineHeightMultiplier * irabLineHeightBoost * 0.88f).sp,
                                        fontFamily = mushafPreset.fontFamily,
                                        fontWeight = if (isBoldArabic) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Right,
                                        textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.None
                                        )
                                    ),
                                    color = defaultTextColor,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier
                                        .weight(1f)
                                        .drawBehind {
                                            val layout = arabicLayoutResult ?: return@drawBehind
                                            if (layout.lineCount > 1) {
                                                for (i in 0 until layout.lineCount - 1) {
                                                    val y = layout.getLineBottom(i)
                                                    drawLine(
                                                        color = ruledLineColor,
                                                        start = Offset(0f, y),
                                                        end = Offset(size.width, y),
                                                        strokeWidth = 1.dp.toPx()
                                                    )
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            // Word by Word Advanced Breakdown (Separated Header + Full-Width Unclipped RTL Word Cards)
            if (effectiveShowWordByWord) {
                Spacer(modifier = Modifier.height(5.dp))
                WordByWordDisplay(
                    arabicText = ayah.textArabic,
                    translationText = ayah.translation,
                    language = wordByWordLanguage,
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    urduTranslationText = resolvedUrdu
                )
            }

            // Transliteration (Single horizontal line)
            if (showTransliteration && ayah.transliteration.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ayah.transliteration,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (translationFontSize - 1).sp,
                            lineHeight = (translationFontSize + 2).sp,
                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Single Active Translation Reader (with 1-Tap Listen to Translation TTS button)
            if (showTranslation) {
                val translationCoroutineScope = rememberCoroutineScope()
                var isSpeakingTranslation by remember(ayah.surahNumber, ayah.ayahNumber) { mutableStateOf(false) }
                val urduFontSizeSp = translationFontSize.coerceAtLeast(15.5f)
                val isEnglishOnly = translationLanguageMode.equals("English", ignoreCase = true)
                val activeUrduOrBrahuiText = resolvedUrdu
                val activeHeaderLabel = if (isUrduKanzulSelected) {
                    "اردو ترجمہ • کنزالایمان (امام احمد رضا خانؒ)"
                } else {
                    "براہوئی ترجمہ • مولانا محمد عمر دین پوریؒ"
                }
                val activeBadgeColor = if (isUrduKanzulSelected) Color(0xFF8B6914) else Color(0xFF0A4D2E)
                val activeCardTint = if (isUrduKanzulSelected) {
                    Color(0xFF8B6914).copy(alpha = 0.08f)
                } else {
                    Color(0xFF1B5E20).copy(alpha = 0.08f)
                }
                val activeBorderColor = if (isUrduKanzulSelected) {
                    Color(0xFFD4AF37).copy(alpha = 0.55f)
                } else {
                    Color(0xFF1B5E20).copy(alpha = 0.32f)
                }

                if (!isEnglishOnly && activeUrduOrBrahuiText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(activeCardTint)
                                .border(
                                    width = 1.dp,
                                    color = activeBorderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = activeBadgeColor,
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = activeHeaderLabel,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            lineHeight = 16.sp,
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }

                                // 1-Tap Listen to Translation Audio Pill
                                Surface(
                                    onClick = {
                                        if (isSpeakingTranslation) {
                                            isSpeakingTranslation = false
                                            SharedInlineWbwTts.stop()
                                        } else {
                                            isSpeakingTranslation = true
                                            translationCoroutineScope.launch {
                                                SharedInlineWbwTts.speakUrduWait(
                                                    context = context,
                                                    text = activeUrduOrBrahuiText,
                                                    speed = 0.94f
                                                )
                                                isSpeakingTranslation = false
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (isSpeakingTranslation) Color(0xFFD97706) else activeBadgeColor.copy(alpha = 0.14f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (isSpeakingTranslation) Gold400 else activeBadgeColor.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeakingTranslation) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                            contentDescription = "Listen Translation",
                                            tint = if (isSpeakingTranslation) Color.White else activeBadgeColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isSpeakingTranslation) "روکیں" else "ترجمہ سنیں",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (isSpeakingTranslation) Color.White else activeBadgeColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = activeUrduOrBrahuiText,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = urduFontSizeSp.sp,
                                    lineHeight = (urduFontSizeSp * 1.68f).sp,
                                    textAlign = TextAlign.Right,
                                    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                textAlign = TextAlign.Right,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else if (isEnglishOnly && ayah.translation.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.20f))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "EN:",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = ayah.translation,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = translationFontSize.coerceAtLeast(13.5f).sp,
                                lineHeight = (translationFontSize.coerceAtLeast(13.5f) * 1.38f).sp,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Expandable Inline Quick Tafsir Preview inside the Ayah Card
            AnimatedVisibility(visible = showInlineTafsir) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                        .border(1.dp, presetBorderGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(com.example.data.local.TafsirJsonStore.availableScholars()) { scholar ->
                                val isSel = scholar == inlineScholar
                                Surface(
                                    onClick = { inlineScholar = scholar },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) presetAccentColor else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (isSel) presetBorderGold else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Text(
                                        text = scholar.urduName,
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = inlineTafsirText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 16.sp,
                            lineHeight = 25.sp,
                            textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onOpenTafsir,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "مکمل تفسیر اسٹوڈیو میں کھولیں ←",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = presetAccentColor
                            )
                        }
                    }
                }
            }

            // Bottom Action Bar: Full Tafsir + Inline Quick Tafsir + Ask AI Scholar
            Spacer(modifier = Modifier.height(5.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Open Full Tafsir Sheet
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, Emerald700.copy(alpha = 0.38f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onOpenTafsir() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "مکمل تفسیر دیکھیں",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // 2. Inline Quick Tafsir Toggle Pill
                Surface(
                    onClick = { showInlineTafsir = !showInlineTafsir },
                    shape = RoundedCornerShape(9.dp),
                    color = if (showInlineTafsir) presetAccentColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = androidx.compose.foundation.BorderStroke(
                        0.9.dp,
                        if (showInlineTafsir) presetBorderGold else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (showInlineTafsir) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = if (showInlineTafsir) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (showInlineTafsir) "خلاصہ بند" else "فوری خلاصہ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = if (showInlineTafsir) Color.White else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 3. Ask AI Scholar
                if (onAskAiAboutAyah != null) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = Gold100.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(0.9.dp, Gold300.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onAskAiAboutAyah() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Gold700,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "سوال پوچھیں",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Gold700,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

private object SharedInlineWbwTts {
    private var tts: android.speech.tts.TextToSpeech? = null
    private var isReady: Boolean = false

    fun ensureInitialized(context: Context): android.speech.tts.TextToSpeech? {
        if (tts == null) {
            val appCtx = context.applicationContext
            var engineRef: android.speech.tts.TextToSpeech? = null
            engineRef = android.speech.tts.TextToSpeech(appCtx) { status ->
                if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                    isReady = true
                    engineRef?.language = java.util.Locale("ur", "PK")
                }
            }
            tts = engineRef
        }
        return tts
    }

    suspend fun speakUrduWait(context: Context, text: String, speed: Float = 0.95f) {
        if (text.isBlank()) return
        val engine = ensureInitialized(context)
        QuranSingleWordAudioPlayer.speakWithTtsSuspend(
            ttsEngine = engine,
            text = text,
            localeTag = "ur-PK",
            rate = speed,
            pitch = 0.96f
        )
    }

    fun stop() {
        QuranSingleWordAudioPlayer.stop()
        runCatching { tts?.stop() }
    }
}

@Composable
fun WordByWordDisplay(
    arabicText: String,
    translationText: String,
    language: String = "Urdu",
    surahNumber: Int = 1,
    ayahNumber: Int = 1,
    urduTranslationText: String = "",
    onLanguageChange: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsManager = remember(context) { com.example.data.preferences.AppSettingsManager(context) }
    val liveSettings by settingsManager.settings.collectAsState()
    val wbwMushafPreset = remember(liveSettings.mushafType) {
        resolveMushafStylePreset(liveSettings.mushafType)
    }
    val wbwPaperStyle = remember(liveSettings.mushafPaperId, wbwMushafPreset.paperBgHex) {
        resolveMushafPaperStyle(liveSettings.mushafPaperId, wbwMushafPreset.paperBgHex)
    }
    val wbwArabicWeight = if (liveSettings.arabicBoldMode) FontWeight.Bold else FontWeight.Normal
    val wbwWordFontSize = (liveSettings.arabicFontSize * 0.82f * wbwMushafPreset.fontSizeScale).coerceIn(18f, 30f)

    LaunchedEffect(Unit) {
        SharedInlineWbwTts.ensureInitialized(context)
    }
    val wordItems by produceState(
        initialValue = com.example.util.QuranWordByWordEngine.peekWordMeanings(surahNumber, ayahNumber) ?: emptyList(),
        arabicText,
        urduTranslationText,
        surahNumber,
        ayahNumber
    ) {
        if (value.isEmpty()) {
            value = withContext(Dispatchers.IO) {
                com.example.util.QuranWordByWordEngine.getWordMeanings(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    arabicText = arabicText,
                    urduTranslation = urduTranslationText,
                    englishTranslation = translationText,
                    language = "Urdu"
                )
            }
        }
    }

    var selectedWordIndex by remember(surahNumber, ayahNumber) { mutableStateOf<Int?>(null) }
    var isPlayingInlineWbw by remember(surahNumber, ayahNumber) { mutableStateOf(false) }
    var includeMuftiUrduInInline by remember { mutableStateOf(false) }
    var showGridInCard by remember(surahNumber, ayahNumber) { mutableStateOf(false) }
    var showWbwAudioStudio by remember(surahNumber, ayahNumber) { mutableStateOf(false) }
    val wbwCoroutineScope = rememberCoroutineScope()
    val wbwRowState = androidx.compose.foundation.lazy.rememberLazyListState()

    LaunchedEffect(isPlayingInlineWbw, surahNumber, ayahNumber, wordItems) {
        if (!isPlayingInlineWbw || wordItems.isEmpty()) return@LaunchedEffect
        for (idx in wordItems.indices) {
            if (!isPlayingInlineWbw) break
            selectedWordIndex = idx
            if (!showGridInCard) {
                runCatching {
                    wbwRowState.animateScrollToItem(idx.coerceAtMost((wordItems.size - 1).coerceAtLeast(0)))
                }
            }
            val w = wordItems[idx]
            val meaning = w.meaningForLanguage(language)
            QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                wordPosition1Based = idx + 1,
                arabicWord = w.arabic,
                playbackSpeed = 0.92f,
                ttsEngine = SharedInlineWbwTts.ensureInitialized(context)
            )
            if (!isPlayingInlineWbw) break
            if (includeMuftiUrduInInline && meaning.isNotBlank()) {
                kotlinx.coroutines.delay(90)
                SharedInlineWbwTts.speakUrduWait(context, meaning, speed = 0.96f)
            }
            kotlinx.coroutines.delay(180)
        }
        isPlayingInlineWbw = false
    }

    if (showWbwAudioStudio) {
        WordByWordAudioStudioDialog(
            initialSurahNumber = surahNumber,
            initialAyahNumber = ayahNumber,
            onDismiss = { showWbwAudioStudio = false }
        )
    }

    val isBrahuiWbw = language.contains("Brahui", ignoreCase = true) ||
        language.contains("Dinpuri", ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF063B25).copy(alpha = 0.05f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    Color(0xFFD4AF37).copy(alpha = 0.55f),
                    Color(0xFF0A4D2E).copy(alpha = 0.35f),
                    Color(0xFFD4AF37).copy(alpha = 0.55f)
                )
            )
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // ROW 1: Dedicated Royal Control Strip (Separated so Word Cards below have 100% full width!)
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // 1. Word Count Badge
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF042F1D),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400.copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = if (isBrahuiWbw) "لفظی (${wordItems.size} الفاظ)" else "لفظی ترجمہ (${wordItems.size} الفاظ)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFFFFE082),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }

                    // 2. Inline Play All WBW Words Button (reads ALL 1..N words from start to finish)
                    Surface(
                        onClick = {
                            if (isPlayingInlineWbw) {
                                isPlayingInlineWbw = false
                                QuranSingleWordAudioPlayer.stop()
                                SharedInlineWbwTts.stop()
                            } else {
                                selectedWordIndex = 0
                                isPlayingInlineWbw = true
                            }
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = if (isPlayingInlineWbw) Color(0xFFD97706) else Color(0xFF065F46),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Gold400)
                    ) {
                        Text(
                            text = if (isPlayingInlineWbw) "⏹ روکیں" else "🔊 مکمل لفظ بہ لفظ سنیں",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }

                    // 3. Toggle Mufti Urdu meaning in inline WBW
                    Surface(
                        onClick = { includeMuftiUrduInInline = !includeMuftiUrduInInline },
                        shape = RoundedCornerShape(7.dp),
                        color = if (includeMuftiUrduInInline) Color(0xFF0A4D31) else Color(0xFF475569),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (includeMuftiUrduInInline) Gold400 else Color.Transparent
                        )
                    ) {
                        Text(
                            text = if (includeMuftiUrduInInline) "✓ اردو معنی" else "صرف عربی",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }

                    // 4. Toggle Strip vs 2-Column Grid View inside the Card
                    Surface(
                        onClick = { showGridInCard = !showGridInCard },
                        shape = RoundedCornerShape(7.dp),
                        color = if (showGridInCard) Color(0xFF78350F) else Color(0xFF0F766E),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Gold400.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = if (showGridInCard) "⊞ 2 کالم گرڈ: آن" else "⊞ 2 کالم گرڈ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }

                    // 5. Open Full WBW Audio & Voice Recognition Studio for this Ayah
                    Surface(
                        onClick = {
                            isPlayingInlineWbw = false
                            QuranSingleWordAudioPlayer.stop()
                            SharedInlineWbwTts.stop()
                            showWbwAudioStudio = true
                        },
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF0284C7),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Color(0xFF7DD3FC))
                    ) {
                        Text(
                            text = "🎤 اسٹوڈیو و مائیک",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }
            }

            // ROW 2: Dedicated Full-Width RTL Word Cards (Horizontal Strip OR 2-Column Grid)
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                if (showGridInCard) {
                    val chunkedWords = remember(wordItems) { wordItems.withIndex().chunked(2) }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chunkedWords.forEach { rowPair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowPair.forEach { (index, item) ->
                                    val isSelected = selectedWordIndex == index
                                    val wordMeaning = remember(item, language) { item.meaningForLanguage(language) }
                                    val defaultWordTextColor = if (isSelected) Gold300 else Color(wbwPaperStyle.textHex)
                                    val wordAnnotated = remember(item.arabic, liveSettings.tajweedColors, defaultWordTextColor) {
                                        com.example.util.TajweedHighlighter.highlight(
                                            text = item.arabic,
                                            enabled = liveSettings.tajweedColors,
                                            defaultTextColor = defaultWordTextColor
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            isPlayingInlineWbw = false
                                            SharedInlineWbwTts.stop()
                                            selectedWordIndex = index
                                            wbwCoroutineScope.launch {
                                                QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                                                    surahNumber = surahNumber,
                                                    ayahNumber = ayahNumber,
                                                    wordPosition1Based = index + 1,
                                                    arabicWord = item.arabic,
                                                    playbackSpeed = 0.92f,
                                                    ttsEngine = SharedInlineWbwTts.ensureInitialized(context)
                                                )
                                                if (includeMuftiUrduInInline && wordMeaning.isNotBlank()) {
                                                    kotlinx.coroutines.delay(90)
                                                    SharedInlineWbwTts.speakUrduWait(context, wordMeaning, speed = 0.95f)
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) Color(0xFF0A3D24) else Color(wbwPaperStyle.bgHex),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 1.3.dp else 0.9.dp,
                                            color = if (isSelected) Gold400 else Color(wbwPaperStyle.borderHex).copy(alpha = 0.65f)
                                        ),
                                        shadowElevation = if (isSelected) 2.dp else 0.5.dp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (isSelected) Gold400 else Color(0xFF065F46).copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "${index + 1}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (isSelected) Color(0xFF042F1D) else Color(wbwPaperStyle.secondaryTextHex),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Filled.VolumeUp,
                                                    contentDescription = "Play Word",
                                                    tint = if (isSelected) Gold300 else Color(wbwPaperStyle.secondaryTextHex).copy(alpha = 0.8f),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = wordAnnotated,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = wbwMushafPreset.fontFamily,
                                                    fontSize = wbwWordFontSize.sp,
                                                    lineHeight = (wbwWordFontSize * 1.38f).sp,
                                                    fontWeight = wbwArabicWeight,
                                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = defaultWordTextColor,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = wordMeaning,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 15.sp,
                                                    lineHeight = 19.sp,
                                                    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isSelected) Color.White else Color(wbwPaperStyle.secondaryTextHex),
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.english.isNotBlank()) {
                                                Text(
                                                    text = item.english,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        lineHeight = 12.sp,
                                                        textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSelected) Gold300 else Color(wbwPaperStyle.secondaryTextHex).copy(alpha = 0.85f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowPair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        state = wbwRowState,
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            count = wordItems.size,
                            key = { index -> "${surahNumber}_${ayahNumber}_w_$index" }
                        ) { index ->
                            val item = wordItems[index]
                            val isSelected = selectedWordIndex == index
                            val wordMeaning = remember(item, language) { item.meaningForLanguage(language) }
                            val defaultWordTextColor = if (isSelected) Gold300 else Color(wbwPaperStyle.textHex)
                            val wordAnnotated = remember(item.arabic, liveSettings.tajweedColors, defaultWordTextColor) {
                                com.example.util.TajweedHighlighter.highlight(
                                    text = item.arabic,
                                    enabled = liveSettings.tajweedColors,
                                    defaultTextColor = defaultWordTextColor
                                )
                            }
                            Surface(
                                onClick = {
                                    isPlayingInlineWbw = false
                                    SharedInlineWbwTts.stop()
                                    selectedWordIndex = index
                                    wbwCoroutineScope.launch {
                                        QuranSingleWordAudioPlayer.playWordAudioOrFallback(
                                            surahNumber = surahNumber,
                                            ayahNumber = ayahNumber,
                                            wordPosition1Based = index + 1,
                                            arabicWord = item.arabic,
                                            playbackSpeed = 0.92f,
                                            ttsEngine = SharedInlineWbwTts.ensureInitialized(context)
                                        )
                                        if (includeMuftiUrduInInline && wordMeaning.isNotBlank()) {
                                            kotlinx.coroutines.delay(90)
                                            SharedInlineWbwTts.speakUrduWait(context, wordMeaning, speed = 0.95f)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected)
                                    Color(0xFF0A3D24)
                                else
                                    Color(wbwPaperStyle.bgHex),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.3.dp else 0.9.dp,
                                    color = if (isSelected) Gold400 else Color(wbwPaperStyle.borderHex).copy(alpha = 0.65f)
                                ),
                                shadowElevation = if (isSelected) 2.dp else 0.5.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 78.dp)
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) Gold400 else Color(0xFF065F46).copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isSelected) Color(0xFF042F1D) else Color(wbwPaperStyle.secondaryTextHex),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                                            )
                                        }
                                        Text(
                                            text = wordAnnotated,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = wbwMushafPreset.fontFamily,
                                                fontSize = wbwWordFontSize.sp,
                                                lineHeight = (wbwWordFontSize * 1.36f).sp,
                                                fontWeight = wbwArabicWeight,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = defaultWordTextColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = wordMeaning,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = if (isSelected) Color.White else Color(wbwPaperStyle.secondaryTextHex),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (item.english.isNotBlank()) {
                                        Text(
                                            text = item.english,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (isSelected) Gold300 else Color(wbwPaperStyle.secondaryTextHex).copy(alpha = 0.85f),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected Word Inspector Strip with Mufti Easy Explanation (compact when tapped or playing)
            val inspectedWord = selectedWordIndex?.let { wordItems.getOrNull(it) }
            if (inspectedWord != null && selectedWordIndex != null) {
                val inspectedMeaning = inspectedWord.meaningForLanguage(language)
                val muftiNote = remember(inspectedWord, selectedWordIndex, wordItems.size) {
                    inspectedWord.muftiEasyExplanationUrdu((selectedWordIndex ?: 0) + 1, wordItems.size)
                }
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFF0A3D24),
                    border = androidx.compose.foundation.BorderStroke(0.9.dp, Gold400.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val copyStr = buildString {
                                            append("${inspectedWord.arabic} — $inspectedMeaning\n$muftiNote")
                                        }
                                        clipboard.setPrimaryClip(
                                            ClipData.newPlainText("Quran Word", copyStr)
                                        )
                                        Toast.makeText(context, "لفظ اور تشریح کاپی ہو گئی", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "کاپی",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        color = Gold300,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }

                                Surface(
                                    onClick = {
                                        wbwCoroutineScope.launch {
                                            SharedInlineWbwTts.speakUrduWait(
                                                context = context,
                                                text = "${inspectedWord.arabic} کا مطلب ہے $inspectedMeaning۔ $muftiNote",
                                                speed = 0.94f
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = Gold400
                                ) {
                                    Text(
                                        text = "🔊 تشریح سنیں",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF052E16),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                Text(
                                    text = "لفظ ${(selectedWordIndex ?: 0) + 1}/${wordItems.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        color = Gold300
                                    )
                                )
                                Text(
                                    text = "$inspectedMeaning — ${inspectedWord.arabic}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Text(
                            text = "فہمِ لفظ: $muftiNote",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Right,
                                textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFFECFDF5),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TafsirBottomSheet(
    ayah: Ayah,
    surah: Surah?,
    selectedScholar: ScholarType,
    onSelectScholar: (ScholarType) -> Unit,
    liveTafsirText: String? = null,
    isTafsirLoading: Boolean = false,
    currentLanguage: String = "Urdu",
    systemMode: com.example.data.model.TafsirSystemMode = com.example.data.model.TafsirSystemMode.ONLINE_FULL,
    onSystemModeChanged: ((com.example.data.model.TafsirSystemMode) -> Unit)? = null,
    onLanguageChanged: ((String) -> Unit)? = null,
    onRefreshTafsir: (() -> Unit)? = null,
    onNavigateSurah: ((Int) -> Unit)? = null,
    onNavigateAyah: ((Int) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onAskAi: ((String) -> Unit)? = null,
    onAddNote: (() -> Unit)? = null,
    /** Opens the scanned printed pages of a book (e.g. Zia-ul-Quran) for this surah. */
    onOpenPrintedPages: ((bookKey: String, surahNumber: Int) -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    val tabScrollState = rememberScrollState()
    var tafsirLanguageMode by remember(currentLanguage) { mutableStateOf(currentLanguage) }
    var localSystemMode by remember(systemMode) { mutableStateOf(systemMode) }
    var tafsirFontSize by remember { mutableFloatStateOf(14f) }
    var showScholarBio by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val settingsManager = remember { com.example.data.preferences.AppSettingsManager(context) }
    val appSettings by settingsManager.settings.collectAsState()
    val isUrduKanzulSelected = appSettings.urduTranslator.contains("Kanzul", ignoreCase = true) ||
        appSettings.urduTranslator.contains("کنز", ignoreCase = true)

    val urduTranslation = remember(ayah, isUrduKanzulSelected) {
        val translatorKey = if (isUrduKanzulSelected) "Kanzul Iman" else "Dinpuri"
        com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(
            ayah.surahNumber,
            ayah.ayahNumber,
            translatorKey
        ).ifBlank {
            com.example.data.dataset.QuranAyahDataset.getUrduTranslation(
                ayah.surahNumber,
                ayah.ayahNumber,
                translatorKey
            ).ifBlank { ayah.translationUrdu }
        }
    }

    // Resolve Urdu & English Tafsir Content off the UI thread with instant cache lookup
    val baseUrduCandidate = remember(ayah, selectedScholar, liveTafsirText, tafsirLanguageMode) {
        if (!liveTafsirText.isNullOrBlank() && tafsirLanguageMode != "English" && !TafsirDataset.isPlaceholder(liveTafsirText)) {
            liveTafsirText
        } else {
            TafsirDataset.getCuratedUrduTafsir(ayah.surahNumber, ayah.ayahNumber, selectedScholar)
                ?: ayah.tafsirsUrdu[selectedScholar]?.takeIf { it.isNotBlank() && !TafsirDataset.isPlaceholder(it) }
        }
    }

    val cleanUrduTafsir by produceState(
        initialValue = remember(ayah.surahNumber, ayah.ayahNumber, selectedScholar, baseUrduCandidate) {
            TafsirDataset.peekCachedCompleteTafsir(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                scholar = selectedScholar,
                language = "Urdu",
                apiOrCuratedText = baseUrduCandidate
            ) ?: baseUrduCandidate.orEmpty()
        },
        ayah,
        selectedScholar,
        baseUrduCandidate,
        tafsirLanguageMode,
        localSystemMode,
        urduTranslation
    ) {
        if (tafsirLanguageMode != "English") {
            value = withContext(Dispatchers.Default) {
                TafsirDataset.buildCompleteDirectScholarTafsir(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    scholar = selectedScholar,
                    language = "Urdu",
                    apiOrCuratedText = baseUrduCandidate,
                    arabicText = ayah.textArabic,
                    translationUrdu = urduTranslation,
                    translationEn = ayah.translation,
                    fullUnabridgedMode = (localSystemMode == com.example.data.model.TafsirSystemMode.ONLINE_FULL),
                    includeWordByWord = true,
                    enforceDirectVoice = true
                )
            }
        }
    }

    val baseEnglishCandidate = remember(ayah, selectedScholar, liveTafsirText, tafsirLanguageMode) {
        if (!liveTafsirText.isNullOrBlank() && tafsirLanguageMode == "English" && !TafsirDataset.isPlaceholder(liveTafsirText)) {
            liveTafsirText
        } else {
            TafsirDataset.getCuratedEnglishTafsir(ayah.surahNumber, ayah.ayahNumber, selectedScholar)
                ?: ayah.tafsirs[selectedScholar]?.takeIf { it.isNotBlank() && !TafsirDataset.isPlaceholder(it) }
        }
    }

    val cleanEnglishTafsir by produceState(
        initialValue = remember(ayah.surahNumber, ayah.ayahNumber, selectedScholar, baseEnglishCandidate) {
            TafsirDataset.peekCachedCompleteTafsir(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                scholar = selectedScholar,
                language = "English",
                apiOrCuratedText = baseEnglishCandidate
            ) ?: baseEnglishCandidate.orEmpty()
        },
        ayah,
        selectedScholar,
        baseEnglishCandidate,
        tafsirLanguageMode,
        localSystemMode,
        urduTranslation
    ) {
        if (tafsirLanguageMode == "English" || tafsirLanguageMode == "Both") {
            value = withContext(Dispatchers.Default) {
                TafsirDataset.buildCompleteDirectScholarTafsir(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    scholar = selectedScholar,
                    language = "English",
                    apiOrCuratedText = baseEnglishCandidate,
                    arabicText = ayah.textArabic,
                    translationUrdu = urduTranslation,
                    translationEn = ayah.translation,
                    fullUnabridgedMode = (localSystemMode == com.example.data.model.TafsirSystemMode.ONLINE_FULL),
                    includeWordByWord = true,
                    enforceDirectVoice = true
                )
            }
        }
    }

    val currentSurahNum = surah?.number ?: ayah.surahNumber
    val totalAyahsInSurah = surah?.numberOfAyahs ?: 0

    fun shareCurrentTafsir() {
        val commentary = if (tafsirLanguageMode == "English") cleanEnglishTafsir else cleanUrduTafsir
        val transLabel = if (isUrduKanzulSelected) {
            "اردو ترجمہ (کنزالایمان - امام احمد رضا خانؒ)"
        } else {
            "براہوئی ترجمہ (مولانا محمد عمر دین پوریؒ)"
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(
                Intent.EXTRA_TEXT,
                "📖 ${surah?.nameArabic ?: "سورة"} (${currentSurahNum}:${ayah.ayahNumber})\n\n" +
                "﴿ ${ayah.textArabic} ۝${ayah.ayahNumber} ﴾\n\n" +
                "$transLabel: $urduTranslation\n\n" +
                "📜 ${selectedScholar.urduName} (${selectedScholar.author}):\n" +
                "$commentary\n\n" +
                "— الہدیٰ قرآنی و اسلامی ایپ"
            )
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, "تفسیر شیئر کریں")
        context.startActivity(shareIntent)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .testTag("tafsir_bottom_sheet"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                // 1. ORNATE ISLAMIC TOP BAR (Deep Emerald + Gold Accents)
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Emerald900,
                                    Emerald800,
                                    Color(0xFF093922)
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Back button + Surah Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("tafsir_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Gold300,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = "${surah?.number ?: currentSurahNum}. ${surah?.nameArabic ?: "سورة"}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = Gold300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Right: Controls (Refresh, Share, Copy, Close)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Quick Refresh Button
                            IconButton(
                                onClick = {
                                    onRefreshTafsir?.invoke()
                                    Toast.makeText(context, "تفسیر ریفریش ہو رہی ہے... (Refreshing)", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("tafsir_top_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Tafsir",
                                    tint = Gold300,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // Quick Share Button
                            IconButton(
                                onClick = { shareCurrentTafsir() },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share Tafsir",
                                    tint = Gold300,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Quick Copy Button
                            IconButton(
                                onClick = {
                                    val textToCopy = if (tafsirLanguageMode == "English") cleanEnglishTafsir else cleanUrduTafsir
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Tafsir", textToCopy))
                                    Toast.makeText(context, "Tafsir copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Tafsir",
                                    tint = Gold300,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Close Button
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = Gold300,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                if (isTafsirLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = Gold400,
                        trackColor = Emerald900
                    )
                }

                // 2. UNIFIED COMPACT NAVIGATION STRIP (SURAH & AYAH CONTROLS)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous controls (Surah & Ayah)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val canPrevSurah = onNavigateSurah != null && currentSurahNum > 1
                            if (canPrevSurah) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Emerald700.copy(alpha = 0.1f),
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, Emerald700.copy(alpha = 0.35f)),
                                    modifier = Modifier.clickable { onNavigateSurah?.invoke(currentSurahNum - 1) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ChevronLeft,
                                            contentDescription = "Previous Surah",
                                            tint = Emerald700,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "سورت",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp
                                            ),
                                            color = Emerald700
                                        )
                                    }
                                }
                            }

                            val canGoBack = onNavigateAyah != null && (ayah.ayahNumber > 1 || currentSurahNum > 1)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (canGoBack) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                                border = androidx.compose.foundation.BorderStroke(
                                    0.7.dp,
                                    if (canGoBack) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color.Transparent
                                ),
                                modifier = Modifier.clickable(enabled = canGoBack) {
                                    onNavigateAyah?.invoke(-1)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ChevronLeft,
                                        contentDescription = "Previous Ayah",
                                        tint = if (canGoBack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "آیت",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = if (canGoBack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }
                        }

                        // Center: Unified Badge: "البقرة • آیت 1/286"
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Emerald900.copy(alpha = 0.08f),
                            border = androidx.compose.foundation.BorderStroke(0.6.dp, Emerald700.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "${surah?.nameArabic ?: ""} • آیت ${ayah.ayahNumber}/${if (totalAyahsInSurah > 0) totalAyahsInSurah else "-"}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                ),
                                color = Emerald900,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }

                        // Next controls (Ayah & Surah)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val canGoForward = onNavigateAyah != null && (totalAyahsInSurah == 0 || ayah.ayahNumber < totalAyahsInSurah || currentSurahNum < 114)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (canGoForward) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
                                border = androidx.compose.foundation.BorderStroke(
                                    0.7.dp,
                                    if (canGoForward) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else Color.Transparent
                                ),
                                modifier = Modifier.clickable(enabled = canGoForward) {
                                    onNavigateAyah?.invoke(1)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "آیت",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = if (canGoForward) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = "Next Ayah",
                                        tint = if (canGoForward) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            val canNextSurah = onNavigateSurah != null && currentSurahNum < 114
                            if (canNextSurah) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Emerald700.copy(alpha = 0.1f),
                                    border = androidx.compose.foundation.BorderStroke(0.7.dp, Emerald700.copy(alpha = 0.35f)),
                                    modifier = Modifier.clickable {
                                        onNavigateSurah?.invoke(currentSurahNum + 1)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سورت",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp
                                            ),
                                            color = Emerald700
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = "Next Surah",
                                            tint = Emerald700,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. ELEGANT COMPACT LANGUAGE SELECTOR & FONT ZOOM BAR
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 3-Segmented Pill for Language: اردو | English | دونوں
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, Gold400.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    Triple("Urdu", "اردو", "📖"),
                                    Triple("English", "English", "🌐"),
                                    Triple("Both", "دونوں", "✦")
                                ).forEach { (mode, label, iconText) ->
                                    val isSelected = tafsirLanguageMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) Emerald700 else Color.Transparent,
                                        shadowElevation = if (isSelected) 1.dp else 0.dp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                tafsirLanguageMode = mode
                                                onLanguageChanged?.invoke(mode)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = iconText,
                                                fontSize = 10.sp,
                                                color = if (isSelected) Gold300 else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Font Size Zoom Pill (A-  15pt  A+)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = androidx.compose.foundation.BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable { if (tafsirFontSize > 12f) tafsirFontSize -= 1.5f },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "A-",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = Emerald800
                                    )
                                }
                                Text(
                                    text = "${tafsirFontSize.toInt()}pt",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clickable { if (tafsirFontSize < 32f) tafsirFontSize += 1.5f },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "A+",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        ),
                                        color = Emerald800
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. COMPACT SCHOLAR SELECTOR (SINGLE ROW)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(tabScrollState)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.example.data.local.TafsirJsonStore.availableScholars().forEach { scholar ->
                            val isSel = scholar == selectedScholar
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) Emerald700 else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (isSel) {
                                    androidx.compose.foundation.BorderStroke(1.dp, Gold400)
                                } else {
                                    androidx.compose.foundation.BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectScholar(scholar) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = Gold300,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = if (tafsirLanguageMode == "English") scholar.scholarName.removePrefix("Tafsir ") else scholar.urduName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (onAskAi != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Gold100,
                                border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onAskAi("براہ کرم ${selectedScholar.urduName} کی روشنی میں سورۃ ${surah?.nameEnglish ?: "Surah"} کی آیت ${ayah.ayahNumber} کا آسان فہم خلاصہ اور اس سے حاصل ہونے والے اسباق بیان فرمائیں۔\nآیت: ${ayah.textArabic}")
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Gold700,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Ask AI",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = Gold900
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                )

                // 5. SCROLLABLE TAFSIR CONTENT CANVAS
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // ORNATE AYAH ARABIC CARD
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(
                                    Gold400.copy(alpha = 0.5f),
                                    Gold300,
                                    Gold400.copy(alpha = 0.5f)
                                )
                            )
                        ),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            // Mini header with Ayah Number & Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Emerald700.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "آیتِ مبارکہ (${ayah.surahNumber}:${ayah.ayahNumber})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = Emerald700,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (onAddNote != null) {
                                        IconButton(
                                            onClick = onAddNote,
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.EditNote,
                                                contentDescription = "Add Note",
                                                tint = Gold700,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Ayah Arabic", ayah.textArabic))
                                            Toast.makeText(context, "Ayah copied to clipboard", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy Ayah",
                                            tint = Gold700,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Large Arabic Script (Strictly Right Aligned)
                            CompositionLocalProvider(
                                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                            ) {
                                Text(
                                    text = "${ayah.textArabic} ${formatArabicVerseNumber(ayah.ayahNumber)}",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontSize = 24.sp,
                                        lineHeight = 38.sp,
                                        fontWeight = FontWeight.Normal,
                                        textAlign = TextAlign.Right,
                                        textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.None
                                        )
                                    ),
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Authentic Urdu Translation snippet (Single horizontal line RTL)
                            if ((tafsirLanguageMode == "Urdu" || tafsirLanguageMode == "Both") && urduTranslation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                CompositionLocalProvider(
                                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF1B5E20).copy(alpha = 0.05f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = if (isUrduKanzulSelected) {
                                                "اردو ترجمہ (کنزالایمان):"
                                            } else {
                                                "براہوئی ترجمہ (مولانا محمد عمر دین پوریؒ):"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFF2E7D32),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = urduTranslation,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = 17.sp,
                                                    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            // English Translation snippet (Single horizontal line LTR)
                            if ((tafsirLanguageMode == "English" || tafsirLanguageMode == "Both") && ayah.translation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "EN:",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ayah.translation,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 12.sp,
                                                lineHeight = 14.sp,
                                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Printed pages of this surah (Zia-ul-Quran), same as on the Scholars screen
                    val printedBook = remember(selectedScholar) { com.example.data.local.TafsirPdfStore.bookFor(selectedScholar) }
                    if (printedBook != null && onOpenPrintedPages != null) {
                        OutlinedButton(
                            onClick = { onOpenPrintedPages(printedBook.key, ayah.surahNumber) },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = "📖 ${printedBook.titleUrdu}: اس سورت کے اصل صفحات دیکھیں",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                color = Emerald800
                            )
                        }
                    }

                    // URDU TAFSIR CARD
                    if (tafsirLanguageMode == "Urdu" || tafsirLanguageMode == "Both") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Emerald700.copy(alpha = 0.25f)
                            ),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                // Tafsir Header Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Emerald700.copy(alpha = 0.12f),
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.AutoStories,
                                                    contentDescription = null,
                                                    tint = Emerald700,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = selectedScholar.urduName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    lineHeight = (14f * 1.5f).sp
                                                ),
                                                color = Emerald800
                                            )
                                            Text(
                                                text = "${selectedScholar.authorUrdu} • ${selectedScholar.eraUrdu}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = (14f * 1.5f).sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = Emerald100.copy(alpha = 0.6f),
                                            border = androidx.compose.foundation.BorderStroke(0.5.dp, Emerald400)
                                        ) {
                                            Text(
                                                text = "مستند جامع متن",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Emerald800,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }

                                        // Refresh Button in Urdu Tafsir Card
                                        IconButton(
                                            onClick = {
                                                onRefreshTafsir?.invoke()
                                                Toast.makeText(context, "تفسیر ریفریش ہو رہی ہے... (Refreshing)", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .size(26.dp)
                                                .testTag("urdu_tafsir_refresh_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = "Refresh Urdu Tafsir",
                                                tint = Emerald700,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Urdu Tafsir", cleanUrduTafsir))
                                                Toast.makeText(context, "Urdu Tafsir copied to clipboard", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy Urdu Tafsir",
                                                tint = Emerald700,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                if (isTafsirLoading) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Emerald50, RoundedCornerShape(6.dp))
                                            .padding(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.5.dp,
                                            color = Emerald700
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "آن لائن جامع تفسیر لوڈ ہو رہی ہے...",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp
                                            ),
                                            color = Emerald800
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Main Urdu Commentary Text (Strictly Right Aligned)
                                Text(
                                    text = cleanUrduTafsir,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = tafsirFontSize.sp,
                                        lineHeight = (tafsirFontSize * 1.48f).sp,
                                        textAlign = TextAlign.Right,
                                        textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = Emerald700.copy(alpha = 0.2f))
                                Spacer(modifier = Modifier.height(6.dp))

                                // Bottom Refresh + Copy Action Bar for Urdu Tafsir Card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = {
                                            onRefreshTafsir?.invoke()
                                            Toast.makeText(context, "تفسیر ریفریش ہو رہی ہے... (Refreshing)", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Gold100,
                                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Gold500),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("urdu_tafsir_bottom_refresh_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = "Refresh Urdu Tafsir Bottom",
                                                tint = Emerald800,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "تفسیر ریفریش کریں",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                color = Emerald800
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Urdu Tafsir", cleanUrduTafsir))
                                            Toast.makeText(context, "تفسیر کلپ بورڈ پر کاپی ہو گئی", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Emerald50,
                                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Emerald400),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("urdu_tafsir_bottom_copy_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy Urdu Tafsir Bottom",
                                                tint = Emerald800,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "تفسیر کاپی کریں",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                color = Emerald800
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ORNAMENTAL DIVIDER BETWEEN URDU AND ENGLISH WHEN IN BOTH MODE
                    if (tafsirLanguageMode == "Both") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Gold400.copy(alpha = 0.4f),
                                thickness = 0.8.dp
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Gold100,
                                border = androidx.compose.foundation.BorderStroke(0.6.dp, Gold400),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = "✦ English Exegesis • انگریزی تفسیر ✦",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = Gold900,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = Gold400.copy(alpha = 0.4f),
                                thickness = 0.8.dp
                            )
                        }
                    }

                    // ENGLISH TAFSIR CARD
                    if (tafsirLanguageMode == "English" || tafsirLanguageMode == "Both") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            ),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.MenuBook,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            val englishAuthor = remember(selectedScholar) {
                                                selectedScholar.author.replace(Regex("\\s*\\([^)]*[\\u0600-\\u06FF]+[^)]*\\)"), "").trim()
                                            }
                                            val englishEra = remember(selectedScholar) {
                                                selectedScholar.era.replace(Regex("\\s*\\([^)]*\\)"), "").trim()
                                            }
                                            Text(
                                                text = selectedScholar.scholarName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "$englishAuthor • $englishEra",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = Gold700
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                        ) {
                                            Text(
                                                text = "Authentic Commentary",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                            )
                                        }

                                        // Refresh Button in English Tafsir Card
                                        IconButton(
                                            onClick = {
                                                onRefreshTafsir?.invoke()
                                                Toast.makeText(context, "Refreshing Exegesis...", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .size(24.dp)
                                                .testTag("english_tafsir_refresh_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = "Refresh English Exegesis",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("English Tafsir", cleanEnglishTafsir))
                                                Toast.makeText(context, "English Exegesis copied", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy English Exegesis",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                if (isTafsirLoading) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Fetching authentic commentary...",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = cleanEnglishTafsir,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = (tafsirFontSize - 2f).coerceAtLeast(12f).sp,
                                        lineHeight = ((tafsirFontSize - 2f).coerceAtLeast(12f) * 1.55f).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Spacer(modifier = Modifier.height(6.dp))

                                // Bottom Refresh + Copy Action Bar for English Tafsir Card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = {
                                            onRefreshTafsir?.invoke()
                                            Toast.makeText(context, "Refreshing Exegesis...", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Gold100,
                                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Gold500),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("english_tafsir_bottom_refresh_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = "Refresh English Exegesis Bottom",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Refresh Tafsir",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("English Tafsir", cleanEnglishTafsir))
                                            Toast.makeText(context, "English Exegesis copied", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("english_tafsir_bottom_copy_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy English Exegesis Bottom",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Copy Tafsir",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

private fun formatAudioMillis(ms: Int): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(java.util.Locale.US, "%d:%02d", mins, secs)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerFloatingBar(
    playbackState: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    surahName: String? = null,
    onPreviousAyah: () -> Unit = {},
    onNextAyah: () -> Unit = {},
    onSeekFraction: (Float) -> Unit = {},
    onSelectReciter: (String) -> Unit = {},
    onCycleSpeed: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onToggleAutoAdvance: () -> Unit = {},
    onPlayFullSurah: () -> Unit = {},
    onToggleUrdu: () -> Unit = {}
) {
    var isStudioExpanded by remember { mutableStateOf(false) }

    val resolvedSurahNameEn = playbackState.currentSurahNameEn.ifBlank {
        surahName ?: "Surah ${playbackState.currentSurah.coerceAtLeast(1)}"
    }
    val resolvedSurahNameAr = playbackState.currentSurahNameAr
    val safeSurahNum = playbackState.currentSurah.coerceAtLeast(1)
    val safeAyahNum = playbackState.currentAyah.coerceAtLeast(1)
    val safeTotalAyahs = playbackState.totalAyahsInSurah.coerceAtLeast(1)
    val surahPercent = ((safeAyahNum.toFloat() / safeTotalAyahs.toFloat()) * 100f).toInt().coerceIn(1, 100)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("audio_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.2.dp,
            brush = Brush.horizontalGradient(
                listOf(Gold400, Color(0xFFFFE082), Gold500)
            )
        ),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF062516),
                            Color(0xFF0C3B23),
                            Color(0xFF072B19)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // ROW 1: Equalizer Emblem + Surah/Ayah Badge + Qari Info + Action Pills (Full Surah, Qari, Close)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Compact Royal Gold Audio Emblem
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Gold500, Color(0xFFB45309))
                                )
                            )
                            .border(1.dp, Color(0xFFFFE082), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 1.8.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Filled.GraphicEq else Icons.Filled.Headphones,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        // Top Line: Accurate Surah Name + Ayah Counter + Arabic Surah Name
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Gold500.copy(alpha = 0.22f),
                                border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "$resolvedSurahNameEn ($safeSurahNum:$safeAyahNum/$safeTotalAyahs)",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color(0xFFFFE082),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (resolvedSurahNameAr.isNotBlank()) {
                                Text(
                                    text = "سورة $resolvedSurahNameAr • $surahPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ScheherazadeQuranFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Gold300,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Second Line: Reciter Name (Urdu + English single-line locked)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = playbackState.reciterNameUrdu.ifBlank { playbackState.reciterName },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "• ${playbackState.reciterName.substringBefore(" ")}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Gold300.copy(alpha = 0.9f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Right Side: Full Surah Button + Qari Selector + Crisp Close Button (Zero 48dp halo)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // 1-Tap Full Surah Continuous Recitation Pill
                    Surface(
                        onClick = onPlayFullSurah,
                        shape = RoundedCornerShape(8.dp),
                        color = if (playbackState.autoAdvance) Color(0xFF065F46) else Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (playbackState.autoAdvance) Color(0xFF34D399) else Gold400.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlaylistPlay,
                                contentDescription = "Play Full Surah",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "مکمل سورۃ",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Qari Drawer Toggle Pill
                    Surface(
                        onClick = { isStudioExpanded = !isStudioExpanded },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isStudioExpanded) Gold500 else Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, Gold400.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RecordVoiceOver,
                                contentDescription = "Select Qari",
                                tint = if (isStudioExpanded) Color(0xFF072B19) else Color(0xFFFFE082),
                                modifier = Modifier.size(11.5.dp)
                            )
                            Text(
                                text = "قاری",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isStudioExpanded) Color(0xFF072B19) else Color(0xFFFFE082),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Compact Close Button (Surface instead of IconButton -> NO overlapping 48dp circle!)
                    Surface(
                        onClick = onStop,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier.size(25.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Audio",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // ROW 2: Sleek Custom Royal Gold Seek Bar + Surah Verse Progress (No bulky M3 Slider track!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formatAudioMillis(playbackState.currentPositionMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFFFE082),
                    maxLines = 1,
                    softWrap = false
                )

                // Slim Interactive Seek Bar using custom track & thumb
                val safeProgress = playbackState.progressFraction.coerceIn(0f, 1f)
                Slider(
                    value = safeProgress,
                    onValueChange = { frac -> onSeekFraction(frac) },
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp),
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFE082))
                                .border(1.2.dp, Color(0xFF072B19), CircleShape)
                        )
                    },
                    track = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = 0.20f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(safeProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Gold400, Color(0xFFFFE082))
                                        )
                                    )
                            )
                        }
                    }
                )

                Text(
                    text = formatAudioMillis(playbackState.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false
                )
            }

            // ROW 3: Compact Transport & Studio Controls (Zero overlapping 48dp circles!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Speed & Repeat Badges
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        onClick = onCycleSpeed,
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "${playbackState.playbackSpeed}x",
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFFE082),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val repeatLabel = when (playbackState.repeatMode) {
                        -1 -> "∞ حفظ"
                        1 -> "1x"
                        else -> "${playbackState.repeatMode}x"
                    }
                    Surface(
                        onClick = onCycleRepeat,
                        shape = RoundedCornerShape(7.dp),
                        color = if (playbackState.repeatMode != 1) Gold500.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.7.dp,
                            if (playbackState.repeatMode != 1) Color(0xFFFFE082) else Gold400.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = "Repeat Mode",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = repeatLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color(0xFFFFE082),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Arabic + Urdu: after each ayah, its Urdu translation (Shamshad Ali Khan)
                    Surface(
                        onClick = onToggleUrdu,
                        shape = RoundedCornerShape(7.dp),
                        color = if (playbackState.urduAfterArabic) Color(0xFFB45309) else Color.White.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.7.dp,
                            if (playbackState.urduAfterArabic) Color(0xFFFFE082) else Gold400.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.testTag("bar_urdu_toggle")
                    ) {
                        Text(
                            text = if (playbackState.isPlayingTranslation) "🔊 اردو" else "+ اردو",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFE082),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Center: Crisp Prev Ayah, Royal Gold Play/Pause, Crisp Next Ayah (Surface buttons -> NO 48dp halo!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onPreviousAyah,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400.copy(alpha = 0.45f)),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous Ayah",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFFFE082), Gold500)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color(0xFF072B19),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onNextAyah,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, Gold400.copy(alpha = 0.45f)),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next Ayah",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Right: Auto-Advance Continuous Tilawat Toggle
                Surface(
                    onClick = onToggleAutoAdvance,
                    shape = RoundedCornerShape(7.dp),
                    color = if (playbackState.autoAdvance) Color(0xFF065F46) else Color.White.copy(alpha = 0.1f),
                    border = androidx.compose.foundation.BorderStroke(
                        0.7.dp,
                        if (playbackState.autoAdvance) Color(0xFF34D399) else Color.White.copy(alpha = 0.3f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AllInclusive,
                            contentDescription = "Continuous Playback",
                            tint = if (playbackState.autoAdvance) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (playbackState.autoAdvance) "مسلسل تلاوت" else "واحد آیت",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (playbackState.autoAdvance) Color(0xFFD1FAE5) else Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Expandable 12-Qari Selector Drawer
            AnimatedVisibility(visible = isStudioExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    HorizontalDivider(color = Gold400.copy(alpha = 0.3f), modifier = Modifier.padding(bottom = 5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SELECT WORLD-RENOWNED QARI • قاری منتخب کریں",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Gold300,
                            maxLines = 1,
                            softWrap = false,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                        Text(
                            text = "${com.example.audio.AVAILABLE_RECITERS.size} القراء",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp
                            ),
                            color = Color(0xFFFFE082),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(com.example.audio.AVAILABLE_RECITERS) { reciter ->
                            val isSelected = playbackState.reciterId == reciter.id
                            Surface(
                                onClick = { onSelectReciter(reciter.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Gold500.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.09f),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                    color = if (isSelected) Color(0xFFFFE082) else Color.White.copy(alpha = 0.25f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Text(
                                        text = reciter.nameEnglish,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (isSelected) Color(0xFFFFE082) else Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = reciter.nameUrdu,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = if (isSelected) Color.White else Gold300,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = reciter.styleBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        color = Color.White.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        softWrap = false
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

@Composable
fun AddNoteDialog(
    ayah: Ayah,
    surahName: String,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, scholar: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedScholar by remember { mutableStateOf("General Reflection") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Reflection Note",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Reflecting on $surahName (${ayah.surahNumber}:${ayah.ayahNumber})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title / Key Theme") },
                    placeholder = { Text("e.g. Divine mercy in hardship") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Your Reflection / Scholar Insights") },
                    placeholder = { Text("Write personal insights, takeaways or lessons...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = selectedScholar,
                    onValueChange = { selectedScholar = it },
                    label = { Text("Scholar / Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (content.isNotBlank()) {
                        val finalTitle = if (title.isBlank()) "Reflection on $surahName ${ayah.ayahNumber}" else title
                        onSave(finalTitle, content, selectedScholar)
                    }
                },
                enabled = content.isNotBlank()
            ) {
                Text("Save Note")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun toUrduNumeral(num: Int): String {
    val urduDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return num.toString().map { if (it in '0'..'9') urduDigits[it - '0'] else it }.joinToString("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JuzSelectionBottomSheet(
    allJuz: List<com.example.data.model.JuzInfo>,
    selectedJuz: Int?,
    onSelectJuz: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTab by remember { mutableIntStateOf(0) } // 0: All, 1: 1-10, 2: 11-20, 3: 21-30, 4: Amma (30)

    val filterTabs = listOf(
        "تمام ۳۰ پارے",
        "پہلا عشرہ (۱-۱۰)",
        "دوسرا عشرہ (۱۱-۲۰)",
        "تیسرا عشرہ (۲۱-۳۰)",
        "پارہ عم (۳۰)"
    )

    val filteredJuz = remember(searchQuery, selectedFilterTab, allJuz) {
        val tabFiltered = when (selectedFilterTab) {
            1 -> allJuz.filter { it.number in 1..10 }
            2 -> allJuz.filter { it.number in 11..20 }
            3 -> allJuz.filter { it.number in 21..30 }
            4 -> allJuz.filter { it.number == 30 }
            else -> allJuz
        }

        if (searchQuery.isBlank()) {
            tabFiltered
        } else {
            val q = searchQuery.trim().lowercase()
            val urduQ = searchQuery.trim()
            tabFiltered.filter { juz ->
                juz.number.toString() == q ||
                        toUrduNumeral(juz.number) == urduQ ||
                        juz.nameTransliteration.lowercase().contains(q) ||
                        juz.nameArabic.contains(urduQ) ||
                        juz.urduTitle.contains(urduQ) ||
                        juz.startSurahName.lowercase().contains(q) ||
                        juz.endSurahName.lowercase().contains(q) ||
                        juz.startSurahName.contains(urduQ) ||
                        juz.endSurahName.contains(urduQ) ||
                        "juz ${juz.number}".contains(q) ||
                        "para ${juz.number}".contains(q) ||
                        "پارہ ${toUrduNumeral(juz.number)}".contains(urduQ)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFFFBF8F2),
        dragHandle = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFD4AF37).copy(alpha = 0.7f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            // Royal Islamic Header
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF07291B),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.6f)),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF062316),
                                    Color(0xFF0F3B25),
                                    Color(0xFF092E1C)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            // Royal Crest Medallion
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFD4AF37), Color(0xFF9A7B1C))
                                        )
                                    )
                                    .padding(1.2.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFF07291B)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoStories,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "فہرستِ سیپارہ جات • ۳۰ پارے",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 19.sp,
                                        lineHeight = 26.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD700)
                                )
                                Text(
                                    text = "Select Juz / Para (1–30) • مکمل قرآنی پارے",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD0E6DA),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedJuz != null) {
                                Surface(
                                    onClick = {
                                        onSelectJuz(null)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color(0xFFD4AF37).copy(alpha = 0.2f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4AF37)),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "فلٹر ختم",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 13.sp
                                            ),
                                            color = Color(0xFFFFD700)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD4AF37).copy(alpha = 0.15f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Filter Tabs (Scrollable Row)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filterTabs.size) { tabIdx ->
                    val isTabSelected = selectedFilterTab == tabIdx
                    Surface(
                        onClick = { selectedFilterTab = tabIdx },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isTabSelected) Color(0xFF0A3D26) else Color(0xFFFFFDF8),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isTabSelected) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.35f)
                        ),
                        shadowElevation = if (isTabSelected) 2.dp else 0.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (isTabSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFD700))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = filterTabs[tabIdx],
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 14.sp
                                ),
                                fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isTabSelected) Color(0xFFFFD700) else Color(0xFF0F3824)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Advanced Islamic Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "تلاش کریں: پارہ نمبر یا نام (مثلاً: الم، سیقول، عم، 30)...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.sp
                        ),
                        color = Color(0xFF75857C)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search Juz",
                        tint = Color(0xFFB8860B)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Clear",
                                tint = Color(0xFF0A3D26)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFFFFDF8),
                    unfocusedContainerColor = Color(0xFFFFFDF8),
                    focusedBorderColor = Color(0xFFD4AF37),
                    unfocusedBorderColor = Color(0xFFD4AF37).copy(alpha = 0.45f),
                    focusedTextColor = Color(0xFF07291B),
                    unfocusedTextColor = Color(0xFF07291B)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Hero Card: "All 30 Juz (Complete Quran)"
            val isAllSelected = selectedJuz == null
            Surface(
                onClick = {
                    onSelectJuz(null)
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                color = if (isAllSelected) Color(0xFF08331E) else Color(0xFFFFFDF8),
                border = androidx.compose.foundation.BorderStroke(
                    1.4.dp,
                    if (isAllSelected) Color(0xFFFFD700) else Color(0xFFD4AF37).copy(alpha = 0.4f)
                ),
                shadowElevation = if (isAllSelected) 3.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isAllSelected) {
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF072B19),
                                        Color(0xFF0F3D24),
                                        Color(0xFF0A351E)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(Color(0xFFFFFDF8), Color(0xFFF9F5EC))
                                )
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (isAllSelected) {
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFFD700), Color(0xFFB8860B))
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            listOf(Color(0xFF0A3D26), Color(0xFF135B3A))
                                        )
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = if (isAllSelected) Color(0xFF07291B) else Color(0xFFFFD700),
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "مکمل قرآن مجید • تمام ۳۰ پارے",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 17.sp,
                                        lineHeight = 22.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAllSelected) Color(0xFFFFD700) else Color(0xFF07291B)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "All 30 Juz",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAllSelected) Color(0xFFD2E6DB) else Color(0xFF718277)
                                )
                            }
                            Text(
                                text = "۱۱۴ سورتیں • ۶,۲۳۶ آیات • ۶۰۴ صفحات (Madinah Mushaf)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAllSelected) Color(0xFFD2E6DB) else Color(0xFF64756A),
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }

                    if (isAllSelected) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD700)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = Color(0xFF07291B),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 30 Juz List
            androidx.compose.foundation.lazy.LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.72f)
            ) {
                items(filteredJuz.size) { index ->
                    val juz = filteredJuz[index]
                    val isSelected = selectedJuz == juz.number

                    Surface(
                        onClick = {
                            onSelectJuz(juz.number)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFF072B19) else Color(0xFFFFFDF8),
                        border = androidx.compose.foundation.BorderStroke(
                            1.3.dp,
                            if (isSelected) Color(0xFFFFD700) else Color(0xFFD4AF37).copy(alpha = 0.35f)
                        ),
                        shadowElevation = if (isSelected) 3.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("juz_item_${juz.number}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) {
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF062516),
                                                Color(0xFF0E3E26),
                                                Color(0xFF082D1B)
                                            )
                                        )
                                    } else {
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFFFDF8), Color(0xFFFAF6EC))
                                        )
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                // Para Medallion Badge
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) {
                                                Brush.linearGradient(
                                                    listOf(Color(0xFFFFD700), Color(0xFFB8860B))
                                                )
                                            } else {
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF0A3D26), Color(0xFF145D3B))
                                                )
                                            }
                                        )
                                        .padding(1.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            if (isSelected) Color(0xFF07291B) else Color(0xFF0F3B26)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = toUrduNumeral(juz.number),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 17.sp,
                                                lineHeight = 18.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFFD700)
                                        )
                                        Text(
                                            text = "Juz ${juz.number}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp
                                            ),
                                            color = Color(0xFFD4AF37)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(11.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    // Title in Urdu & Transliteration
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "پارہ ${toUrduNumeral(juz.number)}: ${juz.urduTitle.ifEmpty { juz.nameTransliteration }}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 17.sp,
                                                lineHeight = 22.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color(0xFFFFD700) else Color(0xFF072B19)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "(${juz.nameTransliteration})",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp
                                            ),
                                            color = if (isSelected) Color(0xFFD4E8DC) else Color(0xFF7A8B81),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Surah span
                                    Text(
                                        text = "${juz.startSurahName} ${juz.startAyah} ➔ ${juz.endSurahName} ${juz.endAyah}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp
                                        ),
                                        fontWeight = FontWeight.Medium,
                                        color = if (isSelected) Color(0xFFD2E8DB) else Color(0xFF3F5548)
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Interactive tags
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Surahs count tag
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) Color(0xFF144D32) else Color(0xFFE8F2EC)
                                        ) {
                                            Text(
                                                text = "${juz.surahsIncluded.size} سورتیں",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.sp
                                                ),
                                                color = if (isSelected) Color(0xFFFFD700) else Color(0xFF0A3D26),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }

                                        // Page Range tag
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) Color(0xFF144D32) else Color(0xFFFBF1D9)
                                        ) {
                                            Text(
                                                text = "ص ${toUrduNumeral(juz.startPage)} تا ${toUrduNumeral(juz.endPage)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.sp
                                                ),
                                                color = if (isSelected) Color(0xFFFFE082) else Color(0xFF8B6914),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }

                                        // Ayahs count tag
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) Color(0xFF144D32) else Color(0xFFEDE9E3)
                                        ) {
                                            Text(
                                                text = "${toUrduNumeral(juz.totalAyahs)} آیات",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.sp
                                                ),
                                                color = if (isSelected) Color(0xFFD0E6DA) else Color(0xFF4A554F),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Right Arabic Calligraphy & Selection Mark
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = juz.nameArabic,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = AmiriClassicFontFamily,
                                        fontSize = 20.sp,
                                        lineHeight = 24.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFFFFD700) else Color(0xFFB8860B),
                                    textAlign = TextAlign.End
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFD700)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF07291B),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = juz.arabicOrdinal,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = AmiriClassicFontFamily,
                                            fontSize = 11.sp
                                        ),
                                        color = Color(0xFF829489),
                                        textAlign = TextAlign.End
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

@Composable
fun ActiveJuzBanner(
    juzInfo: com.example.data.model.JuzInfo,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF072B19)
        ),
        border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF042416), Color(0xFF0A3D26), Color(0xFF062C1A))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFD4AF37), Color(0xFFB38728))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${juzInfo.number}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFF042214)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Filtered by Juz ${juzInfo.number}: ${juzInfo.nameTransliteration}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFD4AF37).copy(alpha = 0.16f),
                            border = BorderStroke(0.6.dp, Color(0xFFD4AF37).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = juzInfo.nameArabic,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = AmiriClassicFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xFFF3D77D),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${juzInfo.surahsIncluded.size} Surahs • ${juzInfo.startSurahName} ${juzInfo.startAyah} to ${juzInfo.endSurahName} ${juzInfo.endAyah}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color(0xFFE6DEC8).copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Surface(
                onClick = onClear,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, Color(0xFFD4AF37).copy(alpha = 0.5f)),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear Juz Filter",
                        tint = Color(0xFFF3D77D),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ContinuousMushafPageFlowCard(
    surahNameArabic: String,
    surahNameEnglish: String,
    ayahs: List<com.example.data.model.Ayah>,
    mushafType: String,
    arabicFontSize: Float,
    showTajweed: Boolean,
    playingAyahNumber: Int?,
    onPlayAyah: (com.example.data.model.Ayah) -> Unit,
    onOpenTafsir: (com.example.data.model.Ayah) -> Unit,
    modifier: Modifier = Modifier
) {
    if (ayahs.isEmpty()) return
    val context = LocalContext.current
    val settingsManager = remember(context) { com.example.data.preferences.AppSettingsManager(context) }
    val liveSettings by settingsManager.settings.collectAsState()
    val effectiveMushafType = liveSettings.mushafType.ifBlank { mushafType }
    val effectiveArabicFontSize = liveSettings.arabicFontSize.toFloat().takeIf { it > 0f } ?: arabicFontSize
    val effectiveShowTajweed = liveSettings.tajweedColors
    val isBoldArabic = liveSettings.arabicBoldMode
    val irabSpacingMode = liveSettings.irabSpacingMode

    val mushafPreset = remember(effectiveMushafType) { resolveMushafStylePreset(effectiveMushafType) }
    val paperStyle = remember(liveSettings.mushafPaperId, mushafPreset.paperBgHex) {
        resolveMushafPaperStyle(liveSettings.mushafPaperId, mushafPreset.paperBgHex)
    }
    val accentColor = remember(mushafPreset.accentColorHex) { Color(mushafPreset.accentColorHex) }
    val borderGold = remember(mushafPreset.borderGoldHex, paperStyle.borderHex) { Color(paperStyle.borderHex) }
    val irabBoost = remember(irabSpacingMode) { resolveIrabLineHeightBoost(irabSpacingMode) }
    val irabWordSpace = remember(irabSpacingMode) {
        when (irabSpacingMode) {
            "extra_clear" -> "   "
            "spacious" -> "  "
            else -> " "
        }
    }

    var selectedAyahNumber by remember(ayahs.firstOrNull()?.surahNumber) {
        mutableStateOf(ayahs.first().ayahNumber)
    }

    LaunchedEffect(playingAyahNumber) {
        if (playingAyahNumber != null && playingAyahNumber > 0) {
            selectedAyahNumber = playingAyahNumber
        }
    }

    val defaultTextColor = Color(paperStyle.textHex)
    val combinedPageText = remember(ayahs, effectiveShowTajweed, defaultTextColor, playingAyahNumber, selectedAyahNumber, mushafPreset.id, irabWordSpace) {
        val fullString = buildString {
            ayahs.forEachIndexed { idx, ayah ->
                val rawClean = com.example.ui.theme.formatArabicTextForFont(ayah.textArabic.trim(), mushafPreset.fontFamily)
                val clean = if (irabWordSpace == " ") rawClean else rawClean.replace(Regex("\\s+"), irabWordSpace)
                val marker = com.example.ui.theme.formatArabicVerseNumberForFont(ayah.ayahNumber, mushafPreset.fontFamily)
                append(if (clean.endsWith("﴾")) clean else "$clean $marker")
                if (idx < ayahs.lastIndex) append("  ")
            }
        }
        com.example.util.TajweedHighlighter.highlight(
            text = fullString,
            enabled = effectiveShowTajweed,
            defaultTextColor = defaultTextColor
        )
    }

    val selectedAyah = remember(ayahs, selectedAyahNumber) {
        ayahs.firstOrNull { it.ayahNumber == selectedAyahNumber } ?: ayahs.first()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("continuous_mushaf_page_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.6.dp,
            Brush.linearGradient(
                listOf(borderGold, accentColor, borderGold)
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            borderGold.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surface,
                            borderGold.copy(alpha = 0.06f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            // Top Illuminated Mushaf Page Header Ribbon
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor,
                border = androidx.compose.foundation.BorderStroke(1.dp, borderGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = null,
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = mushafPreset.titleUrdu,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFF8DC)
                            )
                            Text(
                                text = "$surahNameEnglish • ${ayahs.size} Verses Continuous Page",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color(0xFFFFE082).copy(alpha = 0.85f)
                            )
                        }
                    }

                    Text(
                        text = surahNameArabic,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = AmiriQuranFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFFFE082)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ornate Framed Continuous Quranic Page Text (Right-to-Left Ruled Taj Company Mushaf Flow)
            val effectiveSize = effectiveArabicFontSize * mushafPreset.fontSizeScale
            var pageLayoutResult by remember(mushafPreset.id, effectiveSize, combinedPageText, isBoldArabic, irabSpacingMode) {
                mutableStateOf<TextLayoutResult?>(null)
            }
            val pageRuleColor = if (paperStyle.isDark) {
                Color(paperStyle.borderHex).copy(alpha = 0.28f)
            } else {
                defaultTextColor.copy(alpha = 0.22f)
            }
            CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(paperStyle.bgHex),
                    border = androidx.compose.foundation.BorderStroke(1.4.dp, borderGold.copy(alpha = 0.75f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp)
                            .border(0.8.dp, borderGold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                    ) {
                        Text(
                            text = combinedPageText,
                            onTextLayout = { pageLayoutResult = it },
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = mushafPreset.fontFamily,
                                fontSize = effectiveSize.sp,
                                lineHeight = (effectiveSize * mushafPreset.lineHeightMultiplier * irabBoost).sp,
                                fontWeight = if (isBoldArabic) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Right,
                                textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.None
                                )
                            ),
                            color = defaultTextColor,
                            textAlign = TextAlign.Right,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .drawBehind {
                                    val layout = pageLayoutResult ?: return@drawBehind
                                    for (i in 0 until layout.lineCount) {
                                        val y = layout.getLineBottom(i)
                                        drawLine(
                                            color = pageRuleColor,
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Interactive Ayah Selector & Audio/Tafsir Bar for the Page
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "آیت منتخب کریں (تلاوت و تفسیر):",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { onPlayAyah(selectedAyah) },
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor,
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, borderGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircle,
                                contentDescription = "Play Selected Ayah",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "آیت ${selectedAyah.ayahNumber} سنیں",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp
                                ),
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        onClick = { onOpenTafsir(selectedAyah) },
                        shape = RoundedCornerShape(8.dp),
                        color = borderGold.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, borderGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MenuBook,
                                contentDescription = "Tafsir Selected Ayah",
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تفسیر",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ayahs) { ayahItem ->
                    val isSelected = ayahItem.ayahNumber == selectedAyahNumber
                    val isPlaying = ayahItem.ayahNumber == playingAyahNumber
                    Surface(
                        onClick = { selectedAyahNumber = ayahItem.ayahNumber },
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            isPlaying -> Gold500
                            isSelected -> accentColor
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (isSelected || isPlaying) borderGold else borderGold.copy(alpha = 0.3f)
                        )
                    ) {
                        Text(
                            text = com.example.ui.theme.formatArabicVerseNumberForFont(ayahItem.ayahNumber, mushafPreset.fontFamily),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = mushafPreset.fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = when {
                                isPlaying -> Color(0xFF072B19)
                                isSelected -> Color(0xFFFFF8DC)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }
    }
}


