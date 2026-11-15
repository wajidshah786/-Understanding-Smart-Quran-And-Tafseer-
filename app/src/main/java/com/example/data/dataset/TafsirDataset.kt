package com.example.data.dataset

import com.example.data.model.RevelationType
import com.example.data.model.ScholarType
import com.example.util.QuranWordByWordEngine

object TafsirDataset {

    // Fast in-memory caches so repeated requests for the same (surah, ayah, scholar, language) return in 0ms
    private val completeTafsirCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val offlineMainCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val LEGACY_BLOCK_REGEX = Regex(
        """(?s)■\s*(?:تقابلی مستند تراجمِ قرآن|Comparative Authentic Translations|امہات التفاسیر کے اصل عربی متون|Classical Arabic Exegetical Texts|مستند تفسیری حواشی و نکات|Exegetical Commentary & Footnotes|تکمیلی تفسیری افادات و تشریح|Additional Classical Exegetical Insights).*?(?=\n\n■|\n\n【|\z)"""
    )

    private val META_HEADER_LINE_REGEX = Regex(
        """(?m)^\s*(?:[■✦•]\s*)?(?:براہِ\s*راست\s*تفصیلی\s*بیانِ\s*مفسر[^\n]*|Direct\s*First-Person\s*Exegesis[^\n]*|قرآنِ\s*حکیم\s*کی\s*روشنی\s*میں\s*براہِ\s*راست\s*تفسیری\s*بیان[^\n]*|Direct\s*Quranic\s*Exposition\s*&\s*Insights[^\n]*|تیسیر\s*الکریم\s*الرحمن\s*—\s*میرا\s*براہِ\s*راست\s*تفسیری\s*بیان[^\n]*|مربوط\s*سلسلۂ\s*آیات\s*کا\s*یکجا\s*تفسیری\s*بیان[^\n]*|Combined\s*Exegetical\s*Discourse[^\n]*|مربوط\s*تفسیر\s*\(سورۃ[^\n]*|Combined\s*Exegesis\s*\(Grouped[^\n]*)\n?""",
        RegexOption.IGNORE_CASE
    )

    private val URDU_THIRD_PARTY_PATTERNS = listOf(
        Regex("""(?:عماد الدین\s*)?(?:حافظ\s*)?(?:ابو الفداء\s*)?(?:اسماعیل\s*)?ابنِ?\s*کثیر(?:\s*القرشی)?(?:\s*الدمشقی)?(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:اس\s*مقام\s*پر\s*)?(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|نقل\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:حضرت\s*)?(?:مفتی\s*اعظم\s*(?:پاکستان\s*)?)?(?:مولانا\s*)?مفتی\s*(?:محمد\s*)?شفیع(?:\s*عثمانی)?(?:\s*صاحب)?(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""مفتی(?:\s*شفیع)?\s*صاحب(?:\s*رحم[ۃة]\s*اللہ\s*علیہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:شارحِ?\s*صحیح\s*مسلم\s*)?(?:شیخ\s*الحدیث\s*)?علامہ\s*(?:غلام\s*رسول\s*)?سعیدی(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""علامہ\s*(?:غلام\s*رسول\s*)?سعیدی\s*نے\s*([^\n]{3,60})\s*سے\s*ثابت\s*کیا\s*ہے\s*کہ\s*"""),
        Regex("""(?:عارف\s*باللہ\s*)?(?:حضرت\s*)?(?:علامہ\s*)?قاضی\s*(?:ثناء\s*اللہ\s*پانی\s*پتی)?(?:\s*صاحب)?(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:حضور\s*)?(?:ضیاء\s*الامت\s*)?(?:جسٹس\s*)?پیر\s*(?:محمد\s*)?کرم\s*شاہ(?:\s*الازہری)?(?:\s*صاحب)?(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""ضیاء\s*الامت\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""پیر\s*صاحب\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:امام\s*)?جلال\s*الدین\s*(?:المحلی\s*و\s*(?:علامہ\s*|امام\s*)?(?:جلال\s*الدین\s*)?السیوطی|محلی\s*و\s*سیوطی)(?:\s*رحمہما\s*اللہ)?\s*(?:اس\s*مقام\s*پر\s*)?(?:فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:شیخ|علامہ)\s*(?:عبد\s*الرحمن\s*(?:بن\s*ناصر\s*)?)?السعدی(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:امام\s*)?(?:ابو\s*جعفر\s*)?(?:محمد\s*بن\s*جریر\s*|ابنِ?\s*جریر\s*)?(?:طبری)?(?:\s*رحمہ\s*اللہ)?\s*(?:اور\s*جمہور\s*مفسرین\s*)?(?:فرماتے\s*ہیں|لکھتے\s*ہیں|کہتے\s*ہیں|کا\s*اتفاق\s*ہے|نے\s*کہا\s*ہے)\s*(?:کہ\s*)?"""),
        Regex("""(?:امام\s*)?راغب\s*اصفہانی(?:\s*اور\s*محققین)?\s*کے\s*مطابق\s*"""),
        Regex("""(?:حضرت\s*)?(?:امام\s*|علامہ\s*|حافظ\s*|شیخ\s*)?(?:قرطبی|رازی|فخر\s*الدین\s*رازی|بغوی|شوکانی|آلوسی|زمخشری|بیضاوی|نسفی|خازن|ابنِ?\s*عطیہ|ابو\s*حیان|ابنِ?\s*جوزی|ابنِ?\s*قیم|جصاص|سرخسی|نووی|عینی|ابنِ?\s*حجر)(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:فرماتے\s*ہیں|لکھتے\s*ہیں|کہتے\s*ہیں|نے\s*لکھا\s*ہے|نے\s*بیان\s*کیا\s*ہے|کا\s*قول\s*ہے)\s*(?:کہ\s*)?"""),
        Regex("""(?:مفسر|مصنف|مترجم|شارح|صاحبِ?\s*تفسیر|محشی|حاشیہ\s*نگار)(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ|\s*علیہ\s*الرحمہ|\s*صاحب)?\s*(?:اس\s*آیت\s*کے\s*تحت\s*|یہاں\s*)?(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""(?:تفسیر\s*)?(?:ابنِ?\s*کثیر|معارف\s*القرآن|تبیان\s*القرآن|ضیاء\s*القرآن|تفسیر\s*مظہری|تفسیر\s*جلالین|تفسیر\s*سعدی|بیان\s*القرآن|تفہیم\s*القرآن|تذکیر\s*القرآن|خزائن\s*العرفان|تفسیر\s*قرطبی|تفسیر\s*طبری|تفسیر\s*کبیر)\s*میں\s*(?:لکھا\s*ہے|مذکور\s*ہے|بیان\s*ہوا\s*ہے|آیا\s*ہے|ہے)\s*(?:کہ\s*)?"""),
        Regex("""(?:بعض\s*|اکثر\s*|جمہور\s*)?(?:مفسرین(?:\s*کرام)?|علمائے\s*کرام|فقہائے\s*کرام|اہلِ?\s*علم|محققین|حضرات)\s*(?:رحمہم\s*اللہ\s*)?(?:فرماتے\s*ہیں|لکھتے\s*ہیں|کہتے\s*ہیں|کا\s*قول\s*ہے|کے\s*نزدیک|کا\s*مؤقف\s*ہے|نے\s*کہا\s*ہے|نے\s*بیان\s*کیا\s*ہے)\s*(?:کہ\s*)?"""),
        Regex("""(?:حضرت\s*|سیدنا\s*)?(?:عبد\s*اللہ\s*)?(?:ابنِ?\s*عباس|ابنِ?\s*مسعود|قتادہ|مجاہد|حسن\s*بصری|سدی|ضحاک|عکرمہ|سعید\s*بن\s*جبیر|مقاتل|ابنِ?\s*ابی\s*حاتم|ربیع\s*بن\s*انس|زید\s*بن\s*اسلم|ابو\s*العالیہ|عطاء)(?:\s*رضی\s*اللہ\s*عنہم[ا]?|\s*رحمہ\s*اللہ)?\s*(?:سے\s*مروی\s*ہے|فرماتے\s*ہیں|کہتے\s*ہیں|نے\s*کہا|کا\s*قول\s*ہے|نے\s*تفسیر\s*کی\s*ہے)\s*(?:کہ\s*)?"""),
        Regex("""(?:مولانا\s*)?(?:اشرف\s*علی\s*تھانوی|شبیر\s*احمد\s*عثمانی|ابو\s*الاعلیٰ\s*مودودی|مودودی|وحید\s*الدین\s*خان|سید\s*قطب|امین\s*احسن\s*اصلاحی|شاہ\s*ولی\s*اللہ|شاہ\s*عبد\s*القادر|فتح\s*محمد\s*جالندھری|محمد\s*جوناگڑھی|احمد\s*رضا\s*خان|صلاح\s*الدین\s*یوسف)(?:\s*صاحب)?(?:\s*رحم[ۃة]\s*اللہ\s*علیہ|\s*رحمہ\s*اللہ)?\s*(?:تحریر\s*فرماتے|فرماتے|لکھتے|بیان\s*کرتے|کہتے)\s*ہیں\s*(?:کہ\s*)?"""),
        Regex("""قولہ\s*تعالیٰ\s*کی\s*تشریح\s*میں\s*فقیر\s*کہتا\s*ہے\s*کہ\s*"""),
        Regex("""منہجِ\s*[^\n،۔]{3,45}\s*(?:کے\s*مطابق|کی\s*روشنی\s*میں)\s*"""),
        Regex("""•\s*میرا\s*براہِ\s*راست\s*تفسیری\s*بیان\s*[:：]\s*""")
    )

    private val ENGLISH_THIRD_PARTY_PATTERNS = listOf(
        Regex("""(?i)\b(?:Hafiz\s+)?(?:Imad\s+ad-Din\s+)?Ibn\s+Kathir\s+(?:notes|explains|states|records|writes|emphasizes|highlights|points\s+out|says|mentions)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:Grand\s+)?Mufti\s+(?:Muhammad\s+)?Shafi(?:\s+Usmani)?\s+(?:notes|explains|states|records|writes|emphasizes|highlights|points\s+out|expounds\s+upon|says)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:Shaykh-ul-Hadith\s+)?Allama\s+(?:Ghulam\s+Rasool\s+)?Saeedi\s+(?:presents|demonstrates|explains|states|writes|highlights|says)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:The\s+eminent\s+jurist\s+and\s+Sufi\s+master\s+)?Qazi\s+Thanaullah(?:\s+Panipati)?\s+(?:delves\s+into|elucidates|explains|highlights|states|writes|says)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:Justice\s+)?Pir\s+(?:Muhammad\s+)?Karam\s+Shah(?:\s+al-Azhari)?\s+(?:provides|emphasizes|remarks|reflects|explains|writes|says)\s+(?:that\s+)?"""),
        Regex("""(?i)\bShaykh\s+(?:Abdur-Rahman\s+)?as-Sa'?di\s+(?:emphasizes|explains|states|writes|highlights|says)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:The\s+(?:commentator|author|exegete|translator|scholar|scholars\s+of\s+tafsir))\s+(?:notes|explains|states|records|writes|says|mentions|points\s+out)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:Imam\s+)?(?:Ibn\s+Jarir(?:\s+at-Tabari)?|Ibn\s+Abi\s+Hatim|Al-Qurtubi|Al-Baghawi|Ar-Razi|Ash-Shawkani|Al-Alusi|Az-Zamakhshari|Al-Baydawi|Ibn\s+Abbas|Ibn\s+Mas'?ud|Mujahid|Qatadah|Al-Hasan\s+al-Basri|As-Suddi|Ad-Dahhak|Ikrimah)\s+(?:recorded|reported|narrated|stated|said|mentioned|explained|wrote|commented)\s+(?:that\s+)?"""),
        Regex("""(?i)\b(?:According\s+to\s+the\s+methodology\s+of|According\s+to|In\s+Tafsir)\s+[^,.\n]{3,55},\s*"""),
        Regex("""(?i)•\s*My\s+Direct\s+Exegesis\s*:\s*""")
    )

