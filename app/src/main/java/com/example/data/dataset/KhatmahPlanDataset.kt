package com.example.data.dataset

data class KhatmahDayPlan(
    val day: Int,
    val juzNumber: Int,
    val juzNameArabic: String,
    val juzNameTransliteration: String,
    val startSurahNumber: Int,
    val startAyahNumber: Int,
    val startSurahName: String,
    val endSurahNumber: Int,
    val endAyahNumber: Int,
    val endSurahName: String,
    val totalAyahs: Int
)

data class HifzSurahItem(
    val number: Int,
    val englishName: String,
    val arabicName: String,
    val urduName: String,
    val totalAyahs: Int
)

object KhatmahPlanDataset {
    val thirtyDayPlan: List<KhatmahDayPlan> = listOf(
        KhatmahDayPlan(1, 1, "آلم", "Alif-Lam-Mim", 1, 1, "Al-Fatihah", 2, 141, "Al-Baqarah", 148),
        KhatmahDayPlan(2, 2, "سَيَقُولُ", "Sayaqool", 2, 142, "Al-Baqarah", 2, 252, "Al-Baqarah", 111),
        KhatmahDayPlan(3, 3, "تِلْكَ الرُّسُلُ", "Tilkar-Rusul", 2, 253, "Al-Baqarah", 3, 92, "Ali 'Imran", 126),
        KhatmahDayPlan(4, 4, "لَنْ تَنَالُوا", "Lan Tanaloo", 3, 93, "Ali 'Imran", 4, 23, "An-Nisa", 131),
        KhatmahDayPlan(5, 5, "وَالْمُحْصَنَاتُ", "Wal-Muhsanat", 4, 24, "An-Nisa", 4, 147, "An-Nisa", 124),
        KhatmahDayPlan(6, 6, "لَا يُحِبُّ اللَّهُ", "La Yuhibbullah", 4, 148, "An-Nisa", 5, 81, "Al-Ma'idah", 110),
        KhatmahDayPlan(7, 7, "وَإِذَا سَمِعُوا", "Wa Iza Sami'oo", 5, 82, "Al-Ma'idah", 6, 110, "Al-An'am", 149),
        KhatmahDayPlan(8, 8, "وَلَوْ أَنَّنَا", "Wa Lau Annana", 6, 111, "Al-An'am", 7, 87, "Al-A'raf", 142),
        KhatmahDayPlan(9, 9, "قَالَ الْمَلَأُ", "Qalal-Mala'u", 7, 88, "Al-A'raf", 8, 40, "Al-Anfal", 159),
        KhatmahDayPlan(10, 10, "وَاعْلَمُوا", "Wa'lamoo", 8, 41, "Al-Anfal", 9, 92, "At-Tawbah", 127),
        KhatmahDayPlan(11, 11, "يَعْتَذِرُونَ", "Ya'taziroon", 9, 93, "At-Tawbah", 11, 5, "Hud", 151),
        KhatmahDayPlan(12, 12, "وَمَا مِنْ دَابَّةٍ", "Wa Mamin Dabbah", 11, 6, "Hud", 12, 52, "Yusuf", 170),
        KhatmahDayPlan(13, 13, "وَمَا أُبَرِّئُ", "Wa Ma Ubarri'u", 12, 53, "Yusuf", 14, 52, "Ibrahim", 154),
        KhatmahDayPlan(14, 14, "رُبَمَا", "Rubama", 15, 1, "Al-Hijr", 16, 128, "An-Nahl", 227),
        KhatmahDayPlan(15, 15, "سُبْحَانَ الَّذِي", "Subhanallazi", 17, 1, "Al-Isra", 18, 74, "Al-Kahf", 185),
        KhatmahDayPlan(16, 16, "قَالَ أَلَمْ", "Qala Alam", 18, 75, "Al-Kahf", 20, 135, "Taha", 269),
        KhatmahDayPlan(17, 17, "اقْتَرَبَ", "Iqtaraba", 21, 1, "Al-Anbiya", 22, 78, "Al-Hajj", 190),
        KhatmahDayPlan(18, 18, "قَدْ أَفْلَحَ", "Qad Aflaha", 23, 1, "Al-Mu'minoon", 25, 20, "Al-Furqan", 202),
        KhatmahDayPlan(19, 19, "وَقَالَ الَّذِينَ", "Wa Qalallazeena", 25, 21, "Al-Furqan", 27, 55, "An-Naml", 339),
        KhatmahDayPlan(20, 20, "أَمَّنْ خَلَقَ", "Amman Khalaq", 27, 56, "An-Naml", 29, 45, "Al-'Ankaboot", 171),
        KhatmahDayPlan(21, 21, "اتْلُ مَا أُوحِيَ", "Utlu Ma Oohiya", 29, 46, "Al-'Ankaboot", 33, 30, "Al-Ahzab", 178),
        KhatmahDayPlan(22, 22, "وَمَنْ يَقْنُتْ", "Wa Man Yaqnut", 33, 31, "Al-Ahzab", 36, 27, "Yaseen", 169),
        KhatmahDayPlan(23, 23, "وَمَا لِيَ", "Wa Maliya", 36, 28, "Yaseen", 39, 31, "Az-Zumar", 357),
        KhatmahDayPlan(24, 24, "فَمَنْ أَظْلَمُ", "Faman Azlamu", 39, 32, "Az-Zumar", 41, 46, "Fussilat", 175),
        KhatmahDayPlan(25, 25, "إِلَيْهِ يُرَدُّ", "Ilaihi Yuraddu", 41, 47, "Fussilat", 45, 37, "Al-Jathiyah", 246),
        KhatmahDayPlan(26, 26, "حم", "Ha-Meem", 46, 1, "Al-Ahqaf", 51, 30, "Adh-Dhariyat", 195),
        KhatmahDayPlan(27, 27, "قَالَ فَمَا خَطْبُكُمْ", "Qala Fama Khatbukum", 51, 31, "Adh-Dhariyat", 57, 29, "Al-Hadid", 399),
        KhatmahDayPlan(28, 28, "قَدْ سَمِعَ اللَّهُ", "Qad Sami'allah", 58, 1, "Al-Mujadila", 66, 12, "At-Tahrim", 137),
        KhatmahDayPlan(29, 29, "تَبَارَكَ الَّذِي", "Tabarakallazi", 67, 1, "Al-Mulk", 77, 50, "Al-Mursalat", 431),
        KhatmahDayPlan(30, 30, "عَمَّ", "'Amma Yatasa'aloon", 78, 1, "An-Naba", 114, 6, "An-Nas", 564)
    )

