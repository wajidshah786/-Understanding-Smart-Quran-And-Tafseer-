package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Quran & Tafsir", appName)
  }

  @Test
  fun `verify LearningDataset and StudyViewModel initialization`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val repository = com.example.data.repository.QuranRepository()
    val topics = repository.getThematicTopics()
    assert(topics.isNotEmpty())
    val reflection = repository.getDailyReflection()
    assert(reflection.surahName.isNotBlank())
    val viewModel = com.example.ui.viewmodel.StudyViewModel(app)
    assert(viewModel.thematicTopics.isNotEmpty())
  }
}
