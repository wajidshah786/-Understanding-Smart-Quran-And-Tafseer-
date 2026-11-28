package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.dataset.AsmaUlHusnaDataset
import com.example.data.dataset.QuranSajdahDataset
import com.example.data.local.entity.ReadingProgressEntity
import com.example.data.model.RevelationType
import com.example.data.model.Surah
import com.example.data.preferences.AppSettings
import com.example.data.preferences.AppSettingsManager
import com.example.ui.theme.*

enum class DrawerSectionTab(val titleEn: String, val titleUr: String, val icon: ImageVector) {
    QUICK_HUB("Quick Hub", "کوئیک ہب", Icons.Filled.GridView),
    SETTINGS("Settings", "کارآمد سیٹنگز", Icons.Filled.Tune),
    APPEARANCE("Theme & Nav", "تھیم و ڈیزائن", Icons.Filled.Palette)
}

private data class QuickGridTool(
    val id: String,
    val titleEn: String,
    val titleUr: String,
    val icon: ImageVector,
    val tint: Color,
    val bgColor: Color,
    val borderColor: Color,
    val onClick: () -> Unit
)

private data class ReciterPreset(
    val id: String,
    val nameEn: String,
    val nameUr: String
)

private val SIDEBAR_RECITERS = listOf(
    ReciterPreset("ar.alafasy", "Mishary Rashid Alafasy", "مشاري راشد العفاسي"),
    ReciterPreset("ar.abdulbasitmurattal", "Abdul Basit (Murattal)", "عبد الباسط عبد الصمد"),
    ReciterPreset("ar.abdurrahmaansudais", "Abdur-Rahman As-Sudais", "عبد الرحمن السديس"),
    ReciterPreset("ar.husary", "Mahmoud Khalil Al-Husary", "محمود خليل الحصري"),
    ReciterPreset("ar.minshawi", "Mohamed Siddiq El-Minshawi", "محمد صديق المنشاوي"),
    ReciterPreset("ar.shaatree", "Abu Bakr Ash-Shaatree", "أبو بكر الشاطري")
)

data class NavColorPaletteOption(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val primaryColor: Color,
    val secondaryColor: Color
)

val SIDEBAR_NAV_PALETTES = listOf(
    NavColorPaletteOption("EmeraldCrystal", "Emerald Gold", "شاہی زمرد", Color(0xFF059669), Color(0xFFFFD54F)),
    NavColorPaletteOption("ObsidianGold", "Kiswah Gold", "کسوہ گولڈ", Color(0xFF1E1B18), Color(0xFFD4AF37)),
    NavColorPaletteOption("MadinahGreen", "Madinah Dome", "گنبدِ خضریٰ", Color(0xFF15803D), Color(0xFFFDE047)),
    NavColorPaletteOption("SapphirePrism", "Sapphire", "سفائر بلیو", Color(0xFF2563EB), Color(0xFF38BDF8)),
    NavColorPaletteOption("CrystalAqua", "Crystal Aqua", "کرسٹل ایکوا", Color(0xFF0284C7), Color(0xFF38BDF8)),
    NavColorPaletteOption("RoyalAmethyst", "Amethyst", "رائل پرپل", Color(0xFF7C3AED), Color(0xFFC084FC)),
    NavColorPaletteOption("RubyVelvet", "Rose Velvet", "روبی ویلویٹ", Color(0xFFE11D48), Color(0xFFFB7185)),
    NavColorPaletteOption("AmberHoney", "Sunset Amber", "گولڈن پکھراج", Color(0xFFD97706), Color(0xFFFBBF24)),
    NavColorPaletteOption("TurquoiseLagoon", "Arctic Mint", "فیروزی منٹ", Color(0xFF0D9488), Color(0xFF2DD4BF)),
    NavColorPaletteOption("RoyalChampagne", "Golden Pearl", "گولڈن پرل", Color(0xFFB45309), Color(0xFFFDE68A)),
    NavColorPaletteOption("CopperBronze", "Ottoman Bronze", "عثمانی برونز", Color(0xFFEA580C), Color(0xFFFACC15)),
    NavColorPaletteOption("CelestialIndigo", "Star Indigo", "اسٹار انڈیگو", Color(0xFF4F46E5), Color(0xFF818CF8))
)

