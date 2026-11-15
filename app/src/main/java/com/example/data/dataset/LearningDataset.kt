package com.example.data.dataset

import com.example.data.model.Ayah
import com.example.data.model.QuizQuestion
import com.example.data.model.ThematicTopic
import com.example.data.model.TopicSubCategory

object LearningDataset {

    private fun safeAyah(surahNumber: Int, index: Int): Ayah =
        QuranAyahDataset.getAyahSafe(surahNumber, index)

    val thematicTopics: List<ThematicTopic> = listOf(
        ThematicTopic(
            id = "allah",
            title = "Allah ﷻ",
            subtitle = "Divine Attributes, Tawheed, and Names of Allah",
            category = "Theology",
            iconName = "allah",
            description = "Contemplate the absolute oneness, divine majesty, infinite mercy, and eternal sovereignty of Allah ﷻ revealed across the Holy Quran.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(112)[0],
                QuranAyahDataset.getAyahsForSurah(112)[1],
                QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 255 } ?: QuranAyahDataset.getAyahsForSurah(1)[1],
                QuranAyahDataset.getAyahsForSurah(1)[0],
                QuranAyahDataset.getAyahsForSurah(1)[1]
            ),
            subtopics = listOf(
                "Attributes of Allah ﷻ",
                "Blessings of Allah ﷻ",
                "Exoneration from Polytheism",
                "Knowing Allah ﷻ",
                "Mercy of Allah ﷻ",
                "Names of Allah ﷻ",
                "Praising Allah ﷻ",
                "Remembrance of Allah ﷻ",
                "Reward & Punishment of Allah ﷻ",
                "Signs-Actions of Allah ﷻ",
                "Tawba & Magfirah (Repentance & Forgiveness)",
                "Tawheed (Monotheism)"
            ),
            subCategories = listOf(
                TopicSubCategory(
                    id = "allah_attributes",
                    title = "Attributes of Allah ﷻ",
                    count = 99,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(112)[0],
                        QuranAyahDataset.getAyahsForSurah(112)[1],
                        QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 255 } ?: QuranAyahDataset.getAyahsForSurah(1)[0],
                        QuranAyahDataset.getAyahsForSurah(67)[0],
                        QuranAyahDataset.getAyahsForSurah(67)[1]
                    )
                ),
                TopicSubCategory(
                    id = "allah_blessings",
                    title = "Blessings of Allah ﷻ",
                    count = 38,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(108)[0],
                        QuranAyahDataset.getAyahsForSurah(94)[0],
                        QuranAyahDataset.getAyahsForSurah(94)[1],
                        QuranAyahDataset.getAyahsForSurah(94)[2],
                        QuranAyahDataset.getAyahsForSurah(94)[3]
                    )
                ),
                TopicSubCategory(
                    id = "allah_exoneration",
                    title = "Exoneration from Polytheism",
                    count = 53,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(112)[0],
                        QuranAyahDataset.getAyahsForSurah(112)[2],
                        QuranAyahDataset.getAyahsForSurah(112)[3],
                        QuranAyahDataset.getAyahsForSurah(1)[4]
                    )
                ),
                TopicSubCategory(
                    id = "allah_knowing",
                    title = "Knowing Allah ﷻ",
                    count = 38,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 255 } ?: QuranAyahDataset.getAyahsForSurah(1)[1],
                        QuranAyahDataset.getAyahsForSurah(1)[0],
                        safeAyah(67, 1)
                    )
                ),
                TopicSubCategory(
                    id = "allah_mercy",
                    title = "Mercy of Allah ﷻ",
                    count = 26,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(1)[0],
                        QuranAyahDataset.getAyahsForSurah(1)[1],
                        QuranAyahDataset.getAyahsForSurah(1)[2],
                        QuranAyahDataset.getAyahsForSurah(94)[4],
                        QuranAyahDataset.getAyahsForSurah(94)[5]
                    )
                ),
                TopicSubCategory(
                    id = "allah_names",
                    title = "Names of Allah ﷻ",
                    count = 74,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(1)[0],
                        QuranAyahDataset.getAyahsForSurah(1)[2],
                        QuranAyahDataset.getAyahsForSurah(112)[1],
                        QuranAyahDataset.getAyahsForSurah(114)[1],
                        QuranAyahDataset.getAyahsForSurah(114)[2]
                    )
                ),
                TopicSubCategory(
                    id = "allah_praising",
                    title = "Praising Allah ﷻ",
                    count = 28,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(1)[1],
                        QuranAyahDataset.getAyahsForSurah(108)[1],
                        QuranAyahDataset.getAyahsForSurah(94)[7]
                    )
                ),
                TopicSubCategory(
                    id = "allah_remembrance",
                    title = "Remembrance of Allah ﷻ",
                    count = 10,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(94)[6],
                        QuranAyahDataset.getAyahsForSurah(94)[7],
                        QuranAyahDataset.getAyahsForSurah(1)[4],
                        QuranAyahDataset.getAyahsForSurah(103)[2]
                    )
                ),
                TopicSubCategory(
                    id = "allah_reward_punishment",
                    title = "Reward & Punishment of Allah ﷻ",
                    count = 8,
                    ayahs = listOf(
                        safeAyah(67, 1),
                        safeAyah(103, 1),
                        safeAyah(103, 2),
                        QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0]
                    )
                ),
                TopicSubCategory(
                    id = "allah_signs_actions",
                    title = "Signs-Actions of Allah ﷻ",
                    count = 60,
                    ayahs = listOf(
                        safeAyah(67, 0),
                        safeAyah(67, 1),
                        QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 255 } ?: QuranAyahDataset.getAyahsForSurah(1)[0]
                    )
                ),
                TopicSubCategory(
                    id = "allah_tawba",
                    title = "Tawba & Magfirah (Repentance & Forgiveness)",
                    count = 8,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0],
                        QuranAyahDataset.getAyahsForSurah(1)[0],
                        QuranAyahDataset.getAyahsForSurah(1)[1]
                    )
                ),
                TopicSubCategory(
                    id = "allah_tawheed",
                    title = "Tawheed (Monotheism)",
                    count = 42,
                    ayahs = listOf(
                        QuranAyahDataset.getAyahsForSurah(112)[0],
                        QuranAyahDataset.getAyahsForSurah(112)[1],
                        QuranAyahDataset.getAyahsForSurah(112)[2],
                        QuranAyahDataset.getAyahsForSurah(112)[3],
                        QuranAyahDataset.getAyahsForSurah(1)[4]
                    )
                )
            )
        ),
        ThematicTopic(
            id = "aqidah",
            title = "Aqidah (Belief)",
            subtitle = "Pillars of Faith, Angels, Revelation & Divine Decree",
            category = "Belief",
            iconName = "sparkle",
            description = "The foundational tenets of Islamic faith: pure belief in Allah, His angels, the divine scriptures, all prophets, and the divine decree (Qadar).",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0],
                QuranAyahDataset.getAyahsForSurah(113)[0],
                QuranAyahDataset.getAyahsForSurah(114)[0],
                QuranAyahDataset.getAyahsForSurah(1)[4]
            ),
            subtopics = listOf(
                "Pillars of Faith (Arkan al-Iman)",
                "Belief in Angels & the Unseen",
                "The Divine Books & Revealed Scriptures",
                "Prophets & Messengers of Allah",
                "Divine Decree & Destiny (Al-Qadr)"
            ),
            subCategories = listOf(
                TopicSubCategory("aqidah_pillars", "Pillars of Faith (Arkan al-Iman)", 42, listOf(QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("aqidah_angels", "Belief in Angels & the Unseen", 21, listOf(QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("aqidah_books", "The Divine Books & Scriptures", 35, listOf(QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("aqidah_prophets", "Prophets & Messengers of Allah", 68, listOf(QuranAyahDataset.getAyahsForSurah(108)[0], QuranAyahDataset.getAyahsForSurah(94)[0])),
                TopicSubCategory("aqidah_qadr", "Divine Decree & Destiny (Al-Qadr)", 19, listOf(QuranAyahDataset.getAyahsForSurah(67)[1], QuranAyahDataset.getAyahsForSurah(103)[1]))
            )
        ),
        ThematicTopic(
            id = "ibadah",
            title = "Ibadah (worship of Allah)",
            subtitle = "Salah (Prayer), Sawm (Fasting), Zakah & Pilgrimage",
            category = "Worship",
            iconName = "ibadah",
            description = "Devotional acts ordained by Allah to purify the soul, establish daily connection with our Creator, and nurture spiritual excellence.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(1)[4],
                QuranAyahDataset.getAyahsForSurah(108)[1],
                QuranAyahDataset.getAyahsForSurah(94)[6],
                QuranAyahDataset.getAyahsForSurah(94)[7]
            ),
            subtopics = listOf(
                "Salah (The Daily Five Prayers)",
                "Zakah & Voluntary Charity (Sadaqah)",
                "Sawm (Fasting the Holy Month of Ramadan)",
                "Hajj & Umrah Pilgrimage to Makkah",
                "Dhikr & Constant Devotion"
            ),
            subCategories = listOf(
                TopicSubCategory("ibadah_salah", "Salah (The Daily Prayers)", 83, listOf(QuranAyahDataset.getAyahsForSurah(1)[4], QuranAyahDataset.getAyahsForSurah(108)[1])),
                TopicSubCategory("ibadah_zakah", "Zakah & Voluntary Charity (Sadaqah)", 32, listOf(QuranAyahDataset.getAyahsForSurah(108)[1], QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("ibadah_sawm", "Sawm (Fasting Ramadan)", 14, listOf(QuranAyahDataset.getAyahsForSurah(1)[4])),
                TopicSubCategory("ibadah_hajj", "Hajj & Umrah Pilgrimage", 22, listOf(QuranAyahDataset.getAyahsForSurah(108)[1])),
                TopicSubCategory("ibadah_dhikr", "Dhikr & Supplication", 40, listOf(QuranAyahDataset.getAyahsForSurah(94)[6], QuranAyahDataset.getAyahsForSurah(94)[7]))
            )
        ),
        ThematicTopic(
            id = "akhirah",
            title = "Akhirah (Afterlife)",
            subtitle = "Day of Judgment, Accountability, Jannah & Jahannam",
            category = "Afterlife",
            iconName = "akhirah",
            description = "The ultimate eternal reality: resurrection, the balance of deeds (Mizan), divine justice, the eternal bliss of Paradise, and warnings of punishment.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(67)[1],
                QuranAyahDataset.getAyahsForSurah(103)[0],
                QuranAyahDataset.getAyahsForSurah(103)[1],
                QuranAyahDataset.getAyahsForSurah(103)[2]
            ),
            subtopics = listOf(
                "Signs of the Hour & Day of Judgment",
                "The Resurrection (Al-Ba'th)",
                "The Scale of Deeds & Divine Justice (Al-Mizan)",
                "Jannah (The Gardens of Paradise)",
                "Jahannam & Deliverance from the Fire"
            ),
            subCategories = listOf(
                TopicSubCategory("akhirah_day", "Signs of the Hour & Day of Judgment", 70, listOf(QuranAyahDataset.getAyahsForSurah(103)[0], QuranAyahDataset.getAyahsForSurah(103)[1])),
                TopicSubCategory("akhirah_resurrection", "The Resurrection (Al-Ba'th)", 36, listOf(QuranAyahDataset.getAyahsForSurah(67)[1])),
                TopicSubCategory("akhirah_mizan", "The Scale of Deeds & Divine Justice", 18, listOf(QuranAyahDataset.getAyahsForSurah(103)[2])),
                TopicSubCategory("akhirah_jannah", "Jannah (Gardens of Paradise)", 65, listOf(QuranAyahDataset.getAyahsForSurah(108)[0], QuranAyahDataset.getAyahsForSurah(103)[2])),
                TopicSubCategory("akhirah_jahannam", "Jahannam & Deliverance from the Fire", 52, listOf(QuranAyahDataset.getAyahsForSurah(113)[0], QuranAyahDataset.getAyahsForSurah(114)[0]))
            )
        ),
        ThematicTopic(
            id = "etiquette",
            title = "Etiquette and manners",
            subtitle = "Moral Conduct (Akhlaq), Speech, Family & Humility",
            category = "Manners",
            iconName = "clock",
            description = "The moral and ethical code of Islam: honor to parents, truthfulness in tongue, modesty, patience, justice, and compassion toward all creation.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(103)[2],
                QuranAyahDataset.getAyahsForSurah(94)[4],
                QuranAyahDataset.getAyahsForSurah(94)[5],
                QuranAyahDataset.getAyahsForSurah(113)[4]
            ),
            subtopics = listOf(
                "Kindness & Respect to Parents (Birr al-Walidayn)",
                "Guarding the Tongue & Truthful Speech",
                "Patience (Sabr) & Forgiveness",
                "Humility & Rejecting Arrogance",
                "Brotherhood & Good Conduct with Neighbors"
            ),
            subCategories = listOf(
                TopicSubCategory("etiquette_parents", "Kindness & Respect to Parents", 15, listOf(QuranAyahDataset.getAyahsForSurah(103)[2])),
                TopicSubCategory("etiquette_speech", "Guarding the Tongue & Truthful Speech", 28, listOf(QuranAyahDataset.getAyahsForSurah(103)[2])),
                TopicSubCategory("etiquette_patience", "Patience (Sabr) & Forgiveness", 34, listOf(QuranAyahDataset.getAyahsForSurah(94)[4], QuranAyahDataset.getAyahsForSurah(94)[5])),
                TopicSubCategory("etiquette_humility", "Humility & Rejecting Arrogance", 22, listOf(QuranAyahDataset.getAyahsForSurah(113)[4])),
                TopicSubCategory("etiquette_brotherhood", "Brotherhood & Good Neighbors", 19, listOf(QuranAyahDataset.getAyahsForSurah(103)[2]))
            )
        ),
        ThematicTopic(
            id = "history",
            title = "History & Biographies",
            subtitle = "Stories of the Prophets, Ancient Nations & Lessons",
            category = "History",
            iconName = "hourglass",
            description = "Quranic narratives of Adam, Nuh, Ibrahim, Musa, Isa, and Muhammad (peace be upon them), conveying eternal wisdom from past civilizations.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(108)[0],
                QuranAyahDataset.getAyahsForSurah(94)[0],
                QuranAyahDataset.getAyahsForSurah(94)[1],
                QuranAyahDataset.getAyahsForSurah(94)[2]
            ),
            subtopics = listOf(
                "Prophet Muhammad ﷺ & The Companions",
                "Prophet Ibrahim (The Friend of Allah)",
                "Prophet Musa & Bani Israel",
                "Prophet Isa & Maryam",
                "Lessons from Ancient Nations"
            ),
            subCategories = listOf(
                TopicSubCategory("history_muhammad", "Prophet Muhammad ﷺ & The Companions", 45, listOf(QuranAyahDataset.getAyahsForSurah(108)[0], QuranAyahDataset.getAyahsForSurah(94)[0], QuranAyahDataset.getAyahsForSurah(94)[1])),
                TopicSubCategory("history_ibrahim", "Prophet Ibrahim (The Friend of Allah)", 32, listOf(QuranAyahDataset.getAyahsForSurah(112)[0])),
                TopicSubCategory("history_musa", "Prophet Musa & Bani Israel", 88, listOf(QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 255 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("history_isa", "Prophet Isa & Maryam", 25, listOf(QuranAyahDataset.getAyahsForSurah(112)[2])),
                TopicSubCategory("history_nations", "Lessons from Ancient Nations", 40, listOf(QuranAyahDataset.getAyahsForSurah(103)[0], QuranAyahDataset.getAyahsForSurah(103)[1]))
            )
        ),
        ThematicTopic(
            id = "muamalat",
            title = "Mu'amalat (dealings)",
            subtitle = "Commerce, Contracts, Justice, Rights & Society",
            category = "Dealings",
            iconName = "scale",
            description = "The legal and ethical framework for transactions, trade integrity, honoring contracts, fulfilling rights, and upholding absolute justice.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0],
                QuranAyahDataset.getAyahsForSurah(103)[2],
                QuranAyahDataset.getAyahsForSurah(1)[1]
            ),
            subtopics = listOf(
                "Honesty & Integrity in Trade",
                "Fulfilling Contracts & Written Agreements",
                "Prohibition of Usury (Riba) & Exploitation",
                "Justice & Impartial Witnessing",
                "Family Rights & Inheritances"
            ),
            subCategories = listOf(
                TopicSubCategory("muamalat_trade", "Honesty & Integrity in Trade", 24, listOf(QuranAyahDataset.getAyahsForSurah(103)[2])),
                TopicSubCategory("muamalat_contracts", "Fulfilling Contracts & Agreements", 29, listOf(QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("muamalat_riba", "Prohibition of Usury (Riba)", 12, listOf(QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0])),
                TopicSubCategory("muamalat_justice", "Justice & Impartial Witnessing", 31, listOf(QuranAyahDataset.getAyahsForSurah(103)[2])),
                TopicSubCategory("muamalat_family", "Family Rights & Inheritances", 35, listOf(QuranAyahDataset.getAyahsForSurah(1)[1]))
            )
        ),
        ThematicTopic(
            id = "tawheed",
            title = "Tawheed & The Oneness of Allah",
            subtitle = "The foundation of Islamic belief and divine attributes",
            category = "Theology",
            iconName = "auto_awesome",
            description = "Explore foundational verses declaring the uniqueness, sovereignty, and perfection of Allah (Surah Al-Ikhlas, Ayat al-Kursi, Al-Hashr).",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(112)[0],
                QuranAyahDataset.getAyahsForSurah(112)[1],
                QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 255 } ?: QuranAyahDataset.getAyahsForSurah(1)[1]
            )
        ),
        ThematicTopic(
            id = "sabr_shukr",
            title = "Patience & Gratitude (Sabr & Shukr)",
            subtitle = "Balancing perseverance in trial with gratitude in ease",
            category = "Spiritual Character",
            iconName = "favorite",
            description = "Learn how the Quran pairs enduring patience through hardship with continuous gratitude for divine blessings (Surah Al-Asr, Al-Inshirah).",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(103)[2],
                QuranAyahDataset.getAyahsForSurah(94)[4],
                QuranAyahDataset.getAyahsForSurah(94)[5]
            )
        ),
        ThematicTopic(
            id = "quranic_duas",
            title = "Supplications & Duas from the Quran",
            subtitle = "Prophetic prayers for guidance, forgiveness, and protection",
            category = "Daily Devotion",
            iconName = "volunteer_activism",
            description = "Master the timeless prayers taught by Allah to His prophets for spiritual elevation, inner peace, and divine mercy (Surah Al-Fatihah, Al-Baqarah 286).",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(1)[5],
                QuranAyahDataset.getAyahsForSurah(1)[6],
                QuranAyahDataset.getAyahsForSurah(2).find { it.ayahNumber == 286 } ?: QuranAyahDataset.getAyahsForSurah(1)[0]
            )
        ),
        ThematicTopic(
            id = "divine_protection",
            title = "Spiritual Defense & Protection",
            subtitle = "The Mu'awwidhatayn: Shielding from unseen and physical harms",
            category = "Protection",
            iconName = "shield",
            description = "Understand the profound meanings of Surah Al-Falaq and Surah An-Nas, seeking divine refuge from jealousy, darkness, and whispers of doubt.",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(113)[0],
                QuranAyahDataset.getAyahsForSurah(113)[4],
                QuranAyahDataset.getAyahsForSurah(114)[3]
            )
        ),
        ThematicTopic(
            id = "purpose_of_life",
            title = "Purpose of Life & Accountability",
            subtitle = "Contemplating creation, tests, and the eternal hereafter",
            category = "Eschatology & Wisdom",
            iconName = "hourglass_empty",
            description = "Reflections on mortality, the value of time, and the purposeful design of earthly tests (Surah Al-Mulk, Al-Asr).",
            ayahs = listOf(
                QuranAyahDataset.getAyahsForSurah(67)[1],
                QuranAyahDataset.getAyahsForSurah(103)[0],
                QuranAyahDataset.getAyahsForSurah(103)[1]
            )
        )
    )

    val quizQuestions: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "q1",
            question = "Which Surah is described by the Prophet ﷺ as being equivalent to one-third of the Holy Quran?",
            questionUrdu = "نبی کریم ﷺ نے قرآنِ مجید کی کس سورۃ مبارکہ کو تہائی (1/3) قرآن کے برابر قرار دیا ہے؟",
            options = listOf("Surah Al-Fatihah", "Surah Al-Ikhlas", "Surah Yasin", "Surah Al-Mulk"),
            optionsUrdu = listOf("سورۃ الفاتحہ", "سورۃ الاخلاص", "سورۃ یٰسین", "سورۃ الملک"),
            correctIndex = 1,
            explanation = "Surah Al-Ikhlas encapsulates pure monotheism (Tawheed), which constitutes one of the three core pillars of the Quran's message alongside Ahkam (laws) and Qisas/Akhirah (stories & afterlife).",
            explanationUrdu = "سورۃ الاخلاص خالص توحیدِ باری تعالیٰ کا جامع اعلان ہے، اور علمائے تفسیر کے نزدیک قرآنِ کریم کے مضامین کے تین بنیادی حصے ہیں: توحید، احکام، اور قصص و آخرت۔ اس لیے سورۃ الاخلاص کی تلاوت ثواب میں ایک تہائی قرآن کے برابر ہے۔",
            category = "Surah Insights",
            categoryUrdu = "سورہ معارف",
            arabicSnippet = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ",
            surahRef = "Surah Al-Ikhlas (112:1-2)",
            surahNumber = 112,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It is a short Meccan Surah of 4 verses dedicated entirely to Allah's Oneness.",
            hintUrdu = "یہ مکی سورۃ ۴ آیات پر مشتمل ہے جو خالصتاً اللہ تعالیٰ کی وحدانیت بیان کرتی ہے۔"
        ),
        QuizQuestion(
            id = "q2",
            question = "According to Tafsir Ibn Kathir, what is the comprehensive meaning of Allah's divine name 'As-Samad' in Surah Al-Ikhlas?",
            questionUrdu = "تفسیر ابنِ کثیر کے مطابق سورۃ الاخلاص میں اللہ تعالیٰ کے صفاتی نام «الصَّمَد» کا جامع مفہوم کیا ہے؟",
            options = listOf(
                "The Creator of the seven skies",
                "The Self-Sufficient Master upon Whom all creation depends in their needs",
                "The Forgiver of sins in the hereafter",
                "The Subduer of kings and tyrants"
            ),
            optionsUrdu = listOf(
                "ساتوں آسمانوں کو پیدا فرمانے والا",
                "وہ بے نیاز آقا جس کے تمام مخلوقات اپنی حاجات میں محتاج ہیں",
                "آخرت میں گناہوں کو بخشنے والا",
                "جابر بادشاہوں کو زیر کرنے والا"
            ),
            correctIndex = 1,
            explanation = "Hazrat Ibn Abbas (RA) and Imam Ibn Kathir explain that 'As-Samad' is the Supreme Master Who is completely independent and self-sufficient, while every creature turns to Him in every need.",
            explanationUrdu = "حضرت عبد اللہ بن عباس رضی اللہ عنہما اور حافظ ابنِ کثیر فرماتے ہیں کہ «الصَّمَد» وہ کامل سردار اور بے نیاز ذات ہے جو خود کسی کا محتاج نہیں اور کائنات کی ہر شے اپنی بقا اور حاجات میں اسی کی محتاج ہے۔",
            category = "Tafsir Understanding",
            categoryUrdu = "فہمِ تفسیر",
            arabicSnippet = "اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ",
            surahRef = "Surah Al-Ikhlas (112:2-3)",
            surahNumber = 112,
            ayahNumber = 2,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "Think of absolute self-sufficiency combined with universal dependence of creation.",
            hintUrdu = "ایسی بے نیازی جس کی طرف ساری مخلوق اپنی حاجتوں میں رجوع کرتی ہے۔"
        ),
        QuizQuestion(
            id = "q3",
            question = "In Surah Al-Inshirah, what reassuring divine promise is repeated twice to comfort the believer?",
            questionUrdu = "سورۃ الانشراح (الم نشرح) میں مومن کو تسلی دینے کے لیے کون سا عظیم الٰہی وعدہ دو مرتبہ دہرایا گیا ہے؟",
            options = listOf(
                "And to your Lord direct your longing",
                "Indeed, with every hardship comes ease",
                "Did We not expand for you your chest",
                "And We raised high for you your renown"
            ),
            optionsUrdu = listOf(
                "اور اپنے رب ہی کی طرف رغبت کیجیے",
                "بے شک ہر مشکل کے ساتھ آسانی ہے",
                "کیا ہم نے آپ کا سینہ کشادہ نہیں فرمایا",
                "اور ہم نے آپ کا ذکر بلند کر دیا"
            ),
            correctIndex = 1,
            explanation = "Verses 5 and 6 repeat 'Fa-inna ma'al-'usri yusrā'. Classical scholars note that 'al-'usr' (the hardship) is definite and singular, whereas 'yusran' (ease) is indefinite and repeated—meaning one hardship can never overcome two eases!",
            explanationUrdu = "آیت ۵ اور ۶ میں «فَإِنَّ مَعَ الْعُسْرِ يُسْرًا» دو بار آیا ہے۔ مفسرین لکھتے ہیں کہ عربی قاعدے کے مطابق 'العسر' (مشکل) معرفہ ہونے کی وجہ سے ایک ہے جبکہ 'یسرا' (آسانی) نکرہ ہونے کی وجہ سے دو ہیں، اور ایک مشکل کبھی دو آسانیوں پر غالب نہیں آ سکتی۔",
            category = "Verse Meanings",
            categoryUrdu = "معانیِ آیات",
            arabicSnippet = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            surahRef = "Surah Al-Inshirah (94:5-6)",
            surahNumber = 94,
            ayahNumber = 5,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It pairs trial ('Usr) directly with relief (Yusr).",
            hintUrdu = "اس آیت میں تنگی (عُسر) کے ساتھ کشادگی (یُسر) کی بشارت دی گئی ہے۔"
        ),
        QuizQuestion(
            id = "q4",
            question = "What are the four essential pillars required to escape spiritual loss according to Surah Al-Asr?",
            questionUrdu = "سورۃ العصر کے مطابق انسان کو ابدی خسارے سے بچانے والے چار بنیادی اعمال کون سے ہیں؟",
            options = listOf(
                "Wealth, lineage, travel, and eloquence",
                "Faith (Iman), righteous deeds, advising to truth, and advising to patience",
                "Seclusion, silence, fasting all year, and forsaking trade",
                "Conquest, fame, debate, and worldly power"
            ),
            optionsUrdu = listOf(
                "مال و دولت، نسب، سفر اور فصاحت",
                "ایمان، نیک اعمال، حق کی نصیحت اور صبر کی تلقین",
                "گوشہ نشینی، خاموشی، ترکِ دنیا اور مسلسل روزے",
                "حکومت، شہرت، مناظرہ اور دنیوی اقتدار"
            ),
            correctIndex = 1,
            explanation = "Imam Ash-Shafi'i famously remarked that if people pondered only upon Surah Al-Asr, it would suffice them—because it unites personal perfection (Iman & Amal Salih) with collective reform (Tawasi bil-Haqq & Tawasi bis-Sabr).",
            explanationUrdu = "امام شافعی رحمۃ اللہ علیہ کا مشہور قول ہے کہ اگر لوگ صرف سورۃ العصر پر غور و تدبر کر لیں تو یہ ان کی نجات کے لیے کافی ہے، کیونکہ اس میں ذاتی اصلاح (ایمان اور عملِ صالح) اور اجتماعی اصلاح (تواصی بالحق اور تواصی بالصبر) دونوں جمع کر دیے گئے ہیں۔",
            category = "Tafsir Understanding",
            categoryUrdu = "فہمِ تفسیر",
            arabicSnippet = "إِلَّا الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ",
            surahRef = "Surah Al-Asr (103:3)",
            surahNumber = 103,
            ayahNumber = 3,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Two pillars perfect the individual soul, and two pillars uplift society.",
            hintUrdu = "دو صفات فرد کی اپنی تکمیل کے لیے ہیں اور دو معاشرے کی خیر خواہی کے لیے۔"
        ),
        QuizQuestion(
            id = "q5",
            question = "Which verse in the Holy Quran is honored in authentic Hadith as the greatest single verse (Ayat al-A'zam)?",
            questionUrdu = "صحیح احادیث کی روشنی میں قرآنِ حکیم کی سب سے عظیم الشان آیت (آیۃ الاعظم) کون سی ہے؟",
            options = listOf(
                "Surah Al-Fatihah, Verse 1",
                "Surah Al-Baqarah, Verse 255 (Ayat al-Kursi)",
                "Surah Al-Baqarah, Verse 286",
                "Surah Al-Mulk, Verse 1"
            ),
            optionsUrdu = listOf(
                "سورۃ الفاتحہ، آیت ۱",
                "سورۃ البقرہ، آیت ۲۵۵ (آیت الکرسی)",
                "سورۃ البقرہ، آیت ۲۸۶",
                "سورۃ الملک، آیت ۱"
            ),
            correctIndex = 1,
            explanation = "In Sahih Muslim, the Prophet ﷺ asked Ubayy ibn Ka'b (RA) which verse in the Book of Allah is greatest, and praised him when he recited Ayat al-Kursi (2:255), which contains 10 magnificent clauses of Divine Majesty.",
            explanationUrdu = "صحیح مسلم کی حدیث میں نبی اکرم ﷺ نے حضرت اُبی بن کعب رضی اللہ عنہ سے دریافت فرمایا کہ کتاب اللہ میں سب سے عظیم آیت کون سی ہے؟ انہوں نے آیت الکرسی تلاوت کی تو حضور ﷺ نے ان کے سینے پر ہاتھ رکھ کر ان کے علم کی تحسین فرمائی۔",
            category = "Surah Insights",
            categoryUrdu = "سورہ معارف",
            arabicSnippet = "اللَّهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ",
            surahRef = "Surah Al-Baqarah (2:255)",
            surahNumber = 2,
            ayahNumber = 255,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It begins with 'Allahu la ilaha illa Huwal-Hayyul-Qayyum'.",
            hintUrdu = "یہ آیتِ مبارکہ «اللَّهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ» سے شروع ہوتی ہے۔"
        ),
        QuizQuestion(
            id = "q6",
            question = "In Surah An-Nas, why is the devil described as 'Al-Khannas' (the retreating whisperer)?",
            questionUrdu = "سورۃ الناس میں شیطان کو «الْخَنَّاس» (پیچھے ہٹ جانے اور چھپ جانے والا) کیوں کہا گیا ہے؟",
            options = listOf(
                "Because he attacks openly with physical weapons",
                "Because he shrinks and flees whenever the servant remembers Allah (Dhikr)",
                "Because he only whispers during sleep",
                "Because he dwells in distant mountains"
            ),
            optionsUrdu = listOf(
                "کیونکہ وہ ظاہری ہتھیاروں سے حملہ کرتا ہے",
                "کیونکہ جب بندہ اللہ کا ذکر کرتا ہے تو وہ سکڑ کر پیچھے ہٹ جاتا ہے",
                "کیونکہ وہ صرف نیند کی حالت میں وسوسہ ڈالتا ہے",
                "کیونکہ وہ دور پہاڑوں میں رہتا ہے"
            ),
            correctIndex = 1,
            explanation = "Sayyiduna Ibn Abbas (RA) explained that Satan perches near the human heart; when the person is heedless he whispers, and when the person remembers Allah (Dhikr), he retreats and shrinks back (Khannas).",
            explanationUrdu = "حضرت عبد اللہ بن عباس رضی اللہ عنہما فرماتے ہیں کہ جب انسان اللہ کے ذکر سے غافل ہوتا ہے تو شیطان دل میں وسوسہ ڈالتا ہے، اور جونہی بندہ اللہ تعالیٰ کا ذکر کرتا ہے تو شیطان دم دبا کر پیچھے ہٹ جاتا ہے، اسی صفت کو «خَنَّاس» کہتے ہیں۔",
            category = "Tafsir Understanding",
            categoryUrdu = "فہمِ تفسیر",
            arabicSnippet = "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ",
            surahRef = "Surah An-Nas (114:4-5)",
            surahNumber = 114,
            ayahNumber = 4,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "The root 'Khanasa' means to shrink back or hide upon hearing Dhikr.",
            hintUrdu = "«خنس» کے لغوی معنی ذکرِ الٰہی سن کر دبک جانے اور پیچھے ہٹنے کے ہیں۔"
        ),
        QuizQuestion(
            id = "q7",
            question = "Surah Al-Falaq and Surah An-Nas are collectively known in Hadith and Tafsir literature as:",
            questionUrdu = "حدیث اور علومِ تفسیر میں سورۃ الفلق اور سورۃ الناس کو یکجا طور پر کس لقب سے یاد کیا جاتا ہے؟",
            options = listOf(
                "As-Sab' al-Mathani (The Seven Oft-Repeated)",
                "Al-Mu'awwidhatayn (The Two Surahs of Seeking Divine Refuge)",
                "Al-Hawamim (The Ha-Mim Surahs)",
                "Az-Zahrawan (The Two Radiant Ones)"
            ),
            optionsUrdu = listOf(
                "سبع مثانی (بار بار پڑھی جانے والی سات آیات)",
                "معوذتین (اللہ کی پناہ دلانے والی دو سورتیں)",
                "حوامیم (حم سے شروع ہونے والی سورتیں)",
                "زہراوین (دو روشن اور منور سورتیں)"
            ),
            correctIndex = 1,
            explanation = "Both Surahs begin with 'Qul a'udhu' (Say: I seek refuge) and were revealed together as the ultimate spiritual shield against external and internal harms.",
            explanationUrdu = "یہ دونوں سورتیں «قُلْ أَعُوذُ» سے شروع ہوتی ہیں اور ظاہری و باطنی شرور سے اللہ تعالیٰ کی پناہ مانگنے کا بہترین حصار ہیں، اسی لیے انہیں «معوذتین» کہا جاتا ہے۔",
            category = "Surah Insights",
            categoryUrdu = "سورہ معارف",
            arabicSnippet = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ... قُلْ أَعُوذُ بِرَبِّ النَّاسِ",
            surahRef = "Surah Al-Falaq & An-Nas (113 & 114)",
            surahNumber = 113,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Derived from 'Ta'awwudh' (A'udhu billah — seeking refuge).",
            hintUrdu = "یہ نام لفظ «تَعَوُّذ» (أَعُوذُ بِرَبِّ...) سے ماخوذ ہے۔"
        ),
        QuizQuestion(
            id = "q8",
            question = "According to unanimous scholarly consensus, what was the very first command revealed of the Holy Quran in Cave Hira?",
            questionUrdu = "جمہور علمائے امت کے نزدیک غارِ حرا میں نازل ہونے والی وحیِ الٰہی کا سب سے پہلا لفظ کون سا تھا؟",
            options = listOf(
                "Bismillah (In the Name of Allah)",
                "Iqra (Read / Recite in the name of your Lord)",
                "Qul (Say / Proclaim)",
                "Qum (Arise and warn)"
            ),
            optionsUrdu = listOf(
                "بِسْمِ اللّٰهِ",
                "اِقْرَأْ (پڑھیے اپنے رب کے نام سے)",
                "قُلْ (فرما دیجیے)",
                "قُمْ (کھڑے ہو جائیے)"
            ),
            correctIndex = 1,
            explanation = "Jibril (AS) brought the opening five verses of Surah Al-Alaq (96:1-5) to Prophet Muhammad ﷺ in Cave Hira, beginning with the sublime command 'Iqra bismi Rabbikalladhi khalaq'.",
            explanationUrdu = "غارِ حرا میں حضرت جبریلِ امین علیہ السلام نے سورۃ العلق کی ابتدائی پانچ آیات نازل فرمائیں جن کا آغاز لفظ «اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ» سے ہوا، جو اسلام میں علم اور قراءت کی عظمت کی دلیل ہے۔",
            category = "Quranic History",
            categoryUrdu = "تاریخِ قرآن",
            arabicSnippet = "اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ",
            surahRef = "Surah Al-Alaq (96:1)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It is the divine imperative to read and seek knowledge.",
            hintUrdu = "یہ پڑھنے اور علم حاصل کرنے کا پہلا ربانی حکم ہے۔"
        ),
        QuizQuestion(
            id = "q9",
            question = "In Surah Al-Kawthar, what two acts of devotion are commanded in gratitude for the gift of Al-Kawthar?",
            questionUrdu = "سورۃ الکوثر میں عطائے کوثر کے شکرانے کے طور پر کون سے دو عظیم اعمال کا حکم دیا گیا ہے؟",
            options = listOf(
                "Migration and building mosques",
                "Offering Salah for your Lord alone and sacrificing (Falyasalli li-Rabbika wanhar)",
                "Fasting two consecutive months and giving silver",
                "Writing treatises and traveling"
            ),
            optionsUrdu = listOf(
                "ہجرت اور مساجد کی تعمیر",
                "اپنے رب کے لیے نماز پڑھنا اور قربانی کرنا (فَصَلِّ لِرَبِّكَ وَانْحَرْ)",
                "دو ماہ کے مسلسل روزے اور چاندی کا صدقہ",
                "سفر اور تصنیف و تالیف"
            ),
            correctIndex = 1,
            explanation = "Tafsir Zia-ul-Quran and Ma'ariful Quran highlight that 'Fasalli li-Rabbika wanhar' unites the pinnacle of bodily worship (Salah) and financial/sacrificial devotion (Nahr) purely for Allah.",
            explanationUrdu = "تفسیر ضیاء القرآن اور معارف القرآن میں واضح کیا گیا ہے کہ «فَصَلِّ لِرَبِّكَ وَانْحَرْ» میں بدنی عبادت کی معراج (نماز) اور مالی و جانی عبادت کے مظہر (قربانی) کو خالص اللہ کی رضا کے لیے جمع فرما دیا گیا ہے۔",
            category = "Verse Meanings",
            categoryUrdu = "معانیِ آیات",
            arabicSnippet = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ ۝ فَصَلِّ لِرَبِّكَ وَانْحَرْ",
            surahRef = "Surah Al-Kawthar (108:1-2)",
            surahNumber = 108,
            ayahNumber = 2,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "Look at verse 2 of the shortest Surah in the Quran.",
            hintUrdu = "قرآنِ کریم کی سب سے مختصر سورۃ کی دوسری آیت پر غور کریں۔"
        ),
        QuizQuestion(
            id = "q10",
            question = "Why is Surah Al-Fatihah called 'Umm al-Kitab' (The Mother/Essence of the Book) by the commentators?",
            questionUrdu = "مفسرینِ کرام سورۃ الفاتحہ کو «أُمُّ الْكِتَاب» (قرآنِ حکیم کی اصل اور خلاصہ) کیوں قرار دیتے ہیں؟",
            options = listOf(
                "Because it is the longest Surah in the Quran",
                "Because all core themes of the Quran—praise, Tawheed, worship, afterlife, and guidance—are summarized within its 7 verses",
                "Because it was revealed in Madinah after Hijrah",
                "Because it contains legal rulings on inheritance"
            ),
            optionsUrdu = listOf(
                "کیونکہ یہ قرآنِ پاک کی سب سے طویل سورۃ ہے",
                "کیونکہ اس کی ۷ آیات میں پورے قرآن کے بنیادی مقاصد (حمد، توحید، عبادت، آخرت اور ہدایت) کا خلاصہ جمع ہے",
                "کیونکہ یہ ہجرت کے بعد مدینہ منورہ میں نازل ہوئی",
                "کیونکہ اس میں وراثت کے فقہی مسائل بیان ہوئے ہیں"
            ),
            correctIndex = 1,
            explanation = "Imam Al-Qurtubi, Ibn Kathir, and Pir Karam Shah al-Azhari explain that Surah Al-Fatihah is 'Umm al-Quran' because the entire 30 Juz of the Quran are the detailed unfolding of the supplication 'Ihdinas-Siratal-Mustaqim'.",
            explanationUrdu = "علامہ قرطبی، حافظ ابنِ کثیر اور پیر محمد کرم شاہ الازہری فرماتے ہیں کہ سورۃ الفاتحہ کی سات آیات میں توحید، ربوبیت، یومِ جزا اور صراطِ مستقیم کی دعا سمو دی گئی ہے، اور پورا قرآن درحقیقت «اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ» کا مفصل جواب ہے۔",
            category = "Surah Insights",
            categoryUrdu = "سورہ معارف",
            arabicSnippet = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ... اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
            surahRef = "Surah Al-Fatihah (1:1-6)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "'Umm' in Arabic means the foundational source to which everything returns.",
            hintUrdu = "عربی میں «أُمّ» کسی چیز کی جڑ، اصل اور جامع مرکز کو کہتے ہیں۔"
        ),
        QuizQuestion(
            id = "q11",
            question = "In Surah Al-Fatihah, why does 'Iyyaka na'budu' (You alone we worship) precede 'wa iyyaka nasta'in' (and You alone we ask for help)?",
            questionUrdu = "سورۃ الفاتحہ میں «إِيَّاكَ نَعْبُدُ» میں مفعول (إِيَّاكَ) کو فعل سے پہلے لانے سے بلاغت کا کون سا مفہوم پیدا ہوتا ہے؟",
            options = listOf(
                "Merely for poetic rhythm",
                "To express exclusivity (Hasr & Ikhtisas): 'You ALONE we worship, and You ALONE we ask for help'",
                "To indicate past tense",
                "To address the angels"
            ),
            optionsUrdu = listOf(
                "صرف صوتی آہنگ کے لیے",
                "حصر اور اختصاص کے لیے: یعنی «ہم صرف اور صرف تیری ہی عبادت کرتے ہیں اور تجھی سے مدد مانگتے ہیں»",
                "زمانۂ ماضی بتانے کے لیے",
                "فرشتوں کو مخاطب کرنے کے لیے"
            ),
            correctIndex = 1,
            explanation = "In Arabic rhetoric (Balaghah), placing the object 'Iyyaka' before the verb 'na'budu' establishes absolute exclusivity (Ikhtisas), negating shirk in worship and negating self-reliance without Allah's help.",
            explanationUrdu = "تفسیر جلالین، تبیان القرآن اور مظہری میں بیان ہوا ہے کہ عربی علمِ بلاغت میں مفعول کو فعل پر مقدم کرنا «حصر اور اختصاص» کا فائدہ دیتا ہے، جس سے عبادت اور استعانت دونوں میں غیر اللہ کی نفی اور کامل اخلاص ثابت ہوتا ہے۔",
            category = "Tafsir Understanding",
            categoryUrdu = "فہمِ تفسیر",
            arabicSnippet = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
            surahRef = "Surah Al-Fatihah (1:5)",
            surahNumber = 1,
            ayahNumber = 5,
            difficulty = "Scholar",
            difficultyUrdu = "علمی",
            hint = "In Arabic grammar, advancing the object before the verb creates exclusivity (Hasr).",
            hintUrdu = "علمِ بلاغت میں مفعول کی تقدیم سے «صرف اور صرف» (اختصاص) کا معنی پیدا ہوتا ہے۔"
        ),
        QuizQuestion(
            id = "q12",
            question = "Which 30-verse Surah is called 'Al-Manjiyah' (The Savior) because it intercedes for its reciter until they are forgiven?",
            questionUrdu = "قرآنِ مجید کی کون سی ۳۰ آیات والی سورۃ کو حدیث شریف میں «المانعہ / المنجیہ» (عذابِ قبر سے بچانے اور شفاعت کرنے والی) کہا گیا ہے؟",
            options = listOf(
                "Surah Al-Mulk (Surah 67)",
                "Surah Al-Falaq (Surah 113)",
                "Surah Al-Asr (Surah 103)",
                "Surah Al-Inshirah (Surah 94)"
            ),
            optionsUrdu = listOf(
                "سورۃ الملک (تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ)",
                "سورۃ الفلق",
                "سورۃ العصر",
                "سورۃ الانشراح"
            ),
            correctIndex = 0,
            explanation = "In Jami' at-Tirmidhi, the Prophet ﷺ said: 'There is a Surah in the Quran of thirty verses which interceded for a man until he was forgiven; it is Tabarakalladhi biyadihil-Mulk (Surah Al-Mulk).'",
            explanationUrdu = "جامع ترمذی کی حدیث میں نبی کریم ﷺ نے ارشاد فرمایا: «قرآن میں تیس آیات پر مشتمل ایک ایسی سورۃ ہے جو اپنے پڑھنے والے کی اس وقت تک شفاعت کرتی رہتی ہے جب تک اس کی مغفرت نہ کر دی جائے، اور وہ تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ (سورۃ الملک) ہے۔»",
            category = "Surah Insights",
            categoryUrdu = "سورہ معارف",
            arabicSnippet = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيرٌ",
            surahRef = "Surah Al-Mulk (67:1)",
            surahNumber = 67,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It opens the 29th Juz (Tabarakalladhi).",
            hintUrdu = "اس سورۃ مبارکہ سے ۲۹ ویں پارے (تبارک الذی) کا آغاز ہوتا ہے۔"
        ),
        QuizQuestion(
            id = "q13",
            question = "In Surah Al-Mulk (67:2), why did Allah create death and life ('Alladhi khalaqal-mawta wal-hayata')?",
            questionUrdu = "سورۃ الملک کی دوسری آیت کے مطابق اللہ تعالیٰ نے موت اور حیات کو کس حکمت کے تحت پیدا فرمایا ہے؟",
            options = listOf(
                "To test who among you is best in deed (Ahsanu 'Amala)",
                "To see who accumulates the most wealth",
                "To measure who lives the longest",
                "To reward physical strength"
            ),
            optionsUrdu = listOf(
                "تاکہ وہ تمہیں آزمائے کہ تم میں سے عمل کے اعتبار سے سب سے بہترین کون ہے (أَحْسَنُ عَمَلًا)",
                "تاکہ دیکھا جائے کون زیادہ مال جمع کرتا ہے",
                "تاکہ طویل عمر کا حساب رکھا جائے",
                "تاکہ جسمانی طاقت کا مقابلہ ہو"
            ),
            correctIndex = 0,
            explanation = "Fudayl ibn Iyad (RA) and Qazi Thanaullah Panipati (Tafsir Mazhari) note that Allah said 'Ahsanu Amala' (best in deed), not 'Aktharu Amala' (most in quantity)—and a deed is 'best' when it is most sincere (Khalis) and aligned with the Sunnah (Sawab).",
            explanationUrdu = "حضرت فضیل بن عیاض رحمۃ اللہ علیہ اور قاضی ثناء اللہ پانی پتی (تفسیر مظہری) فرماتے ہیں کہ اللہ تعالیٰ نے «أَحْسَنُ عَمَلًا» (بہترین عمل) فرمایا ہے نہ کہ «أَكْثَرُ عَمَلًا» (کثرتِ عمل)؛ اور عمل تبھی بہترین ہوتا ہے جب وہ اخلاصِ نیت اور سنتِ نبوی ﷺ کے مطابق ہو۔",
            category = "Verse Meanings",
            categoryUrdu = "معانیِ آیات",
            arabicSnippet = "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا",
            surahRef = "Surah Al-Mulk (67:2)",
            surahNumber = 67,
            ayahNumber = 2,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "Note the phrase 'Ahsanu Amala' — quality and sincerity over mere quantity.",
            hintUrdu = "قرآنی الفاظ «أَيُّكُمْ أَحْسَنُ عَمَلًا» پر غور فرمائیں۔"
        ),
        QuizQuestion(
            id = "q14",
            question = "What reassurance is given in the final verse of Surah Al-Baqarah (2:286) regarding human capacity?",
            questionUrdu = "سورۃ البقرہ کی آخری آیت (۲۸۶) کے آغاز میں انسانی ہمت اور استطاعت کے بارے میں کیا عظیم قاعدہ بیان فرمایا گیا ہے؟",
            options = listOf(
                "Allah does not burden any soul beyond its capacity (La yukallifullahu nafsan illa wus'aha)",
                "Every person must bear the sins of others",
                "Only scholars are accountable for deeds",
                "Hardship is permanent in this world"
            ),
            optionsUrdu = listOf(
                "اللہ کسی جان پر اس کی طاقت سے بڑھ کر بوجھ نہیں ڈالتا (لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا)",
                "ہر شخص دوسرے کے گناہوں کا ذمہ دار ہوگا",
                "صرف علما سے اعمال کا حساب ہوگا",
                "دنیا میں مشقت ہمیشہ باقی رہے گی"
            ),
            correctIndex = 0,
            explanation = "According to Sahih Muslim, when the believers recited the supplications in 2:286 ('Rabbana la tu'akhidhna...'), Allah responded to each clause: 'Qad fa'altu' (I have granted it!).",
            explanationUrdu = "صحیح مسلم میں مروی ہے کہ یہ آیت معراج کے موقع پر عطا ہوئی اور اس میں مومنوں کو جو دعائیں سکھائی گئیں («رَبَّنَا لَا تُؤَاخِذْنَا...»)، ہر دعا کے جواب میں اللہ تعالیٰ نے فرمایا: «قَدْ فَعَلْتُ» (میں نے یہ دعا قبول کر لی!)۔",
            category = "Verse Meanings",
            categoryUrdu = "معانیِ آیات",
            arabicSnippet = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ",
            surahRef = "Surah Al-Baqarah (2:286)",
            surahNumber = 2,
            ayahNumber = 286,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It establishes the principle of divine ease in Islamic law (Shariah).",
            hintUrdu = "یہ آیت شریعتِ اسلامیہ میں آسانی اور عدمِ حرج کا بنیادی اصول ہے۔"
        ),
        QuizQuestion(
            id = "q15",
            question = "Who authored the monumental 5-volume Urdu exegesis 'Tafsir Zia-ul-Quran'?",
            questionUrdu = "عصرِ حاضر کی شہرہ آفاق پانچ جلدوں پر مشتمل اردو تفسیر «تفسیر ضیاء القرآن» کے مؤلف کون ہیں؟",
            options = listOf(
                "Justice Pir Muhammad Karam Shah al-Azhari (RA)",
                "Qazi Thanaullah Panipati (RA)",
                "Imam Jalal al-Din al-Suyuti (RA)",
                "Hafiz Ibn Kathir ad-Dimashqi (RA)"
            ),
            optionsUrdu = listOf(
                "حضور ضیاء الامت جسٹس پیر محمد کرم شاہ الازہری رحمۃ اللہ علیہ",
                "حضرت علامہ قاضی ثناء اللہ پانی پتی رحمۃ اللہ علیہ",
                "امام جلال الدین سیوطی رحمۃ اللہ علیہ",
                "حافظ عماد الدین ابنِ کثیر رحمۃ اللہ علیہ"
            ),
            correctIndex = 0,
            explanation = "Justice Pir Muhammad Karam Shah al-Azhari (1918–1998 CE) authored Tafsir Zia-ul-Quran over 19 years, blending Al-Azhar academic depth, geographic/historical research, and profound love for the Prophet ﷺ.",
            explanationUrdu = "حضور ضیاء الامت جسٹس پیر محمد کرم شاہ الازہری رحمۃ اللہ علیہ نے ۱۹ سال کی مسلسل محنت سے «تفسیر ضیاء القرآن» تالیف فرمائی، جو علمی تحقیق، ادبی حلاوت اور عشقِ رسول ﷺ کا بے مثل خزینہ ہے۔",
            category = "Quranic History",
            categoryUrdu = "تاریخِ قرآن",
            arabicSnippet = "تَفْسِيرُ ضِيَاءِ الْقُرْآنِ",
            surahRef = "Sciences of Tafsir",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "He studied at Al-Azhar University in Egypt and served on the Supreme Court Shariat Appellate Bench.",
            hintUrdu = "آپ جامعہ الازہر مصر کے فاضل اور سپریم کورٹ شریعت اپیلیٹ بینچ کے جسٹس رہے۔"
        ),
        QuizQuestion(
            id = "q16",
            question = "Which classical 12-volume Urdu Tafsir by Allama Ghulam Rasool Saeedi is renowned for its encyclopedic Hadith verification?",
            questionUrdu = "شیخ الحدیث علامہ غلام رسول سعیدی رحمۃ اللہ علیہ کی ۱۲ ضخیم جلدوں پر مشتمل کون سی تفسیر تخریجِ احادیث اور فقہی دلائل میں منفرد مقام رکھتی ہے؟",
            options = listOf(
                "Tibyan-ul-Quran (تبیان القرآن)",
                "Tafsir al-Jalalayn (تفسیر الجلالین)",
                "Taysir al-Karim ar-Rahman (تفسیر السعدی)",
                "Jami' al-Bayan"
            ),
            optionsUrdu = listOf(
                "تبیان القرآن (۱۲ جلدیں)",
                "تفسیر الجلالین",
                "تفسیر السعدی",
                "جامع البیان"
            ),
            correctIndex = 0,
            explanation = "Allama Ghulam Rasool Saeedi (1937–2016 CE) authored 'Tibyan-ul-Quran' in 12 volumes, presenting exhaustive Hadith citations, lexical analysis, and solutions to modern jurisprudential questions.",
            explanationUrdu = "شارحِ صحیح مسلم علامہ غلام رسول سعیدی رحمۃ اللہ علیہ کی «تبیان القرآن» ۱۲ جلدوں پر مشتمل ایک عظیم الشان علمی و تحقیقی تفسیر ہے جس میں ہر آیت کے تحت مستند احادیث، لغوی تحقیق اور جدید فقہی مسائل کا مدلل حل پیش کیا گیا ہے۔",
            category = "Tafsir Understanding",
            categoryUrdu = "فہمِ تفسیر",
            arabicSnippet = "تِبْيَانًا لِّكُلِّ شَيْءٍ وَهُدًى وَرَحْمَةً",
            surahRef = "Sciences of Tafsir",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Scholar",
            difficultyUrdu = "علمی",
            hint = "Its title comes from the Quranic word 'Tibyānan li-kulli shay' (A clear exposition of all things).",
            hintUrdu = "اس تفسیر کا نام قرآنی لفظ «تِبْيَانًا» سے ماخوذ ہے۔"
        ),
        QuizQuestion(
            id = "q17",
            question = "Out of the 114 Surahs in the Holy Quran, how many are Makki and how many are Madani according to the majority of scholars?",
            questionUrdu = "جمہور علمائے علومِ قرآن کے مطابق قرآنِ مجید کی ۱۱۴ سورتوں میں سے کتنی مکی اور کتنی مدنی ہیں؟",
            options = listOf(
                "86 Makki Surahs and 28 Madani Surahs",
                "70 Makki Surahs and 44 Madani Surahs",
                "90 Makki Surahs and 24 Madani Surahs",
                "60 Makki Surahs and 54 Madani Surahs"
            ),
            optionsUrdu = listOf(
                "۸۶ مکی سورتیں اور ۲۸ مدنی سورتیں",
                "۷۰ مکی سورتیں اور ۴۴ مدنی سورتیں",
                "۹۰ مکی سورتیں اور ۲۴ مدنی سورتیں",
                "۶۰ مکی سورتیں اور ۵۴ مدنی سورتیں"
            ),
            correctIndex = 0,
            explanation = "Surahs revealed before the Hijrah to Madinah are Makki (86 Surahs), while those revealed after the Hijrah are Madani (28 Surahs), totaling 114 Surahs.",
            explanationUrdu = "ہجرتِ مدینہ سے قبل نازل ہونے والی سورتیں مکی (۸۶ سورتیں) اور ہجرت کے بعد نازل ہونے والی سورتیں مدنی (۲۸ سورتیں) کہلاتی ہیں، جن کا کل مجموعہ ۱۱۴ سورتیں ہے۔",
            category = "Ulum al-Quran",
            categoryUrdu = "علومِ قرآن",
            arabicSnippet = "إِنَّا نَحْنُ نَزَّلْنَا الذِّكْرَ وَإِنَّا لَهُ لَحَافِظُونَ",
            surahRef = "Ulum al-Quran (114 Surahs)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "86 + 28 = 114.",
            hintUrdu = "۸۶ مکی جمع ۲۸ مدنی برابر ۱۱۴ سورتیں۔"
        ),
        QuizQuestion(
            id = "q18",
            question = "Which Surah of the Holy Quran does NOT begin with 'Bismillahir-Rahmanir-Rahim', and which Surah contains it twice?",
            questionUrdu = "قرآنِ مجید کی کون سی سورۃ «بِسْمِ اللّٰهِ» کے بغیر شروع ہوتی ہے اور کس سورۃ میں دو مرتبہ «بِسْمِ اللّٰهِ» آئی ہے؟",
            options = listOf(
                "Without Bismillah: Surah At-Tawbah (9) • Twice: Surah An-Naml (27)",
                "Without Bismillah: Surah Al-Anfal (8) • Twice: Surah Yasin (36)",
                "Without Bismillah: Surah Al-Kahf (18) • Twice: Surah Al-Baqarah (2)",
                "Without Bismillah: Surah Muhammad (47) • Twice: Surah Maryam (19)"
            ),
            optionsUrdu = listOf(
                "بغیر بسم اللہ: سورۃ التوبہ • دو بار بسم اللہ: سورۃ النمل",
                "بغیر بسم اللہ: سورۃ الانفال • دو بار بسم اللہ: سورۃ یٰسین",
                "بغیر بسم اللہ: سورۃ الکہف • دو بار بسم اللہ: سورۃ البقرہ",
                "بغیر بسم اللہ: سورۃ محمد • دو بار بسم اللہ: سورۃ مریم"
            ),
            correctIndex = 0,
            explanation = "Surah At-Tawbah (Surah 9) does not open with Bismillah because it was revealed with a declaration of dissociation from the idolaters, while Surah An-Naml (27:30) includes Bismillah a second time in the letter of Prophet Sulayman (AS) to Bilqis.",
            explanationUrdu = "سورۃ التوبہ کے آغاز میں بسم اللہ نہیں لکھی گئی کیونکہ یہ مشرکین سے اعلانِ براءت کے ساتھ نازل ہوئی، جبکہ سورۃ النمل (آیت ۳۰) میں حضرت سلیمان علیہ السلام کے خط میں دوبارہ «إِنَّهُ مِن سُلَيْمَانَ وَإِنَّهُ بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ» آیا ہے۔",
            category = "Ulum al-Quran",
            categoryUrdu = "علومِ قرآن",
            arabicSnippet = "إِنَّهُ مِن سُلَيْمَانَ وَإِنَّهُ بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ",
            surahRef = "Surah At-Tawbah & An-Naml (27:30)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Prophet Sulayman's letter appears in the Surah named after 'The Ant' (An-Naml).",
            hintUrdu = "حضرت سلیمان علیہ السلام کے خط کا ذکر سورۃ النمل میں ہے۔"
        ),
        QuizQuestion(
            id = "q19",
            question = "What is the single longest verse in the Holy Quran, and what subject does it regulate?",
            questionUrdu = "قرآنِ کریم کی سب سے طویل آیت کون سی ہے اور اس میں کس موضوع کے احکام بیان ہوئے ہیں؟",
            options = listOf(
                "Ayat al-Mudayanah (Surah Al-Baqarah 2:282) — Written documentation of debts & financial contracts",
                "Ayat al-Kursi (Surah Al-Baqarah 2:255) — Divine Throne and Sovereignty",
                "Ayat al-Mawarith (Surah An-Nisa 4:11) — Shares of inheritance",
                "Ayat an-Nur (Surah An-Nur 24:35) — Parable of Divine Light"
            ),
            optionsUrdu = listOf(
                "آیتِ مداینہ (سورۃ البقرہ ۲۸۲) — قرض اور مالی معاملات کو تحریر کرنے کے احکام",
                "آیت الکرسی (سورۃ البقرہ ۲۵۵) — توحید اور عظمتِ الٰہی",
                "آیتِ مواریث (سورۃ النساء ۱۱) — وراثت کی تقسیم",
                "آیتِ نور (سورۃ النور ۳۵) — نورِ الٰہی کی مثال"
            ),
            correctIndex = 0,
            explanation = "Surah Al-Baqarah verse 282 is called Ayat ad-Dayn or Ayat al-Mudayanah. It commands writing down fixed-term debts and having reliable witnesses to prevent disputes and protect justice.",
            explanationUrdu = "سورۃ البقرہ کی آیت نمبر ۲۸۲ قرآنِ پاک کی سب سے طویل آیت ہے جسے «آیتِ دَین / آیتِ مداینہ» کہتے ہیں۔ اس میں ادھار اور قرض کے معاملات کو تحریر کرنے اور گواہ مقرر کرنے کا تفصیلی قانون دیا گیا ہے۔",
            category = "Ulum al-Quran",
            categoryUrdu = "علومِ قرآن",
            arabicSnippet = "يَا أَيُّهَا الَّذِينَ آمَنُوا إِذَا تَدَايَنتُم بِدَيْنٍ إِلٰى أَجَلٍ مُّسَمًّى فَاكْتُبُوهُ",
            surahRef = "Surah Al-Baqarah (2:282)",
            surahNumber = 2,
            ayahNumber = 282,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "It begins with 'Idha tadayantum bi-daynin... faktubuhu' (When you contract a debt... write it down).",
            hintUrdu = "یہ آیت «إِذَا تَدَايَنتُم بِدَيْنٍ ... فَاكْتُبُوهُ» سے شروع ہوتی ہے۔"
        ),
        QuizQuestion(
            id = "q20",
            question = "How many total Manzils (weekly reading stages) and Sajdah Tilawat (prostrations of recitation) are in the Holy Quran?",
            questionUrdu = "قرآنِ مجید میں ہفتہ وار تلاوت کے لیے کل کتنی منزلیں اور کتنے سجدۂ تلاوت ہیں؟",
            options = listOf(
                "7 Manzils and 14 (or 15) Sajdah Tilawat",
                "10 Manzils and 12 Sajdah Tilawat",
                "5 Manzils and 7 Sajdah Tilawat",
                "30 Manzils and 30 Sajdah Tilawat"
            ),
            optionsUrdu = listOf(
                "۷ منزلیں اور ۱۴ (یا ۱۵) سجدۂ تلاوت",
                "۱۰ منزلیں اور ۱۲ سجدۂ تلاوت",
                "۵ منزلیں اور ۷ سجدۂ تلاوت",
                "۳۰ منزلیں اور ۳۰ سجدۂ تلاوت"
            ),
            correctIndex = 0,
            explanation = "The Companions divided the Quran into 7 Manzils (remembered by the acronym 'Fami bi-Shawq') to complete it every 7 days. According to Hanafi Fiqh there are 14 obligatory Sajdah Tilawat (and 15 in Shafi'i/Hanbali including Surah Al-Hajj's second Sajdah).",
            explanationUrdu = "صحابہ کرام رضوان اللہ علیہم ہفتے میں ایک قرآن مکمل کرنے کے لیے اسے ۷ منزلوں (فَمِي بِشَوْقٍ) میں تقسیم فرماتے تھے۔ فقہ حنفی کے مطابق قرآنِ مجید میں ۱۴ سجدۂ تلاوت واجب ہیں (اور سورۃ الحج کے دوسرے سجدے سمیت ۱۵ مقامات ہیں)۔",
            category = "Ulum al-Quran",
            categoryUrdu = "علومِ قرآن",
            arabicSnippet = "فَاسْجُدُوا لِلَّهِ وَاعْبُدُوا ۩",
            surahRef = "Ulum al-Quran",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "7 days in a week = 7 Manzils.",
            hintUrdu = "ہفتے کے ۷ دنوں کی مناسبت سے ۷ منزلیں مقرر کی گئیں۔"
        ),
        QuizQuestion(
            id = "q21",
            question = "During which battle did Allah send down 1,000 (and up to 5,000) angels to assist the 313 companions of the Prophet ﷺ on 17th Ramadan 2 AH?",
            questionUrdu = "۱۷ رمضان المبارک ۲ ہجری کو کس پہلے عظیم غزوے میں اللہ تعالیٰ نے ۳۱۳ صحابہ کرام کی نصرت کے لیے فرشتے نازل فرمائے اور اس دن کو «یومُ الفرقان» قرار دیا؟",
            options = listOf(
                "Ghazwah-e-Badr (The Battle of Badr)",
                "Ghazwah-e-Uhud (The Battle of Uhud)",
                "Ghazwah-e-Khandaq (The Battle of the Trench)",
                "Ghazwah-e-Hunayn (The Battle of Hunayn)"
            ),
            optionsUrdu = listOf(
                "غزوۂ بدر الکبریٰ (۱۷ رمضان ۲ ہجری)",
                "غزوۂ احد (۳ ہجری)",
                "غزوۂ خندق / احزاب (۵ ہجری)",
                "غزوۂ حنین (۸ ہجری)"
            ),
            correctIndex = 0,
            explanation = "In Surah Al-Anfal (8:9 & 8:41) and Surah Aal-e-Imran (3:123), Allah calls the Day of Badr 'Yawm al-Furqan' (The Day of Criterion between truth and falsehood).",
            explanationUrdu = "سورۃ الانفال (آیت ۹ اور ۴۱) اور سورۃ آلِ عمران (آیت ۱۲۳) میں غزوۂ بدر کا تذکرہ ہے جس میں ۳۱۳ نہتے مسلمانوں کو ایک ہزار کے لشکر پر فتحِ مبین نصیب ہوئی اور قرآن نے اسے «یَوْمَ الْفُرْقَان» قرار دیا۔",
            category = "Seerah",
            categoryUrdu = "سیرت النبی ﷺ",
            arabicSnippet = "وَلَقَدْ نَصَرَكُمُ اللَّهُ بِبَدْرٍ وَأَنتُمْ أَذِلَّةٌ ۖ فَاتَّقُوا اللَّهَ لَعَلَّكُمْ تَشْكُرُونَ",
            surahRef = "Surah Aal-e-Imran (3:123)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It took place on 17th Ramadan 2 AH and is named in Surah Aal-e-Imran 3:123.",
            hintUrdu = "یہ معرکہ ۱۷ رمضان ۲ ہجری کو پیش آیا جسے قرآن نے یوم الفرقان کہا ہے۔"
        ),
        QuizQuestion(
            id = "q22",
            question = "Which treaty in 6 AH was declared by the Holy Quran in Surah Al-Fath (48:1) as 'Fathan Mubina' (A Clear Victory)?",
            questionUrdu = "۶ ہجری کے کس تاریخی معاہدے کو قرآنِ مجید نے سورۃ الفتح کے آغاز میں «فَتْحًا مُّبِينًا» (کھلی اور عظیم فتح) قرار دیا؟",
            options = listOf(
                "Sulh-e-Hudaybiyyah (The Treaty of Hudaybiyyah)",
                "Mithaq-e-Madinah (The Charter of Madinah)",
                "Hilf al-Fudul (The Pact of the Virtuous)",
                "Bay'at-e-Aqabah (The Pledge of Aqabah)"
            ),
            optionsUrdu = listOf(
                "صلح حدیبیہ (۶ ہجری) اور بیعتِ رضوان",
                "میثاقِ مدینہ (۱ ہجری)",
                "حلف الفضول",
                "بیعتِ عقبہ ثانیہ"
            ),
            correctIndex = 0,
            explanation = "Although Sulh-e-Hudaybiyyah appeared to be a truce, it opened the doors to peaceful preaching, resulting in more people entering Islam in two years than in the previous nineteen years combined.",
            explanationUrdu = "صلح حدیبیہ بظاہر ایک امن معاہدہ تھا مگر اس کے نتیجے میں دعوتِ اسلام کو ایسی وسعت ملی کہ صرف دو سال میں پہلے انیس سالوں سے کئی گنا زیادہ لوگ دائرۂ اسلام میں داخل ہوئے، اسی لیے سورۃ الفتح نازل ہوئی۔",
            category = "Seerah",
            categoryUrdu = "سیرت النبی ﷺ",
            arabicSnippet = "إِنَّا فَتَحْنَا لَكَ فَتْحًا مُّبِينًا",
            surahRef = "Surah Al-Fath (48:1)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "It occurred at Hudaybiyyah alongside Bay'at ar-Ridwan under the tree.",
            hintUrdu = "یہ واقعہ ۶ ہجری میں مقامِ حدیبیہ پر بیعتِ رضوان کے موقع پر پیش آیا۔"
        ),
        QuizQuestion(
            id = "q23",
            question = "Which glorious gift was bestowed directly upon the Ummah during the night of Isra and Mi'raj without any intermediary?",
            questionUrdu = "شبِ معراج (اسراء و معراج) کے موقع پر امتِ مسلمہ کو کون سا عظیم ترین تحفہ براہِ راست بارگاہِ الٰہی سے عطا ہوا؟",
            options = listOf(
                "The Five Daily Obligatory Prayers (Al-Salawat al-Khams)",
                "The obligation of Hajj",
                "The prohibition of Wine",
                "Thepermission for Jihad"
            ),
            optionsUrdu = listOf(
                "پانچ وقت کی فرض نمازیں (اور سورۃ البقرہ کی آخری دو آیات)",
                "حج کی فرضیت",
                "زکوٰۃ کے مصارف",
                "جہاد کی اجازت"
            ),
            correctIndex = 0,
            explanation = "On the Night of Mi'raj, Allah initially ordained 50 prayers, which were mercifully reduced to 5 in action while retaining the full reward of 50 daily prayers, alongside the final verses of Surah Al-Baqarah.",
            explanationUrdu = "شبِ معراج میں اللہ تعالیٰ نے پچاس نمازیں فرض فرمائیں جنہیں تخفیف کے بعد ادا کرنے میں پانچ اور ثواب میں پچاس کے برابر رکھا گیا، اور ساتھ ہی سورۃ البقرہ کی آخری دو آیات عطا ہوئیں۔",
            category = "Seerah",
            categoryUrdu = "سیرت النبی ﷺ",
            arabicSnippet = "سُبْحَانَ الَّذِي أَسْرٰى بِعَبْدِهِ لَيْلًا مِّنَ الْمَسْجِدِ الْحَرَامِ إِلَى الْمَسْجِدِ الْأَقْصَى",
            surahRef = "Surah Al-Isra (17:1)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It is called 'The Mi'raj of the Believer' (As-Salah Mi'raj al-Mu'min).",
            hintUrdu = "اس عبادت کو مومن کی معراج کہا جاتا ہے۔"
        ),
        QuizQuestion(
            id = "q24",
            question = "What are the Six Canonical Books of Sunni Hadith (As-Sihah as-Sittah / Al-Kutub as-Sittah)?",
            questionUrdu = "حدیثِ نبوی ﷺ کی چھ مستند ترین کتابیں «صحاحِ ستہ (الکتب الستہ)» کون سی ہیں؟",
            options = listOf(
                "Sahih Bukhari, Sahih Muslim, Sunan Abu Dawud, Jami' Tirmidhi, Sunan Nasa'i, Sunan Ibn Majah",
                "Muwatta Malik, Musnad Ahmad, Riyad as-Salihin, Mishkat, Bulugh al-Maram, Adab al-Mufrad",
                "Tafsir Ibn Kathir, Al-Jalalayn, Kashshaf, Qurtubi, Tabari, Razi",
                "Al-Hidayah, Al-Mughni, Al-Umm, Al-Mabsut, Bada'i, Radd al-Muhtar"
            ),
            optionsUrdu = listOf(
                "صحیح بخاری، صحیح مسلم، سنن ابی داؤد، جامع ترمذی، سنن نسائی اور سنن ابنِ ماجہ",
                "موطا امام مالک، مسند احمد، ریاض الصالحین، مشکوٰۃ، بلوغ المرام اور الادب المفرد",
                "تفسیر ابن کثیر، جلالین، قرطبی، طبری، رازی اور بیضاوی",
                "ہدایہ، المغنی، کتاب الام، المبسوط اور بدائع الصنائع"
            ),
            correctIndex = 0,
            explanation = "The Six Canonical Hadith Collections (Sihah Sittah) are Sahih al-Bukhari, Sahih Muslim (together called Sahihayn), Sunan Abi Dawud, Jami' at-Tirmidhi, Sunan an-Nasa'i, and Sunan Ibn Majah.",
            explanationUrdu = "اہلِ سنت کے نزدیک حدیث کی چھ بنیادی کتب (صحاحِ ستہ) یہ ہیں: صحیح بخاری، صحیح مسلم (انہیں صحیحین کہتے ہیں)، سنن ابی داؤد، جامع ترمذی، سنن نسائی اور سنن ابنِ ماجہ۔",
            category = "Hadith & Sunnah",
            categoryUrdu = "حدیث و سنت",
            arabicSnippet = "أَصَحُّ الْكُتُبِ بَعْدَ كِتَابِ اللَّهِ صَحِيحُ الْبُخَارِيِّ وَمُسْلِمٍ",
            surahRef = "Usul al-Hadith",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "They include the two Sahihs (Bukhari & Muslim) and the four Sunan.",
            hintUrdu = "ان میں دو صحیحین (بخاری و مسلم) اور چار سنن شامل ہیں۔"
        ),
        QuizQuestion(
            id = "q25",
            question = "With which foundational Hadith does Imam Muhammad ibn Isma'il al-Bukhari open 'Sahih al-Bukhari'?",
            questionUrdu = "امام محمد بن اسماعیل بخاری رحمۃ اللہ علیہ نے اپنی کتاب «صحیح بخاری» کا آغاز کس عظیم الشان حدیثِ مبارکہ سے فرمایا ہے؟",
            options = listOf(
                "Actions are judged only by intentions (Innamal-a'malu bin-niyyat) — narrated by Umar ibn al-Khattab (RA)",
                "Religion is sincerity (Ad-Dinu an-Nasihah)",
                "Cleanliness is half of faith (At-Tuhuru shatrul-Iman)",
                "The best of you is he who learns the Quran and teaches it"
            ),
            optionsUrdu = listOf(
                "اعمال کا دارومدار نیتوں پر ہے (إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ) — روایتِ حضرت عمر فاروق رضی اللہ عنہ",
                "دین خیر خواہی کا نام ہے (الدِّينُ النَّصِيحَةُ)",
                "پاکیزگی نصف ایمان ہے (الطُّهُورُ شَطْرُ الإِيمَانِ)",
                "تم میں بہترین وہ ہے جو قرآن سیکھے اور سکھائے"
            ),
            correctIndex = 0,
            explanation = "Imam Bukhari placed the Hadith of Intention ('Innamal-a'malu bin-niyyat') as Hadith #1 to remind every seeker of knowledge to purify their intention solely for Allah.",
            explanationUrdu = "امام بخاری رحمۃ اللہ علیہ نے صحیح بخاری کی سب سے پہلی حدیث «إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ» درج فرمائی تاکہ طالبِ علم سب سے پہلے اپنی نیت کو اللہ کی رضا کے لیے خالص کرے۔",
            category = "Hadith & Sunnah",
            categoryUrdu = "حدیث و سنت",
            arabicSnippet = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى",
            surahRef = "Sahih al-Bukhari (#1)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It teaches that the reward of every deed depends upon sincerity of intention (Niyyah).",
            hintUrdu = "یہ حدیث سکھاتی ہے کہ ہر عمل کے ثواب کا مدار اخلاصِ نیت پر ہے۔"
        ),
        QuizQuestion(
            id = "q26",
            question = "In the famous 'Hadith of Jibril', how did the Prophet ﷺ define 'Ihsan' (Spiritual Excellence)?",
            questionUrdu = "مشہور «حدیثِ جبریل» میں نبی کریم ﷺ نے «احسان» کی کیا جامع تعریف ارشاد فرمائی؟",
            options = listOf(
                "To worship Allah as though you see Him; and if you cannot see Him, then indeed He sees you",
                "To give half of your wealth in charity every year",
                "To travel across the earth for trade",
                "To memorize poetry and history"
            ),
            optionsUrdu = listOf(
                "یہ کہ تم اللہ کی عبادت اس طرح کرو گویا تم اسے دیکھ رہے ہو، اور اگر تم اسے نہیں دیکھ سکتے تو وہ یقیناً تمہیں دیکھ رہا ہے",
                "ہر سال اپنا آدھا مال صدقہ کرنا",
                "رات دن بغیر سوئے عبادت کرنا",
                "عربی اشعار اور تاریخ یاد کرنا"
            ),
            correctIndex = 0,
            explanation = "In Sahih Muslim and Bukhari, Jibril (AS) asked about Islam, Iman, and Ihsan. The Prophet ﷺ defined Ihsan as the highest station of spiritual presence (Mushahadah & Muraqabah).",
            explanationUrdu = "حدیثِ جبریل میں اسلام، ایمان اور احسان کے تین مراتب بیان ہوئے۔ احسان کا مطلب عبادت میں کامل حضوریِ قلب (مشاہدہ و مراقبہ) ہے کہ بندہ اپنے رب کی نظر میں ہونے کا یقین رکھے۔",
            category = "Hadith & Sunnah",
            categoryUrdu = "حدیث و سنت",
            arabicSnippet = "أَنْ تَعْبُدَ اللَّهَ كَأَنَّكَ تَرَاهُ، فَإِنْ لَمْ تَكُنْ تَرَاهُ فَإِنَّهُ يَرَاكَ",
            surahRef = "Sahih Muslim (Hadith Jibril)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "It combines the station of Mushahadah (witnessing) and Muraqabah (vigilant awareness).",
            hintUrdu = "یہ عبادت میں مشاہدہ اور مراقبہ کے اعلیٰ روحانی مقام کی تعریف ہے۔"
        ),
        QuizQuestion(
            id = "q27",
            question = "According to Surah Al-Ma'idah (5:6), what are the FOUR obligatory acts (Fara'id) of Wudu (Ablution)?",
            questionUrdu = "سورۃ المائدہ (آیت ۶) کی رو سے وضو کے چار فرائض کون سے ہیں؟",
            options = listOf(
                "Washing the face, washing both arms including elbows, wiping (Masah) the head, and washing both feet up to the ankles",
                "Using Miswak, rinsing the mouth, washing the neck, and combing the beard",
                "Facing Qiblah, sitting down, reciting duas, and drying with a towel",
                "Washing hands three times, washing ears, and changing clothes"
            ),
            optionsUrdu = listOf(
                "۱۔ پورا چہرہ دھونا، ۲۔ کہنیوں سمیت دونوں ہاتھ دھونا، ۳۔ سر کا مسح کرنا، ۴۔ ٹخنوں سمیت دونوں پاؤں دھونا",
                "مسواک کرنا، کلی کرنا، گردن کا مسح کرنا اور داڑھی کا خلال کرنا",
                "قبلہ رخ بیٹھنا، بسم اللہ پڑھنا، کانوں کا مسح کرنا اور تولیہ استعمال کرنا",
                "تین بار ہاتھ دھونا، نیت کرنا اور ترتیب قائم رکھنا"
            ),
            correctIndex = 0,
            explanation = "Surah Al-Ma'idah (5:6) explicitly mentions the 4 Fara'id of Wudu: (1) Washing the face, (2) Washing arms with elbows, (3) Wiping the head, and (4) Washing feet with ankles.",
            explanationUrdu = "سورۃ المائدہ کی آیت ۶ میں وضو کے چاروں فرائض صراحت کے ساتھ بیان ہوئے ہیں: چہرہ دھونا، کہنیوں سمیت بازو دھونا، سر کا مسح کرنا اور ٹخنوں سمیت پاؤں دھونا۔",
            category = "Fiqh & Ibadat",
            categoryUrdu = "فقہ و عبادات",
            arabicSnippet = "فَاغْسِلُوا وُجُوهَكُمْ وَأَيْدِيَكُمْ إِلَى الْمَرَافِقِ وَامْسَحُوا بِرُءُوسِكُمْ وَأَرْجُلَكُمْ إِلَى الْكَعْبَيْنِ",
            surahRef = "Surah Al-Ma'idah (5:6)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Three limbs are washed (Ghasl) and one is wiped (Masah).",
            hintUrdu = "وضو کے فرائض میں تین اعضا کا دھونا اور ایک عضو (سر) کا مسح کرنا شامل ہے۔"
        ),
        QuizQuestion(
            id = "q28",
            question = "How many categories of rightful recipients of Zakat (Masarif al-Zakat) are specified in Surah At-Tawbah (9:60), and what is the standard rate of Zakat on savings?",
            questionUrdu = "سورۃ التوبہ (آیت ۶۰) میں زکوٰۃ کے کل کتنے مصارف (مستحقین کی اقسام) بیان کیے گئے ہیں اور نصاب پر زکوٰۃ کی شرح کیا ہے؟",
            options = listOf(
                "8 categories of recipients • 2.5% (1/40th) after one lunar year (Hawl)",
                "5 categories of recipients • 10% every month",
                "12 categories of recipients • 5% every two years",
                "3 categories of recipients • 20% annually"
            ),
            optionsUrdu = listOf(
                "زکوٰۃ کے ۸ مصارف ہیں • سال گزرنے پر ڈھائی فیصد (2.5% یعنی چالیسواں حصہ)",
                "زکوٰۃ کے ۵ مصارف ہیں • دس فیصد ماہانہ",
                "زکوٰۃ کے ۱۲ مصارف ہیں • پانچ فیصد سالانہ",
                "زکوٰۃ کے ۳ مصارف ہیں • بیس فیصد سالانہ"
            ),
            correctIndex = 0,
            explanation = "Surah At-Tawbah (9:60) lists the 8 Masarif of Zakat: (1) Al-Fuqara, (2) Al-Masakin, (3) Al-'Amilina 'alayha, (4) Al-Mu'allafati Qulubuhum, (5) Fir-Riqab, (6) Al-Gharimin, (7) Fi Sabilillah, and (8) Ibn as-Sabil. The Nisab is 7.5 Tola (87.48g) gold or 52.5 Tola (612.36g) silver at 2.5%.",
            explanationUrdu = "سورۃ التوبہ (آیت ۶۰) میں زکوٰۃ کے ۸ مصارف مقرر فرمائے گئے ہیں: فقراء، مساکین، عاملینِ زکوٰۃ، مؤلفۃ القلوب، گردنیں چھڑانے میں، قرض دار (غارمین)، فی سبیل اللہ اور مسافر (ابن السبیل)۔ سونے کا نصاب ساڑھے سات تولہ اور چاندی کا ساڑھے باون تولہ ہے جس پر ڈھائی فیصد (چالیسواں حصہ) زکوٰۃ فرض ہے۔",
            category = "Fiqh & Ibadat",
            categoryUrdu = "فقہ و عبادات",
            arabicSnippet = "إِنَّمَا الصَّدَقَاتُ لِلْفُقَرَاءِ وَالْمَسَاكِينِ وَالْعَامِلِينَ عَلَيْهَا...",
            surahRef = "Surah At-Tawbah (9:60)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "Count the groups listed in 'Innamas-sadaqatu lil-fuqara'i wal-masakin...' (9:60).",
            hintUrdu = "آیت «إِنَّمَا الصَّدَقَاتُ لِلْفُقَرَاءِ وَالْمَسَاكِينِ» میں ۸ مستحق طبقات گنوائے گئے ہیں۔"
        ),
        QuizQuestion(
            id = "q29",
            question = "Which fundamental pillar of Hajj did the Prophet ﷺ highlight by saying: 'Al-Hajju Arafah' (Hajj is staying at Arafat)?",
            questionUrdu = "نبی کریم ﷺ نے «الْحَجُّ عَرَفَةُ» فرما کر کس عمل کو حج کا سب سے اعظم رکن قرار دیا ہے؟",
            options = listOf(
                "Wuquf-e-Arafat (Standing in supplication at the Plain of Arafat on 9th Dhul-Hijjah)",
                "Drinking Zamzam water",
                "Visiting Madinah Munawwarah",
                "Buying sacrificial animals"
            ),
            optionsUrdu = listOf(
                "وقوفِ عرفات (۹ ذوالحجہ کو میدانِ عرفات میں حاضر ہونا) — اور دوسرا رکن طوافِ زیارت ہے",
                "آبِ زمزم پینا",
                "منیٰ میں خیمہ لگانا",
                "احرام کی چادریں خریدنا"
            ),
            correctIndex = 0,
            explanation = "Wuquf-e-Arafat on the 9th of Dhul-Hijjah and Tawaf-e-Ziyarah are the essential Fard pillars (Arkan) of Hajj; without Wuquf-e-Arafat, Hajj is not valid.",
            explanationUrdu = "۹ ذوالحجہ کو میدانِ عرفات میں وقوف کرنا حج کا رکنِ اعظم ہے جس کے بغیر حج ادا نہیں ہوتا، اور اس کے ساتھ طوافِ زیارت (طوافِ افاضہ) حج کا دوسرا فرض رکن ہے۔",
            category = "Fiqh & Ibadat",
            categoryUrdu = "فقہ و عبادات",
            arabicSnippet = "الْحَجُّ عَرَفَةُ",
            surahRef = "Manasik al-Hajj (Surah 2:198)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It takes place on the 9th of Dhul-Hijjah (Yawm-e-Arafah).",
            hintUrdu = "یہ رکن ۹ ذوالحجہ (یومِ عرفہ) کو ادا کیا جاتا ہے۔"
        ),
        QuizQuestion(
            id = "q30",
            question = "Which verse of the Holy Quran explicitly proclaims the finality of Prophethood ('Khatam an-Nabiyyin' — Seal of the Prophets)?",
            questionUrdu = "قرآنِ مجید کی کس سورۃ اور آیت میں نبی اکرم ﷺ کے «خَاتَمَ النَّبِيِّينَ» (آخری نبی) ہونے کا قطعی اعلان فرمایا گیا ہے؟",
            options = listOf(
                "Surah Al-Ahzab, Verse 40 (33:40)",
                "Surah Al-Baqarah, Verse 100",
                "Surah Al-Kahf, Verse 50",
                "Surah Ar-Rahman, Verse 13"
            ),
            optionsUrdu = listOf(
                "سورۃ الاحزاب، آیت نمبر ۴۰ (وَلٰكِن رَّسُولَ اللَّهِ وَخَاتَمَ النَّبِيِّينَ)",
                "سورۃ البقرہ، آیت نمبر ۱۰۰",
                "سورۃ الکہف، آیت نمبر ۵۰",
                "سورۃ الرحمٰن، آیت نمبر ۱۳"
            ),
            correctIndex = 0,
            explanation = "Surah Al-Ahzab (33:40) declares: 'Muhammad is not the father of any of your men, but he is the Messenger of Allah and the Seal/Last of the Prophets (Khatam an-Nabiyyin).'",
            explanationUrdu = "سورۃ الاحزاب کی آیت نمبر ۴۰ عقیدۂ ختمِ نبوت کی قطعی نص ہے جس میں اللہ تعالیٰ نے حضور نبی کریم ﷺ کو «رَسُولَ اللَّهِ وَخَاتَمَ النَّبِيِّينَ» قرار دیا کہ آپ ﷺ کے بعد کوئی نیا نبی نہیں آئے گا۔",
            category = "Aqidah & Tawheed",
            categoryUrdu = "عقائد و توحید",
            arabicSnippet = "مَّا كَانَ مُحَمَّدٌ أَبَا أَحَدٍ مِّن رِّجَالِكُمْ وَلٰكِن رَّسُولَ اللَّهِ وَخَاتَمَ النَّبِيِّينَ",
            surahRef = "Surah Al-Ahzab (33:40)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "It is verse 40 of the 33rd Surah of the Quran.",
            hintUrdu = "یہ قرآنِ پاک کی ۳۳ ویں سورۃ (الاحزاب) کی آیت نمبر ۴۰ ہے۔"
        ),
        QuizQuestion(
            id = "q31",
            question = "What are the Six Articles of Faith (Arkan al-Iman) mentioned in the Quran (Surah Al-Baqarah 2:285 & An-Nisa 4:136) and Hadith?",
            questionUrdu = "قرآن و سنت کی روشنی میں ایمانِ مفصل کے چھ بنیادی ارکان (ارکانِ ایمان) کون سے ہیں؟",
            options = listOf(
                "Belief in Allah, His Angels, His Revealed Books, His Messengers, the Last Day (Akhirah), and Divine Decree (Al-Qadr)",
                "Wealth, Kingdom, Lineage, Eloquence, Travel, and Poetry",
                "Only belief in God without prophets or scriptures",
                "Astrology, philosophy, logic, and geometry"
            ),
            optionsUrdu = listOf(
                "اللہ پر، اس کے فرشتوں پر، اس کی کتابوں پر، اس کے رسولوں پر، یومِ آخرت پر اور تقدیر کے خیر و شر پر ایمان لانا",
                "مال، سلطنت، نسب، فصاحت، سفر اور شاعری",
                "صرف وجودِ باری تعالیٰ کا اقرار بغیر رسالت و آخرت کے",
                "فلسفہ، منطق، ہیئت اور ریاضی"
            ),
            correctIndex = 0,
            explanation = "Surah Al-Baqarah (2:177 & 2:285) and Hadith Jibril establish the six pillars of Iman: Allah, Mala'ikah (Angels), Kutub (Scriptures), Rusul (Messengers), Yawm al-Akhir (Judgment Day), and Qadr (Divine Decree).",
            explanationUrdu = "سورۃ البقرہ (آیت ۲۸۵) اور حدیثِ جبریل کے مطابق ایمان کے چھ بنیادی عقائد یہ ہیں: توحیدِ الٰہی، ملائکہ، آسمانی کتب، انبیاء و رسل، یومِ آخرت اور تقدیرِ الٰہی۔",
            category = "Aqidah & Tawheed",
            categoryUrdu = "عقائد و توحید",
            arabicSnippet = "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ",
            surahRef = "Surah Al-Baqarah (2:285)",
            surahNumber = 2,
            ayahNumber = 286,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Recite Iman-e-Mufassal: Aamantu billahi wa mala'ikatihi wa kutubihi...",
            hintUrdu = "ایمانِ مفصل کے الفاظ یاد کریں: آمَنْتُ بِاللّٰهِ وَمَلَائِكَتِهِ وَكُتُبِهِ..."
        ),
        QuizQuestion(
            id = "q32",
            question = "Which four major Revealed Scriptures (Al-Kutub as-Samawiyyah) and their respective Prophets are explicitly named in the Quran?",
            questionUrdu = "چار مشہور آسمانی کتابیں کون سی ہیں اور وہ کن جلیل القدر پیغمبروں پر نازل ہوئیں؟",
            options = listOf(
                "Tawrat (Musa AS), Zabur (Dawud AS), Injil (Isa AS), and Holy Quran (Muhammad ﷺ)",
                "Tawrat (Yusuf AS), Zabur (Nuh AS), Injil (Yahya AS), and Quran (Ibrahim AS)",
                "Suhuf (Adam AS), Zabur (Musa AS), Injil (Dawud AS), and Tawrat (Isa AS)",
                "Only two scriptures were ever revealed"
            ),
            optionsUrdu = listOf(
                "تورات (حضرت موسیٰؑ)، زبور (حضرت داؤدؑ)، انجیل (حضرت عیسیٰؑ) اور قرآنِ مجید (حضرت محمد مصطفیٰ ﷺ)",
                "تورات (حضرت یوسفؑ)، زبور (حضرت نوحؑ)، انجیل (حضرت یحییٰؑ) اور قرآن (حضرت ابراہیمؑ)",
                "صحیفے (حضرت آدمؑ)، زبور (حضرت موسیٰؑ) اور تورات (حضرت عیسیٰؑ)",
                "صرف دو کتابیں نازل ہوئیں"
            ),
            correctIndex = 0,
            explanation = "Besides the Suhuf of Ibrahim and Musa (AS), the four great books are the Tawrat revealed to Musa (AS), the Zabur revealed to Dawud (AS), the Injil revealed to Isa (AS), and the final protected book, the Holy Quran, revealed to Prophet Muhammad ﷺ.",
            explanationUrdu = "صحائفِ ابراہیم و موسیٰ کے علاوہ چار بڑی آسمانی کتابیں یہ ہیں: حضرت موسیٰ علیہ السلام پر تورات، حضرت داؤد علیہ السلام پر زبور، حضرت عیسیٰ علیہ السلام پر انجیل، اور خاتم النبیین حضرت محمد ﷺ پر آخری اور محفوظ کتاب قرآنِ مجید۔",
            category = "Aqidah & Tawheed",
            categoryUrdu = "عقائد و توحید",
            arabicSnippet = "وَآتَيْنَا دَاوُودَ زَبُورًا ... وَأَنزَلَ التَّوْرَاةَ وَالْإِنجِيلَ ... وَأَنزَلَ الْفُرْقَانَ",
            surahRef = "Surah Aal-e-Imran (3:3-4)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "See Surah Aal-e-Imran (3:3-4) and Surah An-Nisa (4:163).",
            hintUrdu = "سورۃ آلِ عمران (آیت ۳-۴) اور سورۃ النساء (آیت ۱۶۳) میں ان کا ذکر ہے۔"
        ),
        QuizQuestion(
            id = "q33",
            question = "Which Prophet's complete life story is narrated in a single continuous Surah and titled by Allah as 'Ahsan al-Qasas' (The Best of Stories)?",
            questionUrdu = "کس جلیل القدر پیغمبر کا پورا واقعہ ایک ہی سورۃ میں تسلسل کے ساتھ بیان ہوا ہے اور اللہ تعالیٰ نے اسے «أَحْسَنَ الْقَصَصِ» (سب سے بہترین قصہ) قرار دیا ہے؟",
            options = listOf(
                "Prophet Yusuf (AS) in Surah Yusuf (Surah 12)",
                "Prophet Nuh (AS) in Surah Nuh (Surah 71)",
                "Prophet Ibrahim (AS) in Surah Ibrahim (Surah 14)",
                "Prophet Yunus (AS) in Surah Yunus (Surah 10)"
            ),
            optionsUrdu = listOf(
                "حضرت یوسف علیہ السلام کا واقعہ (سورۃ یوسف، سورۃ نمبر ۱۲)",
                "حضرت نوح علیہ السلام کا واقعہ (سورۃ نوح)",
                "حضرت ابراہیم علیہ السلام کا واقعہ (سورۃ ابراہیم)",
                "حضرت یونس علیہ السلام کا واقعہ (سورۃ یونس)"
            ),
            correctIndex = 0,
            explanation = "Surah Yusuf (12:3) calls the story of Prophet Yusuf (AS) 'Ahsan al-Qasas' because it moves from envy, separation, prison, and trial to patience, chastity, forgiveness, royal authority, and family reunion.",
            explanationUrdu = "سورۃ یوسف (آیت ۳) میں حضرت یوسف علیہ السلام کے واقعے کو «أَحْسَنَ الْقَصَصِ» فرمایا گیا کیونکہ اس میں صبر، پاکدامنی، عفو و درگزر، توکل اور آزمائش کے بعد عزت و سلطنت ملنے کے بے شمار عبرت انگیز اسباق جمع ہیں۔",
            category = "Qisas al-Anbiya",
            categoryUrdu = "قصص الانبیاء",
            arabicSnippet = "نَحْنُ نَقُصُّ عَلَيْكَ أَحْسَنَ الْقَصَصِ بِمَا أَوْحَيْنَا إِلَيْكَ هٰذَا الْقُرْآنَ",
            surahRef = "Surah Yusuf (12:3)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "He interpreted the dream of the King of Egypt and forgave his brothers saying 'La tathriba alaykumul-yawm'.",
            hintUrdu = "آپ علیہ السلام نے عزیزِ مصر کے خواب کی تعبیر بتائی اور بھائیوں کو «لَا تَثْرِيبَ عَلَيْكُمُ الْيَوْمَ» کہہ کر معاف فرمایا۔"
        ),
        QuizQuestion(
            id = "q34",
            question = "Which accepted Quranic supplication (Tasbih) did Prophet Yunus (AS) recite in the belly of the whale, recorded in Surah Al-Anbiya (21:87)?",
            questionUrdu = "حضرت یونس علیہ السلام نے مچھلی کے پیٹ کی تاریکیوں میں کون سی مقبول تسبیح و دعا پڑھی جس کا ذکر سورۃ الانبیاء (آیت ۸۷) میں ہے؟",
            options = listOf(
                "La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin (There is no deity except You; exalted are You! Indeed, I have been of the wrongdoers)",
                "Rabbana atina fid-dunya hasanatan",
                "Rabbi zidni 'ilma",
                "Hasbunallahu wa ni'mal-Wakil"
            ),
            optionsUrdu = listOf(
                "لَا إِلٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ (آیتِ کریمہ)",
                "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً",
                "رَبِّ زِدْنِي عِلْمًا",
                "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ"
            ),
            correctIndex = 0,
            explanation = "In Surah Al-Anbiya (21:87-88), Allah states that He answered Dhun-Nun (Yunus AS) and delivered him from distress, adding: 'And thus do We save the believers!'",
            explanationUrdu = "سورۃ الانبیاء (آیت ۸۷-۸۸) میں اللہ تعالیٰ نے فرمایا کہ ہم نے حضرت یونس (ذوالنون) علیہ السلام کی پکار سن لی اور انہیں غم سے نجات دی، اور آخر میں خوشخبری دی: «وَكَذٰلِكَ نُنجِي الْمُؤْمِنِينَ» (اور ہم ایمان والوں کو اسی طرح نجات دیتے ہیں)۔",
            category = "Qisas al-Anbiya",
            categoryUrdu = "قصص الانبیاء",
            arabicSnippet = "لَّا إِلٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
            surahRef = "Surah Al-Anbiya (21:87)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Known across the Muslim world as 'Ayat-e-Karimah'.",
            hintUrdu = "یہ دعا «آیتِ کریمہ» کے نام سے مشہور ہے۔"
        ),
        QuizQuestion(
            id = "q35",
            question = "Which two Prophets raised the foundations of the Sacred Ka'bah in Makkah while praying 'Rabbana taqabbal minna' (Surah Al-Baqarah 2:127)?",
            questionUrdu = "سورۃ البقرہ (آیت ۱۲۷) کے مطابق کن دو پیغمبروں نے خانہ کعبہ کی بنیادیں اٹھاتے ہوئے «رَبَّنَا تَقَبَّلْ مِنَّا» کی دعا مانگی؟",
            options = listOf(
                "Prophet Ibrahim (AS) and his son Prophet Isma'il (AS)",
                "Prophet Musa (AS) and Prophet Harun (AS)",
                "Prophet Dawud (AS) and Prophet Sulayman (AS)",
                "Prophet Zakariyya (AS) and Prophet Yahya (AS)"
            ),
            optionsUrdu = listOf(
                "حضرت ابراہیم خلیل اللہ اور حضرت اسماعیل ذبیح اللہ علیہما السلام",
                "حضرت موسیٰ اور حضرت ہارون علیہما السلام",
                "حضرت داؤد اور حضرت سلیمان علیہما السلام",
                "حضرت زکریا اور حضرت یحییٰ علیہما السلام"
            ),
            correctIndex = 0,
            explanation = "Surah Al-Baqarah (2:127) describes how Ibrahim and Isma'il (peace be upon them) built the House of Allah while humbling themselves in prayer for acceptance.",
            explanationUrdu = "سورۃ البقرہ (آیت ۱۲۷) میں بیان ہوا ہے کہ جب حضرت ابراہیم اور حضرت اسماعیل علیہما السلام بیت اللہ کی دیواریں اٹھا رہے تھے تو کمالِ عاجزی سے دعا مانگ رہے تھے: اے ہمارے رب! ہم سے یہ خدمت قبول فرما۔",
            category = "Qisas al-Anbiya",
            categoryUrdu = "قصص الانبیاء",
            arabicSnippet = "وَإِذْ يَرْفَعُ إِبْرَاهِيمُ الْقَوَاعِدَ مِنَ الْبَيْتِ وَإِسْمَاعِيلُ رَبَّنَا تَقَبَّلْ مِنَّا",
            surahRef = "Surah Al-Baqarah (2:127)",
            surahNumber = 2,
            ayahNumber = 255,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "The father and son whose legacy is commemorated during Hajj.",
            hintUrdu = "یہ وہ باپ بیٹا ہیں جن کی سنتیں حج اور قربانی میں زندہ کی جاتی ہیں۔"
        ),
        QuizQuestion(
            id = "q36",
            question = "Who was the companion with the Prophet ﷺ in Cave Thawr during Hijrah, honored in Surah At-Tawbah (9:40) with 'La tahzan innallaha ma'ana'?",
            questionUrdu = "سفرِ ہجرت کے دوران غارِ ثور میں نبی کریم ﷺ کے رفیقِ غار کون سے صحابی تھے جن کا ذکر سورۃ التوبہ (آیت ۴۰) میں «لَا تَحْزَنْ إِنَّ اللَّهَ مَعَنَا» کے الفاظ سے ہوا؟",
            options = listOf(
                "Sayyiduna Abu Bakr as-Siddiq (RA) — the First Caliph of Islam",
                "Sayyiduna Umar ibn al-Khattab (RA)",
                "Sayyiduna Uthman ibn Affan (RA)",
                "Sayyiduna Khalid ibn al-Walid (RA)"
            ),
            optionsUrdu = listOf(
                "خلیفۂ اول سیدنا ابو بکر صدیق رضی اللہ عنہ (ثانی اثنین)",
                "سیدنا عمر فاروق رضی اللہ عنہ",
                "سیدنا عثمان غنی رضی اللہ عنہ",
                "سیدنا خالد بن ولید رضی اللہ عنہ"
            ),
            correctIndex = 0,
            explanation = "Surah At-Tawbah (9:40) explicitly honors Sayyiduna Abu Bakr as-Siddiq (RA) as 'Sahibihi' (His Companion) and 'Thani Ithnayn' (the second of the two in the cave).",
            explanationUrdu = "سورۃ التوبہ (آیت ۴۰) میں سیدنا صدیق اکبر رضی اللہ عنہ کی صحابیت اور معیت کا نصِ قطعی سے اعلان کیا گیا اور آپ نے اپنے دورِ خلافت میں حضرت زید بن ثابت رضی اللہ عنہ کے ذریعے قرآنِ مجید کو ایک مصحف میں جمع کرایا۔",
            category = "Sahabah & History",
            categoryUrdu = "صحابہ و تاریخ",
            arabicSnippet = "إِذْ هُمَا فِي الْغَارِ إِذْ يَقُولُ لِصَاحِبِهِ لَا تَحْزَنْ إِنَّ اللَّهَ مَعَنَا",
            surahRef = "Surah At-Tawbah (9:40)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "He is known as 'Yar-e-Ghar' and 'As-Siddiq'.",
            hintUrdu = "آپ رضی اللہ عنہ کو «یارِ غار» اور «ثانی اثنین» کے لقب سے یاد کیا جاتا ہے۔"
        ),
        QuizQuestion(
            id = "q37",
            question = "Why is the Third Rightly Guided Caliph, Sayyiduna Uthman ibn Affan (RA), honored with the titles 'Dhun-Nurayn' and 'Jami' al-Quran'?",
            questionUrdu = "خلیفۂ سوم سیدنا عثمانِ غنی رضی اللہ عنہ کو «ذوالنورین» اور «جامع القرآن» کے القاب سے کیوں یاد کیا جاتا ہے؟",
            options = listOf(
                "Because two daughters of the Prophet ﷺ (Ruqayyah & Umm Kulthum RA) were married to him one after another, and he standardized the official Mushaf copies across the Islamic world",
                "Because he conquered Persia and Rome",
                "Because he introduced the Hijri calendar",
                "Because he built the city of Kufa"
            ),
            optionsUrdu = listOf(
                "کیونکہ یکے بعد دیگرے حضور ﷺ کی دو صاحبزادیاں (حضرت رقیہ اور حضرت ام کلثوم رضی اللہ عنہما) آپ کے نکاح میں آئیں، اور آپ نے امت کو قراءتِ متواترہ والے مصاحفِ عثمانیہ پر جمع فرمایا",
                "کیونکہ آپ نے ہجری کیلنڈر جاری فرمایا",
                "کیونکہ آپ نے کوفہ اور بصرہ آباد کیے",
                "کیونکہ آپ نے بیت المال کا محکمہ قائم کیا"
            ),
            correctIndex = 0,
            explanation = "No human in history from Adam (AS) to the Last Day ever married two daughters of a Prophet except Sayyiduna Uthman (RA), earning him the title 'Dhun-Nurayn' (Possessor of Two Lights). He also prepared the official Uthmani Mushafs sent to all provinces.",
            explanationUrdu = "سیدنا عثمان غنی رضی اللہ عنہ کے سوا تاریخِ انسانی میں کسی شخص کے نکاح میں کسی نبی کی دو بیٹیاں نہیں آئیں، اس لیے آپ کو «ذوالنورین» کہتے ہیں؛ اور آپ نے اپنے عہدِ خلافت میں پوری امتِ مسلمہ کو مصحفِ عثمانی پر متحد فرما کر «جامع القرآن» کا لقب پایا۔",
            category = "Sahabah & History",
            categoryUrdu = "صحابہ و تاریخ",
            arabicSnippet = "ذُو النُّورَيْنِ وَجَامِعُ الْقُرْآنِ عُثْمَانُ بْنُ عَفَّانَ رَضِيَ اللَّهُ عَنْهُ",
            surahRef = "History of the Rightly Guided Caliphs",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "'Dhun-Nurayn' literally means 'Possessor of the Two Lights'.",
            hintUrdu = "«ذوالنورین» کے معنی ہیں دو نوروں والا۔"
        ),
        QuizQuestion(
            id = "q38",
            question = "What does the term 'Al-Asharah al-Mubasharah' refer to in Islamic history and Hadith?",
            questionUrdu = "اصطلاحِ حدیث اور تاریخِ اسلام میں «عشرہ مبشرہ» سے کون سے صحابہ کرام مراد ہیں؟",
            options = listOf(
                "The Ten Noble Companions who were given glad tidings of Paradise by name in a single Hadith of the Prophet ﷺ",
                "The ten scribes who wrote letters to kings",
                "The ten commanders of the Battle of Tabuk",
                "The ten jurists of Madinah"
            ),
            optionsUrdu = listOf(
                "وہ دس جلیل القدر صحابہ کرام جنہیں نبی کریم ﷺ نے دنیا ہی میں ایک ہی حدیث میں نام لے کر جنت کی بشارت عطا فرمائی",
                "بادشاہوں کو خطوط لکھنے والے دس کاتبین",
                "غزوۂ تبوک کے دس سالار",
                "مدینہ منورہ کے دس فقہا"
            ),
            correctIndex = 0,
            explanation = "Recorded in Jami' at-Tirmidhi and Sunan Abi Dawud, the Ten Promised Paradise are: Abu Bakr, Umar, Uthman, Ali, Talhah, Zubayr, Abdur-Rahman ibn Awf, Sa'd ibn Abi Waqqas, Sa'id ibn Zayd, and Abu Ubaydah ibn al-Jarrah (may Allah be pleased with them all).",
            explanationUrdu = "جامع ترمذی اور سنن ابی داؤد کی حدیث کے مطابق عشرہ مبشرہ میں چاروں خلفائے راشدین (ابوبکر، عمر، عثمان، علی) کے علاوہ حضرت طلحہ، حضرت زبیر، حضرت عبدالرحمٰن بن عوف، حضرت سعد بن ابی وقاص، حضرت سعید بن زید اور حضرت ابوعبیدہ بن الجراح رضی اللہ عنہم شامل ہیں۔",
            category = "Sahabah & History",
            categoryUrdu = "صحابہ و تاریخ",
            arabicSnippet = "أَبُو بَكْرٍ فِي الْجَنَّةِ، وَعُمَرُ فِي الْجَنَّةِ، وَعُثْمَانُ فِي الْجَنَّةِ، وَعَلِيٌّ فِي الْجَنَّةِ...",
            surahRef = "Jami' at-Tirmidhi (#3747)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "'Asharah' means Ten, and 'Mubasharah' means Given Glad Tidings.",
            hintUrdu = "عربی میں «عشرہ» دس کو اور «مبشرہ» خوشخبری دیے گئے نفوس کو کہتے ہیں۔"
        ),
        QuizQuestion(
            id = "q39",
            question = "In the science of Tajweed, what are the FOUR rules of Noon Sakinah (نْ) and Tanween (ـً ـٍ ـٌ)?",
            questionUrdu = "علمِ تجوید میں نون ساکن (نْ) اور تنوین (ـً ـٍ ـٌ) کے چار بنیادی قواعد کون سے ہیں؟",
            options = listOf(
                "Izhar (Clear pronunciation), Idgham (Merging), Iqlab (Changing to Meem), and Ikhfa (Nasal concealment)",
                "Raf', Nasb, Jarr, and Jazm",
                "Madd, Waqf, Saktah, and Tashdeed",
                "Tafkhim, Tarqiq, Imalah, and Ishmam"
            ),
            optionsUrdu = listOf(
                "۱۔ اظہارِ حلقی، ۲۔ ادغام (یرملون)، ۳۔ اقلاب (ب)، ۴۔ اخفائے حقیقی",
                "رفع، نصب، جر اور جزم",
                "مد، وقف، سکتہ اور تشدید",
                "تفخیم، ترقیق، امالہ اور اشمام"
            ),
            correctIndex = 0,
            explanation = "Every Noon Sakinah or Tanween in the Quran is governed by one of 4 rules based on the letter following it: Izhar (6 throat letters: ء ه ع ح غ خ), Idgham (6 letters of يرملون), Iqlab (letter ب), or Ikhfa (the remaining 15 letters).",
            explanationUrdu = "تجوید القرآن میں نون ساکن اور تنوین کے چار احکام ہیں: حروفِ حلقی (ء ہ ع ح غ خ) آئیں تو اظہار، حروفِ «یرملون» آئیں تو ادغام، حرف «ب» آئے تو اقلاب، اور باقی ۱۵ حروف آئیں تو اخفائے حقیقی ہوتا ہے۔",
            category = "Tajweed & Grammar",
            categoryUrdu = "تجوید و لغت",
            arabicSnippet = "لِلنُّونِ إِنْ تَسْكُنْ وَلِلتَّنْوِينِ ۞ أَرْبَعُ أَحْكَامٍ فَخُذْ تَبْيِينِي",
            surahRef = "Tuhfat al-Atfal (Tajweed)",
            surahNumber = 1,
            ayahNumber = 1,
            difficulty = "Medium",
            difficultyUrdu = "درمیانہ",
            hint = "Taught in Tuhfat al-Atfal: Izhar, Idgham, Iqlab, Ikhfa.",
            hintUrdu = "تحفۃ الاطفال کا مشہور اصول: اظہار، ادغام، اقلاب اور اخفاء۔"
        ),
        QuizQuestion(
            id = "q40",
            question = "In Tajweed, which five letters form the group of 'Qalqalah' (echoing bounce when Sukoon is placed on them)?",
            questionUrdu = "علمِ تجوید میں «حروفِ قلقلہ» کل کتنے ہیں اور ان کا مجموعہ کس لفظ سے یاد رکھا جاتا ہے؟",
            options = listOf(
                "5 letters collected in 'Qutb Jad' (ق ط ب ج د)",
                "6 letters collected in 'Yarmaloon' (ي ر م ل و ن)",
                "7 letters collected in 'Khaussa Daghdin Qiz'",
                "3 letters of Madd (ا و ي)"
            ),
            optionsUrdu = listOf(
                "۵ حروف جن کا مجموعہ «قُطْبُ جَدٍّ» (ق، ط، ب، ج، د) ہے",
                "۶ حروف جن کا مجموعہ «یَرْمَلُونَ» ہے",
                "۷ حروفِ مستعلیہ (خُصَّ ضَغْطٍ قِظْ)",
                "۳ حروفِ مدہ (ا، و، ی)"
            ),
            correctIndex = 0,
            explanation = "When any of the 5 letters of 'Qutb Jad' (ق ط ب ج د) has a Sukoon—such as at the end of verses in Surah Al-Ikhlas (Ahad, Samad, Yalid, Yulad) or Surah Al-Falaq (Falaq, Khalaq, Waqab)—it is pronounced with a clear echoing bounce (Qalqalah).",
            explanationUrdu = "حروفِ قلقلہ ۵ ہیں جن کا مجموعہ «قُطْبُ جَدٍّ» (ق، ط، ب، ج، د) ہے۔ جب یہ ساکن ہوں (جیسے سورۃ الاخلاص میں أَحَدْ، الصَّمَدْ، يَلِدْ، يُولَدْ اور سورۃ الفلق میں الْفَلَقْ) تو مخرج میں جنبش اور گونج پیدا ہوتی ہے۔",
            category = "Tajweed & Grammar",
            categoryUrdu = "تجوید و لغت",
            arabicSnippet = "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ",
            surahRef = "Tajweed Rules (Qutb Jad)",
            surahNumber = 112,
            ayahNumber = 1,
            difficulty = "Easy",
            difficultyUrdu = "آسان",
            hint = "Look at the final letters of Surah Al-Ikhlas (Dal) and Surah Al-Falaq (Qaf, Ba).",
            hintUrdu = "سورۃ الاخلاص کے آخری حرف (د) اور سورۃ الفلق کے آخری حروف (ق، ب) اسی مجموعے میں شامل ہیں۔"
        )
    )



    data class DailyReflection(
        val ayah: Ayah,
        val surahName: String,
        val contemplationPrompt: String,
        val practicalAction: String
    )

    val dailyReflections: List<DailyReflection> = listOf(
        DailyReflection(
            ayah = QuranAyahDataset.getAyahsForSurah(94)[4],
            surahName = "Al-Inshirah",
            contemplationPrompt = "Reflect on a past challenge that felt overwhelming. How did Allah weave ease, resilience, or unexpected lessons into that experience?",
            practicalAction = "Identify one current stressor, make heartfelt Dua, and take one actionable step trusting in divine ease."
        ),
        DailyReflection(
            ayah = QuranAyahDataset.getAyahsForSurah(1)[4],
            surahName = "Al-Fatihah",
            contemplationPrompt = "Are there areas in your daily routine where you rely excessively on your own energy without asking for Allah's aid (Isti'anah)?",
            practicalAction = "Begin every major task today by whispering 'Bismillah' with conscious intention and reliance upon God."
        ),
        DailyReflection(
            ayah = QuranAyahDataset.getAyahsForSurah(103)[2],
            surahName = "Al-'Asr",
            contemplationPrompt = "How can you cultivate mutual encouragement of truth and patience with your family, friends, or colleagues this week?",
            practicalAction = "Send an uplifting, sincere message of encouragement or beneficial Islamic reminder to someone in your circle."
        ),
        DailyReflection(
            ayah = QuranAyahDataset.getAyahsForSurah(112)[0],
            surahName = "Al-Ikhlas",
            contemplationPrompt = "How does meditating on Allah's absolute oneness and self-sufficiency free the heart from seeking validation from created beings?",
            practicalAction = "Perform one secret charitable deed or private prayer purely for Allah's pleasure, known only to Him."
        )
    )
}
