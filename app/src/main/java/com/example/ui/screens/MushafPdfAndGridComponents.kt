package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.dataset.JuzDataset
import com.example.data.dataset.SurahDataset
import com.example.ui.theme.UrduFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

// =============================================================================================
// MADINAH MUSHAF PALETTE (LIGHTWEIGHT 620-PAGE MOBILE MADINAH MUSHAF)
// =============================================================================================
val MadinahOliveBorder = Color(0xFFA3A132)
val MadinahOliveDark = Color(0xFF6B691B)
val MadinahCellLight = Color(0xFFFAF8EC)
val MadinahCellOlive = Color(0xFFDFDC9E)
val MadinahSkyBluePageBg = Color(0xFFF2FAFD)
val MadinahWarmYellowPageBg = Color(0xFFFFFDF0)
val ClassicGreenCoverBg = Color(0xFF19381F)
val ClassicGoldFoil = Color(0xFFD9B85B)

enum class MushafPdfEdition(
    val assetFileName: String,
    val cacheFileName: String,
    val totalPages: Int,
    val minExpectedBytes: Long,
    val titleUrdu: String,
    val shortBadgeUrdu: String,
    val titleArabic: String
) {
    MOBILE_INDEX_620(
        assetFileName = "quran_mushaf_full.pdf",
        cacheFileName = "quran_mushaf_full_v1.pdf",
        totalPages = 620,
        minExpectedBytes = 1_000_000L,
        titleUrdu = "مصحف المدینہ النبویہ (٦٢٠ صفحات)",
        shortBadgeUrdu = "مصحف PDF (٦٢٠)",
        titleArabic = "القرآن الكريم - مصحف المدينة النبوية"
    )
}

private data class QuickQuranShortcut(
    val labelArabic: String,
    val labelUrdu: String,
    val surahNumber: Int,
    val mushafPage: Int
)

private val BELOVED_QURAN_SHORTCUTS = listOf(
    QuickQuranShortcut("سورة الفاتحة", "ص ١", 1, 1),
    QuickQuranShortcut("آية الكرسي", "ص ٤٢", 2, 42),
    QuickQuranShortcut("سورة الكهف", "ص ٢٩٣", 18, 293),
    QuickQuranShortcut("سورة يس", "ص ٤٤٠", 36, 440),
    QuickQuranShortcut("سورة الرحمن", "ص ٥٣١", 55, 531),
    QuickQuranShortcut("سورة الواقعة", "ص ٥٣٤", 56, 534),
    QuickQuranShortcut("سورة الملك", "ص ٥٦٢", 67, 562),
    QuickQuranShortcut("عمّ يتساءلون", "پارہ ٣٠", 78, 582)
)

private fun gridArabicStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Bold
): TextStyle = TextStyle(
    fontFamily = UthmanicHafsFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.2f).sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None
    )
)

private fun gridUrduStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Bold
): TextStyle = TextStyle(
    fontFamily = UrduFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.2f).sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