@Composable
fun AppDrawer(
    settingsManager: AppSettingsManager,
    allSurahs: List<Surah>,
    readingProgress: ReadingProgressEntity? = null,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateToAgent: () -> Unit = {},
    onNavigateToTasbeeh: () -> Unit = {},
    onNavigateToDuas: () -> Unit = {},
    onNavigateToQibla: () -> Unit = {},
    onNavigateToScholars: () -> Unit = {},
    onNavigateToParas: () -> Unit = {},
    onNavigateToLearning: () -> Unit = {},
    onNavigateToSaved: () -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    onNavigateToThemes: () -> Unit = {},
    onNavigateToRoute: (String) -> Unit = {},
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by settingsManager.settings.collectAsState()
    val activeThemePreset = remember(settings.selectedTheme) {
        resolveAppThemePreset(settings.selectedTheme)
    }

    var activeTab by remember { mutableStateOf(DrawerSectionTab.QUICK_HUB) }
    var searchQuery by remember { mutableStateOf("") }

    // Essential Interactive Dialogs Only
    var showJumpDialog by remember { mutableStateOf(false) }
    var showSajdahDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showNamesDialog by remember { mutableStateOf(false) }
    var showKalmasDialog by remember { mutableStateOf(false) }
    var showWbwAudioStudio by remember { mutableStateOf(false) }
    var showMushafPicker by remember { mutableStateOf(false) }

    val resumeSurahNum = readingProgress?.lastSurahNumber ?: 2
    val resumeAyahNum = readingProgress?.lastAyahNumber ?: 255
    val resumeSurahName = remember(resumeSurahNum, allSurahs, readingProgress) {
        allSurahs.find { it.number == resumeSurahNum }?.nameEnglish
            ?: readingProgress?.lastSurahName
            ?: "Al-Baqarah"
    }
    val resumeSurahArabic = remember(resumeSurahNum, allSurahs) {
        allSurahs.find { it.number == resumeSurahNum }?.nameArabic ?: "سُورَةُ البَقَرَةِ"
    }

    // Memoized search results for instant 60fps filtering
    val filteredSurahs = remember(searchQuery, allSurahs) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else {
            allSurahs.filter {
                it.number.toString() == q ||
                    it.nameEnglish.contains(q, ignoreCase = true) ||
                    it.translationEnglish.contains(q, ignoreCase = true) ||
                    it.nameArabic.contains(q, ignoreCase = true)
            }.take(10)
        }
    }

    val directVerseTarget = remember(searchQuery, allSurahs) {
        val match = Regex("""^(\d{1,3})\s*[:\-/]\s*(\d{1,3})$""").find(searchQuery.trim())
        if (match != null) {
            val sNum = match.groupValues[1].toIntOrNull()
            val aNum = match.groupValues[2].toIntOrNull()
            val surah = allSurahs.find { it.number == sNum }
            if (surah != null && aNum != null && aNum in 1..surah.numberOfAyahs) {
                Triple(surah.number, aNum, surah.nameEnglish)
            } else null
        } else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF4EFE4),
                        Color(0xFFF9F6EE),
                        Color(0xFFF2ECE0)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // =========================================================================
        // 1. ROYAL EMERALD & GOLD LUXURY HEADER + LIVE RESUME & FAST JUMP BAR
        // =========================================================================
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.4.dp, Color(0xFFD4AF37)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF042014),
                                activeThemePreset.headerColor,
                                activeThemePreset.headerGradientEnd
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // Header Top Row: Royal Emblem & Title on Left, Action Pills on Right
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
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFFD4AF37).copy(alpha = 0.30f),
                                            Color(0xFFFFD54F).copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .border(1.2.dp, Color(0xFFFFD54F), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "ٱلْقُرْءَانُ ٱلْكَرِيمُ",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontSize = 17.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFFFD54F),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFD4AF37).copy(alpha = 0.22f),
                                    border = BorderStroke(0.7.dp, Color(0xFFFFD54F).copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "PRO",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFFF8DC),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "قرآنِ مجید • مصحف، تفاسیر و لفظی آڈیو اسٹوڈیو",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp
                                ),
                                color = Color(0xFFFFF8DC).copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Clean Compact Action Buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick Theme Cycle Pill
                        Surface(
                            onClick = {
                                val currentIdx = APP_THEME_PRESETS.indexOfFirst {
                                    it.id.equals(
                                        if (settings.selectedTheme == "Brown") "Sepia" else settings.selectedTheme,
                                        ignoreCase = true
                                    )
                                }.coerceAtLeast(0)
                                val nextPreset = APP_THEME_PRESETS[(currentIdx + 1) % APP_THEME_PRESETS.size]
                                settingsManager.setSelectedTheme(nextPreset.id)
                                Toast.makeText(
                                    context,
                                    "تھیم: ${nextPreset.nameUr} • ${nextPreset.nameEn}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFD54F).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("drawer_quick_theme_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (activeThemePreset.isDark) Icons.Filled.DarkMode else Icons.Filled.Palette,
                                    contentDescription = "Switch Theme",
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Toggle Settings Tab Pill
                        Surface(
                            onClick = {
                                activeTab = if (activeTab == DrawerSectionTab.SETTINGS) {
                                    DrawerSectionTab.QUICK_HUB
                                } else {
                                    DrawerSectionTab.SETTINGS
                                }
                            },
                            shape = CircleShape,
                            color = if (activeTab == DrawerSectionTab.SETTINGS) Color(0xFFFFD54F) else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFD54F).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("drawer_settings_tab_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Settings",
                                    tint = if (activeTab == DrawerSectionTab.SETTINGS) Color(0xFF041E13) else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Close Drawer Pill
                        Surface(
                            onClick = onCloseDrawer,
                            shape = CircleShape,
                            color = Color(0xFFDC2626).copy(alpha = 0.28f),
                            border = BorderStroke(0.9.dp, Color(0xFFFCA5A5).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("drawer_close_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Sidebar",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Live Resume Reading Card + Fast Jump Pill
                Surface(
                    onClick = {
                        onCloseDrawer()
                        onNavigateToSurah(resumeSurahNum, resumeAyahNum)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF02160D).copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_resume_reading_card")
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
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFD54F).copy(alpha = 0.18f))
                                    .border(0.8.dp, Color(0xFFFFD54F), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$resumeSurahName ($resumeSurahNum:$resumeAyahNum) • $resumeSurahArabic",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "تلاوت جاری رکھیں • آخری پڑھی گئی آیت پر جائیں",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp
                                    ),
                                    color = Color(0xFFFDE68A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFD54F),
                            border = BorderStroke(0.8.dp, Color(0xFFFFF8DC))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "تلاوت ▶",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = Color(0xFF041E13)
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 2. COMPACT ROYAL SEARCH & DIRECT AYAH JUMP BAR (ZERO WASTED HEIGHT!)
        // =========================================================================
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFFFFDF8),
            border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.75f)),
            shadowElevation = 1.5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = Color(0xFF0A3D26),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_search_input"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "سورت یا آیت نمبر لکھیں (مثلاً 2:255، یٰسین، الملک)...",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.5.sp
                            ),
                            color = Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF062E1E)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Surface(
                        onClick = { searchQuery = "" },
                        shape = CircleShape,
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Clear",
                                tint = Color(0xFF334155),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Surface(
                    onClick = { showJumpDialog = true },
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0A3D26),
                    border = BorderStroke(0.8.dp, Color(0xFFD4AF37))
                ) {
                    Text(
                        text = "آیت نمبر ❯",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFFFD54F),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        // =========================================================================
        // 3. ROYAL 3-TAB MODE SWITCHER (QUICK HUB | ESSENTIAL SETTINGS | THEME & NAV)
        // =========================================================================
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF062E1E),
            border = BorderStroke(1.1.dp, Color(0xFFD4AF37).copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DrawerSectionTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    Surface(
                        onClick = { activeTab = tab },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) Color(0xFFD4AF37) else Color.White.copy(alpha = 0.08f),
                        border = if (isSelected) BorderStroke(0.9.dp, Color(0xFFFFF8DC)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("drawer_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 5.5.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.titleEn,
                                tint = if (isSelected) Color(0xFF041E13) else Color(0xFFFFD54F),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tab.titleUr,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) Color(0xFF041E13) else Color(0xFFFFF8DC),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        // =========================================================================
        // 4. HIGH-SPEED LAZYCOLUMN CONTENT (60FPS INSTANT RENDERING)
        // =========================================================================
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Instant Search Results if query is non-empty
            if (searchQuery.isNotBlank()) {
                if (directVerseTarget != null) {
                    item(key = "direct_verse_jump") {
                        Surface(
                            onClick = {
                                onCloseDrawer()
                                onNavigateToSurah(directVerseTarget.first, directVerseTarget.second)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(1.2.dp, Color(0xFF059669)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "آیت پر براہِ راست جائیں • Direct Jump",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF047857)
                                    )
                                    Text(
                                        text = "Surah ${directVerseTarget.third} (${directVerseTarget.first}:${directVerseTarget.second})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF064E3B)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color(0xFF047857)
                                )
                            }
                        }
                    }
                }

                items(
                    items = filteredSurahs,
                    key = { "search_surah_${it.number}" }
                ) { surah ->
                    Card(
                        onClick = {
                            onCloseDrawer()
                            onNavigateToSurah(surah.number, 1)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF8)),
                        border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A3D26))
                                        .border(1.dp, Color(0xFFD4AF37), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${surah.number}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFFFD54F)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = surah.nameEnglish,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF062E1E)
                                    )
                                    Text(
                                        text = "${surah.translationEnglish} • ${surah.numberOfAyahs} Ayahs",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = Color(0xFF475569)
                                    )
                                }
                            }
                            Text(
                                text = surah.nameArabic,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 19.sp
                                ),
                                color = Color(0xFF0A3D26)
                            )
                        }
                    }
                }
            } else {
                when (activeTab) {
                    DrawerSectionTab.QUICK_HUB -> {
                        // Settings center: one coloured icon per new feature
                        item(key = "settings_center_strip_quick") {
                            SettingsCenterStrip(onOpen = { key ->
                                onCloseDrawer()
                                onNavigateToRoute(com.example.ui.navigation.Screen.SettingsCenter.createRoute(key))
                            })
                        }

                        // ---------------------------------------------------------
                        // A1. FEATURED ROYAL AUDIO STUDIOS (WBW MUFTI STUDIO & 6 KALMAS STUDIO)
                        // ---------------------------------------------------------
                        item(key = "featured_royal_studios") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                // 1. Word-by-Word Mufti Audio Studio Hero Card
                                Surface(
                                    onClick = { showWbwAudioStudio = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF062E1E),
                                    border = BorderStroke(1.2.dp, Color(0xFFD4AF37)),
                                    shadowElevation = 2.5.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drawer_hero_wbw_studio")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color(0xFF042014),
                                                        Color(0xFF0C4A30)
                                                    )
                                                )
                                            )
                                            .padding(horizontal = 9.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFD4AF37).copy(alpha = 0.22f))
                                                .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RecordVoiceOver,
                                                contentDescription = "WBW Studio",
                                                tint = Color(0xFFFFD54F),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "لفظ بہ لفظ آڈیو",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color(0xFFFFD54F),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "قراء کی آوازیں • فل اسکرین",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp
                                                ),
                                                color = Color(0xFFFFF8DC).copy(alpha = 0.9f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // 2. Six Kalmas & Iman Mufti Studio Hero Card
                                Surface(
                                    onClick = { showKalmasDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF1E293B),
                                    border = BorderStroke(1.2.dp, Color(0xFFD4AF37)),
                                    shadowElevation = 2.5.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drawer_hero_kalmas_studio")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color(0xFF0A3D26),
                                                        Color(0xFF14532D)
                                                    )
                                                )
                                            )
                                            .padding(horizontal = 9.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFD4AF37).copy(alpha = 0.22f))
                                                .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = "6 Kalmas Studio",
                                                tint = Color(0xFFFFD54F),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "چھے کلمے و ایمان اسٹوڈیو",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = Color(0xFFFFD54F),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "مکمل کلمہ و لفظی تلاوت",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp
                                                ),
                                                color = Color(0xFFFFF8DC).copy(alpha = 0.9f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ---------------------------------------------------------
                        // A2. 8 ESSENTIAL ISLAMIC TOOLS IN A HIGH-CONTRAST 4x2 ROYAL GRID
                        // ---------------------------------------------------------
                        item(key = "quick_tools_grid") {
                            val tools = remember {
                                listOf(
                                    QuickGridTool(
                                        id = "ai_assistant",
                                        titleEn = "AI Assistant",
                                        titleUr = "پرسنل اسسٹنٹ",
                                        icon = Icons.Filled.AutoAwesome,
                                        tint = Color(0xFF3730A3),
                                        bgColor = Color(0xFFEEF2FF),
                                        borderColor = Color(0xFF818CF8),
                                        onClick = { onCloseDrawer(); onNavigateToAgent() }
                                    ),
                                    QuickGridTool(
                                        id = "tafsir",
                                        titleEn = "7 Tafsirs",
                                        titleUr = "مستند تفاسیر",
                                        icon = Icons.Filled.MenuBook,
                                        tint = Color(0xFF92400E),
                                        bgColor = Color(0xFFFEF3C7),
                                        borderColor = Color(0xFFF59E0B),
                                        onClick = { onCloseDrawer(); onNavigateToScholars() }
                                    ),
                                    QuickGridTool(
                                        id = "paras",
                                        titleEn = "30 Paras",
                                        titleUr = "٣٠ پارے مصحف",
                                        icon = Icons.Filled.AutoStories,
                                        tint = Color(0xFF065F46),
                                        bgColor = Color(0xFFD1FAE5),
                                        borderColor = Color(0xFF10B981),
                                        onClick = { onCloseDrawer(); onNavigateToParas() }
                                    ),
                                    QuickGridTool(
                                        id = "qibla",
                                        titleEn = "Qibla & Salat",
                                        titleUr = "قبلہ و نماز",
                                        icon = Icons.Filled.Explore,
                                        tint = Color(0xFF166534),
                                        bgColor = Color(0xFFDCFCE7),
                                        borderColor = Color(0xFF22C55E),
                                        onClick = { onCloseDrawer(); onNavigateToQibla() }
                                    ),
                                    QuickGridTool(
                                        id = "tasbeeh",
                                        titleEn = "Tasbeeh",
                                        titleUr = "تسبیح کاؤنٹر",
                                        icon = Icons.Filled.TouchApp,
                                        tint = Color(0xFF115E59),
                                        bgColor = Color(0xFFCCFBF1),
                                        borderColor = Color(0xFF14B8A6),
                                        onClick = { onCloseDrawer(); onNavigateToTasbeeh() }
                                    ),
                                    QuickGridTool(
                                        id = "duas",
                                        titleEn = "40 Duas",
                                        titleUr = "قرآنی دعائیں",
                                        icon = Icons.Filled.VolunteerActivism,
                                        tint = Color(0xFF9A3412),
                                        bgColor = Color(0xFFFFEDD5),
                                        borderColor = Color(0xFFF97316),
                                        onClick = { onCloseDrawer(); onNavigateToDuas() }
                                    ),
                                    QuickGridTool(
                                        id = "names99",
                                        titleEn = "99 Names",
                                        titleUr = "اسماء الحسنیٰ",
                                        icon = Icons.Filled.Stars,
                                        tint = Color(0xFF92400E),
                                        bgColor = Color(0xFFFEF9C3),
                                        borderColor = Color(0xFFEAB308),
                                        onClick = { showNamesDialog = true }
                                    ),
                                    QuickGridTool(
                                        id = "sajdahs",
                                        titleEn = "15 Sajdahs",
                                        titleUr = "آیاتِ سجدہ",
                                        icon = Icons.Filled.BookmarkAdded,
                                        tint = Color(0xFF6B21A8),
                                        bgColor = Color(0xFFF3E8FF),
                                        borderColor = Color(0xFFA855F7),
                                        onClick = { showSajdahDialog = true }
                                    ),
                                    QuickGridTool(
                                        id = "hijri_calendar",
                                        titleEn = "Hijri Calendar",
                                        titleUr = "اسلامی کیلنڈر",
                                        icon = Icons.Filled.CalendarMonth,
                                        tint = Color(0xFF0E7490),
                                        bgColor = Color(0xFFCFFAFE),
                                        borderColor = Color(0xFF06B6D4),
                                        onClick = { onCloseDrawer(); onNavigateToRoute(com.example.ui.navigation.Screen.HijriCalendar.route) }
                                    ),
                                    QuickGridTool(
                                        id = "qaza",
                                        titleEn = "Qaza Tracker",
                                        titleUr = "قضا نمازیں",
                                        icon = Icons.Filled.EventRepeat,
                                        tint = Color(0xFF9F1239),
                                        bgColor = Color(0xFFFFE4E6),
                                        borderColor = Color(0xFFFB7185),
                                        onClick = { onCloseDrawer(); onNavigateToRoute(com.example.ui.navigation.Screen.Qaza.route) }
                                    ),
                                    QuickGridTool(
                                        id = "backup",
                                        titleEn = "Backup",
                                        titleUr = "بیک اپ",
                                        icon = Icons.Filled.CloudSync,
                                        tint = Color(0xFF1D4ED8),
                                        bgColor = Color(0xFFDBEAFE),
                                        borderColor = Color(0xFF60A5FA),
                                        onClick = { showBackupDialog = true }
                                    )
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tools.chunked(4).forEach { rowTools ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowTools.forEach { tool ->
                                            Surface(
                                                onClick = tool.onClick,
                                                shape = RoundedCornerShape(13.dp),
                                                color = Color(0xFFFFFDF9),
                                                border = BorderStroke(1.15.dp, tool.borderColor),
                                                shadowElevation = 1.5.dp,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("drawer_tool_${tool.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors = listOf(
                                                                    tool.bgColor,
                                                                    Color(0xFFFFFDF9)
                                                                )
                                                            )
                                                        )
                                                        .padding(vertical = 7.dp, horizontal = 3.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .clip(CircleShape)
                                                            .background(tool.tint.copy(alpha = 0.13f))
                                                            .border(0.8.dp, tool.borderColor, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = tool.icon,
                                                            contentDescription = tool.titleEn,
                                                            tint = tool.tint,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(
                                                        text = tool.titleUr,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 13.5.sp,
                                                            lineHeight = 16.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = tool.tint,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = tool.titleEn,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = Color(0xFF334155),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        // keep the last row's tiles the same width as the others
                                        repeat(4 - rowTools.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }

                        // ---------------------------------------------------------
                        // B. UPGRADED ROYAL QUICK CONTROLS & KANZUL IMAN / DINPURI CARD
                        // ---------------------------------------------------------
                        item(key = "inline_essential_settings") {
                            EssentialQuickSettingsCard(
                                settings = settings,
                                settingsManager = settingsManager,
                                onOpenMushafStudio = { showMushafPicker = true },
                                onOpenThemeStudio = { activeTab = DrawerSectionTab.APPEARANCE },
                                onOpenFullSettings = { activeTab = DrawerSectionTab.SETTINGS }
                            )
                        }

                        // ---------------------------------------------------------
                        // C. COMPACT NAVIGATION SHORTCUTS CARD
                        // ---------------------------------------------------------
                        item(key = "essential_shortcuts") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF8)),
                                border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    SidebarMenuItem(
                                        icon = Icons.Filled.Verified,
                                        title = "اسلام کے چھے کلمے اور ایمان • 6 Kalmas of Islam",
                                        subtitle = "1st to 6th Kalma + Iman-e-Mujmal & Mufassal (Qari audio)",
                                        iconColor = Color(0xFF047857),
                                        iconBgColor = Color(0xFFD1FAE5),
                                        badgeText = "6 Kalmas",
                                        onClick = { showKalmasDialog = true }
                                    )
                                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
                                    SidebarMenuItem(
                                        icon = Icons.Filled.RecordVoiceOver,
                                        title = "لفظ بہ لفظ قرآنی آڈیو و پہچان • WBW Audio & Mic",
                                        subtitle = "ہر آیت کی لفظ بہ لفظ آڈیو، تفہیم اور وائس ریکگنیشن",
                                        iconColor = Color(0xFF0369A1),
                                        iconBgColor = Color(0xFFE0F2FE),
                                        badgeText = "Full Screen",
                                        badgeColor = Color(0xFF0369A1),
                                        badgeBgColor = Color(0xFFE0F2FE),
                                        onClick = { showWbwAudioStudio = true }
                                    )
                                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
                                    SidebarMenuItem(
                                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                                        title = "کسی بھی سورت یا آیت پر جائیں • Jump to Ayah",
                                        subtitle = "114 Surahs & 6,236 Ayahs direct selector",
                                        iconColor = Color(0xFF1D4ED8),
                                        iconBgColor = Color(0xFFDBEAFE),
                                        badgeText = "Fast Jump",
                                        badgeColor = Color(0xFF1D4ED8),
                                        badgeBgColor = Color(0xFFDBEAFE),
                                        onClick = { showJumpDialog = true }
                                    )
                                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
                                    SidebarMenuItem(
                                        icon = Icons.Filled.Bookmark,
                                        title = "محفوظ آیات اور نوٹس • Saved & Bookmarks",
                                        subtitle = "Your bookmarked verses & study notes",
                                        iconColor = Color(0xFFB45309),
                                        iconBgColor = Color(0xFFFEF3C7),
                                        badgeText = "Saved",
                                        badgeColor = Color(0xFFB45309),
                                        badgeBgColor = Color(0xFFFEF3C7),
                                        onClick = {
                                            onCloseDrawer()
                                            onNavigateToSaved()
                                        }
                                    )
                                    HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
                                    SidebarMenuItem(
                                        icon = Icons.Filled.Quiz,
                                        title = "قرآنی کوئز اور لرننگ ہب • Quran Quiz",
                                        subtitle = "Interactive knowledge test & progress",
                                        iconColor = Color(0xFF6D28D9),
                                        iconBgColor = Color(0xFFEDE9FE),
                                        badgeText = "Quiz",
                                        badgeColor = Color(0xFF6D28D9),
                                        badgeBgColor = Color(0xFFEDE9FE),
                                        onClick = {
                                            onCloseDrawer()
                                            onNavigateToLearning()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    DrawerSectionTab.SETTINGS -> {
                        // ---------------------------------------------------------
                        // TAB 2: ONLY REAL, USEFUL SETTINGS (NO FAKE ITEMS!)
                        // ---------------------------------------------------------
                        item(key = "settings_center_strip_settings") {
                            SettingsCenterStrip(onOpen = { key ->
                                onCloseDrawer()
                                onNavigateToRoute(com.example.ui.navigation.Screen.SettingsCenter.createRoute(key))
                            })
                        }

                        item(key = "settings_translation_card") {
                            TranslationAndKanzulImanSettingsCard(
                                settings = settings,
                                settingsManager = settingsManager
                            )
                        }

                        item(key = "settings_mushaf_studio") {
                            AdvancedMushafTypeStudioCard(
                                settings = settings,
                                settingsManager = settingsManager,
                                onOpenFullStudio = { showMushafPicker = true }
                            )
                        }

                        item(key = "settings_reading_modes") {
                            ReadingModesSettingsCard(
                                settings = settings,
                                settingsManager = settingsManager
                            )
                        }

                        item(key = "settings_audio_qari") {
                            AudioAndReciterSettingsCard(
                                settings = settings,
                                settingsManager = settingsManager
                            )
                        }
                    }

                    DrawerSectionTab.APPEARANCE -> {
                        // ---------------------------------------------------------
                        // TAB 3: THEME, NIGHT MODE & NAVIGATION COLOR/STYLE STUDIO
                        // ---------------------------------------------------------
                        item(key = "appearance_theme_card") {
                            ThemeAndNavigationSettingsCard(
                                settings = settings,
                                settingsManager = settingsManager,
                                onOpenFullThemeScreen = {
                                    onCloseDrawer()
                                    onNavigateToThemes()
                                }
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 5. ROYAL STATUS & QUICK FOOTER BAR
        // =========================================================================
        Surface(
            color = Color(0xFF052417),
            border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { showMushafPicker = true },
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF0A3D26),
                        border = BorderStroke(0.8.dp, Color(0xFFD4AF37).copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "📖 مصحف اسٹوڈیو",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFD54F),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        onClick = { showWbwAudioStudio = true },
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFF0A3D26),
                        border = BorderStroke(0.8.dp, Color(0xFF34D399).copy(alpha = 0.7f))
                    ) {
                        Text(
                            text = "🎙️ لفظی آڈیو",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFF8DC),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "تھیم: ${activeThemePreset.nameUr}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFFDE68A)
                )
            }
        }
    }

    // =========================================================================
    // ESSENTIAL DIALOGS ONLY (Jump to Ayah, 15 Sajdahs, 99 Names, Mushaf Studio)
    // =========================================================================
    if (showJumpDialog) {
        JumpToAyahDialog(
            allSurahs = allSurahs,
            onDismiss = { showJumpDialog = false },
            onJump = { surah, ayah ->
                showJumpDialog = false
                onCloseDrawer()
                onNavigateToSurah(surah, ayah)
            }
        )
    }

    if (showBackupDialog) {
        BackupDialog(onDismiss = { showBackupDialog = false })
    }

    if (showSajdahDialog) {
        DrawerSajdahVersesDialog(
            onDismiss = { showSajdahDialog = false },
            onSelectSajdah = { surah, ayah ->
                showSajdahDialog = false
                onCloseDrawer()
                onNavigateToSurah(surah, ayah)
            }
        )
    }

    if (showNamesDialog) {
        DrawerAsmaUlHusnaDialog(
            onDismiss = { showNamesDialog = false }
        )
    }

    if (showKalmasDialog) {
        SixKalmasStudioDialog(
            onDismiss = { showKalmasDialog = false }
        )
    }

    if (showWbwAudioStudio) {
        WordByWordAudioStudioDialog(
            initialSurahNumber = resumeSurahNum,
            initialAyahNumber = resumeAyahNum,
            onDismiss = { showWbwAudioStudio = false }
        )
    }

    if (showMushafPicker) {
        AdvancedMushafPickerDialog(
            selectedMushafType = settings.mushafType,
            arabicFontSize = settings.arabicFontSize,
            showTajweed = settings.tajweedColors,
            onSelect = {
                settingsManager.setMushafType(it)
            },
            onToggleTajweed = { settingsManager.setTajweedColors(!settings.tajweedColors) },
            onAdjustFontSize = { delta ->
                settingsManager.setArabicFontSize((settings.arabicFontSize + delta).coerceIn(18, 44))
            },
            onSetFontSize = { newSize ->
                settingsManager.setArabicFontSize(newSize.coerceIn(18, 44))
            },
            wordByWord = settings.wordByWord,
            onToggleWordByWord = { settingsManager.setWordByWord(!settings.wordByWord) },
            showTranslation = settings.showTranslation,
            onToggleTranslation = { settingsManager.setShowTranslation(!settings.showTranslation) },
            hifzMode = settings.hifzMode,
            onToggleHifzMode = { settingsManager.setHifzMode(!settings.hifzMode) },
            onDismiss = { showMushafPicker = false }
        )
    }
}

// =============================================================================================
// UPGRADED ROYAL ESSENTIAL QUICK SETTINGS CARD (INLINE ON QUICK HUB TAB)
// =============================================================================================
@Composable
private fun EssentialQuickSettingsCard(
    settings: AppSettings,
    settingsManager: AppSettingsManager,
    onOpenMushafStudio: () -> Unit,
    onOpenThemeStudio: () -> Unit = {},
    onOpenFullSettings: () -> Unit
) {
    val activeMushaf = remember(settings.mushafType) {
        resolveMushafStylePreset(settings.mushafType)
    }
    val isKanzulIman = settings.urduTranslator.contains("Kanzul", ignoreCase = true) ||
        settings.urduTranslator.contains("کنز", ignoreCase = true)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF8)),
        border = BorderStroke(1.3.dp, Color(0xFFD4AF37).copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Royal Emerald Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF042014),
                                Color(0xFF0A3D26),
                                Color(0xFF115E3B)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "اہم قرآنی سیٹنگز • Quick Controls",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFFFD54F)
                    )
                }
                Surface(
                    onClick = onOpenFullSettings,
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFD4AF37),
                    border = BorderStroke(0.8.dp, Color(0xFFFFF8DC))
                ) {
                    Text(
                        text = "تمام سیٹنگز ❯",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF041E13),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(11.dp)) {
                // 1. One-Tap Translator Switcher (Maulana Umar Dinpuri Brahui vs Kanzul Iman Urdu)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مستند ترجمہ منتخب کریں:",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF062E1E)
                    )
                    Text(
                        text = if (isKanzulIman) "کنزالایمان (اردو)" else "مولانا عمر دین پوریؒ (براہوئی)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF047857)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            settingsManager.setTranslation("Brahui - Maulana Muhammad Umar Dinpuri")
                            settingsManager.setUrduTranslator("Dinpuri")
                            settingsManager.setShowTranslation(true)
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (!isKanzulIman) Color(0xFF0A3D26) else Color(0xFFF4EFE4),
                        border = BorderStroke(
                            if (!isKanzulIman) 1.2.dp else 0.9.dp,
                            if (!isKanzulIman) Color(0xFFD4AF37) else Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "مولانا عمر دین پوریؒ (براہوئی)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (!isKanzulIman) Color(0xFFFFD54F) else Color(0xFF1E293B),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 5.5.dp, horizontal = 4.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            settingsManager.setTranslation("Urdu - Kanzul Iman (Ala Hazrat Imam Ahmad Raza)")
                            settingsManager.setUrduTranslator("Kanzul Iman")
                            settingsManager.setShowTranslation(true)
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isKanzulIman) Color(0xFF0A3D26) else Color(0xFFF4EFE4),
                        border = BorderStroke(
                            if (isKanzulIman) 1.2.dp else 0.9.dp,
                            if (isKanzulIman) Color(0xFFD4AF37) else Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "کنزالایمان (امام احمد رضا - اردو)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isKanzulIman) Color(0xFFFFD54F) else Color(0xFF1E293B),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 5.5.dp, horizontal = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                // 2. One-Tap Translation Mode Selector (Urdu/Brahui | Both | English)
                val transModes = listOf(
                    "Urdu" to "صرف ترجمہ",
                    "Both" to "ترجمہ + English",
                    "English" to "صرف English"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    transModes.forEach { (modeKey, labelUr) ->
                        val isSelected = settings.translationLanguage.equals(modeKey, ignoreCase = true)
                        Surface(
                            onClick = {
                                settingsManager.setTranslationLanguage(modeKey)
                                settingsManager.setShowTranslation(true)
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) Color(0xFF065F46) else Color(0xFFF8F5EC),
                            border = BorderStroke(
                                if (isSelected) 1.1.dp else 0.9.dp,
                                if (isSelected) Color(0xFFD4AF37) else Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = labelUr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) Color.White else Color(0xFF1E293B),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 3. Arabic Font Size & Mushaf Script Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mushaf Script Pill
                    Surface(
                        onClick = onOpenMushafStudio,
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFEF9E7),
                        border = BorderStroke(1.1.dp, Color(0xFFD4AF37)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "رسم الخط • ${activeMushaf.badgeUrdu}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF062E1E),
                                    maxLines = 1
                                )
                                Text(
                                    text = activeMushaf.titleEnglish,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color(0xFF78350F),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Change Script",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Arabic Font Size Stepper
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (settings.arabicFontSize > 18) {
                                    settingsManager.setArabicFontSize(settings.arabicFontSize - 2)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF4EFE4),
                            border = BorderStroke(1.dp, Color(0xFF64748B))
                        ) {
                            Text(
                                text = "A-",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF0F172A),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color(0xFF0A3D26),
                            border = BorderStroke(0.8.dp, Color(0xFFD4AF37))
                        ) {
                            Text(
                                text = "${settings.arabicFontSize}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFFFFD54F),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                if (settings.arabicFontSize < 44) {
                                    settingsManager.setArabicFontSize(settings.arabicFontSize + 2)
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFD1FAE5),
                            border = BorderStroke(1.dp, Color(0xFF059669))
                        ) {
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(0xFF065F46),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4. 3 Quick Toggle Chips (Tajweed Colors | Word-by-Word | Hifz Mode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickToggleChip(
                        labelUr = "تجوید رنگ",
                        checked = settings.tajweedColors,
                        activeColor = Color(0xFF0369A1),
                        onClick = { settingsManager.setTajweedColors(!settings.tajweedColors) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickToggleChip(
                        labelUr = "لفظ بہ لفظ",
                        checked = settings.wordByWord,
                        activeColor = Color(0xFF047857),
                        onClick = { settingsManager.setWordByWord(!settings.wordByWord) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickToggleChip(
                        labelUr = "حفظ موڈ",
                        checked = settings.hifzMode,
                        activeColor = Color(0xFF6D28D9),
                        onClick = { settingsManager.setHifzMode(!settings.hifzMode) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(7.dp))

                // 5. Instant 15-Theme Quick Strip + Theme Studio Shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = Color(0xFF0A3D26),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "ایپ تھیم • Instant Theme (${APP_THEME_PRESETS.size}):",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF062E1E)
                        )
                    }
                    Surface(
                        onClick = onOpenThemeStudio,
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(0.9.dp, Color(0xFFD97706))
                    ) {
                        Text(
                            text = "تھیم اسٹوڈیو ❯",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(APP_THEME_PRESETS, key = { it.id }) { preset ->
                        val normalizedSelected = if (settings.selectedTheme == "Brown") "Sepia" else settings.selectedTheme
                        val isSelected = normalizedSelected.equals(preset.id, ignoreCase = true)
                        Surface(
                            onClick = { settingsManager.setSelectedTheme(preset.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) preset.headerColor else Color(0xFFF4EFE4),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) Color(0xFFD4AF37) else Color(0xFF94A3B8)
                            ),
                            shadowElevation = if (isSelected) 2.dp else 0.5.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(preset.headerColor)
                                        .border(1.dp, if (isSelected) Color(0xFFFFD54F) else Color(0xFFD4AF37), CircleShape)
                                )
                                Text(
                                    text = preset.nameUr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF0F172A),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleChip(
    labelUr: String,
    checked: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (checked) activeColor.copy(alpha = 0.16f) else Color(0xFFF4EFE4),
        border = BorderStroke(
            width = if (checked) 1.3.dp else 0.95.dp,
            color = if (checked) activeColor else Color(0xFF94A3B8)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (checked) activeColor else Color(0xFF64748B),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = labelUr,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (checked) activeColor else Color(0xFF1E293B),
                maxLines = 1
            )
        }
    }
}

// =============================================================================================
// TAB 2 CARDS: ESSENTIAL FUNCTIONAL SETTINGS ONLY
// =============================================================================================
@Composable
private fun TranslationAndKanzulImanSettingsCard(
    settings: AppSettings,
    settingsManager: AppSettingsManager
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "ترجمہ اور مستند براہوئی / اردو مترجم سیٹنگز • Translation Settings",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0A3D26)
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Brahui & Urdu Translator Selection (Maulana Muhammad Umar Dinpuri & Kanzul Iman)
            Text(
                text = "مستند مترجم منتخب کریں (براہوئی / اردو):",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 14.sp
                ),
                color = Color(0xFF475569)
            )
            Spacer(modifier = Modifier.height(5.dp))

            val translators = listOf(
                Triple(
                    "Dinpuri",
                    "مولانا محمد عمر دین پوریؒ (قرآن پاک نا اولیکو براہوئی ترجمہ)",
                    "Brahui - Maulana Muhammad Umar Dinpuri"
                ),
                Triple(
                    "Kanzul Iman",
                    "کنزالایمان (اعلیٰ حضرت امام احمد رضا خان - اردو)",
                    "Urdu - Kanzul Iman (Ala Hazrat Imam Ahmad Raza)"
                )
            )

            translators.forEach { (id, titleUr, fullLabel) ->
                val isSelected = when (id) {
                    "Kanzul Iman" -> settings.urduTranslator.contains("Kanzul", ignoreCase = true) ||
                        settings.urduTranslator.contains("کنز", ignoreCase = true)
                    else -> !settings.urduTranslator.contains("Kanzul", ignoreCase = true) &&
                        !settings.urduTranslator.contains("کنز", ignoreCase = true)
                }
                Surface(
                    onClick = {
                        settingsManager.setTranslation(fullLabel)
                        settingsManager.setUrduTranslator(id)
                        settingsManager.setShowTranslation(true)
                        if (settings.translationLanguage.equals("English", ignoreCase = true)) {
                            settingsManager.setTranslationLanguage("Urdu")
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                    border = BorderStroke(
                        if (isSelected) 1.2.dp else 0.8.dp,
                        if (isSelected) Color(0xFF16A34A) else Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    settingsManager.setTranslation(fullLabel)
                                    settingsManager.setUrduTranslator(id)
                                    settingsManager.setShowTranslation(true)
                                    if (settings.translationLanguage.equals("English", ignoreCase = true)) {
                                        settingsManager.setTranslationLanguage("Urdu")
                                    }
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF15803D)),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = titleUr,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) Color(0xFF065F46) else Color(0xFF1E293B)
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(8.dp))

            // Word-by-Word (لفظی معنی) Language Selection (Urdu & Brahui Options)
            Text(
                text = "لفظی معنی منتخب کریں (اردو / براہوئی لفظ بہ لفظ ترجمہ):",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0A3D26)
            )
            Spacer(modifier = Modifier.height(5.dp))

            val wbwOptions = listOf(
                "Urdu" to "اردو لفظی معنی (مستند اردو لفظ بہ لفظ ترجمہ)",
                "Brahui" to "براہوئی لفظی معنی (مولانا محمد عمر دین پوریؒ براہوئی لفظی معنی)"
            )

            wbwOptions.forEach { (wbwId, wbwTitleUr) ->
                val isWbwSelected = when (wbwId) {
                    "Brahui" -> settings.wordByWordLanguage.contains("Brahui", ignoreCase = true) ||
                        settings.wordByWordLanguage.contains("Dinpuri", ignoreCase = true)
                    else -> !settings.wordByWordLanguage.contains("Brahui", ignoreCase = true) &&
                        !settings.wordByWordLanguage.contains("Dinpuri", ignoreCase = true)
                }
                Surface(
                    onClick = {
                        settingsManager.setWordByWordLanguage(wbwId)
                        settingsManager.setWordByWord(true)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isWbwSelected) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                    border = BorderStroke(
                        if (isWbwSelected) 1.2.dp else 0.8.dp,
                        if (isWbwSelected) Color(0xFF16A34A) else Color(0xFFE2E8F0)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            RadioButton(
                                selected = isWbwSelected,
                                onClick = {
                                    settingsManager.setWordByWordLanguage(wbwId)
                                    settingsManager.setWordByWord(true)
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF15803D)),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = wbwTitleUr,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isWbwSelected) Color(0xFF065F46) else Color(0xFF1E293B)
                            )
                        }
                        if (isWbwSelected) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(4.dp))

            // Show Arabic / Show Translation / Word by Word switches
            CompactSettingSwitchRow(
                titleUr = "عربی متن دکھائیں (Show Arabic Text)",
                checked = settings.showArabic,
                onCheckedChange = { settingsManager.setShowArabic(it) }
            )
            CompactSettingSwitchRow(
                titleUr = "ترجمہ دکھائیں (Show Translation)",
                checked = settings.showTranslation,
                onCheckedChange = { settingsManager.setShowTranslation(it) }
            )
            CompactSettingSwitchRow(
                titleUr = "لفظ بہ لفظ ترجمہ (Word-by-Word Breakdown)",
                checked = settings.wordByWord,
                onCheckedChange = { settingsManager.setWordByWord(it) }
            )
        }
    }
}

@Composable
private fun ReadingModesSettingsCard(
    settings: AppSettings,
    settingsManager: AppSettingsManager
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "تجوید، حفظ اور تفسیر • Reading & Tafsir Modes",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0A3D26)
            )
            Spacer(modifier = Modifier.height(6.dp))

            CompactSettingSwitchRow(
                titleUr = "تجوید کلر رولز (Tajweed Color Rules)",
                checked = settings.tajweedColors,
                onCheckedChange = { settingsManager.setTajweedColors(it) }
            )
            CompactSettingSwitchRow(
                titleUr = "حفظِ قرآن موڈ (Hifz Memorization Conceal)",
                checked = settings.hifzMode,
                onCheckedChange = { settingsManager.setHifzMode(it) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ڈیفالٹ تفسیر منتخب کریں (Default Tafsir):",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF475569)
            )
            Spacer(modifier = Modifier.height(5.dp))

            val tafsirs = listOf(
                "Tafsir Zia-ul-Quran (Pir Karam Shah)" to "تفسیر ضیاء القرآن (پیر کرم شاہ الازہری)",
                "Tafsir Mazhari (Qazi Thanaullah)" to "تفسیر مظہری (قاضی ثناء اللہ پانی پتی)",
                "Tibyan-ul-Quran (Allama Ghulam Rasool Saeedi)" to "تبیان القرآن (علامہ غلام رسول سعیدی)",
                "Urdu - Ma'ariful Quran (Mufti Shafi)" to "معارف القرآن (مفتی محمد شفیع)",
                "English - Tafsir Ibn Kathir (Abridged)" to "تفسیر ابن کثیر (حافظ ابن کثیر)"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tafsirs.forEach { (key, labelUr) ->
                    val isSelected = settings.tafsir == key
                    Surface(
                        onClick = { settingsManager.setTafsir(key) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) Color(0xFF0A3D26) else Color(0xFFF1F5F9),
                        border = BorderStroke(
                            0.8.dp,
                            if (isSelected) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
                        )
                    ) {
                        Text(
                            text = labelUr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioAndReciterSettingsCard(
    settings: AppSettings,
    settingsManager: AppSettingsManager
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "تلاوت اور قاری سیٹنگز • Audio & Reciter",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0A3D26)
            )
            Spacer(modifier = Modifier.height(6.dp))

            SIDEBAR_RECITERS.chunked(2).forEach { rowReciters ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowReciters.forEach { reciter ->
                        val isSelected = settings.reciterId == reciter.id
                        Surface(
                            onClick = { settingsManager.setReciterId(reciter.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                            border = BorderStroke(
                                if (isSelected) 1.2.dp else 0.8.dp,
                                if (isSelected) Color(0xFF059669) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = reciter.nameUr,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) Color(0xFF065F46) else Color(0xFF1E293B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reciter.nameEn,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            CompactSettingSwitchRow(
                titleUr = "اگلی آیت خودکار چلائیں (Auto-Advance Next Ayah)",
                checked = settings.autoAdvance,
                onCheckedChange = { settingsManager.setAutoAdvance(it) }
            )
        }
    }
}

@Composable
private fun ThemeAndNavigationSettingsCard(
    settings: AppSettings,
    settingsManager: AppSettingsManager,
    onOpenFullThemeScreen: () -> Unit = {}
) {
    val normalizedSelected = if (settings.selectedTheme == "Brown") "Sepia" else settings.selectedTheme
    val activePreset = remember(normalizedSelected) {
        resolveAppThemePreset(normalizedSelected)
    }
    val totalCount = APP_THEME_PRESETS.size
    val dayCount = remember { APP_THEME_PRESETS.count { !it.isDark } }
    val nightCount = remember { APP_THEME_PRESETS.count { it.isDark } }

    var selectedFilter by remember { mutableIntStateOf(0) } // 0 = All (15), 1 = Day (10), 2 = Night (5)
    val displayedThemes = remember(selectedFilter) {
        when (selectedFilter) {
            1 -> APP_THEME_PRESETS.filter { !it.isDark }
            2 -> APP_THEME_PRESETS.filter { it.isDark }
            else -> APP_THEME_PRESETS
        }
    }

    val normalizedNavPalette = remember(settings.navBarPalette) {
        when (settings.navBarPalette) {
            "EmeraldGold" -> "EmeraldCrystal"
            "RoseVelvet" -> "RubyVelvet"
            "SunsetAmber" -> "AmberHoney"
            "ArcticMint" -> "TurquoiseLagoon"
            else -> settings.navBarPalette
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF8)),
        border = BorderStroke(1.3.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Royal Emerald & Gold Header Banner (Zero Truncation!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF042014),
                                Color(0xFF0A3D26),
                                Color(0xFF125435)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFD4AF37).copy(alpha = 0.18f))
                            .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ایپ تھیم اور نائٹ موڈ • Theme Studio",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 15.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFD54F),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$totalCount شاہی مصحف اور نائٹ تھیمز • Live Preview",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp
                            ),
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    onClick = onOpenFullThemeScreen,
                    shape = RoundedCornerShape(9.dp),
                    color = Color(0xFFD4AF37),
                    border = BorderStroke(0.9.dp, Color(0xFFFFF8DC))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF042014),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "فل اسکرین",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF042014),
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = Color(0xFFD4AF37).copy(alpha = 0.55f))

            Column(modifier = Modifier.padding(12.dp)) {
                // 2. Live Interactive Mini-Mushaf Preview Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = activePreset.pageBgColor,
                    border = BorderStroke(1.3.dp, Color(0xFFD4AF37).copy(alpha = 0.7f)),
                    shadowElevation = 1.5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Mini Top Header Bar of Preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            activePreset.headerColor,
                                            activePreset.headerGradientEnd
                                        )
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 6.5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFD54F))
                                )
                                Text(
                                    text = "${activePreset.nameUr} • ${activePreset.nameEn}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                onClick = {
                                    val quickTarget = if (activePreset.isDark) "Green" else "EmeraldNight"
                                    settingsManager.setSelectedTheme(quickTarget)
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, Color(0xFFFFD54F).copy(alpha = 0.75f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activePreset.isDark) Icons.Filled.DarkMode else Icons.Filled.WbSunny,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD54F),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = if (activePreset.isDark) "Night • نائٹ" else "Day • ڈے موڈ",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Mini Ayah Card Inside Preview
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = activePreset.cardSurfaceColor,
                            border = BorderStroke(0.9.dp, activePreset.borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمٰنِ ٱلرَّحِيمِ",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = UthmanicHafsFontFamily,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = activePreset.textPrimaryColor,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    text = activePreset.subtitleUr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp
                                    ),
                                    color = activePreset.textPrimaryColor.copy(alpha = 0.82f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(9.dp))

                // 3. Category Filter Pills: All (15) | Day (10) | Night (5) — Zero Truncation!
                val filterTabs = listOf(
                    0 to "تمام (All $totalCount)",
                    1 to "ڈے موڈ (Day $dayCount)",
                    2 to "نائٹ موڈ (Night $nightCount)"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filterTabs.forEach { (tabIdx, tabLabel) ->
                        val isTabActive = selectedFilter == tabIdx
                        Surface(
                            onClick = { selectedFilter = tabIdx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isTabActive) Color(0xFF052417) else Color(0xFFF6F1E4),
                            border = BorderStroke(
                                if (isTabActive) 1.1.dp else 0.8.dp,
                                if (isTabActive) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isTabActive) Color(0xFFFFD54F) else Color(0xFF0A3D26),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 5.5.dp, horizontal = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 4. 3-Column Visual Mini-Mushaf Theme Grid (All 15 Themes!)
                displayedThemes.chunked(3).forEach { rowPresets ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = normalizedSelected.equals(preset.id, ignoreCase = true)
                            Surface(
                                onClick = { settingsManager.setSelectedTheme(preset.id) },
                                shape = RoundedCornerShape(13.dp),
                                color = if (isSelected) preset.headerColor else Color(0xFFFAF6EC),
                                border = BorderStroke(
                                    if (isSelected) 1.7.dp else 0.9.dp,
                                    if (isSelected) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.4f)
                                ),
                                shadowElevation = if (isSelected) 2.5.dp else 0.5.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("drawer_theme_card_${preset.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Miniature Mushaf Preview Box inside Card
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(preset.pageBgColor)
                                            .border(
                                                0.9.dp,
                                                if (isSelected) Color(0xFFFFD54F) else preset.borderColor,
                                                RoundedCornerShape(8.dp)
                                            )
                                    ) {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            // Mini Header Bar
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(12.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(preset.headerColor, preset.headerGradientEnd)
                                                        )
                                                    )
                                                    .padding(horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(preset.accentColor)
                                                )
                                                if (preset.isDark) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DarkMode,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFFD54F),
                                                        modifier = Modifier.size(8.dp)
                                                    )
                                                }
                                            }

                                            // Mini Ayah Lines inside Page
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                                                verticalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(8.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(preset.cardSurfaceColor)
                                                        .border(0.5.dp, preset.borderColor, RoundedCornerShape(3.dp))
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(0.75f)
                                                        .height(7.dp)
                                                        .align(Alignment.End)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(preset.accentColor.copy(alpha = 0.32f))
                                                )
                                            }
                                        }

                                        // Selected Checkmark Badge
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(3.dp)
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFD4AF37)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color(0xFF041E13),
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Urdu Theme Title (Single Line, Zero Wrapping!)
                                    Text(
                                        text = preset.nameUr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelected) Color.White else Color(0xFF052417),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // English Short Subtitle
                                    Text(
                                        text = preset.shortEn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF6B5B2E),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(9.dp))

                // 5. Upgraded Auto-Night Mode Card (Zero Truncation + Royal Gold Styling!)
                Surface(
                    onClick = { settingsManager.setAutoNightMode(!settings.autoNightMode) },
                    shape = RoundedCornerShape(13.dp),
                    color = if (settings.autoNightMode) Color(0xFF052417) else Color(0xFFFAF6EC),
                    border = BorderStroke(
                        1.1.dp,
                        if (settings.autoNightMode) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (settings.autoNightMode) Color(0xFFD4AF37).copy(alpha = 0.2f)
                                        else Color(0xFF052417)
                                    )
                                    .border(
                                        0.8.dp,
                                        Color(0xFFD4AF37).copy(alpha = 0.7f),
                                        RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DarkMode,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "آٹو نائٹ موڈ • Auto-Night",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (settings.autoNightMode) Color.White else Color(0xFF052417),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFD4AF37).copy(alpha = 0.22f),
                                        border = BorderStroke(0.6.dp, Color(0xFFD4AF37))
                                    ) {
                                        Text(
                                            text = "AUTO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = if (settings.autoNightMode) Color(0xFFFFD54F) else Color(0xFF78350F),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "شام 7 تا صبح 6 بجے خودکار ڈارک تھیم",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp
                                    ),
                                    color = if (settings.autoNightMode) Color(0xFFFFD54F) else Color(0xFF52665A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Switch(
                            checked = settings.autoNightMode,
                            onCheckedChange = { settingsManager.setAutoNightMode(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF052417),
                                checkedTrackColor = Color(0xFFFFD54F),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFCBD5E1)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFD4AF37).copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(9.dp))

                // 6. Navigation Bar Style Selector (4 Luxury Styles with Icons)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نیویگیشن بار اسٹائل • Nav Style",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF052417),
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF052417),
                        border = BorderStroke(0.7.dp, Color(0xFFD4AF37))
                    ) {
                        Text(
                            text = "4 Styles",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFD54F),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val navStyles = listOf(
                    Triple("LiquidGlass", "تھری ڈی لیکوئڈ", Icons.Filled.WaterDrop),
                    Triple("Curved", "لیکوئڈ ویو", Icons.Filled.LensBlur),
                    Triple("Pill", "کیپسول ڈراپ", Icons.Filled.LinearScale),
                    Triple("Spotlight", "پرزم بیم", Icons.Filled.WbIridescent)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    navStyles.forEach { (styleId, labelUr, styleIcon) ->
                        val isSelected = settings.navBarStyle == styleId
                        Surface(
                            onClick = { settingsManager.setNavBarStyle(styleId) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFF052417) else Color(0xFFFAF6EC),
                            border = BorderStroke(
                                if (isSelected) 1.2.dp else 0.8.dp,
                                if (isSelected) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = styleIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) Color(0xFFFFD54F) else Color(0xFF0A3D26),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = labelUr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF052417),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 7. Navigation Bar Color Palette Selector (12 Jewel-Toned Palettes)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "نیویگیشن کلر پیلیٹ • Nav Colors",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF052417),
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFD4AF37).copy(alpha = 0.18f),
                        border = BorderStroke(0.7.dp, Color(0xFFD4AF37))
                    ) {
                        Text(
                            text = "12 Colors",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFF78350F),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                SIDEBAR_NAV_PALETTES.chunked(4).forEach { rowPalettes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowPalettes.forEach { palette ->
                            val isSelected = normalizedNavPalette == palette.id
                            Surface(
                                onClick = { settingsManager.setNavBarPalette(palette.id) },
                                shape = RoundedCornerShape(11.dp),
                                color = if (isSelected) palette.primaryColor else Color(0xFFFAF6EC),
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 0.8.dp,
                                    if (isSelected) Color(0xFFFFD54F) else Color(0xFFD4AF37).copy(alpha = 0.45f)
                                ),
                                shadowElevation = if (isSelected) 2.dp else 0.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(palette.primaryColor)
                                            .border(
                                                1.5.dp,
                                                if (isSelected) Color(0xFFFFD54F) else palette.secondaryColor,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = palette.nameUr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelected) Color.White else Color(0xFF052417),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = palette.nameEn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) Color(0xFFFFE082) else Color(0xFF6B5B2E),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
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
private fun CompactSettingSwitchRow(
    titleUr: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = titleUr,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFF1E293B),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF0A3D26)
            )
        )
    }
}

