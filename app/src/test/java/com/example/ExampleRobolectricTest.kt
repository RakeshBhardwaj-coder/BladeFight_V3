package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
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
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `raw audio assets open and sound engine handles lifecycle safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val rawIds = listOf(
      R.raw.bgm_arcade_groove,
      R.raw.sfx_clash,
      R.raw.sfx_kill,
      R.raw.sfx_click,
      R.raw.sfx_pickup,
      R.raw.sfx_shield,
      R.raw.sfx_victory_fanfare
    )
    for (resId in rawIds) {
      context.resources.openRawResourceFd(resId).use { afd ->
        assertTrue("Expected non-empty raw asset $resId", afd.length > 0L)
      }
    }

    val engine = com.example.audio.SoundEngine(context)
    engine.applySettings(com.example.model.PlayerSettings())
    engine.start()
    engine.setTheme("battle")
    listOf("click", "coin", "sword_pickup", "clash", "kill", "shield", "victory", "defeat").forEach {
      engine.play(it)
    }
    engine.pause()
    engine.resume()
    engine.setTheme("lobby")
    engine.stop()
  }

  @Test
  fun `splash logo drawables resolve cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val logo = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.bladefight_logo)
    val splashInset = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.splash_logo_inset)
    assertTrue("Expected bladefight_logo drawable", logo != null)
    assertTrue("Expected splash_logo_inset drawable", splashInset != null)
  }
}
