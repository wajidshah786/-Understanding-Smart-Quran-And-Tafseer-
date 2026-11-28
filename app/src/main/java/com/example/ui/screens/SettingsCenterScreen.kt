package com.example.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AVAILABLE_RECITERS
import com.example.audio.QuranAudioPlayer
import com.example.audio.isUrduTranslationReciter
import com.example.data.local.OnboardingState
import com.example.data.preferences.AppSettingsManager
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.RamadanMode
import com.example.ui.components.BackupDialog
import com.example.ui.components.ReminderSettingsCard
import com.example.ui.components.TasbeehHistoryDialog
import com.example.ui.i18n.hasRtlScript
import com.example.ui.i18n.isEnglishUi
import com.example.ui.i18n.tr
import com.example.ui.navigation.Screen
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.util.HijriDates
import com.example.widget.PrayerAyahWidget
import kotlinx.coroutines.launch

/** The sections of the settings center, each with its own colours (also used by the drawer icons). */
enum class SettingsSection(
    val key: String,
    val titleUr: String,
    val titleEn: String,
    val icon: ImageVector,
    val dark: Color,
    val light: Color
) {
    AUDIO("audio", "آڈیو و تلاوت", "Audio & recitation", Icons.Filled.Headphones, Color(0xFF3B0F7A), Color(0xFF7C3AED)),
    REMINDERS("reminders", "یاد دہانیاں", "Reminders", Icons.Filled.NotificationsActive, Color(0xFF064E4B), Color(0xFF14B8A6)),
    RAMADAN("ramadan", "رمضان", "Ramadan", Icons.Filled.NightsStay, Color(0xFF1E1B4B), Color(0xFF4F46E5)),
    CALENDAR("calendar", "اسلامی تاریخ", "Hijri date", Icons.Filled.CalendarMonth, Color(0xFF0C4A6E), Color(0xFF0891B2)),
    DISPLAY("display", "زبان و لکھائی", "Language & text", Icons.Filled.FormatSize, Color(0xFF7C2D12), Color(0xFFEA580C)),
    WIDGET("widget", "ہوم ویجٹ", "Home widget", Icons.Filled.Widgets, Color(0xFF064E3B), Color(0xFF059669)),
    TOOLS("tools", "اوزار", "Tools", Icons.Filled.Build, Color(0xFF881337), Color(0xFFE11D48));

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key }
    }
}

private val PageBg = Color(0xFFF7F3EA)
private val Ink = Color(0xFF1F2937)
private val Muted = Color(0xFF6B7280)
private val Gold = Color(0xFFFFE082)

/** Reciters offered as quick chips (all are in the full reciter picker too). */
private val QUICK_RECITERS = listOf(
    "ar.alafasy", "ar.abdurrahmaansudais", "ar.abdulbasitmurattal", "ar.husary", "ar.minshawi",
    "ar.mahermuaiqly", "ar.saoodshuraym", "ar.ghamadi", "ar.shaatree", "ar.hanirifai"
)

/**
 * One colourful place for the settings of everything added recently: Arabic + Urdu audio,
 * reminders, Ramadan, Hijri date, language and text size, home widget, and the tools
 * (qaza, tasbeeh history, backup, first-launch setup). Opened from the drawer icons.
 */