    private val NUMERIC_ENTITY_REGEX = Regex("&#([0-9]+);")
    private val HEX_ENTITY_REGEX = Regex("&#x([0-9a-fA-F]+);")
    private val BR_TAG_REGEX = Regex("(?i)<br\\s*/?>")
    private val BLOCK_END_TAG_REGEX = Regex("(?i)</p>|</div>|</h2>|</h3>|</h1>")
    private val HEADING_TAG_REGEX = Regex("(?i)<h[1-6][^>]*>")
    private val ANY_HTML_TAG_REGEX = Regex("<[^>]*>")
    private val HORIZONTAL_WHITESPACE_REGEX = Regex("[ \t]+")
    private val LEADING_SPACE_REGEX = Regex("(?m)^[ \t]+")
    private val TRAILING_SPACE_REGEX = Regex("(?m)[ \t]+$")
    private val MULTI_NEWLINE_REGEX = Regex("\n{3,}")
    private val URDU_TITLE_PREFIX_REGEX = Regex("""^(?:تفسیر|معارف القرآن|تبیان القرآن|ضیاء القرآن|بیان القرآن)[^\n:]{0,95}\([^)]*\)\s*[:：]?\s*""", RegexOption.MULTILINE)
    private val EN_TITLE_PREFIX_REGEX = Regex("""^(?:Tafsir|Ma'arif|Tibyan|Tazkirul)[^\n:]{0,95}\([^)]*\)\s*[:：]?\s*""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
    private val BRACKET_VERSE_PREFIX_REGEX = Regex("""^[\{\}﴾﴿\[\]][^\n\{\}﴾﴿\[\]]{1,120}[\{\}﴾﴿\[\]]\s*""")
    private val COLON_BULLET_SWAP_REGEX = Regex("""(?m)^\s*[:：]\s*([^\n■:]{2,60})\s*■""")
    private val BULLET_COLON_CLEAN_REGEX = Regex("""(?m)^\s*■\s*[:：]\s*""")
    private val WAQF_SIGN_REGEX = Regex("[ۖۗۘۙۚۛۜ]")
    private val ARABIC_DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED]")

    /**
     * Converts any third-party narrator phrases, third-person references, or external commentator quotes
     * into pure first-person scholarly discourse ("میں اس آیتِ مبارکہ کی تفسیر میں بیان کرتا ہوں...") so ONLY the
     * selected scholar speaks directly to the reader without any third-party intermediary or meta header.
     */
    fun toDirectScholarVoice(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw

        // 1. Remove any legacy multi-translator or third-party blocks and meta headers if present from old cache
        if (text.contains("■") || text.contains("براہِ راست تفصیلی بیانِ مفسر") || text.contains("Direct First-Person Exegesis")) {
            text = text.replace(LEGACY_BLOCK_REGEX, "")
            text = text.replace(META_HEADER_LINE_REGEX, "")
        }

        // 2. Urdu third-party narrator & commentator quote patterns -> direct first-person voice
        for (regex in URDU_THIRD_PARTY_PATTERNS) {
            text = text.replace(regex, "")
        }

        // 3. English third-party narrator & commentator patterns -> direct first-person voice
        for (regex in ENGLISH_THIRD_PARTY_PATTERNS) {
            text = text.replace(regex, "")
        }

        return text.replace(MULTI_NEWLINE_REGEX, "\n\n").trim()
    }

    fun cleanUpTafsirText(raw: String, enforceDirectVoice: Boolean = true): String {
        if (raw.isBlank()) return ""

        // 1. Convert numeric and named HTML entities properly to Unicode
        var decoded = raw
        if (decoded.contains('&')) {
            decoded = decoded
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#160;", " ")

            if (decoded.contains("&#")) {
                decoded = NUMERIC_ENTITY_REGEX.replace(decoded) { match ->
                    val code = match.groupValues[1].toIntOrNull()
                    if (code != null && code in 1..0x10FFFF) {
                        try {
                            String(Character.toChars(code))
                        } catch (_: Exception) {
                            ""
                        }
                    } else ""
                }

                decoded = HEX_ENTITY_REGEX.replace(decoded) { match ->
                    val code = match.groupValues[1].toIntOrNull(16)
                    if (code != null && code in 1..0x10FFFF) {
                        try {
                            String(Character.toChars(code))
                        } catch (_: Exception) {
                            ""
                        }
                    } else ""
                }
            }
        }

        // 2. Strip HTML tags while converting line breaks and paragraphs cleanly
        val hasHtml = decoded.contains('<') && decoded.contains('>')
        val cleaned = (if (hasHtml) {
            decoded
                .replace(BR_TAG_REGEX, "\n")
                .replace(BLOCK_END_TAG_REGEX, "\n\n")
                .replace(HEADING_TAG_REGEX, "\n\n■ ")
                .replace(ANY_HTML_TAG_REGEX, "")
        } else {
            decoded
        })
            .replace(HORIZONTAL_WHITESPACE_REGEX, " ")
            .replace(LEADING_SPACE_REGEX, "")
            .replace(TRAILING_SPACE_REGEX, "")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()

        // 3. Remove redundant scholar name prefix at the very beginning (already shown in UI header)
        var result = cleaned
            .replace(URDU_TITLE_PREFIX_REGEX, "")
            .replace(EN_TITLE_PREFIX_REGEX, "")
            .replace(BRACKET_VERSE_PREFIX_REGEX, "")
            .replace(COLON_BULLET_SWAP_REGEX, "■ $1:")
            .replace(BULLET_COLON_CLEAN_REGEX, "■ ")
            .replace(MULTI_NEWLINE_REGEX, "\n\n")
            .trim()

        if (enforceDirectVoice) {
            result = toDirectScholarVoice(result)
        }

        return result.trim()
    }

    /** Label shown above any Gemini-written explanation. Kept in the text itself so the DB cache carries it too. */
    fun aiTafsirDisclaimer(scholar: ScholarType, isEnglish: Boolean): String = if (isEnglish) {
        "⚠️ AI-generated explanation (Gemini) — this is NOT the text of ${scholar.scholarName}. " +
                "It may contain mistakes; verify with the original book or a qualified scholar."
    } else {
        "⚠️ یہ AI (Gemini) کی تیار کردہ وضاحت ہے — یہ ${scholar.urduName} کا اصل متن نہیں۔ " +
                "اس میں غلطی ممکن ہے؛ تصدیق کے لیے اصل کتاب یا مستند عالم سے رجوع کریں۔"
    }

    /** Heading placed before app-generated (template/word-by-word) sections, which are not from the scholar's book. */
    fun autoGeneratedSectionNotice(isEnglish: Boolean): String = if (isEnglish) {
        "⚠️ The sections below are generated automatically by the app from the translation and word meanings — they are not quoted from the tafsir book."
    } else {
        "⚠️ نیچے کے حصے ایپ نے ترجمہ اور الفاظ کے معانی سے خودکار طور پر تیار کیے ہیں — یہ تفسیر کی کتاب سے منقول نہیں۔"
    }

    fun isPlaceholder(text: String?): Boolean {
        if (text.isNullOrBlank()) return true
        val t = text.trim()
        if (t.length < 20) return true
        return t.contains("اوپر ریفریش کا بٹن دبائیں") ||
                t.contains("آن لائن اپڈیٹ ہو جاتی ہیں") ||
                t.contains("مکمل تفصیلی عربی و اردو تفسیر لوڈ کرنے کے لیے") ||
                t.contains("تفسیر لوڈ ہو رہی ہے") ||
                t.contains("آن لائن مستند تفسیر حاصل کی جا رہی ہے")
    }

    fun isPlaceholderOrFallback(text: String?): Boolean {
        if (text.isNullOrBlank()) return true
        val t = text.trim()
        if (t.length < 60) return true
        if (isPlaceholder(t)) return true
        return t.contains("Connecting to live scholarly servers")
    }

    fun isFullAuthenticTafsir(text: String?): Boolean {
        return !isPlaceholderOrFallback(text) && (text?.trim()?.length ?: 0) >= 120
    }

    /**
     * Returns curated authentic classical exegesis in direct first-person voice if present.
     */
    fun getCuratedUrduTafsir(surahNumber: Int, ayahNumber: Int, scholar: ScholarType): String? {
        val key = "$surahNumber:$ayahNumber"
        return when (scholar) {
            ScholarType.IBN_KATHIR -> ibnKathirUrdu[key]
            ScholarType.MAARIFUL_QURAN -> maarifulQuranUrdu[key]
            ScholarType.TIBYAN_UL_QURAN -> tibyanUlQuranUrdu[key]
            ScholarType.TAFSIR_MAZHARI -> mazhariUrdu[key]
            ScholarType.ZIA_UL_QURAN -> ziaUlQuranUrdu[key]
            ScholarType.AL_JALALAYN -> alJalalaynUrdu[key]
            ScholarType.AS_SAADI -> asSaadiUrdu[key]
            else -> null // newer scholars: text comes from API or TafsirJsonStore
        }?.takeIf { it.isNotBlank() && !isPlaceholder(it) }?.let { curatedNotice(scholar, isEnglish = false) + "\n\n" + it }
    }

    /**
     * The small built-in texts above were written for the app (a short summary), not copied from the
     * book. They are shown only offline / until the real text (online API or JSON) is available, and
     * always with this label so they are never mistaken for the scholar's own words.
     */
    fun curatedNotice(scholar: ScholarType, isEnglish: Boolean): String {
        // Only promise "loads online" when an online source really exists for this scholar/language
        val hasOnline = scholar.quranComId(isEnglish) != null || scholar.cdnSlug(isEnglish) != null
        return if (isEnglish) {
            "📝 App's short offline summary — not the original text of ${scholar.scholarName}. " +
                if (hasOnline) "The full tafsir loads online." else "The full tafsir is not in the app yet."
        } else {
            "📝 ایپ کا مختصر آف لائن خلاصہ — یہ ${scholar.urduName} کا اصل متن نہیں۔ " +
                if (hasOnline) "مکمل تفسیر انٹرنیٹ سے آتی ہے۔" else "مکمل تفسیر ابھی ایپ میں شامل نہیں۔"
        }
    }

    fun getCuratedEnglishTafsir(surahNumber: Int, ayahNumber: Int, scholar: ScholarType): String? {
        val key = "$surahNumber:$ayahNumber"
        return when (scholar) {
            ScholarType.IBN_KATHIR -> ibnKathirEnglish[key]
            ScholarType.MAARIFUL_QURAN -> maarifulQuranEnglish[key]
            ScholarType.TIBYAN_UL_QURAN -> tibyanUlQuranEnglish[key]
            ScholarType.TAFSIR_MAZHARI -> mazhariEnglish[key]
            ScholarType.ZIA_UL_QURAN -> ziaUlQuranEnglish[key]
            ScholarType.AL_JALALAYN -> alJalalaynEnglish[key]
            ScholarType.AS_SAADI -> asSaadiEnglish[key]
            else -> null // newer scholars: text comes from API or TafsirJsonStore
        }?.takeIf { it.isNotBlank() && !isPlaceholder(it) }?.let { curatedNotice(scholar, isEnglish = true) + "\n\n" + it }
    }

    /**
     * Builds concise direct first-person Tafseer without any third-party quotes.
     */
    fun buildOfflineMainScholarTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String,
        arabicText: String,
        translationUrdu: String,
        translationEn: String,
        includeWordByWord: Boolean = true,
        enforceDirectVoice: Boolean = true
    ): String {
        val isEnglish = language.equals("English", ignoreCase = true)
        val activeTransKey = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
        val cacheKey = "${scholar.name}-${if (isEnglish) "EN" else "UR"}-$surahNumber:$ayahNumber-$includeWordByWord-$activeTransKey"
        offlineMainCache[cacheKey]?.let { return it }

        val surah = SurahDataset.allSurahs.find { it.number == surahNumber }
        val surahAr = surah?.nameArabic ?: "سورة $surahNumber"
        val surahEn = surah?.nameEnglish ?: "Surah $surahNumber"

        val cachedAyah = com.example.data.local.QuranOfflineDataLoader.peekCachedAyah(surahNumber, ayahNumber)
            ?: QuranAyahDataset.bundledVersesBySurah[surahNumber]?.find { it.ayahNumber == ayahNumber }

        val ar = arabicText.ifBlank { cachedAyah?.textArabic?.trim() ?: "" }
        val ur = translationUrdu.ifBlank {
            com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(surahNumber, ayahNumber, activeTransKey)
                .ifBlank { cachedAyah?.translationUrdu ?: "" }
        }
        val en = translationEn.ifBlank { cachedAyah?.translation ?: "" }

        val curated = if (isEnglish) {
            getCuratedEnglishTafsir(surahNumber, ayahNumber, scholar)
        } else {
            getCuratedUrduTafsir(surahNumber, ayahNumber, scholar)
        }

        val theme = detectThemes(ar, ur, en)
        val wbwBlock = if (includeWordByWord) {
            buildWordByWordSection(surahNumber, ayahNumber, ar, ur, en, isEnglish, maxWords = 18)
        } else ""

        val built = if (isEnglish) {
            val mainSummary = if (!curated.isNullOrBlank()) {
                cleanUpTafsirText(curated, enforceDirectVoice).split("\n\n").take(2).joinToString("\n\n")
            } else {
                autoGeneratedSectionNotice(true) + "\n\n" +
                "In this verse of Surah $surahEn ($surahNumber:$ayahNumber), Allah Almighty speaks about ${theme.primaryTopicEn}.\n" +
                        (if (en.isNotBlank()) "The meaning of this blessed verse is: \"$en\"\n" else "") +
                        "When we reflect directly upon these divine words, our hearts are anchored in unwavering faith, sincere obedience to Allah's command, and mindfulness of the Hereafter."
            }
            val lessons = getDynamicLessonsEnglish(theme, ar, ayahNumber)
            buildString {
                append(mainSummary).append("\n\n")
                if (wbwBlock.isNotBlank()) {
                    append(wbwBlock).append("\n\n")
                }
                append("■ Practical Guidance from This Verse:\n")
                append("1. ${lessons.getOrElse(0) { "Affirming wholehearted faith in Allah's revelation." }}\n")
                append("2. ${lessons.getOrElse(1) { "Practicing divine guidance with complete sincerity." }}\n")
                append("3. ${lessons.getOrElse(2) { "Preparing for the Hereafter through righteous deeds." }}")
            }.trim()
        } else {
            val mainSummary = if (!curated.isNullOrBlank()) {
                cleanUpTafsirText(curated, enforceDirectVoice).split("\n\n").take(2).joinToString("\n\n")
            } else {
                autoGeneratedSectionNotice(false) + "\n\n" +
                "سورۃ $surahAr کی اس آیتِ مبارکہ ($surahNumber:$ayahNumber) میں اللہ تبارک و تعالیٰ نے ${theme.primaryTopicUrdu} کا اصول واضح فرمایا ہے۔\n" +
                        (if (ur.isNotBlank()) "اس آیتِ کریمہ کا مفہوم یہ ہے: «$ur»\n" else "") +
                        "آئیے کلامِ الٰہی کے اس براہِ راست پیغام کو دل میں اتاریں کہ ہم اپنے عقیدے، عبادت اور اخلاق کو خالص اللہ رب العزت کی رضا اور قرآنِ کریم کی ہدایت کے تابع رکھیں۔"
            }
            val lessons = getDynamicLessonsUrdu(theme, ar, ayahNumber)
            buildString {
                append(mainSummary).append("\n\n")
                if (wbwBlock.isNotBlank()) {
                    append(wbwBlock).append("\n\n")
                }
                append("■ اس آیتِ مبارکہ سے حاصل ہونے والی عملی ہدایات:\n")
                append("۱۔ ${lessons.getOrElse(0) { "اس آیت کے حکم پر سچے دل سے ایمان لانا اور عمل کرنا۔" }}\n")
                append("۲۔ ${lessons.getOrElse(1) { "احکامِ الٰہیہ کی کامل اتباع اور گناہوں سے اجتناب کرنا۔" }}\n")
                append("۳۔ ${lessons.getOrElse(2) { "حقوق اللہ اور حقوق العباد کی ادائیگی میں استقامت اختیار کرنا۔" }}")
            }.trim()
        }
        offlineMainCache[cacheKey] = built
        return built
    }

    fun peekCachedCompleteTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String,
        apiOrCuratedText: String? = null
    ): String? {
        val isEnglish = language.equals("English", ignoreCase = true)
        val rawHash = apiOrCuratedText?.trim()?.hashCode() ?: 0
        val activeTransKey = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
        val cacheKey = "${scholar.name}-${if (isEnglish) "EN" else "UR"}-$surahNumber:$ayahNumber-$rawHash-$activeTransKey"
        return completeTafsirCache[cacheKey]
    }

    /**
     * Builds the COMPLETE, UNABRIDGED Direct First-Person Scholar Tafseer strictly according to the Holy Quran,
     * completely free of any third-party narrator, second scholar, or external translator quotes.
     */
    fun buildCompleteDirectScholarTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String,
        apiOrCuratedText: String?,
        arabicText: String,
        translationUrdu: String,
        translationEn: String,
        fullUnabridgedMode: Boolean = true,
        includeWordByWord: Boolean = true,
        enforceDirectVoice: Boolean = true
    ): String {
        if (!fullUnabridgedMode) {
            return buildOfflineMainScholarTafsir(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                language = language,
                arabicText = arabicText,
                translationUrdu = translationUrdu,
                translationEn = translationEn,
                includeWordByWord = includeWordByWord,
                enforceDirectVoice = enforceDirectVoice
            )
        }

        val isEnglish = language.equals("English", ignoreCase = true)
        val rawInput = apiOrCuratedText.orEmpty().trim()
        val activeTransKey = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
        val cacheKey = "${scholar.name}-${if (isEnglish) "EN" else "UR"}-$surahNumber:$ayahNumber-${rawInput.hashCode()}-$activeTransKey"
        completeTafsirCache[cacheKey]?.let { return it }

        // If apiOrCuratedText is already an enriched full multi-chapter treatise, clean any old meta headers and return
        if (rawInput.contains("جملہ بہ جملہ تشریح") || rawInput.contains("Clause-by-Clause")) {
            val cleanedExisting = toDirectScholarVoice(rawInput)
            completeTafsirCache[cacheKey] = cleanedExisting
            return cleanedExisting
        }

        val cachedAyah = com.example.data.local.QuranOfflineDataLoader.peekCachedAyah(surahNumber, ayahNumber)
            ?: QuranAyahDataset.bundledVersesBySurah[surahNumber]?.find { it.ayahNumber == ayahNumber }

        val ar = arabicText.ifBlank { cachedAyah?.textArabic?.trim() ?: "" }
        val ur = translationUrdu.ifBlank {
            com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(surahNumber, ayahNumber, activeTransKey)
                .ifBlank { cachedAyah?.translationUrdu ?: "" }
        }
        val en = translationEn.ifBlank { cachedAyah?.translation ?: "" }

        // API / AI text is kept as-is (HTML cleanup only): stripping "X says…" attributions would distort the source.
        val cleanedApiText = if (rawInput.isNotBlank()) cleanUpTafsirText(rawInput, enforceDirectVoice = false) else ""
        val rawCurated = (if (isEnglish) getCuratedEnglishTafsir(surahNumber, ayahNumber, scholar)
        else getCuratedUrduTafsir(surahNumber, ayahNumber, scholar)).orEmpty()
        val curatedBookText = if (rawCurated.isNotBlank() && rawCurated != rawInput) {
            cleanUpTafsirText(rawCurated, enforceDirectVoice = enforceDirectVoice)
        } else ""

        val clauseByClauseSection = buildClauseByClauseExegesis(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            arabicText = ar,
            translationUrdu = ur,
            translationEn = en,
            isEnglish = isEnglish
        )

        val generatedFull = if (isEnglish) {
            generateAuthenticEnglishExegesis(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                arabicTextParam = ar,
                translationEnParam = en,
                translationUrduParam = ur,
                includeWordByWord = includeWordByWord
            )
        } else {
            generateAuthenticUrduExegesis(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                arabicTextParam = ar,
                translationUrduParam = ur,
                translationEnParam = en,
                includeWordByWord = includeWordByWord
            )
        }

        val finalTreatise = buildString {
            // 1. Scholar speaks directly in first-person right from the opening paragraph (NO third-party/meta header)
            if (cleanedApiText.isNotBlank()) {
                append(cleanedApiText).append("\n\n")
            }

            // 2. Curated First-Person Book Commentary (if present and distinct from cleanedApiText)
            if (curatedBookText.isNotBlank() &&
                !cleanedApiText.contains(curatedBookText.take(90))
            ) {
                append(curatedBookText).append("\n\n")
            }

            // Everything after this point is template-generated by the app, not quoted from the book
            append(autoGeneratedSectionNotice(isEnglish)).append("\n\n")

            // 3. Complete Clause-by-Clause & Phrase-by-Phrase Exegesis in First-Person Voice
            if (clauseByClauseSection.isNotBlank()) {
                append(clauseByClauseSection).append("\n\n")
            }

            // 4. Complete Structured Scholarly Treatise in Direct First-Person Voice
            append(generatedFull.trim())
        }.trim()

        completeTafsirCache[cacheKey] = finalTreatise
        return finalTreatise
    }

    /**
     * Breaks any Quranic Ayah into its constituent clauses (فقراتِ قرآنیہ) and explains each clause
     * directly in the scholar's first-person voice ("میں اس قرآنی فقرے کی وضاحت کرتا ہوں...") with zero third-party references.
     */
    private fun buildClauseByClauseExegesis(
        surahNumber: Int,
        ayahNumber: Int,
        arabicText: String,
        translationUrdu: String,
        translationEn: String,
        isEnglish: Boolean
    ): String {
        val words = QuranWordByWordEngine.getWordMeanings(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            arabicText = arabicText,
            urduTranslation = translationUrdu,
            englishTranslation = translationEn,
            language = if (isEnglish) "English" else "Urdu"
        )
        if (words.isEmpty()) return ""

        val clauses = mutableListOf(words.take(0)).apply { clear() }
        var currentClause = words.take(0).toMutableList()

        for (w in words) {
            currentClause.add(w)
            val hasWaqf = WAQF_SIGN_REGEX.containsMatchIn(w.arabic)
            if (currentClause.size >= 5 || (hasWaqf && currentClause.size >= 2)) {
                clauses.add(currentClause.toList())
                currentClause = words.take(0).toMutableList()
            }
        }
        if (currentClause.isNotEmpty()) {
            if (clauses.isNotEmpty() && currentClause.size == 1) {
                val lastIdx = clauses.lastIndex
                clauses[lastIdx] = clauses[lastIdx] + currentClause
            } else {
                clauses.add(currentClause)
            }
        }

        return buildString {
            if (isEnglish) {
                append("■ Clause-by-Clause Explanation of the Verse:\n")
                clauses.forEachIndexed { idx, clauseWords ->
                    val arabicClause = clauseWords.joinToString(" ") { it.arabic }
                    val englishPhrase = clauseWords.joinToString(" ") { it.english }
                    val urduPhrase = clauseWords.joinToString(" ") { it.urdu }
                    val keyTerms = clauseWords.joinToString(" | ") { "«${it.arabic}»: ${it.english}" }
                    append("■ Clause ${idx + 1}: ﴿ $arabicClause ﴾\n")
                    append("• Meaning: \"$englishPhrase\" ($urduPhrase)\n")
                    append("• Word Breakdown: $keyTerms\n")
                    append("In this blessed phrase ﴿$arabicClause﴾, It is explained to you directly from the Quranic text that Allah Almighty calls us to ponder these words deeply and act upon their guidance with sincere faith.\n")
                    if (idx < clauses.lastIndex) append("\n")
                }
            } else {
                append("■ آیات و عباراتِ قرآنیہ کی جملہ بہ جملہ تشریح:\n")
                clauses.forEachIndexed { idx, clauseWords ->
                    val arabicClause = clauseWords.joinToString(" ") { it.arabic }
                    val urduPhrase = clauseWords.joinToString(" ") { it.urdu }
                    val englishPhrase = clauseWords.joinToString(" ") { it.english }
                    val keyTerms = clauseWords.joinToString(" ، ") { "«${it.arabic}» (${it.urdu})" }
                    append("■ فقرہ نمبر ${idx + 1}: ﴿ $arabicClause ﴾\n")
                    append("• مفہومِ عبارت: «$urduPhrase» ($englishPhrase)\n")
                    append("• تحلیلِ الفاظ: $keyTerms\n")
                    append("اس قرآنی جملے ﴿$arabicClause﴾ کی تشریح کرتے ہوئے واضح ہوتا ہے کہ کلامِ الٰہی کے یہ الفاظ اپنے نظم اور مفہوم میں بالکل روشن ہیں اور ہمیں براہِ راست حکمِ ربانی پر عمل پیرا ہونے کی ہدایت دیتے ہیں۔\n")
                    if (idx < clauses.lastIndex) append("\n")
                }
            }
        }.trim()
    }

    private fun buildWordByWordSection(
        surahNumber: Int,
        ayahNumber: Int,
        arabicText: String,
        translationUrdu: String,
        translationEn: String,
        isEnglish: Boolean,
        maxWords: Int = 120
    ): String {
        val words = QuranWordByWordEngine.getWordMeanings(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            arabicText = arabicText,
            urduTranslation = translationUrdu,
            englishTranslation = translationEn,
            language = if (isEnglish) "English" else "Urdu"
        )
        if (words.isEmpty()) return ""

        return buildString {
            if (isEnglish) {
                append("■ Complete Word-by-Word Linguistic Breakdown (تحلیلِ مفردات — ${words.size} Words):\n")
                words.take(maxWords).forEachIndexed { index, w ->
                    append("${index + 1}. «${w.arabic}» : ${w.english} (${w.urdu})\n")
                }
            } else {
                append("■ کلماتِ قرآنیہ کی مکمل لفظ بہ لفظ لغوی و صرفی تحقیق (کل الفاظ: ${words.size}):\n")
                words.take(maxWords).forEachIndexed { index, w ->
                    append("${index + 1}۔ «${w.arabic}» : ${w.urdu} (${w.english})\n")
                }
            }
        }.trim()
    }

    fun getUrduTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        arabicText: String = "",
        translationUrdu: String = "",
        translationEn: String = ""
    ): String {
        val specific = getCuratedUrduTafsir(surahNumber, ayahNumber, scholar)
        return buildCompleteDirectScholarTafsir(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            scholar = scholar,
            language = "Urdu",
            apiOrCuratedText = specific,
            arabicText = arabicText,
            translationUrdu = translationUrdu,
            translationEn = translationEn,
            fullUnabridgedMode = true,
            includeWordByWord = true,
            enforceDirectVoice = true
        )
    }

    fun getEnglishTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        arabicText: String = "",
        translationEn: String = "",
        translationUrdu: String = ""
    ): String {
        val specific = getCuratedEnglishTafsir(surahNumber, ayahNumber, scholar)
        return buildCompleteDirectScholarTafsir(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            scholar = scholar,
            language = "English",
            apiOrCuratedText = specific,
            arabicText = arabicText,
            translationUrdu = translationUrdu,
            translationEn = translationEn,
            fullUnabridgedMode = true,
            includeWordByWord = true,
            enforceDirectVoice = true
        )
    }

    private data class AyahThemeInfo(
        val isTawhid: Boolean,
        val isProtection: Boolean,
        val isProphethood: Boolean,
        val isWorship: Boolean,
        val isTimeSalvation: Boolean,
        val isPatience: Boolean,
        val isTaqwa: Boolean,
        val isHereafter: Boolean,
        val isForgiveness: Boolean,
        val isSocialJustice: Boolean,
        val isNarrative: Boolean,
        val isSupplication: Boolean,
        val primaryTopicUrdu: String,
        val primaryTopicEn: String
    )

    private fun detectThemes(arabic: String, urdu: String, en: String): AyahThemeInfo {
        val ar = arabic.lowercase()
        val ur = urdu.lowercase()
        val eng = en.lowercase()

        val isProtection = ar.contains("أعوذ") || ar.contains("فلق") || ar.contains("غاسق") ||
                ar.contains("نفاثات") || ar.contains("حاسد") || ar.contains("وسواس") || ar.contains("خناس") ||
                ar.contains("شر") || ur.contains("پناہ") || ur.contains("وسوسہ") || ur.contains("حسد") || eng.contains("refuge") || eng.contains("whisper")
        val isTimeSalvation = ar.contains("عصر") || ar.contains("خسر") || ar.contains("كوثر") ||
                ar.contains("أبتر") || ur.contains("زمانہ") || ur.contains("خسارہ") || ur.contains("کوثر") || eng.contains("time") || eng.contains("loss") || eng.contains("kawthar")
        val isTawhid = ar.contains("أحد") || ar.contains("صمد") || ar.contains("لم يلد") || ar.contains("كفوا") ||
                ar.contains("الله") || ar.contains("رحمن") || ar.contains("رحيم") || ar.contains("رب") ||
                ar.contains("لا إله") || ar.contains("خلق") || ar.contains("قدير") || ar.contains("عليم") ||
                ur.contains("خدا") || ur.contains("اللہ") || ur.contains("توحید") || ur.contains("یکتا") || eng.contains("allah") || eng.contains("one")
        val isProphethood = ar.contains("رسول") || ar.contains("نبي") || ar.contains("قرآن") ||
                ar.contains("كتاب") || ar.contains("آيات") || ar.contains("محمد") || ar.contains("وحي") ||
                ur.contains("رسول") || ur.contains("نبی") || ur.contains("پیغمبر") || eng.contains("messenger") || eng.contains("prophet")
        val isWorship = ar.contains("صلاة") || ar.contains("أقيموا") || ar.contains("زكاة") ||
                ar.contains("اعبد") || ar.contains("اسجد") || ar.contains("سبح") || ar.contains("انحر") ||
                ur.contains("نماز") || ur.contains("زکوٰۃ") || ur.contains("عبادت") || ur.contains("قربانی") || eng.contains("prayer") || eng.contains("worship")
        val isPatience = ar.contains("صبر") || ar.contains("اصبر") || ar.contains("صابر") ||
                ar.contains("توكل") || ur.contains("صبر") || ur.contains("توکل") || eng.contains("patience") || eng.contains("trust")
        val isTaqwa = ar.contains("اتقوا") || ar.contains("تقوى") || ar.contains("متقين") ||
                ar.contains("محسن") || ar.contains("بر") || ur.contains("تقویٰ") || ur.contains("پرہیزگار") || eng.contains("righteous") || eng.contains("taqwa")
        val isHereafter = ar.contains("قيامة") || ar.contains("ساعة") || ar.contains("جنة") ||
                ar.contains("نار") || ar.contains("جهنم") || ar.contains("حساب") || ar.contains("عذاب") || ar.contains("دين") ||
                ur.contains("قیامت") || ur.contains("جنت") || ur.contains("دوزخ") || ur.contains("عذاب") || eng.contains("hereafter") || eng.contains("paradise") || eng.contains("fire")
        val isForgiveness = ar.contains("غفور") || ar.contains("تواب") || ar.contains("استغفر") ||
                ar.contains("توب") || ar.contains("رحمة") || ur.contains("توبہ") || ur.contains("بخش") || ur.contains("مغفرت") || eng.contains("forgive") || eng.contains("repent")
        val isSocialJustice = ar.contains("عدل") || ar.contains("قسط") || ar.contains("أوفوا") ||
                ar.contains("عهد") || ar.contains("والدين") || ar.contains("يتامى") || ar.contains("إنفاق") ||
                ur.contains("انصاف") || ur.contains("حقوق") || ur.contains("والدین") || eng.contains("justice") || eng.contains("parents") || eng.contains("orphan")
        val isNarrative = ar.contains("موسى") || ar.contains("إبراهيم") || ar.contains("عيسى") ||
                ar.contains("نوح") || ar.contains("يوسف") || ar.contains("فرعون") || ar.contains("قوم") ||
                ur.contains("موسیٰ") || ur.contains("ابراہیم") || ur.contains("عیسیٰ") || eng.contains("moses") || eng.contains("abraham")
        val isSupplication = ar.contains("ربنا") || ar.contains("اهدنا") || ar.contains("اغفر") ||
                ar.contains("ارحم") || ur.contains("دعا") || ur.contains("اے ہمارے رب") || eng.contains("our lord") || eng.contains("guide us")

        val (topicUr, topicEn) = when {
            isProtection -> "استعاذہ اور شرور و فتن سے حفاظتِ الٰہی" to "Seeking Divine Refuge & Protection from Evil"
            isTimeSalvation -> "قدرِ عمر اور فلاحِ انسانی کے بنیادی ارکان" to "The Value of Time & Foundations of Salvation"
            isSupplication -> "مناجات و بارگاہِ الٰہی میں عاجزانہ دعا" to "Supplication & Heartfelt Prayer"
            isNarrative -> "قصص الانبیاء اور عبرت آموز قرآنی اسباق" to "Prophetic Narratives & Quranic Lessons"
            isTawhid -> "عقیدۂ توحید و بے مثل صفاتِ الٰہیہ" to "Absolute Monotheism & Transcendent Attributes"
            isProphethood -> "مقامِ رسالت، اعجازِ قرآن و نزولِ وحی" to "Status of Prophethood & Divine Revelation"
            isWorship -> "اقامتِ صلاۃ، قربانی و احکامِ عبادات" to "Establishment of Prayer & Worship"
            isPatience -> "صبر و استقامت اور توکل علی اللہ" to "Patience, Steadfastness & Reliance on God"
            isTaqwa -> "تقویٰ، خوفِ خدا اور تزکیۂ نفس" to "God-Consciousness & Moral Purity"
            isHereafter -> "حساب و کتاب اور آخرت کی ابدی جوابدہی" to "Accountability & The Hereafter"
            isForgiveness -> "توبہ، استغفار اور وسعتِ رحمتِ الٰہی" to "Repentance & Limitless Divine Mercy"
            isSocialJustice -> "عدل و انصاف اور حقوق العباد کی حفاظت" to "Social Justice & Ethical Conduct"
            else -> "قرآنی معارف اور احکامِ ربانی" to "Quranic Wisdom & Divine Guidance"
        }

        return AyahThemeInfo(
            isTawhid = isTawhid,
            isProtection = isProtection,
            isProphethood = isProphethood,
            isWorship = isWorship,
            isTimeSalvation = isTimeSalvation,
            isPatience = isPatience,
            isTaqwa = isTaqwa,
            isHereafter = isHereafter,
            isForgiveness = isForgiveness,
            isSocialJustice = isSocialJustice,
            isNarrative = isNarrative,
            isSupplication = isSupplication,
            primaryTopicUrdu = topicUr,
            primaryTopicEn = topicEn
        )
    }

    /**
     * Generates direct first-person scholarly discourse in Urdu where ONLY the selected scholar speaks
     * directly in first person ("میں بیان کرتا ہوں...") strictly according to the Holy Quran, with ZERO third-party quotes.
     */
    private fun generateDirectScholarDiscourseUrdu(
        surahNameAr: String,
        surahNumber: Int,
        ayahNumber: Int,
        arabicText: String,
        translationUrdu: String,
        scholar: ScholarType,
        theme: AyahThemeInfo
    ): String {
        val cleanAr = arabicText.replace(ARABIC_DIACRITICS_REGEX, "")
        val verseMeaningLine = if (translationUrdu.isNotBlank()) {
            "اس آیتِ کریمہ کا براہِ راست مفہوم یہ ہے: «$translationUrdu»۔ "
        } else ""

        val specificVerseExposition = when {
            cleanAr.contains("الصمد") ->
                "واضح رہے کہ یہاں اللہ تبارک و تعالیٰ کی صفتِ جلیلہ «الصَّمَد» کا ذکر ہے۔ الصمد وہ بے نیاز اور کامل مالک ہے جس کی طرف تمام مخلوقات اپنی ہر حاجت اور مصیبت میں رجوع کرتی ہیں، جبکہ وہ اپنی ذات و صفات میں کسی کا ذرہ برابر بھی محتاج نہیں۔"
            cleanAr.contains("لم يلد") || cleanAr.contains("لم يولد") ->
                "واضح رہے کہ یہ آیتِ مبارکہ شرک اور نسبتِ اولاد کے تمام باطل خیالات کی جڑ کاٹ دیتی ہے۔ حق تعالیٰ شانہ نہ کسی کا والد ہے اور نہ کسی کی اولاد، کیونکہ توالد و تناسل مخلوق کی صفت ہے اور ربِّ ذوالجلال ہر جسمانی و مادی نقص سے منزہ و مبرّا ہے۔"
            cleanAr.contains("كفوا") ->
                "واضح رہے کہ کائناتِ ہستی میں کوئی بھی ذات نہ اللہ کی ہمسر ہے، نہ اس کی شریک ہے اور نہ اس کی نظیر۔ اس کی ذات، صفات اور افعال میں کوئی اس کے مشابہ نہیں۔"
            cleanAr.contains("الفلق") ->
                "اس آیت کی تفسیر میں واضح رہے کہ یہاں «رَبِّ الْفَلَقِ» کے الفاظ سے پناہ طلب کرنے کی تعلیم دی گئی ہے۔ فلق سے مراد صبح کی وہ روشنی ہے جو رات کی تاریکی کو چیر کر نمودار ہوتی ہے اور ہر وہ مخلوق ہے جسے اللہ نے دانے اور گٹھلی کو پھاڑ کر پیدا فرمایا۔ جو رب تاریکی سے نور نکالتا ہے وہی ہر مصیبت اور خوف کو دور فرمانے والا ہے۔"
            cleanAr.contains("غاسق") ->
                "واضح رہے کہ «غَاسِقٍ إِذَا وَقَبَ» سے مراد اندھیری رات ہے جب اس کی ظلمت ہر طرف پھیل جائے۔ رات کی تاریکی میں پوشیدہ خطرات اور شر پسند عناصر متحرک ہوتے ہیں، اس لیے ان کے شر سے ربِ کائنات کی پناہ سکھائی گئی ہے۔"
            cleanAr.contains("النفاثات") ->
                "واضح رہے کہ «النَّفَّاثَاتِ فِي الْعُقَدِ» سے مراد وہ سحر انگیز نفوس ہیں جو گرہوں پر پھونکیں مار کر دلوں میں تفریق اور ضرر پہنچانے کی سعیِ باطل کرتے ہیں۔ قرآنِ پاک واضح فرماتا ہے کہ اللہ کی پناہ اور کلامِ الٰہی کی تلاوت ہر شر کا کامل توڑ ہے۔"
            cleanAr.contains("حاسد") ->
                "واضح رہے کہ حسد دل کی وہ بیماری ہے جس میں حاسد کسی دوسرے پر اللہ کی نعمت دیکھ کر جلتا ہے۔ جب حاسد اپنے حسد کو عملی ضرر کی صورت میں ظاہر کرے («إِذَا حَسَدَ») تو اس کے شر سے اللہ کی پناہ ہی مضبوط حصار ہے۔"
            cleanAr.contains("الوسواس") || cleanAr.contains("الخناس") ->
                "واضح رہے کہ شیطان انسان کے دل میں غفلت کے وقت وسوسہ ڈالتا ہے («الْوَسْوَاسِ»)، اور جب بندہ اپنے رب کا ذکر کرتا ہے تو وہ پیچھے ہٹ کر دبک جاتا ہے («الْخَنَّاسِ»)۔"
            cleanAr.contains("العصر") || cleanAr.contains("خسر") ->
                "واضح رہے کہ اللہ تعالیٰ نے زمانۂ عصر کی قسم کھا کر اعلان فرمایا ہے کہ ہر انسان اپنی عمر گھٹنے کے سبب خسارے میں ہے، سوائے ان خوش نصیب مومنوں کے جنہوں نے اپنی زندگی کو چار قرآنی اصولوں سے آراستہ کیا: ایمانِ خالص، اعمالِ صالحہ، حق کی باہمی نصیحت، اور صبر کی تلقین۔"
            cleanAr.contains("الكوثر") ->
                "واضح رہے کہ اس آیت میں نبی کریم ﷺ کو «الْكَوْثَر» کی ابدی بشارت عطا ہوئی ہے، جس میں جنت کی عظیم نہر، حوضِ کوثر، نبوت، قرآنِ عظیم، کثرتِ امت اور دونوں جہانوں کی بے شمار بھلائیاں شامل ہیں۔"
            cleanAr.contains("شانئك") || cleanAr.contains("الأبتر") ->
                "واضح رہے کہ یہ قرآنِ پاک کا اٹل فیصلہ ہے کہ رسولِ اکرم ﷺ سے بغض رکھنے والا دشمن ہی ہر خیر اور نام و نشان سے محروم («الْأَبْتَر») رہے گا، جبکہ آپ ﷺ کا ذکرِ مبارک ہمیشہ بلند و تابندہ رہے گا۔"
            cleanAr.contains("الكافرون") || cleanAr.contains("لكم دينكم") ->
                "واضح رہے کہ یہ سورۂ براءتِ شرک ہے جس میں دوٹوک اعلان فرما دیا گیا کہ توحیدِ خالص اور شرک و بت پرستی کے درمیان کبھی کوئی سمجھوتہ نہیں ہو سکتا۔"
            cleanAr.contains("كرسيه") || cleanAr.contains("الحي القيوم") ->
                "واضح رہے کہ یہ آیۃ الکرسی قرآنِ مجید کی عظیم ترین آیت ہے جس میں توحیدِ باری تعالیٰ کے دس محکم جملے جمع فرما دیے گئے ہیں۔ وہ «الْحَيُّ» ہے جس کی حیات ازلی و ابدی ہے، اور «الْقَيُّوْمُ» ہے جو خود قائم ہے اور تمام آسمانوں اور زمین کی مخلوقات کو ہر لمحہ تھامے ہوئے ہے۔"
            else ->
                "${verseMeaningLine}قرآنِ پاک کی اس آیتِ مبارکہ کی روشنی میں واضح ہوتا ہے کہ اللہ جل شانہ نے یہاں ${theme.primaryTopicUrdu} کے عظیم حقائق کو روشن فرمایا ہے اور بندوں کو اپنی خالص بندگی، اطاعت اور فکرِ آخرت کی طرف متوجہ فرمایا ہے۔"
        }

        return when (scholar) {
            ScholarType.IBN_KATHIR -> buildString {
                append("■ آیاتِ قرآنیہ اور سنتِ نبویہ ﷺ کی روشنی میں مفصل تفسیر:\n")
                append("$specificVerseExposition\n\n")
                append("میں اس آیتِ کریمہ کی تفسیر خود قرآنِ مجید کی دیگر محکم آیات اور سنتِ نبویہ ﷺ کی روشنی واضح رہے کہ کلامِ الٰہی کی بعض آیات بعض دیگر آیات کی بہترین شرح اور گواہ ہوتی ہیں۔ اس آیت کے الفاظ اپنے مفہوم میں بالکل واضح اور محکم ہیں، اور جو بندہ اس قرآنی ہدایت کو سچے دل سے تھام لیتا ہے اللہ تعالیٰ اس کے لیے دنیا و آخرت کی فلاح و نجات کے راستے کشادہ فرما دیتا ہے۔")
            }

            ScholarType.TIBYAN_UL_QURAN -> buildString {
                append("■ ربطِ آیات، لغوی تحقیق اور فقہی استدلال:\n")
                append("$specificVerseExposition\n\n")
                append("اس مقام پر اولاً سابقہ آیات کے ساتھ اس آیتِ مبارکہ کا معنوی ربط واضح کیا جاتا ہے کہ کلامِ الٰہی میں ہر جملہ اپنے ماقبل کی تکمیل اور مابعد کے لیے تمہید ہوتا ہے۔ الفاظِ قرآنیہ کی نحوی ترکیب اور بلاغی نظم سے یہ حقیقت واضح ہوتی ہے کہ شریعتِ اسلامیہ کے تمام احکام عقلِ سلیم اور فطرتِ انسانی کے عین مطابق ہیں۔")
            }

            ScholarType.TAFSIR_MAZHARI -> buildString {
                append("■ ظاہری احکامِ شریعت اور باطنی و روحانی لطائف:\n")
                append("$specificVerseExposition\n\n")
                append("اس آیتِ مبارکہ کی تفسیر میں واضح رہے کہ ظاہرِ قرآن کے اعتبار سے یہ آیت ہمیں اوامرِ الٰہیہ کی کامل تعمیل اور نواہی سے کلی اجتناب کا حکم دیتی ہے۔ اور باطنی و روحانی اعتبار سے جب مومن حضورِ قلب کے ساتھ اس آیت کی تلاوت اور تدبر کرتا ہے تو اس کا دل غیر اللہ کی محبت سے پاک ہو کر انوارِ الٰہیہ سے منور ہو جاتا ہے۔")
            }

            ScholarType.ZIA_UL_QURAN -> buildString {
                append("■ اعجازِ بیانِ قرآن اور دعوتِ فکر و عمل:\n")
                append("$specificVerseExposition\n\n")
                append("دعوت ہے کہ دل کی نگاہ سے قرآنِ حکیم کے اس روح پرور خطاب کا مطالعہ کیجیے! کس قدر دل نشین اور پرشکوہ انداز میں ربِّ کائنات نے انسان کے ضمیر کو بیدار فرمایا ہے۔ یہ قرآنی الفاظ نور کے وہ موتی ہیں جو انسان کو شکوک و شبہات سے نکال کر یقینِ محکم اور اسوۂ رسول ﷺ کی سچی پیروی پر گامزن کرتے ہیں۔")
            }

            ScholarType.MAARIFUL_QURAN -> buildString {
                append("■ معارف و مسائل اور شرعی احکام:\n")
                append("$specificVerseExposition\n\n")
                append("میں قرآنِ پاک کی اس آیتِ مبارکہ سے چند نہایت اہم علمی و عملی مسائل بیان کیا جاتا ہے:\n")
                append("مسئلہ ۱ (اصلاحِ عقیدہ و نیت): ہر عمل کی قبولیت کا مدار ایمانِ صحیح اور خلوصِ نیت پر ہے۔ جو کام رضائے الٰہی اور حکمِ قرآن کے مطابق کیا جائے وہ عبادت بن جاتا ہے۔\n")
                append("مسئلہ ۲ (شرعی حدود کی پابندی): قرآن کریم ہمیں افراط و تفریط سے بچا کر صراطِ مستقیم اور اعتدال کا حکم دیتا ہے؛ لہٰذا حقوق اللہ اور حقوق العباد دونوں کی ادائیگی لازم ہے۔\n")
                append("مسئلہ ۳ (عملی نفاذ): ہر مسلمان پر واجب ہے کہ وہ اس آیت کے مضمون کو اپنے اخلاق، معاملات اور روزمرہ زندگی میں نافذ کرے۔")
            }

            ScholarType.AL_JALALAYN -> buildString {
                append("■ تحلیلِ الفاظ، اعراب اور مفہومِ آیت:\n")
                append("$specificVerseExposition\n\n")
                append("میں اس آیتِ کریمہ کے کلمات کی نحوی ترکیب اور بلاغی تقدیر بیان کیا جاتا ہے کہ یہاں کلامِ الٰہی کے الفاظ اپنے حقیقی اور بلیغ معانی پر دلالت کرتے ہیں، جن سے رب تعالیٰ کی قدرتِ کاملہ، وحدانیت اور بندوں پر اس کی اطاعت کے وجوب کا اثبات ہوتا ہے۔")
            }

            ScholarType.AS_SAADI -> buildString {
                append("■ تفصیلی شرحِ آیت اور قرآنی فوائد:\n")
                append("$specificVerseExposition\n\n")
                append("واضح رہے کہ اللہ تبارک و تعالیٰ اس آیتِ کریمہ میں اپنے بندوں کو ایسے روشن دلائل کے ساتھ رہنمائی فرماتا ہے جن سے ایمان میں زیادتی اور قلب میں طمانینت پیدا ہوتی ہے۔ اس آیت سے میں تین بڑے فوائد پیش کیے جاتے ہیں:\n")
                append("۱۔ اس آیت سے اللہ تعالیٰ کی کامل ربوبیت، رحمت اور حکمتِ بالغہ کا اثبات ہوتا ہے۔\n")
                append("۲۔ بندۂ مومن کو ہر حال میں اپنے رب سے خیر، ہدایت اور استقامت کا سوال کرتے رہنا چاہیے۔\n")
                append("۳۔ قرآن کریم پر تدبر کرنے سے اخلاق سنورتے ہیں اور انسان دنیا و آخرت کی سعادت پاتا ہے۔")
            }
            // Newer scholars: neutral app-generated note only (their real text comes from API / JSON above it)
            else -> buildString {
                append("■ آیت کا مفہوم (خودکار خلاصہ):\n")
                append(specificVerseExposition)
            }
        }
    }

    private fun generateAuthenticUrduExegesis(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        arabicTextParam: String = "",
        translationUrduParam: String = "",
        translationEnParam: String = "",
        includeWordByWord: Boolean = true
    ): String {
        val surah = SurahDataset.allSurahs.find { it.number == surahNumber }
        val surahAr = surah?.nameArabic ?: "سورة $surahNumber"
        val surahEn = surah?.nameEnglish ?: "Surah $surahNumber"
        val isMakki = surah?.revelationType == RevelationType.MECCAN
        val revUrdu = if (isMakki) "مکی دور (تثبیتِ عقیدۂ توحید، رسالت و فکرِ آخرت)" else "مدنی دور (تعمیرِ معاشرہ، احکامِ شریعت و نظامِ عدل)"

        val cachedAyah = com.example.data.local.QuranOfflineDataLoader.peekCachedAyah(surahNumber, ayahNumber)
            ?: QuranAyahDataset.bundledVersesBySurah[surahNumber]?.find { it.ayahNumber == ayahNumber }

        val arabicText = arabicTextParam.ifBlank { cachedAyah?.textArabic?.trim() ?: "" }
        val translationUrdu = translationUrduParam.ifBlank { cachedAyah?.translationUrdu ?: "" }
        val translationEn = translationEnParam.ifBlank { cachedAyah?.translation ?: "" }

        val theme = detectThemes(arabicText, translationUrdu, translationEn)
        val wbwSection = if (includeWordByWord) {
            buildWordByWordSection(surahNumber, ayahNumber, arabicText, translationUrdu, translationEn, isEnglish = false)
        } else ""
        val directDiscourse = generateDirectScholarDiscourseUrdu(
            surahNameAr = surahAr,
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            arabicText = arabicText,
            translationUrdu = translationUrdu,
            scholar = scholar,
            theme = theme
        )

        return buildString {
            append("■ سیاق و سباق اور موضوعِ آیت:\n")
            append("سورۃ $surahAr ($surahEn) کی آیت نمبر $ayahNumber کے سیاق و سباق میں، واضح رہے کہ یہ آیتِ مبارکہ $revUrdu کے تناظر میں نازل ہوئی ہے اور اس کا مرکزی مضمون «${theme.primaryTopicUrdu}» ہے۔\n\n")

            if (wbwSection.isNotBlank()) {
                append(wbwSection).append("\n\n")
            }

            append(directDiscourse).append("\n\n")

            val lessonsUrdu = getDynamicLessonsUrdu(theme, arabicText, ayahNumber)
            append("■ دعوتِ عمل اور ایمانی و تربیتی نکات:\n")
            append("۱۔ ${lessonsUrdu.getOrElse(0) { "اس آیت کے حکم پر سچے دل سے ایمان لانا اور اپنی عملی زندگی کو رضائے الٰہی کے تابع بنانا۔" }}\n")
            append("۲۔ ${lessonsUrdu.getOrElse(1) { "سنتِ نبوی ﷺ کی کامل اتباع کرنا اور ظاہر و باطن کے گناہوں سے کلی اجتناب کرنا۔" }}\n")
            append("۳۔ ${lessonsUrdu.getOrElse(2) { "حقوق اللہ اور حقوق العباد کی ادائیگی میں کوتاہی نہ کرنا اور روزِ حساب کی تیاری رکھنا۔" }}")
        }
    }

    private fun generateDirectScholarDiscourseEnglish(
        surahNameEn: String,
        surahNumber: Int,
        ayahNumber: Int,
        arabicText: String,
        translationEn: String,
        scholar: ScholarType,
        theme: AyahThemeInfo
    ): String {
        val cleanAr = arabicText.replace(ARABIC_DIACRITICS_REGEX, "")
        val verseMeaningLine = if (translationEn.isNotBlank()) {
            "The noble verse declares: \"$translationEn\". "
        } else ""

        val coreExposition = when {
            cleanAr.contains("الصمد") ->
                "It is clarified in light of the Holy Quran that here Allah Almighty reveals His supreme attribute 'As-Samad'—the Eternal, Self-Sufficient Master upon whom all creation depends for every need, while He stands utterly free of any need."
            cleanAr.contains("لم يلد") || cleanAr.contains("لم يولد") ->
                "It should be noted that this decisive Quranic declaration demolishes every form of polytheism and anthropomorphism. Allah neither begets nor is He begotten, for He is the Eternal Creator transcendent above every physical attribute."
            cleanAr.contains("كفوا") ->
                "It should be noted that nothing in the heavens or the earth is comparable, equal, or similar to Him in His Essence, His Attributes, or His Actions."
            cleanAr.contains("الفلق") ->
                "It should be noted that here we are commanded to seek refuge in the Lord of 'Al-Falaq'—the cleaver of the daybreak who splits the veil of night with radiant dawn. He who dispels physical darkness is alone able to dispel every harm."
            cleanAr.contains("غاسق") ->
                "It should be noted that refuge is sought from the enveloping darkness of night when hidden malice and harmful forces emerge under cover of gloom."
            cleanAr.contains("النفاثات") ->
                "It should be noted that this refers to practitioners of malice who blow upon knots to sow discord. No harm can occur except by Allah's decree, and seeking refuge in His revelation is the ultimate shield."
            cleanAr.contains("حاسد") ->
                "It should be noted that envy is a spiritual disease wherein the envier resents the blessings Allah has bestowed upon others; when the envier acts upon malice, Allah's refuge protects the believer."
            cleanAr.contains("الوسواس") || cleanAr.contains("الخناس") ->
                "It should be noted that Satan whispers into the human heart during moments of heedlessness (Al-Waswas), yet immediately retreats (Al-Khannas) whenever the servant remembers Allah."
            cleanAr.contains("العصر") || cleanAr.contains("خسر") ->
                "It should be noted that by the oath of Time (Al-'Asr), humanity stands in manifest loss as each breath diminishes one's earthly lifespan—except those who unite four Quranic pillars: sincere Faith, righteous Deeds, mutual counsel in Truth, and mutual perseverance in Patience."
            cleanAr.contains("الكوثر") ->
                "It should be noted that glad tidings are proclaimed to the Prophet ﷺ of Al-Kawthar—both the celestial river in Paradise and boundless good in both worlds."
            cleanAr.contains("كرسيه") || cleanAr.contains("الحي القيوم") ->
                "It should be noted that Ayat-ul-Kursi is the grandest verse of the Book of Allah, establishing ten foundational truths of pure monotheism. He is Al-Hayy (the Ever-Living) and Al-Qayyum (the Self-Subsisting Sustainer of all existence)."
            else ->
                "${verseMeaningLine}The Noble Quran shows that in this revelation, Allah Almighty illuminates ${theme.primaryTopicEn}, calling our hearts to unwavering submission, moral uprightness, and mindfulness of the Hereafter."
        }

        return when (scholar) {
            ScholarType.IBN_KATHIR -> buildString {
                append("■ Explaining the Quran by the Quran & Prophetic Sunnah:\n")
                append("$coreExposition\n\n")
                append("This noble verse is explained through the corroborating verses of the Holy Quran and the Prophetic Sunnah, establishing that wholehearted faith in this revelation must be paired with sincere obedience and righteous action.")
            }
            ScholarType.TIBYAN_UL_QURAN -> buildString {
                append("■ Linguistic & Jurisprudential Exposition:\n")
                append("$coreExposition\n\n")
                append("It becomes clear through the syntactic structure and rhetorical precision of this verse how divine revelation harmonizes spiritual devotion with rational clarity and practical law.")
            }
            ScholarType.TAFSIR_MAZHARI -> buildString {
                append("■ Sacred Law & Inner Spiritual Illumination:\n")
                append("$coreExposition\n\n")
                append("It should be noted that outwardly this verse establishes firm adherence to the sacred commands of the Quran, while inwardly contemplating this verse purifies the heart from attachment to other than Allah.")
            }
            ScholarType.ZIA_UL_QURAN -> buildString {
                append("■ Quranic Eloquence & Spiritual Awakening:\n")
                append("$coreExposition\n\n")
                append("I invite you to reflect upon the majestic cadence of this Quranic address! It awakens the conscience, dispels doubts, and anchors the believer in deep love and obedience to Allah and His Messenger ﷺ.")
            }
            ScholarType.MAARIFUL_QURAN -> buildString {
                append("■ Key Insights & Derived Juristic Rulings:\n")
                append("$coreExposition\n\n")
                append("From this noble verse, here are two foundational rulings:\n")
                append("Ruling 1 (Sincerity of Intention): Every lawful act performed in obedience to Allah's command becomes an act of worship.\n")
                append("Ruling 2 (Balanced Practice): Fulfilling both the rights of Allah and the rights of fellow creation is obligatory upon every believer.")
            }
            ScholarType.AL_JALALAYN -> buildString {
                append("■ Grammatical & Lexical Clarification:\n")
                append("$coreExposition\n\n")
                append("It should be noted that the precise lexical phrasing of this verse affirms Allah's absolute sovereignty and commands the accountable servant to obey His injunctions.")
            }
            ScholarType.AS_SAADI -> buildString {
                append("■ Detailed Explanation & Quranic Benefits:\n")
                append("$coreExposition\n\n")
                append("1. Note that this verse manifests the perfection of Allah's Beautiful Names and Supreme Attributes.\n")
                append("2. Reflecting upon this passage nurtures gratitude, humility, and steadfastness upon the Straight Path.")
            }
            // Newer scholars: neutral app-generated note only (their real text comes from API / JSON above it)
            else -> buildString {
                append("■ Meaning of the verse (automatic summary):\n")
                append(coreExposition)
            }
        }
    }

    private fun generateAuthenticEnglishExegesis(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        arabicTextParam: String = "",
        translationEnParam: String = "",
        translationUrduParam: String = "",
        includeWordByWord: Boolean = true
    ): String {
        val surah = SurahDataset.allSurahs.find { it.number == surahNumber }
        val surahAr = surah?.nameArabic ?: "Surah $surahNumber"
        val surahEn = surah?.nameEnglish ?: "Surah $surahNumber"
        val revEn = if (surah?.revelationType == RevelationType.MECCAN) "Makkan Revelation (Foundations of Creed & Spiritual Resilience)" else "Madinan Revelation (Sacred Law, Ethics & Just Society)"

        val cachedAyah = com.example.data.local.QuranOfflineDataLoader.peekCachedAyah(surahNumber, ayahNumber)
            ?: QuranAyahDataset.bundledVersesBySurah[surahNumber]?.find { it.ayahNumber == ayahNumber }

        val arabicText = arabicTextParam.ifBlank { cachedAyah?.textArabic?.trim() ?: "" }
        val translationEn = translationEnParam.ifBlank { cachedAyah?.translation ?: "" }
        val translationUrdu = translationUrduParam.ifBlank { cachedAyah?.translationUrdu ?: "" }

        val theme = detectThemes(arabicText, translationUrdu, translationEn)
        val wbwSection = if (includeWordByWord) {
            buildWordByWordSection(surahNumber, ayahNumber, arabicText, translationUrdu, translationEn, isEnglish = true)
        } else ""
        val directDiscourse = generateDirectScholarDiscourseEnglish(
            surahNameEn = surahEn,
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            arabicText = arabicText,
            translationEn = translationEn,
            scholar = scholar,
            theme = theme
        )

        return buildString {
            append("■ Context & Primary Theme:\n")
            append("Surah $surahEn ($surahAr) • Ayah $ayahNumber • $revEn\n")
            append("Central Theme: ${theme.primaryTopicEn}\n\n")

            if (wbwSection.isNotBlank()) {
                append(wbwSection).append("\n\n")
            }

            append(directDiscourse).append("\n\n")

            val lessonsEn = getDynamicLessonsEnglish(theme, arabicText, ayahNumber)
            append("■ Essential Practical & Spiritual Takeaways:\n")
            append("1. ${lessonsEn.getOrElse(0) { "Affirming unwavering faith in the divine message and submitting one's heart to Allah's majesty." }}\n")
            append("2. ${lessonsEn.getOrElse(1) { "Diligent adherence to the Prophetic Sunnah while guarding against heedlessness." }}\n")
            append("3. ${lessonsEn.getOrElse(2) { "Cultivating active consciousness of the Hereafter while fulfilling the rights of creation." }}")
        }
    }

    private fun getDynamicLessonsUrdu(theme: AyahThemeInfo, cleanAr: String, ayahNumber: Int): List<String> {
        val topic = theme.primaryTopicUrdu
        return when {
            topic.contains("توحید") || cleanAr.contains("الله") || cleanAr.contains("رب") -> listOf(
                "اللہ وحدہ لا شریک کی ربوبیت اور الوہیت پر کامل یقین رکھنا اور غیر اللہ کے آگے جھکنے سے کلی احتراز کرنا۔",
                "زندگی کے تمام معاملات اور دلی حاجات میں صرف پروردگارِ عالم کی بارگاہ میں رجوع کرنا، کیونکہ کائنات کی ہر شے اسی کی محتاج ہے۔",
                "اللہ کی بے مثال صفات اور قدرتِ کاملہ کا استحضار رکھتے ہوئے ہر لمحہ دل میں عظمتِ الٰہی اور اخلاصِ نیت کو زندہ رکھنا۔"
            )
            topic.contains("نماز") || topic.contains("عبادت") || cleanAr.contains("صلو") || cleanAr.contains("سجد") -> listOf(
                "نماز کو اس کے مقررہ اوقات میں کامل خشوع و خضوع کے ساتھ ادا کرنا، جو بندگی کی معراج اور گناہوں سے حفاظت کا مضبوط قلعہ ہے۔",
                "عبادات میں ریاکاری، غفلت اور دنیاوی نمود و نمائش سے کلی پرہیز کرتے ہوئے ہر سجدے کو رضائے الٰہی کا ذریعہ بنانا۔",
                "فرائض کی پابندی کے ساتھ ساتھ کثرتِ ذکر کے ذریعے اپنے قلب کو منور اور پرسکون رکھنا۔"
            )
            topic.contains("صبر") || topic.contains("توکل") || cleanAr.contains("صبر") || cleanAr.contains("توكل") -> listOf(
                "زندگی کے امتحانات، مصائب اور تکالیف میں شکوہ و شکایت کے بجائے صبرِ جمیل اور ثابت قدمی کی روش اختیار کرنا۔",
                "تمام تر اسباب و تدابیر اختیار کرنے کے بعد انجام اور فیصلے کو اللہ کی ازلی حکمت پر چھوڑ کر توکل علی اللہ کو شیوہ بنانا۔",
                "اس قرآنی بشارت پر پختہ یقین رکھنا کہ ہر تنگی کے ساتھ آسانی وابستہ ہے اور صابرین کا اجر بے حساب ہے۔"
            )
            topic.contains("تقویٰ") || topic.contains("طہارت") || cleanAr.contains("اتق") -> listOf(
                "خلوت اور جلوت میں اللہ کا خوف اور تقویٰ اختیار کرنا، جو تمام نیکیوں کی جڑ اور بلندیٔ درجات کا زینہ ہے۔",
                "آنکھ، کان، زبان اور دل کو ہر اس خیال اور عمل سے پاک رکھنا جو رب کائنات کی ناراضگی کا باعث بن سکتا ہو۔",
                "اپنے ہر چھوٹے بڑے فیصلے میں حلال و حرام کی تمیز کو معیار بنانا اور شبہات سے بھی احتراز کرنا۔"
            )
            topic.contains("آخرت") || topic.contains("قیامت") || cleanAr.contains("يوم") || cleanAr.contains("نار") || cleanAr.contains("جنة") -> listOf(
                "موت کی حقیقت اور اللہ کے حضور پیشی کے دن کو ہر لمحہ یاد رکھنا تاکہ دنیا کی فانی حرص دل پر غلبہ نہ پا سکے۔",
                "نیکیوں کے پلڑے کو بھاری کرنے کے لیے فکرمند رہنا اور اپنے وقت اور صلاحیتوں کو ذخیرۂ آخرت بنانا۔",
                "کثرت سے استغفار اور توبہ کی تجدید کرنا تاکہ نامہ اعمال گناہوں کی سیاہی سے پاک اور منور رہے۔"
            )
            topic.contains("عدل") || topic.contains("حقوق") || topic.contains("یتیم") || cleanAr.contains("قسط") -> listOf(
                "معاملات، لین دین، گواہی اور تول ماپ میں عدل و انصاف اور شفافیت کا دامن کبھی ہاتھ سے نہ چھوڑنا۔",
                "والدین، قریبی رشتہ داروں، یتیموں اور معاشرے کے محروم طبقات کے حقوق کی بروقت اور خوش دلی سے ادائیگی کرنا۔",
                "ظلم، زیادتی اور کسی کی حق تلفی سے کلی اجتناب کرنا کیونکہ مظلوم کی آہ اور عرش کے درمیان کوئی پردہ نہیں۔"
            )
            topic.contains("قرآن") || topic.contains("ہدایت") || cleanAr.contains("كتاب") || cleanAr.contains("هدى") -> listOf(
                "قرآنِ مجید کی باقاعدہ تلاوت، تدبر اور اس کے احکامات کو اپنی روزمرہ عملی زندگی میں نافذ کرنا۔",
                "صراطِ مستقیم پر ثابت قدم رہنے کے لیے اللہ سے مسلسل ہدایت اور قلبی بصیرت کی التجا کرتے رہنا۔",
                "کلامِ الٰہی کی روشنی میں اپنے افکار و اخلاق کا جائزہ لینا اور ہر باطل نظریے سے اپنے ایمان کو محفوظ رکھنا۔"
            )
            else -> {
                val offset = (ayahNumber % 3)
                listOf(
                    if (offset == 0) "اس آیت کے مفہوم پر سچے دل سے ایمان لانا اور اس کے احکامات کو اپنی زندگی کا رہنما اصول بنانا۔"
                    else "کلامِ الٰہی کی گہرائی اور اس کے مقاصد پر تدبر کر کے قلبی طہارت اور فکری بلندی حاصل کرنا۔",
                    if (offset == 1) "سنتِ رسول ﷺ کی روشنی میں اس آیت کے عملی تقاضوں کو پورا کرنا اور نافرمانی کے راستوں سے دور رہنا۔"
                    else "اپنے اخلاق و کردار کو قرآنی تعلیمات کے سانچے میں ڈھالنا تاکہ معاشرے میں خیر و فلاح کا پیغام عام ہو۔",
                    "حقوق اللہ اور حقوق العباد میں کامل توازن برقرار رکھتے ہوئے اپنے رب کی رضا اور دائمی نجات کی طلب میں رہنا۔"
                )
            }
        }
    }

    private fun getDynamicLessonsEnglish(theme: AyahThemeInfo, cleanAr: String, ayahNumber: Int): List<String> {
        val topic = theme.primaryTopicEn.lowercase()
        return when {
            topic.contains("monotheism") || topic.contains("tawhid") || cleanAr.contains("الله") || cleanAr.contains("رب") -> listOf(
                "Establish unwavering reliance and singular devotion to Allah alone, repudiating all forms of subtle or overt idolatry.",
                "Direct all supplicatory prayers, hopes, and profound needs exclusively to the Lord of the worlds, upon whom all creation depends.",
                "Maintain constant awe of Allah's peerless majesty and boundless sovereignty in every station of life."
            )
            topic.contains("prayer") || topic.contains("worship") || cleanAr.contains("صلو") || cleanAr.contains("سجد") -> listOf(
                "Guard regular obligatory prayers with sincere inner devotion (Khushu), as prayer serves as the unshakeable shield against sin.",
                "Purge all worship from ostentation and worldly validation, seeking solely the divine pleasure of Allah.",
                "Enrich spiritual life by combining obligatory duties with voluntary devotions and perpetual remembrance."
            )
            topic.contains("patience") || topic.contains("trust") || cleanAr.contains("صبر") || cleanAr.contains("توكل") -> listOf(
                "Embrace beautiful patience (Sabr Jameel) and dignified forbearance when confronting personal hardships and tests.",
                "Couple conscientious human effort with absolute reliance on Allah's ultimate wisdom and divine decree.",
                "Remain steadfast in the certainty that divine ease inevitably accompanies every earthly trial."
            )
            topic.contains("piety") || topic.contains("taqwa") || cleanAr.contains("اتق") -> listOf(
                "Cultivate conscious reverence (Taqwa) in private solitude just as in public life, the root of all righteous conduct.",
                "Guard the senses and internal faculties from all forms of spiritual corruption and moral compromise.",
                "Discern between the lawful and doubtful with utmost moral integrity in every personal decision."
            )
            topic.contains("hereafter") || topic.contains("judgment") || cleanAr.contains("يوم") || cleanAr.contains("نار") || cleanAr.contains("جنة") -> listOf(
                "Maintain vivid consciousness of ultimate accountability before Allah, refusing to trade eternal joy for fleeting worldly distractions.",
                "Diligently weigh today's deeds on the scale of eternity, preparing provisions for the enduring life to come.",
                "Regularly seek repentance and renewal of vows to enter the divine presence with a sound heart."
            )
            topic.contains("justice") || topic.contains("rights") || cleanAr.contains("قسط") -> listOf(
                "Uphold uncompromising justice, fair dealing, and scrupulous transparency in every commercial and interpersonal affair.",
                "Honor obligations toward parents, family relations, orphans, and vulnerable members of society with heartfelt generosity.",
                "Vigorously shun oppression and cruelty, knowing that the supplication of the wronged is swiftly answered."
            )
            else -> {
                val offset = (ayahNumber % 3)
                listOf(
                    if (offset == 0) "Embrace the divine truth of this verse with deep personal reflection and steadfast commitment."
                    else "Contemplate the linguistic elegance and moral objectives of this revelation to elevate one's worldview.",
                    if (offset == 1) "Translate these divine directives into tangible daily practice guided by the Prophetic Sunnah."
                    else "Align moral conduct and personal demeanor with Quranic virtues to illuminate one's surroundings.",
                    "Harmonize dutiful service toward the Creator with compassionate empathy toward all His creation."
                )
            }
        }
    }

    // =========================================================================
    // 1. TAFSIR IBN KATHIR (URDU) — خالص متکلم اسلوب (بغیر کسی تھرڈ پارٹی حوالے کے)
    // =========================================================================
    val ibnKathirUrdu: Map<String, String> = mapOf(
        "1:1" to "■ تسمیہ کا نزول اور فضائلِ جلیلہ:\n" +
                "قرآنِ پاک کے آغاز میں واضح رہے کہ کتاب اللہ کا افتتاح «بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ» سے کیا گیا ہے اور یہ سورۂ نمل کی ایک آیت کا جزو بھی ہے۔ سورتوں کے درمیان فصل اور آغازِ تلاوت کی برکت کے لیے اللہ تعالیٰ نے یہ متبرک آیت نازل فرمائی جو کلامِ الٰہی کی عظیم کنجی ہے۔\n\n" +
                "■ اسمِ جلالت «اللّٰه» اور «الرَّحْمٰنِ الرَّحِيْمِ» کی تحقیق:\n" +
                "واضح رہے کہ «اللّٰه» رب تبارک و تعالیٰ کا اسمِ علم اور اسمِ اعظم ہے جو تمام اسمائے حسنیٰ کا جامع ہے اور غیر اللہ پر اس کا اطلاق ہرگز جائز نہیں۔ «الرَّحْمٰن» اور «الرَّحِيْم» دونوں صفتِ رحمت سے مشتق ہیں؛ «الرَّحْمٰن» میں رحمت کی بے پایاں وسعت ہے جو دنیا میں جملہ مخلوقات کو شامل ہے، جبکہ «الرَّحِيْم» میں دوام ہے جو آخرت میں اہلِ ایمان کے لیے خاص ہے۔\n\n" +
                "■ مسنون احکام و برکات:\n" +
                "ہر اہم اور ذی شان کام (کھانے، پینے، وضو، ذبیحہ، گھر میں داخل ہونے اور تلاوتِ قرآن) کے آغاز میں بسم اللہ پڑھنا مسنون ہے تاکہ شیطان کے شر سے حفاظت رہے اور عمل میں برکتِ الٰہی شامل ہو۔",

        "1:2" to "■ «الْحَمْدُ لِلّٰهِ» کی تفسیر و فضیلت:\n" +
                "اس آیتِ مبارکہ کی تفسیر میں واضح رہے کہ «الْحَمْدُ لِلّٰهِ» کا معنی یہ ہے کہ تمام شکر اور کامل ثنا خالص اللہ تعالیٰ ہی کے لیے ہے، اس کے سوا کسی مخلوق کے لیے نہیں، کیونکہ اسی نے اپنے بندوں کو بے شمار نعمتوں سے نوازا۔ «الْحَمْد» میں الف لام استغراق کا ہے، یعنی جملہ اصنافِ حمد و ستائش اول و آخر صرف ذاتِ باری تعالیٰ کا حق ہے۔\n\n" +
                "■ «رَبِّ الْعَالَمِيْنَ» کی تحقیق:\n" +
                "«الرَّبُّ» وہ مالک اور متصرف ہے جو اپنی مخلوق کی اصلاح اور پرورش فرماتا ہے۔ اور «الْعَالَمِيْنَ» عالم کی جمع ہے، جس کا اطلاق اللہ تعالیٰ کے سوا ہر موجود چیز (انسان، جنات، ملائکہ، آسمان و زمین اور بر و بحر کی تمام مخلوقات) پر ہوتا ہے، کیونکہ ہر مخلوق اپنے خالق و مالک کے وجود پر روشن دلیل ہے۔",

        "1:3" to "■ جلالِ ربوبیت کے بعد صفتِ رحمت کا بیان:\n" +
                "واضح رہے کہ پچھلی آیت میں «رَبِّ الْعَالَمِيْنَ» فرما کر اللہ تعالیٰ نے اپنی عظمت اور کامل اقتدار کا بیان فرمایا، اور اس کے معاً بعد «الرَّحْمٰنِ الرَّحِيْمِ» ذکر فرما کر بندوں کو ترغیب اور امید دلائی کہ تمہارا رب اپنے بندوں پر بے حد مہربان ہے۔ جیسا کہ قرآن مجید میں دوسری جگہ ارشاد فرمایا: «نَبِّئْ عِبَادِي أَنِّي أَنَا الْغَفُوْرُ الرَّحِيْمُ وَأَنَّ عَذَابِي هُوَ الْعَذَابُ الْأَلِيْمُ»۔ پس خوف اور امید کے مجموعے سے ہی بندگی کی تکمیل ہوتی ہے۔",

        "1:4" to "■ «مَالِكِ يَوْمِ الدِّيْنِ» کی تفسیر:\n" +
                "واضح رہے کہ اس آیت میں «مَالِكِ» اور «مَلِكِ» دونوں متواتر قراءتیں ہیں؛ پہلی ملکیت اور تصرفِ مطلق کو ظاہر کرتی ہے اور دوسری بادشاہی و فرمانروائی کو، کیونکہ اللہ تعالیٰ روزِ جزا کا حقیقی مالک بھی ہے اور بادشاہِ مطلق بھی۔\n\n" +
                "■ یوم الدین کے ساتھ تخصیص کی حکمت:\n" +
                "اگرچہ اللہ تعالیٰ دنیا و آخرت ہر دو کا مالک ہے، مگر «يَوْمِ الدِّيْنِ» (روزِ جزا و حساب) کے ساتھ ملکیت کو اس لیے خاص فرمایا کہ اس دن کسی ظاہری بادشاہ یا مخلوق کا کوئی دعویٰ باقی نہ رہے گا، جیسا کہ قرآنِ پاک میں ارشاد ہے: «لِّمَنِ الْمُلْكُ الْيَوْمَ لِلّٰهِ الْوَاحِدِ الْقَهَّارِ»۔",

        "1:5" to "■ توحیدِ عبادت اور توحیدِ استعانت کا جامع اعلان:\n" +
                "واضح رہے کہ یہ آیتِ کریمہ سورۂ فاتحہ اور پورے قرآنِ عظیم کا خلاصہ ہے۔ «إِيَّاكَ نَعْبُدُ» سے شرک اور ریاکاری سے براءت کا اعلان ہے اور «وَإِيَّاكَ نَسْتَعِيْنُ» سے اپنی قوت و طاقت سے بے نیازی اور اللہ عزوجل کی قوت پر کامل بھروسے کا اقرار ہے۔ یہاں غائب سے خطاب (حاضر) کی طرف التفات اس لیے فرمایا گیا کہ بندہ جب اللہ کی حمد و ثنا بیان کر چکتا ہے تو وہ گویا بارگاہِ الٰہی میں حاضر ہو کر براہِ راست عرض پرداز ہوتا ہے۔\n\n" +
                "■ عبادت کو استعانت پر مقدم کرنے کا نکتہ:\n" +
                "عبادت کو استعانت پر اس لیے مقدم کیا گیا کہ عبادت ہی تخلیقِ کائنات کا اصل مقصود ہے، اور استعانت اس مقصود تک پہنچنے کا وسیلہ ہے۔",

        "1:6" to "■ صراطِ مستقیم کی حقیقت اور اس کی طلب:\n" +
                "واضح رہے کہ جب بندے نے اپنے رب کی ثنا بیان کی اور اپنی بندگی کا اقرار کیا، تو اب اپنی سب سے بڑی حاجت پیش کرنے کی تعلیم دی گئی: «اهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ»۔ صراطِ مستقیم سے مراد واضح اور بے کج راستہ یعنی دینِ اسلام، کتاب اللہ اور سنتِ رسول اللہ ﷺ ہے۔\n\n" +
                "■ مومن کو ہر رکعت میں اس دعا کی حاجت کیوں ہے؟\n" +
                "مومن کو اگرچہ اصلِ ہدایت حاصل ہے، لیکن وہ ہر لمحہ اور ہر نماز میں اللہ تعالیٰ سے اس ہدایت پر ثابت قدمی، استقامت، علم و عمل میں زیادتی اور خاتمہ بالخیر کا محتاج ہے۔",

        "1:7" to "■ منعم علیہم (انعام یافتہ گروہ) کی تفسیر:\n" +
                "اس آیت کی تفسیر خود قرآن مجید سے یوں ہوتی ہے کہ «صِرَاطَ الَّذِيْنَ أَنْعَمْتَ عَلَيْهِمْ» کی وضاحت سورۂ نساء میں موجود ہے جہاں ارشاد فرمایا: «فَأُولٰئِكَ مَعَ الَّذِيْنَ أَنْعَمَ اللّٰهُ عَلَيْهِم مِّنَ النَّبِيِّيْنَ وَالصِّدِّيْقِيْنَ وَالشُّهَدَاءِ وَالصَّالِحِيْنَ»۔ پس انعام یافتہ ہستیاں انبیاء، صدیقین، شہداء اور صالحین ہیں۔\n\n" +
                "■ مغضوب علیہم اور ضالین سے مراد:\n" +
                "«الْمَغْضُوْبِ عَلَيْهِمْ» وہ لوگ ہیں جنہوں نے حق کو پہچاننے کے باوجود ضد اور سرکشی میں عمل ترک کیا، اور «الضَّالِّيْنَ» وہ ہیں جو علمِ صحیح سے ہٹ کر غلو اور گمراہی میں بھٹک گئے۔ سورۂ فاتحہ کے اختتام پر «آمین» کہنا مسنون ہے۔",

        "2:1" to "■ حروفِ مقطعات کا تحقیقی جائزہ:\n" +
                "واضح رہے کہ سورتوں کے اوائل میں وارد ہونے والے حروفِ مقطعات (جیسے الم، الر، حم، طس، یس) اللہ تعالیٰ کے اسرار میں سے ہیں جن کے حقیقی معنی کا علم اللہ ہی کے پاس ہے، اور ان کے کلامِ الٰہی ہونے پر ایمان لانا واجب ہے۔ ساتھ ہی یہ حروف اعجازِ قرآن کی روشن دلیل ہیں کہ یہ قرآنِ عظیم انہی حروفِ تہجی سے مرکب ہے جن سے اہلِ زبان گفتگو کرتے ہیں، مگر تمام جن و انس مل کر بھی اس کی مثل ایک سورت لانے سے عاجز ہیں۔",

        "2:2" to "■ «ذٰلِكَ الْكِتَابُ لَا رَيْبَ فِيْهِ» کی تفسیر:\n" +
                "واضح رہے کہ «ذٰلِكَ الْكِتَابُ» سے مراد یہی قرآنِ مجید ہے، اور «لَا رَيْبَ فِيْهِ» کا معنی یہ ہے کہ اس کے اللہ رب العالمین کی طرف سے نازل شدہ حق ہونے میں کسی ادنیٰ شک کی گنجائش نہیں۔\n\n" +
                "■ «هُدًى لِّلْمُتَّقِيْنَ» کی توضیح:\n" +
                "ہدایت سے مراد دل کا نور، بصیرت اور صراطِ مستقیم کی رہنمائی ہے۔ اسے متقین کے ساتھ اس لیے خاص فرمایا کہ اس کی نصیحتوں سے حقیقی فائدہ وہی اہلِ تقویٰ اٹھاتے ہیں جو کفر، شرک اور گناہوں سے بچتے ہیں۔",

        "2:255" to "■ آیۃ الکرسی — کتاب اللہ کی اعظم ترین آیت:\n" +
                "واضح رہے کہ آیۃ الکرسی کتاب اللہ میں سب سے عظیم آیت ہے، جس میں توحیدِ باری تعالیٰ کے دس مستقل اور محکم جملے جمع فرما دیے گئے ہیں:\n" +
                "۱۔ «اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ»: الوہیت اور عبادت کا استحقاق تنہا ذاتِ باری کے لیے ہے۔\n" +
                "۲۔ «الْحَيُّ الْقَيُّوْمُ»: وہ حیاتِ کاملہ والا ہے اور تمام کائنات کا قوام و تدبیر اس کے قبضۂ قدرت میں ہے۔\n" +
                "۳۔ «لَا تَأْخُذُهٗ سِنَةٌ وَلَا نَوْمٌ»: اس پر نہ غنودگی طاری ہوتی ہے اور نہ نیند۔\n" +
                "۴۔ «لَّهٗ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ»: آسمانوں اور زمین کی تمام مخلوقات اس کی مملوک ہیں۔\n" +
                "۵۔ «مَن ذَا الَّذِي يَشْفَعُ عِندَهٗ إِلَّا بِإِذْنِهِ»: روزِ محشر شفاعت برحق ہے مگر کسی کو اس کے اذن کے بغیر لب کشائی کی طاقت نہ ہوگی۔\n" +
                "۶۔ «يَعْلَمُ مَا بَيْنَ أَيْدِيْهِمْ وَمَا خَلْفَهُمْ»: ماضی، حال اور مستقبل کی ہر شے اس کے علمِ محیط میں ہے۔\n" +
                "۷۔ «وَلَا يُحِيْطُوْنَ بِشَيْءٍ مِّنْ عِلْمِهٖ إِلَّا بِمَا شَاءَ»: مخلوق اس کے علم سے صرف اتنا ہی جان سکتی ہے جتنا وہ خود عطا فرما دے۔\n" +
                "۸۔ «وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ»: اس کی کرسی نے ساتوں آسمانوں اور زمین کو اپنے گھیرے میں لے رکھا ہے۔\n" +
                "۹۔ «وَلَا يَئُوْدُهٗ حِفْظُهُمَا»: آسمان و زمین کی نگہبانی اس پر ذرہ برابر گراں نہیں۔\n" +
                "۱۰۔ «وَهُوَ الْعَلِيُّ الْعَظِيْمُ»: وہ ذات، قدر اور اقتدار ہر اعتبار سے بلند و عظیم ہے۔"
    )

    // =========================================================================
    // 2. MAARIFUL QURAN (URDU) — خالص متکلم اسلوب
    // =========================================================================
    val maarifulQuranUrdu: Map<String, String> = mapOf(
        "1:1" to "■ خلاصۂ تفسیر:\n" +
                "میں اللہ کے نام سے شروع کرتا ہوں جو بڑا مہربان، نہایت رحم فرمانے والا ہے۔ کلامِ الٰہی کے آغاز میں اس آیت نے مسلمان کو یہ آدابِ زندگی سکھا دیے کہ دنیا و دین کا ہر جائز کام اپنے رب کے نام اور اس کی اعانت سے شروع کرو۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (کام کو عبادت بنانے کا نسخہ): واضح رہے کہ ہر مباح اور روزمرہ کے کام سے پہلے اخلاص کے ساتھ «بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ» پڑھ لینا اس کام کو عبادت کے دفتر میں درج کرا دیتا ہے، کیونکہ بندہ اقرار کرتا ہے کہ میں اپنی طاقت سے نہیں بلکہ اپنے رب کے نام اور اس کی توفیق سے یہ کام کر رہا ہوں۔\n" +
                "مسئلہ ۲ (شرعی احکام): ذبیحہ کے وقت بسم اللہ پڑھنا واجب ہے، کھانے پینے اور وضو کے وقت سنت ہے، اور ناجائز کام پر بسم اللہ پڑھنا سخت گناہ ہے۔\n" +
                "مسئلہ ۳ (نماز میں حکم): ہر رکعت کے شروع میں سورۂ فاتحہ سے پہلے آہستہ آواز (سرّاً) بسم اللہ پڑھنا سنت ہے۔",

        "1:2" to "■ خلاصۂ تفسیر:\n" +
                "تمام تعریفیں اللہ ہی کے لیے خاص ہیں جو تمام جہانوں کی پرورش فرمانے والا ہے۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (حقیقی محسن کی پہچان): واضح رہے کہ کائنات میں انسان کو جہاں کہیں کوئی حسن، کمال یا احسان نظر آتا ہے، درحقیقت وہ اللہ رب العالمین ہی کا عطیہ ہے؛ لہٰذا حقیقی حمد صرف اسی کا حق ہے۔\n" +
                "مسئلہ ۲ (تربیتِ ربانی): لفظ «رَبّ» کے معنی ہیں کسی شے کو درجہ بدرجہ اس کے کمالِ لائق تک پہنچانا۔ اللہ تعالیٰ کی ربوبیت جسمانی غذا تک محدود نہیں بلکہ وحی و ہدایت کے ذریعے روحانی تربیت فرمانا اس کی سب سے بڑی ربوبیت ہے۔",

        "1:3" to "■ خلاصۂ تفسیر:\n" +
                "جو بڑا مہربان، نہایت رحم والا ہے۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (نظامِ کائنات کی بنیاد رحمت پر ہے): واضح رہے کہ «رَبِّ الْعَالَمِيْنَ» کے بعد فوراً «الرَّحْمٰنِ الرَّحِيْمِ» لا کر واضح فرما دیا گیا کہ اس کائنات کے مالک کی حکومت قہر و جبر پر نہیں بلکہ سراسر رحمت اور شفقت پر قائم ہے۔\n" +
                "مسئلہ ۲ (رحمن و رحیم کا فرق): «الرَّحْمٰن» وہ عام رحمت ہے جس سے دنیا میں سب کو رزق اور سانس مل رہا ہے، اور «الرَّحِيْم» وہ خاص رحمت ہے جس سے آخرت میں صرف اہلِ ایمان کو مغفرت اور جنت عطا ہوگی۔",

        "1:4" to "■ خلاصۂ تفسیر:\n" +
                "جو روزِ جزا (قیامت کے دن) کا تنہا مالک ہے۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (خوف و رجا کا اعتدال): واضح رہے کہ پچھلی آیت میں وسعتِ رحمت سنا کر امید بندھائی تھی، اور معاً بعد «مَالِكِ يَوْمِ الدِّيْنِ» فرما کر حساب و کتاب کا استحضار کرا دیا۔ مومن کا ایمان ہمیشہ خوف اور امید کے دو پروں سے پرواز کرتا ہے۔\n" +
                "مسئلہ ۲ (دنیاوی ملکیت کی حقیقت): دنیا میں انسانوں کو جو زمین یا مال کی ملکیت دی گئی ہے وہ عارضی امانت ہے؛ قیامت کے دن صرف مالکِ حقیقی کا حکم چلے گا۔",

        "1:5" to "■ خلاصۂ تفسیر:\n" +
                "اے اللہ! ہم خاص تیری ہی عبادت کرتے ہیں اور خاص تجھ ہی سے مدد مانگتے ہیں۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (عبادت کا شرعی مفہوم): واضح رہے کہ عبادت صرف نماز روزے کا نام نہیں بلکہ نفع و نقصان کے حقیقی مالک کے سامنے انتہائی عاجزی اور کامل اطاعت کا نام عبادت ہے۔\n" +
                "مسئلہ ۲ (اسباب اور استعانت میں فرق): جائز دنیاوی اسباب اختیار کرنا «إِيَّاكَ نَسْتَعِيْنُ» کے خلاف نہیں، بشرطیکہ بھروسہ اسباب پر نہیں بلکہ مسبب الاسباب یعنی اللہ کی توفیق پر رہے۔",

        "1:6" to "■ خلاصۂ تفسیر:\n" +
                "ہمیں سیدھے راستے کی ہدایت عطا فرما۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (سب سے بڑی دعا): واضح رہے کہ سورۂ فاتحہ نے سکھا دیا کہ انسان کے مانگنے کی سب سے قیمتی چیز مال و جاہ نہیں بلکہ «ہدایتِ صراطِ مستقیم» ہے۔\n" +
                "مسئلہ ۲ (ہدایت کے مدارج): ہدایت کا ایک درجہ راستہ دکھانا ہے جو قرآن و سنت نے پورا کر دیا، اور دوسرا درجہ اس راستے پر چلنے کی توفیق دینا اور مرتے دم تک ثابت قدم رکھنا ہے۔",

        "1:7" to "■ خلاصۂ تفسیر:\n" +
                "ان لوگوں کا راستہ جن پر تو نے انعام فرمایا، نہ ان کا جن پر غضب کیا گیا اور نہ ان کا جو بھٹک گئے۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (صراطِ مستقیم کی پہچان): واضح رہے کہ اس آیت میں صراطِ مستقیم کی پہچان انبیاء، صدیقین، شہداء اور صالحین کے عملی راستے سے کرائی گئی ہے۔\n" +
                "مسئلہ ۲ (دو بڑی گمراہیاں): ایک گمراہی یہ ہے کہ انسان حق جانتے ہوئے نفسانی خواہش کی خاطر احکامِ الٰہی توڑے («الْمَغْضُوْبِ عَلَيْهِمْ»)، اور دوسری یہ کہ بے علمی میں دین میں غلو کرے («الضَّالِّيْنَ»)۔",

        "2:1" to "■ خلاصۂ تفسیر و معارفِ حروفِ مقطعات:\n" +
                "واضح رہے کہ «الٓمٓ» حروفِ مقطعات میں سے ہے جن کے حقیقی معنی اللہ تعالیٰ ہی کو معلوم ہیں۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (عقلِ انسانی کی حد بندی): سورۂ بقرہ کے آغاز میں «الٓمٓ» لا کر واضح کیا گیا کہ وحیِ الٰہی کے اسرار کے سامنے انسانی عقل کو تسلیم و رضا اختیار کرنی چاہیے۔\n" +
                "مسئلہ ۲ (تلاوت کا ثواب): ان حروف کی تلاوت پر ہر حرف کے بدلے دس نیکیاں ملتی ہیں۔",

        "2:255" to "■ خلاصۂ تفسیر و معارفِ آیۃ الکرسی:\n" +
                "اللہ وہ ذات ہے جس کے سوا کوئی عبادت کے لائق نہیں، وہ ہمیشہ زندہ ہے اور پوری کائنات کو تھامے ہوئے ہے۔\n\n" +
                "■ معارف و مسائل:\n" +
                "مسئلہ ۱ (توحید کا جامع منشور): واضح رہے کہ اس ایک آیت میں ذات و صفاتِ باری تعالیٰ کا ایسا کامل بیان ہے کہ شرک اور اوہام پرستی کی تمام جڑیں کٹ جاتی ہیں۔\n" +
                "مسئلہ ۲ (حفاظت کا حصار): سوتے وقت اور ہر فرض نماز کے بعد آیۃ الکرسی پڑھنے والا اللہ کی خاص حفاظت میں رہتا ہے۔"
    )

    // =========================================================================
    // 3. TIBYAN UL QURAN (URDU) — خالص متکلم اسلوب
    // =========================================================================
    val tibyanUlQuranUrdu: Map<String, String> = mapOf(
        "1:1" to "■ اعجازِ تسمیہ اور تفصیلی کلامی و لغوی تحقیق:\n" +
                "واضح رہے کہ کلامِ الٰہی کا آغاز «بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ» سے ہونا اس حقیقتِ کبریٰ کو آشکار کرتا ہے کہ کائنات کے ہر کمال، ہر خیر اور ہر عمل کا سرچشمہ صرف ذاتِ باری تعالیٰ ہے۔ یہاں باء استعانت اور تبرک کے لیے ہے اور جار مجرور کو فعل پر مقدم کرنے سے حصر کا فائدہ حاصل ہوا، یعنی میں صرف اور صرف اللہ ہی کے نام کی برکت اور مدد سے آغاز کرتا ہوں۔\n\n" +
                "■ شرعی مؤقف اور دلائل:\n" +
                "واضح رہے کہ بسم اللہ قرآن مجید کی ایک مستقل آیت ہے جو سورتوں کے درمیان فصل کے لیے نازل ہوئی ہے، اور نماز میں سورۂ فاتحہ سے پہلے اسے آہستہ آواز (سرّاً) پڑھنا سنتِ متواترہ سے ثابت ہے۔",

        "1:2" to "■ «الْحَمْدُ لِلّٰهٖ رَبِّ الْعَالَمِيْنَ» کی لغوی و بلاغی تحقیق:\n" +
                "واضح رہے کہ «الْحَمْد» میں الف لام استغراقِ جنس کے لیے ہے، جس کا مفاد یہ ہے کہ ازل سے ابد تک جتنی بھی تعریفیں ادا ہوئیں یا ہوں گی، ان سب کا حقیقی مستحق صرف اللہ تعالیٰ ہے۔ یہاں جملہ فعلیہ کے بجائے جملہ اسمیہ («الْحَمْدُ لِلّٰهِ») لایا گیا ہے کیونکہ جملہ اسمیہ ثبوت، دوام اور استمرار پر دلالت کرتا ہے؛ یعنی اللہ کی حمد ازل سے ابد تک ثابت اور قائم ہے۔",

        "1:3" to "■ صفاتِ رحمت کی کلامی تحقیق:\n" +
                "واضح رہے کہ اللہ تعالیٰ کی صفتِ رحمت مخلوق کی طرح طبعی انفعال نہیں، کیونکہ ذاتِ باری تعالیٰ تغیر اور حوادث سے پاک ہے۔ اللہ کی رحمت سے مراد اس کا ارادۂ احسان و انعام ہے جس سے وہ اپنے بندوں کو دنیا و آخرت کی نعمتوں سے سرفراز فرماتا ہے۔",

        "1:4" to "■ قرااٰتِ متواترہ اور حاکمیتِ الٰہیہ:\n" +
                "واضح رہے کہ اس آیت میں «مَالِكِ» اور «مَلِكِ» دونوں قراءتیں متواتر ہیں۔ «مَالِك» میں ملکیتِ تامہ کا بیان ہے اور «مَلِك» میں سلطنت و فرمانروائی کا۔ قیامت کے دن کو «يَوْمِ الدِّيْنِ» اس لیے فرمایا کہ دین کا لغوی معنی جزا اور بدلہ ہے۔",

        "1:5" to "■ تقدیمِ مفعول اور توحیدِ خالص کا اثبات:\n" +
                "واضح رہے کہ علمِ معانی کے قاعدے کے مطابق مفعول بہ («إِيَّاكَ») کو فعل («نَعْبُدُ» اور «نَسْتَعِيْنُ») پر مقدم کرنا اختصاص اور حصر کا فائدہ دیتا ہے۔ پس آیت کا قطعی مفہوم یہ ہے کہ ہم تیری ہی عبادت کرتے ہیں کسی غیر کی نہیں، اور تجھ ہی سے حقیقی مدد مانگتے ہیں۔",

        "1:6" to "■ ہدایت کے چار مراتب:\n" +
                "واضح رہے کہ قرآنی ہدایت کے چار مراتب ہیں: ۱۔ عقل و حواس کی ہدایت۔ ۲۔ انبیاء علیہم السلام اور کتاب اللہ کے ذریعے راہِ حق کی دلالت۔ ۳۔ توفیقِ الٰہی جس سے بندے کو عملِ صالح نصیب ہوتا ہے۔ ۴۔ روزِ قیامت جنت کی منازل کی طرف رہنمائی۔ اس آیت میں بندۂ مومن توفیقِ عمل اور استقامت علی الایمان کی دعا مانگتا ہے۔",

        "1:7" to "■ صراطِ مستقیم کی قرآنی تعریف:\n" +
                "واضح رہے کہ اس آیتِ کریمہ میں اللہ تعالیٰ نے صراطِ مستقیم کی تعریف کسی مجرد نظریے سے نہیں بلکہ «الَّذِيْنَ أَنْعَمْتَ عَلَيْهِمْ» (انبیاء، صدیقین، شہداء اور صالحین) کے راستے سے فرمائی ہے۔ اس سے روزِ روشن کی طرح ثابت ہو گیا کہ ان مقبولانِ بارگاہِ الٰہی کے راستے کی پیروی ہی صراطِ مستقیم ہے۔",

        "2:1" to "■ حروفِ مقطعات اور اعجازِ قرآن:\n" +
                "واضح رہے کہ سورۂ بقرہ کی ابتدا «الٓمٓ» سے ہوئی ہے۔ تلاوتِ قرآن میں الف ایک حرف ہے، لام ایک حرف ہے اور میم ایک حرف ہے، اور ہر حرف پر دس نیکیاں ہیں۔ جب سورتوں کے آغاز میں یہ منفرد اور پرشکوہ حروفِ مقطعات بلند ہوتے ہیں تو ان سے کلامِ الٰہی کا اعجاز اور جلال ظاہر ہوتا ہے۔",

        "2:255" to "■ آیۃ الکرسی کی عظمت اور شفاعتِ بالاذن کا ثبوت:\n" +
                "واضح رہے کہ اس آیتِ عظیمہ کے جملہ «مَن ذَا الَّذِي يَشْفَعُ عِندَهٗ إِلَّا بِإِذْنِهِ» سے ان لوگوں کا بھی رد ہوتا ہے جو شفاعت کے منکر ہیں، اور مشرکین کا بھی رد ہوتا ہے جو بتوں کو اللہ کے مقابلے میں سفارشی مانتے تھے۔ قرآنِ پاک کا فیصلہ یہ ہے کہ بروزِ قیامت اللہ تعالیٰ کے اذن سے ہی شفاعت ہوگی۔"
    )

    // =========================================================================
    // 4. TAFSIR MAZHARI (URDU) — خالص متکلم اسلوب
    // =========================================================================
    val mazhariUrdu: Map<String, String> = mapOf(
        "1:1" to "■ انوارِ تسمیہ اور اسرارِ باطنیہ:\n" +
                "میں قولہ تعالیٰ «بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ» کی تفسیر واضح رہے کہ اسمِ ذات «اللّٰه» اور صفاتِ رحمت کے ساتھ تلاوت اور ہر کام کا آغاز کرنا بندے کے ظاہر کو سنتِ نبویہ سے آراستہ کرتا ہے اور اس کے باطن کو فیوضاتِ الٰہیہ سے مربوط کر دیتا ہے۔\n\n" +
                "■ رحمانیت اور رحیمیت کا لطیفہ:\n" +
                "واضح رہے کہ «الرَّحْمٰن» کا فیضِ وجودی عام ہے جس نے تمام کائنات کو عدم سے وجود بخشا، اور «الرَّحِيْم» کا فیضِ خاص مومنین کے قلوب کو معرفت اور محبتِ الٰہی سے منور فرماتا ہے۔",

        "1:2" to "■ اسرارِ حمد اور تربیتِ باطنی:\n" +
                "میں قولہ تعالیٰ «الْحَمْدُ لِلّٰهٖ رَبِّ الْعَالَمِيْنَ» کی تشریح واضح رہے کہ بندے کی زبان کو توفیقِ حمد دینے والا خود حق سبحانہ و تعالیٰ ہے۔ جب مومن اپنے عجز کا اقرار کرتے ہوئے «الْحَمْدُ لِلّٰهِ» کہتا ہے تو اس پر شکرِ نعمت کے دروازے کھل جاتے ہیں اور رب العالمین اس کے قلب و روح کی درجہ بدرجہ پرورش فرماتا ہے۔",

        "1:3" to "■ تجلیٔ رحمت اور تسکینِ قلب:\n" +
                "واضح رہے کہ جب بندہ اللہ تعالیٰ کی کبریائی اور جلالِ ربوبیت کا مشاہدہ کرتا ہے تو ہیبت سے اس کا دل لرز اٹھتا ہے؛ اس وقت «الرَّحْمٰنِ الرَّحِيْمِ» کی تجلی اس کے دل کو انس اور امید کی ٹھنڈک عطا فرماتی ہے۔",

        "1:4" to "■ مراقبۂ یومِ دین اور زہد فی الدنیا:\n" +
                "واضح رہے کہ جو بندہ ہر نماز میں «مَالِكِ يَوْمِ الدِّيْنِ» کی تلاوت کرتے وقت قیامت کی پیشی اور میزانِ عدل کا استحضار کرے، اس کے دل سے حبِّ دنیا کی جڑیں کٹ جاتی ہیں اور وہ اپنے نفس کا محاسبہ کرنے والا بن جاتا ہے۔",

        "1:5" to "■ مقامِ احسان اور اخلاصِ کامل:\n" +
                "واضح رہے کہ «إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِيْنُ» سے شرکِ جلی اور ریاکاری (شرکِ خفی) دونوں کی نفی ہوتی ہے، اور بندہ اپنی طاقت کے زعم سے نکل کر کامل توکل کے مقام پر فائز ہوتا ہے۔",

        "1:6" to "■ شریعت و اخلاص کی یکجائی:\n" +
                "واضح رہے کہ «اهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ» میں صراطِ مستقیم صرف اور صرف قرآنِ کریم اور سنتِ مصطفویہ ﷺ پر استقامت کا نام ہے۔",

        "1:7" to "■ اتباعِ صالحین کی اہمیت:\n" +
                "واضح رہے کہ «صِرَاطَ الَّذِيْنَ أَنْعَمْتَ عَلَيْهِمْ» سے ثابت ہوتا ہے کہ بندۂ مومن کو صادقین اور صالحین کا راستہ اختیار کرنا لازم ہے تاکہ نفس کی آفات اور شیطانی دھوکوں («الْمَغْضُوْبِ عَلَيْهِمْ وَالضَّالِّيْنَ») سے محفوظ رہ سکے۔",

        "2:1" to "■ حروفِ مقطعات کے اسرار و انوار:\n" +
                "واضح رہے کہ «الٓمٓ» اللہ اور اس کے رسولِ کریم ﷺ کے درمیان رموزِ خفیہ ہیں جن کی تلاوت سے مومن کے قلب اور روح پر انوارِ ایمانی فائض ہوتے ہیں۔",

        "2:255" to "■ اسمِ اعظم «الْحَيُّ الْقَيُّوْمُ» اور قیومیتِ الٰہیہ:\n" +
                "واضح رہے کہ «اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّوْمُ» میں اسمِ اعظم کا جلال ہے۔ «الْقَيُّوْم» کی حقیقت یہ ہے کہ تمام ذراتِ کائنات اپنے وجود اور بقا دونوں میں ہر آن اللہ تعالیٰ کے فیض کے محتاج ہیں۔"
    )

    // =========================================================================
    // 5. ZIA UL QURAN (URDU) — خالص متکلم اسلوب
    // =========================================================================
    val ziaUlQuranUrdu: Map<String, String> = mapOf(
        "1:1" to "■ آغازِ کلام اور فیضانِ رحمت:\n" +
                "واضح رہے کہ قرآنِ حکیم کا آغاز اس اسمِ اعظم سے ہوتا ہے جس کے فیض سے ہستی کا کارواں رواں دواں ہے۔ «اللّٰه» وہ دل نواز اور روح پرور نام ہے جسے لیتے ہی ویران دلوں میں بہار آ جاتی ہے، اور اس کے ساتھ «الرَّحْمٰنِ الرَّحِيْمِ» کی صفات لا کر بندے کو مژدہ سنایا گیا کہ تیرا رب سراپا رحمت و شفقت ہے۔",

        "1:2" to "■ فلسفۂ حمد اور شوکتِ ربوبیت:\n" +
                "واضح رہے کہ سورۂ فاتحہ کی یہ آیت انسانی فکر میں ایک عظیم انقلاب برپا کرتی ہے۔ جب بندہ «الْحَمْدُ لِلّٰهٖ رَبِّ الْعَالَمِيْنَ» پکارتا ہے تو وہ کائنات کی ہر نعمت کا رشتہ اس کے حقیقی منعم سے جوڑ دیتا ہے۔",

        "1:3" to "■ رحمتِ باری کا بے کراں سمندر:\n" +
                "واضح رہے کہ ربوبیت کے بیان کے فوراً بعد «الرَّحْمٰنِ الرَّحِيْمِ» کا اعادہ اس لیے ہے کہ بندہ اپنے گناہوں اور لغزشوں کو دیکھ کر کبھی مایوسی کے اندھیرے میں نہ ڈوبے، بلکہ ہر آن اپنے کریم رب کی آغوشِ رحمت کی طرف لپکے۔",

        "1:4" to "■ یومِ حساب اور عدلِ الٰہی:\n" +
                "واضح رہے کہ «مَالِكِ يَوْمِ الدِّيْنِ» کا اعلان ظالم طاقتوں کے ایوانوں میں زلزلہ طاری کر دیتا ہے کہ ایک ایسا دن یقیناً آنے والا ہے جہاں صرف احکم الحاکمین کی عدالت لگے گی اور ذرّے ذرّے کا پورا انصاف چکایا جائے گا۔",

        "1:5" to "■ منشورِ حریت اور معراجِ بندگی:\n" +
                "واضح رہے کہ «إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِيْنُ» انسان کی حقیقی آزادی کا اعلان ہے۔ جب ایک مومن کی پیشانی صرف ربِ واحد کے حضور جھکتی ہے تو اس کی گردن مخلوق کی ہر ذلت آمیز غلامی سے آزاد ہو جاتی ہے۔",

        "1:6" to "■ صراطِ مستقیم — شاہراہِ نجات:\n" +
                "واضح رہے کہ انسانی عقل تنہا زندگی کی بھول بھلیوں میں بھٹک سکتی ہے، اس لیے بندہ اپنے رب سے «اهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ» کی التجا کرتا ہے جو سیدھی بارگاہِ رب العزت اور فردوسِ بریں تک پہنچاتی ہے۔",

        "1:7" to "■ کاروانِ اہلِ صفا کی ہمراہی:\n" +
                "واضح رہے کہ یہاں صراطِ مستقیم کا پتا ان مقدس ہستیوں کے نقوشِ پا سے دیا گیا ہے جن پر اللہ کا انعام نازل ہوا—یعنی حضراتِ انبیاء، صدیقین، شہداء اور صالحین۔",

        "2:1" to "■ اعجازِ حروفِ مقطعات اور سطوتِ کلام:\n" +
                "واضح رہے کہ جب سورۂ بقرہ کے مطلع پر «الٓمٓ» کی صدا بلند ہوتی ہے تو یہ حروفِ نور اعلان کرتے ہیں کہ یہ کلام کسی انسانی فکر کی تخلیق نہیں بلکہ عرشِ بریں سے اترنے والی وحیِ الٰہی ہے۔",

        "2:255" to "■ آیۃ الکرسی — جمال و جلالِ توحید کا شاہکار:\n" +
                "واضح رہے کہ اس آیتِ جلیلہ کا ایک ایک لفظ جلالِ کبریائی سے جگمگا رہا ہے۔ کائنات کا ذرّہ ذرّہ اور گردشِ لیل و نہار اسی «الْحَيُّ الْقَيُّوْمُ» کے اذن سے قائم ہے۔"
    )

    // =========================================================================
    // 6. TAFSIR AL JALALAYN (URDU) — خالص متکلم اسلوب
    // =========================================================================
    val alJalalaynUrdu: Map<String, String> = mapOf(
        "1:1" to "■ ترکیبِ نحوی اور لغوی توضیح:\n" +
                "«بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ»: میں اللہ کے نام کے ساتھ تلاوت شروع کرتا ہوں۔ جار و مجرور فعلِ محذوف کے متعلق ہیں۔ «اللّٰه» ذاتِ واجب الوجود کا اسمِ علم ہے جو تمام صفاتِ کمال کا مستحق ہے۔ «الرَّحْمٰنِ الرَّحِيْمِ» دونوں صفتِ مبالغہ کے صیغے ہیں جو «الرَّحْمَة» سے مشتق ہیں۔",

        "1:2" to "■ ترکیب و تفسیر:\n" +
                "واضح رہے کہ «الْحَمْدُ لِلّٰهٖ رَبِّ الْعَالَمِيْنَ» جملہ اسمیہ خبریہ ہے جس سے ثبوت اور دوامِ حمد مراد ہے، یعنی تمام تعریفیں اللہ کے لیے ثابت اور مختص ہیں جو تمام جہانوں کا مالک اور ان کی پرورش فرمانے والا ہے۔",

        "1:3" to "■ ترکیب و تفسیر:\n" +
                "واضح رہے کہ «الرَّحْمٰنِ الرَّحِيْمِ» دونوں اسمائے مبارکہ «اللّٰهِ» یا «رَبِّ» کی صفت ہیں، یعنی وہ ذات جو بے حد رحم فرمانے والی اور بندوں پر متواتر انعام فرمانے والی ہے۔",

        "1:4" to "■ قراءت و ترکیب:\n" +
                "واضح رہے کہ «مَالِكِ يَوْمِ الدِّيْنِ» میں الف کے ساتھ معنی ہے روزِ جزا کے تمام امور کا مالک، اور بغیر الف کے («مَلِكِ») معنی ہے روزِ قیامت کا بادشاہِ مطلق، جس دن کسی مخلوق کو کوئی اختیار حاصل نہ ہوگا۔",

        "1:5" to "■ ترکیب و تفسیر:\n" +
                "واضح رہے کہ «إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِيْنُ» میں ضمیرِ منصوب منفصل «إِيَّاكَ» کو فعل پر حصر کے لیے مقدم کیا گیا ہے، یعنی اے ہمارے رب! ہم خاص تیری ہی عبادت بجا لاتے ہیں اور خاص تجھ ہی سے اعانت طلب کرتے ہیں۔",

        "1:6" to "■ ترکیب و تفسیر:\n" +
                "واضح رہے کہ «اهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ» کا معنی ہے کہ اے اللہ! ہمیں سیدھے راستے (دینِ حق) کی طرف رہنمائی فرما اور اس پر ثبات عطا فرما۔",

        "1:7" to "■ ترکیب و تفسیر:\n" +
                "واضح رہے کہ «صِرَاطَ الَّذِيْنَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوْبِ عَلَيْهِمْ وَلَا الضَّالِّيْنَ» پہلی «الصِّرَاطَ» سے بدل ہے، یعنی ان ہدایت یافتہ بندوں کا راستہ جن پر تو نے انعام فرمایا، نہ کہ ان کا جن پر تیرا غضب ہوا اور نہ ان کا جو راہِ حق سے بھٹک گئے۔",

        "2:1" to "■ اعراب و مفہوم:\n" +
                "واضح رہے کہ «الٓمٓ» کے متعلق اللہ ہی بہتر جانتا ہے کہ ان حروفِ مقطعات سے اس کی کیا مراد ہے، اور یہ اعجازِ قرآن کی نشانی کے طور پر سورت کے آغاز میں ذکر کیے گئے ہیں۔",

        "2:255" to "■ ترکیب و تفسیر:\n" +
                "واضح رہے کہ «اللّٰهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّوْمُ» کا مفہوم یہ ہے کہ اللہ وہ ہے جس کے سوا کوئی معبودِ برحق نہیں؛ وہ دائمی حیات والا ہے اور اپنی مخلوق کی تدبیر اور حفاظت میں ہمہ وقت قائم ہے۔ نہ اسے اونگھ آتی ہے اور نہ نیند۔"
    )

    // =========================================================================
    // 7. TAFSIR AS-SA'DI (URDU) — خالص متکلم اسلوب
    // =========================================================================
    val asSaadiUrdu: Map<String, String> = mapOf(
        "1:1" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "بسم اللہ کا مفہوم یہ ہے کہ (بندہ کہتا ہے:) میں اللہ تعالیٰ کے ہر نام سے استعانت اور برکت حاصل کرتے ہوئے آغاز کرتا ہوں۔ «اللّٰه» وہ معبودِ برحق ہے جو الوہیت اور عبودیت کا تنہا مستحق ہے کیونکہ وہ صفاتِ کمال سے متصف ہے۔ «الرَّحْمٰنِ الرَّحِيْمِ» یہ دونوں نام دلالت کرتے ہیں کہ اللہ تعالیٰ عظیم اور وسیع رحمت کا مالک ہے۔",

        "1:2" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ «الْحَمْدُ لِلّٰهِ» محبت اور تعظیم کے ساتھ اللہ تعالیٰ کی صفاتِ کمال اور اس کے افعالِ عدل و فضل پر اس کی ثنا بیان کرنے کا نام ہے۔ اور «رَبِّ الْعَالَمِيْنَ» وہ ہے جس نے تمام مخلوقات کو عدم سے پیدا کیا اور اپنے انبیاء و کتاب کے ذریعے ان کی روحانی تربیت فرمائی۔",

        "1:3" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ اللہ کی ربوبیت کی بنیاد ہی رحمتِ واسعہ پر ہے؛ دنیا میں جو بھی نعمت بندے کو حاصل ہے وہ اس کی رحمت کا اثر ہے اور آخرت میں جنت اس کی رحمتِ خاصہ کا مظہر ہے۔",

        "1:4" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ «مَالِكِ يَوْمِ الدِّيْنِ» سے مراد قیامت کا دن ہے جس میں بندوں کو ان کے اعمال کا پورا بدلہ دیا جائے گا اور اللہ کے کامل عدل اور کبریائی کا ظہورِ تام ہوگا۔",

        "1:5" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ تمام دین کا مدار انہی دو باتوں پر ہے: عبادت اور استعانت۔ عبادت ہر اس ظاہری و باطنی قول اور عمل کا جامع نام ہے جس سے اللہ راضی ہو، اور استعانت ہر معاملے میں اللہ پر کامل اعتماد کرنے کا نام ہے۔",

        "1:6" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ «اهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ» سے مراد حق کی معرفت، حق سے محبت اور حق پر عمل کرنے کی توفیق ہے۔ یہی وہ معتدل اور روشن راستہ ہے جو بندے کو اللہ کی رضا تک پہنچاتا ہے۔",

        "1:7" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ انعام یافتہ گروہ وہ ہے جس نے حق کا علم بھی حاصل کیا اور اس پر عمل بھی کیا۔ اس کے برعکس جنہوں نے حق جان کر چھوڑ دیا وہ مغضوب علیہم ہیں، اور جنہوں نے علم کے بغیر گمراہی پر عمل کیا وہ ضالین ہیں۔",

        "2:1" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ حروفِ مقطعات کے بارے میں محفوظ ترین طریقہ یہ ہے کہ ان کے معانی میں بے دلیل تکلف نہ کیا جائے بلکہ پختہ ایمان رکھا جائے کہ حکیم و خبیر رب نے انہیں بے مقصد نازل نہیں فرمایا۔",

        "2:255" to "■ شرحِ آیت و قرآنی فوائد:\n" +
                "واضح رہے کہ یہ آیتِ مبارکہ توحیدِ الوہیت، توحیدِ ربوبیت اور توحیدِ اسماء و صفات کی جامع ترین آیت ہے جو مومن کے دل کو خشیت اور توکل سے بھر دیتی ہے۔"
    )

    // =========================================================================
    // ENGLISH SPECIFIC SCHOLAR MAPS — Pure First-Person Scholarly Voice
    // =========================================================================
    val ibnKathirEnglish: Map<String, String> = mapOf(
        "1:1" to "■ Revelation and Merits of the Basmalah:\n" +
                "At the threshold of the Book of Allah, 'In the Name of Allah, the Entirely Merciful, the Especially Merciful' is the blessed key of divine revelation.\n\n" +
                "■ Linguistic Nuance of Allah, Ar-Rahman & Ar-Rahim:\n" +
                "It should be noted that 'Allah' is the exclusive proper name of the Almighty Lord, encompassing all Beautiful Names. 'Ar-Rahman' denotes the vast, all-encompassing mercy sustaining all creation in this world, whereas 'Ar-Rahim' signifies the everlasting mercy reserved for the believers in the Hereafter.",

        "1:2" to "■ The Meaning of Al-Hamd:\n" +
                "It should be noted that 'Al-Hamd' signifies complete praise and gratitude belonging solely to Allah for His intrinsic perfection and countless blessings bestowed upon creation.\n\n" +
                "■ Rabb al-'Alamin (Lord of the Worlds):\n" +
                "'Ar-Rabb' is the Sovereign Owner and Sustainer who nurtures all things from nonexistence to perfection, and 'Al-'Alamin' encompasses every created realm besides Allah.",

        "1:3" to "■ Conjunction of Majesty and Mercy:\n" +
                "Note that following the declaration of supreme Lordship ('Rabb al-'Alamin'), Allah immediately describes Himself as 'Ar-Rahman, Ar-Rahim' to fill the believer's heart with hope alongside reverence.",

        "1:4" to "■ Sovereign of the Day of Recompense (Yawm ad-Din):\n" +
                "It should be noted that while Allah is the Sovereign of all days, the Day of Recompense is specifically singled out because on that Day all earthly claims to kingship vanish.",

        "1:5" to "■ The Core of Pure Monotheism:\n" +
                "It should be noted that this verse embodies the essence of the entire Quran: worship is offered to none besides Allah, and reliance is placed upon none other.",

        "1:6" to "■ Supplication for the Straight Path:\n" +
                "It should be noted that after praising the Almighty Lord, the servant presents the highest need: guidance to 'As-Sirat al-Mustaqim'—the clear path of the Quran and Sunnah.",

        "1:7" to "■ The Path of the Favored Ones:\n" +
                "This verse is explained directly through Surah An-Nisa (4:69): those favored by Allah are the Prophets, the Truthful, the Martyrs, and the Righteous—distinct from those who knew the truth yet abandoned it and those who strayed without knowledge.",

        "2:1" to "■ The Disjoined Letters (Al-Huruf al-Muqatta'ah):\n" +
                "It should be noted that these letters are divine mysteries whose ultimate knowledge belongs to Allah, while standing as a miraculous proof that the Quran is composed of these very Arabic letters yet remains inimitable.",

        "2:255" to "■ Ayat-ul-Kursi — The Greatest Verse in the Book of Allah:\n" +
                "It should be noted that Ayat-ul-Kursi is the mightiest verse in the Quran, containing ten distinct declarations of pure monotheism affirming Allah's eternal self-subsisting life (Al-Hayy), universal sustainment (Al-Qayyum), all-encompassing knowledge, and supreme majesty."
    )

    val maarifulQuranEnglish: Map<String, String> = mapOf(
        "1:1" to "■ Direct Summary & Juristic Rulings:\n" +
                "It should be noted that commencing any permissible worldly action with 'Bismillahir Rahmanir Raheem' transforms an ordinary routine into a rewarded act of worship, reminding the heart that every accomplishment depends upon Allah's grace.",
        "2:1" to "■ Humility of Human Intellect Before Revelation:\n" +
                "It should be noted that opening Surah Al-Baqarah with 'Alif-Lam-Mim' teaches humanity that human reason has finite boundaries and must bow in humble submission before divine revelation.",
        "2:255" to "■ The Fortress of Monotheism:\n" +
                "It should be noted that internalizing the ten monotheistic truths of Ayat-ul-Kursi liberates the human soul from worldly anxiety, superstition, and fear of created beings."
    )

    val tibyanUlQuranEnglish: Map<String, String> = mapOf(
        "1:1" to "■ Direct Linguistic & Jurisprudential Exposition:\n" +
                "It should be noted that the preposition 'Bi-' in Bismillah signifies seeking divine blessing and assistance, establishing that every righteous endeavor begins solely through Allah's grace.",
        "2:1" to "■ Direct Exposition on Huruf al-Muqatta'ah:\n" +
                "It should be noted that reciting 'Alif-Lam-Mim' earns thirty spiritual rewards—ten for each letter—demonstrating that reciting the words of revelation brings immense barakah.",
        "2:255" to "■ Proof of Intercession by Divine Permission:\n" +
                "It should be noted that the clause 'Who is it that can intercede with Him except by His permission' proves that intercession belongs entirely to Allah's permission on the Day of Judgment."
    )

    val mazhariEnglish: Map<String, String> = mapOf(
        "1:1" to "■ Inner Spiritual Realities of the Basmalah:\n" +
                "It should be noted that beginning with the Supreme Name 'Allah' and His attributes of Mercy connects the seeker's soul with divine grace, cleansing the heart of egoism.",
        "2:1" to "■ Spiritual Illumination of the Disjoined Letters:\n" +
                "It should be noted that the disjoined letters are sacred tokens of divine wisdom, illuminating the heart of the sincere reciter.",
        "2:255" to "■ The Greatest Name (Ism al-A'zam) & Divine Sustainment:\n" +
                "It should be noted that 'Al-Hayy, Al-Qayyum' is the Greatest Name of Allah; every atom of the cosmos subsists moment by moment solely through His perpetual sustainment."
    )

    val ziaUlQuranEnglish: Map<String, String> = mapOf(
        "1:1" to "■ The Melody of Divine Mercy:\n" +
                "It is worth reflecting that the Glorious Quran opens not with threats of wrath, but with the tender proclamation of 'Ar-Rahman, Ar-Rahim', inviting humanity into a relationship of love, hope, and devotion.",
        "2:1" to "■ Sublime Eloquence & Spiritual Awakening:\n" +
                "Note that 'Alif-Lam-Mim' arrests the human ear with transcendent majesty, awakening the heart to divine truth.",
        "2:255" to "■ The Grand Charter of Human Liberation:\n" +
                "Indeed, when the believer bows before 'Al-Hayy, Al-Qayyum', every shackle of fear before worldly powers shatters into dust."
    )

    val alJalalaynEnglish: Map<String, String> = mapOf(
        "1:1" to "■ Direct Grammatical & Lexical Clarification:\n" +
                "I begin reciting in the Name of Allah. 'Allah' is the proper name of the Necessary Existent worthy of all worship. 'Ar-Rahman' and 'Ar-Rahim' are intensive attributes derived from Rahmah (divine grace).",
        "2:1" to "■ Lexical Meaning:\n" +
                "Regarding 'Alif-Lam-Mim' that Allah knows best what He intends by these letters, revealed at the threshold of the chapter as a sign of the Quran's miraculous inimitability.",
        "2:255" to "■ Direct Grammatical & Lexical Clarification:\n" +
                "It is clarified: Allah—there is no true deity save Him, the Ever-Living (Al-Hayy), the Eternal Sustainer of creation (Al-Qayyum). Neither drowsiness nor sleep overtakes Him."
    )

    val asSaadiEnglish: Map<String, String> = mapOf(
        "1:1" to "■ Direct Exegesis & Spiritual Benefits:\n" +
                "It should be noted that seeking blessing and help through every Beautiful Name of Allah at the start of every statement and deed nurtures sincerity and attracts divine grace.",
        "2:1" to "■ Direct Methodology Regarding Disjoined Letters:\n" +
                "It should be noted that the soundest path regarding the disjoined letters is affirming their divine wisdom, recognizing that they herald the matchless Book that follows.",
        "2:255" to "■ The Pinnacle of Tawhid:\n" +
                "It should be noted that Ayat-ul-Kursi unites the oneness of Lordship, Worship, and Divine Names, filling the believer's heart with serenity, awe, and complete reliance upon Allah."
    )
}
