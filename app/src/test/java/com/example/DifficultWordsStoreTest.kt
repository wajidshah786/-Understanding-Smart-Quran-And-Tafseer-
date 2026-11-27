package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DifficultWordsStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class DifficultWordsStoreTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `forgotten word is listed, counted, and leaves after 3 correct in a row`() {
        DifficultWordsStore.markMissed(ctx, 2, 255, 3, "الْحَيُّ", "زندہ")
        DifficultWordsStore.markMissed(ctx, 2, 255, 3, "الْحَيُّ", "زندہ")
        assertEquals(2, DifficultWordsStore.all(ctx).single().misses)

        DifficultWordsStore.markRemembered(ctx, 2, 255, 3)
        DifficultWordsStore.markRemembered(ctx, 2, 255, 3)
        assertEquals(2, DifficultWordsStore.all(ctx).single().streak)
        DifficultWordsStore.markMissed(ctx, 2, 255, 3, "الْحَيُّ", "زندہ")   // a miss resets the streak
        assertEquals(0, DifficultWordsStore.all(ctx).single().streak)

        repeat(DifficultWordsStore.CLEAR_AFTER) { DifficultWordsStore.markRemembered(ctx, 2, 255, 3) }
        assertEquals(0, DifficultWordsStore.all(ctx).size)
    }
}
