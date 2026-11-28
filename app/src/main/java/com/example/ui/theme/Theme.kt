package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar

data class AppThemePreset(
    val id: String,
    val nameEn: String,
    val shortEn: String,
    val nameUr: String,
    val subtitleUr: String,
    val headerColor: Color,
    val headerGradientEnd: Color,
    val pageBgColor: Color,
    val cardSurfaceColor: Color,
    val accentColor: Color,
    val textPrimaryColor: Color,
    val borderColor: Color,
    val isDark: Boolean = false
)

val APP_THEME_PRESETS: List<AppThemePreset> = listOf(
    AppThemePreset(
        id = "Green",
        nameEn = "Royal Emerald",
        shortEn = "Emerald",
        nameUr = "سبز شاہی",
        subtitleUr = "گنبدِ خضرا اور سنہری محراب کا کلاسک رنگ",
        headerColor = Color(0xFF0A3D26),
        headerGradientEnd = Color(0xFF165B3C),
        pageBgColor = Color(0xFFFBF9F4),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFD4AF37),
        textPrimaryColor = Color(0xFF0F291E),
        borderColor = Color(0xFFD6E4DC),
        isDark = false
    ),
    AppThemePreset(
        id = "Madinah",
        nameEn = "Madinah Noor",
        shortEn = "Madinah",
        nameUr = "مدینہ منورہ",
        subtitleUr = "روضۂ رسول ﷺ کی ٹھنڈی اور پرنور سبز جھلک",
        headerColor = Color(0xFF157347),
        headerGradientEnd = Color(0xFF1E9E63),
        pageBgColor = Color(0xFFF2FBF6),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFD97706),
        textPrimaryColor = Color(0xFF063922),
        borderColor = Color(0xFFC6F0D8),
        isDark = false
    ),
    AppThemePreset(
        id = "Sepia",
        nameEn = "Vintage Mushaf",
        shortEn = "Sepia",
        nameUr = "قدیم مصحف",
        subtitleUr = "آنکھوں کے آرام کے لیے قدیم کاغذی مصحف",
        headerColor = Color(0xFF6D4C41),
        headerGradientEnd = Color(0xFF8D6E63),
        pageBgColor = Color(0xFFFAF3E3),
        cardSurfaceColor = Color(0xFFFDF9F0),
        accentColor = Color(0xFFB45309),
        textPrimaryColor = Color(0xFF2C1810),
        borderColor = Color(0xFFE2D5C1),
        isDark = false
    ),
    AppThemePreset(
        id = "MakkiGold",
        nameEn = "Kiswah Gold",
        shortEn = "Kiswah",
        nameUr = "غلافِ کعبہ",
        subtitleUr = "غلافِ کعبہ کا سیاہ و سنہری شاہی امتزاج",
        headerColor = Color(0xFF1E1B18),
        headerGradientEnd = Color(0xFF3A332C),
        pageBgColor = Color(0xFFFCFBF7),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFD4AF37),
        textPrimaryColor = Color(0xFF1C1917),
        borderColor = Color(0xFFE7E2D3),
        isDark = false
    ),
    AppThemePreset(
        id = "Blue",
        nameEn = "Sapphire Noor",
        shortEn = "Sapphire",
        nameUr = "سفائر بلیو",
        subtitleUr = "عثمانی مساجد کا نیلگوں روحانی ڈیزائن",
        headerColor = Color(0xFF1E3A8A),
        headerGradientEnd = Color(0xFF2563EB),
        pageBgColor = Color(0xFFF4F8FD),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFF0284C7),
        textPrimaryColor = Color(0xFF0F172A),
        borderColor = Color(0xFFCBD5E1),
        isDark = false
    ),
    AppThemePreset(
        id = "Amethyst",
        nameEn = "Royal Amethyst",
        shortEn = "Amethyst",
        nameUr = "رائل پرپل",
        subtitleUr = "شاہی جامنی اور سنہری دلکش تھیم",
        headerColor = Color(0xFF4C1D95),
        headerGradientEnd = Color(0xFF6D28D9),
        pageBgColor = Color(0xFFFAF7FF),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFC084FC),
        textPrimaryColor = Color(0xFF1E1035),
        borderColor = Color(0xFFDDD6FE),
        isDark = false
    ),
    AppThemePreset(
        id = "AlAqsaGold",
        nameEn = "Al-Aqsa Gold",
        shortEn = "Al-Aqsa",
        nameUr = "اقصیٰ گولڈ",
        subtitleUr = "قبۃ الصخرہ کا سنہری اور زیتونی روحانی رنگ",
        headerColor = Color(0xFF78350F),
        headerGradientEnd = Color(0xFFB45309),
        pageBgColor = Color(0xFFFFFDF5),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFD97706),
        textPrimaryColor = Color(0xFF291507),
        borderColor = Color(0xFFFDE68A),
        isDark = false
    ),
    AppThemePreset(
        id = "IstanbulTurquoise",
        nameEn = "Iznik Turquoise",
        shortEn = "Turquoise",
        nameUr = "ازنک فیروزی",
        subtitleUr = "ترکی کی تاریخی مساجد کا فیروزی اور سنہری امتزاج",
        headerColor = Color(0xFF0F5257),
        headerGradientEnd = Color(0xFF0D9488),
        pageBgColor = Color(0xFFF2FCFC),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFF0D9488),
        textPrimaryColor = Color(0xFF083338),
        borderColor = Color(0xFF99F6E4),
        isDark = false
    ),
    AppThemePreset(
        id = "RoseMadinah",
        nameEn = "Madinah Rose",
        shortEn = "Rose",
        nameUr = "گلِ مدینہ",
        subtitleUr = "گلاب اور یاقوتی سنہری نقش و نگار والا دلکش تھیم",
        headerColor = Color(0xFF7F1D3A),
        headerGradientEnd = Color(0xFFBE123C),
        pageBgColor = Color(0xFFFFF7F9),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFE11D48),
        textPrimaryColor = Color(0xFF3B0A1E),
        borderColor = Color(0xFFFECDD3),
        isDark = false
    ),
    AppThemePreset(
        id = "AndalusOlive",
        nameEn = "Cordoba Olive",
        shortEn = "Olive",
        nameUr = "قرطبہ زیتون",
        subtitleUr = "اندلس کی تاریخی مساجد کا زیتونی اور طلائی انداز",
        headerColor = Color(0xFF2E4722),
        headerGradientEnd = Color(0xFF4D6B3C),
        pageBgColor = Color(0xFFF9FBF4),
        cardSurfaceColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFCA8A04),
        textPrimaryColor = Color(0xFF1A2E11),
        borderColor = Color(0xFFD9E5C9),
        isDark = false
    ),
    AppThemePreset(
        id = "Dark",
        nameEn = "Midnight Dark",
        shortEn = "Dark",
        nameUr = "نائٹ موڈ",
        subtitleUr = "رات کی تلاوت کے لیے پرُسکون ڈارک موڈ",
        headerColor = Color(0xFF0F172A),
        headerGradientEnd = Color(0xFF1E293B),
        pageBgColor = Color(0xFF0B1120),
        cardSurfaceColor = Color(0xFF172033),
        accentColor = Color(0xFF10B981),
        textPrimaryColor = Color(0xFFF1F5F9),
        borderColor = Color(0xFF283548),
        isDark = true
    ),
    AppThemePreset(
        id = "EmeraldNight",
        nameEn = "Rawdah Night",
        shortEn = "Emerald N.",
        nameUr = "روضہ نائٹ",
        subtitleUr = "رات کے وقت گنبدِ خضرا کی سنہری اور سبز روشنی",
        headerColor = Color(0xFF042417),
        headerGradientEnd = Color(0xFF0A3D26),
        pageBgColor = Color(0xFF02140C),
        cardSurfaceColor = Color(0xFF082619),
        accentColor = Color(0xFFD4AF37),
        textPrimaryColor = Color(0xFFECFDF5),
        borderColor = Color(0xFF144630),
        isDark = true
    ),
    AppThemePreset(
        id = "Dark Blue",
        nameEn = "Tahajjud Navy",
        shortEn = "Navy",
        nameUr = "تہجد بلیو",
        subtitleUr = "تہجد اور شب بیداری کا گہرا نیلا تھیم",
        headerColor = Color(0xFF0C1E38),
        headerGradientEnd = Color(0xFF17345E),
        pageBgColor = Color(0xFF091526),
        cardSurfaceColor = Color(0xFF132540),
        accentColor = Color(0xFF38BDF8),
        textPrimaryColor = Color(0xFFE2E8F0),
        borderColor = Color(0xFF233B5E),
        isDark = true
    ),
    AppThemePreset(
        id = "BurgundyNight",
        nameEn = "Velvet Night",
        shortEn = "Velvet",
        nameUr = "شاہی مخمل",
        subtitleUr = "شاہی یاقوتی مخمل اور سنہری نائٹ تھیم",
        headerColor = Color(0xFF2A0815),
        headerGradientEnd = Color(0xFF4A1025),
        pageBgColor = Color(0xFF14040A),
        cardSurfaceColor = Color(0xFF240813),
        accentColor = Color(0xFFFBBF24),
        textPrimaryColor = Color(0xFFFFF1F2),
        borderColor = Color(0xFF4C1429),
        isDark = true
    ),
    AppThemePreset(
        id = "OLED",
        nameEn = "AMOLED Black",
        shortEn = "AMOLED",
        nameUr = "امولڈ بلیک",
        subtitleUr = "بیٹری کی بچت اور صفر چمک کے لیے فل بلیک",
        headerColor = Color(0xFF050505),
        headerGradientEnd = Color(0xFF141414),
        pageBgColor = Color(0xFF000000),
        cardSurfaceColor = Color(0xFF0D0D0D),
        accentColor = Color(0xFFD4AF37),
        textPrimaryColor = Color(0xFFF5F5F4),
        borderColor = Color(0xFF262626),
        isDark = true
    )
)

