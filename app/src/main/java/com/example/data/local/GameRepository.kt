package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "bladefight_profile_prefs")

class GameRepository(private val context: Context) {
    private val dao = AppDatabase.getInstance(context).gameDao()
    private val profileKey = stringPreferencesKey("player_profile_json_v1")
    private val profileMutex = Mutex()

    val leaderboardFlow: Flow<List<LeaderboardEntryEntity>> = dao.observeLeaderboard()
    val transactionsFlow: Flow<List<CoinTransactionEntity>> = dao.observeTransactions()

    private suspend fun readLatestProfileInternal(): PlayerProfile {
        val prefs = context.dataStore.data.first()
        val rawJson = prefs[profileKey]
        val loaded = if (!rawJson.isNullOrBlank()) {
            decodeProfileJson(rawJson)
        } else {
            PlayerProfile()
        }
        return ProgressionSystem.normalizeAndReconcileProfile(loaded)
    }

    suspend fun loadProfile(): PlayerProfile = withContext(Dispatchers.IO) {
        profileMutex.withLock {
            val reconciled = readLatestProfileInternal()
            saveProfileInternal(reconciled)
            reconciled
        }
    }

    suspend fun saveProfile(profile: PlayerProfile): PlayerProfile = withContext(Dispatchers.IO) {
        profileMutex.withLock {
            val reconciled = ProgressionSystem.normalizeAndReconcileProfile(profile)
            saveProfileInternal(reconciled)
            reconciled
        }
    }

    private suspend fun saveProfileInternal(profile: PlayerProfile) {
        val json = encodeProfileJson(profile)
        context.dataStore.edit { prefs ->
            prefs[profileKey] = json
        }
    }

    suspend fun recordMatchResult(
        current: PlayerProfile,
        summary: MatchSummary
    ): PlayerProfile = withContext(Dispatchers.IO) {
        profileMutex.withLock {
            val latest = readLatestProfileInternal()
            val merged = latest.copy(
                tutorialStep = maxOf(latest.tutorialStep, current.tutorialStep),
                tutorialCompleted = latest.tutorialCompleted || current.tutorialCompleted
            )
            val safeCoins = summary.coinsEarned.coerceIn(0, 2500)
            val safeSummary = summary.copy(coinsEarned = safeCoins)
            val next = ProgressionSystem.applyMatchRewards(merged, safeSummary)
            dao.insertLeaderboardEntry(
                LeaderboardEntryEntity(
                    playerName = next.username,
                    score = safeSummary.score,
                    kills = safeSummary.kills,
                    survivalSeconds = safeSummary.survivalTime.toInt(),
                    accountLevel = next.accountLevel,
                    isLocalPlayer = true
                )
            )
            if (safeSummary.coinsEarned > 0 || safeSummary.xpEarned > 0) {
                dao.insertTransaction(
                    CoinTransactionEntity(
                        id = "match_${System.currentTimeMillis()}_${(100..999).random()}",
                        type = "match_reward",
                        amount = safeSummary.coinsEarned,
                        balanceAfter = next.coins,
                        xpAwarded = safeSummary.xpEarned,
                        itemKey = "arena_match",
                        description = "${safeSummary.kills} Kills · Score ${safeSummary.score}"
                    )
                )
            }
            saveProfileInternal(next)
            next
        }
    }