// =============================================================================================
// THREAD-SAFE PDF RENDERER HOLDER WITH IN-MEMORY SINGLETON CACHE FOR INSTANT ACCESS
// =============================================================================================
class MadinahPdfController(
    val edition: MushafPdfEdition,
    private val parcelFileDescriptor: ParcelFileDescriptor,
    val pdfRenderer: PdfRenderer
) {
    private val mutex = Mutex()
    val pageCount: Int get() = pdfRenderer.pageCount

    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024) { // 24 MB cache in KB
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (pageIndex < 0 || pageIndex >= pageCount) return@withContext null
        val safeWidth = targetWidthPx.coerceIn(720, 1920)
        val cacheKey = "${edition.name}_${pageIndex}_$safeWidth"
        synchronized(bitmapCache) {
            bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
        }

        mutex.withLock {
            synchronized(bitmapCache) {
                bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
            }
            try {
                pdfRenderer.openPage(pageIndex).use { page ->
                    val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.48f
                    val bitmapWidth = safeWidth
                    val bitmapHeight = (bitmapWidth * aspect).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    synchronized(bitmapCache) {
                        bitmapCache.put(cacheKey, bitmap)
                    }
                    bitmap
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}

private val pdfEditionLocks = ConcurrentHashMap<MushafPdfEdition, Mutex>()
private val cachedControllers = ConcurrentHashMap<MushafPdfEdition, MadinahPdfController>()

private fun getEditionMutex(edition: MushafPdfEdition): Mutex {
    return pdfEditionLocks.getOrPut(edition) { Mutex() }
}

/**
 * Opens (and caches in memory) the bundled 620-page Madinah Mushaf PDF (`MOBILE_INDEX_620`).
 * Also cleans up any previously cached 2nd PDF from internal storage to keep app storage minimal.
 */
suspend fun openBundledMadinahPdf(
    context: Context,
    edition: MushafPdfEdition = MushafPdfEdition.MOBILE_INDEX_620
): MadinahPdfController? = withContext(Dispatchers.IO) {
    cachedControllers[edition]?.let { return@withContext it }

    getEditionMutex(edition).withLock {
        cachedControllers[edition]?.let { return@withLock it }
        try {
            // Proactively delete any leftover 2nd PDF cache file to free storage
            File(context.filesDir, "quran_mushaf_classic_v1.pdf").delete()
            File(context.filesDir, "quran_mushaf_classic_v1.pdf.tmp").delete()

            // Feature #33: the PDF is not bundled any more — downloaded once and kept (verified)
            val outFile = com.example.data.local.MushafPdfStore.file(context)
            if (!com.example.data.local.MushafPdfStore.ensureDownloaded(context)) return@withLock null
            val pfd = ParcelFileDescriptor.open(outFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val controller = MadinahPdfController(edition, pfd, renderer)
            cachedControllers[edition] = controller
            controller
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Maps a standard Mushaf page (1..604) to its 0-based page index inside the 620-Page Madinah Mushaf PDF:
 * - PDF Page 1 (index 0): Interactive 114-Surah & 30-Para Grid Index
 * - PDF Page 2 (index 1): Combined Mushaf Page 1 & Page 2 (Al-Fatiha & Al-Baqarah 1..5)
 * - PDF Pages 3..604 (indices 2..603): Mushaf Pages 3..604 (`mushafPage - 1`)
 * - PDF Pages 605..620 (indices 604..619): Riwayah, Dabt, Waqf signs, and Surah Index Table
 */
fun mushafPageToPdfIndex(
    mushafPage: Int,
    edition: MushafPdfEdition = MushafPdfEdition.MOBILE_INDEX_620
): Int {
    return when {
        mushafPage in 1..604 -> mushafPage
        else -> mushafPage.coerceIn(0, edition.totalPages - 1)
    }
}

fun pdfIndexToMushafPage(
    pdfIndex: Int,
    edition: MushafPdfEdition = MushafPdfEdition.MOBILE_INDEX_620
): Int {
    return when {
        pdfIndex <= 1 -> 1
        pdfIndex in 2..604 -> pdfIndex
        else -> 604
    }
}

// =============================================================================================
// UPGRADED INTERACTIVE CHECKERBOARD QUICK-ACCESS GRID (114 SURAHS + 30 PARAS + LIVE FILTER)
// =============================================================================================
@Composable
fun MadinahQuickIndexGridContent(
    activeParaNumber: Int,
    activePdfEdition: MushafPdfEdition = MushafPdfEdition.MOBILE_INDEX_620,
    onSelectPdfEdition: (MushafPdfEdition) -> Unit = {},
    onSelectSurahPage: (surahNumber: Int, mushafPage: Int) -> Unit,
    onSelectParaPage: (paraNumber: Int, mushafPage: Int) -> Unit,
    onOpenCompleteParaContinuous: (paraNumber: Int) -> Unit,
    onOpenPdfPageIndex: (pdfPageIndex: Int) -> Unit,
    onOpenEditionAndPdfIndex: (MushafPdfEdition, Int) -> Unit = { _, idx ->
        onOpenPdfPageIndex(idx)
    },
    onSwitchToDetailedDirectory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickFilterQuery by remember { mutableStateOf("") }

    val matchingSurahNumbers = remember(quickFilterQuery) {
        val q = quickFilterQuery.trim().lowercase()
        if (q.isEmpty()) emptySet()
        else SurahDataset.allSurahs.filter { s ->
            s.number.toString() == q ||
                s.nameEnglish.lowercase().contains(q) ||
                s.nameArabic.contains(q) ||
                s.translationEnglish.lowercase().contains(q)
        }.map { it.number }.toSet()
    }

    val matchingParaNumbers = remember(quickFilterQuery) {
        val q = quickFilterQuery.trim().lowercase()
        if (q.isEmpty()) emptySet()
        else JuzDataset.allJuz.filter { j ->
            j.number.toString() == q ||
                j.nameTransliteration.lowercase().contains(q) ||
                j.nameArabic.contains(q) ||
                j.urduTitle.contains(q)
        }.map { it.number }.toSet()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F7EC))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // -----------------------------------------------------------------
        // TOP ADVANCED BAR: LIVE SEARCH FILTER + BELOVED SURAHS QUICK CHIPS
        // -----------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Compact Instant Search / Highlight Box
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MadinahOliveBorder),
                modifier = Modifier
                    .width(148.dp)
                    .height(26.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Filter Surahs or Paras",
                        tint = Color(0xFF072B19),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (quickFilterQuery.isEmpty()) {
                            Text(
                                text = "سورت / پارہ تلاش...",
                                style = gridUrduStyle(9.5f, FontWeight.Normal),
                                color = Color(0xFF64748B),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = quickFilterQuery,
                            onValueChange = { quickFilterQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            ),
                            cursorBrush = SolidColor(Color(0xFF072B19)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (quickFilterQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear",
                            tint = Color(0xFF64748B),
                            modifier = Modifier
                                .size(13.dp)
                                .clickable { quickFilterQuery = "" }
                        )
                    }
                }
            }

            // Beloved Surahs & Ayat-ul-Kursi 1-Tap Ribbon
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BELOVED_QURAN_SHORTCUTS.forEach { shortcut ->
                    Surface(
                        onClick = { onSelectSurahPage(shortcut.surahNumber, shortcut.mushafPage) },
                        shape = RoundedCornerShape(7.dp),
                        color = ClassicGreenCoverBg,
                        border = BorderStroke(0.8.dp, ClassicGoldFoil)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = shortcut.labelArabic,
                                style = gridArabicStyle(10.5f, FontWeight.Bold),
                                color = Color(0xFFFFE082),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = shortcut.labelUrdu,
                                style = gridUrduStyle(9f, FontWeight.Bold),
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        val precomputedSurahCells = remember {
            Array(114) { idx ->
                val num = idx + 1
                val s = SurahDataset.getSurahByNumber(num)
                val sp = JuzDataset.getStartPageForSurah(num)
                Triple(num, s?.nameArabic ?: "$num", sp)
            }
        }
        val precomputedParaStartPages = remember {
            IntArray(30) { idx ->
                JuzDataset.getJuz(idx + 1)?.startPage ?: 1
            }
        }

        // Outer Olive-Gold Rounded Double Border Frame (114 Surahs + 30 Paras Grid)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MadinahCellLight)
                .border(2.dp, MadinahOliveBorder, RoundedCornerShape(10.dp))
                .padding(3.dp)
                .border(0.9.dp, MadinahOliveBorder, RoundedCornerShape(7.dp))
                .padding(3.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // -----------------------------------------------------------------
                // PART 1: 114 SURAHS GRID (6 COLUMNS × 19 ROWS, COLUMN-MAJOR RTL)
                // -----------------------------------------------------------------
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .weight(0.84f)
                            .fillMaxWidth()
                            .border(1.dp, MadinahOliveBorder)
                    ) {
                        for (row in 0 until 19) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                for (col in 0 until 6) {
                                    val cellIdx = col * 19 + row
                                    val (surahNumber, arabicName, startPage) = precomputedSurahCells[cellIdx]
                                    val isMatched = surahNumber in matchingSurahNumbers
                                    val isLightCell = (row + col) % 2 == 0
                                    val cellBg = when {
                                        isMatched -> Color(0xFF065F46)
                                        isLightCell -> MadinahCellLight
                                        else -> MadinahCellOlive
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(cellBg)
                                            .border(
                                                width = if (isMatched) 1.2.dp else 0.45.dp,
                                                color = if (isMatched) Color(0xFFFFE082) else MadinahOliveBorder
                                            )
                                            .clickable {
                                                onSelectSurahPage(surahNumber, startPage)
                                            }
                                            .testTag("quick_grid_surah_$surahNumber"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = arabicName,
                                            style = gridArabicStyle(
                                                fontSizeSp = if (arabicName.length >= 8) 12.5f else 14f,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = if (isMatched) Color(0xFFFFE082) else Color(0xFF111827),
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.wrapContentSize(unbounded = true)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // -----------------------------------------------------------------
                // PART 2: 30 PARAS / JUZ GRID (10 COLUMNS × 3 ROWS, RTL 1..30)
                // -----------------------------------------------------------------
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .weight(0.16f)
                            .fillMaxWidth()
                            .border(1.dp, MadinahOliveBorder)
                    ) {
                        for (juzRow in 0 until 3) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                for (juzCol in 0 until 10) {
                                    val paraNumber = juzRow * 10 + juzCol + 1
                                    val startPage = precomputedParaStartPages[paraNumber - 1]
                                    val isSelectedPara = paraNumber == activeParaNumber || paraNumber in matchingParaNumbers
                                    val isLightCell = (juzRow + juzCol) % 2 == 0
                                    val cellBg = when {
                                        isSelectedPara -> Color(0xFF072B19)
                                        isLightCell -> MadinahCellLight
                                        else -> MadinahCellOlive
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(cellBg)
                                            .border(0.5.dp, MadinahOliveBorder)
                                            .clickable {
                                                onSelectParaPage(paraNumber, startPage)
                                            }
                                            .testTag("quick_grid_para_$paraNumber"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$paraNumber",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (isSelectedPara) Color(0xFFFFE082) else Color(0xFF111827),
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
}

// =============================================================================================
// CLEAN, UNOBSTRUCTED 620-PAGE MADINAH MUSHAF PDF VIEWER
// =============================================================================================
@Composable
fun OriginalMadinahPdfMushafViewer(
    pdfController: MadinahPdfController?,
    activePdfEdition: MushafPdfEdition = MushafPdfEdition.MOBILE_INDEX_620,
    onSwitchPdfEdition: (MushafPdfEdition) -> Unit = {},
    isLoadingPdf: Boolean,
    initialPdfPageIndex: Int,
    nightMode: Boolean,
    isPageBookmarked: Boolean = false,
    bookmarkedPagesCount: Int = 0,
    onTogglePageBookmark: () -> Unit = {},
    onOpenBookmarkedPagesSheet: () -> Unit = {},
    isPlayingAudio: Boolean = false,
    onTogglePageAudio: () -> Unit = {},
    onToggleTranslationDrawer: () -> Unit = {},
    onPdfPageChanged: (pdfPageIndex: Int, correspondingMushafPage: Int) -> Unit,
    onFallbackToInteractiveMushaf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val totalPdfPages = pdfController?.pageCount ?: activePdfEdition.totalPages

    val pdfPagerState = rememberPagerState(
        initialPage = initialPdfPageIndex.coerceIn(0, (totalPdfPages - 1).coerceAtLeast(0)),
        pageCount = { totalPdfPages }
    )

    LaunchedEffect(initialPdfPageIndex, totalPdfPages) {
        val target = initialPdfPageIndex.coerceIn(0, (totalPdfPages - 1).coerceAtLeast(0))
        if (pdfPagerState.currentPage != target) {
            pdfPagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pdfPagerState.currentPage) {
        val idx = pdfPagerState.currentPage
        onPdfPageChanged(idx, pdfIndexToMushafPage(idx, activePdfEdition))
    }

    fun jumpToPdfIndex(targetIndex: Int) {
        val clamped = targetIndex.coerceIn(0, (totalPdfPages - 1).coerceAtLeast(0))
        coroutineScope.launch {
            pdfPagerState.scrollToPage(clamped)
        }
    }

    val canvasBgColor = if (nightMode) Color(0xFF12161A) else Color(0xFFF4F9FC)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBgColor),
        contentAlignment = Alignment.Center
    ) {
        if (isLoadingPdf && pdfController == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val dl by com.example.data.local.MushafPdfStore.progress.collectAsState()
                CircularProgressIndicator(color = ClassicGoldFoil)
                Text(
                    text = if (dl.running) "مصحف PDF ڈاؤن لوڈ ہو رہا ہے: ${dl.percent}%" else "${activePdfEdition.titleUrdu} لوڈ ہو رہا ہے...",
                    style = gridUrduStyle(14f, FontWeight.Bold),
                    color = if (nightMode) Color.White else Color(0xFF072B19)
                )
                if (dl.running) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { dl.percent / 100f },
                        color = ClassicGoldFoil,
                        modifier = Modifier.width(220.dp)
                    )
                    Text(
                        text = "%.1f / %.1f MB — صرف ایک بار، پھر بغیر انٹرنیٹ".format(dl.done / 1_000_000f, dl.total / 1_000_000f),
                        style = gridUrduStyle(12f),
                        color = if (nightMode) Color.White.copy(alpha = 0.8f) else Color(0xFF4B5563)
                    )
                }
            }
        } else if (pdfController == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "انٹرایکٹو مصحف موڈ فعال ہے",
                    style = gridUrduStyle(15f, FontWeight.Bold),
                    color = Color(0xFF072B19)
                )
                // Feature #33: the PDF needs one download (15 MB); offline the text Mushaf is used
                Text(
                    text = "اصل مصحف PDF کے لیے ایک بار انٹرنیٹ درکار ہے (15 MB)",
                    style = gridUrduStyle(13f),
                    color = Color(0xFF6B7280)
                )
                Button(
                    onClick = { com.example.data.local.MushafPdfStore.retry() },
                    colors = ButtonDefaults.buttonColors(containerColor = ClassicGoldFoil),
                    modifier = Modifier.testTag("mushaf_pdf_retry")
                ) {
                    Text("⬇ مصحف PDF ڈاؤن لوڈ کریں", style = gridUrduStyle(12f), color = Color(0xFF072B19))
                }
                Button(
                    onClick = onFallbackToInteractiveMushaf,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF072B19))
                ) {
                    Text("انٹرایکٹو ١٥ سطری مصحف کھولیں", style = gridUrduStyle(12f))
                }
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pdfPagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("original_pdf_mushaf_pager")
                ) { pdfPageIdx ->
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        MadinahPdfSinglePageCanvas(
                            pdfController = pdfController,
                            edition = activePdfEdition,
                            pdfPageIndex = pdfPageIdx,
                            nightMode = nightMode,
                            onJumpToPdfPageIndex = { targetIdx -> jumpToPdfIndex(targetIdx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MadinahPdfSinglePageCanvas(
    pdfController: MadinahPdfController,
    edition: MushafPdfEdition,
    pdfPageIndex: Int,
    nightMode: Boolean,
    onJumpToPdfPageIndex: (Int) -> Unit
) {
    var containerWidthPx by remember { mutableIntStateOf(1080) }
    val renderWidthPx = (containerWidthPx * 1.65f).toInt().coerceIn(900, 1920)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.width > 0) {
                    containerWidthPx = size.width
                }
            },
        contentAlignment = Alignment.Center
    ) {

        var pageBitmap by remember(edition, pdfPageIndex, renderWidthPx) { mutableStateOf<Bitmap?>(null) }

        LaunchedEffect(edition, pdfPageIndex, renderWidthPx) {
            pageBitmap = pdfController.renderPage(pdfPageIndex, renderWidthPx)
            // Pre-warm adjacent pages in background so next/prev swipe is instant
            if (pdfPageIndex + 1 < pdfController.pageCount) {
                pdfController.renderPage(pdfPageIndex + 1, renderWidthPx)
            }
            if (pdfPageIndex - 1 >= 0) {
                pdfController.renderPage(pdfPageIndex - 1, renderWidthPx)
            }
        }

        var scale by remember(edition, pdfPageIndex) { mutableFloatStateOf(1f) }
        var offsetX by remember(edition, pdfPageIndex) { mutableFloatStateOf(0f) }
        var offsetY by remember(edition, pdfPageIndex) { mutableFloatStateOf(0f) }

        val invertColorMatrix = remember {
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        }

        val bmp = pageBitmap
        if (bmp == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = ClassicGoldFoil,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(32.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .let { baseModifier ->
                        if (scale > 1.01f) {
                            baseModifier.pointerInput(edition, pdfPageIndex) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 3.2f)
                                    scale = newScale
                                    if (newScale > 1f) {
                                        val maxDx = (size.width * (newScale - 1f)) / 2f
                                        val maxDy = (size.height * (newScale - 1f)) / 2f
                                        offsetX = (offsetX + pan.x).coerceIn(-maxDx, maxDx)
                                        offsetY = (offsetY + pan.y).coerceIn(-maxDy, maxDy)
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                }
                            }
                        } else {
                            baseModifier
                        }
                    }
                    .pointerInput(edition, pdfPageIndex, scale) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 1.85f
                                }
                            },
                            onTap = { tapOffset ->
                                val normX = (tapOffset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val normY = (tapOffset.y / size.height.toFloat()).coerceIn(0f, 1f)

                                if (pdfPageIndex == 0 && scale <= 1.05f) {
                                    val gridMinX = 0.045f
                                    val gridMaxX = 0.955f
                                    if (normX in gridMinX..gridMaxX) {
                                        val relXFromRight = ((gridMaxX - normX) / (gridMaxX - gridMinX)).coerceIn(0f, 0.999f)
                                        if (normY in 0.032f..0.818f) {
                                            val relY = ((normY - 0.032f) / (0.818f - 0.032f)).coerceIn(0f, 0.999f)
                                            val col = (relXFromRight * 6f).toInt().coerceIn(0, 5)
                                            val row = (relY * 19f).toInt().coerceIn(0, 18)
                                            val surahNumber = (col * 19 + row + 1).coerceIn(1, 114)
                                            val startPage = JuzDataset.getStartPageForSurah(surahNumber)
                                            onJumpToPdfPageIndex(mushafPageToPdfIndex(startPage, edition))
                                        } else if (normY in 0.822f..0.968f) {
                                            val relY = ((normY - 0.822f) / (0.968f - 0.822f)).coerceIn(0f, 0.999f)
                                            val col = (relXFromRight * 10f).toInt().coerceIn(0, 9)
                                            val row = (relY * 3f).toInt().coerceIn(0, 2)
                                            val paraNumber = (row * 10 + col + 1).coerceIn(1, 30)
                                            val startPage = JuzDataset.getJuz(paraNumber)?.startPage ?: 1
                                            onJumpToPdfPageIndex(mushafPageToPdfIndex(startPage, edition))
                                        }
                                    }
                                } else if (pdfPageIndex in 1..603 && scale <= 1.05f) {
                                    if (normY <= 0.065f) {
                                        onJumpToPdfPageIndex(0)
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "${edition.titleArabic} Page ${pdfPageIndex + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = if (nightMode) ColorFilter.colorMatrix(invertColorMatrix) else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                )
            }
        }
    }
}