fun resolveAppThemePreset(themeId: String): AppThemePreset {
    val normalized = if (themeId == "Brown") "Sepia" else themeId
    return APP_THEME_PRESETS.find { it.id.equals(normalized, ignoreCase = true) }
        ?: APP_THEME_PRESETS.first()
}

private val GreenColorScheme = lightColorScheme(
    primary = Color(0xFF0A3D26),
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = Gold700,
    onSecondary = Color.White,
    secondaryContainer = Gold100,
    onSecondaryContainer = Gold900,
    tertiary = AccentTeal,
    onTertiary = Color.White,
    background = ParchmentLight,
    onBackground = NeutralDark,
    surface = ParchmentCard,
    onSurface = NeutralDark,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = NeutralSubtle,
    outline = NeutralBorder
)

private val MadinahColorScheme = lightColorScheme(
    primary = Color(0xFF157347),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color.White,
    background = Color(0xFFF2FBF6),
    onBackground = Color(0xFF063922),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF063922),
    surfaceVariant = Color(0xFFE6F7ED),
    onSurfaceVariant = Color(0xFF2E6F4E),
    outline = Color(0xFFC6F0D8)
)

private val SepiaColorScheme = lightColorScheme(
    primary = Color(0xFF6D4C41),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFEBE9),
    onPrimaryContainer = Color(0xFF3E2723),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE68A),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF8D6E63),
    onTertiary = Color.White,
    background = Color(0xFFFAF3E3),
    onBackground = Color(0xFF2C1810),
    surface = Color(0xFFFDF9F0),
    onSurface = Color(0xFF2C1810),
    surfaceVariant = Color(0xFFF2E8D5),
    onSurfaceVariant = Color(0xFF6D4C41),
    outline = Color(0xFFE2D5C1)
)

