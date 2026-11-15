package com.example.data.dataset

import java.util.Locale

data class SajdahVerse(
    val id: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val surahNameUrdu: String,
    val juzNumber: Int,
    val mushafPage: Int = 1,
    val arabicSnippet: String,
    val urduTranslation: String,
    val englishTranslation: String,
    val ruling: String,
    val isHanafiWajib: Boolean = true,
    val spiritualThemeUrdu: String = "",
    val fiqhNoteUrdu: String = "وضو کی حالت میں قبلہ رخ ہو کر تکبیر (اللّٰہ اکبر) کہہ کر ایک سجدہ کریں۔"
) {
    val audioUrl: String
        get() = String.format(
            Locale.US,
            "https://everyayah.com/data/Alafasy_128kbps/%03d%03d.mp3",
            surahNumber,
            ayahNumber
        )
}

object QuranSajdahDataset {
    const val SAJDAH_DUA_ARABIC =
        "سَجَدَ وَجْهِيَ لِلَّذِي خَلَقَهٗ وَصَوَّرَهُ وَشَقَّ سَمْعَهٗ وَبَصَرَهُ بِحَوْلِهٖ وَقُوَّتِهِ فَتَبَارَكَ اللّٰهُ أَحْسَنُ الْخَالِقِيْنَ"
    const val SAJDAH_DUA_URDU =
        "میرے چہرے نے اس ذات کو سجدہ کیا جس نے اسے پیدا فرمایا، اس کی صورت بنائی اور اپنی طاقت و قوت سے اس میں سننے اور دیکھنے کی قوت رکھی، پس بڑی برکت والا ہے اللہ جو سب سے بہترین پیدا فرمانے والا ہے۔"
    const val SAJDAH_DUA_ENGLISH =
        "My face has prostrated to the One Who created it, fashioned it, and brought forth its hearing and sight by His might and power. Blessed is Allah, the Best of Creators."
    const val SAJDAH_TASBEEH_ARABIC = "سُبْحَانَ رَبِّيَ الْأَعْلٰى (٣ مرتبہ)"

