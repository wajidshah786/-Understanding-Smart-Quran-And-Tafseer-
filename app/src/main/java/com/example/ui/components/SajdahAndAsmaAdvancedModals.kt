package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.dataset.AllahName
import com.example.data.dataset.AsmaUlHusnaDataset
import com.example.data.dataset.QuranSajdahDataset
import com.example.data.dataset.SajdahVerse
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import java.util.Locale

private val RoyalEmeraldDark = Color(0xFF042417)
private val RoyalEmeraldMid = Color(0xFF0A3D26)
private val RoyalEmeraldLight = Color(0xFF135D3B)
private val RoyalGold = Color(0xFFD4AF37)
private val RoyalGoldBright = Color(0xFFFFD54F)
private val RoyalParchmentBg = Color(0xFFFAF7F0)
private val RoyalCardSurface = Color(0xFFFFFDF9)
private val RoyalVerseBoxBg = Color(0xFFFBF6E9)

@Composable
private fun CompactIslamicSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFD6CFC2))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = RoyalEmeraldMid,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholderText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.5.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = RoyalEmeraldDark,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(RoyalEmeraldMid),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Clear,
                    contentDescription = "Clear",
                    tint = Color(0xFF64748B),
                    modifier = Modifier
                        .size(17.dp)
                        .clickable { onValueChange("") }
                )
            }
        }
    }
}

