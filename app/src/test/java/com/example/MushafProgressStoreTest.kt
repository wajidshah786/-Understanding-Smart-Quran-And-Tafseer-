package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MushafProgressStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class MushafProgressStoreTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `starts empty and on page 1`() {
        assertEquals(emptySet<Int>(), MushafProgressStore.savedPages(ctx))
        assertEquals(1, MushafProgressStore.lastPage(ctx))
    }

    @Test
    fun `bookmarks and last page survive and stay in range`() {
        MushafProgressStore.setSavedPages(ctx, setOf(5, 300, 999))
        assertEquals(setOf(5, 300), MushafProgressStore.savedPages(ctx)) // 999 is not a Mushaf page
        MushafProgressStore.setLastPage(ctx, 422)
        assertEquals(422, MushafProgressStore.lastPage(ctx))
        MushafProgressStore.setLastPage(ctx, 9000)
        assertEquals(604, MushafProgressStore.lastPage(ctx))
    }
}
