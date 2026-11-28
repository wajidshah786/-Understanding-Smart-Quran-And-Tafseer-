package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.screens.SettingsSection
import com.example.ui.theme.JameelNooriNastaleeqFontFamily

/**
 * Drawer card: "⚙️ Settings Center" with one coloured icon per section (audio, reminders,
 * Ramadan, Hijri date, language & text, widget, tools). Each icon opens that section.
 */
@Composable
fun SettingsCenterStrip(onOpen: (sectionKey: String?) -> Unit, modifier: Modifier = Modifier) {
    val en = isEnglishUi()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, Color(0xFFD4AF37)),
        modifier = modifier.fillMaxWidth().testTag("drawer_settings_center")
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(Color(0xFF052417), Color(0xFF123B2B), Color(0xFF2A1B4F))))
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Surface(
                onClick = { onOpen(null) },
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth().testTag("drawer_settings_center_open")
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (en) "Open →" else "← کھولیں", color = Color(0xFFFFE082), fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = com.example.ui.i18n.urduFont())
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            tr("سیٹنگز سینٹر • نئی سہولیات", "Settings Center • new features"),
                            color = Color(0xFFFFE082),
                            fontFamily = if (en) null else JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Filled.Settings, null, tint = Color(0xFFFFE082), modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            // Urdu: the first icon on the right
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    if (en) androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
            SettingsSection.entries.chunked(4).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { s ->
                        Surface(
                            onClick = { onOpen(s.key) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            modifier = Modifier.weight(1f).testTag("drawer_sc_${s.key}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Brush.linearGradient(listOf(s.light, s.dark)), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(s.icon, null, tint = Color.White, modifier = Modifier.size(21.dp))
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    if (en) s.titleEn else s.titleUr,
                                    color = Color.White,
                                    fontFamily = if (en) null else JameelNooriNastaleeqFontFamily,
                                    fontSize = if (en) 9.5.sp else 11.sp,
                                    lineHeight = 13.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            }
        }
    }
}