// =============================================================================================
// REUSABLE SIDEBAR MENU ITEM
// =============================================================================================
@Composable
fun SidebarMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconColor: Color = Color(0xFF1B5E20),
    iconBgColor: Color = Color(0xFFE8F5E9),
    badgeCount: Int? = null,
    badgeText: String? = null,
    badgeColor: Color = Color(0xFF1B5E20),
    badgeBgColor: Color = Color(0xFFE8F5E9),
    trailingWidget: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF1E293B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        ),
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailingWidget != null) {
                trailingWidget()
            } else if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBgColor,
                    border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// =============================================================================================
// ESSENTIAL DIALOGS (JUMP TO AYAH, 15 SAJDAHS, 99 NAMES, MUSHAF STUDIO)
// =============================================================================================
private data class FamousAyahShortcut(
    val titleUrdu: String,
    val titleEnglish: String,
    val reference: String,
    val surahNumber: Int,
    val ayahNumber: Int
)

private val FAMOUS_AYAH_SHORTCUTS = listOf(
    FamousAyahShortcut("آیت الکرسی", "Ayat-ul-Kursi", "2:255", 2, 255),
    FamousAyahShortcut("سورۃ یٰسٓ", "Surah Ya-Sin", "36:1", 36, 1),
    FamousAyahShortcut("سورۃ الملک", "Surah Al-Mulk", "67:1", 67, 1),
    FamousAyahShortcut("سورۃ الکہف", "Surah Al-Kahf", "18:1", 18, 1),
    FamousAyahShortcut("سورۃ الرحمٰن", "Ar-Rahman", "55:1", 55, 1),
    FamousAyahShortcut("سورۃ الواقعہ", "Al-Waqi'ah", "56:1", 56, 1),
    FamousAyahShortcut("خواتیم البقرہ", "Al-Baqarah End", "2:285", 2, 285),
    FamousAyahShortcut("آیتِ کریمہ", "Ayat-e-Karima", "21:87", 21, 87)
)

