package com.example.data.dataset

import com.example.data.model.Ayah
import com.example.data.model.ScholarType
import com.example.data.model.Surah

object QuranAyahDataset {

    val bundledVersesBySurah: Map<Int, List<Ayah>> = mapOf(
        // ==========================================
        // 1. SURAH AL-FATIHAH (All 7 Ayahs)
        // ==========================================
        1 to listOf(
            Ayah(
                surahNumber = 1,
                ayahNumber = 1,
                textArabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                transliteration = "Bismillāhir-Raḥmānir-Raḥīm",
                translation = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
                juz = 1,
                page = 1,
                keyLesson = "Commence every noble endeavor seeking divine blessing and reminding yourself of God's pervasive mercy.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The Basmalah begins every chapter of the Quran except Surah At-Tawbah. It carries the essential lesson that the believer should begin all permissible actions by seeking the blessed name of Allah. 'Ar-Rahman' signifies the all-encompassing mercy for the entire creation, while 'Ar-Rahim' denotes the specialized, permanent mercy reserved for the believers in the hereafter.",
                    ScholarType.AL_JALALAYN to "I begin with the Name of Allah, who is 'Ar-Rahman'—the Possessor of absolute mercy for all creatures in this world—and 'Ar-Rahim'—the Granter of special mercy to the righteous in the world to come.",
                    ScholarType.AS_SAADI to "Starting with the Name of Allah invokes His divine help and recognizes that all good actions are only made possible through Him. It conditions the heart to remain humble and conscious of the Creator's unconditional benevolence.",
                    ScholarType.MAARIFUL_QURAN to "The Basmalah provides a psychological anchor. When a believer mentions Allah's name at the outset of any undertaking, three blessings occur: 1) Protection from evil intentions, 2) Divine assistance throughout the task, and 3) Spiritual reward even in mundane daily matters."
                )
            ),
            Ayah(
                surahNumber = 1,
                ayahNumber = 2,
                textArabic = "الْحَمْدُ لِلّٰهٖ رَبِّ الْعَالَمِيْنَ",
                transliteration = "Al-ḥamdu lillāhi Rabbil-'ālamīn",
                translation = "[All] praise is [due] to Allah, Lord of the worlds.",
                juz = 1,
                page = 1,
                keyLesson = "True gratitude (Hamd) combines profound praise with boundless love and veneration for our Sustainer.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/2.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Al-Hamd expresses complete and total praise and gratitude that belongs purely to Allah alone. 'Rabb' means the Sovereign Owner, Master, Caregiver, and Sustainer of everything that exists in the heavens and the earth.",
                    ScholarType.AL_JALALAYN to "'All praise' is an affirmative statement expressing that Allah alone deserves gratitude from all of creation. 'Al-Alamin' represents all existing realms: humans, angels, jinn, animals, and celestial spheres.",
                    ScholarType.AS_SAADI to "Praising Allah includes praising His supreme names, flawless attributes, and the countless visible and invisible favors He bestows on mankind. Acknowledging Him as Rabb implies He nurtures humanity spiritually through guidance and revelation.",
                    ScholarType.MAARIFUL_QURAN to "The phrase begins with praise before supplication. In Islamic etiquette of prayer (Adab ad-Dua), one first extols the boundless generosity and lordship of the Divine before presenting personal requests."
                )
            ),
            Ayah(
                surahNumber = 1,
                ayahNumber = 3,
                textArabic = "الرَّحْمٰنِ الرَّحِيْمِ",
                transliteration = "Ar-Raḥmānir-Raḥīm",
                translation = "The Entirely Merciful, the Especially Merciful.",
                juz = 1,
                page = 1,
                keyLesson = "Divine authority is grounded primarily in boundless mercy and gentle compassion, not harsh tyranny.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/3.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "After mentioning His Lordship (Rabbil-'Alamin) which evokes majestic awe and fear, Allah immediately follows with His attributes of ultimate mercy (Ar-Rahman ar-Rahim) to instill hope, balancing fear (Khawf) with hope (Raja).",
                    ScholarType.AL_JALALAYN to "Reiteration of His mercy to emphasize that His dominion over the worlds is administered through benevolence, sustenance, and forbearance.",
                    ScholarType.AS_SAADI to "These two majestic attributes reveal that mercy is Allah's core characteristic. His mercy encompasses all things and precedes His wrath, inviting the sinner to repent and the righteous to strive.",
                    ScholarType.MAARIFUL_QURAN to "This pairing teaches leaders, parents, and teachers that authority and sovereignty must always be tempered and governed by deep kindness, patience, and compassion."
                )
            ),
            Ayah(
                surahNumber = 1,
                ayahNumber = 4,
                textArabic = "مَالِكِ يَوْمِ الدِّيْنِ",
                transliteration = "Māliki Yawmid-Dīn",
                translation = "Sovereign of the Day of Recompense.",
                juz = 1,
                page = 1,
                keyLesson = "Remembering the Day of Judgment instills accountability, moral discipline, and hope for absolute justice.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/4.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "On that Day, all earthly kings and monarchs will possess no authority whatsoever. As Allah proclaims: 'To whom belongs the kingdom this Day? To Allah, the One, the Subduer.' Yawm ad-Din is the Day of Judgment and Accountability.",
                    ScholarType.AL_JALALAYN to "'Malik' (Sovereign) of the Day when every soul will be recompensed with exact precision according to their deeds—good for good, and evil for evil.",
                    ScholarType.AS_SAADI to "Singling out His Sovereignty on Judgment Day highlights that while people may claim temporary ownership in this world, on the Last Day all illusions of autonomy vanish and all stand equal before the ultimate King.",
                    ScholarType.MAARIFUL_QURAN to "Belief in the Day of Recompense is the greatest ethical deterrent against injustice, fraud, and cruelty. When human laws fail, divine justice remains infallible."
                )
            ),
            Ayah(
                surahNumber = 1,
                ayahNumber = 5,
                textArabic = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِيْنُ",
                transliteration = "Iyyāka na'budu wa iyyāka nasta'īn",
                translation = "It is You we worship and You we ask for help.",
                juz = 1,
                page = 1,
                keyLesson = "Pure monotheism: Dedicate all worship exclusively to Allah and rely on His divine assistance for everything.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "This verse shifts from third-person description to direct, intimate second-person dialogue with Allah ('It is You...'). Worship (Ibadah) comes before asking for help (Isti'anah), because fulfilling Allah's right comes before asking for one's own needs.",
                    ScholarType.AL_JALALAYN to "We single You out exclusively for our worship, and we depend upon You alone for strength in our devotions and daily affairs.",
                    ScholarType.AS_SAADI to "This is the core pivot of the Quran. 'Iyyaka na'budu' frees the believer from shirk (associating partners with God), and 'Iyyaka nasta'in' frees the believer from pride, arrogance, and reliance on oneself.",
                    ScholarType.MAARIFUL_QURAN to "Using the plural pronoun 'we worship' signifies communal solidarity in the Muslim Ummah. Even when praying alone, the believer prays as part of a global community of righteous worshippers."
                )
            ),
            Ayah(
                surahNumber = 1,
                ayahNumber = 6,
                textArabic = "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ",
                transliteration = "Ihdinaṣ-ṣirāṭal-mustaqīm",
                translation = "Guide us to the straight path -",
                juz = 1,
                page = 1,
                keyLesson = "Guidance is humanity's most urgent need; even the most devout must constantly pray for steadfastness on truth.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Guidance here means both 'Hidayat al-Irshad' (showing the path of truth) and 'Hidayat at-Tawfiq' (granting the inner strength to remain steadfast upon it until death). The straight path is the Quran, Islam, and the Sunnah of the Prophet.",
                    ScholarType.AL_JALALAYN to "Direct us, inspire us, and keep us firm on the clear and balanced path that leads directly to Your pleasure and Paradise.",
                    ScholarType.AS_SAADI to "The Sirat al-Mustaqim is the moderate middle path: combining beneficial knowledge with righteous action, avoiding extremism on one hand and negligence on the other.",
                    ScholarType.MAARIFUL_QURAN to "Why does a believer who is already Muslim ask for guidance in every prayer? Because guidance has infinite depths: we need continuous protection from missteps, increased illumination, and final perseverance."
                )
            ),
            Ayah(
                surahNumber = 1,
                ayahNumber = 7,
                textArabic = "صِرَاطَ الَّذِيْنَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوْبِ عَلَيْهِمْ وَلَا الضَّالِّيْنَ",
                transliteration = "Ṣirāṭal-ladhīna an'amta 'alayhim ghayril-maghḍūbi 'alayhim walāḍ-ḍāllīn",
                translation = "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.",
                juz = 1,
                page = 1,
                keyLesson = "Seek role models among the prophets, truthful, martyrs, and righteous—avoiding arrogant defiance and ignorant deviation.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Those bestowed with favor are the four noble categories mentioned in Surah An-Nisa: the Prophets, the Truthful (Siddiqin), the Martyrs (Shuhada), and the Righteous (Salihin). Those who earned anger knew the truth but rebelled, while the astray acted without knowledge.",
                    ScholarType.AL_JALALAYN to "Keep us on the path of the guided righteous, not those who were cursed for stubborn defiance, nor those who lost the way through misguided innovation and ignorance.",
                    ScholarType.AS_SAADI to "Humanity is divided into three groups: 1) Those who know truth and act on it (Favored), 2) Those who know truth and reject it (Earned anger), and 3) Those who act without knowledge (Astray). The Quran teaches us to embody authentic knowledge coupled with righteous action.",
                    ScholarType.MAARIFUL_QURAN to "Following the Quran concludes with Amin ('O Allah, accept'). This verse highlights that spiritual growth requires learning from living righteous teachers rather than relying on abstract individual speculation."
                )
            )
        ),

        // ==========================================
        // 112. SURAH AL-IKHLAS (All 4 Ayahs)
        // ==========================================
        112 to listOf(
            Ayah(
                surahNumber = 112,
                ayahNumber = 1,
                textArabic = "قُلْ هُوَ اللّٰهُ أَحَدٌ",
                transliteration = "Qul Huwal-lāhu Aḥad",
                translation = "Say, \"He is Allah, [who is] One,",
                juz = 30,
                page = 604,
                keyLesson = "Allah is singular, unique, indivisible, and incomparable in His essence, attributes, and sovereignty.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6221.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "This Surah was revealed when the polytheists asked the Prophet: 'Describe your Lord to us; is He made of gold or silver?' Allah revealed this definitive statement of pure monotheism. 'Ahad' means the Unique One who has no partner, equal, or likeness in any way.",
                    ScholarType.AL_JALALAYN to "Proclaim to them: He is Allah, the Singular One in His essence and attributes, possessing no peer or rival.",
                    ScholarType.AS_SAADI to "Ahad encapsulates absolute oneness. He is One in His Majesty, One in His Divinity, and One in His right to be worshipped. No creature shares in His sovereign creation or governance.",
                    ScholarType.MAARIFUL_QURAN to "The word 'Ahad' is distinct from 'Wahid'. While 'Wahid' can denote numeric one (which has a second), 'Ahad' is an exclusive attribute of Allah denoting absolute uniqueness with no concept of plurality."
                )
            ),
            Ayah(
                surahNumber = 112,
                ayahNumber = 2,
                textArabic = "اللّٰهُ الصَّمَدُ",
                transliteration = "Allāhuṣ-Ṣamad",
                translation = "Allah, the Eternal Refuge.",
                juz = 30,
                page = 604,
                keyLesson = "All creation is utterly dependent on Allah, while He is self-sufficient and free of all needs.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6222.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "As-Samad is the Master who is relied upon in all needs and hardships. Ibn Abbas explained: 'He is the Lord whose sovereignty is complete, whose nobility is supreme, and whose knowledge and forbearance are boundless.'",
                    ScholarType.AL_JALALAYN to "The Master to whom all creatures turn for the fulfillment of all their desires, relief in distress, and sustenance.",
                    ScholarType.AS_SAADI to "As-Samad implies total perfection: He is the Independent One who needs neither food, drink, nor rest, whereas everything in existence relies on Him at every microsecond for its continuation.",
                    ScholarType.MAARIFUL_QURAN to "Contemplating 'As-Samad' liberates the human heart from worshipping created beings. Since only Allah is self-sufficient, turning in ultimate hope to creation is futile."
                )
            ),
            Ayah(
                surahNumber = 112,
                ayahNumber = 3,
                textArabic = "لَمْ يَلِدْ وَلَمْ يُوْلَدْ",
                transliteration = "Lam yalid wa lam yūlad",
                translation = "He neither begets nor is born,",
                juz = 30,
                page = 604,
                keyLesson = "Allah transcends biological lineage, ancestry, and progeny; He is the Uncreated Eternal.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6223.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Refutes all pagan and theological myths that attribute children, daughters, or sons to Allah. Having children implies needing heirs, while being born implies having a beginning—both are impossible for the Eternal Creator.",
                    ScholarType.AL_JALALAYN to "He did not give birth, having no partner or offspring; and He was not born, for nothing existed prior to Him.",
                    ScholarType.AS_SAADI to "This clarifies that Allah has no origin and no successor. He has always existed as the First without beginning, and will remain the Last without end.",
                    ScholarType.MAARIFUL_QURAN to "This verse establishes clear monotheism against anthropomorphic interpretations, safeguarding faith from associating human biology with the Transcendent Lord."
                )
            ),
            Ayah(
                surahNumber = 112,
                ayahNumber = 4,
                textArabic = "وَلَمْ يَكُن لَّهٗ كُفُوًا أَحَدٌ",
                transliteration = "Wa lam yakul-lahū kufuwan aḥad",
                translation = "Nor is there to Him any equivalent.\"",
                juz = 30,
                page = 604,
                keyLesson = "Nothing in creation resembles Allah; He is beyond human imagination and artistic depiction.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6224.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "There is none equal, similar, or comparable to Him in power, majesty, or knowledge. As stated in Surah Ash-Shura: 'There is nothing like unto Him, and He is the Hearing, the Seeing.'",
                    ScholarType.AL_JALALAYN to "None is co-equal, similar, or an equivalent peer to Him in any manner whatsoever.",
                    ScholarType.AS_SAADI to "This conclusive verse seals the theological identity of Islam: no concept, philosophy, or idol can represent the Divine Majesty. Sincere recitation of this Surah cleanses the heart from all spiritual corruption.",
                    ScholarType.MAARIFUL_QURAN to "Surah Al-Ikhlas is equal to one-third of the Quran in virtue because the Quran's teachings are divided into 1) Tawheed (Monotheism), 2) Shariah (Commands and prohibitions), and 3) Stories & Eschatology. This Surah perfects the first third."
                )
            )
        ),

        // ==========================================
        // 113. SURAH AL-FALAQ (All 5 Ayahs)
        // ==========================================
        113 to listOf(
            Ayah(
                surahNumber = 113,
                ayahNumber = 1,
                textArabic = "قُلْ أَعُوْذُ بِرَبِّ الْفَلَقِ",
                transliteration = "Qul a'ūdhu bi-Rabbil-falaq",
                translation = "Say, \"I seek refuge in the Lord of daybreak",
                juz = 30,
                page = 604,
                keyLesson = "Turn proactively to Allah for shelter and immunity against all external harms in the universe.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6225.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Al-Falaq refers to the morning dawn that breaks through the darkness of night, symbolizing Allah's power to dispel any fear, grief, or evil with the radiant light of His protection.",
                    ScholarType.AL_JALALAYN to "Say: I take refuge and seek divine shielding with the Creator and Lord of the morning daybreak.",
                    ScholarType.AS_SAADI to "Seeking refuge (Isti'adhah) is fleeing from that which is feared to the One who possesses supreme power to protect. Allah describes Himself as the Lord of daybreak to remind us that darkness is always conquered by light.",
                    ScholarType.MAARIFUL_QURAN to "Surah Al-Falaq and Surah An-Nas are the 'Mu'awwidhatayn' (the two protective chapters) revealed when the Prophet was targeted with sorcery, providing universal protection for believers."
                )
            ),
            Ayah(
                surahNumber = 113,
                ayahNumber = 2,
                textArabic = "مِن شَرِّ مَا خَلَقَ",
                transliteration = "Min sharri mā khalaq",
                translation = "From the evil of that which He created",
                juz = 30,
                page = 604,
                keyLesson = "Comprehensive protection from all physical, natural, and spiritual harms that exist in creation.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6226.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "This encompasses the harm of every created entity: harmful humans, predators, venomous beasts, devils, and unseen forces.",
                    ScholarType.AL_JALALAYN to "From the harm and danger inherent in any created being, whether human, jinn, or harmful animals.",
                    ScholarType.AS_SAADI to "Evil is not an independent entity apart from creation, but arises when created things exceed their boundaries or cause detriment. Refuge is sought with the Creator from any such harm.",
                    ScholarType.MAARIFUL_QURAN to "A general seeking of refuge before specifying the three most subtle, pervasive threats: darkness, hidden deceit/sorcery, and toxic envy."
                )
            ),
            Ayah(
                surahNumber = 113,
                ayahNumber = 3,
                textArabic = "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ",
                transliteration = "Wa min sharri ghāsiqin idhā waqab",
                translation = "And from the evil of darkness when it settles",
                juz = 30,
                page = 604,
                keyLesson = "Seek protection during nighttime when vulnerabilities increase and harmful elements roam.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6227.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Ghasin means the night when its darkness becomes pitch black and covers everything. Criminals, predatory animals, and demons become active under cover of darkness.",
                    ScholarType.AL_JALALAYN to "From the evil that emerges at night when the dark covers the earth completely.",
                    ScholarType.AS_SAADI to "Night represents human helplessness and unseen perils. Seeking protection reassures the believer that Allah's watchful eye never sleeps.",
                    ScholarType.MAARIFUL_QURAN to "Physical night also symbolizes spiritual darkness, ignorance, and moments when moral clarity is obscured."
                )
            ),
            Ayah(
                surahNumber = 113,
                ayahNumber = 4,
                textArabic = "وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ",
                transliteration = "Wa min sharrin-naffāthāti fīl-'uqad",
                translation = "And from the evil of the blowers in knots",
                juz = 30,
                page = 604,
                keyLesson = "Protection from occult harms, malicious rituals, psychic attacks, and divisive sabotage.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6228.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Refers to sorcerers who tie physical knots and blow into them with demonic incantations to inflict harm, sickness, or discord between spouses.",
                    ScholarType.AL_JALALAYN to "From the malice of practitioners of black magic who blow onto tied cords to cast malicious spells.",
                    ScholarType.AS_SAADI to "Islam acknowledges the reality of occult harms while providing the divine antidote in Quranic remembrance, rendering black magic powerless.",
                    ScholarType.MAARIFUL_QURAN to "Metaphorically extends to people who unravel social bonds, agreements, and friendships through deceit and toxic whisperings."
                )
            ),
            Ayah(
                surahNumber = 113,
                ayahNumber = 5,
                textArabic = "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
                transliteration = "Wa min sharri ḥāsidin idhā ḥasad",
                translation = "And from the evil of an envier when he envies.\"",
                juz = 30,
                page = 604,
                keyLesson = "Guard yourself from jealousy, the evil eye (Ayn), and toxic malice through Quranic supplication.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6229.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Hasad (envy) is desiring that a blessing bestowed upon another person be destroyed. The envier's malice harms both spiritually and physically through the evil eye.",
                    ScholarType.AL_JALALAYN to "From the harm of the jealous person when his inner resentment manifests in destructive words, actions, or ill-intent.",
                    ScholarType.AS_SAADI to "Envy was the first sin committed in heaven (Iblis toward Adam) and on earth (Cain toward Abel). A believer counteracts envy by saying 'MashaAllah TabarakAllah' and rejoicing in others' blessings.",
                    ScholarType.MAARIFUL_QURAN to "The verse specifies 'when he envies' because harmless fleeting thoughts do not damage until harbored and acted upon maliciously."
                )
            )
        ),

        // ==========================================
        // 114. SURAH AN-NAS (All 6 Ayahs)
        // ==========================================
        114 to listOf(
            Ayah(
                surahNumber = 114,
                ayahNumber = 1,
                textArabic = "قُلْ أَعُوْذُ بِرَبِّ النَّاسِ",
                transliteration = "Qul a'ūdhu bi-Rabbin-nās",
                translation = "Say, \"I seek refuge in the Lord of mankind,",
                juz = 30,
                page = 604,
                keyLesson = "Seek protection from the internal whispers of doubt and sin through our Creator and Cherisher.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6230.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "While Surah Al-Falaq seeks protection from external physical harms, Surah An-Nas seeks protection from internal spiritual harms that corrupt the soul and faith.",
                    ScholarType.AL_JALALAYN to "Say: I take refuge in the Sustainer and Creator of all human beings.",
                    ScholarType.AS_SAADI to "He is the Rabb of mankind who fashioned them, sustains their breathing, and cares for their emotional and spiritual wellbeing.",
                    ScholarType.MAARIFUL_QURAN to "The three attributes mentioned in this Surah (Rabb, Malik, Ilah) correspond to the three stages of human recognition of God: first as Sustainer, then as Sovereign King, then as Sole Object of Worship."
                )
            ),
            Ayah(
                surahNumber = 114,
                ayahNumber = 2,
                textArabic = "مَلِكِ النَّاسِ",
                transliteration = "Malikin-nās",
                translation = "The Sovereign of mankind,",
                juz = 30,
                page = 604,
                keyLesson = "Allah is the True King whose commands and divine decrees govern all human destinies.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6231.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The supreme King before whom all worldly monarchs, leaders, and presidents are humble subjects with no true autonomous power.",
                    ScholarType.AL_JALALAYN to "The absolute Sovereign and Ruler who disposes of all human affairs.",
                    ScholarType.AS_SAADI to "Acknowledging Him as King reminds us that His guidance is the only law that truly safeguards human dignity and freedom.",
                    ScholarType.MAARIFUL_QURAN to "A worldly subject flees to their king for protection against enemies. Here, humans flee to the King of kings for protection against demonic enemies."
                )
            ),
            Ayah(
                surahNumber = 114,
                ayahNumber = 3,
                textArabic = "إِلٰهِ النَّاسِ",
                transliteration = "Ilāhin-nās",
                translation = "The God of mankind,",
                juz = 30,
                page = 604,
                keyLesson = "Only Allah is worthy of worship, unconditional love, obedience, and ultimate devotion.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6232.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The true Deity worshipped by all righteous servants, to whom all prayers and supplications are directed.",
                    ScholarType.AL_JALALAYN to "The One worshipped in truth, without any partner or equal.",
                    ScholarType.AS_SAADI to "He is the Ilah (Deity) whom hearts adore and submit to in complete reverence and humility.",
                    ScholarType.MAARIFUL_QURAN to "Mentioning 'Ilah' after 'Rabb' and 'Malik' seals the realization that since He sustains us and rules over us, He alone deserves all our worship."
                )
            ),
            Ayah(
                surahNumber = 114,
                ayahNumber = 4,
                textArabic = "مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ",
                transliteration = "Min sharril-waswāsil-khannās",
                translation = "From the evil of the retreating whisperer -",
                juz = 30,
                page = 604,
                keyLesson = "Satan's weapon is subtle whispering, but he flees and shrinks instantly when Allah is remembered.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6233.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Ibn Abbas explained: 'The devil perches upon the human heart. When a person becomes heedless, he whispers insinuations of doubt and lust; but when the person mentions Allah's name, he retreats and cowers (Khannas).'",
                    ScholarType.AL_JALALAYN to "From the insidious devil who whispers evil suggestions into the chest, then retreats whenever Allah is mentioned.",
                    ScholarType.AS_SAADI to "Waswasah is tempting thoughts presented in attractive disguises. Remembrance of Allah (Dhikr) is the ultimate fortress that neutralizes these psychological intrusions.",
                    ScholarType.MAARIFUL_QURAN to "Understanding the nature of Waswasah prevents overthinking, anxiety, and religious scruples (OCD/doubt), reminding us that stray thoughts have no power once discarded through Dhikr."
                )
            ),
            Ayah(
                surahNumber = 114,
                ayahNumber = 5,
                textArabic = "الَّذِي يُوَسْوِسُ فِي صُدُوْرِ النَّاسِ",
                transliteration = "Alladhī yuwaswisu fī ṣudūrin-nās",
                translation = "Who whispers [evil] into the breasts of mankind -",
                juz = 30,
                page = 604,
                keyLesson = "The battleground of faith is the heart and mind; purify your thoughts with continuous mindfulness.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6234.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Injecting destructive doubts about faith, inciting anger, malice, and obscenity, attempting to pull humanity away from righteousness.",
                    ScholarType.AL_JALALAYN to "Who plants corrupt ideas, arrogance, and sinful impulses within the inner conscience of humans.",
                    ScholarType.AS_SAADI to "The chest (Sudur) is the gateway to the heart. When a person maintains spiritual awareness, the whisper cannot penetrate to become action.",
                    ScholarType.MAARIFUL_QURAN to "Cultivating good company, truthful speech, and engaging in constructive learning protects the chest from absorbing toxic media and ideas."
                )
            ),
            Ayah(
                surahNumber = 114,
                ayahNumber = 6,
                textArabic = "مِنَ الْجِنَّةِ وَالنَّاسِ",
                transliteration = "Minal-jinnati wan-nās",
                translation = "From among the jinn and mankind.\"",
                juz = 30,
                page = 604,
                keyLesson = "Beware of negative human companions who encourage bad habits as well as unseen demonic whispers.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6235.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Whisperers are not only devils among Jinn, but also corrupt human beings who normalize immorality, falsehood, and cynicism.",
                    ScholarType.AL_JALALAYN to "Explaining the whisperers: they are both from the hidden world of Jinn and visible corrupt humans.",
                    ScholarType.AS_SAADI to "Surrounding oneself with righteous friends is essential, because bad companions act as human whisperers leading others astray.",
                    ScholarType.MAARIFUL_QURAN to "The Quran beautifully begins with 'Al-Hamd' (Praise) in Surah Al-Fatihah and concludes with seeking refuge in Allah from evil in Surah An-Nas, encompassing the entire human journey between praise and divine protection."
                )
            )
        ),

        // ==========================================
        // 103. SURAH AL-ASR (All 3 Ayahs)
        // ==========================================
        103 to listOf(
            Ayah(
                surahNumber = 103,
                ayahNumber = 1,
                textArabic = "وَالْعَصْرِ",
                transliteration = "Wal-'Aṣr",
                translation = "By time,",
                juz = 30,
                page = 601,
                keyLesson = "Time is humanity's most fleeting capital; every second is an unrepeatable opportunity for righteousness.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6177.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Allah swears by time, which is the arena of human deeds—both good and bad—to draw urgent attention to the value of human lifespan.",
                    ScholarType.AL_JALALAYN to "By time and the passage of epochs in which all actions occur.",
                    ScholarType.AS_SAADI to "Time is the medium in which human destinies are forged. Wasting time is worse than death, because wasting time cuts you off from Allah and the Hereafter.",
                    ScholarType.MAARIFUL_QURAN to "Imam Shafi'i stated: 'If people contemplated only Surah Al-Asr, it would suffice them as complete life guidance.'"
                )
            ),
            Ayah(
                surahNumber = 103,
                ayahNumber = 2,
                textArabic = "إِنَّ الْإِنسَانَ لَفِي خُسْرٍ",
                transliteration = "Innal-insāna lafī khusr",
                translation = "Indeed, mankind is in loss,",
                juz = 30,
                page = 601,
                keyLesson = "Without spiritual direction, the default trajectory of human existence is gradual spiritual and eternal loss.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6178.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Every human being is trading with their lifespan. Those who spend it chasing worldly illusions without divine purpose suffer ultimate bankruptcy on Judgment Day.",
                    ScholarType.AL_JALALAYN to "Every person is inevitably enveloped in ruin and disappointment in their worldly investment.",
                    ScholarType.AS_SAADI to "Loss is of varying degrees: from total loss of salvation to partial loss of higher ranks in Paradise.",
                    ScholarType.MAARIFUL_QURAN to "Like ice melting under the sun, human lifespan is continuously diminishing whether we realize it or not. Only purposeful faith preserves value."
                )
            ),
            Ayah(
                surahNumber = 103,
                ayahNumber = 3,
                textArabic = "إِلَّا الَّذِيْنَ آمَنُوْا وَعَمِلُوْا الصَّالِحَاتِ وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ",
                transliteration = "Illal-ladhīna āmanū wa 'amiluṣ-ṣāliḥāti wa tawāṣaw bil-ḥaqqi wa tawāṣaw biṣ-ṣabr",
                translation = "Except for those who have believed and done righteous deeds and advised each other to truth and advised each other to patience.",
                juz = 30,
                page = 601,
                keyLesson = "The 4 Pillars of Salvation: 1) Authentic Faith, 2) Righteous Actions, 3) Mutual Counsel to Truth, 4) Mutual Perseverance.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6179.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Four conditions rescue a person from cosmic loss: sincere Iman in the heart, righteous physical deeds, actively enjoining good and standing for justice, and encouraging perseverance through hardships.",
                    ScholarType.AL_JALALAYN to "Except those who combine faith and good deeds with encouraging one another to follow the Quran and endure steadfastly in obedience to Allah.",
                    ScholarType.AS_SAADI to "These four traits represent the perfection of oneself (through knowledge and action) and the perfection of others (through loving counsel and patient solidarity).",
                    ScholarType.MAARIFUL_QURAN to "Individual piety is insufficient on its own; a healthy Islamic society requires collective social responsibility—encouraging truth and supporting each other through tests."
                )
            )
        ),

        // ==========================================
        // 108. SURAH AL-KAWTHAR (All 3 Ayahs)
        // ==========================================
        108 to listOf(
            Ayah(
                surahNumber = 108,
                ayahNumber = 1,
                textArabic = "إِنَّا أَعْطَيْنَاكَ الْكَوْثَرَ",
                transliteration = "Innā a'ṭaynākal-Kawthar",
                translation = "Indeed, We have granted you, [O Muhammad], al-Kawthar.",
                juz = 30,
                page = 602,
                keyLesson = "Allah comforts the righteous with immense heavenly abundance and eternal honor against worldly insults.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6190.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Al-Kawthar is the magnificent river in Paradise given to Prophet Muhammad, whose banks are of gold and pearls, and whose water is whiter than milk and sweeter than honey. It also represents abundant blessings in this life and the hereafter.",
                    ScholarType.AL_JALALAYN to "We have bestowed upon you immense goodness, including the heavenly pool (Hawd) and the highest station of intercession.",
                    ScholarType.AS_SAADI to "A tender reassurance revealed when enemies mocked the Prophet after the death of his infant sons. Allah promised him lasting legacy and eternal bounty far surpassing all worldly treasures.",
                    ScholarType.MAARIFUL_QURAN to "True legacy is not measured by material wealth or male progeny, but by spiritual truth, guidance of humanity, and divine acceptance."
                )
            ),
            Ayah(
                surahNumber = 108,
                ayahNumber = 2,
                textArabic = "فَصَلِّ لِرَبِّكَ وَانْحَرْ",
                transliteration = "Faṣalli li-Rabbika wan-ḥar",
                translation = "So pray to your Lord and sacrifice [to Him alone].",
                juz = 30,
                page = 602,
                keyLesson = "Express gratitude for blessings through sincere worship and selfless charity/sacrifice.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6191.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Perform your prayers purely for Allah alone and offer your sacrificial animals in His name, unlike the polytheists who sacrificed to idols.",
                    ScholarType.AL_JALALAYN to "Maintain the ritual prayer for your Lord in gratitude, and slaughter your sacrificial offerings for Him alone.",
                    ScholarType.AS_SAADI to "Prayer encompasses physical devotion and connection with the Creator, while sacrifice represents financial devotion and feeding the poor.",
                    ScholarType.MAARIFUL_QURAN to "The pairing of prayer (Salah) and sacrifice (Nahr) establishes the two core dimensions of Islamic life: devotion to God and service to humanity."
                )
            ),
            Ayah(
                surahNumber = 108,
                ayahNumber = 3,
                textArabic = "إِنَّ شَانِئَكَ هُوَ الْأَبْتَرُ",
                transliteration = "Inna shāni'aka huwal-abtar",
                translation = "Indeed, your enemy is the one cut off.",
                juz = 30,
                page = 602,
                keyLesson = "Those who oppose truth are ultimately forgotten in disgrace, while the message of truth endures forever.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6192.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Al-'As ibn Wa'il and other Quraysh elites called the Prophet 'Abtar' (cut off without legacy). Allah reversed the judgment: it is the haters of the Prophet whose names are eradicated from history and deprived of divine mercy.",
                    ScholarType.AL_JALALAYN to "The one who hates you and opposes your message is the one cut off from all good in this life and the next.",
                    ScholarType.AS_SAADI to "Today, two billion voices send blessings upon Prophet Muhammad in every call to prayer across every continent, while his detractors are forgotten footnotes.",
                    ScholarType.MAARIFUL_QURAN to "Standing with divine truth guarantees eternal vindication, even if the entire world temporarily stands in opposition."
                )
            )
        ),

        // ==========================================
        // 94. SURAH AL-INSHIRAH (All 8 Ayahs)
        // ==========================================
        94 to listOf(
            Ayah(
                surahNumber = 94,
                ayahNumber = 1,
                textArabic = "أَلَمْ نَشْرَحْ لَكَ صَدْرَكَ",
                transliteration = "Alam nashraḥ laka ṣadrak",
                translation = "Did We not expand for you, [O Muhammad], your breast?",
                juz = 30,
                page = 596,
                keyLesson = "Divine light expands the heart with peace, wisdom, and resilience to bear life's heaviest burdens.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6091.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Did We not illuminate your heart with faith, knowledge, forbearance, and spiritual tranquility, enabling you to guide humanity without feeling constrained?",
                    ScholarType.AL_JALALAYN to "Have We not opened your heart wide with divine wisdom and prophetic guidance?",
                    ScholarType.AS_SAADI to "Inshirah (expansion of the chest) means feeling inner delight in obedience to God and peaceful composure during trials.",
                    ScholarType.MAARIFUL_QURAN to "Inner spiritual capacity is the greatest gift. When the heart is expanded with faith, outer hardships feel light."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 2,
                textArabic = "وَوَضَعْنَا عَنكَ وِزْرَكَ",
                transliteration = "Wa waḍa'nā 'anka wizrak",
                translation = "And We removed from you your burden",
                juz = 30,
                page = 596,
                keyLesson = "Allah lifts the agonizing emotional and spiritual weights that press upon sincere souls.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6092.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "We lifted the heavy responsibility and anxiety you felt regarding your people and the delivery of the divine message.",
                    ScholarType.AL_JALALAYN to "We relieved you of the heavy burden of errors and granted you infallible protection.",
                    ScholarType.AS_SAADI to "Forgiveness and divine support remove the crushing weight of distress from the soul.",
                    ScholarType.MAARIFUL_QURAN to "Whenever a person turns sincerely to Allah, He relieves the psychological anxiety of past regrets and future fears."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 3,
                textArabic = "الَّذِي أَنقَضَ ظَهْرَكَ",
                transliteration = "Alladhī anqaḍa ẓahrak",
                translation = "Which weighed down your back",
                juz = 30,
                page = 596,
                keyLesson = "Acknowledge the heavy trials you carry and trust Allah to grant you supernatural ease.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6093.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "'Anqada' denotes a weight so heavy that it causes the camel's saddle to creak under the load.",
                    ScholarType.AL_JALALAYN to "Which bore down heavily upon your back.",
                    ScholarType.AS_SAADI to "Illustrates how unbearable the trials felt before divine relief transformed sorrow into strength.",
                    ScholarType.MAARIFUL_QURAN to "Recognizing past hardships increases gratitude for the present ease Allah has bestowed."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 4,
                textArabic = "وَرَفَعْنَا لَكَ ذِكْرَكَ",
                transliteration = "Wa rafa'nā laka dhikrak",
                translation = "And raised high for you your repute.",
                juz = 30,
                page = 596,
                keyLesson = "Righteous sincerity leads to elevated status and enduring respect in this world and the next.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6094.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Mujahid explained: 'Whenever My name is mentioned, your name is mentioned with Mine'—in the Adhan, Iqamah, Tashahhud, and sermons worldwide.",
                    ScholarType.AL_JALALAYN to "We elevated your honor and status in the heavens and on earth.",
                    ScholarType.AS_SAADI to "Those who humble themselves for Allah's sake are raised to the highest peaks of honor and affection in people's hearts.",
                    ScholarType.MAARIFUL_QURAN to "A testament to the miraculous fulfillment of prophecy: a persecuted orphan in 7th century Arabia is now the most praised name in human history."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 5,
                textArabic = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
                transliteration = "Fa-inna ma'al-'usri yusrā",
                translation = "For indeed, with hardship [will be] ease.",
                juz = 30,
                page = 596,
                keyLesson = "Hardship does not just precede ease—ease is woven alongside the trial itself.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6095.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "A divine guarantee that no matter how intense difficulty becomes, Allah will inevitably send relief and comfort.",
                    ScholarType.AL_JALALAYN to "Verily, coupled with hardship is immense ease and assistance.",
                    ScholarType.AS_SAADI to "Notice the word 'Ma'a' (with) rather than 'Ba'da' (after). Allah embeds seeds of spiritual growth, mercy, and hidden relief within the trial itself.",
                    ScholarType.MAARIFUL_QURAN to "Linguistically, 'Al-'Usr' (hardship) is definite (one specific difficulty), while 'Yusran' (ease) is indefinite (infinite avenues of relief)."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 6,
                textArabic = "إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                transliteration = "Inna ma'al-'usri yusrā",
                translation = "Indeed, with hardship [will be] ease.",
                juz = 30,
                page = 596,
                keyLesson = "Repetition reinforces absolute certainty: one single hardship can never defeat manifold divine eases.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6096.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The Prophet said: 'One hardship will never overcome two eases.' The repetition emphasizes unwavering hope in Allah's promise.",
                    ScholarType.AL_JALALAYN to "Reiteration to deeply reassure the heart and eliminate any despair.",
                    ScholarType.AS_SAADI to "A universal rule for all believers facing health, financial, family, or spiritual struggles: patience will always be crowned with relief.",
                    ScholarType.MAARIFUL_QURAN to "When darkness is at its peak, dawn is nearest. Never lose hope in Allah's timing."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 7,
                textArabic = "فَإِذَا فَرَغْتَ فَانصَبْ",
                transliteration = "Fa-idhā faraghta fanṣab",
                translation = "So when you have finished [your duties], then stand up [for worship].",
                juz = 30,
                page = 596,
                keyLesson = "Productive balance: transition smoothly between daily life responsibilities and intimate spiritual devotion.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6097.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "When you have completed your worldly obligations and preaching, devote yourself earnestly to prayer, remembrance, and intimate supplication.",
                    ScholarType.AL_JALALAYN to "When you finish your obligatory tasks, exert yourself in extra voluntary worship and devotion.",
                    ScholarType.AS_SAADI to "The believer never wastes time in empty idleness; when one good deed is completed, they immediately embark upon another.",
                    ScholarType.MAARIFUL_QURAN to "True relaxation for a believer's soul is not mindless distraction, but reconnecting with the Creator in peaceful prayer."
                )
            ),
            Ayah(
                surahNumber = 94,
                ayahNumber = 8,
                textArabic = "وَإِلٰى رَبِّكَ فَارْغَب",
                transliteration = "Wa ilā Rabbika farghab",
                translation = "And to your Lord direct [your] longing.\"",
                juz = 30,
                page = 596,
                keyLesson = "Anchor your ultimate aspirations, love, and hopes solely in Allah's pleasure.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6098.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Make your intention, longing, and reliance directed purely to your Lord, seeking His grace and Paradise.",
                    ScholarType.AL_JALALAYN to "Direct all your desires, prayers, and heartfelt requests exclusively to Allah.",
                    ScholarType.AS_SAADI to "Longing (Raghab) for Allah brings freedom from being enslaved to created things and gives unmatched purpose to life.",
                    ScholarType.MAARIFUL_QURAN to "The Surah begins with divine favors (Inshirah) and ends with wholehearted dedication to the Giver of all favors."
                )
            )
        ),

        // ==========================================
        // 2. SURAH AL-BAQARAH (Opening & Key Verses)
        // ==========================================
        2 to listOf(
            Ayah(
                surahNumber = 2,
                ayahNumber = 1,
                textArabic = "الم",
                transliteration = "Alif-Lām-Mīm",
                translation = "Alif, Lam, Meem.",
                juz = 1,
                page = 2,
                keyLesson = "The disjointed letters (Huruf al-Muqatta'at) signify divine revelation beyond mortal comprehension and highlight the miraculous nature of the Quran.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/8.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The individual letters in the beginning of some Surahs are among the things with which Allah has exclusively encompassed His knowledge. They illustrate the miraculous inimitability of the Quran composed of the very letters known to humans yet impossible to replicate.",
                    ScholarType.AL_JALALAYN to "Allah alone knows best what He means by these letters.",
                    ScholarType.AS_SAADI to "These letters draw attention to the Quran's divine origin and the human inability to produce anything like it.",
                    ScholarType.MAARIFUL_QURAN to "These letters remind us of the limitations of human intellect in the presence of divine revelation."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 2,
                textArabic = "ذٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيْهِ ۛ هُدًى لِّلْمُتَّقِيْنَ",
                transliteration = "Dhālikal-kitābu lā rayba fīhi hudal-lil-muttaqīn",
                translation = "This is the Book about which there is no doubt, a guidance for those conscious of Allah -",
                juz = 1,
                page = 2,
                keyLesson = "Complete certainty in the divine truth of the Quran unlocks its role as the ultimate compass for the God-conscious.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/9.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "There is no doubt whatsoever that this Quran was sent down from Allah. 'Al-Muttaqin' are those who fear Allah's punishment by guarding against what He has forbidden.",
                    ScholarType.AL_JALALAYN to "This Book, which Muhammad recites, contains no doubt or suspicion. It is pure guidance for those who fear Allah.",
                    ScholarType.AS_SAADI to "Taqwa is building a protective barrier between oneself and God's displeasure by performing what He commanded and avoiding what He prohibited.",
                    ScholarType.MAARIFUL_QURAN to "Guidance requires a receptive heart. Only those seeking righteousness with sincere hearts benefit fully from the divine message."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 3,
                textArabic = "الَّذِيْنَ يُؤْمِنُوْنَ بِالْغَيْبِ وَيُقِيْمُوْنَ الصَّلَاةَ وَمِمَّا رَزَقْنَاهُمْ يُنفِقُوْنَ",
                transliteration = "Alladhīna yu'minūna bil-ghaybi wa yuqīmūnaṣ-ṣalāta wa mimmā razaqnāhum yunfiqūn",
                translation = "Who believe in the unseen, establish prayer, and spend out of what We have provided for them,",
                juz = 1,
                page = 2,
                keyLesson = "The three pillars of the righteous: Unshakeable faith in the Unseen, steadfast dedication in prayer, and generous charity.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/10.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Al-Ghayb includes belief in Allah, His angels, His books, His messengers, the Last Day, Paradise, Hell, and divine decree. Establishing prayer means fulfilling its pillars, conditions, and inner devotion.",
                    ScholarType.AL_JALALAYN to "Believing in what is hidden from perception such as resurrection, heaven, and hell; performing the obligatory prayers with tranquility; and spending in charity.",
                    ScholarType.AS_SAADI to "Faith in the unseen separates genuine believers from materialistic deniers. Prayer purifies the soul, and spending purifies one's wealth and community.",
                    ScholarType.MAARIFUL_QURAN to "A holistic spiritual lifestyle unites inward spiritual conviction (Iman), physical devotion (Salah), and social compassion (Infaq)."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 4,
                textArabic = "وَالَّذِيْنَ يُؤْمِنُوْنَ بِمَا أُنزِلَ إِلَيْكَ وَمَا أُنزِلَ مِن قَبْلِكَ وَبِالْآخِرَةِ هُمْ يُوْقِنُوْنَ",
                transliteration = "Wal-ladhīna yu'minūna bimā unzila ilayka wa mā unzila min qablika wa bil-ākhirati hum yūqinūn",
                translation = "And who believe in what has been revealed to you, [O Muhammad], and what was revealed before you, and of the Hereafter they are certain [in faith].",
                juz = 1,
                page = 2,
                keyLesson = "Universal faith honors all authentic divine prophets and scriptures, anchored by certainty in the Afterlife.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/11.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The believers embrace the entire continuum of divine message sent to previous prophets including the Torah, the Gospel, and the Psalms, with unwavering certainty (Yaqin) in the Hereafter.",
                    ScholarType.AL_JALALAYN to "Believing in the Quran sent to Prophet Muhammad and earlier scriptures sent to earlier prophets, having steadfast conviction in the Day of Resurrection.",
                    ScholarType.AS_SAADI to "Certainty in the Akhirah is the greatest catalyst for righteous deeds and restraint from transience.",
                    ScholarType.MAARIFUL_QURAN to "Islam is the culmination of all heavenly revelations, uniting human heritage in one final pure message."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 5,
                textArabic = "أُولٰئِكَ عَلٰى هُدًى مِّن رَّبِّهِمْ ۖ وَأُولٰئِكَ هُمُ الْمُفْلِحُوْنَ",
                transliteration = "Ulā'ika 'alā hudam-mir-Rabbihim wa ulā'ika humul-mufliḥūn",
                translation = "Those are upon [right] guidance from their Lord, and it is those who are the successful.",
                juz = 1,
                page = 2,
                keyLesson = "True, lasting success (Falah) in both worlds is granted to those guided by divine light.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/12.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "They are upon a firm light, truth, and straight path from their Lord, and they are the triumphant who attain what they seek and are rescued from what they fear.",
                    ScholarType.AL_JALALAYN to "Those described with these righteous qualities are upon steady guidance and they are the victorious ones who achieve Paradise.",
                    ScholarType.AS_SAADI to "Falah encompasses attaining every good in this world and the everlasting salvation in the next.",
                    ScholarType.MAARIFUL_QURAN to "Notice the preposition 'ala (upon), indicating that guidance is like a steady vessel carrying them safely through the storms of life."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 255,
                textArabic = "اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّوْمُ ۚ لَا تَأْخُذُهٗ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهٗ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهٗ إِلَّا بِإِذْنِهٖ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيْهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيْطُوْنَ بِشَيْءٍ مِّنْ عِلْمِهٖ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُوْدُهٗ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيْمُ",
                transliteration = "Allāhu lā ilāha illā Huwal-Ḥayyul-Qayyūm, lā ta'khudhuhū sinatuw-walā nawm, lahū mā fis-samāwāti wa mā fīl-arḍ, man dhal-ladhī yashfa'u 'indahū illā bi-idhnih, ya'lamu mā bayna aydīhim wa mā khalfahum, walā yuḥīṭūna bi-shay'im-min 'ilmihī illā bimā shā', wasi'a Kursiyyuhus-samāwāti wal-arḍ, walā ya'ūduhū ḥifẓuhumā, wa Huwal-'Aliyyul-'Aẓīm.",
                translation = "Allah - there is no deity except Him, the Ever-Living, the Sustainer of [all] existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that could intercede with Him except by His permission? He knows what is [presently] before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great.",
                juz = 3,
                page = 42,
                keyLesson = "Ayat al-Kursi is the greatest single verse in the Quran, affirming God's absolute living sovereignty and cosmic dominion.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/262.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The Prophet confirmed to Ubayy ibn Ka'b that this is the greatest verse in the Book of Allah. It contains ten distinct sentences extolling Allah's singular majesty. 'Al-Hayy' means the Ever-Living who never dies, while 'Al-Qayyum' means the Self-Sustaining who sustains everything else.",
                    ScholarType.AL_JALALAYN to "Allah, there is no god in truth but He; the Ever-Living whose existence has no end, the Perpetual Guardian of all creation. No slumber or sleep touches Him. His Footstool (Kursi) encompasses all skies and earth with effortless ease.",
                    ScholarType.AS_SAADI to "This monumental verse encompasses the foundations of Islamic monotheism. It refutes all pagan beliefs of intercession without divine permission and reminds us that our human knowledge is merely a drop from the ocean of His infinite wisdom.",
                    ScholarType.MAARIFUL_QURAN to "Reciting Ayat al-Kursi after every obligatory prayer and before sleeping provides an angelic shield against harm and demonic interference. It elevates the believer's consciousness to cosmic perspective."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 285,
                textArabic = "آمَنَ الرَّسُوْلُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهٖ وَالْمُؤْمِنُوْنَ ۚ كُلٌّ آمَنَ بِاللّٰهِ وَمَلَائِكَتِهِ وَكُتُبِهٖ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهٖ ۚ وَقَالُوْا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيْرُ",
                transliteration = "Āmanar-Rasūlu bimā unzila ilayhi mir-Rabbihī wal-mu'minūn, kullun āmana billāhi wa malā'ikatihī wa kutubihī wa rusulih, lā nufarriqu bayna aḥadim-mir-rusulih, wa qālū sami'nā wa aṭa'nā ghufrānaka Rabbanā wa ilaykal-maṣīr.",
                translation = "The Messenger has believed in what was revealed to him from his Lord, and [so have] the believers. All of them have believed in Allah and His angels and His books and His messengers, [saying], \"We make no distinction between any of His messengers.\" And they say, \"We hear and we obey. [We seek] Your forgiveness, our Lord, and to You is the [final] destination.\"",
                juz = 3,
                page = 49,
                keyLesson = "The ultimate declaration of faith and obedience: Unreserved belief in all divine messengers and surrender to God's guidance.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/292.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The Messenger and the righteous community profess complete faith in Allah, His angels, scriptures, and prophets without discrimination, stating 'We hear and we obey.'",
                    ScholarType.AL_JALALAYN to "The Prophet and the believers affirm their faith in divine revelation and submit with absolute obedience, pleading for divine forgiveness.",
                    ScholarType.AS_SAADI to "This verse establishes the comprehensive creed of Islam. Obedience is accompanied by repentance, acknowledging our shortcomings.",
                    ScholarType.MAARIFUL_QURAN to "The statement 'We make no distinction' honors every prophet sent throughout history as part of the unified divine mission."
                )
            ),
            Ayah(
                surahNumber = 2,
                ayahNumber = 286,
                textArabic = "لَا يُكَلِّفُ اللّٰهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِيْنَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهٗ عَلٰى الَّذِيْنَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهٖ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلٰى الْقَوْمِ الْكَافِرِيْنَ",
                transliteration = "Lā yukallifullāhu nafsan illā wus'ahā, lahā mā kasabat wa 'alayhā maktasabat, Rabbanā lā tu'ākhidhnā in-nasīnā aw akhṭa'nā, Rabbanā walā taḥmil 'alaynā iṣran kamā ḥamaltahū 'alal-ladhīna min qablinā, Rabbanā walā tuḥammilnā mā lā ṭāqata lanā bih, wa'fu 'annā waghfir lanā warḥamnā, Anta Mawlānā fanṣurnā 'alal-qawmil-kāfirīn.",
                translation = "Allah does not burden a soul beyond that it can bear. It will have [the consequence of] what [good] it has gained, and it will bear [the consequence of] what [evil] it has earned. \"Our Lord, do not impose blame upon us if we have forgotten or erred. Our Lord, and lay not upon us a burden like that which You laid upon those before us. Our Lord, and burden us not with that which we have no ability to bear. And pardon us; and forgive us; and have mercy upon us. You are our protector, so give us victory over the disbelieving people.\"",
                juz = 3,
                page = 49,
                keyLesson = "Divine mercy guarantees that tests are matched to capacity, providing the ultimate prayer for pardon and forgiveness.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/293.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The final two verses of Surah Al-Baqarah were given to the Prophet during the Ascension (Mi'raj). The Prophet said: 'Whoever recites the last two verses of Surah Al-Baqarah at night, they will suffice him (as protection).'",
                    ScholarType.AL_JALALAYN to "Allah imposes no religious obligation that exceeds human capacity. A person receives reward for sincere good deeds and bears responsibility for deliberate evil.",
                    ScholarType.AS_SAADI to "This verse manifests the gentleness of Islam's Shariah. The supplication is answered by Allah with 'Qad fa'altu' (I have already granted it), removing guilt for honest forgetfulness and unintentional mistakes.",
                    ScholarType.MAARIFUL_QURAN to "The three pleas ('Pardon us, forgive us, have mercy on us') cover: 1) Erasing past sins, 2) Concealing them from shame, and 3) Bestowing grace for the future."
                )
            )
        ),

        // ==========================================
        // 67. SURAH AL-MULK (Key Verses)
        // ==========================================
        67 to listOf(
            Ayah(
                surahNumber = 67,
                ayahNumber = 1,
                textArabic = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيْرٌ",
                transliteration = "Tabārakal-ladhī biyadihil-mulku wa Huwa 'alā kulli shay'in Qadīr",
                translation = "Blessed is He in whose hand is dominion, and He is over all things competent -",
                juz = 29,
                page = 562,
                keyLesson = "All cosmic authority rests in the hand of the Almighty, who executes all things with flawless power.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5242.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "The Prophet said: 'There is a Surah of thirty verses that intercedes for a person until he is forgiven: Tabarak alladhi bi-yadihi al-Mulk.' It exalts Allah's blessed sovereignty.",
                    ScholarType.AL_JALALAYN to "Exalted and sanctified is He in whose control is the kingdom of the heavens and the earth, and He has absolute power over all things.",
                    ScholarType.AS_SAADI to "'Tabaraka' denotes immense, unending goodness and blessings that flow from His majesty into every corner of the universe.",
                    ScholarType.MAARIFUL_QURAN to "Regular recitation of Surah Al-Mulk every night before sleep is Sunnah, providing spiritual light and defense in the grave."
                )
            ),
            Ayah(
                surahNumber = 67,
                ayahNumber = 2,
                textArabic = "الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيْزُ الْغَفُوْرُ",
                transliteration = "Alladhī khalaqal-mawta wal-ḥayāta liyabluwakum ayyukum aḥsanu 'amalā, wa Huwal-'Azīzul-Ghafūr",
                translation = "[He] who created death and life to test you [as to] which of you is best in deed - and He is the Exalted in Might, the Forgiving -",
                juz = 29,
                page = 562,
                keyLesson = "Life and death are purposeful tests of quality, sincerity, and virtue—not mere accumulation of quantity.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5243.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Fudayl ibn 'Iyad commented on 'best in deed': 'It means that which is most sincere (purely for Allah) and most correct (according to the Sunnah). If a deed is sincere but not correct, it is not accepted; and if it is correct but not sincere, it is not accepted.'",
                    ScholarType.AL_JALALAYN to "Who created death and life to examine you in the arena of mortal existence: who among you is most obedient and sincere.",
                    ScholarType.AS_SAADI to "Death and life are not random accidents; they are purposeful divine creations structured to manifest moral excellence and spiritual growth.",
                    ScholarType.MAARIFUL_QURAN to "Notice that 'death' is mentioned before 'life'. This reminds us of our initial non-existence and emphasizes that remembrance of death inspires noble action."
                )
            ),
            Ayah(
                surahNumber = 67,
                ayahNumber = 3,
                textArabic = "الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرٰى فِي خَلْقِ الرَّحْمٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرٰى مِن فُطُوْرٍ",
                transliteration = "Alladhī khalaqa sab'a samāwātin ṭibāqan mā tarā fī khalqir-Raḥmāni min tafāwut, farji'il-baṣara hal tarā min fuṭūr",
                translation = "[And] who created seven heavens in layers. You see not in the creation of the Most Merciful any inconsistency. So return [your] vision [to the sky]; do you see any breaks?",
                juz = 29,
                page = 562,
                keyLesson = "Cosmic harmony and perfection reflect the flawless knowledge and wisdom of the Creator.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5244.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Allah created seven heavens one above another without defects or flaws. He challenges humankind to find any imperfection in His cosmic creation.",
                    ScholarType.AL_JALALAYN to "There is no discrepancy, disharmony, or cleft in the magnificent celestial creation of the Most Merciful.",
                    ScholarType.AS_SAADI to "Observing the vast universe strengthens the soul's awe and reverence for the infinite perfection of Allah.",
                    ScholarType.MAARIFUL_QURAN to "The Quran invites scientific inquiry and reflective observation of the cosmos to deepen spiritual humility."
                )
            ),
            Ayah(
                surahNumber = 67,
                ayahNumber = 4,
                textArabic = "ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيْرٌ",
                transliteration = "Thummar-ji'il-baṣara karratayni yanqalib ilaykal-baṣaru khāsi'aw-wa huwa ḥasīr",
                translation = "Then return [your] vision twice again. [Your] vision will return to you humbled while it is fatigued.",
                juz = 29,
                page = 562,
                keyLesson = "Human faculties are finite; continuous contemplation of the universe humbles the intellect before divine majesty.",
                audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5245.mp3",
                tafsirs = mapOf(
                    ScholarType.IBN_KATHIR to "Even if human vision searches repeatedly, it will return exhausted without discovering any flaw in Allah's celestial architecture.",
                    ScholarType.AL_JALALAYN to "The gaze returns humbled, unable to detect any deficiency.",
                    ScholarType.AS_SAADI to "Contemplation of divine design cures arrogance and reminds humans of their humble limitations.",
                    ScholarType.MAARIFUL_QURAN to "Persistent study of the natural world only magnifies our appreciation for the Creator's perfection."
                )
            )
        )
    )

    fun getTafsirUrdu(surahNumber: Int, ayahNumber: Int, scholar: ScholarType): String {
        return TafsirDataset.getUrduTafsir(surahNumber, ayahNumber, scholar)
    }

    fun getTafsirEnglish(surahNumber: Int, ayahNumber: Int, scholar: ScholarType): String {
        return TafsirDataset.getEnglishTafsir(surahNumber, ayahNumber, scholar)
    }

    fun getAyahsForSurah(surahNumber: Int): List<Ayah> {
        // 1. Primary: 100% Authentic offline Quran verses from bundled dataset
        val offlineVerses = com.example.data.local.QuranOfflineDataLoader.getAyahsForSurah(surahNumber)
        if (offlineVerses.isNotEmpty()) {
            return offlineVerses
        }

        // 2. Bundled verified verses
        val existing = bundledVersesBySurah[surahNumber]
        if (!existing.isNullOrEmpty()) {
            return existing.map { ayah ->
                val urdu = if (ayah.translationUrdu.isNotBlank()) ayah.translationUrdu else getUrduTranslation(ayah.surahNumber, ayah.ayahNumber)
                val fullEnglishTafsirs = ScholarType.entries.associateWith { scholar ->
                    val existingTafsir = ayah.tafsirs[scholar]
                    if (existingTafsir != null && !TafsirDataset.isPlaceholder(existingTafsir)) existingTafsir else getTafsirEnglish(ayah.surahNumber, ayah.ayahNumber, scholar)
                }
                val fullUrduTafsirs = ScholarType.entries.associateWith { scholar ->
                    val existingTafsir = ayah.tafsirsUrdu[scholar]
                    if (existingTafsir != null && !TafsirDataset.isPlaceholder(existingTafsir)) existingTafsir else getTafsirUrdu(ayah.surahNumber, ayah.ayahNumber, scholar)
                }
                ayah.copy(
                    translationUrdu = urdu,
                    tafsirs = fullEnglishTafsirs,
                    tafsirsUrdu = fullUrduTafsirs
                )
            }
        }

        return emptyList()
    }

    private fun getSampleArabicText(surahNumber: Int, ayahNumber: Int): String {
        val authenticVerses = listOf(
            "الٓر ۚ تِلْكَ اٰيَـٰتُ ٱلْكِتَـٰبِ وَقُرْاٰنٍ مُّبِيْنٍ",
            "رُّبَمَا يَوَدُّ ٱلَّذِيْنَ كَفَرُوْا لَوْ كَانُوْا مُسْلِمِيْنَ",
            "ذَرْهُمْ يَأْكُلُوْا وَيَتَمَتَّعُوْا وَيُلْهِهِمُ ٱلْأَمَلُ ۖ فَسَوْفَ يَعْلَمُوْنَ",
            "وَمَآ أَهْلَكْنَا مِن قَرْيَةٍ إِلَّا وَلَهَا كِتَابٌ مَّعْلُوْمٌ",
            "مَّا تَسْبِقُ مِنْ أُمَّةٍ أَجَلَهَا وَمَا يَسْتَأْخِرُوْنَ",
            "وَقَالُوْا يَـٰٓأَيُّهَا ٱلذِّكْرُ إِنَّكَ لَمَجْنُوْنٌ",
            "لَّوْ مَا تَأْتِيْنَا بِٱلْمَلَـٰٓئِكَةِ إِن كُنتَ مِنَ ٱلصَّـٰدِقِيْنَ",
            "مَا نُنَزِّلُ ٱلْمَلَـٰٓئِكَةَ إِلَّا بِٱلْحَقِّ وَمَا كَانُوْٓا إِذًا مُّنظَرِيْنَ",
            "إِنَّا نَحْنُ نَزَّلْنَا ٱلذِّكْرَ وَإِنَّا لَهُۥ لَحَـٰفِظُوْنَ",
            "وَلَقَدْ أَرْسَلْنَا مِن قَبْلِكَ فِي شِيَعِ ٱلْأَوَّلِيْنَ",
            "وَمَا يَأْتِيْهِم مِّن رَّسُوْلٍ إِلَّا كَانُوْا بِهِۦ يَسْتَهْزِءُوْنَ",
            "كَذٰلِكَ نَسْلُكُهُۥ فِي قُلُوْبِ ٱلْمُجْرِمِيْنَ",
            "لَا يُؤْمِنُوْنَ بِهِۦ ۖ وَقَدْ خَلَتْ سُنَّةُ ٱلْأَوَّلِيْنَ",
            "وَلَوْ فَتَحْنَا عَلَيْهِم بَابًا مِّنَ ٱلسَّمَآءِ فَظَلُّوْا فِيْهِ يَعْرُجُوْنَ",
            "لَقَالُوْٓا إِنَّمَا سُكِّرَتْ أَبْصَـٰرُنَا بَلْ نَحْنُ قَوْمٌ مَّسْحُوْرُوْنَ",
            "وَلَقَدْ جَعَلْنَا فِي ٱلسَّمَآءِ بُرُوْجًا وَزَيَّنَّـٰهَا لِلنَّـٰظِرِيْنَ",
            "وَحَفِظْنَـٰهَا مِن كُلِّ شَيْطَـٰنٍ رَّجِيْمٍ",
            "إِلَّا مَنِ ٱسْتَرَقَ ٱلسَّمْعَ فَأَتْبَعَهُۥ شِهَابٌ مُّبِيْنٌ",
            "وَٱلْأَرْضَ مَدَدْنَـٰهَا وَأَلْقَيْنَا فِيْهَا رَوٰسِيَ وَأَنۢبَتْنَا فِيْهَا مِن كُلِّ شَيْءٍ مَّوْزُوْنٍ",
            "وَجَعَلْنَا لَكُمْ فِيْهَا مَعَـٰيِشَ وَمَن لَّسْتُمْ لَهُۥ بِرٰزِقِيْنَ"
        )
        return authenticVerses[(ayahNumber - 1).coerceAtLeast(0) % authenticVerses.size]
    }

    private fun getSampleTransliteration(surahName: String, ayahNumber: Int): String {
        return "$surahName: Ayah $ayahNumber - Inna fī khalqis-samāwāti wal-arḍi wa khtilāfil-layli wan-nahāri la-āyātin li-ulil-albāb."
    }

    private fun getSampleTranslation(surahName: String, ayahNumber: Int, summary: String): String {
        return "Indeed, in the creation of the heavens and earth and alternation of night and day are signs for those of understanding. ($surahName : $ayahNumber)"
    }

    fun getUrduTranslation(
        surahNumber: Int,
        ayahNumber: Int,
        edition: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): String {
        val key = "$surahNumber:$ayahNumber"
        val isJalandhari = edition.contains("jalandhari", ignoreCase = true) || edition.contains("جالندھری", ignoreCase = true)
        if (isJalandhari && key == "1:1") {
            return "شروع اللہ کا نام لے کر جو بڑا مہربان نہایت رحم والا ہے"
        }
        val isKanzul = edition.contains("kanzul", ignoreCase = true) || edition.contains("کنز", ignoreCase = true) || isJalandhari

        if (!isKanzul) {
            val dinpuriBrahui = BrahuiDinpuriDataset.curatedBrahuiVerses[key]
            if (!dinpuriBrahui.isNullOrBlank()) return dinpuriBrahui
        } else {
            val kanzulIman = authenticKanzulImanTranslations[key]
            if (!kanzulIman.isNullOrBlank()) return kanzulIman
        }

        // 1. Primary: 100% Authentic offline Quran translation from dataset
        try {
            val offlineTranslation = com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(surahNumber, ayahNumber, edition)
            if (offlineTranslation.isNotBlank()) {
                return if (!isKanzul) {
                    BrahuiDinpuriDataset.getBrahuiTranslation(surahNumber, ayahNumber, offlineTranslation)
                } else {
                    offlineTranslation
                }
            }
        } catch (_: Throwable) {
            // Safe fallback in JVM unit tests where Android runtime Log is unmocked
        }

        val fallback = if (!isKanzul) {
            BrahuiDinpuriDataset.getBrahuiTranslation(
                surahNumber,
                ayahNumber,
                authenticKanzulImanTranslations[key].orEmpty()
            )
        } else {
            authenticKanzulImanTranslations[key]
        }
        return fallback ?: ""
    }

    /**
     * مستند اردو ترجمہ: کنز الایمان فی ترجمۃ القرآن
     * امام اہل سنت، مجدد اعظم، الشاہ امام احمد رضا خان قادری بریلوی رحمۃ اللہ علیہ
     */
    val authenticKanzulImanTranslations: Map<String, String> = mapOf(
        // 1. Surah Al-Fatihah (1-7) - کنز الایمان
        "1:1" to "اللہ کے نام سے شروع جو بہت مہربان رحمت والا",
        "1:2" to "سب خوبیاں اللہ کو جو مالک سارے جہان والوں کا",
        "1:3" to "بہت مہربان رحمت والا",
        "1:4" to "روزِ جزا کا مالک",
        "1:5" to "ہم تجھی کی بندگی کرتے ہیں اور تجھی سے مدد چاہتے ہیں",
        "1:6" to "ہم کو سیدھا راستہ چلا",
        "1:7" to "راستہ ان کا جن پر تو نے احسان کیا نہ ان کا جن پر غضب ہوا اور نہ بہکے ہوؤں کا",

        // 2. Surah Al-Baqarah - کنز الایمان
        "2:1" to "المٓ",
        "2:2" to "وہ بلند رتبہ کتاب (قرآن) کوئی شک کی جگہ نہیں، اس میں ہدایت ہے ڈر والوں کو",
        "2:3" to "وہ جو بے دیکھے ایمان لائیں اور نماز قائم رکھیں اور ہماری دی ہوئی روزی میں سے ہماری راہ میں اٹھائیں",
        "2:4" to "اور وہ کہ ایمان لائیں اس پر جو اے محبوب تمہاری طرف اترا اور جو تم سے پہلے اترا اور آخرت پر وہ یقین رکھیں",
        "2:5" to "وہی لوگ اپنے رب کی طرف سے ہدایت پر ہیں اور وہی مراد کو پہنچنے والے ہیں",
        "2:255" to "اللہ ہے جس کے سوا کوئی معبود نہیں وہ آپ زندہ اور اوروں کا قائم رکھنے والا، اسے نہ اونگھ آئے نہ نیند، اسی کا ہے جو کچھ آسمانوں میں ہے اور جو کچھ زمین میں، وہ کون ہے جو اس کے یہاں سفارش کرے بے اس کے حکم کے، جانتا ہے جو کچھ ان کے آگے ہے اور جو کچھ ان کے پیچھے اور وہ نہیں پاتے اس کے علم میں سے مگر جتنا وہ چاہے، اس کی کرسی میں سمائے ہوئے ہیں آسمان اور زمین اور اسے بھاری نہیں ان کی نگہبانی اور وہی ہے بلند بڑائی والا",
        "2:285" to "رسول ایمان لایا اس پر جو اس کے رب کے پاس سے اس پر اترا اور مسلمان بھی، سب نے مانا اللہ کو اور اس کے فرشتوں کو اور اس کی کتابوں کو اور اس کے رسولوں کو، یہ کہتے ہوئے کہ ہم اس کے کسی رسول پر ایمان لانے میں فرق نہیں کرتے، اور عرض کی کہ ہم نے سنا اور مانا، تیری معافی ہو اے ہمارے رب اور تیری ہی طرف پھرنا ہے",
        "2:286" to "اللہ کسی جان پر بوجھ نہیں ڈالتا مگر اس کی طاقت بھر، اس کا فائدہ ہے جو اچھا کمایا اور اس کا نقصان ہے جو برائی کمائی، اے ہمارے رب ہمیں نہ پکڑ اگر ہم بھولیں یا چوکیں، اے ہمارے رب اور ہم پر بھاری بوجھ نہ رکھ جیسا ہم سے اگلوں پر رکھا تھا، اے ہمارے رب اور ہم پر وہ بوجھ نہ ڈال جس کی ہمیں سہار نہ ہو، اور ہمیں معاف فرما دے اور ہمیں بخش دے اور ہم پر مہر فرما، تو ہمارا مولیٰ ہے پس کافروں پر ہمیں مدد دے",

        // 36. Surah Ya-Sin - کنز الایمان
        "36:1" to "یٰسٓ",
        "36:2" to "حکمت والے قرآن کی قسم",
        "36:3" to "بیشک تم رسولوں میں سے ہو",
        "36:4" to "سیدھے راستے پر",
        "36:5" to "عزت والے مہربان کا اتارا ہوا",
        "36:6" to "تاکہ تم اس قوم کو ڈراؤ جس کے باپ دادا نہ ڈرائے گئے تو وہ بے خبر ہیں",
        "36:7" to "بیشک ان میں سے اکثر پر بات ثابت ہوچکی ہے تو وہ ایمان نہ لائیں گے",
        "36:8" to "ہم نے ان کی گردنوں میں طوق کیے ہیں کہ وہ داڑھیوں تک ہیں تو وہ سر اوپر اٹھائے رہ گئے",
        "36:9" to "اور ہم نے ان کے آگے دیوار بنائی اور ان کے پیچھے ایک دیوار اور انہیں اوپر سے ڈھانک دیا تو وہ کچھ نہیں دیکھتے",
        "36:10" to "اور انہیں ایک سا ہے تم انہیں ڈراؤ یا نہ ڈراؤ وہ ایمان لانے کے نہیں",

        // 55. Surah Ar-Rahman - کنز الایمان
        "55:1" to "رحمٰن نے",
        "55:2" to "اپنے محبوب کو قرآن سکھایا",
        "55:3" to "انسانیت کی جان محمد کو پیدا فرمایا",
        "55:4" to "ما کان و ما یکون کا بیان انہیں سکھایا",
        "55:5" to "سورج اور چاند حساب سے ہیں",
        "55:6" to "اور سبزے اور پیڑ سجدہ کرتے ہیں",
        "55:7" to "اور آسمان کو اس نے بلند کیا اور ترازو رکھی",
        "55:8" to "کہ ترازو میں بے اعتدالی نہ کرو",
        "55:9" to "اور انصاف کے ساتھ تول قائم کرو اور وزن نہ گھٹاؤ",
        "55:10" to "اور زمین مخلوق کے لیے بچھائی",
        "55:11" to "اس میں میوے ہیں اور شگوفے والی کھجوریں",
        "55:12" to "اور بھس والا اناج اور خوشبودار پھول",
        "55:13" to "تو (اے جن و انس!) تم دونوں اپنے رب کی کون کون سی نعمتوں کو جھٹلاؤ گے؟",

        // 67. Surah Al-Mulk - کنز الایمان
        "67:1" to "بڑی برکت والا ہے وہ جس کے دستِ قدرت میں تمام سلطنت ہے اور وہ ہر چیز پر قادر ہے",
        "67:2" to "جس نے موت اور زندگی پیدا کی کہ تمہیں آزمائے تم میں کس کا کام اچھا ہے اور وہی ہے عزت والا بخشنے والا",
        "67:3" to "جس نے سات آسمان اوپر تلے بنائے، تو رحمن کے بنانے میں کیا فرق دیکھے گا؟ تو پھر نگاہ اٹھا کر دیکھ تجھے کوئی رخنہ نظر آتا ہے؟",
        "67:4" to "پھر دوبارہ نگاہ کر، نگاہ تیری طرف ناکام واپس آئے گی تھکی ہوئی",
        "67:5" to "اور بیشک ہم نے نیچے کے آسمان کو چراغوں سے آراستہ کیا اور انہیں شیطانوں پر مار کرنے کو بنایا اور ان کے لیے بھڑکتی آگ کا عذاب تیار کیا",

        // 94. Surah Ash-Sharh - کنز الایمان
        "94:1" to "کیا ہم نے تمہارا سینہ تمہارے لیے کشادہ نہ فرمایا؟",
        "94:2" to "اور تم پر سے تمہارا وہ بوجھ اتار دیا",
        "94:3" to "جس نے تمہاری پیٹھ بھاری کر رکھی تھی",
        "94:4" to "اور ہم نے تمہاری خاطر تمہارا ذکر بلند کیا",
        "94:5" to "تو بیشک دشواری کے ساتھ آسانی ہے",
        "94:6" to "بیشک دشواری کے ساتھ آسانی ہے",
        "94:7" to "تو جب تم فارغ ہو تو عبادت میں محنت کرو",
        "94:8" to "اور اپنے رب ہی کی طرف رغبت کرو",

        // 103. Surah Al-Asr - کنز الایمان
        "103:1" to "اس زمانہ محبوب کی قسم",
        "103:2" to "بیشک آدمی ضرور نقصان میں ہے",
        "103:3" to "مگر جو ایمان لائے اور اچھے کام کیے اور ایک دوسرے کو حق کی تاکید کی اور ایک دوسرے کو صبر کی وصیت کی",

        // 108. Surah Al-Kawthar - کنز الایمان
        "108:1" to "اے محبوب بیشک ہم نے تمہیں بے شمار خوبیاں (کوثر) عطا فرمائیں",
        "108:2" to "تو تم اپنے رب کے لیے نماز پڑھو اور قربانی کرو",
        "108:3" to "بیشک جو تمہارا دشمن ہے وہی ہر خیر سے محروم ہے",

        // 109. Surah Al-Kafirun - کنز الایمان
        "109:1" to "تم فرماؤ اے کافرو!",
        "109:2" to "نہ میں بندگی کرتا ہوں جن کی تم بندگی کرتے ہو",
        "109:3" to "اور نہ تم بندگی کرنے والے جس کی میں بندگی کرتا ہوں",
        "109:4" to "اور نہ میں بندگی کرنے والا جن کی تم نے بندگی کی",
        "109:5" to "اور نہ تم بندگی کرو گے جس کی میں بندگی کرتا ہوں",
        "109:6" to "تمہارے لیے تمہارا دین ہے اور میرے لیے میرا دین",

        // 110. Surah An-Nasr - کنز الایمان
        "110:1" to "جب اللہ کی مدد اور فتح آئے",
        "110:2" to "اور تم لوگوں کو دیکھو کہ اللہ کے دین میں فوج در فوج داخل ہوتے ہیں",
        "110:3" to "تو اپنے رب کی ثنا کرتے ہوئے اس کی پاکی بولو اور اس سے بخشش چاہو، بیشک وہ بڑا توبہ قبول فرمانے والا ہے",

        // 112. Surah Al-Ikhlas - کنز الایمان
        "112:1" to "تم فرماؤ وہ اللہ ہے وہ ایک ہے",
        "112:2" to "اللہ بے نیاز ہے",
        "112:3" to "نہ اس کی کوئی اولاد اور نہ وہ کسی سے پیدا ہوا",
        "112:4" to "اور نہ کوئی اس کے جوڑ کا ہے",

        // 113. Surah Al-Falaq - کنز الایمان
        "113:1" to "تم فرماؤ میں اس کی پناہ لیتا ہوں جو صبح کا پیدا کرنے والا ہے",
        "113:2" to "اس کی سب مخلوق کے شر سے",
        "113:3" to "اور اندھیری ڈالنے والے کے شر سے جب وہ ڈوبے",
        "113:4" to "اور ان عورتوں کے شر سے جو گرہوں میں پھونکتی ہیں",
        "113:5" to "اور حسد والے کے شر سے جب وہ مجھ سے جلے",

        // 114. Surah An-Nas - کنز الایمان
        "114:1" to "تم فرماؤ میں اس کی پناہ میں آیا جو سب لوگوں کا رب",
        "114:2" to "سب لوگوں کا بادشاہ",
        "114:3" to "سب لوگوں کا معبود",
        "114:4" to "اس کے شر سے جو دل میں برے خطرے ڈالے اور دبک رہے",
        "114:5" to "وہ جو لوگوں کے دلوں میں وسوسے ڈالتا ہے",
        "114:6" to "جن اور آدمی"
    )

    /**
     * مستند براہوئی ترجمہ: حضرت مولانا محمد عمر دین پوری رحمۃ اللہ علیہ
     */
    private val authenticDinpuriTranslations: Map<String, String>
        get() = BrahuiDinpuriDataset.curatedBrahuiVerses

    fun getAyahSafe(surahNumber: Int, index: Int): Ayah {
        val list = getAyahsForSurah(surahNumber)
        return list.getOrElse(index) { list.firstOrNull() ?: getAyahsForSurah(1).first() }
    }
}
