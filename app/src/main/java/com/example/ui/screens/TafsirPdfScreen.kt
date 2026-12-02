package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.dataset.SurahDataset
import com.example.data.local.TafsirPdfStore
import com.example.ui.theme.UrduFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shows a scanned tafsir book (e.g. Zia-ul-Quran) for one surah, page by page, exactly as printed.
 * The surah's PDF is downloaded once (only this surah) and then works offline.
 * Swipe right-to-left like an Urdu book; double-tap or pinch to zoom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirPdfScreen(
    bookKey: String,
    surahNumber: Int,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val book = remember(bookKey) { TafsirPdfStore.bookByKey(bookKey) }
    val entry = remember(book, surahNumber) { book?.let { TafsirPdfStore.entry(context, it, surahNumber) } }
    val surah = remember(surahNumber) { SurahDataset.getSurahByNumber(surahNumber) }
    val progress by TafsirPdfStore.progress.collectAsStateWithLifecycle()

    var attempt by remember { mutableIntStateOf(0) }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(book, entry, attempt) {
        failed = false
        if (book == null || entry == null) { failed = true; return@LaunchedEffect }
        val f = TafsirPdfStore.ensureDownloaded(context, book, surahNumber)
        pdfFile = f
        failed = f == null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${book?.titleUrdu ?: "تفسیر"} • سورۃ ${surah?.nameArabic ?: surahNumber}",
                            fontFamily = UrduFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        if (entry != null) {
                            Text(
                                text = "جلد ${entry.fromJild} • صفحہ ${entry.fromPage} سے • ${entry.pages} صفحات",
                                fontFamily = UrduFontFamily,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                // Dark green like the rest of the app: the status bar icons are light, so a white bar hid the clock
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0B3D29),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFF5F3EA)),
            contentAlignment = Alignment.Center
        ) {
            val file = pdfFile
            when {
                file != null -> TafsirPdfPager(file = file, sharedWith = entry?.sharedWith.orEmpty())
                failed -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    val notYet = progress.notOnServer && progress.key.endsWith(entry?.file ?: "-")
                    Text(
                        text = when {
                            entry == null -> "اس سورت کے صفحات دستیاب نہیں۔"
                            notYet -> "📖 ${book?.titleUrdu ?: "تفسیر"} کے اصل صفحات جلد دستیاب ہوں گے۔\nتب تک پچھلی اسکرین پر اس کی تفسیر کا متن پڑھیں۔"
                            else -> "صفحات ڈاؤن لوڈ نہیں ہو سکے۔ انٹرنیٹ چیک کر کے دوبارہ کوشش کریں۔"
                        },
                        fontFamily = UrduFontFamily,
                        textAlign = TextAlign.Center
                    )
                    if (progress.message.isNotBlank() && !notYet) {
                        Text(progress.message, fontSize = 11.sp, color = Color.Gray)
                    }
                    if (entry != null) {
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { attempt++ }) { Text("دوبارہ کوشش کریں", fontFamily = UrduFontFamily) }
                    }
                }
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    val mine = progress.running && progress.key.endsWith(entry?.file ?: "-")
                    Text(
                        text = "سورت کے صفحات ڈاؤن لوڈ ہو رہے ہیں (صرف ایک بار)…",
                        fontFamily = UrduFontFamily,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    if (mine && progress.total > 0) {
                        LinearProgressIndicator(
                            progress = { progress.percent / 100f },
                            modifier = Modifier.fillMaxWidth(0.7f)
                        )
                        Text(
                            "${progress.percent}%  •  ${"%.1f".format(java.util.Locale.US, progress.done / 1e6)} / ${"%.1f".format(java.util.Locale.US, progress.total / 1e6)} MB",
                            fontSize = 12.sp
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirPdfPager(file: File, sharedWith: List<Int>) {
    val holder = remember(file) { PdfHolder.open(file) }
    DisposableEffect(holder) { onDispose { holder?.close() } }
    if (holder == null) {
        Text("PDF نہیں کھل سکی", fontFamily = UrduFontFamily)
        return
    }
    val pagerState = rememberPagerState(pageCount = { holder.pageCount })
    Column(Modifier.fillMaxSize()) {
        if (sharedWith.isNotEmpty()) {
            Text(
                text = "ان صفحات میں سورۃ ${sharedWith.joinToString("، ")} کی تفسیر بھی شامل ہے۔",
                fontFamily = UrduFontFamily,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                textAlign = TextAlign.Center
            )
        }
        // reverseLayout: the next page comes from the left, like turning pages of an Urdu book
        HorizontalPager(
            state = pagerState,
            reverseLayout = true,
            beyondViewportPageCount = 1,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { index ->
            ZoomablePdfPage(holder = holder, index = index)
        }
        Text(
            text = "صفحہ ${pagerState.currentPage + 1} / ${holder.pageCount}",
            fontFamily = UrduFontFamily,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(6.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ZoomablePdfPage(holder: PdfHolder, index: Int) {
    var widthPx by remember { mutableIntStateOf(0) }
    var bitmap by remember(index) { mutableStateOf<Bitmap?>(null) }
    var scale by remember(index) { mutableFloatStateOf(1f) }
    var offsetX by remember(index) { mutableFloatStateOf(0f) }
    var offsetY by remember(index) { mutableFloatStateOf(0f) }

    LaunchedEffect(index, widthPx) {
        if (widthPx > 0) bitmap = holder.render(index, (widthPx * 1.25f).toInt())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { widthPx = it.width }
            .let { m ->
                if (scale > 1.01f) m.pointerInput(index) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val s = (scale * zoom).coerceIn(1f, 4f)
                        scale = s
                        val maxDx = size.width * (s - 1f) / 2f
                        val maxDy = size.height * (s - 1f) / 2f
                        offsetX = (offsetX + pan.x).coerceIn(-maxDx, maxDx)
                        offsetY = (offsetY + pan.y).coerceIn(-maxDy, maxDy)
                        if (s <= 1.01f) { offsetX = 0f; offsetY = 0f }
                    }
                } else m
            }
            .pointerInput(index) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1.05f) { scale = 1f; offsetX = 0f; offsetY = 0f } else scale = 2.2f
                })
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp == null) {
            CircularProgressIndicator()
        } else {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Tafsir page ${index + 1}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
            )
        }
    }
}

/** PdfRenderer allows one open page at a time, so rendering and closing share one lock. */
private class PdfHolder(private val pfd: ParcelFileDescriptor, private val renderer: PdfRenderer) {
    private var closed = false
    val pageCount: Int get() = renderer.pageCount

    suspend fun render(index: Int, targetWidth: Int): Bitmap? = withContext(Dispatchers.IO) {
        synchronized(this@PdfHolder) {
            if (closed || index !in 0 until pageCount) return@synchronized null
            try {
                renderer.openPage(index).use { page ->
                    // up to 1600 px wide: sharp enough for 2x zoom, and 3 pages in memory stay under ~35 MB
                    val w = targetWidth.coerceIn(600, 1600)
                    val h = (w * page.height.toFloat() / page.width.coerceAtLeast(1)).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    fun close() = synchronized(this) {
        if (closed) return@synchronized
        closed = true
        try { renderer.close() } catch (_: Exception) {}
        try { pfd.close() } catch (_: Exception) {}
    }

    companion object {
        fun open(file: File): PdfHolder? = try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            PdfHolder(pfd, PdfRenderer(pfd))
        } catch (e: Exception) {
            null
        }
    }
}