// =============================================================================================
// 1. FULL-BLEED ROYAL DIALOG WRAPPERS FOR APP DRAWER
// =============================================================================================
@Composable
fun UpgradedSajdahVersesDialog(
    onDismiss: () -> Unit,
    onSelectSajdah: (Int, Int) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("upgraded_sajdah_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = RoyalParchmentBg,
            border = BorderStroke(1.4.dp, Brush.linearGradient(listOf(RoyalGold, Color(0xFFB45309), RoyalGold))),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp
        ) {
            AdvancedSajdahVersesContent(
                onSelectSajdah = onSelectSajdah,
                onClose = onDismiss,
                showModalHeader = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun UpgradedAsmaUlHusnaDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("upgraded_asma_ul_husna_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = RoyalParchmentBg,
            border = BorderStroke(1.4.dp, Brush.linearGradient(listOf(RoyalGold, Color(0xFFB45309), RoyalGold))),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp
        ) {
            AdvancedAsmaUlHusnaContent(
                onClose = onDismiss,
                showModalHeader = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// =============================================================================================
// 2. SHARED ADVANCED 15 QURANIC SAJDAH VERSES CONTENT (MODAL + LIBRARY SCREEN)
// =============================================================================================
@Composable
fun AdvancedSajdahVersesContent(
    onSelectSajdah: (Int, Int) -> Unit,
    onClose: (() -> Unit)? = null,
    showModalHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("quran_sajdah_tracker_prefs", Context.MODE_PRIVATE)
    }

    var completedIds by remember {
        val saved = prefs.getStringSet("completed_sajdah_ids", emptySet()) ?: emptySet()
        mutableStateOf(saved.mapNotNull { it.toIntOrNull() }.toSet())
    }

    fun toggleSajdahCompleted(id: Int) {
        val next = if (id in completedIds) completedIds - id else completedIds + id
        completedIds = next
        prefs.edit().putStringSet("completed_sajdah_ids", next.map { it.toString() }.toSet()).apply()
    }

    val allSajdahs = remember { QuranSajdahDataset.sajdahVerses }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, WAJIB, SUNNAH, JUZ30, DONE
    var showMasnoonDuaCard by remember { mutableStateOf(false) }
    var showEnglishTranslation by remember { mutableStateOf(true) }

    // Streaming audio player for Sajdah verses + TTS fallback for Dua
    var playingSajdahId by remember { mutableStateOf<Int?>(null) }
    var loadingSajdahId by remember { mutableStateOf<Int?>(null) }
    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance?.language = Locale("ar")
            }
        }
        ttsRef.value = ttsInstance
        onDispose {
            try {
                mediaPlayerRef.value?.stop()
                mediaPlayerRef.value?.release()
            } catch (e: Exception) { com.example.util.SafeLog.ignored("SajdahAndAsmaAdvancedModals", e) }
            mediaPlayerRef.value = null
            ttsInstance?.stop()
            ttsInstance?.shutdown()
        }
    }

    fun stopCurrentAudio() {
        try {
            mediaPlayerRef.value?.stop()
            mediaPlayerRef.value?.release()
        } catch (e: Exception) { com.example.util.SafeLog.ignored("SajdahAndAsmaAdvancedModals", e) }
        mediaPlayerRef.value = null
        playingSajdahId = null
        loadingSajdahId = null
    }

    fun playSajdahAudio(sajdah: SajdahVerse) {
        if (playingSajdahId == sajdah.id || loadingSajdahId == sajdah.id) {
            stopCurrentAudio()
            return
        }
        stopCurrentAudio()
        loadingSajdahId = sajdah.id
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(com.example.audio.AudioCache.dataSourceFor(sajdah.audioUrl))
                setOnPreparedListener { player ->
                    loadingSajdahId = null
                    playingSajdahId = sajdah.id
                    player.start()
                }
                setOnCompletionListener {
                    playingSajdahId = null
                    loadingSajdahId = null
                }
                setOnErrorListener { _, _, _ ->
                    loadingSajdahId = null
                    playingSajdahId = null
                    ttsRef.value?.speak(sajdah.arabicSnippet, TextToSpeech.QUEUE_FLUSH, null, "sajdah_${sajdah.id}")
                    Toast.makeText(context, "آڈیو تلاوت چل رہی ہے", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayerRef.value = mp
        } catch (_: Exception) {
            loadingSajdahId = null
            playingSajdahId = null
            ttsRef.value?.speak(sajdah.arabicSnippet, TextToSpeech.QUEUE_FLUSH, null, "sajdah_${sajdah.id}")
        }
    }

    val filteredSajdahs = remember(allSajdahs, searchQuery, selectedFilter, completedIds) {
        allSajdahs.filter { s ->
            val matchesFilter = when (selectedFilter) {
                "WAJIB" -> s.isHanafiWajib
                "SUNNAH" -> !s.isHanafiWajib
                "JUZ30" -> s.juzNumber == 30
                "DONE" -> s.id in completedIds
                else -> true
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                s.surahNameEnglish.lowercase().contains(q) ||
                s.surahNameArabic.contains(q) ||
                s.surahNameUrdu.contains(q) ||
                s.urduTranslation.contains(q) ||
                s.englishTranslation.lowercase().contains(q) ||
                "${s.surahNumber}:${s.ayahNumber}".contains(q) ||
                s.juzNumber.toString() == q
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RoyalParchmentBg)
    ) {
        // -----------------------------------------------------------------
        // 1. LUXURY EMERALD & GOLD HEADER
        // -----------------------------------------------------------------
        if (showModalHeader) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(RoyalEmeraldDark, RoyalEmeraldMid, RoyalEmeraldLight)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RoyalGoldBright.copy(alpha = 0.16f))
                                    .border(1.dp, RoyalGoldBright.copy(alpha = 0.75f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "۩",
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalGoldBright
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "آیاتِ سجدہ تلاوت • 15 Sajdah Verses",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = RoyalGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "١٤ واجب (حنفیہ) • ١ سنت (شافعیہ) • مع تلاوت، ترجمہ و مسنون دعا",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.5.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onClose != null) {
                            Surface(
                                onClick = {
                                    stopCurrentAudio()
                                    onClose()
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, RoyalGoldBright.copy(alpha = 0.5f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Live Progress & Quick Toggle Bar inside Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, RoyalGoldBright.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = RoyalGoldBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ادا شدہ سجدے: ${completedIds.size} / 15",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { showMasnoonDuaCard = !showMasnoonDuaCard },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showMasnoonDuaCard) RoyalGoldBright else Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, RoyalGoldBright.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (showMasnoonDuaCard) "مسنون دعا ✓" else "مسنون دعا و طریقہ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (showMasnoonDuaCard) RoyalEmeraldDark else Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                onClick = { showEnglishTranslation = !showEnglishTranslation },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showEnglishTranslation) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = if (showEnglishTranslation) "اردو + EN" else "صرف اردو",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // -----------------------------------------------------------------
        // 2. COMPACT SEARCH & FIQH FILTER CHIPS BAR (ZERO EXTRA SPACE)
        // -----------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            CompactIslamicSearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholderText = "سورت، پارہ یا آیت تلاش کریں (مثلاً الاعراف، الحج، العلق)..."
            )

            Spacer(modifier = Modifier.height(5.dp))

            val filterTabs = listOf(
                Triple("ALL", "تمام آیات (15)", 15),
                Triple("WAJIB", "واجب حنفیہ (14)", 14),
                Triple("SUNNAH", "سنت شافعیہ (1)", 1),
                Triple("JUZ30", "پارہ ٣٠ (2)", 2),
                Triple("DONE", "ادا شدہ (${completedIds.size})", completedIds.size)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterTabs.forEach { (key, labelUr, _) ->
                    val isSelected = selectedFilter == key
                    Surface(
                        onClick = { selectedFilter = key },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) RoyalEmeraldMid else Color.White,
                        border = BorderStroke(
                            if (isSelected) 1.dp else 0.8.dp,
                            if (isSelected) RoyalGold else Color(0xFFCBD5E1)
                        )
                    ) {
                        Text(
                            text = labelUr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false,
                            color = if (isSelected) RoyalGoldBright else Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Masnoon Dua quick toggle pill for both Library Tab and Modal
                Surface(
                    onClick = { showMasnoonDuaCard = !showMasnoonDuaCard },
                    shape = RoundedCornerShape(9.dp),
                    color = if (showMasnoonDuaCard) Color(0xFFFEF3C7) else Color.White,
                    border = BorderStroke(0.9.dp, RoyalGold)
                ) {
                    Text(
                        text = if (showMasnoonDuaCard) "مسنون دعا ▲" else "مسنون دعا و طریقہ ▼",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // -----------------------------------------------------------------
        // 3. SCROLLABLE LIST OF MASNOON DUA + 15 SAJDAH VERSES
        // -----------------------------------------------------------------
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp)
        ) {
            // Expandable Masnoon Dua of Sajdah Tilawat Card
            item(key = "masnoon_sajdah_dua_card") {
                AnimatedVisibility(
                    visible = showMasnoonDuaCard,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBF0)),
                        border = BorderStroke(1.2.dp, RoyalGold),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "مسنون دعائے سجدہ تلاوت اور طریقہ",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = RoyalEmeraldMid
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        onClick = {
                                            ttsRef.value?.speak(
                                                QuranSajdahDataset.SAJDAH_DUA_ARABIC,
                                                TextToSpeech.QUEUE_FLUSH,
                                                null,
                                                "sajdah_dua"
                                            )
                                            Toast.makeText(context, "مسنون دعا کی تلاوت", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = RoyalEmeraldMid.copy(alpha = 0.1f),
                                        border = BorderStroke(0.7.dp, RoyalEmeraldMid.copy(alpha = 0.3f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Listen Dua",
                                                tint = RoyalEmeraldMid,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "سنیں",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = RoyalEmeraldMid
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            copyTextToClipboard(
                                                context,
                                                "دعائے سجدہ تلاوت",
                                                "${QuranSajdahDataset.SAJDAH_DUA_ARABIC}\n${QuranSajdahDataset.SAJDAH_DUA_URDU}"
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = RoyalGold.copy(alpha = 0.18f),
                                        border = BorderStroke(0.7.dp, RoyalGold)
                                    ) {
                                        Text(
                                            text = "کاپی",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color(0xFF78350F),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = QuranSajdahDataset.SAJDAH_TASBEEH_ARABIC,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = UthmanicHafsFontFamily,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFFB45309),
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = QuranSajdahDataset.SAJDAH_DUA_ARABIC,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = UthmanicHafsFontFamily,
                                            fontSize = 19.sp,
                                            lineHeight = 30.sp
                                        ),
                                        color = RoyalEmeraldDark,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = QuranSajdahDataset.SAJDAH_DUA_URDU,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    textDirection = TextDirection.Rtl
                                ),
                                color = Color(0xFF1E293B),
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "طریقہ: باوضو قبلہ رخ کھڑے ہو کر یا بیٹھ کر ہاتھ اٹھائے بغیر «اللّٰہُ اَکبَر» کہہ کر ایک سجدہ کریں، سجدے میں تسبیح و دعا پڑھیں اور «اللّٰہُ اَکبَر» کہتے ہوئے سر اٹھائیں (نہ تشہد ہے نہ سلام)۔",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    textDirection = TextDirection.Rtl
                                ),
                                color = RoyalEmeraldMid,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (filteredSajdahs.isEmpty()) {
                item(key = "empty_sajdah_state") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = RoyalEmeraldMid,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "اس فلٹر میں کوئی آیتِ سجدہ نہیں ملی",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = RoyalEmeraldMid
                            )
                        }
                    }
                }
            } else {
                items(filteredSajdahs, key = { it.id }) { sajdah ->
                    val isCompleted = sajdah.id in completedIds
                    val isPlaying = playingSajdahId == sajdah.id
                    val isLoading = loadingSajdahId == sajdah.id

                    Card(
                        onClick = {
                            stopCurrentAudio()
                            onSelectSajdah(sajdah.surahNumber, sajdah.ayahNumber)
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCompleted) Color(0xFFF3FAF6) else RoyalCardSurface
                        ),
                        border = BorderStroke(
                            width = if (isPlaying || isCompleted) 1.4.dp else 1.dp,
                            color = when {
                                isPlaying -> RoyalGold
                                isCompleted -> Color(0xFF16A34A)
                                else -> RoyalGold.copy(alpha = 0.55f)
                            }
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sajdah_verse_card_${sajdah.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            // Top Header Row: Medallion + Surah Info + Ruling Badge + Arabic Surah Name (NEVER WRAPS VERTICALLY)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Gold/Emerald Number Medallion
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(RoyalEmeraldDark, RoyalEmeraldMid)
                                                )
                                            )
                                            .border(1.dp, RoyalGold, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${sajdah.id}",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp
                                            ),
                                            color = RoyalGoldBright
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${sajdah.surahNameEnglish} (${sajdah.surahNumber}:${sajdah.ayahNumber})",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.5.sp
                                            ),
                                            color = RoyalEmeraldDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = if (sajdah.isHanafiWajib) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                                                border = BorderStroke(
                                                    0.7.dp,
                                                    if (sajdah.isHanafiWajib) Color(0xFF16A34A) else Color(0xFFD97706)
                                                )
                                            ) {
                                                Text(
                                                    text = if (sajdah.isHanafiWajib) "واجب (حنفیہ)" else "سنت (شافعیہ)",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    color = if (sajdah.isHanafiWajib) Color(0xFF166534) else Color(0xFF92400E),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }

                                            Text(
                                                text = "پارہ ${sajdah.juzNumber} • صفحہ ${sajdah.mushafPage}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.5.sp,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color(0xFF475569),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Right Arabic Surah Calligraphic Pill
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = RoyalVerseBoxBg,
                                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "سُورَةُ ${sajdah.surahNameArabic}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = UthmanicHafsFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        color = RoyalEmeraldMid,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(7.dp))

                            // Illuminated Quranic Verse Box
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = RoyalVerseBoxBg,
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = sajdah.arabicSnippet,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontSize = 21.sp,
                                        lineHeight = 35.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        textDirection = TextDirection.Rtl
                                    ),
                                    color = Color(0xFF0F172A),
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Urdu Translation (Kanzul Iman) - Full Unclipped Nastaleeq
                            Text(
                                text = sajdah.urduTranslation,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 16.5.sp,
                                    lineHeight = 26.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    textDirection = TextDirection.Rtl
                                ),
                                color = RoyalEmeraldMid,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (showEnglishTranslation) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sajdah.englishTranslation,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = Color(0xFF475569),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (sajdah.spiritualThemeUrdu.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF0FDF4),
                                    border = BorderStroke(0.7.dp, Color(0xFFBBF7D0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "✦ حکمتِ سجدہ: ${sajdah.spiritualThemeUrdu}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.5.sp,
                                            lineHeight = 20.sp,
                                            textDirection = TextDirection.Rtl
                                        ),
                                        color = Color(0xFF166534),
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.7.dp)
                            Spacer(modifier = Modifier.height(8.dp))

                            // Interactive Action Buttons Row (Listen, Mark Done, Copy, Open in Quran)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Audio Recitation Button
                                    Surface(
                                        onClick = { playSajdahAudio(sajdah) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isPlaying) RoyalGold else RoyalEmeraldMid.copy(alpha = 0.10f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isPlaying) Color(0xFFB45309) else RoyalEmeraldMid.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isLoading -> Icons.Filled.HourglassEmpty
                                                    isPlaying -> Icons.Filled.Stop
                                                    else -> Icons.Filled.PlayArrow
                                                },
                                                contentDescription = "Play Audio",
                                                tint = if (isPlaying) RoyalEmeraldDark else RoyalEmeraldMid,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = when {
                                                    isLoading -> "لوڈ..."
                                                    isPlaying -> "روکیں"
                                                    else -> "تلاوت سنیں"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isPlaying) RoyalEmeraldDark else RoyalEmeraldMid
                                            )
                                        }
                                    }

                                    // Sajdah Performed Toggle
                                    Surface(
                                        onClick = { toggleSajdahCompleted(sajdah.id) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isCompleted) Color(0xFF16A34A) else Color(0xFFF1F5F9),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isCompleted) Color(0xFF15803D) else Color(0xFFCBD5E1)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = "Mark Sajdah Done",
                                                tint = if (isCompleted) Color.White else Color(0xFF475569),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isCompleted) "سجدہ ادا شدہ" else "ادا کریں",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isCompleted) Color.White else Color(0xFF334155)
                                            )
                                        }
                                    }

                                    // Copy Button
                                    Surface(
                                        onClick = {
                                            copyTextToClipboard(
                                                context,
                                                "Sajdah Verse ${sajdah.surahNumber}:${sajdah.ayahNumber}",
                                                "${sajdah.arabicSnippet}\n${sajdah.urduTranslation}\n${sajdah.englishTranslation}\n— Surah ${sajdah.surahNameEnglish} (${sajdah.surahNumber}:${sajdah.ayahNumber})"
                                            )
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(0.8.dp, Color(0xFFCBD5E1))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy Verse",
                                            tint = Color(0xFF475569),
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                                .size(14.dp)
                                        )
                                    }
                                }

                                // Primary Open in Surah Button
                                Surface(
                                    onClick = {
                                        stopCurrentAudio()
                                        onSelectSajdah(sajdah.surahNumber, sajdah.ayahNumber)
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = RoyalEmeraldMid,
                                    border = BorderStroke(0.9.dp, RoyalGold)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "مصحف میں کھولیں ❯",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = RoyalGoldBright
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
// 3. SHARED ADVANCED 99 NAMES OF ALLAH (ASMA-UL-HUSNA) CONTENT (MODAL + LIBRARY SCREEN)
// =============================================================================================
@Composable
fun AdvancedAsmaUlHusnaContent(
    onClose: (() -> Unit)? = null,
    showModalHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("asma_ul_husna_wird_prefs", Context.MODE_PRIVATE)
    }

    var favoriteNumbers by remember {
        val saved = prefs.getStringSet("favorite_asma_numbers", emptySet()) ?: emptySet()
        mutableStateOf(saved.mapNotNull { it.toIntOrNull() }.toSet())
    }

    val wirdCounts = remember {
        mutableStateMapOf<Int, Int>().apply {
            for (i in 1..99) {
                val c = prefs.getInt("wird_count_$i", 0)
                if (c > 0) put(i, c)
            }
        }
    }

    fun toggleFavorite(number: Int) {
        val next = if (number in favoriteNumbers) favoriteNumbers - number else favoriteNumbers + number
        favoriteNumbers = next
        prefs.edit().putStringSet("favorite_asma_numbers", next.map { it.toString() }.toSet()).apply()
    }

    fun incrementWird(name: AllahName) {
        val current = wirdCounts[name.number] ?: 0
        val next = current + 1
        wirdCounts[name.number] = next
        prefs.edit().putInt("wird_count_${name.number}", next).apply()
        if (next == name.wirdTarget) {
            Toast.makeText(
                context,
                "ماشاء اللّٰہ! ${name.yaInvocation} کا وظیفہ (${name.wirdTarget}) مکمل ہوا",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun resetWird(number: Int) {
        wirdCounts[number] = 0
        prefs.edit().putInt("wird_count_$number", 0).apply()
    }

    val allNames = remember { AsmaUlHusnaDataset.names }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") } // ALL, FAV, Mercy, Majesty, Creation, Wisdom, Forgiveness
    var isGridView by remember { mutableStateOf(false) }
    var expandedNameNumber by remember { mutableStateOf<Int?>(null) }
    var showHadithBanner by remember { mutableStateOf(true) }

    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance?.language = Locale("ar")
            }
        }
        ttsRef.value = ttsInstance
        onDispose {
            ttsInstance?.stop()
            ttsInstance?.shutdown()
        }
    }

    fun speakAllahName(name: AllahName) {
        ttsRef.value?.speak(
            "${name.arabic} ، ${name.yaInvocation}",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "asma_${name.number}"
        )
    }

    val filteredNames = remember(allNames, searchQuery, selectedCategory, favoriteNumbers) {
        allNames.filter { item ->
            val matchesCat = when (selectedCategory) {
                "FAV" -> item.number in favoriteNumbers
                "ALL" -> true
                else -> item.categoryKey.equals(selectedCategory, ignoreCase = true)
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                item.number.toString() == q ||
                item.transliteration.lowercase().contains(q) ||
                item.englishMeaning.lowercase().contains(q) ||
                item.urduMeaning.contains(q) ||
                item.arabic.contains(q) ||
                item.fazilatUrdu.contains(q)
            matchesCat && matchesQuery
        }
    }

    val totalWirdRecited = wirdCounts.values.sum()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RoyalParchmentBg)
    ) {
        // -----------------------------------------------------------------
        // 1. LUXURY EMERALD & GOLD HEADER
        // -----------------------------------------------------------------
        if (showModalHeader) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(RoyalEmeraldDark, RoyalEmeraldMid, RoyalEmeraldLight)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RoyalGoldBright.copy(alpha = 0.18f))
                                    .border(1.dp, RoyalGoldBright.copy(alpha = 0.8f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "اللّٰه",
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalGoldBright
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "أَسْمَاءُ اللّٰهِ الْحُسْنٰى • 99 Names of Allah",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 18.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = RoyalGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "مع مکمل اردو و انگریزی مفہوم، فضیلت، وظیفہ اور تسبیح کاؤنٹر",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.5.sp
                                    ),
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (onClose != null) {
                            Surface(
                                onClick = onClose,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, RoyalGoldBright.copy(alpha = 0.5f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Header Controls: Total Wird Counter + Hadith Toggle + Grid/Card View Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, RoyalGoldBright.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stars,
                                    contentDescription = null,
                                    tint = RoyalGoldBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "مجموعی تسبیح: $totalWirdRecited • پسندیدہ: ${favoriteNumbers.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { showHadithBanner = !showHadithBanner },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showHadithBanner) RoyalGoldBright else Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, RoyalGoldBright.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "حدیثِ نبوی ﷺ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (showHadithBanner) RoyalEmeraldDark else Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                onClick = { isGridView = !isGridView },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                                        contentDescription = "Toggle View",
                                        tint = RoyalGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isGridView) "لسٹ ویو" else "گرڈ ویو",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // -----------------------------------------------------------------
        // 2. COMPACT SEARCH BAR + CATEGORY FILTER CHIPS (NO EXTRA SPACE)
        // -----------------------------------------------------------------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            CompactIslamicSearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholderText = "اسمِ الٰہی، اردو/انگریزی معنی یا وظیفہ تلاش کریں..."
            )

            Spacer(modifier = Modifier.height(5.dp))

            val categories = listOf(
                "ALL" to "تمام (99)",
                "FAV" to "پسندیدہ ★ (${favoriteNumbers.size})",
                "Mercy" to "رحمت و کرم",
                "Majesty" to "عظمت و جلال",
                "Forgiveness" to "مغفرت و عطا",
                "Wisdom" to "علم و حکمت",
                "Creation" to "قدرت و تخلیق"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                categories.forEach { (catKey, labelUr) ->
                    val isSelected = selectedCategory == catKey
                    Surface(
                        onClick = { selectedCategory = catKey },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) RoyalEmeraldMid else Color.White,
                        border = BorderStroke(
                            if (isSelected) 1.dp else 0.8.dp,
                            if (isSelected) RoyalGold else Color(0xFFCBD5E1)
                        )
                    ) {
                        Text(
                            text = labelUr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            softWrap = false,
                            color = if (isSelected) RoyalGoldBright else Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Quick Grid/List View Toggle Pill
                Surface(
                    onClick = { isGridView = !isGridView },
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(0.9.dp, RoyalGold)
                ) {
                    Text(
                        text = if (isGridView) "لسٹ ویو" else "گرڈ ویو ⊞",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // -----------------------------------------------------------------
        // 3. 99 NAMES LIST / 2-COLUMN GRID (HADITH SCROLLS NATURALLY INSIDE LIST)
        // -----------------------------------------------------------------
        if (filteredNames.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = RoyalEmeraldMid,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "اس تلاش میں کوئی اسمِ مبارک نہیں ملا",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = RoyalEmeraldMid
                    )
                }
            }
        } else if (isGridView) {
            // 2-Column Royal Calligraphic Grid Mode
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp)
            ) {
                items(filteredNames, key = { it.number }) { nameItem ->
                    val isFav = nameItem.number in favoriteNumbers
                    val currentCount = wirdCounts[nameItem.number] ?: 0
                    Card(
                        onClick = {
                            isGridView = false
                            expandedNameNumber = nameItem.number
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalCardSurface),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = RoyalEmeraldMid
                                ) {
                                    Text(
                                        text = "#${nameItem.number}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.5.sp
                                        ),
                                        color = RoyalGoldBright,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFav) Color(0xFFD97706) else Color(0xFF94A3B8),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { toggleFavorite(nameItem.number) }
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RoyalVerseBoxBg)
                                    .border(0.9.dp, RoyalGold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = nameItem.arabic,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = AmiriQuranFontFamily,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = RoyalEmeraldDark
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = nameItem.transliteration,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                ),
                                color = RoyalEmeraldDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = nameItem.urduMeaning,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp
                                ),
                                color = RoyalEmeraldMid,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )

                            Text(
                                text = nameItem.englishMeaning,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = Color(0xFF64748B),
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                onClick = { incrementWird(nameItem) },
                                shape = RoundedCornerShape(8.dp),
                                color = RoyalEmeraldMid.copy(alpha = 0.1f),
                                border = BorderStroke(0.7.dp, RoyalGold)
                            ) {
                                Text(
                                    text = "تسبیح: $currentCount / ${nameItem.wirdTarget} (+1)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = RoyalEmeraldMid,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Detailed Luxury Cards List Mode (Default)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp)
            ) {
                if (showHadithBanner && searchQuery.isBlank()) {
                    item(key = "hadith_99_names_banner") {
                        Card(
                            shape = RoundedCornerShape(13.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBF0)),
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = AsmaUlHusnaDataset.HADITH_99_NAMES_ARABIC,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontSize = 15.5.sp,
                                        lineHeight = 24.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = RoyalEmeraldDark,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = AsmaUlHusnaDataset.HADITH_99_NAMES_URDU,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        textDirection = TextDirection.Rtl,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFF78350F),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                items(filteredNames, key = { it.number }) { nameItem ->
                    val isExpanded = expandedNameNumber == nameItem.number
                    val isFav = nameItem.number in favoriteNumbers
                    val currentCount = wirdCounts[nameItem.number] ?: 0
                    val progress = (currentCount.toFloat() / nameItem.wirdTarget.coerceAtLeast(1)).coerceIn(0f, 1f)

                    Card(
                        onClick = {
                            expandedNameNumber = if (isExpanded) null else nameItem.number
                        },
                        shape = RoundedCornerShape(17.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isExpanded) Color(0xFFFFFBF2) else RoyalCardSurface
                        ),
                        border = BorderStroke(
                            width = if (isExpanded) 1.4.dp else 1.dp,
                            color = if (isExpanded) RoyalGold else RoyalGold.copy(alpha = 0.50f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 3.dp else 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("asma_ul_husna_card_${nameItem.number}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Column: Number Badge + Transliteration + Full Urdu & English Meaning
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Gold/Emerald Number Pill
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(RoyalEmeraldDark, RoyalEmeraldMid)
                                                    )
                                                )
                                                .border(1.dp, RoyalGold, RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${nameItem.number}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.sp
                                                ),
                                                color = RoyalGoldBright
                                            )
                                        }

                                        Text(
                                            text = nameItem.transliteration,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp
                                            ),
                                            color = RoyalEmeraldDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        // Spiritual Category Badge
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = RoyalGold.copy(alpha = 0.16f),
                                            border = BorderStroke(0.7.dp, RoyalGold.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = nameItem.categoryUrdu,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                color = Color(0xFF78350F),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Full Urdu Meaning in Jameel Noori Nastaleeq (Never Truncated!)
                                    Text(
                                        text = nameItem.urduMeaning,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 16.5.sp,
                                            lineHeight = 23.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = RoyalEmeraldMid,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(1.dp))

                                    // Full English Meaning (Never Truncated!)
                                    Text(
                                        text = nameItem.englishMeaning,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = Color(0xFF475569)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Right Calligraphic Arabic Medallion
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RoyalVerseBoxBg,
                                    border = BorderStroke(1.1.dp, RoyalGold),
                                    modifier = Modifier.widthIn(min = 82.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = nameItem.arabic,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = AmiriQuranFontFamily,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            color = RoyalEmeraldDark,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = nameItem.yaInvocation,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = UthmanicHafsFontFamily,
                                                fontSize = 11.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            color = Color(0xFFB45309),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Quick Action & Wird Strip (Single Crisp Line - Never Wraps)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Live Tasbeeh Tap Pill
                                    Surface(
                                        onClick = { incrementWird(nameItem) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (currentCount >= nameItem.wirdTarget) Color(0xFF16A34A) else RoyalEmeraldMid,
                                        border = BorderStroke(0.8.dp, RoyalGold)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.TouchApp,
                                                contentDescription = "Recite Tasbeeh",
                                                tint = RoyalGoldBright,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "تسبیح: $currentCount/${nameItem.wirdTarget} (+1)",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    // Speak Audio Button
                                    Surface(
                                        onClick = { speakAllahName(nameItem) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(0.7.dp, Color(0xFFCBD5E1))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Listen",
                                                tint = RoyalEmeraldMid,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "تلفظ",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                softWrap = false,
                                                color = RoyalEmeraldMid
                                            )
                                        }
                                    }

                                    // Favorite Button
                                    Surface(
                                        onClick = { toggleFavorite(nameItem.number) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isFav) Color(0xFFFEF3C7) else Color(0xFFF8FAFC),
                                        border = BorderStroke(0.7.dp, if (isFav) Color(0xFFD97706) else Color(0xFFCBD5E1))
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Bookmark Name",
                                            tint = if (isFav) Color(0xFFD97706) else Color(0xFF64748B),
                                            modifier = Modifier
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .size(13.dp)
                                        )
                                    }
                                }

                                // Expand Fazilat & Wird Details Button (Single line, never wraps)
                                Surface(
                                    onClick = {
                                        expandedNameNumber = if (isExpanded) null else nameItem.number
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFFBEB),
                                    border = BorderStroke(0.7.dp, RoyalGold.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = if (isExpanded) "فضیلت ▲" else "فضیلت و وظیفہ ▼",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        color = Color(0xFFB45309),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Expandable Fazilat & Interactive Tasbeeh Panel
                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                ) {
                                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.45f), thickness = 0.8.dp)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF0FDF4),
                                        border = BorderStroke(0.9.dp, Color(0xFF86EFAC)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "✦ فضیلت، خواص اور مسنون وظیفہ (${nameItem.yaInvocation}):",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textDirection = TextDirection.Rtl
                                                ),
                                                color = RoyalEmeraldDark,
                                                textAlign = TextAlign.Right,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = nameItem.fazilatUrdu,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 15.5.sp,
                                                    lineHeight = 24.sp,
                                                    textDirection = TextDirection.Rtl
                                                ),
                                                color = Color(0xFF166534),
                                                textAlign = TextAlign.Right,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Progress Bar + Reset / Copy / Share Row
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = RoyalEmeraldMid,
                                        trackColor = Color(0xFFE2E8F0),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (currentCount > 0) {
                                                Surface(
                                                    onClick = { resetWird(nameItem.number) },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0xFFFEF2F2),
                                                    border = BorderStroke(0.7.dp, Color(0xFFFECACA))
                                                ) {
                                                    Text(
                                                        text = "ری سیٹ کاؤنٹر",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = Color(0xFFB91C1C),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = {
                                                    copyTextToClipboard(
                                                        context,
                                                        nameItem.transliteration,
                                                        "${nameItem.number}. ${nameItem.arabic} (${nameItem.transliteration})\nاردو معنی: ${nameItem.urduMeaning}\nEnglish: ${nameItem.englishMeaning}\nوظیفہ و فضیلت: ${nameItem.fazilatUrdu}"
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White,
                                                border = BorderStroke(0.7.dp, Color(0xFFCBD5E1))
                                            ) {
                                                Text(
                                                    text = "کاپی کریں",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color(0xFF334155),
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }

                                            Surface(
                                                onClick = {
                                                    shareText(
                                                        context,
                                                        "${nameItem.number}. ${nameItem.arabic} (${nameItem.transliteration})\n${nameItem.urduMeaning} • ${nameItem.englishMeaning}\nفضیلت: ${nameItem.fazilatUrdu}"
                                                    )
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color.White,
                                                border = BorderStroke(0.7.dp, Color(0xFFCBD5E1))
                                            ) {
                                                Text(
                                                    text = "شیئر کریں",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color(0xFF334155),
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { incrementWird(nameItem) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = RoyalGold,
                                            border = BorderStroke(0.8.dp, Color(0xFFB45309))
                                        ) {
                                            Text(
                                                text = "ورد پڑھیں: ${nameItem.yaInvocation} +1",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = RoyalEmeraldDark,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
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

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "کاپی ہو گیا • Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, text: String) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    } catch (e: Exception) { com.example.util.SafeLog.ignored("SajdahAndAsmaAdvancedModals", e) }
}
