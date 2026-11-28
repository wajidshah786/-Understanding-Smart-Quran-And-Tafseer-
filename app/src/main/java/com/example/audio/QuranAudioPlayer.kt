package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ReciterInfo(
    val id: String,
    val nameEnglish: String,
    val nameArabic: String,
    val nameUrdu: String = "",
    val styleBadge: String = "Murattal",
    val bitrate: Int = 128,
    val everyAyahFolder: String = "Alafasy_128kbps"
)

val AVAILABLE_RECITERS = listOf(
    ReciterInfo(
        id = "ar.alafasy",
        nameEnglish = "Mishary Rashid Alafasy",
        nameArabic = "مشاري راشد العفاسي",
        nameUrdu = "قاری مشاری راشد العفاسی",
        styleBadge = "Murattal • مرتل",
        bitrate = 128,
        everyAyahFolder = "Alafasy_128kbps"
    ),
    ReciterInfo(
        id = "ar.abdurrahmaansudais",
        nameEnglish = "Abdur-Rahman As-Sudais",
        nameArabic = "عبدالرحمن السديس",
        nameUrdu = "قاری عبدالرحمٰن السدیس",
        styleBadge = "Imam Haram • امامِ حرم",
        bitrate = 192,
        everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps"
    ),
    ReciterInfo(
        id = "ar.abdulbasitmurattal",
        nameEnglish = "Abdul Basit (Murattal)",
        nameArabic = "عبد الباسط عبد الصمد",
        nameUrdu = "قاری عبدالباسط عبدالصمد (مرتل)",
        styleBadge = "Classic • کلاسک مرتل",
        bitrate = 192,
        everyAyahFolder = "Abdul_Basit_Murattal_192kbps"
    ),
    ReciterInfo(
        id = "ar.abdulsamad",
        nameEnglish = "Abdul Basit (Mujawwad)",
        nameArabic = "عبد الباسط - مجود",
        nameUrdu = "قاری عبدالباسط (مجود)",
        styleBadge = "Mujawwad • مجود",
        bitrate = 64,
        everyAyahFolder = "Abdul_Basit_Mujawwad_128kbps"
    ),
    ReciterInfo(
        id = "ar.mahermuaiqly",
        nameEnglish = "Maher Al-Muaiqly",
        nameArabic = "ماهر المعيقلي",
        nameUrdu = "قاری ماہر المعیقلی",
        styleBadge = "Imam Haram • امامِ حرم",
        bitrate = 128,
        everyAyahFolder = "MaherAlMuaiqly128kbps"
    ),
    ReciterInfo(
        id = "ar.saoodshuraym",
        nameEnglish = "Saud Ash-Shuraim",
        nameArabic = "سعود الشريم",
        nameUrdu = "قاری سعود الشریم",
        styleBadge = "Haramain • حرمین",
        bitrate = 64,
        everyAyahFolder = "Saood_ash-Shuraym_128kbps"
    ),
    ReciterInfo(
        id = "ar.husary",
        nameEnglish = "Mahmoud Khalil Al-Husary",
        nameArabic = "محمود خليل الحصري",
        nameUrdu = "قاری محمود خلیل الحصری",
        styleBadge = "Tajweed Master • معلم تجوید",
        bitrate = 128,
        everyAyahFolder = "Husary_128kbps"
    ),
    ReciterInfo(
        id = "ar.minshawi",
        nameEnglish = "Mohamed Siddiq Al-Minshawi",
        nameArabic = "محمد صديق المنشاوي",
        nameUrdu = "قاری محمد صدیق المنشاوی",
        styleBadge = "Soulful • روح پرور",
        bitrate = 128,
        everyAyahFolder = "Minshawy_Murattal_128kbps"
    ),
    ReciterInfo(
        id = "ar.shaatree",
        nameEnglish = "Abu Bakr Ash-Shatri",
        nameArabic = "أبو بكر الشاطري",
        nameUrdu = "قاری ابوبکر الشاطری",
        styleBadge = "Melodic • خوش الحان",
        bitrate = 128,
        everyAyahFolder = "Abu_Bakr_Ash-Shaatree_128kbps"
    ),
    ReciterInfo(
        id = "ar.ahmedajamy",
        nameEnglish = "Ahmed ibn Ali Al-Ajmi",
        nameArabic = "أحمد بن علي العجمي",
        nameUrdu = "قاری احمد بن علی العجمی",
        styleBadge = "Hadr • حدر",
        bitrate = 128,
        everyAyahFolder = "ahmed_ibn_ali_al_ajamy_128kbps"
    ),
    ReciterInfo(
        id = "ar.hudhaify",
        nameEnglish = "Ali Al-Hudhaify",
        nameArabic = "علي بن عبدالرحمن الحذيفي",
        nameUrdu = "قاری علی الحذیفی (مسجد نبوی)",
        styleBadge = "Madinah • مسجدِ نبوی",
        bitrate = 128,
        everyAyahFolder = "Hudhaify_128kbps"
    ),
    ReciterInfo(
        id = "ar.muhammadayyoub",
        nameEnglish = "Muhammad Ayyub",
        nameArabic = "محمد أيوب",
        nameUrdu = "قاری محمد ایوب (مسجد نبوی)",
        styleBadge = "Madinah • مدینہ منورہ",
        bitrate = 128,
        everyAyahFolder = "Muhammad_Ayyoub_128kbps"
    ),
    ReciterInfo(
        id = "ar.aymanswoaid",
        nameEnglish = "Dr. Ayman Suwayd (Tajweed Teacher)",
        nameArabic = "أپمن سويد - معلم التجويد",
        nameUrdu = "شیخ ڈاکٹر ایمن سوید (معلم تجوید)",
        styleBadge = "Muallim • واضح مخرج",
        bitrate = 64,
        everyAyahFolder = "Ayman_Sowaid_64kbps"
    ),
    ReciterInfo(
        id = "ar.minshawimuallim",
        nameEnglish = "Al-Minshawi (Muallim & Kids)",
        nameArabic = "محمد صديق المنشاوي - المصحف المعلم",
        nameUrdu = "قاری منشاوی (استاد و بچوں کی دہرائی)",
        styleBadge = "Kids Teacher • استاد شاگرد",
        bitrate = 128,
        everyAyahFolder = "Minshawy_Teacher_128kbps"
    ),
    ReciterInfo(
        id = "ar.husarymuallim",
        nameEnglish = "Al-Husary (Muallim Word Clarity)",
        nameArabic = "محمود خليل الحصري - المعلم",
        nameUrdu = "قاری حصری (مصحف المعلم • واضح الفاظ)",
        styleBadge = "Muallim • آیت بہ آیت، ٹھہر ٹھہر کر",
        bitrate = 128,
        everyAyahFolder = "Husary_Muallim_128kbps"
    ),
    ReciterInfo(
        id = "ar.ghamadi",
        nameEnglish = "Saad Al-Ghamdi",
        nameArabic = "سعد الغامدي",
        nameUrdu = "قاری سعد الغامدی (صاف اور دلکش آواز)",
        styleBadge = "Crystal Clear • صاف آواز",
        bitrate = 64,
        everyAyahFolder = "Ghamadi_40kbps"
    ),
    ReciterInfo(
        id = "ar.yasserdussary",
        nameEnglish = "Yasser Al-Dosari",
        nameArabic = "ياسر الدوسري",
        nameUrdu = "قاری یاسر الدوسری (امامِ حرم)",
        styleBadge = "Haramain • امامِ حرم",
        bitrate = 128,
        everyAyahFolder = "Yasser_Ad-Dussary_128kbps"
    ),
    ReciterInfo(
        id = "ar.hanirifai",
        nameEnglish = "Hani ar-Rifai",
        nameArabic = "Hani ar-Rifai",
        nameUrdu = "قاری ہانی الرفاعی",
        styleBadge = "Murattal",
        bitrate = 128,
        everyAyahFolder = "Hani_Rifai_192kbps"
    ),
    ReciterInfo(
        id = "ar.minshawimujawwad",
        nameEnglish = "Mohamed Siddiq al-Minshawi (Mujawwad)",
        nameArabic = "Mohamed Siddiq al-Minshawi (Mujawwad)",
        nameUrdu = "قاری منشاوی (مجود)",
        styleBadge = "Mujawwad",
        bitrate = 128,
        everyAyahFolder = "Minshawy_Mujawwad_192kbps"
    ),
    ReciterInfo(
        id = "ar.tablawi",
        nameEnglish = "Mohamed al-Tablawi",
        nameArabic = "Mohamed al-Tablawi",
        nameUrdu = "قاری محمد الطبلاوی",
        styleBadge = "Murattal",
        bitrate = 128,
        everyAyahFolder = "Mohammad_al_Tablaway_128kbps"
    ),
    ReciterInfo(
        id = "ur.khan",
        nameEnglish = "Shamshad Ali Khan - Urdu Translation Audio",
        nameArabic = "الترجمة الأردية الصوتية",
        nameUrdu = "اردو ترجمہ آڈیو (شمشاد علی خان)",
        styleBadge = "Urdu Audio • اردو ترجمہ",
        bitrate = 64,
        everyAyahFolder = "translations/urdu_shamshad_ali_khan_46kbps" // EveryAyah keeps translations under data/translations/
    ),
    ReciterInfo(
        id = "ur.farhathashmi",
        nameEnglish = "Dr. Farhat Hashmi - Urdu Translation Audio",
        nameArabic = "الترجمة الأردية الصوتية",
        nameUrdu = "اردو ترجمہ آڈیو (ڈاکٹر فرحت ہاشمی)",
        styleBadge = "Urdu Audio • اردو ترجمہ",
        bitrate = 64,
        everyAyahFolder = "translations/urdu_farhat_hashmi"
    )
)

