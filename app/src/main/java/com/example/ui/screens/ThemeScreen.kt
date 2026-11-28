package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LensBlur
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbIridescent
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.AppSettingsManager
import com.example.ui.components.SIDEBAR_NAV_PALETTES
import com.example.ui.theme.APP_THEME_PRESETS
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import com.example.ui.theme.resolveAppThemePreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    settingsManager: AppSettingsManager,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by settingsManager.settings.collectAsState()
    val normalizedSelected = if (settings.selectedTheme == "Brown") "Sepia" else settings.selectedTheme
    val activePreset = remember(normalizedSelected) {
        resolveAppThemePreset(normalizedSelected)
    }

    val totalCount = APP_THEME_PRESETS.size
    val dayCount = remember { APP_THEME_PRESETS.count { !it.isDark } }
    val nightCount = remember { APP_THEME_PRESETS.count { it.isDark } }

    var selectedCategory by remember { mutableIntStateOf(0) } // 0 = All (15), 1 = Day (10), 2 = Night (5)
    val displayedThemes = remember(selectedCategory) {
        when (selectedCategory) {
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(activePreset.pageBgColor)
            .testTag("theme_screen")
    ) {
        // Dynamic Royal Header matching Active Theme with Gold Border Accent
        Surface(
            color = Color.Transparent,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                activePreset.headerColor,
                                activePreset.headerGradientEnd,
                                activePreset.headerColor
                            )
                        )
                    )
                    .statusBarsPadding()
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
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color(0xFFD4AF37).copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("theme_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تھیم اور کلر اسٹوڈیو • Theme Studio",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFD54F),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$totalCount Royal Themes • 12 Nav Colors • Active: ${activePreset.nameEn}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Quick Day / Night Switcher Pill in Header
                    Surface(
                        onClick = {
                            val nextId = if (activePreset.isDark) "Green" else "EmeraldNight"
                            settingsManager.setSelectedTheme(nextId)
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.8f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (activePreset.isDark) Icons.Filled.DarkMode else Icons.Filled.WbSunny,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (activePreset.isDark) "Night" else "Day",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = Color(0xFFD4AF37).copy(alpha = 0.55f))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Mushaf & Verse Preview Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = activePreset.cardSurfaceColor),
                border = BorderStroke(1.4.dp, Color(0xFFD4AF37).copy(alpha = 0.75f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(activePreset.headerColor, activePreset.headerGradientEnd)
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${activePreset.nameUr} • ${activePreset.nameEn}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.7.dp, Color(0xFFFFD54F).copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "قرآنی صفحہ پریویو • Live Preview",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFD54F),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمٰنِ ٱلرَّحِيمِ ﴿١﴾",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = activePreset.textPrimaryColor,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "شروع کیوہ اللہ نا پن اٹ کہ بھاز مہربان مدام رحم کروک ءِ (براہوئی ترجمہ: مولانا محمد عمر دین پوری)",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 16.sp
                            ),
                            color = activePreset.textPrimaryColor.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = activePreset.subtitleUr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp
                            ),
                            color = activePreset.accentColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 2. Auto-Night Mode Card (Zero Truncation + AUTO Badge)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (activePreset.isDark) activePreset.cardSurfaceColor else Color(0xFFFFFDF8),
                border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { settingsManager.setAutoNightMode(!settings.autoNightMode) }
                    .testTag("auto_night_mode_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(activePreset.headerColor)
                                .border(1.dp, Color(0xFFD4AF37), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DarkMode,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "آٹو نائٹ موڈ • Auto-Night",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = activePreset.textPrimaryColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = Color(0xFFD4AF37).copy(alpha = 0.22f),
                                    border = BorderStroke(0.7.dp, Color(0xFFD4AF37))
                                ) {
                                    Text(
                                        text = "AUTO",
                                        maxLines = 1,
                                        softWrap = false, // was squeezed into a vertical A-U-T-O column
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = activePreset.accentColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "شام 7 بجے سے صبح 6 بجے تک خودکار ڈارک تھیم",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp
                                ),
                                color = activePreset.textPrimaryColor.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Switch(
                        checked = settings.autoNightMode,
                        onCheckedChange = { settingsManager.setAutoNightMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF042014),
                            checkedTrackColor = Color(0xFFFFD54F),
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFCBD5E1)
                        ),
                        modifier = Modifier.testTag("auto_night_mode_switch")
                    )
                }
            }

            // 2a. Interface language (feature #31)
            LanguageCard(
                english = settings.uiLanguage == "en",
                preset = activePreset,
                onSelect = { settingsManager.setUiLanguage(it) }
            )

            // 2b. Whole-app text size (feature #30)
            TextSizeCard(
                current = settings.textScale,
                preset = activePreset,
                onSelect = { settingsManager.setTextScale(it) }
            )

            // 3. Category Filter Tabs: All (15) | Day (10) | Night (5)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    0 to "تمام • All ($totalCount)",
                    1 to "ڈے موڈ • Day ($dayCount)",
                    2 to "نائٹ موڈ • Night ($nightCount)"
                )
                tabs.forEach { (idx, label) ->
                    val isSelectedTab = selectedCategory == idx
                    Surface(
                        onClick = { selectedCategory = idx },
                        shape = RoundedCornerShape(11.dp),
                        color = if (isSelectedTab) activePreset.headerColor else Color(0xFFFFFDF8),
                        border = BorderStroke(
                            1.1.dp,
                            if (isSelectedTab) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isSelectedTab) Color(0xFFFFD54F) else Color(0xFF052417),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            // 4. 3-Column Visual Theme Cards Grid (All 15 Curated Themes)
            displayedThemes.chunked(3).forEach { rowThemes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowThemes.forEach { theme ->
                        ThemePresetCardItem(
                            theme = theme,
                            isSelected = normalizedSelected.equals(theme.id, ignoreCase = true),
                            onSelect = { settingsManager.setSelectedTheme(theme.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5. Navigation Bar Style & 12 Color Palettes Studio Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (activePreset.isDark) activePreset.cardSurfaceColor else Color(0xFFFFFDF8)
                ),
                border = BorderStroke(1.3.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نیویگیشن بار اسٹائل • Navigation Bar Style",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = activePreset.textPrimaryColor
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = activePreset.headerColor,
                            border = BorderStroke(0.8.dp, Color(0xFFD4AF37))
                        ) {
                            Text(
                                text = "4 Styles",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFFFD54F),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val navStyles = listOf(
                        Triple("LiquidGlass", "تھری ڈی لیکوئڈ", Icons.Filled.WaterDrop),
                        Triple("Curved", "لیکوئڈ ویو", Icons.Filled.LensBlur),
                        Triple("Pill", "کیپسول ڈراپ", Icons.Filled.LinearScale),
                        Triple("Spotlight", "پرزم بیم", Icons.Filled.WbIridescent)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        navStyles.forEach { (styleId, labelUr, styleIcon) ->
                            val isSelected = settings.navBarStyle == styleId
                            Surface(
                                onClick = { settingsManager.setNavBarStyle(styleId) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) activePreset.headerColor else Color(0xFFFAF6EC),
                                border = BorderStroke(
                                    if (isSelected) 1.3.dp else 0.8.dp,
                                    if (isSelected) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = styleIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color(0xFFFFD54F) else Color(0xFF0A3D26),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = labelUr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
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

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color(0xFFD4AF37).copy(alpha = 0.35f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "نیویگیشن کلر پیلیٹ • 12 Color Palettes",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = activePreset.textPrimaryColor
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFD4AF37).copy(alpha = 0.2f),
                            border = BorderStroke(0.8.dp, Color(0xFFD4AF37))
                        ) {
                            Text(
                                text = "12 Colors",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = activePreset.accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    SIDEBAR_NAV_PALETTES.chunked(4).forEach { rowPalettes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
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
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = palette.nameUr,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                lineHeight = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isSelected) Color.White else Color(0xFF052417),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = palette.nameEn,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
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

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ThemePresetCardItem(
    theme: AppThemePreset,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(15.dp),
        color = if (isSelected) theme.headerColor else Color(0xFFFFFDF8),
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) Color(0xFFD4AF37) else Color(0xFFD4AF37).copy(alpha = 0.45f)
        ),
        shadowElevation = if (isSelected) 4.dp else 1.dp,
        modifier = modifier.testTag("theme_option_${theme.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp)
        ) {
            // Visual Mushaf Mockup Preview Box
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                shape = RoundedCornerShape(10.dp),
                color = theme.pageBgColor,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) Color(0xFFFFD54F) else theme.borderColor
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top App Bar Preview
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(theme.headerColor, theme.headerGradientEnd)
                                    )
                                )
                                .padding(horizontal = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(theme.accentColor)
                            )
                            if (theme.isDark) {
                                Icon(
                                    imageVector = Icons.Filled.DarkMode,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                        }

                        // Middle Ayah Slots Preview
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(theme.cardSurfaceColor)
                                    .border(0.6.dp, theme.borderColor, RoundedCornerShape(3.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(12.dp)
                                    .align(Alignment.End)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(theme.accentColor.copy(alpha = 0.28f))
                            )
                        }

                        // Bottom Navigation Bar Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(theme.headerColor)
                        )
                    }

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD4AF37))
                                .border(1.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = Color(0xFF041E13),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Urdu Nastaleeq Name
            Text(
                text = theme.nameUr,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSelected) Color.White else Color(0xFF052417),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // English Name
            Text(
                text = theme.shortEn,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF6B5B2E),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Feature #30: one tap makes every text in the app larger (for elderly readers / weak eyesight). */
internal val TEXT_SCALE_OPTIONS = listOf(1.0f to "عام", 1.12f to "بڑا", 1.25f to "بہت بڑا")

/** English names of the text sizes, same order as [TEXT_SCALE_OPTIONS]. */
internal fun textScaleLabel(label: String, english: Boolean): String = if (!english) label else when (label) {
    "عام" -> "Normal"
    "بڑا" -> "Large"
    else -> "Extra large"
}

@Composable
private fun TextSizeCard(current: Float, preset: AppThemePreset, onSelect: (Float) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (preset.isDark) preset.cardSurfaceColor else Color(0xFFFFFDF8),
        border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().testTag("text_size_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = com.example.ui.i18n.tr("لکھائی کا سائز • Text size", "Text size"),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = preset.textPrimaryColor
            )
            Text(
                text = com.example.ui.i18n.tr("پوری ایپ کی لکھائی بڑی کریں — آنکھوں پر آسان", "Make all text in the app larger — easier on the eyes"),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (com.example.ui.i18n.isEnglishUi()) null else JameelNooriNastaleeqFontFamily,
                    fontSize = 13.sp
                ),
                color = preset.textPrimaryColor.copy(alpha = 0.76f)
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TEXT_SCALE_OPTIONS.forEach { (scale, label) ->
                    val selected = kotlin.math.abs(current - scale) < 0.01f
                    Surface(
                        onClick = { onSelect(scale) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) preset.headerColor else Color.Transparent,
                        border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                        modifier = Modifier.weight(1f).testTag("text_scale_$label")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                "آ",
                                fontSize = (16 * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFFFFE082) else preset.textPrimaryColor
                            )
                            Text(
                                textScaleLabel(label, com.example.ui.i18n.isEnglishUi()),
                                fontFamily = if (com.example.ui.i18n.isEnglishUi()) null else JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                color = if (selected) Color(0xFFFFE082) else preset.textPrimaryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Feature #31: language of the app's own labels (the Quran text and translations stay as chosen). */
@Composable
private fun LanguageCard(english: Boolean, preset: AppThemePreset, onSelect: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (preset.isDark) preset.cardSurfaceColor else Color(0xFFFFFDF8),
        border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().testTag("language_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("en" to "English", "ur" to "اردو").forEach { (code, label) ->
                val selected = (code == "en") == english
                Surface(
                    onClick = { onSelect(code) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) preset.headerColor else Color.Transparent,
                    border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                    modifier = Modifier.testTag("ui_language_$code")
                ) {
                    Text(
                        label,
                        fontFamily = if (code == "ur") JameelNooriNastaleeqFontFamily else null,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color(0xFFFFE082) else preset.textPrimaryColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (english) "App language" else "ایپ کی زبان",
                    fontFamily = if (english) null else JameelNooriNastaleeqFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = preset.textPrimaryColor,
                    maxLines = 1
                )
                if (!english) {
                    Text("Language", fontSize = 11.sp, color = preset.textPrimaryColor.copy(alpha = 0.7f), maxLines = 1)
                }
                Text(
                    if (english) "Quran translation is set separately" else "قرآن کا ترجمہ الگ سے منتخب ہوتا ہے",
                    fontFamily = if (english) null else JameelNooriNastaleeqFontFamily,
                    fontSize = 12.sp,
                    color = preset.textPrimaryColor.copy(alpha = 0.76f)
                )
            }
        }
    }
}