@Composable
fun SettingsCenterScreen(
    settingsManager: AppSettingsManager,
    player: QuranAudioPlayer,
    startSection: String?,
    onNavigateBack: () -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val en = isEnglishUi()
    val settings by settingsManager.settings.collectAsState()
    val audio by player.playbackState.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showBackup by remember { mutableStateOf(false) }
    var showTasbeehHistory by remember { mutableStateOf(false) }

    // item 0 = hero, then one item per section in enum order
    fun indexOf(s: SettingsSection) = 1 + s.ordinal
    LaunchedEffect(startSection) {
        SettingsSection.fromKey(startSection)?.let { listState.scrollToItem(indexOf(it)) }
    }

    Column(modifier = Modifier.fillMaxSize().background(PageBg)) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF052417))
            .windowInsetsTopHeight(WindowInsets.statusBars)
    )
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag("settings_center"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── hero ──
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFF052417), Color(0xFF0B3D29), Color(0xFF14532D))))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onNavigateBack,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(0.9.dp, Gold.copy(alpha = 0.6f)),
                        modifier = Modifier.size(36.dp).testTag("settings_center_back")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Gold, modifier = Modifier.size(19.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        SText(tr("⚙️ سیٹنگز سینٹر", "⚙️ Settings Center"), 20, Gold, bold = true)
                        SText(tr("تمام نئی سہولیات کی ترتیب ایک جگہ", "All new features, set up in one place"), 12, Color.White.copy(alpha = 0.85f))
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Quick jump: one coloured icon per section
                RtlIfUrdu {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsSection.entries.forEach { s ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(62.dp)
                        ) {
                            Surface(
                                onClick = { scope.launch { listState.animateScrollToItem(indexOf(s)) } },
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.4.dp, Gold.copy(alpha = 0.7f)),
                                modifier = Modifier.size(48.dp).testTag("jump_${s.key}")
                            ) {
                                Box(
                                    modifier = Modifier.background(Brush.linearGradient(listOf(s.light, s.dark))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(s.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            SText(if (en) s.titleEn else s.titleUr, 10, Color.White, center = true, maxLines = 2)
                        }
                    }
                }
                }
            }
        }

        // ── audio ──
        item(key = SettingsSection.AUDIO.key) {
            SectionCard(SettingsSection.AUDIO, tr("عربی تلاوت، اردو ترجمہ، تکرار اور رفتار", "Arabic recitation, Urdu translation, repeat and speed")) {
                val selected = player.selectedReciterId()
                ToggleRow(
                    title = tr("عربی + اردو ترجمہ", "Arabic + Urdu translation"),
                    sub = tr("ہر آیت عربی میں، پھر اردو ترجمہ (شمشاد علی خان)", "Each ayah in Arabic, then its Urdu (Shamshad Ali Khan)"),
                    checked = audio.urduAfterArabic,
                    accent = SettingsSection.AUDIO.light,
                    tag = "sc_urdu_after"
                ) { player.setUrduAfterArabic(it) }
                if (audio.urduAfterArabic && isUrduTranslationReciter(selected)) {
                    SText(tr("⚠ نیچے سے کوئی عربی قاری منتخب کریں", "⚠ Choose an Arabic qari below"), 12, Color(0xFFB45309), bold = true)
                }
                Label(tr("قاری", "Qari"))
                RtlIfUrdu {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_RECITERS.mapNotNull { id -> AVAILABLE_RECITERS.firstOrNull { it.id == id } }.forEach { r ->
                        Pill(
                            text = if (en) r.nameEnglish else r.nameUrdu.ifBlank { r.nameEnglish },
                            selected = r.id == selected,
                            accent = SettingsSection.AUDIO.light,
                            tag = "sc_qari_${r.id}"
                        ) {
                            settingsManager.setReciterId(r.id)
                            player.setReciter(r.id)
                        }
                    }
                }
                }
                ToggleRow(
                    title = tr("مسلسل تلاوت", "Continuous recitation"),
                    sub = tr("آیت ختم ہو تو اگلی آیت خود شروع", "Go on to the next ayah automatically"),
                    checked = audio.autoAdvance,
                    accent = SettingsSection.AUDIO.light,
                    tag = "sc_auto_advance"
                ) {
                    player.setAutoAdvance(it)
                    settingsManager.setAutoAdvance(it)
                }
                Label(tr("ہر آیت کی تکرار", "Repeat each ayah"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to "1x", 2 to "2x", 3 to "3x", 5 to "5x", -1 to "∞").forEach { (m, label) ->
                        Pill(label, audio.repeatMode == m, SettingsSection.AUDIO.light, "sc_repeat_$m") {
                            player.setRepeatMode(m)
                            settingsManager.setRepeatMode(m)
                        }
                    }
                }
                Label(tr("رفتار", "Speed"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { sp ->
                        Pill("${sp}x", kotlin.math.abs(audio.playbackSpeed - sp) < 0.01f, SettingsSection.AUDIO.light, "sc_speed_$sp") {
                            player.setPlaybackSpeed(sp)
                        }
                    }
                }
            }
        }

        // ── reminders ──
        item(key = SettingsSection.REMINDERS.key) {
            SectionCard(SettingsSection.REMINDERS, tr("نماز، آج کی آیت اور اذکار کی اطلاعات", "Prayer, ayah of the day and adhkar notifications")) {
                ReminderSettingsCard()
                ActionButton(tr("🕌 ہر نماز کی گھنٹی اور شہر", "🕌 Bell for each prayer, and city"), SettingsSection.REMINDERS.light, "sc_open_prayer") {
                    onOpenRoute(Screen.Qibla.route)
                }
            }
        }

        // ── Ramadan ──
        item(key = SettingsSection.RAMADAN.key) {
            var sehriOn by remember { mutableStateOf(RamadanMode.isSehriReminderOn(context)) }
            var iftarOn by remember { mutableStateOf(RamadanMode.isIftarReminderOn(context)) }
            var minutes by remember { mutableIntStateOf(RamadanMode.sehriMinutesBefore(context)) }
            val daysLeft = remember(settings) {
                HijriDates.daysUntilRamadan(HijriDates.todayEpochDay(), HijriDates.adjustment(context))
            }
            SectionCard(
                SettingsSection.RAMADAN,
                when {
                    daysLeft == 0L -> tr("🌙 رمضان المبارک جاری ہے", "🌙 It is Ramadan")
                    en -> "Ramadan in $daysLeft days — the reminders start by themselves"
                    else -> "رمضان آنے میں $daysLeft دن — یاد دہانیاں خود شروع ہوں گی"
                }
            ) {
                ToggleRow(tr("سحری کی یاد دہانی", "Sehri reminder"), tr("سحری ختم ہونے سے پہلے", "Before sehri ends"), sehriOn, SettingsSection.RAMADAN.light, "sc_sehri") {
                    sehriOn = it; RamadanMode.setSehriReminder(context, it)
                }
                if (sehriOn) Label(tr("کتنے منٹ پہلے؟", "How many minutes before?"))
                if (sehriOn) RtlIfUrdu {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RamadanMode.SEHRI_MINUTE_OPTIONS.forEach { m ->
                            Pill(tr("$m منٹ", "$m min"), m == minutes, SettingsSection.RAMADAN.light, "sc_sehri_$m") {
                                minutes = m; RamadanMode.setSehriMinutes(context, m)
                            }
                        }
                    }
                }
                ToggleRow(tr("افطار کی اطلاع", "Iftar notification"), tr("مغرب کے وقت، دعا کے ساتھ", "At Maghrib, with the dua"), iftarOn, SettingsSection.RAMADAN.light, "sc_iftar") {
                    iftarOn = it; RamadanMode.setIftarReminder(context, it)
                }
            }
        }

        // ── Hijri date ──
        item(key = SettingsSection.CALENDAR.key) {
            var adjust by remember { mutableIntStateOf(HijriDates.adjustment(context)) }
            val today = remember(adjust, en) { HijriDates.format(HijriDates.fromEpochDay(HijriDates.todayEpochDay(), adjust), en) }
            SectionCard(SettingsSection.CALENDAR, tr("آج: $today", "Today: $today")) {
                Label(tr("چاند کے مطابق تاریخ درست کریں", "Adjust to the moon sighting"))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (v in -2..2) {
                        Pill(if (v > 0) "+$v" else "$v", v == adjust, SettingsSection.CALENDAR.light, "sc_hijri_$v") {
                            HijriDates.setAdjustment(context, v)
                            DailyReminderScheduler.scheduleAll(context) // Ramadan reminders + widget follow the date
                            adjust = v
                        }
                    }
                }
                ActionButton(tr("📅 اسلامی کیلنڈر کھولیں", "📅 Open the Hijri calendar"), SettingsSection.CALENDAR.light, "sc_open_calendar") {
                    onOpenRoute(Screen.HijriCalendar.route)
                }
            }
        }

        // ── language & text ──
        item(key = SettingsSection.DISPLAY.key) {
            SectionCard(SettingsSection.DISPLAY, tr("ایپ کی زبان، لکھائی کا سائز، رات کا موڈ", "App language, text size, night mode")) {
                Label(tr("ایپ کی زبان", "App language"))
                RtlIfUrdu {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("اردو", settings.uiLanguage != "en", SettingsSection.DISPLAY.light, "sc_lang_ur") { settingsManager.setUiLanguage("ur") }
                    Pill("English", settings.uiLanguage == "en", SettingsSection.DISPLAY.light, "sc_lang_en") { settingsManager.setUiLanguage("en") }
                }
                }
                Label(tr("لکھائی کا سائز", "Text size"))
                RtlIfUrdu {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TEXT_SCALE_OPTIONS.forEach { (scale, label) ->
                        Pill(textScaleLabel(label, en), kotlin.math.abs(settings.textScale - scale) < 0.01f, SettingsSection.DISPLAY.light, "sc_scale_$scale") {
                            settingsManager.setTextScale(scale)
                        }
                    }
                }
                }
                ToggleRow(
                    tr("آٹو نائٹ موڈ", "Auto night mode"),
                    tr("شام 7 سے صبح 6 بجے تک ڈارک تھیم", "Dark theme from 7 pm to 6 am"),
                    settings.autoNightMode, SettingsSection.DISPLAY.light, "sc_auto_night"
                ) { settingsManager.setAutoNightMode(it) }
                ActionButton(tr("🎨 تھیم اور رنگ", "🎨 Themes and colours"), SettingsSection.DISPLAY.light, "sc_open_theme") {
                    onOpenRoute(Screen.Theme.route)
                }
            }
        }

        // ── widget ──
        item(key = SettingsSection.WIDGET.key) {
            SectionCard(SettingsSection.WIDGET, tr("ہوم اسکرین پر اگلی نماز اور آج کی آیت", "Next prayer and ayah of the day on your home screen")) {
                SText(
                    tr("اگلی نماز کی الٹی گنتی، اسلامی تاریخ، شہر اور آج کی آیت — ہر نماز کے بعد خود بدلتا ہے",
                        "Countdown to the next prayer, Hijri date, city and ayah of the day — updates itself after every prayer"),
                    12, Muted, modifier = Modifier.fillMaxWidth()
                )
                ActionButton(tr("➕ ویجٹ ہوم اسکرین پر لگائیں", "➕ Add the widget to the home screen"), SettingsSection.WIDGET.light, "sc_add_widget") {
                    val manager = AppWidgetManager.getInstance(context)
                    val asked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                        manager.isRequestPinAppWidgetSupported &&
                        manager.requestPinAppWidget(ComponentName(context, PrayerAyahWidget::class.java), null, null)
                    if (!asked) {
                        Toast.makeText(
                            context,
                            if (en) "Long-press the home screen → Widgets → Quran & Tafsir"
                            else "ہوم اسکرین کو دبا کر رکھیں → Widgets → Quran & Tafsir",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        // ── tools ──
        item(key = SettingsSection.TOOLS.key) {
            SectionCard(SettingsSection.TOOLS, tr("قضا، تسبیح کی تاریخ، بیک اپ اور ابتدائی ترتیب", "Qaza, tasbeeh history, backup and first-time setup")) {
                // Mushaf PDF (feature #33): downloaded once instead of being inside the app
                val pdf by com.example.data.local.MushafPdfStore.progress.collectAsState()
                val pdfReady = remember(pdf) { com.example.data.local.MushafPdfStore.isReady(context) }
                ActionButton(
                    when {
                        pdfReady -> tr("📖 مصحف PDF فون میں محفوظ ہے ✓", "📖 Mushaf PDF is saved on the phone ✓")
                        pdf.running -> tr("📖 مصحف PDF ڈاؤن لوڈ ہو رہا ہے: ${pdf.percent}%", "📖 Downloading Mushaf PDF: ${pdf.percent}%")
                        pdf.failed -> tr("⚠ ڈاؤن لوڈ نہیں ہو سکا — دوبارہ کوشش کریں", "⚠ Download failed — try again")
                        else -> tr("⬇ مصحف PDF ڈاؤن لوڈ کریں (15 MB، ایک بار)", "⬇ Download the Mushaf PDF (15 MB, once)")
                    },
                    SettingsSection.TOOLS.light,
                    "sc_mushaf_pdf"
                ) {
                    if (!pdfReady && !pdf.running) {
                        scope.launch { com.example.data.local.MushafPdfStore.ensureDownloaded(context) }
                    }
                }
                RtlIfUrdu { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolTile(tr("🕌 قضا نمازیں", "🕌 Qaza"), Color(0xFF9F1239), Modifier.weight(1f), "sc_tool_qaza") { onOpenRoute(Screen.Qaza.route) }
                    ToolTile(tr("📊 تسبیح کی تاریخ", "📊 Tasbeeh history"), Color(0xFF0F766E), Modifier.weight(1f), "sc_tool_tasbeeh") { showTasbeehHistory = true }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolTile(tr("💾 بیک اپ / بحالی", "💾 Backup / restore"), Color(0xFF1D4ED8), Modifier.weight(1f), "sc_tool_backup") { showBackup = true }
                    ToolTile(tr("🚀 ابتدائی ترتیب دوبارہ", "🚀 Run first-time setup"), Color(0xFFB45309), Modifier.weight(1f), "sc_tool_onboarding") {
                        OnboardingState.reset(context)
                        (context as? Activity)?.recreate()
                    }
                }
                } }
            }
        }
        item(key = "bottom") { Spacer(Modifier.navigationBarsPadding()) }
    }
    }

    if (showBackup) BackupDialog(onDismiss = { showBackup = false })
    if (showTasbeehHistory) {
        TasbeehHistoryDialog(
            dhikrLabels = remember { DHIKR_PRESETS.associate { it.english to it.arabic } },
            onDismiss = { showTasbeehHistory = false }
        )
    }
}