private val POPULAR_SURAH_NUMBERS_SET = setOf(1, 2, 3, 18, 36, 55, 56, 67, 78, 97, 109, 112, 113, 114)
private val DIRECT_VERSE_JUMP_REGEX = Regex("""^\s*(\d{1,3})\s*[:/\-.\s]\s*(\d{1,3})\s*$""")

@Composable
fun JumpToAyahDialog(
    allSurahs: List<Surah>,
    onDismiss: () -> Unit,
    onJump: (Int, Int) -> Unit
) {
    var selectedSurahNum by remember { mutableIntStateOf(1) }
    var ayahInput by remember { mutableStateOf("1") }
    var surahSearchQuery by remember { mutableStateOf("") }
    var isSurahDropdownOpen by remember { mutableStateOf(false) }
    var surahFilterTab by remember { mutableIntStateOf(0) } // 0: All, 1: Popular, 2: Makki, 3: Madani

    val currentSurah = remember(selectedSurahNum, allSurahs) {
        allSurahs.find { it.number == selectedSurahNum } ?: allSurahs.firstOrNull()
    }
    val maxAyahs = currentSurah?.numberOfAyahs ?: 7
    val parsedAyah = remember(ayahInput, maxAyahs) {
        ayahInput.toIntOrNull()?.coerceIn(1, maxAyahs) ?: 1
    }

    val directVerseMatch: Pair<Surah, Int>? = remember(surahSearchQuery, allSurahs) {
        val m = DIRECT_VERSE_JUMP_REGEX.find(surahSearchQuery)
        if (m != null) {
            val sNum = m.groupValues[1].toIntOrNull()
            val aNum = m.groupValues[2].toIntOrNull()
            val surah = if (sNum != null) allSurahs.find { it.number == sNum } else null
            if (surah != null && aNum != null) {
                Pair(surah, aNum.coerceIn(1, surah.numberOfAyahs))
            } else null
        } else null
    }

    val filteredSurahs = remember(surahSearchQuery, surahFilterTab, allSurahs) {
        val baseList = when (surahFilterTab) {
            1 -> allSurahs.filter { it.number in POPULAR_SURAH_NUMBERS_SET }
            2 -> allSurahs.filter { it.revelationType == RevelationType.MECCAN }
            3 -> allSurahs.filter { it.revelationType == RevelationType.MEDINAN }
            else -> allSurahs
        }
        if (surahSearchQuery.isBlank() || directVerseMatch != null) {
            baseList
        } else {
            val q = surahSearchQuery.trim()
            baseList.filter {
                it.number.toString().contains(q) ||
                    it.nameEnglish.contains(q, ignoreCase = true) ||
                    it.translationEnglish.contains(q, ignoreCase = true) ||
                    it.nameArabic.contains(q)
            }
        }
    }

    val quickAyahMilestones = remember(maxAyahs) {
        buildList {
            add(1)
            for (m in listOf(5, 10, 20, 50, 100, 150, 200, 255)) {
                if (m in 2 until maxAyahs) add(m)
            }
            if (maxAyahs > 1) add(maxAyahs)
        }.distinct()
    }

    val royalEmeraldDark = Color(0xFF042417)
    val royalEmeraldMid = Color(0xFF0A3D26)
    val royalGold = Color(0xFFD4AF37)
    val royalGoldBright = Color(0xFFFFE082)
    val royalParchment = Color(0xFFFAF7F0)
    val royalCardWhite = Color(0xFFFFFDF9)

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
                .fillMaxWidth(0.94f)
                .heightIn(max = 690.dp)
                .testTag("upgraded_jump_to_ayah_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = royalParchment,
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(listOf(royalGold, royalGoldBright, Color(0xFFB45309), royalGold))
            ),
            shadowElevation = 18.dp,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Royal Emerald & Gold Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(royalEmeraldDark, royalEmeraldMid, Color(0xFF125435))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(royalGold.copy(alpha = 0.18f))
                                    .border(1.1.dp, royalGoldBright, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    tint = royalGoldBright,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Jump to Ayah",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.5.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "• آیت پر فوری جائیں",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = royalGoldBright
                                    )
                                }
                                Text(
                                    text = "114 Surahs • 6,236 Verses • Instant Verse Navigator",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color.White.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.9.dp, royalGold.copy(alpha = 0.7f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = royalGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Gold Ornamental Divider Line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, royalGold, royalGoldBright, royalGold, Color.Transparent)
                            )
                        )
                )

                // 2. Scrollable Body Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    // A. Selected Surah Luxury Selector Card
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "1. Select Surah • سورۃ منتخب کریں",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                ),
                                color = royalEmeraldDark,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                            Surface(
                                onClick = { isSurahDropdownOpen = !isSurahDropdownOpen },
                                shape = RoundedCornerShape(8.dp),
                                color = royalGold.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, royalGold.copy(alpha = 0.65f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSurahDropdownOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = royalEmeraldDark,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isSurahDropdownOpen) "فہرست بند کریں" else "تمام ۱۱۴ سورتیں",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = royalEmeraldDark
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { isSurahDropdownOpen = !isSurahDropdownOpen },
                            shape = RoundedCornerShape(16.dp),
                            color = royalCardWhite,
                            border = BorderStroke(
                                1.3.dp,
                                if (isSurahDropdownOpen) royalEmeraldMid else royalGold.copy(alpha = 0.75f)
                            ),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("jump_dialog_selected_surah_card")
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                Brush.linearGradient(listOf(royalEmeraldDark, royalEmeraldMid))
                                            )
                                            .border(1.dp, royalGoldBright, RoundedCornerShape(11.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${currentSurah?.number ?: 1}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            ),
                                            color = royalGoldBright
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${currentSurah?.number ?: 1}. ${currentSurah?.nameEnglish ?: "Al-Fatihah"}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.5.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = royalEmeraldDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            val revLabel = if (currentSurah?.revelationType == RevelationType.MEDINAN) "Madani • مدنی" else "Makki • مکی"
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = royalEmeraldDark.copy(alpha = 0.08f)
                                            ) {
                                                Text(
                                                    text = revLabel,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = royalEmeraldMid,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                )
                                            }
                                            Text(
                                                text = "${currentSurah?.numberOfAyahs ?: 7} Verses",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = Color(0xFF8B6914)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentSurah?.nameArabic ?: "الفاتحة",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = UthmanicHafsFontFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = royalEmeraldDark
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(royalGold.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isSurahDropdownOpen) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = royalEmeraldDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // B. Expandable 114-Surah Search & Filter Picker
                    if (isSurahDropdownOpen) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = Color.White,
                            border = BorderStroke(1.1.dp, royalGold.copy(alpha = 0.65f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = surahSearchQuery,
                                    onValueChange = { surahSearchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "Search Surah or type 2:255, Yasin, 36...",
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = royalEmeraldMid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (surahSearchQuery.isNotBlank()) {
                                            IconButton(onClick = { surahSearchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Clear,
                                                    contentDescription = "Clear",
                                                    tint = Color(0xFF64748B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(11.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = royalEmeraldMid,
                                        unfocusedBorderColor = royalGold.copy(alpha = 0.55f),
                                        focusedContainerColor = royalParchment,
                                        unfocusedContainerColor = royalParchment
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Direct Verse Match Instant Action Banner
                                if (directVerseMatch != null) {
                                    val (matchedSurah, matchedAyah) = directVerseMatch
                                    Surface(
                                        onClick = { onJump(matchedSurah.number, matchedAyah) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = royalEmeraldDark,
                                        border = BorderStroke(1.dp, royalGoldBright),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "⚡ Open ${matchedSurah.nameEnglish} (${matchedSurah.number}:$matchedAyah)",
                                                color = royalGoldBright,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.5.sp
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = royalGoldBright
                                            )
                                        }
                                    }
                                }

                                // Filter Tabs Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    val filterLabels = listOf(
                                        0 to "All (114)",
                                        1 to "Popular ⭐",
                                        2 to "Makki",
                                        3 to "Madani"
                                    )
                                    filterLabels.forEach { (tabIdx, tabLabel) ->
                                        val isTabSelected = surahFilterTab == tabIdx
                                        Surface(
                                            onClick = { surahFilterTab = tabIdx },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isTabSelected) royalEmeraldDark else royalParchment,
                                            border = BorderStroke(
                                                0.8.dp,
                                                if (isTabSelected) royalGoldBright else royalGold.copy(alpha = 0.45f)
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp)
                                            ) {
                                                Text(
                                                    text = tabLabel,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = if (isTabSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (isTabSelected) royalGoldBright else royalEmeraldDark,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                // Scrollable Surah List
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(175.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    items(filteredSurahs, key = { it.number }) { s ->
                                        val isSelected = s.number == selectedSurahNum
                                        Surface(
                                            onClick = {
                                                selectedSurahNum = s.number
                                                ayahInput = "1"
                                                isSurahDropdownOpen = false
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) royalEmeraldDark else royalParchment.copy(alpha = 0.7f),
                                            border = BorderStroke(
                                                if (isSelected) 1.dp else 0.6.dp,
                                                if (isSelected) royalGoldBright else royalGold.copy(alpha = 0.35f)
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
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) royalGoldBright else royalEmeraldDark.copy(alpha = 0.1f)
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = "${s.number}",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (isSelected) royalEmeraldDark else royalEmeraldMid
                                                        )
                                                    }
                                                    Column {
                                                        Text(
                                                            text = s.nameEnglish,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color.White else royalEmeraldDark,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = "${s.numberOfAyahs} Verses • ${s.translationEnglish}",
                                                            fontSize = 10.sp,
                                                            color = if (isSelected) royalGoldBright else Color(0xFF64748B),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = s.nameArabic,
                                                    fontFamily = UthmanicHafsFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) royalGoldBright else royalEmeraldDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // C. Interactive Ayah Number Stepper + Direct Input + Quick Milestone Chips
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = royalCardWhite,
                        border = BorderStroke(1.1.dp, royalGold.copy(alpha = 0.65f)),
                        shadowElevation = 1.5.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. Ayah Number (1 to $maxAyahs)",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    ),
                                    color = royalEmeraldDark
                                )
                                Text(
                                    text = "آیت نمبر منتخب کریں (۱ تا $maxAyahs)",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFF8B6914)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // -10 Stepper
                                if (maxAyahs > 15) {
                                    AyahStepperButton(
                                        label = "-10",
                                        enabled = parsedAyah > 1,
                                        onClick = {
                                            ayahInput = (parsedAyah - 10).coerceAtLeast(1).toString()
                                        }
                                    )
                                }
                                // -1 Stepper
                                AyahStepperButton(
                                    label = "−",
                                    enabled = parsedAyah > 1,
                                    onClick = {
                                        ayahInput = (parsedAyah - 1).coerceAtLeast(1).toString()
                                    }
                                )

                                // Center Ayah Input Field
                                OutlinedTextField(
                                    value = ayahInput,
                                    onValueChange = { input ->
                                        val digits = input.filter { it.isDigit() }.take(3)
                                        ayahInput = digits
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = royalEmeraldDark
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = royalEmeraldMid,
                                        unfocusedBorderColor = royalGold,
                                        focusedContainerColor = royalParchment,
                                        unfocusedContainerColor = royalParchment
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("jump_dialog_ayah_input")
                                )

                                // +1 Stepper
                                AyahStepperButton(
                                    label = "+",
                                    enabled = parsedAyah < maxAyahs,
                                    onClick = {
                                        ayahInput = (parsedAyah + 1).coerceAtMost(maxAyahs).toString()
                                    }
                                )
                                // +10 Stepper
                                if (maxAyahs > 15) {
                                    AyahStepperButton(
                                        label = "+10",
                                        enabled = parsedAyah < maxAyahs,
                                        onClick = {
                                            ayahInput = (parsedAyah + 10).coerceAtMost(maxAyahs).toString()
                                        }
                                    )
                                }
                            }

                            // Quick Ayah Milestone Chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(quickAyahMilestones, key = { it }) { mAyah ->
                                    val isCurrentAyah = parsedAyah == mAyah
                                    val chipText = when (mAyah) {
                                        1 -> "First (1)"
                                        maxAyahs -> "Last ($maxAyahs)"
                                        else -> "Ayah $mAyah"
                                    }
                                    Surface(
                                        onClick = { ayahInput = mAyah.toString() },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isCurrentAyah) royalEmeraldDark else royalParchment,
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isCurrentAyah) royalGoldBright else royalGold.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Text(
                                            text = chipText,
                                            fontSize = 11.sp,
                                            fontWeight = if (isCurrentAyah) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isCurrentAyah) royalGoldBright else royalEmeraldDark,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // D. Famous Quranic Verses & Surahs Quick-Jump Cards
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. Famous Verses & Surahs",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = royalEmeraldDark
                            )
                            Text(
                                text = "مشہور قرآنی آیات و سورتیں (فوری انتخاب)",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xFF8B6914)
                            )
                        }

                        // 2-Column Grid of Famous Shortcuts
                        FAMOUS_AYAH_SHORTCUTS.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val isSelectedShortcut = selectedSurahNum == item.surahNumber && parsedAyah == item.ayahNumber
                                    Surface(
                                        onClick = {
                                            selectedSurahNum = item.surahNumber
                                            ayahInput = item.ayahNumber.toString()
                                            isSurahDropdownOpen = false
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelectedShortcut) royalEmeraldDark else royalCardWhite,
                                        border = BorderStroke(
                                            if (isSelectedShortcut) 1.2.dp else 0.9.dp,
                                            if (isSelectedShortcut) royalGoldBright else royalGold.copy(alpha = 0.55f)
                                        ),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.titleEnglish,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isSelectedShortcut) Color.White else royalEmeraldDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.titleUrdu,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 13.5.sp,
                                                        lineHeight = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSelectedShortcut) royalGoldBright else Color(0xFF8B6914),
                                                    maxLines = 1
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isSelectedShortcut) royalGoldBright.copy(alpha = 0.2f) else royalEmeraldDark.copy(alpha = 0.08f)
                                            ) {
                                                Text(
                                                    text = item.reference,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isSelectedShortcut) royalGoldBright else royalEmeraldMid,
                                                    modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 2.5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Royal Bottom Action Bar
                Surface(
                    color = royalCardWhite,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(13.dp),
                            border = BorderStroke(1.dp, royalGold.copy(alpha = 0.7f)),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Text(
                                text = "Cancel • واپس",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = royalEmeraldDark
                            )
                        }

                        Surface(
                            onClick = {
                                onJump(selectedSurahNum, parsedAyah)
                            },
                            shape = RoundedCornerShape(13.dp),
                            color = royalEmeraldDark,
                            border = BorderStroke(1.2.dp, royalGoldBright),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("jump_dialog_confirm_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(royalEmeraldDark, royalEmeraldMid, royalEmeraldDark)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = royalGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Go to ${currentSurah?.nameEnglish ?: "Surah"} ($selectedSurahNum:$parsedAyah)",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp
                                        ),
                                        color = royalGoldBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
private fun AyahStepperButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(11.dp),
        color = if (enabled) Color(0xFF042417) else Color(0xFFE2E8F0),
        border = BorderStroke(
            0.9.dp,
            if (enabled) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
        ),
        modifier = Modifier
            .height(44.dp)
            .widthIn(min = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Color(0xFFFFE082) else Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
fun DrawerSajdahVersesDialog(
    onDismiss: () -> Unit,
    onSelectSajdah: (Int, Int) -> Unit
) {
    UpgradedSajdahVersesDialog(
        onDismiss = onDismiss,
        onSelectSajdah = onSelectSajdah
    )
}

@Composable
fun DrawerAsmaUlHusnaDialog(
    onDismiss: () -> Unit
) {
    UpgradedAsmaUlHusnaDialog(
        onDismiss = onDismiss
    )
}


// =============================================================================================
// ADVANCED MUSHAF TYPE & QURANIC SCRIPT STUDIO
// =============================================================================================
@Composable
fun AdvancedMushafTypeStudioCard(
    settings: AppSettings,
    settingsManager: AppSettingsManager,
    onOpenFullStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePreset = remember(settings.mushafType) {
        resolveMushafStylePreset(settings.mushafType)
    }
    val accentColor = remember(activePreset.accentColorHex) { Color(activePreset.accentColorHex) }
    val borderGold = remember(activePreset.borderGoldHex) { Color(activePreset.borderGoldHex) }

    val highlightedSample = remember(activePreset.sampleArabic, settings.tajweedColors) {
        com.example.util.TajweedHighlighter.highlight(
            text = activePreset.sampleArabic,
            enabled = settings.tajweedColors,
            defaultTextColor = Color(0xFF0F172A)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("advanced_mushaf_type_studio_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF8)),
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(listOf(borderGold, Color(0xFF065F46), borderGold))
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFullStudio),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF065F46),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = "Mushaf Studio",
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activePreset.titleUrdu,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFF064E3B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activePreset.titleEnglish,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = onOpenFullStudio,
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF065F46),
                    border = BorderStroke(1.dp, Color(0xFFD4AF37))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = Color(0xFFFFE082),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "اسٹوڈیو کھولیں",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFF8DC)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val previewFontSize = (settings.arabicFontSize.coerceIn(20, 28) * activePreset.fontSizeScale)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFBF7EE),
                border = BorderStroke(1.dp, borderGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = highlightedSample,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = activePreset.fontFamily,
                        fontSize = previewFontSize.sp,
                        lineHeight = (previewFontSize * 1.90f).sp,
                        textDirection = TextDirection.Rtl
                    ),
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                AVAILABLE_MUSHAF_TYPES.forEach { preset ->
                    val isSelected = preset.id == activePreset.id
                    Surface(
                        onClick = { settingsManager.setMushafType(preset.id) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) Color(0xFF065F46) else Color.White,
                        border = BorderStroke(
                            if (isSelected) 1.2.dp else 0.8.dp,
                            if (isSelected) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = preset.badgeUrdu,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isSelected) Color(0xFFFFF8DC) else Color(0xFF1E293B)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class StudioPaperTheme(
    val id: String,
    val titleUrdu: String,
    val bgColor: Color,
    val borderColor: Color,
    val textColor: Color,
    val isDark: Boolean = false
)

private val STUDIO_PAPER_THEMES = listOf(
    StudioPaperTheme(
        id = "royal_cream",
        titleUrdu = "شاہی کریم",
        bgColor = Color(0xFFFBF7EE),
        borderColor = Color(0xFFD4AF37),
        textColor = Color(0xFF0F172A),
        isDark = false
    ),
    StudioPaperTheme(
        id = "madinah_gold",
        titleUrdu = "مدینہ گولڈ",
        bgColor = Color(0xFFFEF9E7),
        borderColor = Color(0xFFD97706),
        textColor = Color(0xFF1E293B),
        isDark = false
    ),
    StudioPaperTheme(
        id = "taj_white",
        titleUrdu = "تاج سفید",
        bgColor = Color(0xFFFFFFFF),
        borderColor = Color(0xFF059669),
        textColor = Color(0xFF090D16),
        isDark = false
    ),
    StudioPaperTheme(
        id = "emerald_night",
        titleUrdu = "زمرد نائٹ",
        bgColor = Color(0xFF042F1D),
        borderColor = Color(0xFFFFE082),
        textColor = Color(0xFFFFFBEB),
        isDark = true
    ),
    StudioPaperTheme(
        id = "sepia_warm",
        titleUrdu = "سیپیا",
        bgColor = Color(0xFFF4ECD8),
        borderColor = Color(0xFFB08D57),
        textColor = Color(0xFF3E2C1C),
        isDark = false
    ),
    StudioPaperTheme(
        id = "midnight_black",
        titleUrdu = "رات کا سیاہ",
        bgColor = Color(0xFF000000),
        borderColor = Color(0xFF8A7330),
        textColor = Color(0xFFE8DDB5),
        isDark = true
    )
)

private val STUDIO_SAMPLE_VERSES = listOf(
    "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ ﴿١﴾",
    "الْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ ﴿٢﴾",
    "اَللّٰهُ لَآ إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّوْمُ ۚ ﴿٢٥٥﴾",
    "ذٰلِكَ الْكِتٰبُ لَا رَيْبَ ۛ فِيْهِ ۛ هُدًى لِّلْمُتَّقِيْنَ ﴿٢﴾",
    "يٰسٓ ﴿١﴾ وَالْقُرْاٰنِ الْحَكِيْمِ ﴿٢﴾",
    "اَلرَّحْمٰنُ ﴿١﴾ عَلَّمَ الْقُرْاٰنَ ﴿٢﴾"
)

@Composable
fun AdvancedMushafPickerDialog(
    selectedMushafType: String,
    arabicFontSize: Int,
    showTajweed: Boolean,
    onSelect: (String) -> Unit,
    onToggleTajweed: () -> Unit,
    onAdjustFontSize: (Int) -> Unit,
    onSetFontSize: (Int) -> Unit = {},
    wordByWord: Boolean = true,
    onToggleWordByWord: () -> Unit = {},
    showTranslation: Boolean = true,
    onToggleTranslation: () -> Unit = {},
    hifzMode: Boolean = false,
    onToggleHifzMode: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settingsManager = remember(context) { AppSettingsManager(context) }
    val liveSettings by settingsManager.settings.collectAsState()
    val mushafPrefs = remember(context) {
        context.getSharedPreferences("mushaf_prefs", android.content.Context.MODE_PRIVATE)
    }

    val effectiveMushafType = liveSettings.mushafType.ifBlank { selectedMushafType }
    val effectiveArabicFontSize = liveSettings.arabicFontSize
    val effectiveShowTajweed = liveSettings.tajweedColors
    val effectiveWordByWord = liveSettings.wordByWord
    val effectiveShowTranslation = liveSettings.showTranslation
    val effectiveHifzMode = liveSettings.hifzMode
    val selectedPaperId = liveSettings.mushafPaperId
    val irabSpacingMode = liveSettings.irabSpacingMode
    val isBoldArabic = liveSettings.arabicBoldMode

    var selectedCategory by remember { mutableStateOf("ALL") }
    var sampleVerseIndex by remember { mutableIntStateOf(0) }

    val activePaper = remember(selectedPaperId) {
        STUDIO_PAPER_THEMES.find { it.id == selectedPaperId } ?: STUDIO_PAPER_THEMES.first()
    }
    val activePreset = remember(effectiveMushafType) {
        resolveMushafStylePreset(effectiveMushafType)
    }

    val irabLineHeightBoost = remember(irabSpacingMode) {
        when (irabSpacingMode) {
            "extra_clear" -> 1.18f
            "spacious" -> 1.08f
            else -> 1.0f
        }
    }
    val irabWordSpace = remember(irabSpacingMode) {
        when (irabSpacingMode) {
            "extra_clear" -> "   "
            "spacious" -> "  "
            else -> " "
        }
    }
    val effectiveArabicWeight = if (isBoldArabic) FontWeight.Bold else FontWeight.Normal

    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == "ALL") {
            AVAILABLE_MUSHAF_TYPES
        } else {
            AVAILABLE_MUSHAF_TYPES.filter { it.category == selectedCategory }
        }
    }

    val rawLivePreviewVerse = STUDIO_SAMPLE_VERSES[sampleVerseIndex % STUDIO_SAMPLE_VERSES.size]
    val livePreviewVerse = remember(rawLivePreviewVerse, irabWordSpace, activePreset.id) {
        val adapted = com.example.ui.theme.formatArabicTextForFont(rawLivePreviewVerse, activePreset.fontFamily)
        if (irabWordSpace == " ") adapted
        else adapted.replace(" ", irabWordSpace)
    }
    val livePreviewAnnotated = remember(livePreviewVerse, effectiveShowTajweed, activePaper.textColor) {
        com.example.util.TajweedHighlighter.highlight(
            text = livePreviewVerse,
            enabled = effectiveShowTajweed,
            defaultTextColor = activePaper.textColor
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.94f)
                .testTag("advanced_mushaf_studio_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFFDFBF7),
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(
                    listOf(
                        Color(0xFFD4AF37),
                        Color(0xFF065F46),
                        Color(0xFFFFE082),
                        Color(0xFF065F46)
                    )
                )
            ),
            shadowElevation = 22.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // =========================================================================
                // 1. ULTRA-COMPACT ROYAL EMERALD GREEN & GOLD HEADER BANNER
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
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Close Button + Active Count Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.7f)),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close Studio",
                                        tint = Color(0xFFFFF8DC),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFFFE082).copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, Color(0xFFFFE082))
                            ) {
                                Text(
                                    text = "١٧ قرآنی خطوط • پوری ایپ میں فعال",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFFFE082),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Right: Title & Subtitle in compact style + Medallion icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "مصحف و قرآنی رسم الخط اسٹوڈیو",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = "Taj Company 13/15/16-Line • Madinah • Global Sync",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = Color(0xFFA7F3D0)
                                )
                            }
                            Text(
                                text = "۞",
                                fontSize = 19.sp,
                                color = Color(0xFFFFE082),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Golden Ornamental Hairline Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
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
                // 2. SCROLLABLE STUDIO CONTENT (COMPACT LIVE PREVIEW + CONTROLS + 17 MUSHAFS)
                // =========================================================================
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // ---------------------------------------------------------------------
                    // A. COMPACT LIVE INTERACTIVE QURAN PREVIEW STAGE
                    // ---------------------------------------------------------------------
                    item(key = "live_preview_stage") {
                        Card(
                            shape = RoundedCornerShape(13.dp),
                            colors = CardDefaults.cardColors(containerColor = activePaper.bgColor),
                            border = BorderStroke(1.2.dp, activePaper.borderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            ) {
                                // Top bar inside live preview: Active Script badge + Switch Sample Verse button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = { sampleVerseIndex = (sampleVerseIndex + 1) % STUDIO_SAMPLE_VERSES.size },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (activePaper.isDark) Color(0xFF065F46) else Color(0xFFE8F5E9),
                                        border = BorderStroke(0.8.dp, Color(0xFF10B981)),
                                        modifier = Modifier.height(23.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Autorenew,
                                                contentDescription = null,
                                                tint = if (activePaper.isDark) Color(0xFFFFE082) else Color(0xFF065F46),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "آیت بدلیں (${sampleVerseIndex + 1}/${STUDIO_SAMPLE_VERSES.size})",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (activePaper.isDark) Color(0xFFFFF8DC) else Color(0xFF065F46)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "لائیو قرآنی پریویو • ${activePreset.badgeUrdu}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (activePaper.isDark) Color(0xFFFFE082) else Color(0xFF065F46)
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.Visibility,
                                            contentDescription = null,
                                            tint = if (activePaper.isDark) Color(0xFFFFE082) else Color(0xFF065F46),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                val liveSize = (effectiveArabicFontSize.coerceIn(18, 30) * activePreset.fontSizeScale * 0.90f)
                                Text(
                                    text = livePreviewAnnotated,
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = activePreset.fontFamily,
                                        fontWeight = effectiveArabicWeight,
                                        fontSize = liveSize.sp,
                                        lineHeight = (liveSize * activePreset.lineHeightMultiplier * irabLineHeightBoost).sp,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    color = activePaper.textColor,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )

                                // Compact Diacritic Verification Strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val diacriticBadges = listOf(
                                        "کھڑا زبر: إِلٰهَ • عَلٰى",
                                        "الٹا پیش: لَهٗ • رَبُّهٗ",
                                        "کھڑی زیر: بِهٖ • فِيْهِ",
                                        "جزم و مد: يُؤْمِنُوْنَ"
                                    )
                                    diacriticBadges.forEach { badge ->
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = if (activePaper.isDark) Color(0xFF064E3B) else Color(0xFFF1F5F9),
                                            border = BorderStroke(
                                                0.6.dp,
                                                activePaper.borderColor.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier.height(20.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            ) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = activePreset.fontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = effectiveArabicWeight
                                                    ),
                                                    color = activePaper.textColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---------------------------------------------------------------------
                    // B. ULTRA-COMPACT ADVANCED CONTROL RIBBON (FONT, BOLD, TINT, I'RAB & TOGGLES)
                    // ---------------------------------------------------------------------
                    item(key = "studio_controls_deck") {
                        Card(
                            shape = RoundedCornerShape(13.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(0.9.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // Row 1: Font Size Stepper + Bold Toggle + Tajweed Toggle + Paper Colors
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left: Font Stepper + Quick Toggles
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                val nextSize = (effectiveArabicFontSize - 2).coerceIn(18, 44)
                                                settingsManager.setArabicFontSize(nextSize)
                                                onAdjustFontSize(-2)
                                                onSetFontSize(nextSize)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFF1F5F9),
                                            border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                                                Text(
                                                    text = "A-",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                                    color = Color(0xFF1E293B)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFF065F46),
                                            border = BorderStroke(0.8.dp, Color(0xFFD4AF37)),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                                                Text(
                                                    text = "${effectiveArabicFontSize}sp",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                                    color = Color(0xFFFFF8DC)
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                val nextSize = (effectiveArabicFontSize + 2).coerceIn(18, 44)
                                                settingsManager.setArabicFontSize(nextSize)
                                                onAdjustFontSize(2)
                                                onSetFontSize(nextSize)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xFFE8F5E9),
                                            border = BorderStroke(0.8.dp, Color(0xFF10B981)),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                                                Text(
                                                    text = "A+",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                                    color = Color(0xFF065F46)
                                                )
                                            }
                                        }

                                        // Bold Toggle Chip
                                        Surface(
                                            onClick = {
                                                settingsManager.setArabicBoldMode(!isBoldArabic)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isBoldArabic) Color(0xFF065F46) else Color(0xFFF8FAFC),
                                            border = BorderStroke(0.8.dp, if (isBoldArabic) Color(0xFFD4AF37) else Color(0xFFCBD5E1)),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                                Text(
                                                    text = if (isBoldArabic) "✓ جلی" else "جلی خط",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (isBoldArabic) Color(0xFFFFF8DC) else Color(0xFF334155)
                                                )
                                            }
                                        }

                                        // Tajweed Colors Quick Toggle
                                        Surface(
                                            onClick = {
                                                settingsManager.setTajweedColors(!effectiveShowTajweed)
                                                onToggleTajweed()
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (effectiveShowTajweed) Color(0xFF0D9488) else Color(0xFFF8FAFC),
                                            border = BorderStroke(0.8.dp, if (effectiveShowTajweed) Color(0xFF2DD4BF) else Color(0xFFCBD5E1)),
                                            modifier = Modifier.height(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                                Text(
                                                    text = if (effectiveShowTajweed) "✓ تجوید" else "تجوید",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (effectiveShowTajweed) Color.White else Color(0xFF334155)
                                                )
                                            }
                                        }
                                    }

                                    // Right: Paper Color Dots Swatches
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        STUDIO_PAPER_THEMES.forEach { paper ->
                                            val isPaperSelected = paper.id == selectedPaperId
                                            Surface(
                                                onClick = {
                                                    settingsManager.setMushafPaperId(paper.id)
                                                },
                                                shape = CircleShape,
                                                color = paper.bgColor,
                                                border = BorderStroke(
                                                    if (isPaperSelected) 2.dp else 0.8.dp,
                                                    if (isPaperSelected) Color(0xFF059669) else Color(0xFF94A3B8)
                                                ),
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                if (isPaperSelected) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(6.dp)
                                                                .background(
                                                                    if (paper.isDark) Color(0xFFFFE082) else Color(0xFF059669),
                                                                    CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Row 2: I'rab Comfort & Line Spacing Pills
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val irabModes = listOf(
                                            Triple("standard", "معیاری اعراب", "نارمل"),
                                            Triple("spacious", "کھلا و واضح", "آسان"),
                                            Triple("extra_clear", "بہت کھلا اعراب", "جلی")
                                        )
                                        irabModes.forEach { (modeId, labelUrdu, _) ->
                                            val isModeSelected = irabSpacingMode == modeId
                                            Surface(
                                                onClick = {
                                                    settingsManager.setIrabSpacingMode(modeId)
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isModeSelected) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                                                border = BorderStroke(
                                                    if (isModeSelected) 1.2.dp else 0.7.dp,
                                                    if (isModeSelected) Color(0xFF059669) else Color(0xFFCBD5E1)
                                                ),
                                                modifier = Modifier.height(22.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 6.dp)
                                                ) {
                                                    Text(
                                                        text = if (isModeSelected) "✓ $labelUrdu" else labelUrdu,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (isModeSelected) Color(0xFF065F46) else Color(0xFF334155)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "اعراب کی کشادگی:",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color(0xFF064E3B)
                                    )
                                }

                                // Row 3: Quick Study Toggles + Tajweed Legend Strip
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = {
                                            settingsManager.setWordByWord(!effectiveWordByWord)
                                            onToggleWordByWord()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (effectiveWordByWord) Color(0xFF065F46) else Color(0xFFF1F5F9),
                                        border = BorderStroke(0.7.dp, if (effectiveWordByWord) Color(0xFFD4AF37) else Color(0xFFCBD5E1)),
                                        modifier = Modifier.height(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(
                                                text = if (effectiveWordByWord) "✓ لفظ بہ لفظ" else "لفظ بہ لفظ",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (effectiveWordByWord) Color(0xFFFFF8DC) else Color(0xFF334155)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            settingsManager.setShowTranslation(!effectiveShowTranslation)
                                            onToggleTranslation()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (effectiveShowTranslation) Color(0xFF065F46) else Color(0xFFF1F5F9),
                                        border = BorderStroke(0.7.dp, if (effectiveShowTranslation) Color(0xFFD4AF37) else Color(0xFFCBD5E1)),
                                        modifier = Modifier.height(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(
                                                text = if (effectiveShowTranslation) "✓ اردو ترجمہ" else "اردو ترجمہ",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (effectiveShowTranslation) Color(0xFFFFF8DC) else Color(0xFF334155)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            settingsManager.setHifzMode(!effectiveHifzMode)
                                            onToggleHifzMode()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (effectiveHifzMode) Color(0xFF065F46) else Color(0xFFF1F5F9),
                                        border = BorderStroke(0.7.dp, if (effectiveHifzMode) Color(0xFFD4AF37) else Color(0xFFCBD5E1)),
                                        modifier = Modifier.height(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                            Text(
                                                text = if (effectiveHifzMode) "✓ حفظ موڈ" else "حفظ موڈ",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (effectiveHifzMode) Color(0xFFFFF8DC) else Color(0xFF334155)
                                            )
                                        }
                                    }

                                    // Tajweed Quick Color Legend Dots
                                    Row(
                                        modifier = Modifier
                                            .background(Color(0xFFF8FAFC), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TajweedLegendDot("غُنّہ", Color(0xFF16A34A))
                                        TajweedLegendDot("اخفاء", Color(0xFF0D9488))
                                        TajweedLegendDot("مد", Color(0xFFDC2626))
                                        TajweedLegendDot("قلقلہ", Color(0xFF2563EB))
                                        TajweedLegendDot("اقلاب", Color(0xFF9333EA))
                                    }
                                }
                            }
                        }
                    }

                    // ---------------------------------------------------------------------
                    // C. SECTION HEADER & CATEGORY FILTER PILLS FOR MUSHAF SCRIPTS
                    // ---------------------------------------------------------------------
                    item(key = "mushaf_list_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${filteredPresets.size} / ${AVAILABLE_MUSHAF_TYPES.size} مستند مصاحف",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF059669)
                                )
                                Text(
                                    text = "تاج کمپنی اور عالمی قرآنی خطوط منتخب کریں:",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF064E3B)
                                )
                            }

                            // Category Filter Bar (All / Taj Company / Madinah & Naskh / Tajweed & Page)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val categories = listOf(
                                    "ALL" to "تمام خطوط (${AVAILABLE_MUSHAF_TYPES.size})",
                                    "MADINAH_NASKH" to "رسم عثمانی و نسخ (${AVAILABLE_MUSHAF_TYPES.count { it.category == "MADINAH_NASKH" }})",
                                    "TAJ_COMPANY" to "ہند پاک و تاج کمپنی (${AVAILABLE_MUSHAF_TYPES.count { it.category == "TAJ_COMPANY" }})",
                                    "QURANI_SPECIAL" to "قرآنی عربی اسٹائل (${AVAILABLE_MUSHAF_TYPES.count { it.category == "QURANI_SPECIAL" }})",
                                    "TAJWEED_SPECIAL" to "تجویدی و صفحہ (${AVAILABLE_MUSHAF_TYPES.count { it.category == "TAJWEED_SPECIAL" }})"
                                )
                                categories.forEach { (catId, catTitle) ->
                                    val isCatSelected = selectedCategory == catId
                                    Surface(
                                        onClick = { selectedCategory = catId },
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (isCatSelected) Color(0xFF065F46) else Color.White,
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isCatSelected) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier
                                            .height(24.dp)
                                            .testTag("mushaf_cat_$catId")
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                            Text(
                                                text = catTitle,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isCatSelected) Color(0xFFFFF8DC) else Color(0xFF1E293B)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---------------------------------------------------------------------
                    // D. UPGRADED MUSHAF SCRIPT CARDS (SPACE-OPTIMIZED & BEAUTIFUL)
                    // ---------------------------------------------------------------------
                    items(filteredPresets, key = { it.id }) { preset ->
                        val isSelected = preset.id == activePreset.id
                        val cardAccent = Color(preset.accentColorHex)
                        val cardGold = Color(preset.borderGoldHex)
                        val sampleSize = (effectiveArabicFontSize.coerceIn(20, 28) * preset.fontSizeScale * 0.94f)
                        val spacedSampleArabic = remember(preset.sampleArabic, irabWordSpace, preset.id) {
                            val adapted = com.example.ui.theme.formatArabicTextForFont(preset.sampleArabic, preset.fontFamily)
                            if (irabWordSpace == " ") adapted
                            else adapted.replace(" ", irabWordSpace)
                        }
                        val sampleText = remember(spacedSampleArabic, effectiveShowTajweed, activePaper.textColor) {
                            com.example.util.TajweedHighlighter.highlight(
                                text = spacedSampleArabic,
                                enabled = effectiveShowTajweed,
                                defaultTextColor = activePaper.textColor
                            )
                        }

                        Card(
                            onClick = {
                                settingsManager.setMushafType(preset.id)
                                mushafPrefs.edit().putBoolean("use_original_pdf_mushaf", false).apply()
                                onSelect(preset.id)
                            },
                            shape = RoundedCornerShape(13.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) Color(0xFFFFFEF5) else Color.White
                            ),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 0.8.dp,
                                if (isSelected) Color(0xFFD4AF37) else Color(0xFFE2E8F0)
                            ),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = if (isSelected) 3.dp else 0.8.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mushaf_preset_card_${preset.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
                                // Top Header Row: Title on left, Badge pill on right
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = preset.titleUrdu,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isSelected) Color(0xFF064E3B) else cardAccent,
                                            textAlign = TextAlign.Start
                                        )
                                        Text(
                                            text = preset.subtitleUrdu,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp
                                            ),
                                            color = Color(0xFF475569),
                                            textAlign = TextAlign.Start
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) Color(0xFF064E3B) else cardGold.copy(alpha = 0.16f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isSelected) Color(0xFF064E3B) else cardGold.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.height(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                                            Text(
                                                text = preset.badgeUrdu,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isSelected) Color.White else cardAccent,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Arabic Sample Box
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = activePaper.bgColor,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isSelected) Color(0xFFD4AF37) else cardGold.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = sampleText,
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontFamily = preset.fontFamily,
                                            fontWeight = effectiveArabicWeight,
                                            fontSize = sampleSize.sp,
                                            lineHeight = (sampleSize * preset.lineHeightMultiplier * irabLineHeightBoost).sp,
                                            textDirection = TextDirection.Rtl
                                        ),
                                        color = activePaper.textColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Bottom Metadata Strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = preset.scriptOrigin,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = Color(0xFF64748B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = {
                                            settingsManager.setMushafType(preset.id)
                                            mushafPrefs.edit().putBoolean("use_original_pdf_mushaf", false).apply()
                                            onSelect(preset.id)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) Color(0xFF065F46) else Color(0xFFF1F5F9),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isSelected) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
                                        ),
                                        modifier = Modifier.height(22.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Text(
                                                text = if (isSelected) "✓ پوری ایپ میں لاگو شدہ" else "منتخب کریں و لاگو کریں",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (isSelected) Color(0xFFFFF8DC) else Color(0xFF065F46)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 3. COMPACT ROYAL EMERALD GREEN FOOTER BAR
                // =========================================================================
                Surface(
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${activePreset.badgeUrdu} • پوری ایپ میں فعال",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFF065F46)
                            )
                            Text(
                                text = "Font: ${effectiveArabicFontSize}sp • Bold: ${if (isBoldArabic) "ON" else "OFF"} • Tajweed: ${if (effectiveShowTajweed) "ON" else "OFF"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = Color(0xFF64748B)
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF065F46),
                                contentColor = Color(0xFFFFF8DC)
                            ),
                            border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFFFFE082),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "محفوظ کریں • Done",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioQuickToggleChip(
    labelUrdu: String,
    isActive: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (isActive) Color(0xFF065F46) else Color(0xFFF1F5F9),
        border = BorderStroke(
            0.9.dp,
            if (isActive) Color(0xFFD4AF37) else Color(0xFFCBD5E1)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) Color(0xFFFFE082) else Color(0xFF475569),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = labelUrdu,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isActive) Color(0xFFFFF8DC) else Color(0xFF334155)
            )
        }
    }
}

@Composable
private fun TajweedLegendDot(
    labelUrdu: String,
    dotColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = labelUrdu,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            color = Color(0xFF334155)
        )
    }
}
