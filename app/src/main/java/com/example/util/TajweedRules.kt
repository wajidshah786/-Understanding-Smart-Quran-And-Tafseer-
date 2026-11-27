package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Feature #11: real tajweed rules per word, from Quran.com (`text_uthmani_tajweed`, the rule tags of
 * the Tajweed Mushaf data). Rules are shown as names + an Urdu explanation per word card. Letters are
 * not coloured, because the app shows IndoPak script and the tags mark Uthmani letters.
 * Cached on the device after the first download (TafsirDiskCache).
 */
object TajweedRules {

    data class Rule(val id: String, val nameUrdu: String, val color: Long, val explainUrdu: String)

    /** Every rule class Quran.com uses (except "custom", which has no fixed meaning). */
    val RULES: Map<String, Rule> = listOf(
        Rule("madda_normal", "مدِ طبعی", 0xFFC2185B, "حرفِ مد (ا، و، ی) پر عام کھینچاؤ — دو حرکت کے برابر۔"),
        Rule("madda_permissible", "مدِ عارض / جائز", 0xFFD81B60, "حرفِ مد کے بعد وقف کی وجہ سے سکون — 2، 4 یا 6 حرکت تک کھینچنا جائز ہے۔"),
        Rule("madda_obligatory_mottasel", "مدِ متصل", 0xFF880E4F, "حرفِ مد کے بعد اسی لفظ میں ہمزہ — 4 یا 5 حرکت لازماً کھینچیں۔"),
        Rule("madda_obligatory_monfasel", "مدِ منفصل", 0xFFAD1457, "حرفِ مد ایک لفظ کے آخر میں اور ہمزہ اگلے لفظ کے شروع میں — 4 یا 5 حرکت۔"),
        Rule("madda_necessary", "مدِ لازم", 0xFF6A1B9A, "حرفِ مد کے بعد اصلی سکون یا شد — 6 حرکت لازماً۔"),
        Rule("ghunnah", "غنہ", 0xFF2E7D32, "نون یا میم مشدد پر ناک سے آواز — دو حرکت تک۔"),
        Rule("ikhafa", "اخفاء", 0xFFE65100, "نون ساکن یا تنوین کے بعد اخفاء کا حرف — نون کو چھپا کر غنہ کے ساتھ پڑھیں۔"),
        Rule("ikhafa_shafawi", "اخفاءِ شفوی", 0xFFEF6C00, "میم ساکن کے بعد ب — میم کو ہونٹوں میں چھپا کر غنہ کے ساتھ۔"),
        Rule("idgham_ghunnah", "ادغام مع الغنہ", 0xFF7B1FA2, "نون ساکن یا تنوین کے بعد ی، ن، م، و — اگلے حرف میں ملا کر غنہ کے ساتھ۔"),
        Rule("idgham_wo_ghunnah", "ادغام بلا غنہ", 0xFF8E24AA, "نون ساکن یا تنوین کے بعد ل یا ر — اگلے حرف میں ملا کر بغیر غنہ۔"),
        Rule("idgham_shafawi", "ادغامِ شفوی", 0xFF9C27B0, "میم ساکن کے بعد میم — دونوں کو ملا کر غنہ کے ساتھ۔"),
        Rule("idgham_mutajanisayn", "ادغامِ متجانسین", 0xFF6A1B9A, "ایک ہی مخرج کے دو حرف — پہلا دوسرے میں ملا دیا جاتا ہے۔"),
        Rule("idgham_mutaqaribayn", "ادغامِ متقاربین", 0xFF4A148C, "قریب مخرج والے دو حرف — پہلا دوسرے میں ملا دیا جاتا ہے۔"),
        Rule("iqlab", "اقلاب", 0xFF00838F, "نون ساکن یا تنوین کے بعد ب — نون کو میم سے بدل کر غنہ کے ساتھ۔"),
        Rule("qalaqah", "قلقلہ", 0xFF1565C0, "ق، ط، ب، ج، د ساکن ہوں تو آواز میں ہلکی سی جنبش۔"),
        Rule("ham_wasl", "ہمزۃ الوصل", 0xFF757575, "ملا کر پڑھنے میں یہ ہمزہ نہیں پڑھا جاتا۔"),
        Rule("laam_shamsiyah", "لامِ شمسی", 0xFF616161, "ال کا لام نہیں پڑھا جاتا، اگلا حرف مشدد پڑھا جاتا ہے۔"),
        Rule("slnt", "خاموش حرف", 0xFF9E9E9E, "یہ حرف لکھا جاتا ہے مگر پڑھا نہیں جاتا۔")
    ).associateBy { it.id }

    private val memory = ConcurrentHashMap<String, List<List<Rule>>>()
    private val http by lazy {
        OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    }

    /** Parses the API response into one rule list per word (by word position, 1-based → index 0). */
    internal fun parse(json: String): List<List<Rule>> {
        val words = JSONObject(json).getJSONObject("verse").getJSONArray("words")
        val out = mutableListOf<List<Rule>>()
        for (i in 0 until words.length()) {
            val w = words.getJSONObject(i)
            if (w.optString("char_type_name") != "word") continue // skip the ayah-end marker
            val tagged = w.optString("text_uthmani_tajweed")
            val ids = Regex("class=([a-z_]+)").findAll(tagged).map { it.groupValues[1] }.distinct()
            out += ids.mapNotNull { RULES[it] }.toList()
        }
        return out
    }

    /** Rules per word for surah:ayah (memory → device → network), or null if unavailable / offline. */
    suspend fun forAyah(surah: Int, ayah: Int): List<List<Rule>>? {
        val key = "tajweed-$surah-$ayah"
        memory[key]?.let { return it }
        return withContext(Dispatchers.IO) {
            val json = com.example.data.local.TafsirDiskCache.get(key) ?: try {
                val req = Request.Builder()
                    .url("https://api.quran.com/api/v4/verses/by_key/$surah:$ayah?words=true&word_fields=text_uthmani_tajweed")
                    .header("Accept", "application/json")
                    .build()
                http.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string() else null }
                    ?.also { com.example.data.local.TafsirDiskCache.put(key, it) }
            } catch (e: Exception) {
                SafeLog.ignored("TajweedRules", e)
                null
            }
            try {
                json?.let { parse(it) }?.also { memory[key] = it }
            } catch (e: Exception) {
                SafeLog.ignored("TajweedRules.parse", e)
                null
            }
        }
    }
}