/**
 * Standard verse counts for all 114 Surahs of the Holy Quran (6,236 total verses).
 * Used to accurately calculate global Ayah numbers (1..6236) for CDN playback.
 */
private val SURAH_VERSE_COUNTS = intArrayOf(
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109,
    123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
    34, 30, 73, 54, 45, 83, 182, 88, 75, 85,
    54, 53, 89, 59, 37, 35, 38, 29, 18, 45,
    60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
    14, 11, 11, 18, 12, 12, 30, 52, 52, 44,
    28, 28, 20, 56, 40, 31, 50, 40, 46, 42,
    29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
    15, 21, 11, 8, 8, 19, 5, 8, 8, 11,
    11, 8, 3, 9, 5, 4, 7, 3, 6, 3,
    5, 4, 5, 6
)

private val SURAH_NAMES_EN = arrayOf(
    "Al-Fatihah", "Al-Baqarah", "Ali 'Imran", "An-Nisa", "Al-Ma'idah", "Al-An'am", "Al-A'raf", "Al-Anfal", "At-Tawbah", "Yunus",
    "Hud", "Yusuf", "Ar-Ra'd", "Ibrahim", "Al-Hijr", "An-Nahl", "Al-Isra", "Al-Kahf", "Maryam", "Ta-Ha",
    "Al-Anbiya", "Al-Hajj", "Al-Mu'minun", "An-Nur", "Al-Furqan", "Ash-Shu'ara", "An-Naml", "Al-Qasas", "Al-'Ankabut", "Ar-Rum",
    "Luqman", "As-Sajdah", "Al-Ahzab", "Saba", "Fatir", "Ya-Sin", "As-Saffat", "Sad", "Az-Zumar", "Ghafir",
    "Fussilat", "Ash-Shura", "Az-Zukhruf", "Ad-Dukhan", "Al-Jathiyah", "Al-Ahqaf", "Muhammad", "Al-Fath", "Al-Hujurat", "Qaf",
    "Adh-Dhariyat", "At-Tur", "An-Najm", "Al-Qamar", "Ar-Rahman", "Al-Waqi'ah", "Al-Hadid", "Al-Mujadila", "Al-Hashr", "Al-Mumtahanah",
    "As-Saff", "Al-Jumu'ah", "Al-Munafiqun", "At-Taghabun", "At-Talaq", "At-Tahrim", "Al-Mulk", "Al-Qalam", "Al-Haqqah", "Al-Ma'arij",
    "Nuh", "Al-Jinn", "Al-Muzzammil", "Al-Muddaththir", "Al-Qiyamah", "Al-Insan", "Al-Mursalat", "An-Naba", "An-Nazi'at", "'Abasa",
    "At-Takwir", "Al-Infitar", "Al-Mutaffifin", "Al-Inshiqaq", "Al-Buruj", "At-Tariq", "Al-A'la", "Al-Ghashiyah", "Al-Fajr", "Al-Balad",
    "Ash-Shams", "Al-Layl", "Ad-Duhaa", "Ash-Sharh", "At-Tin", "Al-'Alaq", "Al-Qadr", "Al-Bayyinah", "Az-Zalzalah", "Al-'Adiyat",
    "Al-Qari'ah", "At-Takathur", "Al-'Asr", "Al-Humazah", "Al-Fil", "Quraysh", "Al-Ma'un", "Al-Kawthar", "Al-Kafirun", "An-Nasr",
    "Al-Masad", "Al-Ikhlas", "Al-Falaq", "An-Nas"
)

