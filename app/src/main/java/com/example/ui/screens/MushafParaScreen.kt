package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.dataset.JuzDataset
import com.example.data.dataset.SurahDataset
import com.example.data.local.QuranOfflineDataLoader
import com.example.data.model.Ayah
import com.example.data.model.JuzInfo
import com.example.data.model.RevelationType
import com.example.data.model.Surah
import com.example.data.preferences.AppSettingsManager
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuranViewModel
import com.example.util.QuranWordByWordEngine
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// =============================================================================================
// SAFE, UNCLIPPED MUSHAF ARABIC TEXT STYLE
// Uses UthmanicHafsFontFamily with includeFontPadding = false and Trim.None
// so Arabic letters, harakat (zabar, zer, pesh, tashdeed, tanween) are 100% visible, safe & never clipped!
// =============================================================================================
private fun mushafArabicStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = if (AppSettingsManager.getCurrentSettings().arabicBoldMode) FontWeight.Bold else FontWeight.Normal,
    fontFamily: androidx.compose.ui.text.font.FontFamily = resolveMushafStylePreset(AppSettingsManager.getCurrentSettings().mushafType).fontFamily
): TextStyle {
    val activeSettings = AppSettingsManager.getCurrentSettings()
    val preset = resolveMushafStylePreset(activeSettings.mushafType)
    val irabBoost = resolveIrabLineHeightBoost(activeSettings.irabSpacingMode)
    val scaledSp = fontSizeSp * 1.08f * preset.fontSizeScale
    return TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = scaledSp.sp,
        lineHeight = (scaledSp * 1.38f * irabBoost).sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None
        )
    )
}

private fun urduCompactStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Bold
): TextStyle = TextStyle(
    fontFamily = JameelNooriNastaleeqFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.55f).sp,
    textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

// =============================================================================================
// DATA STRUCTURES FOR 15-LINE RULED MUSHAF LAYOUT
// =============================================================================================
private val COMBINING_DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06E2\\u06ED]")
private val STANDALONE_WAQF_REGEX = Regex("^[\\u06D6-\\u06ED]+$")

private sealed class MushafToken {
    abstract val ayah: Ayah
    abstract val charWeight: Int

    data class Word(val text: String, override val ayah: Ayah) : MushafToken() {
        override val charWeight: Int =
            COMBINING_DIACRITICS_REGEX.replace(text, "").length.coerceAtLeast(2) + 2
    }

    data class VerseEnd(val ayahNumber: Int, override val ayah: Ayah) : MushafToken() {
        override val charWeight: Int = 5
    }
}

/**
 * Unclipped, two-pass auto-fitting RTL line layout for Mushaf lines.
 * Every word and ayah marker is measured with unbounded Constraints() so Compose NEVER drops or
 * clips the leftmost word/marker on any line.
 */