    val sajdahVerses: List<SajdahVerse> = listOf(
        SajdahVerse(
            id = 1,
            surahNumber = 7,
            ayahNumber = 206,
            surahNameEnglish = "Al-A'raf",
            surahNameArabic = "الأعراف",
            surahNameUrdu = "الاعراف",
            juzNumber = 9,
            mushafPage = 176,
            arabicSnippet = "إِنَّ الَّذِيْنَ عِندَ رَبِّكَ لَا يَسْتَكْبِرُوْنَ عَنْ عِبَادَتِهٖ وَيُسَبِّحُوْنَهُ وَلَهٗ يَسْجُدُوْنَ ۩",
            urduTranslation = "بیشک وہ جو تمہارے رب کے پاس ہیں اس کی عبادت سے تکبر نہیں کرتے اور اس کی پاکی بولتے اور اسی کو سجدہ کرتے ہیں۔",
            englishTranslation = "Indeed, those who are near your Lord are not too proud to worship Him, and they glorify Him and prostrate to Him.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "ملائکہ مقربین کی عاجزی، تسبیح اور دائمی سجود کی پیروی (قرآن کا پہلا سجدہ تلاوت)"
        ),
        SajdahVerse(
            id = 2,
            surahNumber = 13,
            ayahNumber = 15,
            surahNameEnglish = "Ar-Ra'd",
            surahNameArabic = "الرعد",
            surahNameUrdu = "الرعد",
            juzNumber = 13,
            mushafPage = 251,
            arabicSnippet = "وَلِلّٰهٖ يَسْجُدُ مَن فِي السَّمَاوَاتِ وَالْأَرْضِ طَوْعًا وَكَرْهًا وَظِلَالُهُم بِالْغُدُوِّ وَالْآصَالِ ۩",
            urduTranslation = "اور اللہ ہی کو سجدہ کرتے ہیں جتنے آسمانوں اور زمین میں ہیں خوشی سے خواہ مجبوری سے اور ان کی پرچھائیاں ہر صبح و شام۔",
            englishTranslation = "And to Allah prostrates whoever is in the heavens and the earth, willingly or by compulsion, and their shadows in the mornings and the afternoons.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "پوری کائنات کی ربِ ذوالجلال کے حضور صبح و شام کامل سرنگونی کا اظہار"
        ),
        SajdahVerse(
            id = 3,
            surahNumber = 16,
            ayahNumber = 50,
            surahNameEnglish = "An-Nahl",
            surahNameArabic = "النحل",
            surahNameUrdu = "النحل",
            juzNumber = 14,
            mushafPage = 272,
            arabicSnippet = "يَخَافُوْنَ رَبَّهُم مِّن فَوْقِهِمْ وَيَفْعَلُوْنَ مَا يُؤْمَرُوْنَ ۩",
            urduTranslation = "اپنے اوپر اپنے رب کا خوف کرتے ہیں اور وہی کرتے ہیں جو انہیں حکم ہو۔",
            englishTranslation = "They fear their Lord above them, and they do what they are commanded.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "خشیتِ الٰہی اور رب کے ہر حکم پر بلا چوں و چرا سرِ تسلیم خم کرنا"
        ),
        SajdahVerse(
            id = 4,
            surahNumber = 17,
            ayahNumber = 109,
            surahNameEnglish = "Al-Isra",
            surahNameArabic = "الإسراء",
            surahNameUrdu = "بنی اسرائیل",
            juzNumber = 15,
            mushafPage = 293,
            arabicSnippet = "وَيَخِرُّوْنَ لِلْأَذْقَانِ يَبْكُوْنَ وَيَزِيْدُهُمْ خُشُوْعًا ۩",
            urduTranslation = "اور ٹھوڑی کے بل گرتے ہیں روتے ہوئے اور یہ قرآن ان کے دل کا جھکنا بڑھاتا ہے۔",
            englishTranslation = "And they fall upon their faces weeping, and the Quran increases them in humble submission.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "کلامِ الٰہی سن کر اہلِ علم و معرفت کی رقتِ قلبی اور خشوع میں اضافہ"
        ),
        SajdahVerse(
            id = 5,
            surahNumber = 19,
            ayahNumber = 58,
            surahNameEnglish = "Maryam",
            surahNameArabic = "مريم",
            surahNameUrdu = "مریم",
            juzNumber = 16,
            mushafPage = 309,
            arabicSnippet = "إِذَا تُتْلٰى عَلَيْهِمْ آيَاتُ الرَّحْمٰنِ خَرُّوْا سُجَّدًا وَبُكِيًّا ۩",
            urduTranslation = "جب ان پر رحمٰن کی آیتیں پڑھی جاتیں گر پڑتے سجدہ کرتے اور روتے۔",
            englishTranslation = "When the verses of the Most Merciful were recited to them, they fell in prostration and weeping.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "انبیائے کرام علیہم السلام اور صالحین کی سنتِ مبارکہ کہ آیاتِ رحمٰن پر روتے ہوئے سجدہ ریز ہونا"
        ),
        SajdahVerse(
            id = 6,
            surahNumber = 22,
            ayahNumber = 18,
            surahNameEnglish = "Al-Hajj (1st)",
            surahNameArabic = "الحج",
            surahNameUrdu = "الحج (پہلا)",
            juzNumber = 17,
            mushafPage = 334,
            arabicSnippet = "أَلَمْ تَرَ أَنَّ اللّٰهَ يَسْجُدُ لَهٗ مَن فِي السَّمَاوَاتِ وَمَن فِي الْأَرْضِ وَالشَّمْسُ وَالْقَمَرُ وَالنُّجُوْمُ وَالْجِبَالُ وَالشَّجَرُ وَالدَّوَابُّ وَكَثِيْرٌ مِّنَ النَّاسِ ۩",
            urduTranslation = "کیا تم نے نہ دیکھا کہ اللہ کے لیے سجدہ کرتے ہیں وہ جو آسمانوں اور زمین میں ہیں اور سورج اور چاند اور تارے اور پہاڑ اور درخت اور چوپائے اور بہت آدمی۔",
            englishTranslation = "Do you not see that to Allah prostrates whoever is in the heavens and whoever is on the earth and the sun, the moon, the stars, the mountains, the trees, the moving creatures and many of the people?",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "سورج، چاند، ستارے، پہاڑ اور شجر و حجر کے ساتھ مومن کا ہم آہنگ ہو کر سجدہ کرنا"
        ),
        SajdahVerse(
            id = 7,
            surahNumber = 22,
            ayahNumber = 77,
            surahNameEnglish = "Al-Hajj (2nd)",
            surahNameArabic = "الحج",
            surahNameUrdu = "الحج (دوسرا)",
            juzNumber = 17,
            mushafPage = 341,
            arabicSnippet = "يَا أَيُّهَا الَّذِيْنَ آمَنُوْا ارْكَعُوْا وَاسْجُدُوْا وَاعْبُدُوْا رَبَّكُمْ وَافْعَلُوْا الْخَيْرَ لَعَلَّكُمْ تُفْلِحُوْنَ ۩",
            urduTranslation = "اے ایمان والو! رکوع اور سجدہ کرو اور اپنے رب کی بندگی کرو اور بھلے کام کرو اس امید پر کہ تمہیں چھٹکارا ہو۔",
            englishTranslation = "O you who have believed, bow and prostrate and worship your Lord and do good - that you may succeed.",
            ruling = "سنت (Shafi'i/Hanbali)",
            isHanafiWajib = false,
            spiritualThemeUrdu = "فقہِ شافعی و حنبلی میں سجدہ تلاوت، اور فقہِ حنفی میں اس سے مراد نماز کا رکوع و سجدہ ہے"
        ),
        SajdahVerse(
            id = 8,
            surahNumber = 25,
            ayahNumber = 60,
            surahNameEnglish = "Al-Furqan",
            surahNameArabic = "الفرقان",
            surahNameUrdu = "الفرقان",
            juzNumber = 19,
            mushafPage = 365,
            arabicSnippet = "وَإِذَا قِيْلَ لَهُمُ اسْجُدُوْا لِلرَّحْمٰنِ قَالُوْا وَمَا الرَّحْمٰنُ أَنَسْجُدُ لِمَا تَأْمُرُنَا وَزَادَهُمْ نُفُوْرًا ۩",
            urduTranslation = "اور جب ان سے کہا جائے رحمٰن کو سجدہ کرو کہتے ہیں رحمٰن کیا ہے، کیا ہم سجدہ کرلیں جسے تم کہو اور اس حکم نے انہیں اور بدکنا بڑھایا۔",
            englishTranslation = "And when it is said to them, 'Prostrate to the Most Merciful,' they say, 'And what is the Most Merciful? Should we prostrate to that which you order us?' And it increases them in aversion.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "منکرین کے تکبر کے مقابلے میں مومن کا فوراً رحمٰن کے حضور سجدہ ریز ہو کر وفاداری دکھانا"
        ),
        SajdahVerse(
            id = 9,
            surahNumber = 27,
            ayahNumber = 26,
            surahNameEnglish = "An-Naml",
            surahNameArabic = "النمل",
            surahNameUrdu = "النمل",
            juzNumber = 19,
            mushafPage = 379,
            arabicSnippet = "اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ رَبُّ الْعَرْشِ الْعَظِيْمِ ۩",
            urduTranslation = "اللہ ہے کہ اس کے سوا کوئی سچا معبود نہیں وہ بڑے عرش کا مالک ہے۔",
            englishTranslation = "Allah - there is no deity except Him, Lord of the Great Throne.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "ربُّ العرش العظیم کی وحدانیت اور عظمت کا اقرار اور غیر اللہ کی عبادت سے بیزاری"
        ),
        SajdahVerse(
            id = 10,
            surahNumber = 32,
            ayahNumber = 15,
            surahNameEnglish = "As-Sajdah",
            surahNameArabic = "السجدة",
            surahNameUrdu = "السجدہ",
            juzNumber = 21,
            mushafPage = 416,
            arabicSnippet = "إِنَّمَا يُؤْمِنُ بِآيَاتِنَا الَّذِيْنَ إِذَا ذُكِّرُوْا بِهَا خَرُّوْا سُجَّدًا وَسَبَّحُوْا بِحَمْدِ رَبِّهِمْ وَهُمْ لَا يَسْتَكْبِرُوْنَ ۩",
            urduTranslation = "ہماری آیتوں پر وہی ایمان لاتے ہیں کہ جب وہ انہیں یاد دلائی جاتی ہیں سجدہ میں گر جاتے ہیں اور اپنے رب کی تعریف کرتے ہوئے اس کی پاکی بولتے ہیں اور تکبر نہیں کرتے۔",
            englishTranslation = "Only those believe in Our verses who, when they are reminded by them, fall down in prostration and exalt with praise of their Lord, and they are not arrogant.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "سچے مومنین کی نشانی: آیاتِ الٰہیہ کی یاد دہانی پر بلا تکبر سجدے میں گر جانا"
        ),
        SajdahVerse(
            id = 11,
            surahNumber = 38,
            ayahNumber = 24,
            surahNameEnglish = "Sad",
            surahNameArabic = "ص",
            surahNameUrdu = "ص",
            juzNumber = 23,
            mushafPage = 454,
            arabicSnippet = "وَظَنَّ دَاوُوْدُ أَنَّمَا فَتَنَّاهُ فَاسْتَغْفَرَ رَبَّهٗ وَخَرَّ رَاكِعًا وَأَنَابَ ۩",
            urduTranslation = "اور داؤد سمجھا کہ ہم نے یہ اس کی جانچ کی تھی تو اپنے رب سے معافی مانگی اور سجدے میں گر پڑا اور رجوع لایا۔",
            englishTranslation = "And David became certain that We had tried him, and he asked forgiveness of his Lord and fell down bowing in prostration and turned in repentance.",
            ruling = "واجب (Hanafi)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "سیدنا داؤد علیہ السلام کی انابت، استغفار اور رب کی بارگاہ میں رجوع کی پیروی"
        ),
        SajdahVerse(
            id = 12,
            surahNumber = 41,
            ayahNumber = 38,
            surahNameEnglish = "Fussilat",
            surahNameArabic = "فصلت",
            surahNameUrdu = "حم السجدہ",
            juzNumber = 24,
            mushafPage = 480,
            arabicSnippet = "فَإِنِ اسْتَكْبَرُوْا فَالَّذِيْنَ عِندَ رَبِّكَ يُسَبِّحُوْنَ لَهٗ بِاللَّيْلِ وَالنَّهَارِ وَهُمْ لَا يَسْأَمُوْنَ ۩",
            urduTranslation = "تو اگر یہ تکبر کریں تو وہ جو تمہارے رب کے پاس ہیں رات دن اس کی پاکی بولتے ہیں اور اکتاتے نہیں۔",
            englishTranslation = "But if they are arrogant - then those who are with your Lord glorify Him by night and by day, and they do not become weary.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "شمس و قمر کے خالق کو سجدہ کرنے کا حکم اور ملائکہ کی انتھک تسبیح میں شمولیت"
        ),
        SajdahVerse(
            id = 13,
            surahNumber = 53,
            ayahNumber = 62,
            surahNameEnglish = "An-Najm",
            surahNameArabic = "النجم",
            surahNameUrdu = "النجم",
            juzNumber = 27,
            mushafPage = 528,
            arabicSnippet = "فَاسْجُدُوْا لِلّٰهٖ وَاعْبُدُوْا ۩",
            urduTranslation = "تو اللہ کے لیے سجدہ کرو اور اس کی بندگی کرو۔",
            englishTranslation = "So fall down in prostration to Allah and worship Him.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "قرآن کی پہلی سورت جس میں نبی کریم ﷺ نے صحابہ کے ساتھ کھلے عام سجدہ تلاوت فرمایا"
        ),
        SajdahVerse(
            id = 14,
            surahNumber = 84,
            ayahNumber = 21,
            surahNameEnglish = "Al-Inshiqaq",
            surahNameArabic = "الانشقاق",
            surahNameUrdu = "الانشقاق",
            juzNumber = 30,
            mushafPage = 589,
            arabicSnippet = "وَإِذَا قُرِئَ عَلَيْهِمُ الْقُرْآنُ لَا يَسْجُدُوْنَ ۩",
            urduTranslation = "اور جب ان پر قرآن پڑھا جائے سجدہ نہیں کرتے۔",
            englishTranslation = "And when the Quran is recited to them, they do not prostrate.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "تلاوتِ قرآن کے وقت غفلت سے بچ کر فوراً رب کے حضور پیشانی ٹیک دینا"
        ),
        SajdahVerse(
            id = 15,
            surahNumber = 96,
            ayahNumber = 19,
            surahNameEnglish = "Al-Alaq",
            surahNameArabic = "العلق",
            surahNameUrdu = "العلق",
            juzNumber = 30,
            mushafPage = 597,
            arabicSnippet = "كَلَّا لَا تُطِعْهُ وَاسْجُدْ وَاقْتَرِب ۩",
            urduTranslation = "ہاں ہاں! اس کی نہ سنو اور سجدہ کرو اور ہم سے قریب ہو جاؤ۔",
            englishTranslation = "No! Do not obey him. But prostrate and draw near to Allah.",
            ruling = "واجب (Wajib)",
            isHanafiWajib = true,
            spiritualThemeUrdu = "بندہ اپنے رب سے سب سے زیادہ قریب سجدے کی حالت میں ہوتا ہے (وَاسْجُدْ وَاقْتَرِب)"
        )
    )
}