private val SURAH_NAMES_AR = arrayOf(
    "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال", "التوبة", "يونس",
    "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف", "مريم", "طه",
    "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم",
    "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
    "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
    "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
    "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
    "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
    "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
    "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
    "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
    "المسد", "الإخلاص", "الفلق", "الناس"
)

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val currentSurah: Int = -1,
    val currentAyah: Int = -1,
    val totalAyahsInSurah: Int = 7,
    val currentSurahNameEn: String = "Al-Fatihah",
    val currentSurahNameAr: String = "الفاتحة",
    val isFullSurahMode: Boolean = true,
    val surahProgressFraction: Float = 0f,
    val isBuffering: Boolean = false,
    val reciterId: String = "ar.alafasy",
    val reciterName: String = "Mishary Rashid Alafasy",
    val reciterNameUrdu: String = "قاری مشاری راشد العفاسی",
    val reciterStyleBadge: String = "Murattal • مرتل",
    val repeatMode: Int = 1, // 1 = once, 2 = 2x, 3 = 3x, 5 = 5x, -1 = infinite loop
    val currentRepeatCount: Int = 0,
    val playbackSpeed: Float = 1.0f, // 0.75f, 1.0f, 1.25f, 1.5f
    val autoAdvance: Boolean = true,
    val currentPositionMs: Int = 0,
    val durationMs: Int = 0,
    val progressFraction: Float = 0f,
    val rangeStartAyah: Int? = null,
    val rangeEndAyah: Int? = null,
    val errorMessage: String? = null,
    /** After each Arabic ayah, play its Urdu translation (Shamshad Ali Khan) before moving on. */
    val urduAfterArabic: Boolean = false,
    /** True while the Urdu translation of the current ayah is playing (the qari stays selected). */
    val isPlayingTranslation: Boolean = false
)

/** Voice used for the "Arabic + Urdu" mode. */
const val URDU_TRANSLATION_RECITER_ID = "ur.khan"

/** Urdu translation "reciters" — the Arabic + Urdu mode is not applied on top of these. */
fun isUrduTranslationReciter(reciterId: String): Boolean = reciterId.startsWith("ur.")

class QuranAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE)
    private val playerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var progressJob: Job? = null

    private var mediaPlayer: MediaPlayer? = null
    private var onAyahCompletedListener: ((Int, Int) -> Unit)? = null

    private val initialReciterId = prefs.getString("reciter_id", "ar.alafasy") ?: "ar.alafasy"
    private val initialReciter = AVAILABLE_RECITERS.find { it.id == initialReciterId } ?: AVAILABLE_RECITERS.first()
    private val initialRepeatMode = prefs.getInt("repeat_mode", 1)
    private val initialAutoAdvance = prefs.getBoolean("auto_advance", true)
    private val initialSpeed = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f)

    private val _playbackState = MutableStateFlow(
        AudioPlaybackState(
            reciterId = initialReciter.id,
            reciterName = initialReciter.nameEnglish,
            reciterNameUrdu = initialReciter.nameUrdu,
            reciterStyleBadge = initialReciter.styleBadge,
            repeatMode = initialRepeatMode,
            playbackSpeed = initialSpeed,
            autoAdvance = initialAutoAdvance,
            urduAfterArabic = prefs.getBoolean("urdu_after_arabic", false)
        )
    )
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    private var lastAudioUrl: String = ""
    private var lastSurahNumber: Int = -1
    private var lastAyahNumber: Int = -1
    private var usedFallbackUrl: Boolean = false

    fun setOnAyahCompletedListener(listener: (surahNumber: Int, ayahNumber: Int) -> Unit) {
        onAyahCompletedListener = listener
    }

    fun getVerseCountForSurah(surahNumber: Int): Int {
        if (surahNumber !in 1..114) return 7
        return SURAH_VERSE_COUNTS[surahNumber - 1]
    }

    fun getSurahNameEn(surahNumber: Int): String {
        if (surahNumber !in 1..114) return "Al-Fatihah"
        return SURAH_NAMES_EN[surahNumber - 1]
    }

    fun getSurahNameAr(surahNumber: Int): String {
        if (surahNumber !in 1..114) return "الفاتحة"
        return SURAH_NAMES_AR[surahNumber - 1]
    }

    fun calculateGlobalAyahNumber(surahNumber: Int, ayahNumber: Int): Int {
        val safeSurah = surahNumber.coerceIn(1, 114)
        var offset = 0
        for (i in 0 until (safeSurah - 1)) {
            offset += SURAH_VERSE_COUNTS[i]
        }
        val maxAyah = SURAH_VERSE_COUNTS[safeSurah - 1]
        return (offset + ayahNumber.coerceIn(1, maxAyah)).coerceIn(1, 6236)
    }

    fun setReciter(reciterId: String) {
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId } ?: AVAILABLE_RECITERS.first()
        prefs.edit().putString("reciter_id", reciter.id).apply()
        val wasPlayingOrPaused = _playbackState.value.isPlaying || _playbackState.value.isBuffering || _playbackState.value.isPaused
        _playbackState.value = _playbackState.value.copy(
            reciterId = reciter.id,
            reciterName = reciter.nameEnglish,
            reciterNameUrdu = reciter.nameUrdu,
            reciterStyleBadge = reciter.styleBadge,
            errorMessage = null
        )
        if (wasPlayingOrPaused && lastSurahNumber > 0 && lastAyahNumber > 0) {
            playAyah(lastSurahNumber, lastAyahNumber, lastAudioUrl, reciter.id)
        }
    }

    fun cycleReciter() {
        val currentIdx = AVAILABLE_RECITERS.indexOfFirst { it.id == _playbackState.value.reciterId }
        val nextIdx = if (currentIdx in AVAILABLE_RECITERS.indices) {
            (currentIdx + 1) % AVAILABLE_RECITERS.size
        } else 0
        setReciter(AVAILABLE_RECITERS[nextIdx].id)
    }

    fun setRepeatMode(repeatMode: Int) {
        prefs.edit().putInt("repeat_mode", repeatMode).apply()
        _playbackState.value = _playbackState.value.copy(
            repeatMode = repeatMode,
            currentRepeatCount = 0
        )
    }

    fun cycleRepeatMode() {
        val nextMode = when (_playbackState.value.repeatMode) {
            1 -> 3
            3 -> 5
            5 -> -1
            else -> 1
        }
        setRepeatMode(nextMode)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        prefs.edit().putFloat("playback_speed", clamped).apply()
        _playbackState.value = _playbackState.value.copy(playbackSpeed = clamped)
        applyPlaybackSpeedToPlayer(clamped)
    }

    fun cyclePlaybackSpeed() {
        val current = _playbackState.value.playbackSpeed
        val next = when {
            current < 0.9f -> 1.0f
            current < 1.1f -> 1.25f
            current < 1.35f -> 1.5f
            else -> 0.75f
        }
        setPlaybackSpeed(next)
    }

    fun setAutoAdvance(enabled: Boolean) {
        prefs.edit().putBoolean("auto_advance", enabled).apply()
        _playbackState.value = _playbackState.value.copy(autoAdvance = enabled)
    }

    fun toggleAutoAdvance() {
        setAutoAdvance(!_playbackState.value.autoAdvance)
    }

    /** Arabic + Urdu mode: every Arabic ayah is followed by Shamshad Ali Khan's Urdu translation of it. */
    fun setUrduAfterArabic(enabled: Boolean) {
        prefs.edit().putBoolean("urdu_after_arabic", enabled).apply()
        _playbackState.value = _playbackState.value.copy(urduAfterArabic = enabled)
    }

    fun toggleUrduAfterArabic() {
        setUrduAfterArabic(!_playbackState.value.urduAfterArabic)
    }

    /** The qari the user chose (saved), which may differ from the voice that played last. */
    fun selectedReciterId(): String = prefs.getString("reciter_id", null) ?: _playbackState.value.reciterId

    fun setHifzRange(startAyah: Int?, endAyah: Int?) {
        _playbackState.value = _playbackState.value.copy(
            rangeStartAyah = startAyah,
            rangeEndAyah = endAyah
        )
    }

    private fun applyPlaybackSpeedToPlayer(speed: Float) {
        val player = mediaPlayer ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                if (player.isPlaying) {
                    val params = PlaybackParams().setSpeed(speed)
                    player.playbackParams = params
                }
            } catch (e: Exception) {
                Log.w("QuranAudioPlayer", "Unable to apply playback speed: ${e.message}")
            }
        }
    }

    fun playSurahFromStart(surahNumber: Int, startAyah: Int = 1) {
        val clampedSurah = surahNumber.coerceIn(1, 114)
        val maxAyah = getVerseCountForSurah(clampedSurah)
        val clampedAyah = startAyah.coerceIn(1, maxAyah)
        prefs.edit()
            .putBoolean("auto_advance", true)
            .putInt("repeat_mode", 1)
            .apply()
        _playbackState.value = _playbackState.value.copy(
            autoAdvance = true,
            repeatMode = 1,
            currentRepeatCount = 0,
            rangeStartAyah = null,
            rangeEndAyah = null,
            isFullSurahMode = true
        )
        playAyah(
            surahNumber = clampedSurah,
            ayahNumber = clampedAyah,
            audioUrl = "",
            reciterIdOverride = _playbackState.value.reciterId,
            forceEveryAyahFallback = usedFallbackUrl
        )
    }

    fun playSurahContinuous(
        surahNumber: Int,
        startAyah: Int = 1,
        totalAyahsInSurah: Int = 0
    ) {
        playSurahFromStart(surahNumber = surahNumber, startAyah = startAyah)
    }

    fun playNextAyah() {
        val state = _playbackState.value
        val curSurah = if (state.currentSurah > 0) state.currentSurah else (if (lastSurahNumber > 0) lastSurahNumber else 1)
        val curAyah = if (state.currentAyah > 0) state.currentAyah else (if (lastAyahNumber > 0) lastAyahNumber else 1)
        val totalAyahs = getVerseCountForSurah(curSurah)

        val rangeStart = state.rangeStartAyah
        val rangeEnd = state.rangeEndAyah
        if (rangeStart != null && rangeEnd != null && rangeEnd >= rangeStart) {
            val nextInRange = if (curAyah < rangeEnd) curAyah + 1 else rangeStart
            playAyah(curSurah, nextInRange.coerceIn(1, totalAyahs), "", state.reciterId, usedFallbackUrl)
            return
        }

        if (curAyah < totalAyahs) {
            playAyah(curSurah, curAyah + 1, "", state.reciterId, usedFallbackUrl)
        } else if (curSurah < 114) {
            playAyah(curSurah + 1, 1, "", state.reciterId, usedFallbackUrl)
        } else {
            playAyah(1, 1, "", state.reciterId, usedFallbackUrl)
        }
    }

    fun playPreviousAyah() {
        val state = _playbackState.value
        val curSurah = if (state.currentSurah > 0) state.currentSurah else (if (lastSurahNumber > 0) lastSurahNumber else 1)
        val curAyah = if (state.currentAyah > 0) state.currentAyah else (if (lastAyahNumber > 0) lastAyahNumber else 1)

        // If more than 3.5 seconds into the verse, restart current verse
        if (state.currentPositionMs > 3500) {
            seekToFraction(0f)
            return
        }

        if (curAyah > 1) {
            playAyah(curSurah, curAyah - 1, "", state.reciterId, usedFallbackUrl)
        } else if (curSurah > 1) {
            val prevSurah = curSurah - 1
            val prevTotal = getVerseCountForSurah(prevSurah)
            playAyah(prevSurah, prevTotal, "", state.reciterId, usedFallbackUrl)
        } else {
            playAyah(1, 1, "", state.reciterId, usedFallbackUrl)
        }
    }

    fun seekToFraction(fraction: Float) {
        val player = mediaPlayer ?: return
        val dur = _playbackState.value.durationMs
        if (dur > 0) {
            val targetMs = (dur * fraction.coerceIn(0f, 1f)).toInt()
            try {
                player.seekTo(targetMs)
                _playbackState.value = _playbackState.value.copy(
                    currentPositionMs = targetMs,
                    progressFraction = fraction.coerceIn(0f, 1f)
                )
            } catch (e: Exception) {
                Log.w("QuranAudioPlayer", "Seek failed: ${e.message}")
            }
        }
    }

    fun playAyah(
        surahNumber: Int,
        ayahNumber: Int,
        audioUrl: String = "",
        reciterIdOverride: String? = null,
        forceEveryAyahFallback: Boolean = false,
        translationPhase: Boolean = false
    ) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val totalAyahs = getVerseCountForSurah(safeSurah)
        val safeAyah = ayahNumber.coerceIn(1, totalAyahs)

        val currentState = _playbackState.value
        // Toggle pause if the exact same ayah is currently playing and no override was requested
        if (reciterIdOverride == null && !forceEveryAyahFallback &&
            currentState.currentSurah == safeSurah &&
            currentState.currentAyah == safeAyah
        ) {
            if (currentState.isPlaying) {
                pause()
                return
            } else if (currentState.isPaused && mediaPlayer != null) {
                resume()
                return
            }
        }

        val reciterChanged = reciterIdOverride != null && reciterIdOverride != currentState.reciterId
        // The Arabic qari chosen by the user (kept while the Urdu translation plays)
        val arabicReciterId = if (translationPhase) currentState.reciterId else (reciterIdOverride ?: currentState.reciterId)
        lastSurahNumber = safeSurah
        lastAyahNumber = safeAyah
        lastAudioUrl = audioUrl
        usedFallbackUrl = if (reciterChanged) false else forceEveryAyahFallback

        val activeReciterId = reciterIdOverride ?: currentState.reciterId
        val resolvedUrl = if (usedFallbackUrl) {
            resolveEveryAyahUrl(safeSurah, safeAyah, activeReciterId)
        } else {
            resolvePrimaryUrl(safeSurah, safeAyah, audioUrl, activeReciterId)
        }

        stopMediaPlayerInternal()

        val reciter = AVAILABLE_RECITERS.find { it.id == activeReciterId } ?: AVAILABLE_RECITERS.first()
        val surahFraction = (safeAyah.toFloat() / totalAyahs.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        _playbackState.value = _playbackState.value.copy(
            isPlaying = false,
            isPaused = false,
            currentSurah = safeSurah,
            currentAyah = safeAyah,
            totalAyahsInSurah = totalAyahs,
            currentSurahNameEn = getSurahNameEn(safeSurah),
            currentSurahNameAr = getSurahNameAr(safeSurah),
            surahProgressFraction = surahFraction,
            isBuffering = true,
            reciterId = if (translationPhase) currentState.reciterId else reciter.id,
            reciterName = if (translationPhase) currentState.reciterName else reciter.nameEnglish,
            reciterNameUrdu = if (translationPhase) currentState.reciterNameUrdu else reciter.nameUrdu,
            reciterStyleBadge = if (translationPhase) currentState.reciterStyleBadge else reciter.styleBadge,
            isPlayingTranslation = translationPhase,
            currentPositionMs = 0,
            durationMs = 0,
            progressFraction = 0f,
            errorMessage = null
        )

        // Saved copy if this reciter's ayah was played before; otherwise stream and save it in the background
        AudioCache.init(appContext)
        val dataSource = AudioCache.dataSourceFor(resolvedUrl)
        val playingFromDevice = dataSource != resolvedUrl

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(dataSource)
                // Feature #18: keep the CPU awake while reciting with the screen off
                setWakeMode(appContext, android.os.PowerManager.PARTIAL_WAKE_LOCK)
                setOnPreparedListener { mp ->
                    // Continuous play: fetch what comes next now so it starts instantly and offline
                    val wantsUrdu = _playbackState.value.urduAfterArabic && !translationPhase &&
                        !isUrduTranslationReciter(activeReciterId)
                    if (wantsUrdu) {
                        AudioCache.prefetch(resolvePrimaryUrl(safeSurah, safeAyah, "", URDU_TRANSLATION_RECITER_ID))
                    }
                    if (_playbackState.value.autoAdvance && safeAyah < totalAyahs) {
                        AudioCache.prefetch(
                            if (usedFallbackUrl && !translationPhase) resolveEveryAyahUrl(safeSurah, safeAyah + 1, arabicReciterId)
                            else resolvePrimaryUrl(safeSurah, safeAyah + 1, "", arabicReciterId)
                        )
                    }
                    val dur = try { mp.duration.coerceAtLeast(0) } catch (_: Exception) { 0 }
                    mp.start()
                    // Feature #18: foreground service + notification controls, so it keeps playing in the background
                    RecitationPlaybackService.onPlaybackStarted(appContext, this@QuranAudioPlayer)
                    applyPlaybackSpeedToPlayer(_playbackState.value.playbackSpeed)
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = true,
                        isPaused = false,
                        isBuffering = false,
                        durationMs = dur,
                        currentPositionMs = 0,
                        progressFraction = 0f,
                        errorMessage = null
                    )
                    startProgressTracker()
                }
                setOnCompletionListener {
                    stopProgressTracker()
                    val st = _playbackState.value
                    val mode = st.repeatMode
                    val nextCount = st.currentRepeatCount + 1
                    val wantsUrdu = st.urduAfterArabic && !isUrduTranslationReciter(activeReciterId)

                    if (translationPhase) {
                        // The Urdu translation of this ayah has finished: go on with the Arabic qari
                        _playbackState.value = st.copy(isPlayingTranslation = false, currentRepeatCount = 0, progressFraction = 1f)
                        if (mode == -1) {
                            playAyah(safeSurah, safeAyah, "", arabicReciterId, false)
                        } else {
                            continueAfterAyah(safeSurah, safeAyah, totalAyahs, arabicReciterId, false)
                        }
                    } else if (wantsUrdu && (mode == -1 || nextCount >= mode)) {
                        // Arabic (and its repeats) done: now the same ayah in Urdu
                        _playbackState.value = st.copy(currentRepeatCount = 0)
                        playAyah(safeSurah, safeAyah, "", URDU_TRANSLATION_RECITER_ID, false, translationPhase = true)
                    } else if (mode == -1) {
                        // Infinite Hifz Loop for this Ayah
                        playAyah(safeSurah, safeAyah, audioUrl, activeReciterId, usedFallbackUrl)
                    } else if (nextCount < mode) {
                        _playbackState.value = st.copy(currentRepeatCount = nextCount, isBuffering = true)
                        playAyah(safeSurah, safeAyah, audioUrl, activeReciterId, usedFallbackUrl)
                    } else {
                        _playbackState.value = st.copy(
                            currentRepeatCount = 0,
                            progressFraction = 1f
                        )
                        continueAfterAyah(safeSurah, safeAyah, totalAyahs, activeReciterId, usedFallbackUrl)
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e("QuranAudioPlayer", "MediaPlayer error: what=$what extra=$extra url=$resolvedUrl")
                    stopProgressTracker()
                    if (translationPhase) {
                        // Urdu audio of this ayah could not be played: carry on with the Arabic
                        if (playingFromDevice) AudioCache.evict(resolvedUrl)
                        _playbackState.value = _playbackState.value.copy(isPlayingTranslation = false)
                        continueAfterAyah(safeSurah, safeAyah, totalAyahs, arabicReciterId, false)
                    } else if (playingFromDevice) {
                        // The saved file is damaged: delete it and play the same ayah online again
                        AudioCache.evict(resolvedUrl)
                        playAyah(safeSurah, safeAyah, audioUrl, activeReciterId, usedFallbackUrl)
                    } else if (!usedFallbackUrl) {
                        Log.i("QuranAudioPlayer", "Retrying with EveryAyah CDN backup for $safeSurah:$safeAyah")
                        playAyah(
                            surahNumber = safeSurah,
                            ayahNumber = safeAyah,
                            audioUrl = audioUrl,
                            reciterIdOverride = activeReciterId,
                            forceEveryAyahFallback = true
                        )
                    } else if (_playbackState.value.autoAdvance && safeAyah < totalAyahs) {
                        // Do not stall full-Surah playback if a single verse fails on CDN; advance to next verse
                        playAyah(
                            surahNumber = safeSurah,
                            ayahNumber = safeAyah + 1,
                            audioUrl = "",
                            reciterIdOverride = activeReciterId,
                            forceEveryAyahFallback = true
                        )
                    } else {
                        _playbackState.value = _playbackState.value.copy(
                            isPlaying = false,
                            isPaused = false,
                            isBuffering = false,
                            errorMessage = "Audio stream unavailable. Check internet connection."
                        )
                    }
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e("QuranAudioPlayer", "Exception in playAyah", e)
            if (translationPhase) {
                // Never let the Urdu step replace the selected qari: skip it and carry on
                _playbackState.value = _playbackState.value.copy(isPlayingTranslation = false)
                continueAfterAyah(safeSurah, safeAyah, totalAyahs, arabicReciterId, false)
            } else if (!usedFallbackUrl) {
                playAyah(
                    surahNumber = safeSurah,
                    ayahNumber = safeAyah,
                    audioUrl = audioUrl,
                    reciterIdOverride = activeReciterId,
                    forceEveryAyahFallback = true
                )
            } else {
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = false,
                    isPaused = false,
                    isBuffering = false,
                    errorMessage = "Unable to play audio stream."
                )
            }
        }
    }

    /** After an ayah (and its Urdu translation, if on): next ayah, A–B range, next surah, or stop. */
    private fun continueAfterAyah(surah: Int, ayah: Int, totalAyahs: Int, reciterId: String, fallback: Boolean) {
        val st = _playbackState.value
        if (st.autoAdvance) {
            // Check if Hifz A-B Range is active
            val rStart = st.rangeStartAyah
            val rEnd = st.rangeEndAyah
            if (rStart != null && rEnd != null && rEnd >= rStart) {
                val nextInRange = if (ayah < rEnd) ayah + 1 else rStart
                playAyah(surah, nextInRange.coerceIn(1, totalAyahs), "", reciterId, fallback)
            } else if (ayah < totalAyahs) {
                // Advance seamlessly to the next Ayah of the Surah without unmounting the UI
                onAyahCompletedListener?.invoke(surah, ayah)
                playAyah(surah, ayah + 1, "", reciterId, fallback)
            } else {
                // Completed the entire Surah! Continue to next Surah if < 114
                onAyahCompletedListener?.invoke(surah, ayah)
                if (surah < 114) {
                    playAyah(surah + 1, 1, "", reciterId, fallback)
                } else {
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        isPaused = false,
                        isBuffering = false,
                        progressFraction = 1f
                    )
                }
            }
        } else {
            onAyahCompletedListener?.invoke(surah, ayah)
            _playbackState.value = _playbackState.value.copy(
                isPlaying = false,
                isPaused = false,
                isBuffering = false,
                progressFraction = 1f
            )
        }
    }

    /** The exact URL [playAyah] streams/caches for this ayah and reciter (used by the surah downloader). */
    fun ayahUrlFor(surahNumber: Int, ayahNumber: Int, reciterId: String): String =
        resolvePrimaryUrl(surahNumber.coerceIn(1, 114), ayahNumber, "", reciterId)

    private fun resolvePrimaryUrl(
        surahNumber: Int,
        ayahNumber: Int,
        rawUrl: String,
        reciterId: String
    ): String {
        if (reciterId in setOf(
                "ar.aymanswoaid",
                "ar.minshawimuallim",
                "ar.husarymuallim",
                "ar.ghamadi",
                "ar.yasserdussary",
                "ar.hanirifai",
                "ar.minshawimujawwad",
                "ar.tablawi",
                "ur.khan",
                "ur.farhathashmi"
            )
        ) {
            return resolveEveryAyahUrl(surahNumber, ayahNumber, reciterId)
        }
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId } ?: AVAILABLE_RECITERS.first()
        val globalAyah = calculateGlobalAyahNumber(surahNumber, ayahNumber)

        if (rawUrl.isNotBlank() && rawUrl.contains("/ar.alafasy/")) {
            return rawUrl
                .replace("/128/ar.alafasy/", "/${reciter.bitrate}/${reciter.id}/")
                .replace("/64/ar.alafasy/", "/${reciter.bitrate}/${reciter.id}/")
        }
        return "https://cdn.islamic.network/quran/audio/${reciter.bitrate}/${reciter.id}/$globalAyah.mp3"
    }

    private fun resolveEveryAyahUrl(
        surahNumber: Int,
        ayahNumber: Int,
        reciterId: String
    ): String {
        val reciter = AVAILABLE_RECITERS.find { it.id == reciterId } ?: AVAILABLE_RECITERS.first()
        // Locale.US: with an Arabic phone language "%03d" gives Arabic digits and the link breaks
        val sFormatted = String.format(java.util.Locale.US, "%03d", surahNumber.coerceIn(1, 114))
        val aFormatted = String.format(java.util.Locale.US, "%03d", ayahNumber.coerceIn(1, 286))
        return "https://everyayah.com/data/${reciter.everyAyahFolder}/${sFormatted}${aFormatted}.mp3"
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressJob = playerScope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && _playbackState.value.isPlaying) {
                    try {
                        val pos = player.currentPosition.coerceAtLeast(0)
                        val dur = _playbackState.value.durationMs.takeIf { it > 0 }
                            ?: player.duration.coerceAtLeast(1)
                        val frac = if (dur > 0) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                        _playbackState.value = _playbackState.value.copy(
                            currentPositionMs = pos,
                            durationMs = dur,
                            progressFraction = frac
                        )
                    } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranAudioPlayer", e) }
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun pause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                stopProgressTracker()
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = false,
                    isPaused = true,
                    isBuffering = false
                )
            }
        }
    }

    fun resume() {
        val player = mediaPlayer
        if (player != null && _playbackState.value.isPaused) {
            try {
                player.start()
                applyPlaybackSpeedToPlayer(_playbackState.value.playbackSpeed)
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = true,
                    isPaused = false,
                    isBuffering = false
                )
                startProgressTracker()
                return
            } catch (e: Exception) {
                Log.w("QuranAudioPlayer", "Resume failed, restarting verse: ${e.message}")
            }
        }
        if (lastSurahNumber != -1 && lastAyahNumber != -1) {
            playAyah(lastSurahNumber, lastAyahNumber, lastAudioUrl)
        }
    }

    fun togglePlayPause() {
        val st = _playbackState.value
        when {
            st.isPlaying -> pause()
            st.isPaused -> resume()
            lastSurahNumber > 0 && lastAyahNumber > 0 -> playAyah(lastSurahNumber, lastAyahNumber, lastAudioUrl)
            else -> playAyah(1, 1, "")
        }
    }

    private fun stopMediaPlayerInternal() {
        stopProgressTracker()
        try {
            mediaPlayer?.stop()
        } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranAudioPlayer", e) }
        try {
            mediaPlayer?.release()
        } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranAudioPlayer", e) }
        mediaPlayer = null
    }

    fun stop() {
        stopMediaPlayerInternal()
        _playbackState.value = _playbackState.value.copy(
            isPlaying = false,
            isPaused = false,
            currentSurah = -1,
            currentAyah = -1,
            isBuffering = false,
            currentRepeatCount = 0,
            currentPositionMs = 0,
            durationMs = 0,
            progressFraction = 0f,
            errorMessage = null
        )
    }

    fun release() {
        stop()
    }
}