    suspend fun recordCoinReward(
        current: PlayerProfile,
        coinsDelta: Int,
        xpDelta: Int,
        itemKey: String,
        description: String,
        type: String = "reward",
        strictSingleLevelUp: Boolean = false
    ): PlayerProfile = withContext(Dispatchers.IO) {
        profileMutex.withLock {
            val latest = readLatestProfileInternal()
            // Reject negative coin spends if the latest persisted balance is insufficient
            if (coinsDelta < 0 && latest.coins + coinsDelta < 0) {
                return@withLock latest
            }
            // Guard against claiming daily streak more than once for the same epoch day
            if (type == "daily_streak" && current.lastDailyClaimEpochDay >= 0L &&
                latest.lastDailyClaimEpochDay >= current.lastDailyClaimEpochDay
            ) {
                return@withLock latest
            }
            // Guard against duplicate login bonus claims
            if (type == "login_bonus" && latest.loginBonusClaimed) {
                return@withLock latest
            }
            val safeCoinsDelta = if (coinsDelta > 0) coinsDelta.coerceAtMost(2500) else coinsDelta
            val merged = latest.copy(
                uid = current.uid.ifBlank { latest.uid },
                username = current.username.ifBlank { latest.username },
                customName = latest.customName || current.customName,
                email = current.email.ifBlank { latest.email },
                authProvider = if (current.isLoggedIn) current.authProvider else latest.authProvider,
                isLoggedIn = latest.isLoggedIn || current.isLoggedIn,
                loginBonusClaimed = latest.loginBonusClaimed || current.loginBonusClaimed,
                selectedCharacter = current.selectedCharacter,
                selectedSkin = current.selectedSkin,
                selectedMap = current.selectedMap,
                selectedTileId = current.selectedTileId,
                selectedCoinStyleId = current.selectedCoinStyleId,
                selectedPropId = current.selectedPropId,
                customFace = current.customFace,
                deathMessage = current.deathMessage,
                unlockedCharacters = latest.unlockedCharacters + current.unlockedCharacters,
                unlockedSkins = latest.unlockedSkins + current.unlockedSkins,
                unlockedMaps = latest.unlockedMaps + current.unlockedMaps,
                unlockedTiles = latest.unlockedTiles + current.unlockedTiles,
                unlockedCoinStyles = latest.unlockedCoinStyles + current.unlockedCoinStyles,
                unlockedProps = latest.unlockedProps + current.unlockedProps,
                unlockedFaces = latest.unlockedFaces + current.unlockedFaces,
                unlockedEyes = latest.unlockedEyes + current.unlockedEyes,
                unlockedEmojis = latest.unlockedEmojis + current.unlockedEmojis,
                unlockedTaunts = latest.unlockedTaunts + current.unlockedTaunts,
                unlockedAchievements = latest.unlockedAchievements + current.unlockedAchievements,
                adProgress = latest.adProgress + current.adProgress.filter { (k, v) -> v >= (latest.adProgress[k] ?: 0) },
                swordUpgrades = latest.swordUpgrades + current.swordUpgrades.filter { (k, v) -> v >= (latest.swordUpgrades[k] ?: 0) },
                shopUpgrades = latest.shopUpgrades + current.shopUpgrades.filter { (k, v) -> v >= (latest.shopUpgrades[k] ?: 0) },
                tutorialStep = maxOf(latest.tutorialStep, current.tutorialStep),
                tutorialCompleted = latest.tutorialCompleted || current.tutorialCompleted,
                dailyStreakDay = if (type == "daily_streak") current.dailyStreakDay else latest.dailyStreakDay,
                lastDailyClaimEpochDay = if (type == "daily_streak") {
                    maxOf(latest.lastDailyClaimEpochDay, current.lastDailyClaimEpochDay)
                } else {
                    latest.lastDailyClaimEpochDay
                },
                settings = current.settings
            )
            val baseNext = if (strictSingleLevelUp) {
                ProgressionSystem.advanceExactlyOneLevel(
                    merged.copy(
                        coins = (latest.coins + safeCoinsDelta).coerceAtLeast(0),
                        totalSpentCoins = if (safeCoinsDelta < 0) latest.totalSpentCoins + (-safeCoinsDelta) else latest.totalSpentCoins
                    )
                )
            } else {
                val prevLocked = latest.accountLevel.coerceIn(1, 200)
                merged.copy(
                    coins = (latest.coins + safeCoinsDelta).coerceAtLeast(0),
                    xp = (latest.xp + xpDelta.coerceAtLeast(0)).coerceAtLeast(ProgressionSystem.getTotalXpForLevel(prevLocked)),
                    totalSpentCoins = if (safeCoinsDelta < 0) latest.totalSpentCoins + (-safeCoinsDelta) else latest.totalSpentCoins
                )
            }
            val next = ProgressionSystem.checkScoreUnlocks(baseNext)
            dao.insertTransaction(
                CoinTransactionEntity(
                    id = "tx_${System.currentTimeMillis()}_${(100..999).random()}",
                    type = type,
                    amount = safeCoinsDelta,
                    balanceAfter = next.coins,
                    xpAwarded = xpDelta.coerceAtLeast(0),
                    itemKey = itemKey,
                    description = description
                )
            )
            saveProfileInternal(next)
            next
        }
    }

