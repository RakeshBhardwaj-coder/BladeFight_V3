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
  fun `splash logo and magnet icon drawables resolve cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val logo = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.bladefight_logo)
    val splashInset = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.splash_logo_inset)
    val magnet = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_magnet)
    assertTrue("Expected bladefight_logo drawable", logo != null)
    assertTrue("Expected splash_logo_inset drawable", splashInset != null)
    assertTrue("Expected ic_magnet drawable", magnet != null)
  }

  @Test
  fun `playbladefight google services config generates expected web client id`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val webClientId = context.getString(R.string.default_web_client_id)
    assertTrue(
      "Expected default_web_client_id from playbladefight google-services.json",
      webClientId == "181727324504-j2o95bki5h999hvbjh8coaj29nj8bfol.apps.googleusercontent.com"
    )
    assertTrue(
      "Expected applicationId dabhra.gamezone.bladefight",
      BuildConfig.APPLICATION_ID == "dabhra.gamezone.bladefight"
    )
  }

  @Test
  fun `ad manager reports offline and repository resets continuous ad streak on load`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val shadowCm = org.robolectric.Shadows.shadowOf(cm)
    cm.activeNetwork?.let { shadowCm.setNetworkCapabilities(it, null) }
    @Suppress("DEPRECATION")
    shadowCm.setActiveNetworkInfo(null)

    val ads = com.example.ads.AdMobManager(context)
    var blockedMsg: String? = null
    ads.showRewardedCoinsAd(
      activity = null,
      onUserEarnedCoins = {},
      onAdNotReady = {},
      onBlocked = { blockedMsg = it }
    )
    org.junit.Assert.assertEquals("Please connect to internet", blockedMsg)

    var respawnBlocked: String? = null
    ads.showRespawnAd(
      activity = null,
      onBlocked = { respawnBlocked = it }
    )
    org.junit.Assert.assertEquals("Please connect to internet", respawnBlocked)

    val repo = com.example.data.local.GameRepository(context)
    val saved = repo.saveProfile(com.example.model.PlayerProfile(rewardedWatchCount = 4))
    org.junit.Assert.assertEquals(4, saved.rewardedWatchCount)
    val reloaded = repo.loadProfile()
    org.junit.Assert.assertEquals(0, reloaded.rewardedWatchCount)
  }

  @Test
  fun `app launcher icon drawables and emblem resolve cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val emblem = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.bladefight_app_emblem)
    val fg = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground)
    val bg = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_launcher_background)
    val launcher = androidx.core.content.ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
    val round = androidx.core.content.ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)
    assertTrue("Expected bladefight_app_emblem drawable", emblem != null)
    assertTrue("Expected ic_launcher_foreground drawable", fg != null)
    assertTrue("Expected ic_launcher_background drawable", bg != null)
    assertTrue("Expected ic_launcher mipmap", launcher != null)
    assertTrue("Expected ic_launcher_round mipmap", round != null)
  }

  @Test
  fun `email auth validates email, password, and offline connectivity cleanly`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val shadowCm = org.robolectric.Shadows.shadowOf(cm)
    cm.activeNetwork?.let { shadowCm.setNetworkCapabilities(it, null) }
    @Suppress("DEPRECATION")
    shadowCm.setActiveNetworkInfo(null)

    var errMsg: String? = null
    com.example.auth.signInWithEmail(
      context = context,
      email = "not-an-email",
      password = "secret1",
      scope = this,
      onAuthSuccess = {},
      onAuthError = { errMsg = it }
    )
    org.junit.Assert.assertEquals("Enter a valid email address.", errMsg)

    com.example.auth.signUpWithEmail(
      context = context,
      email = "blade@example.com",
      password = "123",
      displayName = "Warrior",
      scope = this,
      onAuthSuccess = {},
      onAuthError = { errMsg = it }
    )
    org.junit.Assert.assertEquals("Password must be at least 6 characters.", errMsg)

    com.example.auth.signInWithEmail(
      context = context,
      email = "blade@example.com",
      password = "password123",
      scope = this,
      onAuthSuccess = {},
      onAuthError = { errMsg = it }
    )
    org.junit.Assert.assertEquals("Please connect to internet", errMsg)
  }
}
