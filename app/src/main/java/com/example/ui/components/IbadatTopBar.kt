package com.example.ui.components

import com.example.ui.i18n.hasRtlScript
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JameelNooriNastaleeqFontFamily

object IbadatColors {
    val EmeraldDark = Color(0xFF052417)
    val EmeraldMid = Color(0xFF0A3D28)
    val EmeraldLight = Color(0xFF146342)
    val Gold = Color(0xFFD4AF37)
    val GoldBright = Color(0xFFFFE082)
    val Ivory = Color(0xFFFFFDF8)
    val Cream = Color(0xFFF6F1E3)
    val Ink = Color(0xFF1F2937)
    val Muted = Color(0xFF6B7280)
}

/** Compact emerald/gold header used by the Ibadat screens (calendar, qaza). */
@Composable
fun IbadatTopBar(
    titleUr: String,
    subtitle: String,
    onBack: () -> Unit,
    backTag: String,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = IbadatColors.EmeraldDark, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(IbadatColors.EmeraldDark, IbadatColors.EmeraldMid, IbadatColors.EmeraldDark)))
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(0.9.dp, IbadatColors.Gold.copy(alpha = 0.65f)),
                modifier = Modifier.size(34.dp).testTag(backTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = IbadatColors.GoldBright, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleUr,
                    style = TextStyle(
                        fontFamily = if (titleUr.hasRtlScript()) JameelNooriNastaleeqFontFamily else null,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = IbadatColors.GoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            actions()
        }
    }
}