    private fun encodeProfileJson(p: PlayerProfile): String {
        val obj = JSONObject()
        obj.put("uid", p.uid)
        obj.put("username", p.username)
        obj.put("customName", p.customName)
        obj.put("coins", p.coins)
        obj.put("xp", p.xp)
        obj.put("accountLevel", p.accountLevel)
        obj.put("collectionValue", p.collectionValue)
        obj.put("totalSpentCoins", p.totalSpentCoins)
        obj.put("bestScore", p.bestScore)
        obj.put("bestTime", p.bestTime)
        obj.put("bestKills", p.bestKills)
        obj.put("totalKills", p.totalKills)
        obj.put("totalBossKills", p.totalBossKills)
        obj.put("totalPvpKills", p.totalPvpKills)
        obj.put("maxBlades", p.maxBlades)
        obj.put("matchesPlayed", p.matchesPlayed)
        obj.put("selectedCharacter", p.selectedCharacter)
        obj.put("selectedSkin", p.selectedSkin)
        obj.put("selectedMap", p.selectedMap)
        obj.put("selectedTileId", p.selectedTileId)
        obj.put("selectedCoinStyleId", p.selectedCoinStyleId)
        obj.put("selectedPropId", p.selectedPropId)
        obj.put("deathMessage", p.deathMessage)
        obj.put("bubbleArenaMigrated", true)
        obj.put("tealMarbleMigrated", true)
        obj.put("purpleMarbleMigrated", true)

        obj.put("unlockedCharacters", JSONArray(p.unlockedCharacters.toList()))
        obj.put("unlockedSkins", JSONArray(p.unlockedSkins.toList()))
        obj.put("unlockedMaps", JSONArray(p.unlockedMaps.toList()))
        obj.put("unlockedTiles", JSONArray(p.unlockedTiles.toList()))
        obj.put("unlockedCoinStyles", JSONArray(p.unlockedCoinStyles.toList()))
        obj.put("unlockedProps", JSONArray(p.unlockedProps.toList()))
        obj.put("unlockedFaces", JSONArray(p.unlockedFaces.toList()))
        obj.put("unlockedEyes", JSONArray(p.unlockedEyes.toList()))
        obj.put("unlockedEmojis", JSONArray(p.unlockedEmojis.toList()))
        obj.put("unlockedTaunts", JSONArray(p.unlockedTaunts.toList()))
        obj.put("unlockedAchievements", JSONArray(p.unlockedAchievements.toList()))

        obj.put("rewardedWatchCount", 0)
        obj.put("email", p.email)
        obj.put("authProvider", p.authProvider)
        obj.put("isLoggedIn", p.isLoggedIn)
        obj.put("loginBonusClaimed", p.loginBonusClaimed)
        obj.put("tutorialStep", p.tutorialStep)
        obj.put("tutorialCompleted", p.tutorialCompleted)
        obj.put("dailyStreakDay", p.dailyStreakDay)
        obj.put("lastDailyClaimEpochDay", p.lastDailyClaimEpochDay)

        val adObj = JSONObject()
        p.adProgress.forEach { (k, v) -> adObj.put(k, v) }
        obj.put("adProgress", adObj)

        val swordUpgObj = JSONObject()
        p.swordUpgrades.forEach { (k, v) -> swordUpgObj.put(k, v) }
        obj.put("swordUpgrades", swordUpgObj)

        val upgObj = JSONObject()
        p.shopUpgrades.forEach { (k, v) -> upgObj.put(k, v) }
        obj.put("shopUpgrades", upgObj)

        val cfObj = JSONObject().apply {
            put("enabled", p.customFace.enabled)
            put("faceIndex", p.customFace.faceIndex)
            put("eyeIndex", p.customFace.eyeIndex)
            put("mouthIndex", p.customFace.mouthIndex)
            put("eyeScale", p.customFace.eyeScale.toDouble())
            put("eyeY", p.customFace.eyeY.toDouble())
            put("mouthScale", p.customFace.mouthScale.toDouble())
            put("mouthY", p.customFace.mouthY.toDouble())
            put("faceTint", p.customFace.faceTint)
        }
        obj.put("customFace", cfObj)

        val sObj = JSONObject().apply {
            put("musicEnabled", p.settings.musicEnabled)
            put("sfxEnabled", p.settings.sfxEnabled)
            put("musicMode", p.settings.musicMode)
            put("customMusicName", p.settings.customMusicName)
            put("customMusicUri", p.settings.customMusicUri)
            put("onlyMySounds", p.settings.onlyMySounds)
            put("masterVolume", p.settings.masterVolume.toDouble())
            put("musicVolume", p.settings.musicVolume.toDouble())
            put("sfxVolume", p.settings.sfxVolume.toDouble())
            put("reducedParticles", p.settings.reducedParticles)
            put("orientationPref", p.settings.orientationPref)
            put("vibrationEnabled", p.settings.vibrationEnabled)
            put("fixedJoystick", p.settings.fixedJoystick)
            put("language", p.settings.language)
            put("minimapOnLeft", p.settings.minimapOnLeft)
            put("minimapScale", p.settings.minimapScale.toDouble())
            put("hudInterfaceEnabled", p.settings.hudInterfaceEnabled)
            put("arenaOverlayEnabled", p.settings.arenaOverlayEnabled)
        }
        obj.put("settings", sObj)
        return obj.toString()
    }