@Composable
private fun MushafFittedLineRow(
    tokens: List<MushafToken>,
    preferredFontSizeSp: Float,
    minFontSizeSp: Float = 14.0f,
    isJustified: Boolean = true,
    onWordClick: (Ayah) -> Unit,
    onMarkerClick: (Ayah) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tokens.isEmpty()) return
    val context = LocalContext.current
    val liveSettings by AppSettingsManager.getSharedFlow(context).collectAsState()
    val mushafPreset = remember(liveSettings.mushafType) {
        resolveMushafStylePreset(liveSettings.mushafType)
    }
    val paperStyle = remember(liveSettings.mushafPaperId, mushafPreset.paperBgHex) {
        resolveMushafPaperStyle(liveSettings.mushafPaperId, mushafPreset.paperBgHex)
    }
    val wordColor = Color(paperStyle.textHex)
    val wordWeight = if (liveSettings.arabicBoldMode) FontWeight.Bold else FontWeight.Normal
    val userFontScale = (liveSettings.arabicFontSize / 26f).coerceIn(0.75f, 1.35f)

    // Calculate balanced, harmonious font size using total line weight so all lines fit naturally
    val lineWeight = remember(tokens) { tokens.sumOf { it.charWeight } }
    val baseSp = (preferredFontSizeSp * userFontScale).coerceIn(16f, 25.5f)
    val weightRatio = (32f / lineWeight.coerceIn(24, 46).toFloat()).coerceIn(0.88f, 1.08f)
    val computedSp = (baseSp * weightRatio).coerceIn(minFontSizeSp, baseSp * 1.05f)

    androidx.compose.ui.layout.Layout(
        content = {
            tokens.forEach { token ->
                when (token) {
                    is MushafToken.Word -> {
                        val highlighted = if (liveSettings.tajweedColors) {
                            com.example.util.TajweedHighlighter.highlight(
                                text = token.text,
                                enabled = true,
                                defaultTextColor = wordColor
                            )
                        } else {
                            androidx.compose.ui.text.AnnotatedString(token.text)
                        }
                        Text(
                            text = highlighted,
                            style = mushafArabicStyle(
                                fontSizeSp = computedSp,
                                fontWeight = wordWeight,
                                fontFamily = mushafPreset.fontFamily
                            ),
                            color = wordColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .wrapContentSize(unbounded = true)
                                .clickable { onWordClick(token.ayah) }
                        )
                    }
                    is MushafToken.VerseEnd -> {
                        PakistaniAyahCircleMarker(
                            ayahNumber = token.ayahNumber,
                            onClick = { onMarkerClick(token.ayah) }
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val maxWidthPx = constraints.maxWidth.coerceAtLeast(1)
        val maxHeightPx = constraints.maxHeight.coerceAtLeast(1)
        val unbounded = Constraints()
        val placeables = measurables.map { it.measure(unbounded) }
        val sumWidths = placeables.sumOf { it.width }
        val remainingSpace = (maxWidthPx - sumWidths).toFloat()
        val gapCount = (placeables.size - 1).coerceAtLeast(1)

        layout(maxWidthPx, maxHeightPx) {
            if (placeables.size == 1 || !isJustified) {
                // Centered single word or short line (e.g. Al-Fatihah last line)
                val safeGap = if (placeables.size > 1) {
                    (remainingSpace / gapCount).coerceIn(3.dp.toPx(), 12.dp.toPx())
                } else 0f
                val totalSpan = sumWidths + safeGap * (placeables.size - 1).coerceAtLeast(0)
                var currentRightX = ((maxWidthPx + totalSpan) / 2f).coerceAtMost(maxWidthPx.toFloat())
                placeables.forEach { p ->
                    val x = (currentRightX - p.width).toInt().coerceIn(0, (maxWidthPx - p.width).coerceAtLeast(0))
                    val y = (maxHeightPx - p.height) / 2
                    p.place(x, y)
                    currentRightX -= (p.width + safeGap)
                }
            } else {
                // Full RTL margin-to-margin justification like authentic printed Mushafs
                val gap = if (remainingSpace >= 0) {
                    (remainingSpace / gapCount)
                } else {
                    (remainingSpace / gapCount).coerceAtLeast(-1.5f * density)
                }
                var currentRightX = maxWidthPx.toFloat()
                placeables.forEachIndexed { idx, p ->
                    val x = if (idx == placeables.lastIndex && remainingSpace >= 0) {
                        0 // Flush with left margin!
                    } else {
                        (currentRightX - p.width).toInt().coerceIn(0, (maxWidthPx - p.width).coerceAtLeast(0))
                    }
                    val y = (maxHeightPx - p.height) / 2
                    p.place(x, y)
                    currentRightX -= (p.width + gap)
                }
            }
        }
    }
}

private sealed class MushafGridRow {
    data class ParaBannerRow(
        val juzInfo: JuzInfo
    ) : MushafGridRow()

    data class SurahBannerRow(
        val surahNumber: Int,
        val surahNameArabic: String,
        val ayahCount: Int,
        val rukuCount: Int,
        val isMeccan: Boolean
    ) : MushafGridRow()

    data class BismillahRow(val surahNumber: Int) : MushafGridRow()

    data class TextLineRow(
        val lineIndex: Int,
        val tokens: List<MushafToken>
    ) : MushafGridRow()
}

private data class PageSectionBlock(
    val surahNumber: Int,
    val juzStartNumber: Int?, // Non-null if this block begins a new Para (2..30)
    val startsSurahAtOne: Boolean,
    val ayahs: MutableList<Ayah>
)

private fun getManzilForSurah(surahNumber: Int): Int = when (surahNumber) {
    in 1..4 -> 1
    in 5..9 -> 2
    in 10..16 -> 3
    in 17..25 -> 4
    in 26..36 -> 5
    in 37..49 -> 6
    else -> 7
}

private fun getEstimatedRukuCount(surahNumber: Int, totalAyahs: Int): Int = when (surahNumber) {
    1 -> 1
    2 -> 40
    3 -> 20
    4 -> 24
    5 -> 16
    6 -> 20
    7 -> 24
    8 -> 10
    9 -> 16
    else -> (totalAyahs / 10).coerceAtLeast(1)
}

/**
 * Splits a list of MushafTokens into an exact number of balanced horizontal lines (e.g. 15 lines).
 */
private fun splitTokensIntoExactLines(
    tokens: List<MushafToken>,
    targetLines: Int
): List<List<MushafToken>> {
    if (tokens.isEmpty() || targetLines <= 0) return emptyList()
    if (targetLines == 1 || tokens.size <= 1) return listOf(tokens)
    if (tokens.size <= targetLines) {
        val result = tokens.map { listOf(it) }.toMutableList()
        while (result.size < targetLines) {
            result.add(emptyList())
        }
        return result
    }

    val cumulativeWeights = IntArray(tokens.size + 1)
    for (i in tokens.indices) {
        cumulativeWeights[i + 1] = cumulativeWeights[i] + tokens[i].charWeight
    }
    val totalWeight = cumulativeWeights[tokens.size].coerceAtLeast(1)

    val result = mutableListOf<List<MushafToken>>()
    var startIdx = 0

    for (lineIdx in 0 until targetLines) {
        val linesRemaining = targetLines - lineIdx
        if (linesRemaining == 1) {
            result.add(tokens.subList(startIdx, tokens.size))
            break
        }

        val targetCumulative = (totalWeight.toDouble() * (lineIdx + 1) / targetLines).toInt()
        val maxEndIdx = tokens.size - (linesRemaining - 1)
        val minEndIdx = startIdx + 1

        var bestEndIdx = minEndIdx
        var bestDiff = Int.MAX_VALUE

        for (candidateEnd in minEndIdx..maxEndIdx) {
            val diff = kotlin.math.abs(cumulativeWeights[candidateEnd] - targetCumulative)
            if (diff <= bestDiff) {
                bestDiff = diff
                bestEndIdx = candidateEnd
            } else {
                break
            }
        }

        if (bestEndIdx < maxEndIdx && tokens[bestEndIdx] is MushafToken.VerseEnd) {
            bestEndIdx += 1
        }

        result.add(tokens.subList(startIdx, bestEndIdx))
        startIdx = bestEndIdx
    }

    return result
}

/**
 * Builds the exact 15 horizontal ruled rows for a standard 15-line Mushaf page (Pages 3..604),
 * including ornamental Para Start Banners (for Paras 2..30) and Surah / Bismillah Banners.
 */
private fun buildFifteenLinePageRows(ayahs: List<Ayah>): List<MushafGridRow> {
    if (ayahs.isEmpty()) return emptyList()

    val blocks = mutableListOf<PageSectionBlock>()
    for (ayah in ayahs) {
        val startingJuz = JuzDataset.allJuz.find {
            it.number >= 2 && it.startSurahNumber == ayah.surahNumber && it.startAyah == ayah.ayahNumber
        }?.number
        val isNewSurah = blocks.isEmpty() || blocks.last().surahNumber != ayah.surahNumber
        val isMidPageParaStart = startingJuz != null && blocks.isNotEmpty()

        if (isNewSurah || isMidPageParaStart) {
            blocks.add(
                PageSectionBlock(
                    surahNumber = ayah.surahNumber,
                    juzStartNumber = startingJuz,
                    startsSurahAtOne = ayah.ayahNumber == 1,
                    ayahs = mutableListOf(ayah)
                )
            )
        } else {
            blocks.last().ayahs.add(ayah)
        }
    }

    var headerRowsUsed = 0
    blocks.forEach { block ->
        if (block.juzStartNumber != null && !block.startsSurahAtOne) {
            headerRowsUsed += 1
        }
        if (block.startsSurahAtOne) {
            headerRowsUsed += 1
            if (block.surahNumber != 1 && block.surahNumber != 9) {
                headerRowsUsed += 1
            }
        }
    }

    val sectionTokens = blocks.map { block ->
        val list = mutableListOf<MushafToken>()
        block.ayahs.forEach { ayah ->
            val rawWords = ayah.textArabic.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val mergedWords = mutableListOf<String>()
            var pendingPrefix = ""
            rawWords.forEach { rw ->
                if (rw == "۞") {
                    pendingPrefix = "۞\u00A0"
                } else if (STANDALONE_WAQF_REGEX.matches(rw) && mergedWords.isNotEmpty()) {
                    mergedWords[mergedWords.lastIndex] = "${mergedWords.last()}\u00A0$rw"
                } else {
                    mergedWords.add(pendingPrefix + rw)
                    pendingPrefix = ""
                }
            }
            mergedWords.forEach { w ->
                list.add(MushafToken.Word(w, ayah))
            }
            list.add(MushafToken.VerseEnd(ayah.ayahNumber, ayah))
        }
        list
    }

    val totalTokenWeight = sectionTokens.sumOf { list -> list.sumOf { it.charWeight } }.coerceAtLeast(1)
    val totalTextLinesAvailable = (15 - headerRowsUsed).coerceAtLeast(blocks.size)

    val lineCounts = IntArray(blocks.size) { 1 }
    var remainingLines = totalTextLinesAvailable - blocks.size
    if (remainingLines > 0) {
        for (i in blocks.indices) {
            val weight = sectionTokens[i].sumOf { it.charWeight }
            val extra = if (i == blocks.lastIndex) {
                remainingLines
            } else {
                ((weight.toDouble() / totalTokenWeight) * (totalTextLinesAvailable - blocks.size))
                    .toInt()
                    .coerceIn(0, remainingLines)
            }
            lineCounts[i] += extra
            remainingLines -= extra
        }
        if (remainingLines > 0) {
            lineCounts[blocks.lastIndex] += remainingLines
        }
    }

    val rows = mutableListOf<MushafGridRow>()
    var globalLineCounter = 0

    for (i in blocks.indices) {
        val block = blocks[i]
        if (block.juzStartNumber != null && !block.startsSurahAtOne) {
            JuzDataset.getJuz(block.juzStartNumber)?.let { juz ->
                rows.add(MushafGridRow.ParaBannerRow(juz))
            }
        }
        if (block.startsSurahAtOne) {
            val surahMeta = SurahDataset.getSurahByNumber(block.surahNumber)
            rows.add(
                MushafGridRow.SurahBannerRow(
                    surahNumber = block.surahNumber,
                    surahNameArabic = surahMeta?.nameArabic ?: "سورة",
                    ayahCount = surahMeta?.numberOfAyahs ?: block.ayahs.size,
                    rukuCount = getEstimatedRukuCount(block.surahNumber, surahMeta?.numberOfAyahs ?: block.ayahs.size),
                    isMeccan = surahMeta?.revelationType != RevelationType.MEDINAN
                )
            )
            if (block.surahNumber != 1 && block.surahNumber != 9) {
                rows.add(MushafGridRow.BismillahRow(block.surahNumber))
            }
        }

        val lines = splitTokensIntoExactLines(sectionTokens[i], lineCounts[i])
        lines.forEach { lineTokens ->
            rows.add(MushafGridRow.TextLineRow(globalLineCounter++, lineTokens))
        }
    }

    return rows
}

private enum class QuranParaScreenMode {
    MADINAH_QUICK_GRID_INDEX, // Exact Page-1 Interactive 114-Surah (6x19) & 30-Para (10x3) Checkerboard Grid
    MUSHAF_15_LINE_PAGES,     // 620-Page Original PDF Mushaf + Interactive 15-Line Madinah Mushaf (1..604)
    COMPLETE_PARA_CONTINUOUS, // Complete Continuous Para Reader (All Ayahs & Surahs of Selected Para 1..30)
    THIRTY_PARAS_AND_SURAHS   // Full 30 Paras & 114 Surahs Complete Quran Directory
}

// =============================================================================================
// MAIN SCREEN: COMPLETE QURAN (114 SURAHS / 604 PAGES / 6,236 AYAHS) & 30 PARAS HUB
// =============================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafParaScreen(
    quranViewModel: QuranViewModel,
    initialPage: Int = 1,
    startInMushafView: Boolean = true,
    onNavigateToSurahReader: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsManager = remember { AppSettingsManager(context) }
    val appSettings by settingsManager.settings.collectAsState()
    val audioState by quranViewModel.audioPlayer.playbackState.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var screenMode by remember(startInMushafView, initialPage) {
        mutableStateOf(
            if (startInMushafView) QuranParaScreenMode.MUSHAF_15_LINE_PAGES
            else QuranParaScreenMode.MADINAH_QUICK_GRID_INDEX
        )
    }

    val mushafPrefs = remember(context) {
        context.getSharedPreferences("mushaf_prefs", android.content.Context.MODE_PRIVATE)
    }
    var activePdfEdition by remember { mutableStateOf(MushafPdfEdition.MOBILE_INDEX_620) }
    var pdfController by remember { mutableStateOf<MadinahPdfController?>(null) }
    var isLoadingPdf by remember { mutableStateOf(true) }
    var useOriginalPdfMushaf by remember {
        mutableStateOf(mushafPrefs.getBoolean("use_original_pdf_mushaf", true))
    }
    var currentPdfPageIndex by remember(initialPage) {
        mutableIntStateOf(mushafPageToPdfIndex(initialPage, MushafPdfEdition.MOBILE_INDEX_620))
    }

    LaunchedEffect(
        appSettings.mushafType,
        appSettings.arabicFontSize,
        appSettings.arabicBoldMode,
        appSettings.irabSpacingMode,
        appSettings.mushafPaperId,
        appSettings.tajweedColors
    ) {
        // When user explicitly selects font-based customization, respect preference
        if (!mushafPrefs.getBoolean("use_original_pdf_mushaf", true)) {
            useOriginalPdfMushaf = false
        }
    }

    val pdfAttempt by com.example.data.local.MushafPdfStore.attempt.collectAsState()
    LaunchedEffect(context, activePdfEdition, pdfAttempt) {
        isLoadingPdf = true
        pdfController = openBundledMadinahPdf(context, activePdfEdition)
        isLoadingPdf = false
    }

    // Saved on the device (was memory-only with 5 made-up bookmarks pre-filled)
    var savedMushafPages by remember { mutableStateOf(com.example.data.local.MushafProgressStore.savedPages(context)) }
    LaunchedEffect(savedMushafPages) {
        com.example.data.local.MushafProgressStore.setSavedPages(context, savedMushafPages)
    }
    var showSavedPagesSheet by remember { mutableStateOf(false) }
    var showIlluminatedOpeningStyle by remember { mutableStateOf(true) }
    var showPageTranslations by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showParaPickerSheet by remember { mutableStateOf(false) }
    var showSurahPickerSheet by remember { mutableStateOf(false) }

    var paraSearchQuery by remember { mutableStateOf("") }
    var selectedParaFilter by remember { mutableIntStateOf(0) }

    val pagerState = rememberPagerState(
        initialPage = (initialPage - 1).coerceIn(0, 603),
        pageCount = { 604 }
    )

    val currentPageNumber = pagerState.currentPage + 1
    // Remember where the user is, so the Home "مصحف" button reopens this page
    LaunchedEffect(currentPageNumber) {
        com.example.data.local.MushafProgressStore.setLastPage(context, currentPageNumber)
    }
    val pageDerivedJuz = remember(currentPageNumber) {
        JuzDataset.getJuzForPage(currentPageNumber)
    }

    // Tracks the active Para (1..30) across both 15-Line Mushaf Mode and Complete Continuous Para Mode
    var selectedContinuousParaNumber by remember {
        mutableIntStateOf(pageDerivedJuz.number)
    }

    LaunchedEffect(currentPageNumber, screenMode) {
        if (screenMode == QuranParaScreenMode.MUSHAF_15_LINE_PAGES) {
            selectedContinuousParaNumber = JuzDataset.getJuzForPage(currentPageNumber).number
        }
    }

    val activeParaNumber = if (screenMode == QuranParaScreenMode.COMPLETE_PARA_CONTINUOUS) {
        selectedContinuousParaNumber
    } else {
        pageDerivedJuz.number
    }
    val currentJuzInfo = remember(activeParaNumber) {
        JuzDataset.getJuz(activeParaNumber) ?: JuzDataset.allJuz.first()
    }

    fun jumpToPage(targetPage: Int) {
        val clamped = targetPage.coerceIn(1, 604)
        currentPdfPageIndex = mushafPageToPdfIndex(clamped, activePdfEdition)
        screenMode = QuranParaScreenMode.MUSHAF_15_LINE_PAGES
        coroutineScope.launch {
            pagerState.scrollToPage(clamped - 1)
        }
    }

    fun jumpToPdfDirectIndex(pdfIdx: Int, edition: MushafPdfEdition = activePdfEdition) {
        activePdfEdition = edition
        currentPdfPageIndex = pdfIdx.coerceIn(0, edition.totalPages - 1)
        useOriginalPdfMushaf = true
        val mappedPage = pdfIndexToMushafPage(currentPdfPageIndex, edition)
        screenMode = QuranParaScreenMode.MUSHAF_15_LINE_PAGES
        coroutineScope.launch {
            pagerState.scrollToPage((mappedPage - 1).coerceIn(0, 603))
        }
    }

    fun switchPdfEdition(newEdition: MushafPdfEdition) {
        val targetMushafPage = currentPageNumber.coerceIn(1, 604)
        activePdfEdition = newEdition
        useOriginalPdfMushaf = true
        currentPdfPageIndex = mushafPageToPdfIndex(targetMushafPage, newEdition)
    }

    fun jumpToPara(paraNumber: Int, openInContinuousMode: Boolean = false) {
        val clampedPara = paraNumber.coerceIn(1, 30)
        val juz = JuzDataset.getJuz(clampedPara) ?: return
        selectedContinuousParaNumber = clampedPara
        if (openInContinuousMode) {
            screenMode = QuranParaScreenMode.COMPLETE_PARA_CONTINUOUS
        } else {
            jumpToPage(juz.startPage)
        }
    }

    val paraRibbonListState = rememberLazyListState()
    LaunchedEffect(activeParaNumber) {
        val idx = (activeParaNumber - 1).coerceIn(0, 29)
        paraRibbonListState.animateScrollToItem((idx - 1).coerceAtLeast(0))
    }

    BackHandler {
        onNavigateBack()
    }

    Scaffold(
        containerColor = Color(0xFF0D2818),
        contentWindowInsets = WindowInsets.statusBars,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // =========================================================================
            // MASTER 30-PARA & COMPLETE QURAN ADJUSTMENT BAR
            // Shown in Grid Index, Directory & Continuous Para modes to allow browsing.
            // Hidden in 15-Line Mushaf mode so the Holy Quran page receives maximum screen height!
            // =========================================================================
            if (screenMode != QuranParaScreenMode.MUSHAF_15_LINE_PAGES) {
                MasterThirtyParasTopBar(
                    activeParaNumber = activeParaNumber,
                    currentJuzInfo = currentJuzInfo,
                    currentPageNumber = currentPageNumber,
                    screenMode = screenMode,
                    paraRibbonListState = paraRibbonListState,
                    onNavigateBack = onNavigateBack,
                    onSelectMode = { mode -> screenMode = mode },
                    onSelectPara = { paraNum ->
                        if (screenMode == QuranParaScreenMode.COMPLETE_PARA_CONTINUOUS) {
                            jumpToPara(paraNum, openInContinuousMode = true)
                        } else {
                            jumpToPara(paraNum, openInContinuousMode = false)
                        }
                    },
                    onOpenParaPicker = { showParaPickerSheet = true },
                    onOpenSurahPicker = { showSurahPickerSheet = true },
                    onOpenJumpDialog = { showJumpDialog = true }
                )
            }

            // =========================================================================
            // ACTIVE SCREEN MODE CONTENT
            // =========================================================================
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (screenMode) {
                    QuranParaScreenMode.MADINAH_QUICK_GRID_INDEX -> {
                        MadinahQuickIndexGridContent(
                            activeParaNumber = activeParaNumber,
                            activePdfEdition = activePdfEdition,
                            onSelectPdfEdition = { ed -> switchPdfEdition(ed) },
                            onSelectSurahPage = { _, startPage ->
                                jumpToPage(startPage)
                            },
                            onSelectParaPage = { paraNum, _ ->
                                jumpToPara(paraNum, openInContinuousMode = false)
                            },
                            onOpenCompleteParaContinuous = { paraNum ->
                                jumpToPara(paraNum, openInContinuousMode = true)
                            },
                            onOpenPdfPageIndex = { pdfIdx ->
                                jumpToPdfDirectIndex(pdfIdx, activePdfEdition)
                            },
                            onOpenEditionAndPdfIndex = { ed, pdfIdx ->
                                jumpToPdfDirectIndex(pdfIdx, ed)
                            },
                            onSwitchToDetailedDirectory = {
                                screenMode = QuranParaScreenMode.THIRTY_PARAS_AND_SURAHS
                            }
                        )
                    }

                    QuranParaScreenMode.THIRTY_PARAS_AND_SURAHS -> {
                        ThirtyParasDirectoryContent(
                            allJuz = quranViewModel.allJuz,
                            allSurahs = SurahDataset.allSurahs,
                            searchQuery = paraSearchQuery,
                            onSearchQueryChange = { paraSearchQuery = it },
                            selectedFilter = selectedParaFilter,
                            onSelectFilter = { selectedParaFilter = it },
                            activePdfEdition = activePdfEdition,
                            onOpenEditionAndPdfIndex = { ed, pdfIdx ->
                                jumpToPdfDirectIndex(pdfIdx, ed)
                            },
                            onOpenParaMushaf = { paraNum ->
                                jumpToPara(paraNum, openInContinuousMode = false)
                            },
                            onOpenCompleteParaContinuous = { paraNum ->
                                jumpToPara(paraNum, openInContinuousMode = true)
                            },
                            onOpenPhysicalMushafAtPage = { pageNum -> jumpToPage(pageNum) },
                            onOpenSurahWithTranslation = { surahNum, ayahNum ->
                                onNavigateToSurahReader(surahNum, ayahNum)
                            },
                            onOpenQuickGridIndex = {
                                screenMode = QuranParaScreenMode.MADINAH_QUICK_GRID_INDEX
                            },
                            onOpenJumpDialog = { showJumpDialog = true }
                        )
                    }

                    QuranParaScreenMode.COMPLETE_PARA_CONTINUOUS -> {
                        CompleteParaContinuousReaderContent(
                            juzInfo = currentJuzInfo,
                            urduTranslator = appSettings.urduTranslator,
                            isPlayingAudio = audioState.isPlaying,
                            playingSurah = audioState.currentSurah,
                            playingAyah = audioState.currentAyah,
                            onPlayAyahAudio = { ayah -> quranViewModel.playAyahAudio(ayah) },
                            onSelectPara = { paraNum ->
                                jumpToPara(paraNum, openInContinuousMode = true)
                            },
                            onOpenIn15LineMushaf = { pageNum -> jumpToPage(pageNum) },
                            onOpenSurahTafsir = { surahNum, ayahNum ->
                                onNavigateToSurahReader(surahNum, ayahNum)
                            }
                        )
                    }

                    QuranParaScreenMode.MUSHAF_15_LINE_PAGES -> {
                        val isCurrentPageBookmarked = currentPageNumber in savedMushafPages
                        PakistaniMushafViewerContent(
                            pagerState = pagerState,
                            currentPageNumber = currentPageNumber,
                            currentJuzInfo = currentJuzInfo,
                            pdfController = pdfController,
                            activePdfEdition = activePdfEdition,
                            onSwitchPdfEdition = { ed -> switchPdfEdition(ed) },
                            isLoadingPdf = isLoadingPdf,
                            useOriginalPdfMushaf = useOriginalPdfMushaf,
                            onToggleOriginalPdfMushaf = {
                                useOriginalPdfMushaf = !useOriginalPdfMushaf
                                mushafPrefs.edit().putBoolean("use_original_pdf_mushaf", useOriginalPdfMushaf).apply()
                                if (useOriginalPdfMushaf) {
                                    currentPdfPageIndex = mushafPageToPdfIndex(currentPageNumber, activePdfEdition)
                                }
                            },
                            currentPdfPageIndex = currentPdfPageIndex,
                            onPdfPageChanged = { pdfIdx, mappedMushafPage ->
                                currentPdfPageIndex = pdfIdx
                                if (pdfIdx in 1..604 && pagerState.currentPage != (mappedMushafPage - 1)) {
                                    coroutineScope.launch {
                                        pagerState.scrollToPage((mappedMushafPage - 1).coerceIn(0, 603))
                                    }
                                }
                            },
                            isPageBookmarked = isCurrentPageBookmarked,
                            bookmarkedPagesCount = savedMushafPages.size,
                            onTogglePageBookmark = {
                                savedMushafPages = if (currentPageNumber in savedMushafPages) {
                                    savedMushafPages - currentPageNumber
                                } else {
                                    savedMushafPages + currentPageNumber
                                }
                            },
                            onOpenBookmarkedPagesSheet = { showSavedPagesSheet = true },
                            showIlluminatedOpeningStyle = showIlluminatedOpeningStyle,
                            onToggleIlluminatedStyle = {
                                showIlluminatedOpeningStyle = !showIlluminatedOpeningStyle
                            },
                            showPageTranslations = showPageTranslations,
                            onToggleTranslations = { showPageTranslations = !showPageTranslations },
                            urduTranslator = appSettings.urduTranslator,
                            isPlayingAudio = audioState.isPlaying,
                            playingSurah = audioState.currentSurah,
                            playingAyah = audioState.currentAyah,
                            onPlayAyahAudio = { ayah -> quranViewModel.playAyahAudio(ayah) },
                            onSwitchToQuickGridIndex = {
                                screenMode = QuranParaScreenMode.MADINAH_QUICK_GRID_INDEX
                            },
                            onSwitchToParasList = {
                                screenMode = QuranParaScreenMode.THIRTY_PARAS_AND_SURAHS
                            },
                            onSwitchToContinuousPara = {
                                selectedContinuousParaNumber = currentJuzInfo.number
                                screenMode = QuranParaScreenMode.COMPLETE_PARA_CONTINUOUS
                            },
                            onOpenJumpDialog = { showJumpDialog = true },
                            onOpenParaPicker = { showParaPickerSheet = true },
                            onJumpToPage = { page -> jumpToPage(page) },
                            onJumpToPara = { paraNum -> jumpToPara(paraNum, openInContinuousMode = false) },
                            onOpenWithTranslation = { surahNum, ayahNum ->
                                onNavigateToSurahReader(surahNum, ayahNum)
                            },
                            onNavigateBack = onNavigateBack
                        )
                    }
                }
            }
        }

        if (showSavedPagesSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSavedPagesSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "محفوظ شدہ مصحف صفحات (${JuzDataset.toArabicNumerals(savedMushafPages.size)})",
                            style = urduCompactStyle(16f, FontWeight.Bold),
                            color = Color(0xFF072B19)
                        )
                        Surface(
                            onClick = {
                                if (currentPageNumber !in savedMushafPages) {
                                    savedMushafPages = savedMushafPages + currentPageNumber
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF065F46)
                        ) {
                            Text(
                                text = "+ موجودہ صفحہ (${JuzDataset.toArabicNumerals(currentPageNumber)})",
                                style = urduCompactStyle(11f, FontWeight.Bold),
                                color = Color(0xFFFFE082),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    ) {
                        items(savedMushafPages.sorted(), key = { it }) { savedPage ->
                            val juzForPage = JuzDataset.getJuzForPage(savedPage)
                            val firstAyahOnPage = QuranOfflineDataLoader.getAyahsForPage(savedPage).firstOrNull()
                            val surahOnPage = SurahDataset.getSurahByNumber(firstAyahOnPage?.surahNumber ?: juzForPage.startSurahNumber)
                            Surface(
                                onClick = {
                                    showSavedPagesSheet = false
                                    jumpToPage(savedPage)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (savedPage == currentPageNumber) Color(0xFFFEF9C3) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                                modifier = Modifier.fillMaxWidth()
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
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF072B19)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = JuzDataset.toArabicNumerals(savedPage),
                                                style = mushafArabicStyle(13f, FontWeight.ExtraBold),
                                                color = Color(0xFFFFE082)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "صفحہ ${JuzDataset.toArabicNumerals(savedPage)} • سورة ${surahOnPage?.nameArabic ?: ""}",
                                                style = urduCompactStyle(13f, FontWeight.Bold),
                                                color = Color(0xFF0F172A)
                                            )
                                            Text(
                                                text = "پارہ ${JuzDataset.toArabicNumerals(juzForPage.number)} (${juzForPage.nameArabic})",
                                                style = urduCompactStyle(11f, FontWeight.Normal),
                                                color = Color(0xFF475569)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { savedMushafPages = savedMushafPages - savedPage },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove Saved Page",
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showJumpDialog) {
            JumpToMushafPageDialog(
                currentPage = currentPageNumber,
                currentPara = currentJuzInfo.number,
                onDismiss = { showJumpDialog = false },
                onJumpToPage = { page ->
                    showJumpDialog = false
                    jumpToPage(page)
                },
                onJumpToPara = { paraNum ->
                    showJumpDialog = false
                    jumpToPara(paraNum, openInContinuousMode = false)
                }
            )
        }

        if (showParaPickerSheet) {
            ModalBottomSheet(
                onDismissRequest = { showParaPickerSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.White,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, bottom = 4.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFCBD5E1))
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "قرآنِ پاک کے ٣٠ پارے (مکمل قرآن)",
                                style = urduCompactStyle(16f, FontWeight.Bold),
                                color = Emerald900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "١٥ سطری مصحف ورق یا مکمل پارہ ایک ساتھ پڑھیں",
                                style = urduCompactStyle(11.5f, FontWeight.Normal),
                                color = Color(0xFF4A5568),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE0F2FE),
                            border = BorderStroke(1.dp, Color(0xFF0284C7))
                        ) {
                            Text(
                                text = "٣٠ پارے • ٦٠٤ صفحات",
                                style = urduCompactStyle(10.5f, FontWeight.Bold),
                                color = Color(0xFF0369A1),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                    ) {
                        items(quranViewModel.allJuz, key = { it.number }) { juz ->
                            val isSelected = juz.number == currentJuzInfo.number
                            Surface(
                                onClick = {
                                    showParaPickerSheet = false
                                    jumpToPara(juz.number, openInContinuousMode = false)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFFE0F2FE) else Color(0xFFF8FAFC),
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 0.8.dp,
                                    color = if (isSelected) Color(0xFF0284C7) else Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color(0xFF0284C7) else Emerald800),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = JuzDataset.toArabicNumerals(juz.number),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Para ${juz.number} • ${juz.nameTransliteration}",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                color = Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${juz.urduTitle} (${juz.startSurahName} ${juz.startSurahNumber}:${juz.startAyah} تا ${juz.endSurahName} ${juz.endSurahNumber}:${juz.endAyah})",
                                                style = urduCompactStyle(11f, FontWeight.Normal),
                                                color = Color(0xFF475569),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${juz.nameArabic} ${JuzDataset.toArabicNumerals(juz.number)}",
                                            style = mushafArabicStyle(15.5f),
                                            color = Color(0xFF0284C7),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Surface(
                                                onClick = {
                                                    showParaPickerSheet = false
                                                    jumpToPara(juz.number, openInContinuousMode = false)
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF0284C7)
                                            ) {
                                                Text(
                                                    text = "مصحف ورق",
                                                    style = urduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = {
                                                    showParaPickerSheet = false
                                                    jumpToPara(juz.number, openInContinuousMode = true)
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                color = Emerald800
                                            ) {
                                                Text(
                                                    text = "مکمل پارہ",
                                                    style = urduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

        if (showSurahPickerSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSurahPickerSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.White,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, bottom = 4.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFCBD5E1))
                    )
                }
            ) {
                var surahQuery by remember { mutableStateOf("") }
                val filteredSurahs = remember(surahQuery) {
                    val q = surahQuery.trim().lowercase()
                    if (q.isEmpty()) SurahDataset.allSurahs
                    else SurahDataset.allSurahs.filter { s ->
                        s.number.toString() == q ||
                            s.nameEnglish.lowercase().contains(q) ||
                            s.nameArabic.contains(q) ||
                            s.translationEnglish.lowercase().contains(q)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "مکمل قرآنِ مجید کی ١١٤ سورتیں",
                                style = urduCompactStyle(16f, FontWeight.Bold),
                                color = Emerald900,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "الفاتحہ تا الناس • تمام ٦٢٣٦ آیات مع مصحف صفحہ نمبر",
                                style = urduCompactStyle(11.5f, FontWeight.Normal),
                                color = Color(0xFF475569),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF3C7),
                            border = BorderStroke(1.dp, Color(0xFFD97706))
                        ) {
                            Text(
                                text = "١١٤ سورتیں",
                                style = urduCompactStyle(10.5f, FontWeight.Bold),
                                color = Color(0xFFB45309),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = surahQuery,
                        onValueChange = { surahQuery = it },
                        placeholder = { Text("سورۃ تلاش کریں (1-114, Yasin, Rahman, Kahf...)", fontSize = 12.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp)
                    ) {
                        items(filteredSurahs, key = { it.number }) { surah ->
                            val startPage = JuzDataset.getStartPageForSurah(surah.number)
                            Surface(
                                onClick = {
                                    showSurahPickerSheet = false
                                    jumpToPage(startPage)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0284C7)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = JuzDataset.toArabicNumerals(surah.number),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${surah.number}. ${surah.nameEnglish} (${surah.translationEnglish})",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                ),
                                                color = Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "پارہ ${JuzDataset.toArabicNumerals(surah.juzStart)} • صفحہ ${JuzDataset.toArabicNumerals(startPage)} • ${JuzDataset.toArabicNumerals(surah.numberOfAyahs)} آیات",
                                                style = urduCompactStyle(11f, FontWeight.Normal),
                                                color = Color(0xFF0284C7),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        text = "سُورَةُ ${surah.nameArabic}",
                                        style = mushafArabicStyle(15.5f),
                                        color = Color(0xFF0F172A),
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

// =============================================================================================
// MASTER 30-PARAS & COMPLETE QURAN ADJUSTMENT TOP BAR (ULTRA-COMPACT, ZERO EXTRA SPACE)
// =============================================================================================
@Composable
private fun MasterThirtyParasTopBar(
    activeParaNumber: Int,
    currentJuzInfo: JuzInfo,
    currentPageNumber: Int,
    screenMode: QuranParaScreenMode,
    paraRibbonListState: androidx.compose.foundation.lazy.LazyListState,
    onNavigateBack: () -> Unit,
    onSelectMode: (QuranParaScreenMode) -> Unit,
    onSelectPara: (Int) -> Unit,
    onOpenParaPicker: () -> Unit,
    onOpenSurahPicker: () -> Unit,
    onOpenJumpDialog: () -> Unit
) {
    Surface(
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF072B19),
                            Color(0xFF0C4A6E)
                        )
                    )
                )
                .padding(top = 2.dp, bottom = 3.dp)
        ) {
            // Row 1: Back Arrow + Single-Line Non-Wrapping Mode Switcher + 114 Surahs & 30 Paras Quick Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onNavigateBack,
                    shape = RoundedCornerShape(7.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    border = BorderStroke(0.9.dp, Color(0xFFFFE082)),
                    modifier = Modifier.testTag("mushaf_master_back_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                val modes = listOf(
                    Triple(QuranParaScreenMode.MADINAH_QUICK_GRID_INDEX, "فہرست گرڈ (١١٤/٣٠)", "mode_quick_grid_index"),
                    Triple(QuranParaScreenMode.MUSHAF_15_LINE_PAGES, "مصحف ورق (PDF)", "mode_15_line_mushaf"),
                    Triple(QuranParaScreenMode.COMPLETE_PARA_CONTINUOUS, "مکمل پارہ", "mode_complete_para"),
                    Triple(QuranParaScreenMode.THIRTY_PARAS_AND_SURAHS, "٣٠ پارے تفصیل", "mode_30_paras_index")
                )
                modes.forEach { (mode, title, tag) ->
                    val isSelected = screenMode == mode
                    Surface(
                        onClick = { onSelectMode(mode) },
                        shape = RoundedCornerShape(7.dp),
                        color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            width = if (isSelected) 1.1.dp else 0.7.dp,
                            color = if (isSelected) Color(0xFFFFE082) else Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag(tag)
                    ) {
                        Text(
                            text = title,
                            style = urduCompactStyle(10.5f, FontWeight.Bold),
                            color = if (isSelected) Color(0xFF042F2E) else Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenSurahPicker,
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFFFFE082).copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, Color(0xFFFFE082)),
                    modifier = Modifier.testTag("open_114_surahs_sheet_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "١١٤ سورتیں",
                            style = urduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color(0xFFFFE082),
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Select Surah",
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenParaPicker,
                    shape = RoundedCornerShape(7.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, Color(0xFF7DD3FC)),
                    modifier = Modifier.testTag("open_30_paras_sheet_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "پارہ ${JuzDataset.toArabicNumerals(activeParaNumber)}/٣٠",
                            style = urduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Select Para",
                            tint = Color(0xFF7DD3FC),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Row 2: Horizontal Scrollable 30-Para Quick Selector Strip (پارہ ١ تا ٣٠)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyRow(
                    state = paraRibbonListState,
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("thirty_paras_horizontal_ribbon")
                ) {
                    items(JuzDataset.allJuz, key = { it.number }) { juz ->
                        val isSelected = juz.number == activeParaNumber
                        Surface(
                            onClick = { onSelectPara(juz.number) },
                            shape = RoundedCornerShape(7.dp),
                            color = if (isSelected) Color(0xFFFFE082) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(
                                width = if (isSelected) 1.1.dp else 0.6.dp,
                                color = if (isSelected) Color.White else Color(0xFF7DD3FC).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("para_ribbon_chip_${juz.number}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color(0xFF072B19) else Color(0xFF0284C7)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = JuzDataset.toArabicNumerals(juz.number),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text = juz.nameArabic,
                                    style = mushafArabicStyle(12f),
                                    color = if (isSelected) Color(0xFF072B19) else Color.White,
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

// =============================================================================================
// MODE 2: COMPLETE PARA CONTINUOUS READER (مکمل پارہ ایک ساتھ - تمام سورتیں اور آیات)
// Loads 100% of the Ayahs of the selected Para (1..30) across all Surahs in that Para!
// =============================================================================================
@Composable
private fun CompleteParaContinuousReaderContent(
    juzInfo: JuzInfo,
    urduTranslator: String,
    isPlayingAudio: Boolean,
    playingSurah: Int,
    playingAyah: Int,
    onPlayAyahAudio: (Ayah) -> Unit,
    onSelectPara: (Int) -> Unit,
    onOpenIn15LineMushaf: (Int) -> Unit,
    onOpenSurahTafsir: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember(context) { AppSettingsManager(context) }
    val liveSettings by settingsManager.settings.collectAsState()
    val mushafPreset = remember(liveSettings.mushafType) {
        resolveMushafStylePreset(liveSettings.mushafType)
    }
    val paperStyle = remember(liveSettings.mushafPaperId, mushafPreset.paperBgHex) {
        resolveMushafPaperStyle(liveSettings.mushafPaperId, mushafPreset.paperBgHex)
    }
    val irabBoost = remember(liveSettings.irabSpacingMode) {
        resolveIrabLineHeightBoost(liveSettings.irabSpacingMode)
    }
    val irabWordSpace = remember(liveSettings.irabSpacingMode) {
        when (liveSettings.irabSpacingMode) {
            "extra_clear" -> "   "
            "spacious" -> "  "
            else -> " "
        }
    }
    val effectiveArabicWeight = if (liveSettings.arabicBoldMode) FontWeight.Bold else FontWeight.Normal
    val effectiveFontSize = (liveSettings.arabicFontSize * mushafPreset.fontSizeScale).coerceIn(18f, 44f)
    val defaultArabicColor = Color(paperStyle.textHex)

    // "ArabicUrdu" = Arabic + Urdu Translation, "MushafOnly" = Pure Continuous Mushaf Block, "All" = Arabic + Urdu + English
    var displayMode by remember { mutableStateOf("ArabicUrdu") }

    val paraAyahs = remember(juzInfo.number, urduTranslator) {
        QuranOfflineDataLoader.getAyahsForJuz(juzInfo.number, urduTranslator)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(juzInfo.number) {
        listState.scrollToItem(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        // Sub-Header Control Bar for Complete Para Reader (Compact, Zero Extra Space)
        Surface(
            color = Color(0xFFE0F2FE),
            border = BorderStroke(0.8.dp, Color(0xFF7DD3FC)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(
                    "ArabicUrdu" to "عربی + منتخب ترجمہ",
                    "MushafOnly" to "صرف عربی مصحف",
                    "All" to "عربی + ترجمہ + EN"
                ).forEach { (mode, label) ->
                    val active = displayMode == mode
                    Surface(
                        onClick = { displayMode = mode },
                        shape = RoundedCornerShape(7.dp),
                        color = if (active) Color(0xFF0284C7) else Color.White,
                        border = BorderStroke(0.8.dp, Color(0xFF0284C7))
                    ) {
                        Text(
                            text = label,
                            style = urduCompactStyle(11f, FontWeight.Bold),
                            color = if (active) Color.White else Color(0xFF0C4A6E),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                        )
                    }
                }

                Surface(
                    onClick = { onOpenIn15LineMushaf(juzInfo.startPage) },
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFF072B19),
                    border = BorderStroke(0.8.dp, Color(0xFFFFE082))
                ) {
                    Text(
                        text = "صفحہ ${JuzDataset.toArabicNumerals(juzInfo.startPage)} مصحف ورق",
                        style = urduCompactStyle(10.5f, FontWeight.Bold),
                        color = Color(0xFFFFE082),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("complete_para_continuous_list")
        ) {
            // 1. Ornate Complete Para Header Card (Sleek Royal Illuminated Card — Zero Dots & Zero Extra Space)
            item(key = "para_header_${juzInfo.number}") {
                val cleanUrduParaName = remember(juzInfo.urduTitle) {
                    juzInfo.urduTitle.substringBefore("•").trim()
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, Color(0xFFFFE082)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF052E16),
                                        Color(0xFF073B22),
                                        Color(0xFF0C4A6E)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Row: Para Number Pill | Pure Arabic Ordinal | Page Range Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Color(0xFF0284C7),
                                border = BorderStroke(0.7.dp, Color(0xFF7DD3FC))
                            ) {
                                Text(
                                    text = "پارہ نمبر ${JuzDataset.toArabicNumerals(juzInfo.number)} / ٣٠",
                                    style = urduCompactStyle(11f, FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            Text(
                                text = "۞ ${juzInfo.arabicOrdinal} ۞",
                                style = mushafArabicStyle(15.5f, FontWeight.ExtraBold),
                                color = Color(0xFFFFE082)
                            )

                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.7.dp, Color(0xFF7DD3FC).copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "صفحہ ${JuzDataset.toArabicNumerals(juzInfo.startPage)} تا ${JuzDataset.toArabicNumerals(juzInfo.endPage)}",
                                    style = urduCompactStyle(11f, FontWeight.Bold),
                                    color = Color(0xFF7DD3FC),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Center Illuminated Title Banner: Pure Arabic Name + Urdu Title + English Transliteration (Each with its proper font!)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.24f),
                            border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = "PARA ${juzInfo.number} • ${juzInfo.nameTransliteration.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.5.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFF7DD3FC)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = cleanUrduParaName,
                                        style = urduCompactStyle(14.5f, FontWeight.Bold),
                                        color = Color.White
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = juzInfo.nameArabic,
                                        style = mushafArabicStyle(22f, FontWeight.ExtraBold),
                                        color = Color(0xFFFFE082)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFE082).copy(alpha = 0.2f))
                                            .border(1.dp, Color(0xFFFFE082), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = JuzDataset.toArabicNumerals(juzInfo.number),
                                            style = mushafArabicStyle(13.5f, FontWeight.ExtraBold),
                                            color = Color(0xFFFFE082)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Bottom Compact Metadata Strip: Start Surah | End Surah | Total Ayahs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "آغاز: ${juzInfo.startSurahName} (${juzInfo.startSurahNumber}:${juzInfo.startAyah})",
                                style = urduCompactStyle(11.5f, FontWeight.Normal),
                                color = Color(0xFFE2E8F0)
                            )
                            Text(
                                text = "✦",
                                fontSize = 10.sp,
                                color = Color(0xFFFFE082)
                            )
                            Text(
                                text = "اختتام: ${juzInfo.endSurahName} (${juzInfo.endSurahNumber}:${juzInfo.endAyah})",
                                style = urduCompactStyle(11.5f, FontWeight.Normal),
                                color = Color(0xFFE2E8F0)
                            )
                            Text(
                                text = "✦",
                                fontSize = 10.sp,
                                color = Color(0xFFFFE082)
                            )
                            Text(
                                text = "کل آیات: ${paraAyahs.size}",
                                style = urduCompactStyle(11.5f, FontWeight.Bold),
                                color = Color(0xFFFFE082)
                            )
                        }
                    }
                }
            }

            if (displayMode == "MushafOnly") {
                // Group ayahs by Surah and render each Surah section as a continuous Mushaf block with active script & paper
                val surahGroups = paraAyahs.groupBy { it.surahNumber }
                surahGroups.forEach { (surahNum, surahAyahs) ->
                    item(key = "mushaf_block_${juzInfo.number}_$surahNum") {
                        val surahMeta = SurahDataset.getSurahByNumber(surahNum)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(paperStyle.bgHex)),
                            border = BorderStroke(1.2.dp, Color(paperStyle.borderHex)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                WingedSurahCartoucheBanner(
                                    surahNumber = surahNum,
                                    surahNameArabic = surahMeta?.nameArabic ?: "سورة",
                                    ayahCount = surahMeta?.numberOfAyahs ?: surahAyahs.size,
                                    rukuCount = getEstimatedRukuCount(surahNum, surahMeta?.numberOfAyahs ?: surahAyahs.size),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                )

                                if (surahAyahs.first().ayahNumber == 1 && surahNum != 1 && surahNum != 9) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                                        style = mushafArabicStyle(
                                            fontSizeSp = (liveSettings.arabicFontSize * 0.8f).coerceIn(18f, 28f),
                                            fontWeight = effectiveArabicWeight,
                                            fontFamily = mushafPreset.fontFamily
                                        ),
                                        color = defaultArabicColor,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                val combinedArabic = remember(surahAyahs, mushafPreset.id, irabWordSpace) {
                                    surahAyahs.joinToString("  ") { ayah ->
                                        val clean = com.example.ui.theme.formatArabicTextForFont(ayah.textArabic.trim(), mushafPreset.fontFamily)
                                        val spaced = if (irabWordSpace == " ") clean else clean.replace(Regex("\\s+"), irabWordSpace)
                                        val marker = com.example.ui.theme.formatArabicVerseNumberForFont(ayah.ayahNumber, mushafPreset.fontFamily)
                                        "$spaced $marker"
                                    }
                                }
                                val annotatedCombined = remember(combinedArabic, liveSettings.tajweedColors, defaultArabicColor) {
                                    com.example.util.TajweedHighlighter.highlight(
                                        text = combinedArabic,
                                        enabled = liveSettings.tajweedColors,
                                        defaultTextColor = defaultArabicColor
                                    )
                                }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = annotatedCombined,
                                        style = TextStyle(
                                            fontFamily = mushafPreset.fontFamily,
                                            fontWeight = effectiveArabicWeight,
                                            fontSize = effectiveFontSize.sp,
                                            lineHeight = (effectiveFontSize * mushafPreset.lineHeightMultiplier * irabBoost).sp,
                                            textAlign = TextAlign.Justify,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = defaultArabicColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                surahAyahs.firstOrNull()?.let { onPlayAyahAudio(it) }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Render all Ayahs of the Para in exact order with Surah Banners whenever a new Surah begins!
                // itemsIndexed: the index is free, so no O(n) indexOf() and no deep equals() of whole
                // Ayah objects / the full para list as remember-keys on every recomposition while scrolling.
                itemsIndexed(
                    items = paraAyahs,
                    key = { _, it -> "${juzInfo.number}_${it.surahNumber}_${it.ayahNumber}" },
                    contentType = { _, _ -> "para_ayah" }
                ) { idx, ayah ->
                    val isFirstInParaForSurah =
                        idx == 0 || paraAyahs[idx - 1].surahNumber != ayah.surahNumber
                    val surahMeta = remember(ayah.surahNumber) {
                        SurahDataset.getSurahByNumber(ayah.surahNumber)
                    }
                    val isThisPlaying = isPlayingAudio &&
                        playingSurah == ayah.surahNumber &&
                        playingAyah == ayah.ayahNumber

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isFirstInParaForSurah) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(paperStyle.bgHex),
                                border = BorderStroke(1.1.dp, Color(paperStyle.borderHex)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    WingedSurahCartoucheBanner(
                                        surahNumber = ayah.surahNumber,
                                        surahNameArabic = surahMeta?.nameArabic ?: "سورة",
                                        ayahCount = surahMeta?.numberOfAyahs ?: 0,
                                        rukuCount = getEstimatedRukuCount(ayah.surahNumber, surahMeta?.numberOfAyahs ?: 10),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                    )
                                    if (ayah.ayahNumber == 1 && ayah.surahNumber != 1 && ayah.surahNumber != 9) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                                            style = mushafArabicStyle(
                                                fontSizeSp = (liveSettings.arabicFontSize * 0.78f).coerceIn(18f, 26f),
                                                fontWeight = effectiveArabicWeight,
                                                fontFamily = mushafPreset.fontFamily
                                            ),
                                            color = defaultArabicColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isThisPlaying) Color(0xFFFEF9C3) else Color(paperStyle.bgHex)
                            ),
                            border = BorderStroke(
                                width = if (isThisPlaying) 1.5.dp else 1.dp,
                                color = if (isThisPlaying) Color(0xFFD97706) else Color(paperStyle.borderHex).copy(alpha = 0.7f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                // Top Meta Row: Surah:Ayah | Page Number | Audio Recite | Tafsir
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(mushafPreset.accentColorHex)
                                        ) {
                                            Text(
                                                text = "${surahMeta?.nameEnglish ?: "Surah"} ${ayah.surahNumber}:${ayah.ayahNumber}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }

                                        Surface(
                                            onClick = { onOpenIn15LineMushaf(ayah.page) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFE0F2FE),
                                            border = BorderStroke(0.7.dp, Color(0xFF38BDF8))
                                        ) {
                                            Text(
                                                text = "صفحہ ${JuzDataset.toArabicNumerals(ayah.page)}",
                                                style = urduCompactStyle(10.5f, FontWeight.Bold),
                                                color = Color(0xFF0369A1),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }

                                    var showParaAyahWbwStudio by remember { mutableStateOf(false) }
                                    if (showParaAyahWbwStudio) {
                                        com.example.ui.components.WordByWordAudioStudioDialog(
                                            initialSurahNumber = ayah.surahNumber,
                                            initialAyahNumber = ayah.ayahNumber,
                                            onDismiss = { showParaAyahWbwStudio = false }
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = { showParaAyahWbwStudio = true },
                                            shape = RoundedCornerShape(7.dp),
                                            color = Color(0xFF065F46),
                                            border = BorderStroke(0.7.dp, Color(0xFFD4AF37))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = "Recite and Word by Word Audio",
                                                    tint = Color(0xFFFFE082),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "سنائیں / لفظی",
                                                    style = urduCompactStyle(10f, FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { onPlayAyahAudio(ayah) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = if (isThisPlaying) Color(0xFF059669) else Color(0xFFE0F2FE)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isThisPlaying) Icons.Filled.VolumeUp else Icons.Filled.PlayArrow,
                                                    contentDescription = "Play Ayah",
                                                    tint = if (isThisPlaying) Color.White else Color(0xFF0284C7),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "تلاوت",
                                                    style = urduCompactStyle(10.5f, FontWeight.Bold),
                                                    color = if (isThisPlaying) Color.White else Color(0xFF0369A1)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { onOpenSurahTafsir(ayah.surahNumber, ayah.ayahNumber) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = Color(0xFFFEF3C7),
                                            border = BorderStroke(0.7.dp, Color(0xFFD97706))
                                        ) {
                                            Text(
                                                text = "تفسیر",
                                                style = urduCompactStyle(10.5f, FontWeight.Bold),
                                                color = Color(0xFFB45309),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                val paraVerseWithMarker = remember(ayah.textArabic, ayah.ayahNumber, mushafPreset.id, irabWordSpace) {
                                    val clean = com.example.ui.theme.formatArabicTextForFont(ayah.textArabic.trim(), mushafPreset.fontFamily)
                                    val spaced = if (irabWordSpace == " ") clean else clean.replace(Regex("\\s+"), irabWordSpace)
                                    val marker = com.example.ui.theme.formatArabicVerseNumberForFont(ayah.ayahNumber, mushafPreset.fontFamily)
                                    if (spaced.endsWith("﴾")) spaced else "$spaced $marker"
                                }
                                val paraAnnotatedVerse = remember(paraVerseWithMarker, liveSettings.tajweedColors, defaultArabicColor) {
                                    com.example.util.TajweedHighlighter.highlight(
                                        text = paraVerseWithMarker,
                                        enabled = liveSettings.tajweedColors,
                                        defaultTextColor = defaultArabicColor
                                    )
                                }

                                // Arabic Verse Text (with active Mushaf font, size, bold weight, I'rab spacing, and Tajweed)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = paraAnnotatedVerse,
                                        style = TextStyle(
                                            fontFamily = mushafPreset.fontFamily,
                                            fontWeight = effectiveArabicWeight,
                                            fontSize = effectiveFontSize.sp,
                                            lineHeight = (effectiveFontSize * mushafPreset.lineHeightMultiplier * irabBoost).sp,
                                            textAlign = TextAlign.Right,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = defaultArabicColor,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                val isUrduKanzulSelected = urduTranslator.contains("Kanzul", ignoreCase = true) ||
                                    urduTranslator.contains("کنز", ignoreCase = true)
                                val activeParaTransText = remember(ayah.surahNumber, ayah.ayahNumber, ayah.translationUrdu, isUrduKanzulSelected) {
                                    com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
                                        ayah.surahNumber,
                                        ayah.ayahNumber,
                                        translator = if (isUrduKanzulSelected) "Kanzul Iman" else "Dinpuri",
                                        fallback = ayah.translationUrdu
                                    ).trim()
                                }
                                val activeParaLabel = if (isUrduKanzulSelected) {
                                    "اردو ترجمہ (کنزالایمان):"
                                } else {
                                    "براہوئی ترجمہ (مولانا محمد عمر دین پوریؒ):"
                                }

                                if ((displayMode == "ArabicUrdu" || displayMode == "All") && activeParaTransText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isUrduKanzulSelected) Color(0xFF8B6914).copy(alpha = 0.07f)
                                                else Color(0xFF0A4D2E).copy(alpha = 0.06f)
                                            )
                                            .padding(horizontal = 9.dp, vertical = 5.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = activeParaLabel,
                                            style = urduCompactStyle(12f, FontWeight.Bold),
                                            color = if (isUrduKanzulSelected) Color(0xFF8B6914) else Color(0xFF0A4D2E),
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = activeParaTransText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 15.sp,
                                                lineHeight = (15f * 1.6f).sp,
                                                textAlign = TextAlign.Right,
                                                textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            textAlign = TextAlign.Right,
                                            color = Color(0xFF0F172A),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (displayMode == "All" && ayah.translation.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = ayah.translation,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp
                                        ),
                                        color = Color(0xFF475569),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Prev / Next Para Navigation Footer
            item(key = "para_footer_${juzInfo.number}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (juzInfo.number > 1) {
                        OutlinedButton(
                            onClick = { onSelectPara(juzInfo.number - 1) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "⬅ پچھلا پارہ (${JuzDataset.toArabicNumerals(juzInfo.number - 1)})",
                                style = urduCompactStyle(12.5f, FontWeight.Bold)
                            )
                        }
                    }
                    if (juzInfo.number < 30) {
                        Button(
                            onClick = { onSelectPara(juzInfo.number + 1) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "اگلا پارہ (${JuzDataset.toArabicNumerals(juzInfo.number + 1)}) ➡",
                                style = urduCompactStyle(12.5f, FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================================
// ADVANCED LIQUID GLASS PAKISTANI MUSHAF VIEWER (ALL 604 PAGES & 30 PARAS)
// =============================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PakistaniMushafViewerContent(
    pagerState: androidx.compose.foundation.pager.PagerState,
    currentPageNumber: Int,
    currentJuzInfo: JuzInfo,
    pdfController: MadinahPdfController?,
    activePdfEdition: MushafPdfEdition,
    onSwitchPdfEdition: (MushafPdfEdition) -> Unit,
    isLoadingPdf: Boolean,
    useOriginalPdfMushaf: Boolean,
    onToggleOriginalPdfMushaf: () -> Unit,
    currentPdfPageIndex: Int,
    onPdfPageChanged: (Int, Int) -> Unit,
    isPageBookmarked: Boolean = false,
    bookmarkedPagesCount: Int = 0,
    onTogglePageBookmark: () -> Unit = {},
    onOpenBookmarkedPagesSheet: () -> Unit = {},
    showIlluminatedOpeningStyle: Boolean,
    onToggleIlluminatedStyle: () -> Unit,
    showPageTranslations: Boolean,
    onToggleTranslations: () -> Unit,
    urduTranslator: String,
    isPlayingAudio: Boolean,
    playingSurah: Int,
    playingAyah: Int,
    onPlayAyahAudio: (Ayah) -> Unit,
    onSwitchToQuickGridIndex: () -> Unit,
    onSwitchToParasList: () -> Unit,
    onSwitchToContinuousPara: () -> Unit,
    onOpenJumpDialog: () -> Unit,
    onOpenParaPicker: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onJumpToPara: (Int) -> Unit,
    onOpenWithTranslation: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit = {}
) {
    // 0 = Crisp White Mushaf Page (#FFFFFF) matching Taj Company / image_767a95ae.png,
    // 1 = Royal Cream (#FFFDF0), 2 = Eye-Care Mint (#F0FDF4), 3 = Night Mode (#14181D)
    var paperThemeIndex by remember { mutableIntStateOf(0) }
    var fontSizeScale by remember { mutableFloatStateOf(0.85f) }
    var isFullScreenReading by remember { mutableStateOf(false) }
    var translationTabMode by remember { mutableStateOf("Urdu") } // "Urdu", "WBW", "English", "Both"

    val context = LocalContext.current
    val settingsMgr = remember(context) { AppSettingsManager(context) }
    val liveSettings by AppSettingsManager.getSharedFlow(context).collectAsState()
    var isMushafStudioOpen by remember { mutableStateOf(false) }

    if (isMushafStudioOpen) {
        com.example.ui.components.AdvancedMushafPickerDialog(
            selectedMushafType = liveSettings.mushafType,
            arabicFontSize = liveSettings.arabicFontSize,
            showTajweed = liveSettings.tajweedColors,
            onSelect = { selectedMushaf ->
                settingsMgr.setMushafType(selectedMushaf)
            },
            onToggleTajweed = {
                settingsMgr.setTajweedColors(!liveSettings.tajweedColors)
            },
            onAdjustFontSize = { delta ->
                settingsMgr.setArabicFontSize((liveSettings.arabicFontSize + delta).coerceIn(18, 44))
            },
            onSetFontSize = { exactSize ->
                settingsMgr.setArabicFontSize(exactSize.coerceIn(18, 44))
            },
            onDismiss = { isMushafStudioOpen = false }
        )
    }

    var showSettingsSheet by remember { mutableStateOf(false) }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF0A2216),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مصحف کی ترتیبات و سہولیات",
                        style = urduCompactStyle(16f, FontWeight.Bold),
                        color = Color(0xFFFFE082)
                    )
                    IconButton(
                        onClick = { showSettingsSheet = false },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 1. Reading Mode Switcher (PDF 620 vs Satari)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "ریڈنگ موڈ (Reading Mode)",
                        style = urduCompactStyle(11f, FontWeight.Bold),
                        color = Color(0xFFD4AF37)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (!useOriginalPdfMushaf) onToggleOriginalPdfMushaf()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (useOriginalPdfMushaf) Color(0xFF047857) else Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(1.2.dp, if (useOriginalPdfMushaf) Color(0xFFFFD700) else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "📄 اصل PDF مدینہ مصحف",
                                    style = urduCompactStyle(12f, FontWeight.Bold),
                                    color = if (useOriginalPdfMushaf) Color(0xFFFFF8DC) else Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "٦٢٠ صفحات اصل طباعت",
                                    style = urduCompactStyle(9.5f, FontWeight.Normal),
                                    color = if (useOriginalPdfMushaf) Color(0xFFFFE082) else Color.White.copy(alpha = 0.5f)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (useOriginalPdfMushaf) onToggleOriginalPdfMushaf()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (!useOriginalPdfMushaf) Color(0xFF047857) else Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(1.2.dp, if (!useOriginalPdfMushaf) Color(0xFFFFD700) else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "📖 ۱۵ سطری پاکستانی مصحف",
                                    style = urduCompactStyle(12f, FontWeight.Bold),
                                    color = if (!useOriginalPdfMushaf) Color(0xFFFFF8DC) else Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "انٹرایکٹو ڈیجیٹل خطوط",
                                    style = urduCompactStyle(9.5f, FontWeight.Normal),
                                    color = if (!useOriginalPdfMushaf) Color(0xFFFFE082) else Color.White.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }

                // 2. 17 Fonts & Script Studio
                Surface(
                    onClick = {
                        showSettingsSheet = false
                        isMushafStudioOpen = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFB45309),
                    border = BorderStroke(1.2.dp, Color(0xFFFFD700)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Studio",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "🎨 ١٧ خطوط و مصحف اسٹوڈیو",
                                    style = urduCompactStyle(13f, FontWeight.Bold),
                                    color = Color(0xFFFFF8DC)
                                )
                                Text(
                                    text = "حفص، ۱۵ سطری، تاج کمپنی، نستعلیق، تجوید کلرز تبدیل کریں",
                                    style = urduCompactStyle(9.5f, FontWeight.Normal),
                                    color = Color(0xFFFFE082).copy(alpha = 0.85f)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open",
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 3. Arabic Font Zoom (A- / A+)
                if (!useOriginalPdfMushaf) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "حجمِ خط اور زوم (Font Size Zoom)",
                            style = urduCompactStyle(11f, FontWeight.Bold),
                            color = Color(0xFFD4AF37)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    fontSizeScale = (fontSizeScale - 0.05f).coerceAtLeast(0.70f)
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.15f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mushaf_zoom_out_btn")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("A- (چھوٹا کریں)", style = urduCompactStyle(11f, FontWeight.Bold), color = Color.White)
                                }
                            }

                            Text(
                                text = "${((fontSizeScale * 100f) + 0.5f).toInt()}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFFFE082)
                            )

                            Surface(
                                onClick = {
                                    fontSizeScale = (fontSizeScale + 0.05f).coerceAtMost(1.32f)
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.15f),
                                border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mushaf_zoom_in_btn")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("A+ (بڑا کریں)", style = urduCompactStyle(11f, FontWeight.Bold), color = Color(0xFFFFE082))
                                }
                            }

                            Surface(
                                onClick = { fontSizeScale = 0.85f },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = "ری سیٹ",
                                    style = urduCompactStyle(10f, FontWeight.Normal),
                                    color = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Paper Theme & Eye Care
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "ورق کا رنگ اور آئی کیئر موڈ (Paper Theme)",
                        style = urduCompactStyle(11f, FontWeight.Bold),
                        color = Color(0xFFD4AF37)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val papers = listOf(
                            Triple(0, "آسمانی", MadinahSkyBluePageBg),
                            Triple(1, "کریمی", Color(0xFFFEF3C7)),
                            Triple(2, "سبز منٹ", Color(0xFFD1FAE5)),
                            Triple(3, "نائٹ موڈ", Color(0xFF334155))
                        )
                        papers.forEach { (pIdx, pName, pColor) ->
                            val isSelected = paperThemeIndex == pIdx
                            Surface(
                                onClick = { paperThemeIndex = pIdx },
                                shape = RoundedCornerShape(10.dp),
                                color = pColor,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 0.8.dp,
                                    color = if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mushaf_paper_theme_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isSelected) "$pName ✓" else pName,
                                        style = urduCompactStyle(10.5f, FontWeight.Bold),
                                        color = if (pIdx == 3) Color.White else Color(0xFF1E293B)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Reading Tools Grid (Tilawat, Bookmark, Translation, Fullscreen, 30 Paras)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "قرآنی سہولیات (Quick Actions)",
                        style = urduCompactStyle(11f, FontWeight.Bold),
                        color = Color(0xFFD4AF37)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Tilawat
                        Surface(
                            onClick = {
                                val pageAyahs = QuranOfflineDataLoader.getAyahsForPage(currentPageNumber, urduTranslator)
                                if (pageAyahs.isNotEmpty()) {
                                    onPlayAyahAudio(pageAyahs.first())
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPlayingAudio) Color(0xFF059669) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (isPlayingAudio) Color(0xFFFFE082) else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mushaf_play_page_audio")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Filled.VolumeUp else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isPlayingAudio) Color.White else Color(0xFFFFE082),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isPlayingAudio) "جاری تلاوت..." else "تلاوت سنیں",
                                    style = urduCompactStyle(10f, FontWeight.Bold),
                                    color = if (isPlayingAudio) Color.White else Color(0xFFFFE082),
                                    maxLines = 1
                                )
                            }
                        }

                        // Bookmark
                        Surface(
                            onClick = onTogglePageBookmark,
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPageBookmarked) Color(0xFFD97706) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (isPageBookmarked) Color(0xFFFFE082) else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mushaf_page_bookmark_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPageBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (isPageBookmarked) Color.White else Color(0xFFFFE082),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isPageBookmarked) "محفوظ شدہ ✓" else "محفوظ کریں",
                                    style = urduCompactStyle(10f, FontWeight.Bold),
                                    color = if (isPageBookmarked) Color.White else Color(0xFFFFE082),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Translation Drawer
                        Surface(
                            onClick = {
                                showSettingsSheet = false
                                onToggleTranslations()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (showPageTranslations) Color(0xFF0284C7) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (showPageTranslations) Color(0xFFFFE082) else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mushaf_toggle_translation_drawer")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = if (showPageTranslations) Color.White else Color(0xFFFFE082),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "ترجمہ و تفسیر ڈراور",
                                    style = urduCompactStyle(10f, FontWeight.Bold),
                                    color = if (showPageTranslations) Color.White else Color(0xFFFFE082),
                                    maxLines = 1
                                )
                            }
                        }

                        // 30 Paras List
                        Surface(
                            onClick = {
                                showSettingsSheet = false
                                onSwitchToParasList()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFD4AF37),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mushaf_open_index_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "٣٠ پارے کی فہرست",
                                    style = urduCompactStyle(10f, FontWeight.Bold),
                                    color = Color(0xFF1E293B),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    BackHandler(enabled = isFullScreenReading || showPageTranslations) {
        if (isFullScreenReading) {
            isFullScreenReading = false
        } else if (showPageTranslations) {
            onToggleTranslations()
        }
    }

    val paperBgColor = when (paperThemeIndex) {
        0 -> if (currentPageNumber % 2 == 1) MadinahSkyBluePageBg else MadinahWarmYellowPageBg
        1 -> Color(0xFFFFFDF0)
        2 -> Color(0xFFF0FDF4)
        3 -> Color(0xFF14181D)
        else -> MadinahSkyBluePageBg
    }

    val pageProgressFraction = (currentPageNumber.toFloat() / 604f).coerceIn(0.005f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBgColor)
    ) {
        // -------------------------------------------------------------------------
        // UNIFIED COMPACT ROYAL EMERALD & GOLD CONTROL BAR (SINGLE SLEEK TIER)
        // -------------------------------------------------------------------------
        AnimatedVisibility(
            visible = !isFullScreenReading,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                color = Color.Transparent,
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0D2818),
                                    Color(0xFF143D26),
                                    Color(0xFF092013)
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Back button + Settings + Index ("فہرست") + Fullscreen
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            // Back Button
                            Surface(
                                onClick = onNavigateBack,
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .size(25.dp)
                                    .testTag("mushaf_viewer_back_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            // Settings / Tools Button (Warm Amber with Gold Border - Left side!)
                            Surface(
                                onClick = { showSettingsSheet = true },
                                shape = RoundedCornerShape(7.dp),
                                color = Color(0xFFB45309),
                                border = BorderStroke(1.2.dp, Color(0xFFFFD700)),
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("mushaf_open_studio_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "Mushaf Settings & Tools",
                                        tint = Color(0xFFFFF8DC),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // Quick Index ("فہرست" - Left side!)
                            Surface(
                                onClick = onSwitchToQuickGridIndex,
                                shape = RoundedCornerShape(7.dp),
                                color = Color(0xFFD4AF37),
                                border = BorderStroke(0.8.dp, Color(0xFFFFF8DC)),
                                modifier = Modifier.testTag("mushaf_open_quick_grid_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridView,
                                        contentDescription = "Grid Index",
                                        tint = Color(0xFF1E293B),
                                        modifier = Modifier.size(10.5.dp)
                                    )
                                    Text(
                                        text = "فہرست",
                                        style = urduCompactStyle(9f, FontWeight.Bold),
                                        color = Color(0xFF1E293B),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Fullscreen Toggle (Left side!)
                            Surface(
                                onClick = { isFullScreenReading = true },
                                shape = RoundedCornerShape(7.dp),
                                color = Color(0xFF042013),
                                border = BorderStroke(0.9.dp, Color(0xFFD4AF37).copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("mushaf_fullscreen_pill")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        // Center: Mode Switcher [ PDF | سطری ]
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color(0xFF041B10),
                            border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.8f)),
                            modifier = Modifier.testTag("mushaf_select_mobile_620_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(1.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // PDF Tab
                                Surface(
                                    onClick = {
                                        if (!useOriginalPdfMushaf) onToggleOriginalPdfMushaf()
                                    },
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (useOriginalPdfMushaf) Color(0xFF047857) else Color.Transparent,
                                    border = if (useOriginalPdfMushaf) BorderStroke(0.8.dp, Color(0xFFFFE082)) else null
                                ) {
                                    Text(
                                        text = "PDF",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = if (useOriginalPdfMushaf) Color(0xFFFFF8DC) else Color.White.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }

                                // Satari Tab
                                Surface(
                                    onClick = {
                                        if (useOriginalPdfMushaf) onToggleOriginalPdfMushaf()
                                    },
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (!useOriginalPdfMushaf) Color(0xFF047857) else Color.Transparent,
                                    border = if (!useOriginalPdfMushaf) BorderStroke(0.8.dp, Color(0xFFFFE082)) else null
                                ) {
                                    Text(
                                        text = "سطری",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = if (!useOriginalPdfMushaf) Color(0xFFFFF8DC) else Color.White.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }
                        }

                        // Right: Page navigation (< 1/604 >) & Para pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            // Next page chevron
                            IconButton(
                                onClick = { onJumpToPage((currentPageNumber + 1).coerceAtMost(604)) },
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("mushaf_next_page_arrow")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronLeft,
                                    contentDescription = "Next Page",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            // Page Number Pill (Click to Jump)
                            val isNonMushafPdfPage = useOriginalPdfMushaf &&
                                (currentPdfPageIndex == 0 || currentPdfPageIndex > 604)

                            Surface(
                                onClick = onOpenJumpDialog,
                                shape = RoundedCornerShape(5.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, Color(0xFFD4AF37).copy(alpha = 0.8f)),
                                modifier = Modifier.testTag("mushaf_page_box")
                            ) {
                                Text(
                                    text = if (isNonMushafPdfPage) {
                                        "P.${currentPdfPageIndex + 1}"
                                    } else {
                                        "${JuzDataset.toArabicNumerals(currentPageNumber)}/۶۰۴"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFFFF8DC),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            // Para badge pill (Click to pick Para)
                            Surface(
                                onClick = onOpenParaPicker,
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xFF047857),
                                border = BorderStroke(0.8.dp, Color(0xFFD4AF37)),
                                modifier = Modifier.testTag("mushaf_para_selector_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "پ ${JuzDataset.toArabicNumerals(currentJuzInfo.number)}",
                                        style = urduCompactStyle(9f, FontWeight.Bold),
                                        color = Color(0xFFFFF8DC),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Select Para",
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(9.dp)
                                    )
                                }
                            }

                            // Prev page chevron
                            IconButton(
                                onClick = { onJumpToPage((currentPageNumber - 1).coerceAtLeast(1)) },
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("mushaf_prev_page_arrow")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Previous Page",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Gold Progress Ribbon
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(Color(0xFF2E290A))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(pageProgressFraction)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFFDE047), Color(0xFFD4AF37), Color(0xFF10B981))
                                    )
                                )
                        )
                    }
                }
            }
        }

        // -------------------------------------------------------------------------
        // FULL-HEIGHT MUSHAF PAGE: ORIGINAL BUNDLED 620-PAGE PDF OR INTERACTIVE MUSHAF
        // -------------------------------------------------------------------------
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (useOriginalPdfMushaf && (pdfController != null || isLoadingPdf)) {
                OriginalMadinahPdfMushafViewer(
                    pdfController = pdfController,
                    activePdfEdition = activePdfEdition,
                    onSwitchPdfEdition = onSwitchPdfEdition,
                    isLoadingPdf = isLoadingPdf,
                    initialPdfPageIndex = currentPdfPageIndex,
                    nightMode = paperThemeIndex == 3,
                    isPageBookmarked = isPageBookmarked,
                    bookmarkedPagesCount = bookmarkedPagesCount,
                    onTogglePageBookmark = onTogglePageBookmark,
                    onOpenBookmarkedPagesSheet = onOpenBookmarkedPagesSheet,
                    isPlayingAudio = isPlayingAudio,
                    onTogglePageAudio = {
                        val pageAyahs = QuranOfflineDataLoader.getAyahsForPage(currentPageNumber, urduTranslator)
                        if (pageAyahs.isNotEmpty()) {
                            onPlayAyahAudio(pageAyahs.first())
                        }
                    },
                    onToggleTranslationDrawer = onToggleTranslations,
                    onPdfPageChanged = onPdfPageChanged,
                    onFallbackToInteractiveMushaf = onToggleOriginalPdfMushaf,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("physical_mushaf_pager")
                    ) { pageIdx ->
                        val pageNum = pageIdx + 1
                        val dynamicPageBg = when (paperThemeIndex) {
                            0 -> if (pageNum % 2 == 1) MadinahSkyBluePageBg else MadinahWarmYellowPageBg
                            else -> paperBgColor
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            PakistaniMushafPageDispatcher(
                                pageNumber = pageNum,
                                paperBgColor = dynamicPageBg,
                                showIlluminatedOpeningStyle = showIlluminatedOpeningStyle,
                                urduTranslator = urduTranslator,
                                isPlayingAudio = isPlayingAudio,
                                playingSurah = playingSurah,
                                playingAyah = playingAyah,
                                fontSizeScale = fontSizeScale,
                                onPlayAyahAudio = onPlayAyahAudio,
                                onOpenWithTranslation = onOpenWithTranslation,
                                onSwitchToFifteenLine = onToggleIlluminatedStyle,
                                onOpenQuickGridIndex = onSwitchToQuickGridIndex
                            )
                        }
                    }
                }
            }

            // Floating buttons to navigate back or exit full-screen reading mode
            if (isFullScreenReading) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onNavigateBack,
                        shape = CircleShape,
                        color = Color(0xFF19381F).copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { isFullScreenReading = false },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF3E380F).copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FullscreenExit,
                                contentDescription = "Exit Fullscreen",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "صفحہ ${JuzDataset.toArabicNumerals(currentPageNumber)} • عام موڈ",
                                style = urduCompactStyle(10.5f, FontWeight.Bold),
                                color = Color(0xFFFFF8DC)
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------------------
        // ADVANCED TRANSLATION & AYAH STUDY DRAWER (WHEN TOGGLED)
        // -------------------------------------------------------------------------
        AnimatedVisibility(
            visible = showPageTranslations,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val pageAyahs = remember(currentPageNumber, urduTranslator) {
                QuranOfflineDataLoader.getAyahsForPage(currentPageNumber, urduTranslator)
            }
            Surface(
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, Color(0xFFA39836)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFFFFDF4), Color(0xFFF6EFD2))
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF5A5218))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "مطالعہ صفحہ ${JuzDataset.toArabicNumerals(currentPageNumber)}",
                                style = urduCompactStyle(12f, FontWeight.Bold),
                                color = Color(0xFFFFE082)
                            )
                            listOf(
                                "Urdu" to "منتخب ترجمہ",
                                "WBW" to "لفظ بہ لفظ",
                                "English" to "EN",
                                "Both" to "سب"
                            ).forEach { (mode, title) ->
                                val selected = translationTabMode == mode
                                Surface(
                                    onClick = { translationTabMode = mode },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) Color(0xFFD4AF37) else Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.6.dp, Color(0xFFD4AF37))
                                ) {
                                    Text(
                                        text = title,
                                        color = if (selected) Color(0xFF1E293B) else Color.White,
                                        style = urduCompactStyle(9.5f, FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onToggleTranslations,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Translation",
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(pageAyahs, key = { "${it.surahNumber}_${it.ayahNumber}" }) { ayah ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(0.8.dp, Color(0xFFD4AF37).copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable { onOpenWithTranslation(ayah.surahNumber, ayah.ayahNumber) }
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    var showSheetWbwStudio by remember { mutableStateOf(false) }
                                    if (showSheetWbwStudio) {
                                        com.example.ui.components.WordByWordAudioStudioDialog(
                                            initialSurahNumber = ayah.surahNumber,
                                            initialAyahNumber = ayah.ayahNumber,
                                            onDismiss = { showSheetWbwStudio = false }
                                        )
                                    }
                                    val surahTitle = SurahDataset.getSurahByNumber(ayah.surahNumber)?.nameEnglish ?: "Surah ${ayah.surahNumber}"
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$surahTitle ${ayah.surahNumber}:${ayah.ayahNumber}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFF5A5218)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            onClick = { onPlayAyahAudio(ayah) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFFEF9C3),
                                            border = BorderStroke(0.6.dp, Color(0xFFA39836))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.VolumeUp,
                                                    contentDescription = "Recite Ayah",
                                                    tint = Color(0xFF5A5218),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "تلاوت",
                                                    style = urduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color(0xFF5A5218)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Surface(
                                            onClick = { showSheetWbwStudio = true },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF065F46),
                                            border = BorderStroke(0.6.dp, Color(0xFFD4AF37))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = "Word by Word Studio",
                                                    tint = Color(0xFFFFE082),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "سنائیں / لفظی آڈیو",
                                                    style = urduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "مکمل تفسیر ⬅",
                                        style = urduCompactStyle(10.5f, FontWeight.Bold),
                                        color = Color(0xFF047857)
                                    )
                                }

                                if (translationTabMode == "WBW") {
                                    var showChipWbwStudio by remember { mutableStateOf(false) }
                                    if (showChipWbwStudio) {
                                        com.example.ui.components.WordByWordAudioStudioDialog(
                                            initialSurahNumber = ayah.surahNumber,
                                            initialAyahNumber = ayah.ayahNumber,
                                            onDismiss = { showChipWbwStudio = false }
                                        )
                                    }
                                    val wordItems by produceState(
                                        initialValue = remember(ayah.surahNumber, ayah.ayahNumber) {
                                            QuranWordByWordEngine.peekWordMeanings(ayah.surahNumber, ayah.ayahNumber) ?: emptyList()
                                        },
                                        ayah.surahNumber,
                                        ayah.ayahNumber
                                    ) {
                                        if (value.isEmpty()) {
                                            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                QuranWordByWordEngine.getWordMeanings(
                                                    surahNumber = ayah.surahNumber,
                                                    ayahNumber = ayah.ayahNumber,
                                                    arabicText = ayah.textArabic,
                                                    urduTranslation = ayah.translationUrdu,
                                                    englishTranslation = ayah.translation
                                                )
                                            }
                                        }
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            wordItems.forEach { wbw ->
                                                Surface(
                                                    onClick = { showChipWbwStudio = true },
                                                    shape = RoundedCornerShape(7.dp),
                                                    color = Color(0xFFF8FAFC),
                                                    border = BorderStroke(0.7.dp, Color(0xFFCBD5E1))
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        Text(
                                                            text = wbw.arabic,
                                                            style = mushafArabicStyle(15f, FontWeight.Bold),
                                                            color = Color(0xFF072B19)
                                                        )
                                                        Text(
                                                            text = wbw.urdu,
                                                            style = urduCompactStyle(11f, FontWeight.Normal),
                                                            color = Color(0xFF1E293B)
                                                        )
                                                        if (wbw.english.isNotBlank()) {
                                                            Text(
                                                                text = "(${wbw.english})",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = 9.5.sp,
                                                                    lineHeight = 12.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    textDirection = androidx.compose.ui.text.style.TextDirection.Ltr
                                                                ),
                                                                color = Color(0xFF047857),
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

                                val isUrduKanzulSelected = urduTranslator.contains("Kanzul", ignoreCase = true) ||
                                    urduTranslator.contains("کنز", ignoreCase = true)
                                val activeSheetTransText = remember(ayah.surahNumber, ayah.ayahNumber, ayah.translationUrdu, isUrduKanzulSelected) {
                                    com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
                                        ayah.surahNumber,
                                        ayah.ayahNumber,
                                        translator = if (isUrduKanzulSelected) "Kanzul Iman" else "Dinpuri",
                                        fallback = ayah.translationUrdu
                                    ).trim()
                                }
                                val activeSheetLabel = if (isUrduKanzulSelected) {
                                    "اردو ترجمہ (کنزالایمان):"
                                } else {
                                    "براہوئی ترجمہ (مولانا محمد عمر دین پوریؒ):"
                                }

                                if ((translationTabMode == "Urdu" || translationTabMode == "Both") && activeSheetTransText.isNotBlank()) {
                                    Text(
                                        text = "$activeSheetLabel $activeSheetTransText",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 15.sp,
                                            lineHeight = (15f * 1.55f).sp,
                                            textAlign = TextAlign.Right,
                                            textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        textAlign = TextAlign.Right,
                                        color = if (isUrduKanzulSelected) Color(0xFF1E293B) else Color(0xFF0A4D2E),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp)
                                    )
                                }

                                if ((translationTabMode == "English" || translationTabMode == "Both") && ayah.translation.isNotBlank()) {
                                    Text(
                                        text = ayah.translation,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        ),
                                        color = Color(0xFF475569),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 2.dp)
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

// =============================================================================================
// DISPATCHER: CHOOSES ILLUMINATED ARCHED OPENING PAGE (SURAH AL-FATIHA & SURAH AL-BAQARAH)
// VS STANDARD 15-LINE RULED MUSHAF PAGE (PAGES 3..604 ACROSS ALL 30 PARAS)
// =============================================================================================
@Composable
private fun PakistaniMushafPageDispatcher(
    pageNumber: Int,
    paperBgColor: Color = Color(0xFFFFFDF7),
    showIlluminatedOpeningStyle: Boolean,
    urduTranslator: String,
    isPlayingAudio: Boolean,
    playingSurah: Int,
    playingAyah: Int,
    fontSizeScale: Float = 0.85f,
    onPlayAyahAudio: (Ayah) -> Unit,
    onOpenWithTranslation: (Int, Int) -> Unit,
    onSwitchToFifteenLine: () -> Unit,
    onOpenQuickGridIndex: () -> Unit = {}
) {
    val ayahs by produceState(
        initialValue = remember(pageNumber, urduTranslator) {
            QuranOfflineDataLoader.peekAyahsForPage(pageNumber, urduTranslator) ?: emptyList()
        },
        pageNumber,
        urduTranslator
    ) {
        if (value.isEmpty()) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                QuranOfflineDataLoader.getAyahsForPage(pageNumber, urduTranslator)
            }
        }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (pageNumber < 604) QuranOfflineDataLoader.getAyahsForPage(pageNumber + 1, urduTranslator)
            if (pageNumber > 1) QuranOfflineDataLoader.getAyahsForPage(pageNumber - 1, urduTranslator)
        }
    }
    val juzInfo = remember(pageNumber) {
        JuzDataset.getJuzForPage(pageNumber)
    }
    // In the authentic Madinah Mobile Mushaf PDF (`_______________1__29f0b4b6.pdf`),
    // Pages 1 & 2 (Al-Fatiha and Al-Baqarah 1-5) use the full-page Illuminated Mihrab Arch,
    // while Pages 3..604 across all 30 Paras use the 15-Line Olive-Gold Frame with inline Para & Surah banners.
    val isParaOpeningPage = pageNumber == 1 || pageNumber == 2

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBgColor)
    ) {
        if (isParaOpeningPage && showIlluminatedOpeningStyle) {
            PakistaniIlluminatedOpeningPage(
                pageNumber = pageNumber,
                paperBgColor = paperBgColor,
                juzInfo = juzInfo,
                ayahs = ayahs,
                fontSizeScale = fontSizeScale,
                onPlayAyahAudio = onPlayAyahAudio,
                onOpenWithTranslation = onOpenWithTranslation,
                onSwitchToFifteenLine = onSwitchToFifteenLine,
                onOpenQuickGridIndex = onOpenQuickGridIndex
            )
        } else {
            PakistaniFifteenLineRuledPage(
                pageNumber = pageNumber,
                paperBgColor = paperBgColor,
                juzInfo = juzInfo,
                ayahs = ayahs,
                isPlayingAudio = isPlayingAudio,
                playingSurah = playingSurah,
                playingAyah = playingAyah,
                fontSizeScale = fontSizeScale,
                onPlayAyahAudio = onPlayAyahAudio,
                onOpenWithTranslation = onOpenWithTranslation,
                onOpenQuickGridIndex = onOpenQuickGridIndex
            )
        }
    }
}

private fun stripLeadingBismillah(text: String): String {
    val trimmed = text.trim()
    val prefixes = listOf(
        "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
        "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيمِ",
        "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ",
        "بِسْمِ ٱللَّهِ ٱلرَّحْمٰنِ ٱلرَّحِيمِ",
        "بسم الله الرحمن الرحيم"
    )
    for (p in prefixes) {
        if (trimmed.startsWith(p)) {
            return trimmed.removePrefix(p).trim()
        }
    }
    return trimmed
}

@Composable
private fun MadinahPdfTopHeaderTabs(
    surahHeaderTitle: String,
    juzNumber: Int,
    onOpenIndex: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenIndex() }
            .padding(horizontal = 6.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = Color(0xFFDFDC9E),
            border = BorderStroke(0.8.dp, Color(0xFF7B7022))
        ) {
            Text(
                text = surahHeaderTitle,
                style = mushafArabicStyle(12f, FontWeight.Bold),
                color = Color(0xFF3E380F),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(5.dp),
            color = Color(0xFF5A5218),
            border = BorderStroke(0.8.dp, Color(0xFFD4AF37))
        ) {
            Text(
                text = "الفهرس",
                style = mushafArabicStyle(11f, FontWeight.Bold),
                color = Color(0xFFFFE082),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(5.dp),
            color = Color(0xFFDFDC9E),
            border = BorderStroke(0.8.dp, Color(0xFF7B7022))
        ) {
            Text(
                text = "الجزء ${JuzDataset.toArabicNumerals(juzNumber)}",
                style = mushafArabicStyle(12f, FontWeight.Bold),
                color = Color(0xFF3E380F),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun MadinahBottomPageMedallion(pageNumber: Int) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFFEF9C3),
        border = BorderStroke(1.dp, Color(0xFF8B7D2B)),
        modifier = Modifier.padding(vertical = 1.dp)
    ) {
        Text(
            text = JuzDataset.toArabicNumerals(pageNumber),
            style = mushafArabicStyle(12.5f, FontWeight.ExtraBold),
            color = Color(0xFF3E380F),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp)
        )
    }
}

// =============================================================================================
// LAYOUT A: ILLUMINATED OPENING PAGE (PAGES 1 & 2 OF THE MADINAH MOBILE MUSHAF PDF)
// Matches the user's attached PDF `القرآن الكريم للجوالات` (`_______________1__29f0b4b6.pdf`):
// - Top Olive-Gold & Emerald Tab Bar (`الفهرس` | `سورة البقرة / سورة الفاتحة` | `الجزء ١`)
// - Rich Gold & Emerald Arabesque Illuminated Outer Frame
// =============================================================================================
// =============================================================================================
// LAYOUT A: ILLUMINATED OPENING PAGE (PAGES 1 & 2 OF THE MADINAH MOBILE MUSHAF PDF)
// Matches the user's attached PDF `القرآن الكريم للجوالات` (`_______________1__29f0b4b6.pdf`):
// - Top Olive-Gold & Emerald Tab Bar (`الفهرس` | `سورة البقرة / سورة الفاتحة` | `الجزء ١`)
// - Rich Gold & Emerald Arabesque Illuminated Outer Frame
// - Winged Surah Cartouche Banner (`آياتها ٧` | `سُورَةُ الْفَاتِحَةِ` | `ترتيبها ١`)
// - Central Illuminated Medallion containing 6 spacious centered Uthmanic/Taj Company lines
// - Bottom Gold Page Number Medallion (`١` / `٢`)
// =============================================================================================
@Composable
private fun PakistaniIlluminatedOpeningPage(
    pageNumber: Int,
    paperBgColor: Color = Color(0xFFF2FAFD),
    juzInfo: JuzInfo,
    ayahs: List<Ayah>,
    fontSizeScale: Float = 0.85f,
    onPlayAyahAudio: (Ayah) -> Unit,
    onOpenWithTranslation: (Int, Int) -> Unit,
    onSwitchToFifteenLine: () -> Unit,
    onOpenQuickGridIndex: () -> Unit = {}
) {
    val isFatiha = pageNumber == 1
    val surahNum = if (isFatiha) 1 else 2
    val surahTitleArabic = if (isFatiha) "الْفَاتِحَةِ" else "الْبَقَرَةِ"
    val surahTabTitle = if (isFatiha) "سورة الفاتحة" else "سورة البقرة"
    val ayahCount = if (isFatiha) 7 else 286
    val rukuCount = if (isFatiha) 1 else 40

    val openingLines: List<List<MushafToken>> = remember(pageNumber, ayahs) {
        val defaultAyah = ayahs.firstOrNull() ?: Ayah(surahNum, 1, "", "", "", "", 1, pageNumber)
        fun ayahRef(num: Int): Ayah = ayahs.find { it.ayahNumber == num } ?: defaultAyah

        if (isFatiha) {
            listOf(
                listOf(
                    MushafToken.Word("بِسْمِ", ayahRef(1)),
                    MushafToken.Word("اللّٰهِ", ayahRef(1)),
                    MushafToken.Word("الرَّحْمٰنِ", ayahRef(1)),
                    MushafToken.Word("الرَّحِيْمِ", ayahRef(1)),
                    MushafToken.VerseEnd(1, ayahRef(1))
                ),
                listOf(
                    MushafToken.Word("اَلْحَمْدُ", ayahRef(2)),
                    MushafToken.Word("لِلّٰهِ", ayahRef(2)),
                    MushafToken.Word("رَبِّ", ayahRef(2)),
                    MushafToken.Word("الْعٰلَمِيْنَ", ayahRef(2)),
                    MushafToken.VerseEnd(2, ayahRef(2)),
                    MushafToken.Word("الرَّحْمٰنِ", ayahRef(3)),
                    MushafToken.Word("الرَّحِيْمِ", ayahRef(3)),
                    MushafToken.VerseEnd(3, ayahRef(3))
                ),
                listOf(
                    MushafToken.Word("مٰلِكِ", ayahRef(4)),
                    MushafToken.Word("يَوْمِ", ayahRef(4)),
                    MushafToken.Word("الدِّيْنِ", ayahRef(4)),
                    MushafToken.VerseEnd(4, ayahRef(4)),
                    MushafToken.Word("اِيَّاكَ", ayahRef(5)),
                    MushafToken.Word("نَعْبُدُ", ayahRef(5)),
                    MushafToken.Word("وَاِيَّاكَ", ayahRef(5)),
                    MushafToken.Word("نَسْتَعِيْنُ", ayahRef(5)),
                    MushafToken.VerseEnd(5, ayahRef(5))
                ),
                listOf(
                    MushafToken.Word("اِهْدِنَا", ayahRef(6)),
                    MushafToken.Word("الصِّرَاطَ", ayahRef(6)),
                    MushafToken.Word("الْمُسْتَقِيْمَ", ayahRef(6)),
                    MushafToken.VerseEnd(6, ayahRef(6)),
                    MushafToken.Word("صِرَاطَ", ayahRef(7)),
                    MushafToken.Word("الَّذِيْنَ", ayahRef(7))
                ),
                listOf(
                    MushafToken.Word("اَنْعَمْتَ", ayahRef(7)),
                    MushafToken.Word("عَلَيْهِمْ", ayahRef(7)),
                    MushafToken.Word("غَيْرِ", ayahRef(7)),
                    MushafToken.Word("الْمَغْضُوْبِ", ayahRef(7)),
                    MushafToken.Word("عَلَيْهِمْ", ayahRef(7))
                ),
                listOf(
                    MushafToken.Word("وَلَا", ayahRef(7)),
                    MushafToken.Word("الضَّآلِّيْنَ", ayahRef(7)),
                    MushafToken.VerseEnd(7, ayahRef(7))
                )
            )
        } else {
            listOf(
                listOf(
                    MushafToken.Word("بِسْمِ", ayahRef(1)),
                    MushafToken.Word("اللّٰهِ", ayahRef(1)),
                    MushafToken.Word("الرَّحْمٰنِ", ayahRef(1)),
                    MushafToken.Word("الرَّحِيْمِ", ayahRef(1))
                ),
                listOf(
                    MushafToken.Word("الٓمّٓ", ayahRef(1)),
                    MushafToken.VerseEnd(1, ayahRef(1)),
                    MushafToken.Word("ذٰلِكَ", ayahRef(2)),
                    MushafToken.Word("الْكِتٰبُ", ayahRef(2)),
                    MushafToken.Word("لَا", ayahRef(2)),
                    MushafToken.Word("رَيْبَ", ayahRef(2)),
                    MushafToken.Word("فِيْهِ", ayahRef(2)),
                    MushafToken.Word("هُدًى", ayahRef(2)),
                    MushafToken.Word("لِّلْمُتَّقِيْنَ", ayahRef(2)),
                    MushafToken.VerseEnd(2, ayahRef(2))
                ),
                listOf(
                    MushafToken.Word("الَّذِيْنَ", ayahRef(3)),
                    MushafToken.Word("يُؤْمِنُوْنَ", ayahRef(3)),
                    MushafToken.Word("بِالْغَيْبِ", ayahRef(3)),
                    MushafToken.Word("وَيُقِيْمُوْنَ", ayahRef(3)),
                    MushafToken.Word("الصَّلٰوةَ", ayahRef(3)),
                    MushafToken.Word("وَمِمَّا", ayahRef(3)),
                    MushafToken.Word("رَزَقْنٰهُمْ", ayahRef(3))
                ),
                listOf(
                    MushafToken.Word("يُنْفِقُوْنَ", ayahRef(3)),
                    MushafToken.VerseEnd(3, ayahRef(3)),
                    MushafToken.Word("وَالَّذِيْنَ", ayahRef(4)),
                    MushafToken.Word("يُؤْمِنُوْنَ", ayahRef(4)),
                    MushafToken.Word("بِمَآ", ayahRef(4)),
                    MushafToken.Word("اُنْزِلَ", ayahRef(4)),
                    MushafToken.Word("اِلَيْكَ", ayahRef(4))
                ),
                listOf(
                    MushafToken.Word("وَمَآ", ayahRef(4)),
                    MushafToken.Word("اُنْزِلَ", ayahRef(4)),
                    MushafToken.Word("مِنْ", ayahRef(4)),
                    MushafToken.Word("قَبْلِكَ", ayahRef(4)),
                    MushafToken.Word("وَبِالْاٰخِرَةِ", ayahRef(4)),
                    MushafToken.Word("هُمْ", ayahRef(4)),
                    MushafToken.Word("يُوْقِنُوْنَ", ayahRef(4)),
                    MushafToken.VerseEnd(4, ayahRef(4))
                ),
                listOf(
                    MushafToken.Word("اُولٰٓئِكَ", ayahRef(5)),
                    MushafToken.Word("عَلٰى", ayahRef(5)),
                    MushafToken.Word("هُدًى", ayahRef(5)),
                    MushafToken.Word("مِّنْ", ayahRef(5)),
                    MushafToken.Word("رَّبِّهِمْ", ayahRef(5)),
                    MushafToken.Word("وَاُولٰٓئِكَ", ayahRef(5)),
                    MushafToken.Word("هُمُ", ayahRef(5)),
                    MushafToken.Word("الْمُفْلِحُوْنَ", ayahRef(5)),
                    MushafToken.VerseEnd(5, ayahRef(5))
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBgColor)
            .padding(horizontal = 2.dp, vertical = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. TOP MADINAH MOBILE MUSHAF HEADER TABS (`الفهرس` | `سورة البقرة / سورة الفاتحة` | `الجزء ١`)
        MadinahPdfTopHeaderTabs(
            surahHeaderTitle = surahTabTitle,
            juzNumber = juzInfo.number,
            onOpenIndex = onOpenQuickGridIndex
        )

        // 2. MAIN ILLUMINATED ARABESQUE FRAME (Matches Pages 2 & 3 of the PDF)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 1.dp, vertical = 0.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAuthenticQuranicIlluminationFrame(isSkyBluePage = pageNumber % 2 == 1)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Illuminated Surah Cartouche
                WingedSurahCartoucheBanner(
                    surahNumber = surahNum,
                    surahNameArabic = surahTitleArabic,
                    ayahCount = ayahCount,
                    rukuCount = rukuCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                )

                // Central Royal Medallion Containing the 6 Opening Lines
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (pageNumber % 2 == 1) MadinahSkyBluePageBg else MadinahWarmYellowPageBg
                        )
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF7B7022),
                                    Color(0xFFD4AF37),
                                    Color(0xFF047857),
                                    Color(0xFFD4AF37),
                                    Color(0xFF7B7022)
                                )
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        openingLines.forEachIndexed { idx, lineTokens ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                MushafFittedLineRow(
                                    tokens = lineTokens,
                                    preferredFontSizeSp = (22.0f * fontSizeScale).coerceIn(17f, 27f),
                                    minFontSizeSp = (15.5f * fontSizeScale).coerceIn(13f, 21f),
                                    isJustified = false,
                                    onWordClick = { clickedAyah -> onPlayAyahAudio(clickedAyah) },
                                    onMarkerClick = { clickedAyah ->
                                        onOpenWithTranslation(
                                            clickedAyah.surahNumber,
                                            clickedAyah.ayahNumber
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (idx < openingLines.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth(0.84f)
                                            .height(0.6.dp)
                                            .background(Color(0xFFC8B96E).copy(alpha = 0.45f))
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Ornament Row + Optional Switch to 15-Line Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isFatiha) "مكية • ٧ آيات" else "مدنية • ٢٨٦ آية",
                        style = mushafArabicStyle(11f, FontWeight.Bold),
                        color = Color(0xFF5A5218)
                    )

                    Surface(
                        onClick = onSwitchToFifteenLine,
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFEF9C3),
                        border = BorderStroke(0.9.dp, Color(0xFF8B7D2B))
                    ) {
                        Text(
                            text = "١٥ سطری منظر",
                            style = urduCompactStyle(9.5f, FontWeight.Bold),
                            color = Color(0xFF3E380F),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "منزل ١",
                        style = mushafArabicStyle(11f, FontWeight.Bold),
                        color = Color(0xFF5A5218)
                    )
                }
            }
        }

        // 3. BOTTOM CENTERED GOLD PAGE MEDALLION (Matching PDF Footer)
        MadinahBottomPageMedallion(pageNumber = pageNumber)
    }
}


// =============================================================================================
// LAYOUT B: 15-LINE MADINAH MOBILE MUSHAF PAGE (PAGES 3..604 ACROSS ALL 30 PARAS)
// Matches the user's attached PDF `القرآن الكريم للجوالات` (`_______________1__29f0b4b6.pdf`):
// - Top Olive-Gold & Emerald 3-Tab Header Bar (`الفهرس` | `سورة ...` | `الجزء ...`)
// - Alternating Sky-Blue (#F2FAFD) and Warm-Cream (#FFFDF0) page canvas
// - Authentic Olive-Gold & Emerald Double Arabesque Frame (`drawAuthentic15LineMushafFrame`)
// - 15 Justified Uthmanic Hafs Lines with Gold Scalloped Ayah Rosettes (`۝`)
// - Bottom Centered Gold Page Medallion (`MadinahBottomPageMedallion`)
// =============================================================================================
@Composable
private fun PakistaniFifteenLineRuledPage(
    pageNumber: Int,
    paperBgColor: Color = Color(0xFFF2FAFD),
    juzInfo: JuzInfo,
    ayahs: List<Ayah>,
    isPlayingAudio: Boolean,
    playingSurah: Int,
    playingAyah: Int,
    fontSizeScale: Float = 0.85f,
    onPlayAyahAudio: (Ayah) -> Unit,
    onOpenWithTranslation: (Int, Int) -> Unit,
    onOpenQuickGridIndex: () -> Unit = {}
) {
    val firstAyah = ayahs.firstOrNull()
    val surahNum = firstAyah?.surahNumber ?: 2
    val surahMeta = remember(surahNum) { SurahDataset.getSurahByNumber(surahNum) }
    val surahShortArabic = surahMeta?.nameArabic ?: "البقرة"

    // Check if a Para (2..30) starts at the very first Ayah of this page
    val topStartingJuz = remember(firstAyah) {
        if (firstAyah == null) null
        else JuzDataset.allJuz.find {
            it.number >= 2 &&
                it.startSurahNumber == firstAyah.surahNumber &&
                it.startAyah == firstAyah.ayahNumber
        }
    }

    val gridRows = remember(ayahs) {
        buildFifteenLinePageRows(ayahs)
    }

    val showMarginOnRight = (pageNumber == 3) || (pageNumber % 2 == 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBgColor)
            .padding(horizontal = 1.dp, vertical = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. TOP MADINAH MOBILE MUSHAF HEADER TABS (`الفهرس` | `سورة ...` | `الجزء ...`)
        MadinahPdfTopHeaderTabs(
            surahHeaderTitle = "سورة $surahShortArabic",
            juzNumber = juzInfo.number,
            onOpenIndex = onOpenQuickGridIndex
        )

        // Optional Top Para Starting Crown Ribbon when a Para (2..30) starts at line 1 of this page
        if (topStartingJuz != null) {
            ParaStartOrnamentalRibbon(
                juzInfo = topStartingJuz,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 1.dp)
                    .height(20.dp)
            )
        }

        // 2. MIDDLE 15-LINE OLIVE-GOLD FRAME + SIDE MARGINALIA
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                if (!showMarginOnRight) {
                    RukuMarginaliaMark(
                        pageNumber = pageNumber,
                        showWaqfLazim = false
                    )
                }
            }

            // Central 15-Line Box with Olive-Gold & Emerald Double Border
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawAuthentic15LineMushafFrame()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    gridRows.forEachIndexed { rowIdx, gridRow ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            when (gridRow) {
                                is MushafGridRow.ParaBannerRow -> {
                                    ParaStartOrnamentalRibbon(
                                        juzInfo = gridRow.juzInfo,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 2.dp, vertical = 1.dp)
                                    )
                                }
                                is MushafGridRow.SurahBannerRow -> {
                                    WingedSurahCartoucheBanner(
                                        surahNumber = gridRow.surahNumber,
                                        surahNameArabic = gridRow.surahNameArabic,
                                        ayahCount = gridRow.ayahCount,
                                        rukuCount = gridRow.rukuCount,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 1.dp, vertical = 1.dp)
                                    )
                                }
                                is MushafGridRow.BismillahRow -> {
                                    Text(
                                        text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                                        style = mushafArabicStyle(
                                            fontSizeSp = (20.5f * fontSizeScale).coerceIn(16f, 25f),
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF0F172A),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.wrapContentHeight(unbounded = true)
                                    )
                                }
                                is MushafGridRow.TextLineRow -> {
                                    val tokens = gridRow.tokens
                                    val hasPlayingAyah = isPlayingAudio && tokens.any {
                                        it.ayah.surahNumber == playingSurah && it.ayah.ayahNumber == playingAyah
                                    }
                                    MushafFittedLineRow(
                                        tokens = tokens,
                                        preferredFontSizeSp = (21.5f * fontSizeScale).coerceIn(16.5f, 27f),
                                        minFontSizeSp = (15.0f * fontSizeScale).coerceIn(12.5f, 20.5f),
                                        isJustified = tokens.size > 1,
                                        onWordClick = { clickedAyah -> onPlayAyahAudio(clickedAyah) },
                                        onMarkerClick = { clickedAyah ->
                                            onOpenWithTranslation(
                                                clickedAyah.surahNumber,
                                                clickedAyah.ayahNumber
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                if (hasPlayingAyah) Color(0xFFFEF08A).copy(alpha = 0.5f)
                                                else Color.Transparent
                                            )
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }

                            // Subtle golden guide rule between lines
                            if (rowIdx < gridRows.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(0.6.dp)
                                        .background(Color(0xFFC8B96E).copy(alpha = 0.38f))
                                )
                            }
                        }
                    }
                }
            }

            // Right Outer Margin
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (showMarginOnRight) {
                    Column(
                        modifier = Modifier.padding(top = 72.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RukuMarginaliaMark(
                            pageNumber = pageNumber,
                            showWaqfLazim = pageNumber == 3
                        )
                    }
                }
            }
        }

        // 3. BOTTOM CENTERED GOLD PAGE MEDALLION (Matching PDF Footer)
        MadinahBottomPageMedallion(pageNumber = pageNumber)
    }
}

// =============================================================================================
// ORNAMENTAL PARA START RIBBON FOR PARAS 2..30 ON 15-LINE MUSHAF PAGES
// =============================================================================================
@Composable
private fun ParaStartOrnamentalRibbon(
    juzInfo: JuzInfo,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color(0xFFFEF9E7),
        border = BorderStroke(1.2.dp, Color(0xFFB45309)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF064E3B),
                            Color(0xFFFEF3C7),
                            Color(0xFFFFFBEB),
                            Color(0xFFFEF3C7),
                            Color(0xFF064E3B)
                        )
                    )
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = juzInfo.urduTitle.substringBefore("•").trim(),
                style = urduCompactStyle(10f, FontWeight.Bold),
                color = Color(0xFFFFF8DC),
                modifier = Modifier.wrapContentSize(unbounded = true)
            )

            Text(
                text = "۞ ${juzInfo.arabicOrdinal} (${JuzDataset.toArabicNumerals(juzInfo.number)}) - ${juzInfo.nameArabic} ۞",
                style = mushafArabicStyle(13f, FontWeight.ExtraBold),
                color = Color(0xFF78350F),
                modifier = Modifier.wrapContentSize(unbounded = true)
            )

            Text(
                text = "آیات: ${JuzDataset.toArabicNumerals(juzInfo.totalAyahs)}",
                style = urduCompactStyle(10f, FontWeight.Bold),
                color = Color(0xFFFFF8DC),
                modifier = Modifier.wrapContentSize(unbounded = true)
            )
        }
    }
}

// =============================================================================================
// AUTHENTIC MUSHAF ORNAMENTAL COMPONENTS & CANVAS DRAWERS
// =============================================================================================

@Composable
private fun PakistaniAyahCircleMarker(
    ayahNumber: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 1.5.dp)
            .size(19.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            // Soft golden fill matching the Madinah Mobile Mushaf PDF
            drawCircle(
                color = Color(0xFFFEF9C3),
                radius = r * 0.86f,
                center = center
            )
            // Outer Olive-Gold ring
            drawCircle(
                color = Color(0xFF8B7D2B),
                radius = r * 0.92f,
                center = center,
                style = Stroke(width = 1.25.dp.toPx())
            )
            // Inner Emerald-Gold ring
            drawCircle(
                color = Color(0xFF047857),
                radius = r * 0.72f,
                center = center,
                style = Stroke(width = 0.65.dp.toPx())
            )
            // 8 decorative rosette dots around the circumference
            for (deg in 0 until 360 step 45) {
                val rad = Math.toRadians(deg.toDouble())
                val px = center.x + (r * 0.83f) * cos(rad).toFloat()
                val py = center.y + (r * 0.83f) * sin(rad).toFloat()
                drawCircle(
                    color = Color(0xFFB45309),
                    radius = 0.9.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
        Text(
            text = JuzDataset.toArabicNumerals(ayahNumber),
            style = mushafArabicStyle(
                fontSizeSp = if (ayahNumber >= 100) 7.5f else 9f,
                fontWeight = FontWeight.ExtraBold
            ),
            color = Color(0xFF3E380F),
            textAlign = TextAlign.Center,
            modifier = Modifier.wrapContentSize(unbounded = true)
        )
    }
}

@Composable
private fun RukuMarginaliaMark(
    pageNumber: Int,
    showWaqfLazim: Boolean
) {
    val rukuNum = ((pageNumber - 1) % 12) + 1
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ع",
            style = mushafArabicStyle(11f, FontWeight.ExtraBold),
            color = Color(0xFF7B7022),
            modifier = Modifier.wrapContentSize(unbounded = true)
        )
        Text(
            text = JuzDataset.toArabicNumerals(rukuNum),
            style = mushafArabicStyle(8f, FontWeight.Bold),
            color = Color(0xFF5A5218),
            modifier = Modifier.wrapContentSize(unbounded = true)
        )
        if (showWaqfLazim) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "وقف\nلازم",
                style = mushafArabicStyle(7.5f, FontWeight.Bold),
                color = Color(0xFF047857),
                textAlign = TextAlign.Center,
                modifier = Modifier.wrapContentSize(unbounded = true)
            )
        }
    }
}

/**
 * Winged Surah Cartouche Banner matching the Madinah Mobile Mushaf PDF (`سُورَةُ ...`)
 * with Olive-Gold & Emerald Arabesque end medallions.
 */
@Composable
private fun WingedSurahCartoucheBanner(
    surahNumber: Int,
    surahNameArabic: String,
    ayahCount: Int,
    rukuCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF5A5218),
                        Color(0xFF8B7D2B),
                        Color(0xFFFEF9E7),
                        Color(0xFF8B7D2B),
                        Color(0xFF5A5218)
                    )
                )
            )
            .border(1.2.dp, Color(0xFF7B7022), RoundedCornerShape(6.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Wing Box: Ruku / Order
        Box(
            modifier = Modifier
                .weight(0.22f)
                .fillMaxHeight()
                .padding(2.dp)
                .border(0.8.dp, Color(0xFFFFE082), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "ترتيبها ${JuzDataset.toArabicNumerals(surahNumber)}",
                style = mushafArabicStyle(9.5f, FontWeight.Bold),
                color = Color(0xFFFFF8DC),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentSize(unbounded = true)
            )
        }

        // Center Illuminated Cartouche: `سُورَةُ ...`
        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .padding(vertical = 2.dp, horizontal = 3.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF5))
                .border(1.dp, Color(0xFFD4AF37), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "سُورَةُ $surahNameArabic",
                style = mushafArabicStyle(15.5f, FontWeight.ExtraBold),
                color = Color(0xFF047857),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentSize(unbounded = true)
            )
        }

        // Right Wing Box: Ayah Count (`آياتها`)
        Box(
            modifier = Modifier
                .weight(0.22f)
                .fillMaxHeight()
                .padding(2.dp)
                .border(0.8.dp, Color(0xFFFFE082), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "آياتها ${JuzDataset.toArabicNumerals(ayahCount)}",
                style = mushafArabicStyle(9.5f, FontWeight.Bold),
                color = Color(0xFFFFF8DC),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentSize(unbounded = true)
            )
        }
    }
}

/**
 * Rich Olive-Gold & Emerald Illuminated Outer Frame for Opening Pages 1 & 2 (Al-Fatiha & Al-Baqarah).
 */
private fun DrawScope.drawAuthenticQuranicIlluminationFrame(isSkyBluePage: Boolean = true) {
    val w = size.width
    val h = size.height
    val outerBand = 6.dp.toPx()

    // 1. Rich Olive-Gold Outer Frame Band
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF5A5218),
                Color(0xFF8B7D2B),
                Color(0xFFD4AF37),
                Color(0xFF8B7D2B),
                Color(0xFF5A5218)
            )
        ),
        topLeft = Offset(0f, 0f),
        size = Size(w, h)
    )

    // 2. Outer Pin-Stripe
    val p1 = 2.dp.toPx()
    drawRect(
        color = Color(0xFFFFF8DC),
        topLeft = Offset(p1, p1),
        size = Size(w - p1 * 2, h - p1 * 2),
        style = Stroke(width = 0.9.dp.toPx())
    )

    // 3. Repeating Gold & Emerald Floral Medallions along the Frame
    val step = 20.dp.toPx()
    var x = outerBand
    while (x <= w - outerBand) {
        drawCircle(
            color = Color(0xFFFFE082),
            radius = 3.2.dp.toPx(),
            center = Offset(x, outerBand / 2f)
        )
        drawCircle(
            color = Color(0xFF047857),
            radius = 1.5.dp.toPx(),
            center = Offset(x, outerBand / 2f)
        )
        drawCircle(
            color = Color(0xFFFFE082),
            radius = 3.2.dp.toPx(),
            center = Offset(x, h - outerBand / 2f)
        )
        drawCircle(
            color = Color(0xFF047857),
            radius = 1.5.dp.toPx(),
            center = Offset(x, h - outerBand / 2f)
        )
        x += step
    }

    var y = outerBand
    while (y <= h - outerBand) {
        drawCircle(
            color = Color(0xFFFFE082),
            radius = 3.2.dp.toPx(),
            center = Offset(outerBand / 2f, y)
        )
        drawCircle(
            color = Color(0xFF047857),
            radius = 1.5.dp.toPx(),
            center = Offset(outerBand / 2f, y)
        )
        drawCircle(
            color = Color(0xFFFFE082),
            radius = 3.2.dp.toPx(),
            center = Offset(w - outerBand / 2f, y)
        )
        drawCircle(
            color = Color(0xFF047857),
            radius = 1.5.dp.toPx(),
            center = Offset(w - outerBand / 2f, y)
        )
        y += step
    }

    // 4. Inner Reading Canvas Background + Double Gold Border
    val innerBg = if (isSkyBluePage) MadinahSkyBluePageBg else MadinahWarmYellowPageBg
    drawRect(
        color = innerBg,
        topLeft = Offset(outerBand, outerBand),
        size = Size(w - outerBand * 2, h - outerBand * 2)
    )
    drawRect(
        color = Color(0xFF7B7022),
        topLeft = Offset(outerBand, outerBand),
        size = Size(w - outerBand * 2, h - outerBand * 2),
        style = Stroke(width = 1.6.dp.toPx())
    )
}

/**
 * Double Olive-Gold & Emerald Frame for Standard 15-Line Pages 3..604 matching the Madinah Mobile Mushaf PDF.
 */
private fun DrawScope.drawAuthentic15LineMushafFrame() {
    val w = size.width
    val h = size.height
    val band = 4.5.dp.toPx()

    // Outer Olive-Gold Border
    drawRect(
        color = Color(0xFF7B7022),
        topLeft = Offset(0f, 0f),
        size = Size(w, h),
        style = Stroke(width = 1.8.dp.toPx())
    )

    // Soft Gold Fill inside the 4.5.dp Frame Band
    drawRect(
        color = Color(0xFFD4AF37).copy(alpha = 0.22f),
        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
        size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
        style = Stroke(width = 2.5.dp.toPx())
    )

    // 4 Corner Emerald-Gold Squares
    val cornerSize = band * 1.4f
    listOf(
        Offset(0f, 0f),
        Offset(w - cornerSize, 0f),
        Offset(0f, h - cornerSize),
        Offset(w - cornerSize, h - cornerSize)
    ).forEach { topLeft ->
        drawRect(
            color = Color(0xFF5A5218),
            topLeft = topLeft,
            size = Size(cornerSize, cornerSize)
        )
        drawRect(
            color = Color(0xFFFFE082),
            topLeft = Offset(topLeft.x + 1.dp.toPx(), topLeft.y + 1.dp.toPx()),
            size = Size(cornerSize - 2.dp.toPx(), cornerSize - 2.dp.toPx()),
            style = Stroke(width = 0.8.dp.toPx())
        )
    }

    // Inner Olive-Gold Border enclosing the 15 lines
    drawRect(
        color = Color(0xFF8B7D2B),
        topLeft = Offset(band, band),
        size = Size(w - band * 2, h - band * 2),
        style = Stroke(width = 1.1.dp.toPx())
    )
}


// =============================================================================================
// MODE 3: COMPLETE QURAN DIRECTORY (٣٠ پارے اور ١١٤ مکمل سورتیں)
// =============================================================================================
@Composable
private fun ThirtyParasDirectoryContent(
    allJuz: List<JuzInfo>,
    allSurahs: List<Surah>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedFilter: Int,
    onSelectFilter: (Int) -> Unit,
    activePdfEdition: MushafPdfEdition = MushafPdfEdition.MOBILE_INDEX_620,
    onOpenEditionAndPdfIndex: (MushafPdfEdition, Int) -> Unit = { _, _ -> },
    onOpenParaMushaf: (Int) -> Unit,
    onOpenCompleteParaContinuous: (Int) -> Unit,
    onOpenPhysicalMushafAtPage: (Int) -> Unit,
    onOpenSurahWithTranslation: (Int, Int) -> Unit,
    onOpenQuickGridIndex: () -> Unit = {},
    onOpenJumpDialog: () -> Unit
) {
    // 0 = 30 Paras Tab, 1 = 114 Surahs Complete Quran Tab
    var activeTab by remember { mutableIntStateOf(0) }

    val filteredJuz = remember(allJuz, searchQuery, selectedFilter) {
        allJuz.filter { juz ->
            val matchesRange = when (selectedFilter) {
                1 -> juz.number in 1..10
                2 -> juz.number in 11..20
                3 -> juz.number in 21..30
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                juz.number.toString() == q ||
                juz.nameTransliteration.lowercase().contains(q) ||
                juz.nameArabic.contains(q) ||
                juz.urduTitle.contains(q) ||
                juz.startSurahName.lowercase().contains(q) ||
                juz.endSurahName.lowercase().contains(q)
            matchesRange && matchesQuery
        }
    }

    val filteredSurahs = remember(allSurahs, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allSurahs
        else allSurahs.filter { surah ->
            surah.number.toString() == q ||
                surah.nameEnglish.lowercase().contains(q) ||
                surah.nameArabic.contains(q) ||
                surah.translationEnglish.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("thirty_paras_directory_list")
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF072B19),
                border = BorderStroke(1.dp, MadinahOliveBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مکمل قرآنِ مجید (تاج کمپنی) • ٣٠ پارے اور ١١٤ سورتیں",
                                style = urduCompactStyle(16f, FontWeight.Bold),
                                color = Color(0xFFFFE082),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "تاج کمپنی قرآنی رسم الخط • ١٥ سطری مصحف • ترجمہ و لفظ بہ لفظ",
                                style = urduCompactStyle(11f, FontWeight.Normal),
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Surface(
                                onClick = onOpenQuickGridIndex,
                                shape = RoundedCornerShape(8.dp),
                                color = MadinahCellOlive,
                                border = BorderStroke(1.dp, MadinahOliveBorder)
                            ) {
                                Text(
                                    text = "فہرست گرڈ ١١٤/٣٠",
                                    style = urduCompactStyle(11.5f, FontWeight.Bold),
                                    color = Color(0xFF072B19),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }

                            Button(
                                onClick = { onOpenParaMushaf(1) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF29ABE2),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("open_physical_mushaf_hero_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "مصحف کھولیں",
                                    style = urduCompactStyle(12f, FontWeight.Bold),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tab Switcher: 30 Paras vs 114 Surahs Complete Quran
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { activeTab = 0 },
                            shape = RoundedCornerShape(8.dp),
                            color = if (activeTab == 0) Color(0xFFFFE082) else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFFE082)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "قرآن کے ٣٠ پارے (30 Paras)",
                                style = urduCompactStyle(12f, FontWeight.Bold),
                                color = if (activeTab == 0) Color(0xFF072B19) else Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        Surface(
                            onClick = { activeTab = 1 },
                            shape = RoundedCornerShape(8.dp),
                            color = if (activeTab == 1) Color(0xFFFFE082) else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFFE082)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "مکمل ١١٤ سورتیں (114 Surahs)",
                                style = urduCompactStyle(12f, FontWeight.Bold),
                                color = if (activeTab == 1) Color(0xFF072B19) else Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = if (activeTab == 0) "Search Para (1-30), Alif Lam Meem, Amma..." else "Search Surah (1-114), Al-Baqarah, Yasin...",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )
                }
            }
        }

        if (activeTab == 0) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val filters = listOf(
                        0 to "All 30 Paras (مکمل ٣٠ پارے)",
                        1 to "Paras 1–10 (١ تا ١٠)",
                        2 to "Paras 11–20 (١١ تا ٢٠)",
                        3 to "Paras 21–30 (٢١ تا ٣٠)"
                    )
                    items(filters) { (index, label) ->
                        FilterChip(
                            selected = selectedFilter == index,
                            onClick = { onSelectFilter(index) },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selectedFilter == index) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        )
                    }
                }
            }

            items(filteredJuz, key = { "juz_${it.number}" }) { juz ->
                val surahNamesSummary = remember(juz.surahsIncluded) {
                    juz.surahsIncluded.mapNotNull { sNum ->
                        SurahDataset.getSurahByNumber(sNum)?.nameArabic
                    }.joinToString(" • ")
                }

                Card(
                    onClick = { onOpenParaMushaf(juz.number) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("para_card_${juz.number}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF29ABE2))
                                        .border(1.2.dp, Color(0xFF111111), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = JuzDataset.toArabicNumerals(juz.number),
                                        style = mushafArabicStyle(15.5f, FontWeight.ExtraBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Para ${juz.number} • ${juz.nameTransliteration}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${juz.urduTitle} • صفحہ ${JuzDataset.toArabicNumerals(juz.startPage)} تا ${JuzDataset.toArabicNumerals(juz.endPage)} (${JuzDataset.toArabicNumerals(juz.totalAyahs)} آیات)",
                                        style = urduCompactStyle(11.5f, FontWeight.Normal),
                                        color = Color(0xFF0284C7),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${juz.startSurahName} ${juz.startSurahNumber}:${juz.startAyah} ➔ ${juz.endSurahName} ${juz.endSurahNumber}:${juz.endAyah}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                        color = Color(0xFF475569),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${juz.nameArabic} ${JuzDataset.toArabicNumerals(juz.number)}",
                                    style = mushafArabicStyle(17.5f),
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = juz.arabicOrdinal,
                                    style = mushafArabicStyle(11.5f),
                                    color = Color(0xFF0284C7),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Included Surahs Ribbon + Dual Action Buttons (15-Line Mushaf vs Complete Continuous Para)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "سورتیں: ",
                                    style = urduCompactStyle(11f, FontWeight.Bold),
                                    color = Color(0xFF0284C7),
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = surahNamesSummary.replace(" • ", " ، "),
                                    style = mushafArabicStyle(11.5f, FontWeight.Bold),
                                    color = Color(0xFF334155),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Surface(
                                    onClick = { onOpenParaMushaf(juz.number) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color(0xFF0284C7)
                                ) {
                                    Text(
                                        text = "١٥ سطری مصحف",
                                        style = urduCompactStyle(10.5f, FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onOpenCompleteParaContinuous(juz.number) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color(0xFF072B19),
                                    border = BorderStroke(0.8.dp, Color(0xFFFFE082))
                                ) {
                                    Text(
                                        text = "مکمل پارہ پڑھیں",
                                        style = urduCompactStyle(10.5f, FontWeight.Bold),
                                        color = Color(0xFFFFE082),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // TAB 1: All 114 Surahs of the Complete Quran
            items(filteredSurahs, key = { "surah_${it.number}" }) { surah ->
                val pageRange = JuzDataset.surahPageRanges[surah.number] ?: (1..1)
                Card(
                    onClick = { onOpenPhysicalMushafAtPage(pageRange.first) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                    .clip(CircleShape)
                                    .background(Color(0xFF072B19))
                                    .border(1.2.dp, Color(0xFFFFE082), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = JuzDataset.toArabicNumerals(surah.number),
                                    style = mushafArabicStyle(14.5f, FontWeight.ExtraBold),
                                    color = Color(0xFFFFE082),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${surah.number}. ${surah.nameEnglish} (${surah.translationEnglish})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "پارہ ${JuzDataset.toArabicNumerals(surah.juzStart)} • صفحہ ${JuzDataset.toArabicNumerals(pageRange.first)} تا ${JuzDataset.toArabicNumerals(pageRange.last)} • ${JuzDataset.toArabicNumerals(surah.numberOfAyahs)} آیات",
                                    style = urduCompactStyle(11.5f, FontWeight.Normal),
                                    color = Color(0xFF0284C7),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "سُورَةُ ${surah.nameArabic}",
                                style = mushafArabicStyle(16.5f),
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    onClick = { onOpenPhysicalMushafAtPage(pageRange.first) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF0284C7)
                                ) {
                                    Text(
                                        text = "مصحف ورق",
                                        style = urduCompactStyle(10f, FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onOpenSurahWithTranslation(surah.number, 1) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFF1F5F9),
                                    border = BorderStroke(0.8.dp, Color(0xFF94A3B8))
                                ) {
                                    Text(
                                        text = "مع ترجمہ",
                                        style = urduCompactStyle(10f, FontWeight.Bold),
                                        color = Color(0xFF1E293B),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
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
private fun JumpToMushafPageDialog(
    currentPage: Int,
    currentPara: Int,
    onDismiss: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    onJumpToPara: (Int) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Page & Para, 1 = 30 Paras Grid, 2 = 114 Surahs
    var pageInput by remember(currentPage) { mutableStateOf(currentPage.coerceIn(1, 604).toString()) }
    var paraInput by remember(currentPara) { mutableStateOf(currentPara.coerceIn(1, 30).toString()) }
    var surahSearchQuery by remember { mutableStateOf("") }

    val parsedPage = (pageInput.toIntOrNull() ?: currentPage).coerceIn(1, 604)
    val parsedPara = (paraInput.toIntOrNull() ?: currentPara).coerceIn(1, 30)

    val pageJuzInfo = remember(parsedPage) {
        JuzDataset.getJuzForPage(parsedPage)
    }
    val pageSurahNames = remember(parsedPage) {
        val ids = JuzDataset.getSurahsOnPage(parsedPage)
        ids.mapNotNull { id -> SurahDataset.allSurahs.find { it.number == id } }
    }
    val selectedParaInfo = remember(parsedPara) {
        JuzDataset.getJuz(parsedPara) ?: JuzDataset.allJuz.first()
    }

    val filteredSurahs = remember(surahSearchQuery) {
        val q = surahSearchQuery.trim()
        if (q.isEmpty()) {
            SurahDataset.allSurahs
        } else {
            SurahDataset.allSurahs.filter { s ->
                s.nameEnglish.contains(q, ignoreCase = true) ||
                    s.nameArabic.contains(q) ||
                    s.translationEnglish.contains(q, ignoreCase = true) ||
                    s.number.toString() == q
            }
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight()
                .heightIn(max = 640.dp)
                .testTag("jump_to_mushaf_page_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFFFDFBF7),
            border = BorderStroke(
                1.8.dp,
                Brush.linearGradient(
                    listOf(
                        Color(0xFFD4AF37),
                        Color(0xFF065F46),
                        Color(0xFFFFE082),
                        Color(0xFF065F46)
                    )
                )
            ),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                // =========================================================================
                // 1. ROYAL EMERALD & GOLD ILLUMINATED HEADER BANNER
                // =========================================================================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF042F1D),
                                    Color(0xFF065F46),
                                    Color(0xFF0A4D2E)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Close button on the left
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFFFE082).copy(alpha = 0.65f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFFFFF8DC),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFFFE082).copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, Color(0xFFFFE082))
                                ) {
                                    Text(
                                        text = "صفحہ ${JuzDataset.toArabicNumerals(currentPage)} • پارہ ${JuzDataset.toArabicNumerals(currentPara)}",
                                        style = urduCompactStyle(11f, FontWeight.Bold),
                                        color = Color(0xFFFFE082),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "صفحہ یا پارہ منتخب کریں",
                                    style = urduCompactStyle(18f, FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = "Jump to Page (1–604) • Para / Juz (1–30) • 114 Surahs",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color(0xFFA7F3D0),
                                maxLines = 1
                            )
                        }

                        // Golden Rub-el-Hizb Medallion
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = Color(0xFFFFE082).copy(alpha = 0.16f),
                            border = BorderStroke(1.2.dp, Color(0xFFFFE082)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "۞",
                                    fontSize = 19.sp,
                                    color = Color(0xFFFFE082),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Golden Ornamental Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFD4AF37).copy(alpha = 0.3f),
                                    Color(0xFFFFE082),
                                    Color(0xFFD4AF37).copy(alpha = 0.3f)
                                )
                            )
                        )
                )

                // =========================================================================
                // 2. 3-MODE NAVIGATION TABS (PAGE & PARA / 30 PARAS / 114 SURAHS)
                // =========================================================================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "صفحہ و پارہ", Icons.Filled.FindInPage),
                        Triple(1, "٣٠ پارے", Icons.AutoMirrored.Filled.MenuBook),
                        Triple(2, "١١٤ سورتیں", Icons.Filled.AutoStories)
                    )
                    tabs.forEach { (idx, labelUrdu, icon) ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) Color(0xFF065F46) else Color.White,
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFFFFE082) else Color(0xFF065F46),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = labelUrdu,
                                    style = urduCompactStyle(12.5f, FontWeight.Bold),
                                    color = if (selected) Color(0xFFFFF8DC) else Color(0xFF1E293B),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // =========================================================================
                // 3. TAB CONTENT
                // =========================================================================
                when (activeTab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // -----------------------------------------------------------------
                            // CARD A: MUSHAF PAGE NAVIGATOR (1 - 604) — COMPACT, ZERO EXTRA SPACE
                            // -----------------------------------------------------------------
                            item(key = "page_jump_card") {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.2.dp, Color(0xFFBAE6FD)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        // Card Title Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(7.dp),
                                                color = Color(0xFFE0F2FE),
                                                border = BorderStroke(0.8.dp, Color(0xFF0284C7))
                                            ) {
                                                Text(
                                                    text = "Page 1 – 604",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    ),
                                                    color = Color(0xFF0369A1),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "مصحف کا صفحہ نمبر",
                                                    style = urduCompactStyle(15f, FontWeight.Bold),
                                                    color = Color(0xFF0C4A6E),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                    contentDescription = null,
                                                    tint = Color(0xFF0284C7),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        // Compact Fixed-Height Input Row + Quick Steppers (-10, -1, [Page], +1, +10)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf("-10" to -10, "-1" to -1).forEach { (lbl, delta) ->
                                                Surface(
                                                    onClick = {
                                                        val next = (parsedPage + delta).coerceIn(1, 604)
                                                        pageInput = next.toString()
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFFF0F9FF),
                                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                                                    modifier = Modifier.height(42.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 11.dp)
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = Color(0xFF0369A1),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            // Compact 42.dp Single-Line Page Input Box (never wraps vertically!)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.4.dp, Color(0xFF0284C7)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 8.dp)
                                                ) {
                                                    androidx.compose.foundation.text.BasicTextField(
                                                        value = pageInput,
                                                        onValueChange = { raw ->
                                                            pageInput = raw.filter { it.isDigit() }.take(3)
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 18.sp,
                                                            textAlign = TextAlign.Center,
                                                            color = Color(0xFF0C4A6E)
                                                        ),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }

                                            listOf("+1" to 1, "+10" to 10).forEach { (lbl, delta) ->
                                                Surface(
                                                    onClick = {
                                                        val next = (parsedPage + delta).coerceIn(1, 604)
                                                        pageInput = next.toString()
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFFF0F9FF),
                                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                                                    modifier = Modifier.height(42.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 11.dp)
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = Color(0xFF0369A1),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Smooth Page Slider (1..604)
                                        Slider(
                                            value = parsedPage.toFloat(),
                                            onValueChange = { pageInput = it.toInt().coerceIn(1, 604).toString() },
                                            valueRange = 1f..604f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFF0284C7),
                                                activeTrackColor = Color(0xFF0284C7),
                                                inactiveTrackColor = Color(0xFFE0F2FE)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(22.dp)
                                        )

                                        // Live Page Metadata Preview Strip
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF0F9FF),
                                            border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = pageSurahNames.joinToString(" • ") { "سُورَةُ ${it.nameArabic}" }
                                                        .ifEmpty { "سُورَةُ الْفَاتِحَةِ" },
                                                    style = mushafArabicStyle(15f, FontWeight.Bold),
                                                    color = Color(0xFF0C4A6E),
                                                    maxLines = 1
                                                )

                                                Text(
                                                    text = "صفحہ ${JuzDataset.toArabicNumerals(parsedPage)} • پارہ ${JuzDataset.toArabicNumerals(pageJuzInfo.number)} (${pageJuzInfo.nameArabic})",
                                                    style = urduCompactStyle(12.5f, FontWeight.Bold),
                                                    color = Color(0xFF0369A1),
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        // Quick Famous Milestone Page Chips
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            val milestones = listOf(
                                                Triple(1, "الفاتحہ", "ص ١"),
                                                Triple(2, "البقرہ", "ص ٢"),
                                                Triple(293, "الکہف", "ص ٢٩٣"),
                                                Triple(440, "یٰسٓ", "ص ٤٤٠"),
                                                Triple(531, "الرحمٰن", "ص ٥٣١"),
                                                Triple(562, "الملک", "ص ٥٦٢"),
                                                Triple(604, "الناس", "ص ٦٠٤")
                                            )
                                            milestones.forEach { (mPage, mName, mPageLabel) ->
                                                val isActive = parsedPage == mPage
                                                Surface(
                                                    onClick = { pageInput = mPage.toString() },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isActive) Color(0xFF0284C7) else Color(0xFFF8FAFC),
                                                    border = BorderStroke(
                                                        0.8.dp,
                                                        if (isActive) Color(0xFF0284C7) else Color(0xFFCBD5E1)
                                                    )
                                                ) {
                                                    Text(
                                                        text = "$mName ($mPageLabel)",
                                                        style = urduCompactStyle(11f, FontWeight.Bold),
                                                        color = if (isActive) Color.White else Color(0xFF334155),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Primary Action Button: Go to Page
                                        Button(
                                            onClick = { onJumpToPage(parsedPage) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF0284C7),
                                                contentColor = Color.White
                                            ),
                                            border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                                            contentPadding = PaddingValues(vertical = 9.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("go_to_page_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = Color(0xFFFFE082),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Go to Page $parsedPage (صفحہ ${JuzDataset.toArabicNumerals(parsedPage)} کھولیں)",
                                                style = urduCompactStyle(14.5f, FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            // -----------------------------------------------------------------
                            // CARD B: PARA / JUZ NAVIGATOR (1 - 30) — COMPACT, ZERO EXTRA SPACE
                            // -----------------------------------------------------------------
                            item(key = "para_jump_card") {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.3.dp, Color(0xFFD4AF37)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        // Card Title Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(7.dp),
                                                color = Color(0xFFECFDF5),
                                                border = BorderStroke(0.8.dp, Color(0xFF059669))
                                            ) {
                                                Text(
                                                    text = "Para 1 – 30",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    ),
                                                    color = Color(0xFF065F46),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "پارہ / جز نمبر منتخب کریں",
                                                    style = urduCompactStyle(15f, FontWeight.Bold),
                                                    color = Color(0xFF064E3B),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.AutoStories,
                                                    contentDescription = null,
                                                    tint = Color(0xFF065F46),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        // Compact Fixed-Height Para Input + Steppers (-1 / [Para] / +1)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = {
                                                    val prev = (parsedPara - 1).coerceIn(1, 30)
                                                    paraInput = prev.toString()
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFECFDF5),
                                                border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                                                modifier = Modifier.height(42.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp)
                                                ) {
                                                    Text(
                                                        text = "-1 پارہ",
                                                        style = urduCompactStyle(12.5f, FontWeight.Bold),
                                                        color = Color(0xFF065F46),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }

                                            // Compact 42.dp Single-Line Para Input Box (never wraps vertically!)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.4.dp, Color(0xFF059669)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 8.dp)
                                                ) {
                                                    androidx.compose.foundation.text.BasicTextField(
                                                        value = paraInput,
                                                        onValueChange = { raw ->
                                                            paraInput = raw.filter { it.isDigit() }.take(2)
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 18.sp,
                                                            textAlign = TextAlign.Center,
                                                            color = Color(0xFF064E3B)
                                                        ),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = {
                                                    val next = (parsedPara + 1).coerceIn(1, 30)
                                                    paraInput = next.toString()
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFECFDF5),
                                                border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                                                modifier = Modifier.height(42.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp)
                                                ) {
                                                    Text(
                                                        text = "+1 پارہ",
                                                        style = urduCompactStyle(12.5f, FontWeight.Bold),
                                                        color = Color(0xFF065F46),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }

                                        // Live Para Calligraphic Preview Banner
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFFFFEF5),
                                            border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = selectedParaInfo.nameArabic,
                                                    style = mushafArabicStyle(17.5f, FontWeight.Bold),
                                                    color = Color(0xFF064E3B),
                                                    maxLines = 1
                                                )

                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = selectedParaInfo.urduTitle,
                                                        style = urduCompactStyle(13f, FontWeight.Bold),
                                                        color = Color(0xFF065F46),
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "صفحہ ${JuzDataset.toArabicNumerals(selectedParaInfo.startPage)} تا ${JuzDataset.toArabicNumerals(selectedParaInfo.endPage)} • ${JuzDataset.toArabicNumerals(selectedParaInfo.totalAyahs)} آیات",
                                                        style = urduCompactStyle(11f, FontWeight.Normal),
                                                        color = Color(0xFFB45309),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        // Quick 30-Para Horizontal Selector Strip
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(JuzDataset.allJuz, key = { "quick_juz_${it.number}" }) { juz ->
                                                val isParaSelected = juz.number == parsedPara
                                                Surface(
                                                    onClick = { paraInput = juz.number.toString() },
                                                    shape = RoundedCornerShape(9.dp),
                                                    color = if (isParaSelected) Color(0xFF065F46) else Color(0xFFF8FAFC),
                                                    border = BorderStroke(
                                                        0.9.dp,
                                                        if (isParaSelected) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
                                                    )
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Text(
                                                            text = juz.nameArabic,
                                                            style = mushafArabicStyle(13f, FontWeight.Normal),
                                                            color = if (isParaSelected) Color.White else Color(0xFF1E293B),
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = "پارہ ${JuzDataset.toArabicNumerals(juz.number)}",
                                                            style = urduCompactStyle(11.5f, FontWeight.Bold),
                                                            color = if (isParaSelected) Color(0xFFFFE082) else Color(0xFF065F46),
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Primary Action Button: Go to Para
                                        Button(
                                            onClick = { onJumpToPara(parsedPara) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF064E3B),
                                                contentColor = Color(0xFFFFF8DC)
                                            ),
                                            border = BorderStroke(1.2.dp, Color(0xFFD4AF37)),
                                            contentPadding = PaddingValues(vertical = 9.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("go_to_para_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoStories,
                                                contentDescription = null,
                                                tint = Color(0xFFFFE082),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Go to Para $parsedPara (پارہ ${JuzDataset.toArabicNumerals(parsedPara)} کھولیں)",
                                                style = urduCompactStyle(14.5f, FontWeight.Bold),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // =====================================================================
                        // TAB 1: ALL 30 PARAS VISUAL DIRECTORY
                        // =====================================================================
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(JuzDataset.allJuz, key = { "dialog_juz_${it.number}" }) { juz ->
                                val isCurrent = juz.number == currentPara
                                Card(
                                    onClick = { onJumpToPara(juz.number) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isCurrent) Color(0xFFFFFEF5) else Color.White
                                    ),
                                    border = BorderStroke(
                                        if (isCurrent) 1.6.dp else 1.dp,
                                        if (isCurrent) Color(0xFFD4AF37) else Color(0xFFE2E8F0)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFF065F46),
                                                border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = JuzDataset.toArabicNumerals(juz.number),
                                                        style = urduCompactStyle(14f, FontWeight.Bold),
                                                        color = Color(0xFFFFE082)
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = juz.urduTitle,
                                                    style = urduCompactStyle(14f, FontWeight.Bold),
                                                    color = Color(0xFF064E3B)
                                                )
                                                Text(
                                                    text = "صفحہ ${JuzDataset.toArabicNumerals(juz.startPage)} تا ${JuzDataset.toArabicNumerals(juz.endPage)} • ${juz.nameTransliteration}",
                                                    style = urduCompactStyle(11.5f, FontWeight.Normal),
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }

                                        Text(
                                            text = juz.nameArabic,
                                            style = mushafArabicStyle(19f, FontWeight.Bold),
                                            color = Color(0xFF065F46)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // =====================================================================
                        // TAB 2: 114 SURAHS -> MUSHAF PAGE QUICK JUMP
                        // =====================================================================
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = surahSearchQuery,
                                onValueChange = { surahSearchQuery = it },
                                placeholder = { Text("سورۃ کا نام یا نمبر لکھیں (Search Surah)...", fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = Color(0xFF065F46)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                items(filteredSurahs, key = { "dialog_surah_${it.number}" }) { surah ->
                                    val startPage = JuzDataset.getStartPageForSurah(surah.number)
                                    Card(
                                        onClick = { onJumpToPage(startPage) },
                                        shape = RoundedCornerShape(13.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color(0xFFECFDF5),
                                                    border = BorderStroke(1.dp, Color(0xFF10B981)),
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "${surah.number}",
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = Color(0xFF065F46)
                                                        )
                                                    }
                                                }
                                                Column {
                                                    Text(
                                                        text = surah.nameEnglish,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        text = "صفحہ ${JuzDataset.toArabicNumerals(startPage)} • پارہ ${JuzDataset.toArabicNumerals(surah.juzStart)}",
                                                        style = urduCompactStyle(11.5f, FontWeight.Normal),
                                                        color = Color(0xFF0284C7)
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "سُورَةُ ${surah.nameArabic}",
                                                    style = mushafArabicStyle(17f, FontWeight.Bold),
                                                    color = Color(0xFF064E3B)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(7.dp),
                                                    color = Color(0xFF0284C7)
                                                ) {
                                                    Text(
                                                        text = "ص ${JuzDataset.toArabicNumerals(startPage)}",
                                                        style = urduCompactStyle(11f, FontWeight.Bold),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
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
                // 4. ROYAL FOOTER BAR
                // =========================================================================
                Surface(
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "منتخب: صفحہ ${JuzDataset.toArabicNumerals(parsedPage)} • پارہ ${JuzDataset.toArabicNumerals(parsedPara)}",
                            style = urduCompactStyle(13f, FontWeight.Bold),
                            color = Color(0xFF065F46)
                        )

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "بند کریں • Close",
                                style = urduCompactStyle(13f, FontWeight.Bold),
                                color = Color(0xFF334155)
                            )
                        }
                    }
                }
            }
        }
    }
}