private val MakkiGoldColorScheme = lightColorScheme(
    primary = Color(0xFF1E1B18),
    onPrimary = Color(0xFFFFD54F),
    primaryContainer = Color(0xFFFEF9E7),
    onPrimaryContainer = Color(0xFF3A3018),
    secondary = Color(0xFFB4831E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF0C7),
    onSecondaryContainer = Color(0xFF4E3506),
    tertiary = Color(0xFF78716C),
    onTertiary = Color.White,
    background = Color(0xFFFCFBF7),
    onBackground = Color(0xFF1C1917),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1917),
    surfaceVariant = Color(0xFFF5F2E8),
    onSurfaceVariant = Color(0xFF57534E),
    outline = Color(0xFFE7E2D3)
)

private val BlueColorScheme = lightColorScheme(
    primary = Color(0xFF1E3A8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color.White,
    background = Color(0xFFF4F8FD),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAF1FA),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

private val AmethystColorScheme = lightColorScheme(
    primary = Color(0xFF4C1D95),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFFAF7FF),
    onBackground = Color(0xFF1E1035),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1E1035),
    surfaceVariant = Color(0xFFF3EEFF),
    onSurfaceVariant = Color(0xFF5B4678),
    outline = Color(0xFFDDD6FE)
)

private val AlAqsaGoldColorScheme = lightColorScheme(
    primary = Color(0xFF78350F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE68A),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF65A30D),
    onTertiary = Color.White,
    background = Color(0xFFFFFDF5),
    onBackground = Color(0xFF291507),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF291507),
    surfaceVariant = Color(0xFFFEF9E7),
    onSurfaceVariant = Color(0xFF78350F),
    outline = Color(0xFFFDE68A)
)

