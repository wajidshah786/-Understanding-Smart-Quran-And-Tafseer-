package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.share.AyahImageShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class)
class AyahImageShareTest {
    @Test
    fun `renders a 1080 wide picture whose height grows with the text`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val short = AyahImageShare.render(ctx, AyahImageShare.Content(
            "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ", 1, "شروع اللہ کے نام سے جو بڑا مہربان نہایت رحم والا ہے",
            "ترجمہ", "الفاتحہ • 1:1"))
        val long = AyahImageShare.render(ctx, AyahImageShare.Content(
            "اَللّٰهُ لَاۤ اِلٰهَ اِلَّا هُوَ ۚ اَلْحَیُّ الْقَیُّوْمُ ".repeat(8), 255, "اللہ ".repeat(80),
            "ترجمہ", "البقرہ • 2:255"))
        assertEquals(1080, short.width)
        assertTrue(long.height > short.height)
        // Saved so the design can be looked at without a phone
        java.io.File("build/ayah_share_preview.png").outputStream().use {
            short.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
