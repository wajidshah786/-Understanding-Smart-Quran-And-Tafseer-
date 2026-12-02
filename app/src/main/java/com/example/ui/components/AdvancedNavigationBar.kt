package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BottomNavItem
import com.example.audio.AudioPlaybackState
import com.example.data.local.entity.ReadingProgressEntity
import com.example.data.model.Surah
import com.example.ui.navigation.Screen
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class QuickCommandItem(
    val title: String,
    val titleUrdu: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val isActiveRoute: Boolean = false,
    val onClick: () -> Unit
)

data class NavStyleOption(
    val id: String,
    val title: String,
    val titleUrdu: String,
    val icon: ImageVector
)

data class LiquidGlassPalette(
    val id: String,
    val name: String,
    val nameUrdu: String,
    val dockTop: Color,
    val dockMid: Color,
    val dockBottom: Color,
    val lensTop: Color,
    val lensMid: Color,
    val lensBottom: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val unselectedIconColor: Color,
    val unselectedTextColor: Color,
    val isDarkGlass: Boolean = false
)

private val LIQUID_GLASS_PALETTES = listOf(
    LiquidGlassPalette(
        id = "EmeraldCrystal",
        name = "Royal Emerald Green",
        nameUrdu = "شاہی سبز گنبدِ خضریٰ",
        dockTop = Color(0xFF065F46),
        dockMid = Color(0xFF0A4D2E),
        dockBottom = Color(0xFF042F1D),
        lensTop = Color(0xFF10B981),
        lensMid = Color(0xFF059669),
        lensBottom = Color(0xFF047857),
        primaryAccent = Color(0xFF34D399),
        secondaryAccent = Color(0xFFFFE082),
        unselectedIconColor = Color(0xFFA7F3D0),
        unselectedTextColor = Color(0xFFECFDF5),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "ObsidianGold",
        name = "Kiswah Gold",
        nameUrdu = "کسوہ گولڈ",
        dockTop = Color(0xFF1A1612),
        dockMid = Color(0xFF120F0C),
        dockBottom = Color(0xFF090806),
        lensTop = Color(0xFFFBBF24),
        lensMid = Color(0xFFD97706),
        lensBottom = Color(0xFF92400E),
        primaryAccent = Color(0xFFFBBF24),
        secondaryAccent = Color(0xFFFFE082),
        unselectedIconColor = Color(0xFFFDE68A),
        unselectedTextColor = Color(0xFFFEF3C7),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "MadinahGreen",
        name = "Madinah Dome",
        nameUrdu = "گنبدِ خضریٰ",
        dockTop = Color(0xFF043927),
        dockMid = Color(0xFF03281B),
        dockBottom = Color(0xFF011810),
        lensTop = Color(0xFF34D399),
        lensMid = Color(0xFF059669),
        lensBottom = Color(0xFF064E3B),
        primaryAccent = Color(0xFF34D399),
        secondaryAccent = Color(0xFFFDE047),
        unselectedIconColor = Color(0xFFA7F3D0),
        unselectedTextColor = Color(0xFFECFDF5),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "MakkahNight",
        name = "Kaaba Onyx",
        nameUrdu = "غلافِ کعبہ",
        dockTop = Color(0xFF18181B),
        dockMid = Color(0xFF0F0F12),
        dockBottom = Color(0xFF070709),
        lensTop = Color(0xFFFACC15),
        lensMid = Color(0xFFCA8A04),
        lensBottom = Color(0xFF854D0E),
        primaryAccent = Color(0xFFFACC15),
        secondaryAccent = Color(0xFFFEF08A),
        unselectedIconColor = Color(0xFFFDE68A),
        unselectedTextColor = Color(0xFFFEF9C3),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "SapphirePrism",
        name = "Sapphire Prism",
        nameUrdu = "سفائر پرزم",
        dockTop = Color(0xFF0F2942),
        dockMid = Color(0xFF091B2E),
        dockBottom = Color(0xFF05101D),
        lensTop = Color(0xFF38BDF8),
        lensMid = Color(0xFF0284C7),
        lensBottom = Color(0xFF1D4ED8),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFFFE082),
        unselectedIconColor = Color(0xFFBAE6FD),
        unselectedTextColor = Color(0xFFE0F2FE),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "RoyalChampagne",
        name = "Golden Pearl",
        nameUrdu = "گولڈن پرل",
        dockTop = Color(0xFFFFFDF7),
        dockMid = Color(0xFFFEF3C7),
        dockBottom = Color(0xFFFDE68A),
        lensTop = Color(0xFFFBBF24),
        lensMid = Color(0xFFD97706),
        lensBottom = Color(0xFFB45309),
        primaryAccent = Color(0xFFB45309),
        secondaryAccent = Color(0xFFD97706),
        unselectedIconColor = Color(0xFF92400E),
        unselectedTextColor = Color(0xFF78350F),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "JadeMint",
        name = "Medina Mint",
        nameUrdu = "مدینہ منٹ",
        dockTop = Color(0xFFECFDF5),
        dockMid = Color(0xFFD1FAE5),
        dockBottom = Color(0xFFA7F3D0),
        lensTop = Color(0xFF10B981),
        lensMid = Color(0xFF059669),
        lensBottom = Color(0xFF065F46),
        primaryAccent = Color(0xFF059669),
        secondaryAccent = Color(0xFFD97706),
        unselectedIconColor = Color(0xFF047857),
        unselectedTextColor = Color(0xFF064E3B),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "CrystalAqua",
        name = "Crystal Aqua",
        nameUrdu = "کرسٹل ایکوا",
        dockTop = Color(0xFFF4FBFF),
        dockMid = Color(0xFFDDF2FD),
        dockBottom = Color(0xFFC2E7FA),
        lensTop = Color(0xFF0EA5E9),
        lensMid = Color(0xFF0284C7),
        lensBottom = Color(0xFF0F766E),
        primaryAccent = Color(0xFF0284C7),
        secondaryAccent = Color(0xFFF59E0B),
        unselectedIconColor = Color(0xFF0369A1),
        unselectedTextColor = Color(0xFF0C4A6E),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "RoyalAmethyst",
        name = "Royal Amethyst",
        nameUrdu = "رائل ایمتھسٹ",
        dockTop = Color(0xFFF5F3FF),
        dockMid = Color(0xFFEDE9FE),
        dockBottom = Color(0xFFDDD6FE),
        lensTop = Color(0xFFA855F7),
        lensMid = Color(0xFF7C3AED),
        lensBottom = Color(0xFF4C1D95),
        primaryAccent = Color(0xFF7C3AED),
        secondaryAccent = Color(0xFFF59E0B),
        unselectedIconColor = Color(0xFF6D28D9),
        unselectedTextColor = Color(0xFF3B0764),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "RoseQuartz",
        name = "Rose Quartz",
        nameUrdu = "روز کوارٹز",
        dockTop = Color(0xFFFFF1F2),
        dockMid = Color(0xFFFFE4E6),
        dockBottom = Color(0xFFFECDD3),
        lensTop = Color(0xFFF43F5E),
        lensMid = Color(0xFFE11D48),
        lensBottom = Color(0xFF9F1239),
        primaryAccent = Color(0xFFE11D48),
        secondaryAccent = Color(0xFFD97706),
        unselectedIconColor = Color(0xFFBE123C),
        unselectedTextColor = Color(0xFF881337),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "RubyVelvet",
        name = "Ruby Velvet",
        nameUrdu = "روبی ویلویٹ",
        dockTop = Color(0xFF3B0A1E),
        dockMid = Color(0xFF280614),
        dockBottom = Color(0xFF19030C),
        lensTop = Color(0xFFFB7185),
        lensMid = Color(0xFFE11D48),
        lensBottom = Color(0xFF9F1239),
        primaryAccent = Color(0xFFFB7185),
        secondaryAccent = Color(0xFFFFE082),
        unselectedIconColor = Color(0xFFFECDD3),
        unselectedTextColor = Color(0xFFFFF1F2),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "TurquoiseLagoon",
        name = "Turquoise",
        nameUrdu = "فیروزی گلاس",
        dockTop = Color(0xFFF0FDFA),
        dockMid = Color(0xFFCCFBF1),
        dockBottom = Color(0xFF99F6E4),
        lensTop = Color(0xFF14B8A6),
        lensMid = Color(0xFF0D9488),
        lensBottom = Color(0xFF115E59),
        primaryAccent = Color(0xFF0D9488),
        secondaryAccent = Color(0xFFF59E0B),
        unselectedIconColor = Color(0xFF0F766E),
        unselectedTextColor = Color(0xFF134E4A),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "SunsetCoral",
        name = "Sunset Coral",
        nameUrdu = "سن سیٹ کورل",
        dockTop = Color(0xFFFFF7ED),
        dockMid = Color(0xFFFFEDD5),
        dockBottom = Color(0xFFFED7AA),
        lensTop = Color(0xFFFB923C),
        lensMid = Color(0xFFEA580C),
        lensBottom = Color(0xFF9A3412),
        primaryAccent = Color(0xFFEA580C),
        secondaryAccent = Color(0xFFD97706),
        unselectedIconColor = Color(0xFFC2410C),
        unselectedTextColor = Color(0xFF7C2D12),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "CelestialIndigo",
        name = "Star Indigo",
        nameUrdu = "اسٹار انڈیگو",
        dockTop = Color(0xFF1E1B4B),
        dockMid = Color(0xFF151238),
        dockBottom = Color(0xFF0C0A24),
        lensTop = Color(0xFF818CF8),
        lensMid = Color(0xFF4F46E5),
        lensBottom = Color(0xFF3730A3),
        primaryAccent = Color(0xFF818CF8),
        secondaryAccent = Color(0xFFFFE082),
        unselectedIconColor = Color(0xFFC7D2FE),
        unselectedTextColor = Color(0xFFE0E7FF),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "NeonCyberCyan",
        name = "Electric Cyan",
        nameUrdu = "نیون سائین",
        dockTop = Color(0xFF083344),
        dockMid = Color(0xFF062430),
        dockBottom = Color(0xFF03151D),
        lensTop = Color(0xFF22D3EE),
        lensMid = Color(0xFF06B6D4),
        lensBottom = Color(0xFF0E7490),
        primaryAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFFFDE047),
        unselectedIconColor = Color(0xFFA5F3FC),
        unselectedTextColor = Color(0xFFECFEFF),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "CrimsonGarnet",
        name = "Garnet Flame",
        nameUrdu = "گارنیٹ فلیم",
        dockTop = Color(0xFF450A0A),
        dockMid = Color(0xFF300707),
        dockBottom = Color(0xFF1C0404),
        lensTop = Color(0xFFF87171),
        lensMid = Color(0xFFDC2626),
        lensBottom = Color(0xFF991B1B),
        primaryAccent = Color(0xFFF87171),
        secondaryAccent = Color(0xFFFBBF24),
        unselectedIconColor = Color(0xFFFECACA),
        unselectedTextColor = Color(0xFFFEF2F2),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "AmberHoney",
        name = "Golden Topaz",
        nameUrdu = "گولڈن پکھراج",
        dockTop = Color(0xFF451A03),
        dockMid = Color(0xFF2E1002),
        dockBottom = Color(0xFF1C0901),
        lensTop = Color(0xFFFBBF24),
        lensMid = Color(0xFFD97706),
        lensBottom = Color(0xFF92400E),
        primaryAccent = Color(0xFFFBBF24),
        secondaryAccent = Color(0xFFFEF08A),
        unselectedIconColor = Color(0xFFFDE68A),
        unselectedTextColor = Color(0xFFFFFBEB),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "OceanCobalt",
        name = "Cobalt Wave",
        nameUrdu = "کوبالٹ ویو",
        dockTop = Color(0xFF172554),
        dockMid = Color(0xFF101A3B),
        dockBottom = Color(0xFF0A1026),
        lensTop = Color(0xFF60A5FA),
        lensMid = Color(0xFF2563EB),
        lensBottom = Color(0xFF1D4ED8),
        primaryAccent = Color(0xFF60A5FA),
        secondaryAccent = Color(0xFF38BDF8),
        unselectedIconColor = Color(0xFFBFDBFE),
        unselectedTextColor = Color(0xFFEFF6FF),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "LavenderMist",
        name = "Orchid Mist",
        nameUrdu = "آرکڈ مسٹ",
        dockTop = Color(0xFFFAF5FF),
        dockMid = Color(0xFFF3E8FF),
        dockBottom = Color(0xFFE9D5FF),
        lensTop = Color(0xFFA855F7),
        lensMid = Color(0xFF9333EA),
        lensBottom = Color(0xFF6B21A8),
        primaryAccent = Color(0xFF9333EA),
        secondaryAccent = Color(0xFFEC4899),
        unselectedIconColor = Color(0xFF7E22CE),
        unselectedTextColor = Color(0xFF4C1D95),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "ForestPine",
        name = "Cedar Forest",
        nameUrdu = "سیڈر فاریسٹ",
        dockTop = Color(0xFF14532D),
        dockMid = Color(0xFF0D381E),
        dockBottom = Color(0xFF072111),
        lensTop = Color(0xFF4ADE80),
        lensMid = Color(0xFF16A34A),
        lensBottom = Color(0xFF15803D),
        primaryAccent = Color(0xFF4ADE80),
        secondaryAccent = Color(0xFFFACC15),
        unselectedIconColor = Color(0xFFBBF7D0),
        unselectedTextColor = Color(0xFFF0FDF4),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "CopperBronze",
        name = "Ottoman Bronze",
        nameUrdu = "عثمانی برونز",
        dockTop = Color(0xFF431407),
        dockMid = Color(0xFF2E0D04),
        dockBottom = Color(0xFF1A0702),
        lensTop = Color(0xFFFB923C),
        lensMid = Color(0xFFEA580C),
        lensBottom = Color(0xFF9A3412),
        primaryAccent = Color(0xFFFB923C),
        secondaryAccent = Color(0xFFFDE047),
        unselectedIconColor = Color(0xFFFED7AA),
        unselectedTextColor = Color(0xFFFFF7ED),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "ArcticFrost",
        name = "Glacier Ice",
        nameUrdu = "گلیشیئر آئس",
        dockTop = Color(0xFFF0F9FF),
        dockMid = Color(0xFFE0F2FE),
        dockBottom = Color(0xFFBAE6FD),
        lensTop = Color(0xFF0284C7),
        lensMid = Color(0xFF0369A1),
        lensBottom = Color(0xFF075985),
        primaryAccent = Color(0xFF0284C7),
        secondaryAccent = Color(0xFF0EA5E9),
        unselectedIconColor = Color(0xFF0369A1),
        unselectedTextColor = Color(0xFF0C4A6E),
        isDarkGlass = false
    ),
    LiquidGlassPalette(
        id = "MagentaOrchid",
        name = "Neon Fuchsia",
        nameUrdu = "نیون فوشیا",
        dockTop = Color(0xFF4A044E),
        dockMid = Color(0xFF330236),
        dockBottom = Color(0xFF1F0121),
        lensTop = Color(0xFFE879F9),
        lensMid = Color(0xFFC026D3),
        lensBottom = Color(0xFF86198F),
        primaryAccent = Color(0xFFE879F9),
        secondaryAccent = Color(0xFFF472B6),
        unselectedIconColor = Color(0xFFF5D0FE),
        unselectedTextColor = Color(0xFFFAE8FF),
        isDarkGlass = true
    ),
    LiquidGlassPalette(
        id = "MidnightTeal",
        name = "Abyssal Teal",
        nameUrdu = "ابیس ٹیل",
        dockTop = Color(0xFF042F2E),
        dockMid = Color(0xFF02201F),
        dockBottom = Color(0xFF011313),
        lensTop = Color(0xFF2DD4BF),
        lensMid = Color(0xFF0D9488),
        lensBottom = Color(0xFF115E59),
        primaryAccent = Color(0xFF2DD4BF),
        secondaryAccent = Color(0xFFFBBF24),
        unselectedIconColor = Color(0xFF99F6E4),
        unselectedTextColor = Color(0xFFF0FDFA),
        isDarkGlass = true
    )
)