// ── building blocks ────────────────────────────────────────────────────────────

/** Urdu rows read right-to-left: the first option sits on the right (numbers keep their order). */
@Composable
private fun RtlIfUrdu(content: @Composable () -> Unit) {
    val dir = if (isEnglishUi()) androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.unit.LayoutDirection.Rtl
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides dir, content = content)
}

@Composable
private fun SectionCard(section: SettingsSection, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    val en = isEnglishUi()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, section.light.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("section_${section.key}")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(section.dark, section.light)))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).background(Color.White.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(section.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    SText(if (en) section.titleEn else section.titleUr, 17, Color.White, bold = true)
                    SText(subtitle, 11, Color.White.copy(alpha = 0.88f), maxLines = 2)
                }
            }
            // 36 dp touch areas instead of the default 48 dp: no empty bands between rows
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 36.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    sub: String,
    checked: Boolean,
    accent: Color,
    tag: String,
    onChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = accent),
            modifier = Modifier.testTag(tag)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            SText(title, 15, Ink, bold = true)
            SText(sub, 11, Muted, maxLines = 2)
        }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, accent: Color, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (selected) 1f else 0.4f)),
        modifier = Modifier.testTag(tag)
    ) {
        SText(
            text, 13, if (selected) Color.White else Ink, bold = selected, maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ActionButton(text: String, accent: Color, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        SText(text, 14, accent, bold = true, center = true, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
    }
}

@Composable
private fun ToolTile(text: String, color: Color, modifier: Modifier, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = modifier.height(64.dp).testTag(tag)
    ) {
        Box(
            modifier = Modifier.background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.72f)))),
            contentAlignment = Alignment.Center
        ) {
            SText(text, 14, Color.White, bold = true, center = true, maxLines = 2, modifier = Modifier.padding(horizontal = 6.dp))
        }
    }
}

@Composable
private fun Label(text: String) {
    SText(text, 13, Muted, bold = true, modifier = Modifier.fillMaxWidth())
}

/** Urdu: Nastaleeq, right-to-left; English: normal font, left-to-right. */
@Composable
private fun SText(
    text: String,
    size: Int,
    color: Color,
    bold: Boolean = false,
    center: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    val rtl = text.hasRtlScript()
    Text(
        text = text,
        modifier = modifier,
        fontFamily = if (rtl) JameelNooriNastaleeqFontFamily else null,
        fontSize = size.sp,
        lineHeight = (size * if (rtl) 1.5f else 1.25f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        maxLines = maxLines,
        textAlign = when {
            center -> TextAlign.Center
            rtl -> TextAlign.Right
            else -> TextAlign.Start
        },
        style = TextStyle(textDirection = if (rtl) TextDirection.Rtl else TextDirection.Ltr)
    )
}