private val IstanbulTurquoiseColorScheme = lightColorScheme(
    primary = Color(0xFF0F5257),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF99F6E4),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFF2FCFC),
    onBackground = Color(0xFF083338),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF083338),
    surfaceVariant = Color(0xFFE6FAFA),
    onSurfaceVariant = Color(0xFF115E59),
    outline = Color(0xFF99F6E4)
)

private val RoseMadinahColorScheme = lightColorScheme(
    primary = Color(0xFF7F1D3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4E6),
    onPrimaryContainer = Color(0xFF4C0519),
    secondary = Color(0xFFE11D48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFECDD3),
    onSecondaryContainer = Color(0xFF881337),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFFFF7F9),
    onBackground = Color(0xFF3B0A1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF3B0A1E),
    surfaceVariant = Color(0xFFFFF1F2),
    onSurfaceVariant = Color(0xFF881337),
    outline = Color(0xFFFECDD3)
)

private val AndalusOliveColorScheme = lightColorScheme(
    primary = Color(0xFF2E4722),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFECFCCB),
    onPrimaryContainer = Color(0xFF1A2E05),
    secondary = Color(0xFFCA8A04),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF08A),
    onSecondaryContainer = Color(0xFF422006),
    tertiary = Color(0xFF4D7C0F),
    onTertiary = Color.White,
    background = Color(0xFFF9FBF4),
    onBackground = Color(0xFF1A2E11),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A2E11),
    surfaceVariant = Color(0xFFF1F5E8),
    onSurfaceVariant = Color(0xFF3F6212),
    outline = Color(0xFFD9E5C9)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF3B2F13),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = AccentTeal,
    onTertiary = Color.White,
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF172033),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF283548)
)

private val EmeraldNightColorScheme = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF042417),
    primaryContainer = Color(0xFF0A3D26),
    onPrimaryContainer = Color(0xFFFFE082),
    secondary = Color(0xFF34D399),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color.Black,
    background = Color(0xFF02140C),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF082619),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF0D3322),
    onSurfaceVariant = Color(0xFFA7F3D0),
    outline = Color(0xFF144630)
)