    private fun decodeProfileJson(raw: String): PlayerProfile {
        return try {
            val o = JSONObject(raw)
            fun strSet(key: String, default: Set<String>): Set<String> {
                val arr = o.optJSONArray(key) ?: return default
                return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
            }
            fun intSet(key: String, default: Set<Int>): Set<Int> {
                val arr = o.optJSONArray(key) ?: return default
                return (0 until arr.length()).map { arr.optInt(it) }.toSet()
            }
            val adMap = mutableMapOf<String, Int>()
            o.optJSONObject("adProgress")?.let { ao ->
                ao.keys().forEach { k -> adMap[k] = ao.optInt(k, 0) }
            }
            val swordUpgMap = mutableMapOf<String, Int>()
            o.optJSONObject("swordUpgrades")?.let { suo ->
                suo.keys().forEach { k -> swordUpgMap[k] = suo.optInt(k, 0) }
            }
            val upgMap = mutableMapOf("forge" to 0, "blades" to 0, "boots" to 0, "crit" to 0)
            o.optJSONObject("shopUpgrades")?.let { uo ->
                uo.keys().forEach { k -> upgMap[k] = uo.optInt(k, 0) }
            }
            val cf = o.optJSONObject("customFace")
            val customFace = if (cf != null) {
                CustomFaceConfig(
                    enabled = cf.optBoolean("enabled", false),
                    faceIndex = cf.optInt("faceIndex", 0),
                    eyeIndex = cf.optInt("eyeIndex", 11),
                    mouthIndex = cf.optInt("mouthIndex", 0),
                    eyeScale = cf.optDouble("eyeScale", 1.0).toFloat(),
                    eyeY = cf.optDouble("eyeY", 0.0).toFloat(),
                    mouthScale = cf.optDouble("mouthScale", 1.0).toFloat(),
                    mouthY = cf.optDouble("mouthY", 0.0).toFloat(),
                    faceTint = cf.optString("faceTint", "none")
                )
            } else CustomFaceConfig()

            val so = o.optJSONObject("settings")
            val settings = if (so != null) {
                PlayerSettings(
                    musicEnabled = so.optBoolean("musicEnabled", true),
                    sfxEnabled = so.optBoolean("sfxEnabled", true),
                    musicMode = so.optString("musicMode", "game"),
                    customMusicName = so.optString("customMusicName", ""),
                    customMusicUri = so.optString("customMusicUri", ""),
                    onlyMySounds = so.optBoolean("onlyMySounds", true),
                    masterVolume = so.optDouble("masterVolume", 1.0).toFloat(),
                    musicVolume = so.optDouble("musicVolume", 0.42).toFloat(),
                    sfxVolume = so.optDouble("sfxVolume", 0.85).toFloat(),
                    reducedParticles = so.optBoolean("reducedParticles", false),
                    orientationPref = so.optString("orientationPref", "landscape").let { if (it == "portrait") "portrait" else "landscape" },
                    vibrationEnabled = so.optBoolean("vibrationEnabled", true),
                    fixedJoystick = so.optBoolean("fixedJoystick", false),
                    language = so.optString("language", "English").ifBlank { "English" },
                    minimapOnLeft = so.optBoolean("minimapOnLeft", false),
                    minimapScale = so.optDouble("minimapScale", 1.0).toFloat().coerceIn(1.0f, 1.5f),
                    hudInterfaceEnabled = so.optBoolean("hudInterfaceEnabled", true),
                    arenaOverlayEnabled = so.optBoolean("arenaOverlayEnabled", true)
                )
            } else PlayerSettings()

            val rawSelectedTile = o.optString("selectedTileId", "purple_marble")
            val migratedToPurple = o.optBoolean("purpleMarbleMigrated", false)
            val resolvedTileId = if (!migratedToPurple || rawSelectedTile !in WorkshopDecorCatalog.VALID_TILE_IDS) {
                "purple_marble"
            } else {
                rawSelectedTile
            }
            val matchesPlayed = o.optInt("matchesPlayed", 0)
            PlayerProfile(
                uid = o.optString("uid", "local_${(100000..999999).random()}"),
                username = o.optString("username", "Warrior"),
                customName = o.optBoolean("customName", false),
                coins = o.optInt("coins", 200),
                xp = o.optInt("xp", 0),
                accountLevel = o.optInt("accountLevel", 1),
                collectionValue = o.optInt("collectionValue", 0),
                totalSpentCoins = o.optInt("totalSpentCoins", 0),
                bestScore = o.optInt("bestScore", 0),
                bestTime = o.optInt("bestTime", 0),
                bestKills = o.optInt("bestKills", 0),
                totalKills = o.optInt("totalKills", 0),
                totalBossKills = o.optInt("totalBossKills", 0),
                totalPvpKills = o.optInt("totalPvpKills", 0),
                maxBlades = o.optInt("maxBlades", 2),
                matchesPlayed = matchesPlayed,
                selectedCharacter = o.optString("selectedCharacter", "crimson_knight"),
                selectedSkin = o.optString("selectedSkin", "molten_edge"),
                selectedMap = o.optString("selectedMap", "default_arena"),
                selectedTileId = resolvedTileId,
                selectedCoinStyleId = o.optString("selectedCoinStyleId", "classic_gold"),
                selectedPropId = o.optString("selectedPropId", "none_props"),
                unlockedCharacters = strSet("unlockedCharacters", setOf("crimson_knight")),
                unlockedSkins = strSet("unlockedSkins", setOf("molten_edge")),
                unlockedMaps = strSet("unlockedMaps", setOf("default_arena")),
                unlockedTiles = strSet("unlockedTiles", setOf("purple_marble", "teal_marble")),
                unlockedCoinStyles = strSet("unlockedCoinStyles", setOf("classic_gold")),
                unlockedProps = strSet("unlockedProps", setOf("none_props")),
                unlockedFaces = intSet("unlockedFaces", FaceCustomizerCatalog.STARTER_UNLOCKED_FACES),
                unlockedEyes = intSet("unlockedEyes", FaceCustomizerCatalog.STARTER_UNLOCKED_EYES),
                unlockedEmojis = intSet("unlockedEmojis", FaceCustomizerCatalog.STARTER_UNLOCKED_EMOJIS),
                unlockedTaunts = strSet("unlockedTaunts", GameCatalog.TAUNT_OPTIONS.map { it.id }.toSet()),
                unlockedAchievements = strSet("unlockedAchievements", emptySet()),
                adProgress = adMap,
                rewardedWatchCount = 0,
                swordUpgrades = swordUpgMap,
                shopUpgrades = upgMap,
                customFace = customFace,
                deathMessage = o.optString("deathMessage", PlayerProfile.DEFAULT_DEATH_MESSAGE),
                email = o.optString("email", ""),
                authProvider = o.optString("authProvider", if (o.optBoolean("isLoggedIn", false)) "google" else "guest"),
                isLoggedIn = o.optBoolean("isLoggedIn", false),
                loginBonusClaimed = o.optBoolean("loginBonusClaimed", false),
                tutorialStep = o.optInt("tutorialStep", if (matchesPlayed > 0) PlayerProfile.TUTORIAL_PLAY_READY else 0),
                tutorialCompleted = o.optBoolean("tutorialCompleted", matchesPlayed > 0),
                dailyStreakDay = o.optInt("dailyStreakDay", 0),
                lastDailyClaimEpochDay = o.optLong("lastDailyClaimEpochDay", -1L),
                settings = settings
            )
        } catch (_: Throwable) {
            PlayerProfile()
        }
    }
}
