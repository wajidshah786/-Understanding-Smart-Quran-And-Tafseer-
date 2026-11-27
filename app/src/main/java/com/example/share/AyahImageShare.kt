package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextDirectionHeuristics
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.util.SafeLog
import java.io.File
import java.io.FileOutputStream

/**
 * Feature #4: share an ayah as a picture (Arabic + translation + reference on a green/gold card).
 * Drawn with Android's own text engine (StaticLayout), so Arabic and Urdu are shaped correctly.
 */
object AyahImageShare {

    private const val W = 1080
    private const val PAD = 80f
    private val GOLD = 0xFFF6D77C.toInt()
    private val GOLD_SOFT = 0xFFFDE68A.toInt()
    private val GREEN_TOP = 0xFF0B5D3F.toInt()
    private val GREEN_BOTTOM = 0xFF032619.toInt()

    data class Content(
        val arabic: String,
        val ayahNumber: Int,
        val translation: String,      // Urdu (or English) translation, may be blank
        val translationLabel: String, // e.g. "ترجمہ"
        val reference: String         // e.g. "سورۃ الفاتحہ • 1:1"
    )

    private fun layout(text: String, paint: TextPaint, width: Int, align: Layout.Alignment, spacing: Float) =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(align)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_RTL)
            .setLineSpacing(0f, spacing)
            .setIncludePad(true)
            .build()

    fun render(context: Context, c: Content): Bitmap {
        val inner = (W - 2 * PAD).toInt()
        val quranFont = ResourcesCompat.getFont(context, R.font.alquran_indopak_wbw) ?: Typeface.SERIF
        val urduFont = ResourcesCompat.getFont(context, R.font.jameel_noori_nastaleeq) ?: Typeface.DEFAULT

        val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranFont; color = 0xFFFFFFFF.toInt()
            // Long ayat get a smaller size so the picture stays a sensible height
            textSize = when {
                c.arabic.length > 420 -> 46f
                c.arabic.length > 220 -> 56f
                else -> 68f
            }
        }
        val transPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = urduFont; color = 0xFFE7F5EE.toInt()
            textSize = if (c.translation.length > 400) 36f else 42f
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = urduFont; color = GOLD; textSize = 40f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = urduFont; color = GOLD_SOFT; textSize = 34f
        }

        // Ayah number in Arabic-Indic digits inside ornate brackets, the way printed Mushafs mark it
        val arabicDigits = c.ayahNumber.toString().map { ch -> if (ch in '0'..'9') '٠' + (ch - '0') else ch }.joinToString("")
        val arabicLayout = layout("${c.arabic} ﴿$arabicDigits﴾", arabicPaint, inner, Layout.Alignment.ALIGN_CENTER, 1.55f)
        val transText = if (c.translation.isNotBlank()) "${c.translationLabel}: ${c.translation}" else ""
        val transLayout = if (transText.isNotBlank()) layout(transText, transPaint, inner, Layout.Alignment.ALIGN_CENTER, 1.35f) else null
        val refLayout = layout(c.reference, labelPaint, inner, Layout.Alignment.ALIGN_CENTER, 1.1f)
        val footerLayout = layout("📖 قرآن و تفسیر ایپ", footerPaint, inner, Layout.Alignment.ALIGN_CENTER, 1.1f)

        val gap = 50f
        val h = (PAD + refLayout.height + gap + arabicLayout.height + gap +
            (transLayout?.height?.plus(gap) ?: 0f) + footerLayout.height + PAD + 40f).toInt()

        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Background gradient + double gold frame
        canvas.drawRect(0f, 0f, W.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), GREEN_TOP, GREEN_BOTTOM, Shader.TileMode.CLAMP)
        })
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = GOLD; strokeWidth = 4f }
        canvas.drawRoundRect(RectF(24f, 24f, W - 24f, h - 24f), 36f, 36f, frame)
        frame.strokeWidth = 1.5f; frame.alpha = 150
        canvas.drawRoundRect(RectF(40f, 40f, W - 40f, h - 40f), 28f, 28f, frame)

        var y = PAD
        fun draw(l: StaticLayout) {
            canvas.save(); canvas.translate(PAD, y); l.draw(canvas); canvas.restore()
            y += l.height + gap
        }
        draw(refLayout)
        // thin gold divider under the reference
        canvas.drawLine(W / 2f - 160f, y - gap / 2, W / 2f + 160f, y - gap / 2, Paint().apply { color = GOLD; alpha = 140; strokeWidth = 2f })
        draw(arabicLayout)
        transLayout?.let { draw(it) }
        draw(footerLayout)
        return bmp
    }

    /** Renders the picture, saves it in the app's cache and opens the share sheet (picture + text). */
    fun share(context: Context, c: Content, fallbackText: String) {
        try {
            val bmp = render(context, c)
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() } // keep only the latest picture
            val file = File(dir, "ayah_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, fallbackText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "آیت شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            // Picture failed (e.g. low memory): share the text instead of doing nothing
            SafeLog.ignored("AyahImageShare", e)
            val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, fallbackText) }
            context.startActivity(Intent.createChooser(send, "آیت شیئر کریں").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