private val NAV_STYLE_OPTIONS = listOf(
    NavStyleOption("LiquidGlass", "Royal Mihrab", "شاہی محراب", Icons.Filled.WaterDrop),
    NavStyleOption("Curved", "Floating Wave", "لیکوئڈ ویو", Icons.Filled.LensBlur),
    NavStyleOption("Pill", "Morphing Capsule", "کیپسول ڈراپ", Icons.Filled.LinearScale),
    NavStyleOption("Spotlight", "Prism Beam", "پرزم بیم", Icons.Filled.WbIridescent)
)

// English interface (feature #31): no Urdu line under the icons, the English label is shown larger
@Composable
private fun getUrduLabelForScreen(screen: Screen): String = if (com.example.ui.i18n.isEnglishUi()) "" else when (screen) {
    Screen.Home -> "ہوم"
    Screen.Paras -> "٣٠ پارے"
    Screen.Library -> "لائبریری"
    Screen.Stats -> "شماریات"
    else -> ""
}

private data class SmartCenterContext(
    val isHubDestination: Boolean,
    val urduTitle: String,
    val englishTitle: String,
    val icon: ImageVector
)

private fun resolveSmartCenterContext(currentRoute: String?): SmartCenterContext = when (currentRoute) {
    Screen.Qibla.route -> SmartCenterContext(
        isHubDestination = true,
        urduTitle = "قبلہ",
        englishTitle = "Qibla",
        icon = Icons.Filled.Explore
    )
    Screen.Tasbeeh.route -> SmartCenterContext(
        isHubDestination = true,
        urduTitle = "تسبیح",
        englishTitle = "Tasbeeh",
        icon = Icons.Filled.TouchApp
    )
    Screen.Duas.route -> SmartCenterContext(
        isHubDestination = true,
        urduTitle = "دعائیں",
        englishTitle = "Duas",
        icon = Icons.Filled.VolunteerActivism
    )
    Screen.Agent.route -> SmartCenterContext(
        isHubDestination = true,
        urduTitle = "AI عالم",
        englishTitle = "AI",
        icon = Icons.Filled.AutoAwesome
    )
    Screen.SavedItems.route -> SmartCenterContext(
        isHubDestination = true,
        urduTitle = "محفوظ",
        englishTitle = "Saved",
        icon = Icons.Filled.Bookmarks
    )
    Screen.Scholars.route -> SmartCenterContext(
        isHubDestination = true,
        urduTitle = "علماء",
        englishTitle = "Scholars",
        icon = Icons.Filled.School
    )
    else -> SmartCenterContext(
        isHubDestination = false,
        urduTitle = "مرکز",
        englishTitle = "Hub",
        icon = Icons.Filled.AutoAwesome
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AdvancedIslamicNavigationBar(
    navItems: List<BottomNavItem>,
    currentRoute: String?,
    playbackState: AudioPlaybackState,
    readingProgress: ReadingProgressEntity?,
    bookmarksCount: Int,
    notesCount: Int,
    allSurahs: List<Surah>,
    navBarStyle: String = "LiquidGlass",
    onSelectNavBarStyle: (String) -> Unit = {},
    navBarPalette: String = "EmeraldCrystal",
    onSelectNavBarPalette: (String) -> Unit = {},
    onNavigate: (Screen) -> Unit,
    onResumeReading: (Int, Int) -> Unit,
    onToggleAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onPreviousAudio: () -> Unit = {},
    onNextAudio: () -> Unit = {},
    onSeekAudio: (Float) -> Unit = {},
    onSelectReciter: (String) -> Unit = {},
    onCycleSpeed: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onPlaySurahAudio: (Int, Int) -> Unit = { _, _ -> },
    onOpenTasbeeh: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenDuas: () -> Unit,
    onOpenScholars: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenAgent: () -> Unit = {},
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember(context) {
        context.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE)
    }

    var isCommandHubExpanded by remember { mutableStateOf(false) }
    var isAudioQariDrawerOpen by remember { mutableStateOf(false) }
    var isMushafStudioOpenFromHub by remember { mutableStateOf(false) }
    var isWbwStudioOpenFromHub by remember { mutableStateOf(false) }
    var isSixKalmasOpenFromHub by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = isCommandHubExpanded) {
        isCommandHubExpanded = false
    }

    val liveAppSettings by com.example.data.preferences.AppSettingsManager.getSharedFlow(context).collectAsState()

    if (isMushafStudioOpenFromHub) {
        val settingsMgr = remember(context) { com.example.data.preferences.AppSettingsManager(context) }
        AdvancedMushafPickerDialog(
            selectedMushafType = liveAppSettings.mushafType,
            arabicFontSize = liveAppSettings.arabicFontSize,
            showTajweed = liveAppSettings.tajweedColors,
            onSelect = { selected ->
                settingsMgr.setMushafType(selected)
            },
            onToggleTajweed = {
                settingsMgr.setTajweedColors(!liveAppSettings.tajweedColors)
            },
            onAdjustFontSize = { delta ->
                settingsMgr.setArabicFontSize((liveAppSettings.arabicFontSize + delta).coerceIn(18, 44))
            },
            onSetFontSize = { exactSize ->
                settingsMgr.setArabicFontSize(exactSize.coerceIn(18, 44))
            },
            onDismiss = { isMushafStudioOpenFromHub = false }
        )
    }

    if (isWbwStudioOpenFromHub) {
        WordByWordAudioStudioDialog(
            initialSurahNumber = readingProgress?.lastSurahNumber ?: 1,
            initialAyahNumber = readingProgress?.lastAyahNumber ?: 1,
            onDismiss = { isWbwStudioOpenFromHub = false }
        )
    }

    if (isSixKalmasOpenFromHub) {
        SixKalmasStudioDialog(
            onDismiss = { isSixKalmasOpenFromHub = false }
        )
    }

    fun normalizePaletteId(rawId: String): String = when (rawId) {
        "EmeraldGold" -> "EmeraldCrystal"
        "RoseVelvet" -> "RubyVelvet"
        "SunsetAmber" -> "AmberHoney"
        "ArcticMint" -> "TurquoiseLagoon"
        else -> rawId
    }

    var selectedPaletteId by remember {
        val defaultId = normalizePaletteId(if (navBarPalette == "CrystalAqua") "EmeraldCrystal" else navBarPalette)
        val saved = prefs.getString("nav_bar_palette_v2", defaultId) ?: defaultId
        mutableStateOf(normalizePaletteId(saved))
    }
    LaunchedEffect(navBarPalette) {
        val normalizedIncoming = normalizePaletteId(navBarPalette)
        if (normalizedIncoming.isNotBlank() && normalizedIncoming != selectedPaletteId) {
            selectedPaletteId = normalizedIncoming
            prefs.edit().putString("nav_bar_palette_v2", normalizedIncoming).apply()
        }
    }

    fun updateSelectedPalette(newPaletteId: String) {
        val normalized = normalizePaletteId(newPaletteId)
        selectedPaletteId = normalized
        onSelectNavBarPalette(normalized)
        prefs.edit().putString("nav_bar_palette_v2", normalized).apply()
    }

    val activePalette = remember(selectedPaletteId) {
        LIQUID_GLASS_PALETTES.find { it.id == selectedPaletteId } ?: LIQUID_GLASS_PALETTES.first()
    }

    val isAudioActive = playbackState.isPlaying || playbackState.isBuffering || playbackState.isPaused
    val centerContext = remember(currentRoute) { resolveSmartCenterContext(currentRoute) }
    val activeNavIndex = remember(currentRoute, navItems) {
        val normalizedRoute = if (currentRoute == Screen.MushafPage.route || currentRoute?.startsWith("mushaf_page") == true) {
            Screen.Paras.route
        } else {
            currentRoute
        }
        navItems.indexOfFirst { it.screen.route == normalizedRoute }.coerceAtLeast(0)
    }

    val pulseGlow by animateFloatAsState(
        targetValue = if (isCommandHubExpanded || isAudioActive) 1.0f else 0.92f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "nav_pulse_glow"
    )
    val liquidWavePhase by animateFloatAsState(
        targetValue = activeNavIndex * 0.85f + (if (isCommandHubExpanded) 1.5f else 0f),
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 340f),
        label = "nav_wave_phase"
    )
    val starRotation by animateFloatAsState(
        targetValue = activeNavIndex * 22.5f + (if (isCommandHubExpanded) 45f else 0f),
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 320f),
        label = "nav_star_rotation"
    )

    val equalizerWave = if (isAudioActive) 0.92f else 0.35f
    val currentPlayingSurah = remember(playbackState.currentSurah, allSurahs) {
        allSurahs.find { it.number == playbackState.currentSurah }
    }
    val lastReadSurahObj = remember(readingProgress?.lastSurahNumber, allSurahs) {
        val sNum = readingProgress?.lastSurahNumber ?: 1
        allSurahs.find { it.number == sNum }
    }

    val quickCommands = remember(readingProgress, bookmarksCount, notesCount, currentRoute) {
        listOf(
            QuickCommandItem(
                title = "Resume Tilawat",
                titleUrdu = "تلاوت جاری رکھیں",
                subtitle = if (readingProgress != null) "${readingProgress.lastSurahName} • ${readingProgress.lastSurahNumber}:${readingProgress.lastAyahNumber}" else "Al-Fatihah • 1:1",
                icon = Icons.Filled.AutoStories,
                accentColor = Color(0xFF059669),
                isActiveRoute = false,
                onClick = {
                    isCommandHubExpanded = false
                    val s = readingProgress?.lastSurahNumber ?: 1
                    val a = readingProgress?.lastAyahNumber ?: 1
                    onResumeReading(s, a)
                }
            ),
            QuickCommandItem(
                title = "30 Paras Mushaf",
                titleUrdu = "قرآنِ پاک کے ٣٠ پارے",
                subtitle = "604 Mushaf Pages",
                icon = Icons.Filled.MenuBook,
                accentColor = Color(0xFFD97706),
                isActiveRoute = currentRoute == Screen.Paras.route,
                onClick = {
                    isCommandHubExpanded = false
                    onNavigate(Screen.Paras)
                }
            ),
            QuickCommandItem(
                title = "Qibla & Salat",
                titleUrdu = "قبلہ اور نماز",
                subtitle = "Live GPS & Salat",
                icon = Icons.Filled.Explore,
                accentColor = Color(0xFF0284C7),
                isActiveRoute = currentRoute == Screen.Qibla.route,
                onClick = {
                    isCommandHubExpanded = false
                    onOpenQibla()
                }
            ),
            QuickCommandItem(
                title = "Digital Tasbeeh",
                titleUrdu = "ڈیجیٹل تسبیح",
                subtitle = "33-Bead Ring & Dhikr",
                icon = Icons.Filled.TouchApp,
                accentColor = Color(0xFF0D9488),
                isActiveRoute = currentRoute == Screen.Tasbeeh.route,
                onClick = {
                    isCommandHubExpanded = false
                    onOpenTasbeeh()
                }
            ),
            QuickCommandItem(
                title = "40 Rabbana Duas",
                titleUrdu = "قرآنی و مسنون دعائیں",
                subtitle = "Duas with Audio",
                icon = Icons.Filled.VolunteerActivism,
                accentColor = Color(0xFFDB2777),
                isActiveRoute = currentRoute == Screen.Duas.route,
                onClick = {
                    isCommandHubExpanded = false
                    onOpenDuas()
                }
            ),
            QuickCommandItem(
                title = "Islamic AI Scholar",
                titleUrdu = "اسلامی AI عالم",
                subtitle = "Quran & Fiqh AI",
                icon = Icons.Filled.AutoAwesome,
                accentColor = Color(0xFF7C3AED),
                isActiveRoute = currentRoute == Screen.Agent.route,
                onClick = {
                    isCommandHubExpanded = false
                    onOpenAgent()
                }
            ),
            QuickCommandItem(
                title = "Saved & Notes",
                titleUrdu = "محفوظ آیات و نوٹس",
                subtitle = "$bookmarksCount Saved • $notesCount Notes",
                icon = Icons.Filled.Bookmarks,
                accentColor = Color(0xFFEA580C),
                isActiveRoute = currentRoute == Screen.SavedItems.route,
                onClick = {
                    isCommandHubExpanded = false
                    onOpenSaved()
                }
            ),
            QuickCommandItem(
                title = "Scholars & Tafsir",
                titleUrdu = "علماء و مفسرین",
                subtitle = "7 Authentic Tafsirs",
                icon = Icons.Filled.School,
                accentColor = Color(0xFF2563EB),
                isActiveRoute = currentRoute == Screen.Scholars.route,
                onClick = {
                    isCommandHubExpanded = false
                    onOpenScholars()
                }
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // =========================================================================
        // 1. EXPANDABLE SMART ROYAL COMMAND HUB & LIQUID GLASS THEME STUDIO
        // =========================================================================
        AnimatedVisibility(
            visible = isCommandHubExpanded,
            enter = fadeIn(tween(110)) + expandVertically(animationSpec = tween(130), expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(90)) + shrinkVertically(animationSpec = tween(110), shrinkTowards = Alignment.Bottom)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = RoundedCornerShape(22.dp),
                        spotColor = activePalette.primaryAccent.copy(alpha = 0.45f),
                        ambientColor = activePalette.secondaryAccent.copy(alpha = 0.35f)
                    ),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFE082).copy(alpha = 0.96f),
                            activePalette.primaryAccent.copy(alpha = 0.9f),
                            activePalette.secondaryAccent.copy(alpha = 0.9f),
                            Color(0xFFFFE082).copy(alpha = 0.96f)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    activePalette.dockTop.copy(alpha = 0.99f),
                                    activePalette.dockMid.copy(alpha = 0.98f),
                                    activePalette.dockBottom.copy(alpha = 0.99f)
                                )
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Header of Smart Royal Command & Theme Studio (Zero Truncation)
                    val lastSNameAr = lastReadSurahObj?.nameArabic ?: "الفاتحة"
                    val lastSNameEn = lastReadSurahObj?.nameEnglish ?: readingProgress?.lastSurahName ?: "Al-Fatihah"
                    val lastSNum = readingProgress?.lastSurahNumber ?: 1
                    val lastANum = readingProgress?.lastAyahNumber ?: 1

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(activePalette.lensTop, activePalette.lensBottom)
                                        )
                                    )
                                    .border(1.2.dp, Color(0xFFFFE082), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Royal Command Hub",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(7.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        isCommandHubExpanded = false
                                        onResumeReading(lastSNum, lastANum)
                                    },
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "شاہی کمانڈ مرکز",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFFFFE082),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "• Royal Hub",
                                        color = activePalette.unselectedTextColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "سورة $lastSNameAr",
                                        style = TextStyle(
                                            fontFamily = AmiriQuranFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFFFFE082),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "• $lastSNameEn ($lastSNum:$lastANum)",
                                        color = activePalette.unselectedTextColor.copy(alpha = 0.92f),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 1-Tap 17 Mushaf Fonts Studio Button
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isMushafStudioOpenFromHub = true
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = activePalette.lensMid.copy(alpha = 0.35f),
                                border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.85f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FontDownload,
                                        contentDescription = "17 Mushaf Scripts",
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "١٧ خطوط",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFFFFE082),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    isCommandHubExpanded = false
                                    onOpenDrawer()
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (activePalette.isDarkGlass) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f),
                                border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.7f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MenuOpen,
                                        contentDescription = "Open Full Menu",
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "مکمل مینو",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = activePalette.unselectedTextColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                onClick = { isCommandHubExpanded = false },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.5f)),
                                modifier = Modifier.size(25.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close Quick Hub",
                                        tint = activePalette.unselectedTextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // INSTANT STUDIOS STRIP (17 Mushaf Fonts • WBW Mufti Audio • 6 Kalmas)
                    // -----------------------------------------------------------------
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isMushafStudioOpenFromHub = true
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = activePalette.lensMid.copy(alpha = 0.28f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.8f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "مصحف و خطوط اسٹوڈیو",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFFFE082),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isWbwStudioOpenFromHub = true
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = activePalette.lensMid.copy(alpha = 0.28f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.8f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "لفظ بہ لفظ و مائیک",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFFFE082),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isSixKalmasOpenFromHub = true
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = activePalette.lensMid.copy(alpha = 0.28f),
                            border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.8f)),
                            modifier = Modifier.weight(0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "چھے کلمے",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFFFE082),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // A. ZERO-LAG 24 ROYAL THEMES & 4 DOCK STYLES STUDIO
                    // -----------------------------------------------------------------
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (activePalette.isDarkGlass) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = if (activePalette.isDarkGlass) 0.22f else 0.88f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = null,
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "نیویگیشن کلر و اسٹائل",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = activePalette.unselectedTextColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "• 24 THEMES",
                                        color = activePalette.secondaryAccent,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = activePalette.lensMid.copy(alpha = 0.28f),
                                    border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.75f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(activePalette.primaryAccent)
                                        )
                                        Text(
                                            text = activePalette.nameUrdu,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFE082),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Zero-shadow hardware-accelerated 24 theme jewel cubes
                            val cubeShape = remember { RoundedCornerShape(9.dp) }
                            val innerCubeShape = remember { RoundedCornerShape(6.dp) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LIQUID_GLASS_PALETTES.chunked(2).forEach { cubePair ->
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        cubePair.forEach { palette ->
                                            val isSelectedPalette = palette.id == selectedPaletteId
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(cubeShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            colors = listOf(
                                                                palette.lensTop,
                                                                palette.lensMid,
                                                                palette.lensBottom,
                                                                palette.dockMid
                                                            ),
                                                            start = Offset(0f, 0f),
                                                            end = Offset(90f, 90f)
                                                        )
                                                    )
                                                    .border(
                                                        width = if (isSelectedPalette) 1.8.dp else 0.85.dp,
                                                        color = if (isSelectedPalette) Color(0xFFFFE082) else Color.White.copy(alpha = 0.55f),
                                                        shape = cubeShape
                                                    )
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        updateSelectedPalette(palette.id)
                                                    }
                                                    .testTag("nav_palette_${palette.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(3.dp)
                                                        .clip(innerCubeShape)
                                                        .background(
                                                            Brush.radialGradient(
                                                                colors = listOf(
                                                                    palette.lensTop.copy(alpha = 0.55f),
                                                                    palette.lensBottom.copy(alpha = 0.88f)
                                                                )
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelectedPalette) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = palette.name,
                                                            tint = Color(0xFFFFF59D),
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(palette.secondaryAccent.copy(alpha = 0.9f))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Compact 1-Line Navigation Dock Style Segmented Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NAV_STYLE_OPTIONS.forEach { styleOpt ->
                                    val isSelectedStyle = styleOpt.id == navBarStyle
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectNavBarStyle(styleOpt.id)
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isSelectedStyle) activePalette.lensMid else activePalette.dockMid,
                                        border = BorderStroke(
                                            width = if (isSelectedStyle) 1.3.dp else 0.7.dp,
                                            color = if (isSelectedStyle) Color(0xFFFFE082) else activePalette.primaryAccent.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("nav_style_${styleOpt.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.5.dp)
                                        ) {
                                            Icon(
                                                imageVector = styleOpt.icon,
                                                contentDescription = styleOpt.title,
                                                tint = if (isSelectedStyle) Color(0xFFFFE082) else activePalette.primaryAccent,
                                                modifier = Modifier.size(11.5.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = styleOpt.titleUrdu,
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isSelectedStyle || activePalette.isDarkGlass) Color.White else activePalette.unselectedTextColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // B. UPGRADED TILAWAT & QARI TRANSPORT STUDIO BAR (Zero Truncation)
                    // -----------------------------------------------------------------
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (activePalette.isDarkGlass) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = if (activePalette.isDarkGlass) 0.22f else 0.88f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(13.5.dp)
                                    )
                                    Text(
                                        text = "تلاوت اسٹوڈیو",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = activePalette.unselectedTextColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = if (isAudioActive) "• ${playbackState.currentSurah}:${playbackState.currentAyah}" else "• Audio",
                                        color = Color(0xFFFFE082),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCycleSpeed()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = activePalette.primaryAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(0.7.dp, activePalette.primaryAccent.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "${playbackState.playbackSpeed}x",
                                            modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 2.dp),
                                            color = activePalette.primaryAccent,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    val repText = when (playbackState.repeatMode) {
                                        -1 -> "∞"
                                        else -> "${playbackState.repeatMode}x"
                                    }
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCycleRepeat()
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = activePalette.primaryAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(0.7.dp, activePalette.primaryAccent.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = repText,
                                            modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 2.dp),
                                            color = activePalette.primaryAccent,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    // Previous Ayah
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPreviousAudio()
                                        },
                                        shape = CircleShape,
                                        color = activePalette.unselectedTextColor.copy(alpha = 0.12f),
                                        border = BorderStroke(0.6.dp, activePalette.primaryAccent.copy(alpha = 0.4f)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.SkipPrevious,
                                                contentDescription = "Previous Ayah",
                                                tint = activePalette.unselectedTextColor,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }

                                    // Play / Pause
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (isAudioActive) {
                                                onToggleAudio()
                                            } else {
                                                val s = readingProgress?.lastSurahNumber ?: 1
                                                val a = readingProgress?.lastAyahNumber ?: 1
                                                onPlaySurahAudio(s, a)
                                            }
                                        },
                                        shape = RoundedCornerShape(7.dp),
                                        color = activePalette.lensMid,
                                        border = BorderStroke(0.9.dp, Color(0xFFFFE082))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = "Play Audio",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.5.dp))
                                            Text(
                                                text = if (playbackState.isPlaying) "Pause" else "Play",
                                                color = Color.White,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    // Next Ayah
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNextAudio()
                                        },
                                        shape = CircleShape,
                                        color = activePalette.unselectedTextColor.copy(alpha = 0.12f),
                                        border = BorderStroke(0.6.dp, activePalette.primaryAccent.copy(alpha = 0.4f)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.SkipNext,
                                                contentDescription = "Next Ayah",
                                                tint = activePalette.unselectedTextColor,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.example.audio.AVAILABLE_RECITERS.forEach { reciter ->
                                    val isReciterSelected = playbackState.reciterId == reciter.id
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectReciter(reciter.id)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isReciterSelected) activePalette.lensMid else activePalette.dockMid,
                                        border = BorderStroke(
                                            width = if (isReciterSelected) 1.3.dp else 0.7.dp,
                                            color = if (isReciterSelected) Color(0xFFFFE082) else activePalette.primaryAccent.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RecordVoiceOver,
                                                contentDescription = null,
                                                tint = if (isReciterSelected) Color(0xFFFFE082) else activePalette.primaryAccent,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = reciter.nameUrdu,
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isReciterSelected) Color.White else activePalette.unselectedTextColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // C. Sleek 2x4 Grid of 8 Smart Islamic Actions in Frosted Liquid Glass Cards
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val rows = quickCommands.chunked(2)
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.5.dp)
                            ) {
                                rowItems.forEach { cmd ->
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            cmd.onClick()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_cmd_${cmd.title.lowercase().replace(" ", "_")}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (cmd.isActiveRoute) {
                                            activePalette.lensMid.copy(alpha = 0.42f)
                                        } else if (activePalette.isDarkGlass) {
                                            Color.White.copy(alpha = 0.10f)
                                        } else {
                                            Color.White.copy(alpha = 0.78f)
                                        },
                                        border = BorderStroke(
                                            width = if (cmd.isActiveRoute) 1.3.dp else 0.9.dp,
                                            color = if (cmd.isActiveRoute) Color(0xFFFFE082) else Color.White.copy(alpha = if (activePalette.isDarkGlass) 0.22f else 0.9f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 7.5.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(25.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(cmd.accentColor.copy(alpha = 0.22f))
                                                    .border(0.8.dp, cmd.accentColor.copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = cmd.icon,
                                                    contentDescription = cmd.title,
                                                    tint = if (activePalette.isDarkGlass) Color(0xFFFFE082) else cmd.accentColor,
                                                    modifier = Modifier.size(13.5.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cmd.titleUrdu,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = activePalette.unselectedTextColor,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Text(
                                                    text = cmd.subtitle,
                                                    color = activePalette.unselectedIconColor.copy(alpha = 0.88f),
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.SemiBold,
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
        }

        // =========================================================================
        // 2. LIVE AUDIO LIQUID GLASS MINI-CONTROLLER (SHOWN WHEN AUDIO IS ACTIVE)
        // =========================================================================
        AnimatedVisibility(
            visible = isAudioActive && !isCommandHubExpanded,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            val resolvedMiniSurahEn = playbackState.currentSurahNameEn.ifBlank {
                currentPlayingSurah?.nameEnglish ?: "Surah ${playbackState.currentSurah.coerceAtLeast(1)}"
            }
            val resolvedMiniSurahAr = playbackState.currentSurahNameAr.ifBlank {
                currentPlayingSurah?.nameArabic ?: ""
            }
            val safeMiniSurah = playbackState.currentSurah.coerceAtLeast(1)
            val safeMiniAyah = playbackState.currentAyah.coerceAtLeast(1)
            val safeMiniTotal = playbackState.totalAyahsInSurah.coerceAtLeast(1)
            val ayahProgressPercent = ((safeMiniAyah.toFloat() / safeMiniTotal.toFloat()) * 100f).toInt().coerceIn(1, 100)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 3.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(18.dp),
                        spotColor = activePalette.primaryAccent.copy(alpha = 0.45f)
                    ),
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFE082),
                            activePalette.primaryAccent,
                            activePalette.secondaryAccent,
                            Color(0xFFFFE082)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    activePalette.dockTop.copy(alpha = 0.98f),
                                    activePalette.dockMid.copy(alpha = 0.97f),
                                    activePalette.dockTop.copy(alpha = 0.98f)
                                )
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onResumeReading(safeMiniSurah, safeMiniAyah)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(activePalette.primaryAccent.copy(alpha = 0.18f))
                                    .border(1.dp, Color(0xFFFFE082).copy(alpha = 0.8f), CircleShape),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(0.55f, 0.85f, 1.0f, 0.75f).forEach { factor ->
                                    val barHeight = (4 + (9 * equalizerWave * factor)).dp
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 0.7.dp)
                                            .width(2.dp)
                                            .height(barHeight)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFE082))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(7.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (resolvedMiniSurahAr.isNotBlank()) {
                                        Text(
                                            text = resolvedMiniSurahAr,
                                            style = TextStyle(
                                                fontFamily = AmiriQuranFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFE082),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = resolvedMiniSurahEn,
                                        color = activePalette.unselectedTextColor,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = Color(0xFFFFE082).copy(alpha = 0.20f),
                                        border = BorderStroke(0.6.dp, Color(0xFFFFE082).copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = if (playbackState.isBuffering) "Loading" else "آیت $safeMiniAyah/$safeMiniTotal • $ayahProgressPercent%",
                                            modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFE082),
                                            maxLines = 1
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = playbackState.reciterNameUrdu.ifBlank { playbackState.reciterName },
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.sp,
                                            lineHeight = 13.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = activePalette.secondaryAccent,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        onClick = onCycleSpeed,
                                        shape = RoundedCornerShape(4.dp),
                                        color = activePalette.primaryAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${playbackState.playbackSpeed}x",
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                            color = activePalette.primaryAccent,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                        ) {
                            Surface(
                                onClick = { isAudioQariDrawerOpen = !isAudioQariDrawerOpen },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isAudioQariDrawerOpen) activePalette.primaryAccent else activePalette.primaryAccent.copy(alpha = 0.14f),
                                border = BorderStroke(0.7.dp, activePalette.primaryAccent.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "قاری",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (isAudioQariDrawerOpen) Color.White else activePalette.primaryAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            Surface(
                                onClick = onPreviousAudio,
                                shape = CircleShape,
                                color = activePalette.unselectedTextColor.copy(alpha = 0.12f),
                                border = BorderStroke(0.6.dp, activePalette.primaryAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.size(25.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = "Previous Ayah",
                                        tint = activePalette.unselectedTextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onToggleAudio,
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.9f)),
                                modifier = Modifier.size(29.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(activePalette.lensTop, activePalette.lensBottom)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "Play/Pause Audio",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onNextAudio,
                                shape = CircleShape,
                                color = activePalette.unselectedTextColor.copy(alpha = 0.12f),
                                border = BorderStroke(0.6.dp, activePalette.primaryAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.size(25.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = "Next Ayah",
                                        tint = activePalette.unselectedTextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onStopAudio,
                                shape = CircleShape,
                                color = activePalette.unselectedTextColor.copy(alpha = 0.12f),
                                border = BorderStroke(0.6.dp, activePalette.unselectedTextColor.copy(alpha = 0.25f)),
                                modifier = Modifier.size(23.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Stop Audio",
                                        tint = activePalette.unselectedTextColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { playbackState.progressFraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color(0xFFFFE082),
                        trackColor = activePalette.unselectedTextColor.copy(alpha = 0.15f)
                    )

                    AnimatedVisibility(visible = isAudioQariDrawerOpen) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                com.example.audio.AVAILABLE_RECITERS.forEach { reciter ->
                                    val isSelected = playbackState.reciterId == reciter.id
                                    Surface(
                                        onClick = { onSelectReciter(reciter.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) activePalette.lensMid else activePalette.dockMid,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.2.dp else 0.7.dp,
                                            color = if (isSelected) Color(0xFFFFE082) else activePalette.primaryAccent.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Text(
                                            text = reciter.nameUrdu,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (isSelected) Color(0xFFFFE082) else activePalette.unselectedTextColor,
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

        // =========================================================================
        // 3. MAIN SCULPTED ROYAL MIHRAB NAVIGATION BAR WITH FLOATING CENTER JEWEL
        // =========================================================================
        when (navBarStyle) {
            "Curved" -> CurvedFloatingOrbNavigationBar(
                navItems = navItems,
                currentRoute = currentRoute,
                palette = activePalette,
                pulseGlow = pulseGlow,
                liquidWavePhase = liquidWavePhase,
                starRotation = starRotation,
                isCommandHubExpanded = isCommandHubExpanded,
                isAudioActive = isAudioActive,
                centerContext = centerContext,
                onTabClick = { screen ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isCommandHubExpanded = false
                    onNavigate(screen)
                },
                onToggleHub = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isCommandHubExpanded = !isCommandHubExpanded
                }
            )

            "Pill" -> ExpandingPillNavigationBar(
                navItems = navItems,
                currentRoute = currentRoute,
                palette = activePalette,
                isCommandHubExpanded = isCommandHubExpanded,
                isAudioActive = isAudioActive,
                centerContext = centerContext,
                onTabClick = { screen ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isCommandHubExpanded = false
                    onNavigate(screen)
                },
                onToggleHub = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isCommandHubExpanded = !isCommandHubExpanded
                }
            )

            "Spotlight" -> SpotlightBeamNavigationBar(
                navItems = navItems,
                currentRoute = currentRoute,
                palette = activePalette,
                pulseGlow = pulseGlow,
                isCommandHubExpanded = isCommandHubExpanded,
                isAudioActive = isAudioActive,
                centerContext = centerContext,
                onTabClick = { screen ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isCommandHubExpanded = false
                    onNavigate(screen)
                },
                onToggleHub = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isCommandHubExpanded = !isCommandHubExpanded
                }
            )

            else -> RoyalMihrabLiquidNavigationBar(
                navItems = navItems,
                currentRoute = currentRoute,
                palette = activePalette,
                pulseGlow = pulseGlow,
                liquidWavePhase = liquidWavePhase,
                starRotation = starRotation,
                isCommandHubExpanded = isCommandHubExpanded,
                isAudioActive = isAudioActive,
                centerContext = centerContext,
                savedItemsCount = bookmarksCount + notesCount,
                onTabClick = { screen ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isCommandHubExpanded = false
                    onNavigate(screen)
                },
                onToggleHub = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isCommandHubExpanded = !isCommandHubExpanded
                }
            )
        }
    }
}

// =============================================================================================
// STYLE 0 (DEFAULT): SCULPTED ROYAL MIHRAB & FLOATING RUB-EL-HIZB MEDALLION NAVIGATION BAR
// =============================================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoyalMihrabLiquidNavigationBar(
    navItems: List<BottomNavItem>,
    currentRoute: String?,
    palette: LiquidGlassPalette,
    pulseGlow: Float,
    liquidWavePhase: Float,
    starRotation: Float,
    isCommandHubExpanded: Boolean,
    isAudioActive: Boolean,
    centerContext: SmartCenterContext,
    savedItemsCount: Int = 0,
    onTabClick: (Screen) -> Unit,
    onToggleHub: () -> Unit
) {
    val selectedIndex = remember(currentRoute, navItems) {
        navItems.indexOfFirst { it.screen.route == currentRoute }
    }

    val targetVisualSlot = remember(selectedIndex, centerContext.isHubDestination, isCommandHubExpanded) {
        when {
            isCommandHubExpanded || centerContext.isHubDestination -> 2f
            selectedIndex in 0..1 -> selectedIndex.toFloat()
            selectedIndex >= 2 -> (selectedIndex + 1).toFloat()
            else -> 0f
        }
    }

    val animatedVisualSlot by animateFloatAsState(
        targetValue = targetVisualSlot,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = 360f
        ),
        label = "royal_mihrab_5slot_index"
    )

    val totalSlots = 5
    val leftTabs = navItems.take(2)
    val rightTabs = navItems.drop(2)
    val wavePath = remember { Path() }
    val starPath = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Main Sculpted Dock Surface (64.dp height)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = palette.primaryAccent.copy(alpha = 0.55f),
                    ambientColor = palette.secondaryAccent.copy(alpha = 0.38f)
                ),
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFE082).copy(alpha = 0.96f),
                        palette.primaryAccent.copy(alpha = 0.88f),
                        Color(0xFFFFF8E1).copy(alpha = 0.98f),
                        palette.primaryAccent.copy(alpha = 0.88f),
                        Color(0xFFFFE082).copy(alpha = 0.96f)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.dockTop.copy(alpha = 0.98f),
                                palette.dockMid.copy(alpha = 0.97f),
                                palette.dockBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val horizontalPad = 6.dp.toPx()
                    val availableWidth = w - horizontalPad * 2f
                    val slotWidth = availableWidth / totalSlots
                    val activeCenterX = horizontalPad + (animatedVisualSlot + 0.5f) * slotWidth

                    // 1. Subtle Silk Shimmer Wave along the upper half
                    wavePath.reset()
                    wavePath.moveTo(0f, 0f)
                    val steps = 24
                    for (i in 0..steps) {
                        val x = (w * i) / steps
                        val normalizedX = i.toFloat() / steps
                        val waveY = h * 0.36f +
                            sin(liquidWavePhase + normalizedX * PI.toFloat() * 2f) * 2.5.dp.toPx()
                        wavePath.lineTo(x, waveY)
                    }
                    wavePath.lineTo(w, 0f)
                    wavePath.close()

                    drawPath(
                        path = wavePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDarkGlass) 0.11f else 0.45f),
                                palette.primaryAccent.copy(alpha = 0.07f),
                                Color.Transparent
                            )
                        )
                    )

                    // 1b. Subtle Inner Golden Hairline Frame
                    val inset = 3.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFFFFE082).copy(alpha = if (palette.isDarkGlass) 0.16f else 0.30f),
                        topLeft = Offset(inset, inset),
                        size = Size(w - inset * 2f, h - inset * 2f),
                        cornerRadius = CornerRadius(23.dp.toPx(), 23.dp.toPx()),
                        style = Stroke(width = 0.7.dp.toPx())
                    )

                    // 2. Soft Radial Aura Behind the Active Tab Slot
                    if (animatedVisualSlot < 1.6f || animatedVisualSlot > 2.4f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.primaryAccent.copy(alpha = 0.34f * pulseGlow),
                                    palette.secondaryAccent.copy(alpha = 0.15f * pulseGlow),
                                    Color.Transparent
                                ),
                                center = Offset(activeCenterX, h * 0.52f),
                                radius = slotWidth * 0.74f
                            ),
                            radius = slotWidth * 0.74f,
                            center = Offset(activeCenterX, h * 0.52f)
                        )

                        // 3. Sculpted Frosted Jewel Capsule for Selected Tab
                        val pillPaddingH = 3.5.dp.toPx()
                        val pillPaddingV = 4.5.dp.toPx()
                        val pillLeft = horizontalPad + animatedVisualSlot * slotWidth + pillPaddingH
                        val pillWidth = (slotWidth - pillPaddingH * 2f).coerceAtLeast(24f)
                        val pillHeight = h - pillPaddingV * 2f
                        val pillCorner = CornerRadius(18.dp.toPx(), 18.dp.toPx())

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    palette.lensTop.copy(alpha = 0.92f),
                                    palette.lensMid.copy(alpha = 0.88f),
                                    palette.lensBottom.copy(alpha = 0.94f)
                                ),
                                startY = pillPaddingV,
                                endY = pillPaddingV + pillHeight
                            ),
                            topLeft = Offset(pillLeft, pillPaddingV),
                            size = Size(pillWidth, pillHeight),
                            cornerRadius = pillCorner
                        )

                        // Golden Rim around Active Tab Capsule
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFE082).copy(alpha = 0.96f),
                                    Color.White.copy(alpha = 0.85f),
                                    Color(0xFFFFE082).copy(alpha = 0.92f)
                                ),
                                start = Offset(pillLeft, pillPaddingV),
                                end = Offset(pillLeft + pillWidth, pillPaddingV + pillHeight)
                            ),
                            topLeft = Offset(pillLeft, pillPaddingV),
                            size = Size(pillWidth, pillHeight),
                            cornerRadius = pillCorner,
                            style = Stroke(width = 1.15.dp.toPx())
                        )

                        // Top Golden Crown Bar above Active Tab
                        val crownWidth = 24.dp.toPx()
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFFFFE082),
                                    Color.White,
                                    Color(0xFFFFE082)
                                )
                            ),
                            topLeft = Offset(activeCenterX - crownWidth / 2f, 2.dp.toPx()),
                            size = Size(crownWidth, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }

                    // 4. Center Golden Mihrab Cradle Halo for the Floating Medallion
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFE082).copy(alpha = 0.28f * pulseGlow),
                                palette.primaryAccent.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(w / 2f, h * 0.35f),
                            radius = 38.dp.toPx()
                        ),
                        radius = 38.dp.toPx(),
                        center = Offset(w / 2f, h * 0.35f)
                    )
                }

                // 4 Side Tabs Row: [Home] [30 Paras] [Center Spacer] [Library] [Stats]
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftTabs.forEachIndexed { idx, item ->
                        val badgeText = when (item.screen) {
                            Screen.Paras -> "30"
                            else -> null
                        }
                        RoyalMihrabTabSlot(
                            item = item,
                            isSelected = idx == selectedIndex && !isCommandHubExpanded && !centerContext.isHubDestination,
                            palette = palette,
                            badgeText = badgeText,
                            onClick = { onTabClick(item.screen) },
                            onLongClick = onToggleHub,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Center Spacer for Floating Medallion
                    Spacer(modifier = Modifier.weight(1f))

                    rightTabs.forEachIndexed { idx, item ->
                        val actualIndex = idx + 2
                        val badgeText = when (item.screen) {
                            Screen.Library -> if (savedItemsCount > 0) savedItemsCount.coerceAtMost(99).toString() else null
                            else -> null
                        }
                        RoyalMihrabTabSlot(
                            item = item,
                            isSelected = actualIndex == selectedIndex && !isCommandHubExpanded && !centerContext.isHubDestination,
                            palette = palette,
                            badgeText = badgeText,
                            onClick = { onTabClick(item.screen) },
                            onLongClick = onToggleHub,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Raised Floating Center Royal Rub-el-Hizb (۞) Medallion
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            // Rotating 16-Point Golden Rub-el-Hizb Geometric Star
            Canvas(
                modifier = Modifier
                    .size(60.dp)
                    .graphicsLayer {
                        rotationZ = if (isCommandHubExpanded || centerContext.isHubDestination) {
                            starRotation * 2.0f
                        } else {
                            starRotation * 0.5f
                        }
                    }
            ) {
                val r = size.minDimension / 2.06f
                val cx = size.width / 2f
                val cy = size.height / 2f
                starPath.reset()
                for (i in 0 until 16) {
                    val rad = if (i % 2 == 0) r else r * 0.82f
                    val angle = Math.toRadians(i * 22.5)
                    val x = cx + (rad * cos(angle)).toFloat()
                    val y = cy + (rad * sin(angle)).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                drawPath(
                    path = starPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFE082),
                            palette.primaryAccent,
                            Color(0xFFF59E0B)
                        )
                    ),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // Sculpted Outer Bevel Cradle Ring + Inner 3D Royal Jewel Orb
            Surface(
                modifier = Modifier
                    .size(52.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        spotColor = Color(0xFFFFE082),
                        ambientColor = palette.primaryAccent
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = Color.White),
                        onClick = onToggleHub
                    )
                    .testTag("nav_center_hub_orb"),
                shape = CircleShape,
                color = palette.dockBottom,
                border = BorderStroke(
                    width = 1.9.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFF8E1),
                            Color(0xFFFFE082),
                            Color(0xFFD97706)
                        )
                    )
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (isCommandHubExpanded || isAudioActive || centerContext.isHubDestination) {
                                    listOf(
                                        Color(0xFFFBBF24),
                                        Color(0xFFD97706),
                                        Color(0xFF92400E)
                                    )
                                } else {
                                    listOf(
                                        palette.lensTop,
                                        palette.lensMid,
                                        palette.lensBottom
                                    )
                                }
                            )
                        )
                        .border(
                            0.85.dp,
                            Color.White.copy(alpha = 0.70f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isCommandHubExpanded -> Icons.Filled.Close
                                isAudioActive -> Icons.Filled.GraphicEq
                                centerContext.isHubDestination -> centerContext.icon
                                else -> Icons.Filled.AutoAwesome
                            },
                            contentDescription = "Royal Command Studio & Hub",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = when {
                                isCommandHubExpanded -> "بند"
                                centerContext.isHubDestination -> centerContext.urduTitle
                                else -> "مرکز"
                            },
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFFFFF8DC),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RoyalMihrabTabSlot(
    item: BottomNavItem,
    isSelected: Boolean,
    palette: LiquidGlassPalette,
    badgeText: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val urduLabel = getUrduLabelForScreen(item.screen)

    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tab_scale_${item.label}"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(
                    bounded = true,
                    color = if (isSelected) Color.White.copy(alpha = 0.45f) else palette.primaryAccent.copy(alpha = 0.25f)
                ),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("nav_${item.label.lowercase().replace(" ", "_")}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 3.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                    tint = if (isSelected) Color(0xFFFFFBEB) else palette.unselectedIconColor,
                    modifier = Modifier
                        .size(if (isSelected) 20.dp else 18.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .offset(x = 9.dp, y = (-3).dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isSelected) Color(0xFFFFE082) else palette.primaryAccent.copy(alpha = 0.28f)
                            )
                            .border(
                                0.6.dp,
                                Color(0xFFFFE082).copy(alpha = 0.85f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 2.5.dp, vertical = 0.2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSelected) Color(0xFF042014) else Color(0xFFFFE082),
                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.5.dp))

            if (urduLabel.isNotEmpty()) {
                Text(
                    text = urduLabel,
                    style = TextStyle(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = if (isSelected) 11.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = if (isSelected) Color(0xFFFFE082) else palette.unselectedTextColor,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Text(
                text = item.label,
                style = TextStyle(
                    fontSize = if (urduLabel.isEmpty()) 10.5.sp else 8.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isSelected) Color.White else palette.unselectedIconColor.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// =============================================================================================
// STYLE 1: LIQUID WAVE NOTCH & FLOATING CRYSTAL DROPLET ORB NAVIGATION BAR (5-SLOT WITH HUB)
// =============================================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurvedFloatingOrbNavigationBar(
    navItems: List<BottomNavItem>,
    currentRoute: String?,
    palette: LiquidGlassPalette,
    pulseGlow: Float,
    liquidWavePhase: Float,
    starRotation: Float,
    isCommandHubExpanded: Boolean,
    isAudioActive: Boolean = false,
    centerContext: SmartCenterContext = SmartCenterContext(false, "مرکز", "Hub", Icons.Filled.AutoAwesome),
    onTabClick: (Screen) -> Unit,
    onToggleHub: () -> Unit
) {
    val selectedIndex = remember(currentRoute, navItems) {
        navItems.indexOfFirst { it.screen.route == currentRoute }
    }

    val targetSlot = remember(selectedIndex, isCommandHubExpanded, centerContext.isHubDestination) {
        when {
            isCommandHubExpanded || centerContext.isHubDestination -> 2f
            selectedIndex in 0..1 -> selectedIndex.toFloat()
            selectedIndex >= 2 -> (selectedIndex + 1).toFloat()
            else -> 0f
        }
    }

    val animatedIndex by animateFloatAsState(
        targetValue = targetSlot,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "curved_notch_index"
    )

    val totalSlots = 5
    val leftTabs = navItems.take(2)
    val rightTabs = navItems.drop(2)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val slotWidth = w / totalSlots
            val notchCenterX = (animatedIndex + 0.5f) * slotWidth
            val notchRadius = 30.dp.toPx()
            val notchDepth = 14.dp.toPx()
            val cornerRadius = 26.dp.toPx()

            val path = Path().apply {
                moveTo(cornerRadius, 0f)
                val notchStart = (notchCenterX - notchRadius * 1.35f).coerceAtLeast(cornerRadius)
                val notchEnd = (notchCenterX + notchRadius * 1.35f).coerceAtMost(w - cornerRadius)
                lineTo(notchStart, 0f)
                cubicTo(
                    x1 = notchCenterX - notchRadius * 0.75f,
                    y1 = 0f,
                    x2 = notchCenterX - notchRadius * 0.55f,
                    y2 = notchDepth,
                    x3 = notchCenterX,
                    y3 = notchDepth
                )
                cubicTo(
                    x1 = notchCenterX + notchRadius * 0.55f,
                    y1 = notchDepth,
                    x2 = notchCenterX + notchRadius * 0.75f,
                    y2 = 0f,
                    x3 = notchEnd,
                    y3 = 0f
                )
                lineTo(w - cornerRadius, 0f)
                quadraticTo(w, 0f, w, cornerRadius)
                lineTo(w, h - cornerRadius)
                quadraticTo(w, h, w - cornerRadius, h)
                lineTo(cornerRadius, h)
                quadraticTo(0f, h, 0f, h - cornerRadius)
                lineTo(0f, cornerRadius)
                quadraticTo(0f, 0f, cornerRadius, 0f)
                close()
            }

            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.dockTop.copy(alpha = 0.98f),
                        palette.dockMid.copy(alpha = 0.96f),
                        palette.dockBottom.copy(alpha = 0.99f)
                    )
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.primaryAccent.copy(alpha = 0.32f * pulseGlow),
                        palette.secondaryAccent.copy(alpha = 0.16f * pulseGlow),
                        Color.Transparent
                    ),
                    center = Offset(notchCenterX, notchDepth + 4.dp.toPx() + sin(liquidWavePhase) * 2.dp.toPx()),
                    radius = notchRadius * 1.5f
                ),
                radius = notchRadius * 1.5f,
                center = Offset(notchCenterX, notchDepth + 4.dp.toPx())
            )

            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFE082),
                        palette.primaryAccent,
                        palette.secondaryAccent,
                        palette.primaryAccent,
                        Color(0xFFFFE082)
                    )
                ),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            leftTabs.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIndex && !isCommandHubExpanded && !centerContext.isHubDestination
                CurvedOrbSlotItem(
                    icon = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    urduLabel = getUrduLabelForScreen(item.screen),
                    englishLabel = item.label,
                    isSelected = isSelected,
                    palette = palette,
                    starRotation = starRotation,
                    testTag = "nav_${item.label.lowercase().replace(" ", "_")}",
                    onClick = { onTabClick(item.screen) },
                    onLongClick = onToggleHub,
                    modifier = Modifier.weight(1f)
                )
            }

            // Center Hub Slot
            val isHubActive = isCommandHubExpanded || centerContext.isHubDestination
            CurvedOrbSlotItem(
                icon = when {
                    isCommandHubExpanded -> Icons.Filled.Close
                    isAudioActive -> Icons.Filled.GraphicEq
                    centerContext.isHubDestination -> centerContext.icon
                    else -> Icons.Filled.AutoAwesome
                },
                urduLabel = when {
                    com.example.ui.i18n.isEnglishUi() -> ""
                    isCommandHubExpanded -> "بند"
                    centerContext.isHubDestination -> centerContext.urduTitle
                    else -> "مرکز"
                },
                englishLabel = if (isCommandHubExpanded) "Close" else centerContext.englishTitle,
                isSelected = isHubActive,
                palette = palette,
                starRotation = starRotation,
                testTag = "nav_center_hub_orb",
                onClick = onToggleHub,
                onLongClick = onToggleHub,
                modifier = Modifier.weight(1f)
            )

            rightTabs.forEachIndexed { idx, item ->
                val actualIdx = idx + 2
                val isSelected = actualIdx == selectedIndex && !isCommandHubExpanded && !centerContext.isHubDestination
                CurvedOrbSlotItem(
                    icon = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    urduLabel = getUrduLabelForScreen(item.screen),
                    englishLabel = item.label,
                    isSelected = isSelected,
                    palette = palette,
                    starRotation = starRotation,
                    testTag = "nav_${item.label.lowercase().replace(" ", "_")}",
                    onClick = { onTabClick(item.screen) },
                    onLongClick = onToggleHub,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurvedOrbSlotItem(
    icon: ImageVector,
    urduLabel: String,
    englishLabel: String,
    isSelected: Boolean,
    palette: LiquidGlassPalette,
    starRotation: Float,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconLiftDp by animateDpAsState(
        targetValue = if (isSelected) (-12).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_lift_$testTag"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                // lambda: the lift animation only re-runs layout, not composition, on each frame
                modifier = Modifier.offset { androidx.compose.ui.unit.IntOffset(0, iconLiftDp.roundToPx()) }
            ) {
                if (isSelected) {
                    Canvas(
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer { rotationZ = starRotation * 0.45f }
                    ) {
                        val r = size.minDimension / 2.05f
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val starPath = Path()
                        for (i in 0 until 16) {
                            val rad = if (i % 2 == 0) r else r * 0.82f
                            val angle = Math.toRadians(i * 22.5)
                            val x = cx + (rad * cos(angle)).toFloat()
                            val y = cy + (rad * sin(angle)).toFloat()
                            if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                        }
                        starPath.close()
                        drawPath(
                            path = starPath,
                            color = Color(0xFFFFE082).copy(alpha = 0.85f),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                spotColor = palette.primaryAccent
                            ),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.4.dp, Color(0xFFFFE082))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            palette.lensTop,
                                            palette.lensMid,
                                            palette.lensBottom
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = englishLabel,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = englishLabel,
                        tint = palette.unselectedIconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (urduLabel.isNotEmpty()) {
                Text(
                    text = urduLabel,
                    style = TextStyle(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = if (isSelected) 11.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = if (isSelected) Color(0xFFFFE082) else palette.unselectedTextColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = englishLabel,
                style = TextStyle(
                    fontSize = if (urduLabel.isEmpty()) 10.5.sp else 7.8.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isSelected) Color.White else palette.unselectedIconColor.copy(alpha = 0.85f),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// =============================================================================================
// STYLE 2: EXPANDING LIQUID DROPLET CAPSULE NAVIGATION BAR
// =============================================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandingPillNavigationBar(
    navItems: List<BottomNavItem>,
    currentRoute: String?,
    palette: LiquidGlassPalette,
    isCommandHubExpanded: Boolean,
    isAudioActive: Boolean = false,
    centerContext: SmartCenterContext = SmartCenterContext(false, "مرکز", "Hub", Icons.Filled.AutoAwesome),
    onTabClick: (Screen) -> Unit,
    onToggleHub: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    spotColor = palette.primaryAccent.copy(alpha = 0.42f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            border = BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFE082),
                        palette.primaryAccent,
                        palette.secondaryAccent,
                        Color(0xFFFFE082)
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.dockTop.copy(alpha = 0.98f),
                                palette.dockMid.copy(alpha = 0.96f),
                                palette.dockBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = currentRoute == item.screen.route && !isCommandHubExpanded && !centerContext.isHubDestination
                    val urduLabel = getUrduLabelForScreen(item.screen)

                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) palette.lensMid else Color.White.copy(alpha = if (palette.isDarkGlass) 0.10f else 0.65f),
                        animationSpec = tween(220),
                        label = "pill_bg_${item.label}"
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = pillBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.3.dp else 0.8.dp,
                            color = if (isSelected) Color(0xFFFFE082) else Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = Color.White),
                                onClick = { onTabClick(item.screen) },
                                onLongClick = onToggleHub
                            )
                            .testTag("nav_${item.label.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isSelected) 12.dp else 10.dp,
                                vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = if (isSelected) Color(0xFFFFE082) else palette.unselectedIconColor,
                                modifier = Modifier.size(19.dp)
                            )

                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(tween(180)) + expandHorizontally(),
                                exit = fadeOut(tween(140)) + shrinkHorizontally()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    if (urduLabel.isNotEmpty()) {
                                        Text(
                                            text = urduLabel,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFE082),
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = item.label,
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Dedicated Royal Hub Medallion Button
                val isHubActive = isCommandHubExpanded || centerContext.isHubDestination
                Surface(
                    onClick = onToggleHub,
                    shape = RoundedCornerShape(20.dp),
                    color = if (isHubActive) Color(0xFFD97706) else palette.lensMid.copy(alpha = 0.85f),
                    border = BorderStroke(1.3.dp, Color(0xFFFFE082)),
                    modifier = Modifier.testTag("nav_center_hub_orb")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isCommandHubExpanded -> Icons.Filled.Close
                                isAudioActive -> Icons.Filled.GraphicEq
                                centerContext.isHubDestination -> centerContext.icon
                                else -> Icons.Filled.AutoAwesome
                            },
                            contentDescription = "Quick Spiritual Hub & Nav Style",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCommandHubExpanded) "بند" else centerContext.urduTitle,
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFFFFE082),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================================
// STYLE 3: PRISM SPOTLIGHT BEAM LIQUID GLASS NAVIGATION BAR (5-SLOT WITH HUB)
// =============================================================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightBeamNavigationBar(
    navItems: List<BottomNavItem>,
    currentRoute: String?,
    palette: LiquidGlassPalette,
    pulseGlow: Float,
    isCommandHubExpanded: Boolean,
    isAudioActive: Boolean = false,
    centerContext: SmartCenterContext = SmartCenterContext(false, "مرکز", "Hub", Icons.Filled.AutoAwesome),
    onTabClick: (Screen) -> Unit,
    onToggleHub: () -> Unit
) {
    val selectedIndex = remember(currentRoute, navItems) {
        navItems.indexOfFirst { it.screen.route == currentRoute }
    }
    val targetSlot = remember(selectedIndex, isCommandHubExpanded, centerContext.isHubDestination) {
        when {
            isCommandHubExpanded || centerContext.isHubDestination -> 2f
            selectedIndex in 0..1 -> selectedIndex.toFloat()
            selectedIndex >= 2 -> (selectedIndex + 1).toFloat()
            else -> 0f
        }
    }
    val animatedIndex by animateFloatAsState(
        targetValue = targetSlot,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spotlight_idx"
    )
    val totalSlots = 5
    val leftTabs = navItems.take(2)
    val rightTabs = navItems.drop(2)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = palette.primaryAccent.copy(alpha = 0.42f)
                ),
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFFFE082),
                        palette.primaryAccent,
                        palette.secondaryAccent,
                        Color(0xFFFFE082)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.dockTop.copy(alpha = 0.98f),
                                palette.dockMid.copy(alpha = 0.96f),
                                palette.dockBottom.copy(alpha = 0.99f)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val slotWidth = size.width / totalSlots
                    val centerX = (animatedIndex + 0.5f) * slotWidth
                    val topBarHalf = 18.dp.toPx()
                    val bottomSpreadHalf = 32.dp.toPx()

                    val beamPath = Path().apply {
                        moveTo(centerX - topBarHalf, 0f)
                        lineTo(centerX + topBarHalf, 0f)
                        lineTo(centerX + bottomSpreadHalf, size.height)
                        lineTo(centerX - bottomSpreadHalf, size.height)
                        close()
                    }
                    drawPath(
                        path = beamPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFE082).copy(alpha = 0.34f * pulseGlow),
                                palette.primaryAccent.copy(alpha = 0.22f * pulseGlow),
                                Color.Transparent
                            )
                        )
                    )

                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFFE082),
                                Color.White,
                                Color(0xFFFFE082)
                            )
                        ),
                        topLeft = Offset(centerX - topBarHalf, 0f),
                        size = Size(topBarHalf * 2f, 3.8.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leftTabs.forEachIndexed { idx, item ->
                        val isSelected = idx == selectedIndex && !isCommandHubExpanded && !centerContext.isHubDestination
                        SpotlightSlotItem(
                            icon = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            urduLabel = getUrduLabelForScreen(item.screen),
                            englishLabel = item.label,
                            isSelected = isSelected,
                            palette = palette,
                            testTag = "nav_${item.label.lowercase().replace(" ", "_")}",
                            onClick = { onTabClick(item.screen) },
                            onLongClick = onToggleHub,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val isHubActive = isCommandHubExpanded || centerContext.isHubDestination
                    SpotlightSlotItem(
                        icon = when {
                            isCommandHubExpanded -> Icons.Filled.Close
                            isAudioActive -> Icons.Filled.GraphicEq
                            centerContext.isHubDestination -> centerContext.icon
                            else -> Icons.Filled.AutoAwesome
                        },
                        urduLabel = when {
                            isCommandHubExpanded -> "بند"
                            centerContext.isHubDestination -> centerContext.urduTitle
                            else -> "مرکز"
                        },
                        englishLabel = if (isCommandHubExpanded) "Close" else centerContext.englishTitle,
                        isSelected = isHubActive,
                        palette = palette,
                        testTag = "nav_center_hub_orb",
                        onClick = onToggleHub,
                        onLongClick = onToggleHub,
                        modifier = Modifier.weight(1f)
                    )

                    rightTabs.forEachIndexed { idx, item ->
                        val actualIdx = idx + 2
                        val isSelected = actualIdx == selectedIndex && !isCommandHubExpanded && !centerContext.isHubDestination
                        SpotlightSlotItem(
                            icon = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            urduLabel = getUrduLabelForScreen(item.screen),
                            englishLabel = item.label,
                            isSelected = isSelected,
                            palette = palette,
                            testTag = "nav_${item.label.lowercase().replace(" ", "_")}",
                            onClick = { onTabClick(item.screen) },
                            onLongClick = onToggleHub,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightSlotItem(
    icon: ImageVector,
    urduLabel: String,
    englishLabel: String,
    isSelected: Boolean,
    palette: LiquidGlassPalette,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.primaryAccent.copy(alpha = 0.25f)),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = englishLabel,
            tint = if (isSelected) Color(0xFFFFE082) else palette.unselectedIconColor,
            modifier = Modifier.size(if (isSelected) 20.dp else 18.dp)
        )
        Spacer(modifier = Modifier.height(1.5.dp))
        if (urduLabel.isNotEmpty()) {
            Text(
                text = urduLabel,
                style = TextStyle(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = if (isSelected) 11.5.sp else 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (isSelected) Color(0xFFFFE082) else palette.unselectedTextColor,
                maxLines = 1,
                softWrap = false
            )
        }
        Text(
            text = englishLabel,
            style = TextStyle(
                fontSize = 8.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (isSelected) Color.White else palette.unselectedIconColor.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false
        )
    }
}

