package com.example

import android.app.Application
import com.example.data.local.QuranOfflineDataLoader
import com.example.ui.screens.MushafPdfEdition
import com.example.ui.screens.openBundledMadinahPdf
import com.example.util.QuranWordByWordEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class QuranApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Kept as a field: SharedPreferences holds listeners weakly. Any change on the prayer screen
    // (city, GPS fix, method, Hanafi/Shafi'i, a bell toggle) re-schedules the reminders.
    // Debounced: one GPS fix writes ~6 keys at once; re-schedule once, 0.8 s after the last change.
    @Volatile private var rescheduleJob: kotlinx.coroutines.Job? = null
    private val prayerPrefsListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            rescheduleJob?.cancel()
            rescheduleJob = appScope.launch {
                kotlinx.coroutines.delay(800)
                com.example.notifications.PrayerAlarmScheduler.scheduleAll(this@QuranApp)
                com.example.notifications.DailyReminderScheduler.scheduleAll(this@QuranApp)
            }
        }

    override fun onCreate() {
        super.onCreate()
        // Must run before the settings are first loaded (it tells a fresh install from an update)
        com.example.data.local.OnboardingState.init(this)
        // Pre-initialize offline Quran dataset for instant access across the entire app
        QuranOfflineDataLoader.init(this)
        QuranWordByWordEngine.init(this)
        com.example.data.local.TafsirJsonStore.init(this)
        com.example.audio.AudioCache.init(this)
        com.example.data.local.TafsirDiskCache.init(this)
        com.example.util.NetworkMonitor.init(this)
        // Notification channels stay on the main thread (a few ms): an alarm or the playback
        // service can post right after a cold start, and a missing channel drops the notification
        com.example.notifications.AppNotificationChannels.createAll(this)
        com.example.audio.RecitationPlaybackService.createChannel(this)

        // Startup speed: everything below runs off the main thread, so the first screen draws sooner
        appScope.launch {
            // Ruku / hizb markers (small JSON; markers simply appear once it is read)
            com.example.data.local.QuranDivisions.init(this@QuranApp)
            // Identity sent with every Gemini API call, so the API key can be restricted to this app only
            com.example.data.remote.IslamicAgentService.initAndroidIdentity(this@QuranApp)
            // Reminder alarms (re-scheduled automatically when prayer settings change)
            com.example.notifications.PrayerAlarmScheduler.scheduleAll(this@QuranApp)
            com.example.notifications.DailyReminderScheduler.scheduleAll(this@QuranApp)
        }
        getSharedPreferences(com.example.notifications.PrayerAlarmScheduler.PREFS, MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(prayerPrefsListener)

        // Pre-warm frequently read Surahs and the 620-page Mushaf PDF in background for 0ms startup & navigation.
        // Waits until the first screen is drawn: on slower phones this work competed with it for CPU and disk.
        appScope.launch {
            kotlinx.coroutines.delay(2_500)
            try {
                File(filesDir, "quran_mushaf_classic_v1.pdf").delete()
                File(filesDir, "quran_mushaf_classic_v1.pdf.tmp").delete()
            } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranApp", e) }
            val prioritySurahs = intArrayOf(1, 2, 18, 36, 55, 56, 67, 78, 112, 113, 114)
            for (surahNum in prioritySurahs) {
                try {
                    QuranOfflineDataLoader.getAyahsForSurah(surahNum)
                    QuranWordByWordEngine.preloadSurahWbw(surahNum)
                } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranApp", e) }
            }
            // Pre-warm default Surah 1 Ayah 1 Tafseer in memory cache so opening the Tafseer tab is 0ms instant
            try {
                val fatihaFirst = QuranOfflineDataLoader.peekCachedAyah(1, 1)
                com.example.data.dataset.TafsirDataset.buildCompleteDirectScholarTafsir(
                    surahNumber = 1,
                    ayahNumber = 1,
                    scholar = com.example.data.model.ScholarType.IBN_KATHIR,
                    language = "Urdu",
                    apiOrCuratedText = com.example.data.dataset.TafsirDataset.getCuratedUrduTafsir(
                        1,
                        1,
                        com.example.data.model.ScholarType.IBN_KATHIR
                    ),
                    arabicText = fatihaFirst?.textArabic.orEmpty(),
                    translationUrdu = fatihaFirst?.translationUrdu.orEmpty(),
                    translationEn = fatihaFirst?.translation.orEmpty()
                )
            } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranApp", e) }
            if (com.example.data.local.MushafPdfStore.isReady(this@QuranApp) ||
                com.example.data.local.MushafPdfStore.hasBundledCopy(this@QuranApp)
            ) {
                openBundledMadinahPdf(this@QuranApp, MushafPdfEdition.MOBILE_INDEX_620)
            } else {
                // Not on the phone yet (fresh install): fetch it on Wi-Fi only, never on mobile data
                com.example.data.local.MushafPdfStore.prefetchIfUnmetered(this@QuranApp)
            }
            // Pre-warm only the first Mushaf pages. The other Surahs load on demand when opened —
            // parsing all 114 at every launch cost memory and battery for data most users never open.
            for (p in 1..5) {
                try {
                    QuranOfflineDataLoader.getAyahsForPage(p)
                } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranApp", e) }
            }
        }
    }
}