    val juzAmmaSurahs: List<HifzSurahItem> = listOf(
        HifzSurahItem(78, "An-Naba", "النبأ", "النبأ", 40),
        HifzSurahItem(79, "An-Nazi'at", "النازعات", "النازعات", 46),
        HifzSurahItem(80, "'Abasa", "عبس", "عبس", 42),
        HifzSurahItem(81, "At-Takwir", "التكوير", "التکویر", 29),
        HifzSurahItem(82, "Al-Infitar", "الانفطار", "الانفطار", 19),
        HifzSurahItem(83, "Al-Mutaffifin", "المطففين", "المطففین", 36),
        HifzSurahItem(84, "Al-Inshiqaq", "الانشقاق", "الانشقاق", 25),
        HifzSurahItem(85, "Al-Buruj", "البروج", "البروج", 22),
        HifzSurahItem(86, "At-Tariq", "الطارق", "الطارق", 17),
        HifzSurahItem(87, "Al-A'la", "الأعلى", "الاعلیٰ", 19),
        HifzSurahItem(88, "Al-Ghashiyah", "الغاشية", "الغاشیہ", 26),
        HifzSurahItem(89, "Al-Fajr", "الفجر", "الفجر", 30),
        HifzSurahItem(90, "Al-Balad", "البلد", "البلد", 20),
        HifzSurahItem(91, "Ash-Shams", "الشمس", "الشمس", 15),
        HifzSurahItem(92, "Al-Layl", "الليل", "اللیل", 21),
        HifzSurahItem(93, "Ad-Duhaa", "الضحى", "الضحیٰ", 11),
        HifzSurahItem(94, "Ash-Sharh", "الشرح", "الانشراح", 8),
        HifzSurahItem(95, "At-Tin", "التين", "التین", 8),
        HifzSurahItem(96, "Al-'Alaq", "العلق", "العلق", 19),
        HifzSurahItem(97, "Al-Qadr", "القدر", "القدر", 5),
        HifzSurahItem(98, "Al-Bayyinah", "البينة", "البینہ", 8),
        HifzSurahItem(99, "Az-Zalzalah", "الزلزلة", "الزلزال", 8),
        HifzSurahItem(100, "Al-'Adiyat", "العاديات", "العادیات", 11),
        HifzSurahItem(101, "Al-Qari'ah", "القارعة", "القارعہ", 11),
        HifzSurahItem(102, "At-Takathur", "التكاثر", "التکاثر", 8),
        HifzSurahItem(103, "Al-'Asr", "العصر", "العصر", 3),
        HifzSurahItem(104, "Al-Humazah", "الهمزة", "الہمزہ", 9),
        HifzSurahItem(105, "Al-Fil", "الفيل", "الفیل", 5),
        HifzSurahItem(106, "Quraysh", "قريش", "قریش", 4),
        HifzSurahItem(107, "Al-Ma'un", "الماعون", "الماعون", 7),
        HifzSurahItem(108, "Al-Kawthar", "الكوثر", "الکوثر", 3),
        HifzSurahItem(109, "Al-Kafirun", "الكافرون", "الکافرون", 6),
        HifzSurahItem(110, "An-Nasr", "النصر", "النصر", 3),
        HifzSurahItem(111, "Al-Masad", "المسد", "المسد / لہب", 5),
        HifzSurahItem(112, "Al-Ikhlas", "الإخلاص", "الاخلاص", 4),
        HifzSurahItem(113, "Al-Falaq", "الفلق", "الفلق", 5),
        HifzSurahItem(114, "An-Nas", "الناس", "الناس", 6)
    )
}