private val DarkBlueColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFF59E0B),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = AccentTeal,
    onTertiary = Color.White,
    background = Color(0xFF091526),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF132540),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1B3254),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF233B5E)
)

private val BurgundyNightColorScheme = darkColorScheme(
    primary = Color(0xFFFBBF24),
    onPrimary = Color(0xFF2A0815),
    primaryContainer = Color(0xFF4A1025),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = Color(0xFFFB7185),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF4C0519),
    onSecondaryContainer = Color(0xFFFECDD3),
    tertiary = Color(0xFFD4AF37),
    onTertiary = Color.Black,
    background = Color(0xFF14040A),
    onBackground = Color(0xFFFFF1F2),
    surface = Color(0xFF240813),
    onSurface = Color(0xFFFFF1F2),
    surfaceVariant = Color(0xFF360B1C),
    onSurfaceVariant = Color(0xFFFECDD3),
    outline = Color(0xFF4C1429)
)

private val OledBlackColorScheme = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF26200D),
    onPrimaryContainer = Color(0xFFFFE082),
    secondary = Color(0xFF34D399),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF082A1E),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color.Black,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF5F5F4),
    surface = Color(0xFF0D0D0D),
    onSurface = Color(0xFFF5F5F4),
    surfaceVariant = Color(0xFF171717),
    onSurfaceVariant = Color(0xFFA8A29E),
    outline = Color(0xFF262626)
)

fun colorSchemeForThemeName(activeTheme: String): ColorScheme {
    return when (activeTheme) {
        "Green" -> GreenColorScheme
        "Madinah" -> MadinahColorScheme
        "Sepia", "Brown" -> SepiaColorScheme
        "MakkiGold" -> MakkiGoldColorScheme
        "Blue" -> BlueColorScheme
        "Amethyst" -> AmethystColorScheme
        "AlAqsaGold" -> AlAqsaGoldColorScheme
        "IstanbulTurquoise" -> IstanbulTurquoiseColorScheme
        "RoseMadinah" -> RoseMadinahColorScheme
        "AndalusOlive" -> AndalusOliveColorScheme
        "Dark" -> DarkColorScheme
        "EmeraldNight" -> EmeraldNightColorScheme
        "Dark Blue" -> DarkBlueColorScheme
        "BurgundyNight" -> BurgundyNightColorScheme
        "OLED" -> OledBlackColorScheme
        else -> GreenColorScheme
    }
}

@Composable
fun QuranAppTheme(
    themeName: String = "Green",
    autoNightMode: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    // Re-checked every minute, so the theme switches at 19:00 / 06:00 even if the app stays open
    val currentHour by androidx.compose.runtime.produceState(
        initialValue = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        autoNightMode
    ) {
        while (autoNightMode) {
            kotlinx.coroutines.delay(60_000)
            value = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }
    }
    val isAutoDark = if (autoNightMode) {
        darkTheme || currentHour >= 19 || currentHour < 6
    } else {
        false
    }

    val activeTheme = if (isAutoDark) {
        when (themeName) {
            "Dark", "EmeraldNight", "Dark Blue", "BurgundyNight", "OLED" -> themeName
            "Blue", "Amethyst", "IstanbulTurquoise" -> "Dark Blue"
            "RoseMadinah" -> "BurgundyNight"
            "MakkiGold", "AlAqsaGold" -> "OLED"
            else -> "EmeraldNight"
        }
    } else {
        themeName
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeForThemeName(activeTheme)
    }

    // Feature #30 "large text": scales every sp text in the app (on top of the phone's own setting)
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = androidx.compose.runtime.remember(baseDensity, textScale) {
        androidx.compose.ui.unit.Density(baseDensity.density, baseDensity.fontScale * textScale)
    }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
