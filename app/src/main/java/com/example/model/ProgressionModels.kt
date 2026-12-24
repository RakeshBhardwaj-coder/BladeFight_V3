package com.example.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

data class LevelState(
    val level: Int,
    val totalXp: Int,
    val currentLevelBaseXp: Int,
    val nextLevelBaseXp: Int,
    val xpIntoLevel: Int,
    val xpNeededForNext: Int,
    val xpRemaining: Int,
    val progressPct: Int
)

data class SwordUnlockCheck(
    val canUnlock: Boolean,
    val requiredAccountLevel: Int,
    val previousSword: SwordSkinDef?,
    val previousOwned: Boolean,
    val previousUpgraded: Boolean,
    val lockBadge: String,
    val message: String
)

data class CollectionBreakdown(
    val customizationCoins: Int,
    val skinCoins: Int,
    val mapCoins: Int,
    val charCoins: Int,
    val upgradeCoins: Int,
    val totalCollectionValue: Int,
    val totalItemsOwned: Int,
    val totalItemsMax: Int,
    val collectionPct: Int,
    val collectionBaselineXp: Int
)

data class CoinTransaction(
    val id: String,
    val type: String,
    val amount: Int,
    val balanceAfter: Int,
    val xpAwarded: Int,
    val itemKey: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class PlayerSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicMode: String = "game",
    val customMusicName: String = "",
    val customMusicUri: String = "",
    val onlyMySounds: Boolean = true,
    val masterVolume: Float = 1.0f,
    val musicVolume: Float = 0.42f,
    val sfxVolume: Float = 0.85f,
    val reducedParticles: Boolean = false,
    val orientationPref: String = "landscape",
    val vibrationEnabled: Boolean = true,
    val fixedJoystick: Boolean = false,
    val language: String = "English",
    val minimapOnLeft: Boolean = false,
    val minimapScale: Float = 1.0f,
    val hudInterfaceEnabled: Boolean = true,
    val arenaOverlayEnabled: Boolean = true
)

enum class DailyRewardKind {
    COINS,
    EXCLUSIVE_FACE,
    NEW_FACE,
    NEW_SWORD
}

data class DailyRewardDef(
    val day: Int,
    val title: String,
    val subtitle: String,
    val kind: DailyRewardKind,
    val coins: Int,
    val fallbackCoins: Int = coins,
    val exclusiveFaceIndex: Int? = null
)

data class DailyStreakStatus(
    val currentDay: Int,
    val canClaimToday: Boolean,
    val claimedDaysInCycle: Int,
    val streakBroken: Boolean
)

data class DailyClaimResult(
    val profile: PlayerProfile,
    val reward: DailyRewardDef,
    val coinsAwarded: Int,
    val unlockedFaceIndex: Int? = null,
    val unlockedSword: SwordSkinDef? = null,
    val summaryText: String
)

data class PlayerProfile(
    val uid: String = "local_${Random.nextInt(100000, 999999)}",
    val username: String = "Blade${Random.nextInt(100, 999)}",
    val customName: Boolean = false,
    val coins: Int = 200,
    val xp: Int = 0,
    val accountLevel: Int = 1,
    val collectionValue: Int = 0,
    val totalSpentCoins: Int = 0,
    val bestScore: Int = 0,
    val bestTime: Int = 0,
    val bestKills: Int = 0,
    val totalKills: Int = 0,
    val totalBossKills: Int = 0,
    val totalPvpKills: Int = 0,
    val maxBlades: Int = 2,
    val matchesPlayed: Int = 0,
    val selectedCharacter: String = "crimson_knight",
    val selectedSkin: String = "molten_edge",
    val selectedMap: String = "default_arena",
    val unlockedCharacters: Set<String> = setOf("crimson_knight"),
    val unlockedSkins: Set<String> = setOf("molten_edge"),
    val unlockedMaps: Set<String> = setOf("default_arena"),
    val selectedTileId: String = "purple_marble",
    val selectedCoinStyleId: String = "classic_gold",
    val selectedPropId: String = "none_props",
    val unlockedTiles: Set<String> = setOf("purple_marble", "teal_marble"),
    val unlockedCoinStyles: Set<String> = setOf("classic_gold"),
    val unlockedProps: Set<String> = setOf("none_props"),
    val unlockedFaces: Set<Int> = FaceCustomizerCatalog.STARTER_UNLOCKED_FACES,
    val unlockedEyes: Set<Int> = FaceCustomizerCatalog.STARTER_UNLOCKED_EYES,
    val unlockedEmojis: Set<Int> = FaceCustomizerCatalog.STARTER_UNLOCKED_EMOJIS,
    val unlockedTaunts: Set<String> = GameCatalog.TAUNT_OPTIONS.map { it.id }.toSet(),
    val unlockedAchievements: Set<String> = emptySet(),
    val newlyUnlockedAchievements: List<AchievementDef> = emptyList(),
    val adProgress: Map<String, Int> = emptyMap(),
    val rewardedWatchCount: Int = 0,
    val swordUpgrades: Map<String, Int> = emptyMap(),
    val shopUpgrades: Map<String, Int> = mapOf(
        "boots" to 0,
        "shield" to 0,
        "tempo" to 0,
        "magnet" to 0,
        "blades" to 0,
        "forge" to 0
    ),
    val customFace: CustomFaceConfig = CustomFaceConfig(),
    val deathMessage: String = DEFAULT_DEATH_MESSAGE,
    val email: String = "",
    val authProvider: String = "guest",
    val isLoggedIn: Boolean = false,
    val loginBonusClaimed: Boolean = false,
    val tutorialStep: Int = 0,
    val tutorialCompleted: Boolean = false,
    val dailyStreakDay: Int = 0,
    val lastDailyClaimEpochDay: Long = -1L,
    val settings: PlayerSettings = PlayerSettings(),
    val coinTransactions: List<CoinTransaction> = emptyList()
) {
    companion object {
        const val DEFAULT_DEATH_MESSAGE = "Too slow!"
        const val LOGIN_BONUS_COINS = 200
        const val TUTORIAL_PLAY_FIRST_MATCH = 0
        const val TUTORIAL_LOGIN = 1
        const val TUTORIAL_COLLECT_DAY1 = 2
        const val TUTORIAL_SELECT_ARENA = 3
        const val TUTORIAL_PLAY_READY = 4
    }
}

object ProgressionSystem {
    private val VALID_MAP_IDS = GameCatalog.ARENA_MAPS.map { it.id }.toSet()

    fun sanitizeUsername(raw: String?): String {
        val cleaned = raw.orEmpty()
            .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
            .trim()
            .take(16)
        return cleaned.ifEmpty { "Warrior" }
    }

    fun sanitizeDeathMessage(raw: String?): String {
        val cleaned = raw.orEmpty().trim().take(48)
        return cleaned.ifEmpty { PlayerProfile.DEFAULT_DEATH_MESSAGE }
    }

    fun getXpForNextLevelStep(level: Int): Int {
        val lv = level.coerceAtLeast(1)
        return 100 + (lv - 1) * 65
    }

    fun getTotalXpForLevel(level: Int): Int {
        val target = level.coerceAtLeast(1)
        var total = 0
        for (lv in 1 until target) {
            total += getXpForNextLevelStep(lv)
        }
        return total
    }

    fun computeLevelState(rawXp: Int): LevelState {
        val totalXp = rawXp.coerceAtLeast(0)
        var level = 1
        var remaining = totalXp
        var stepNeed = getXpForNextLevelStep(level)

        while (remaining >= stepNeed && level < 200) {
            remaining -= stepNeed
            level += 1
            stepNeed = getXpForNextLevelStep(level)
        }

        val currentBase = totalXp - remaining
        val nextBase = currentBase + stepNeed
        val pct = ((remaining.toFloat() / stepNeed.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

        return LevelState(
            level = level,
            totalXp = totalXp,
            currentLevelBaseXp = currentBase,
            nextLevelBaseXp = nextBase,
            xpIntoLevel = remaining,
            xpNeededForNext = stepNeed,
            xpRemaining = (stepNeed - remaining).coerceAtLeast(0),
            progressPct = pct
        )
    }

    fun computePurchaseProgressionXp(coinValue: Int): Int {
        if (coinValue <= 0) return 0
        return max(20, (coinValue * 0.45 + sqrt(coinValue.toDouble()) * 1.8).roundToInt())
    }

    fun computeAdUnlockProgressionXp(equivalentCoinCost: Int = 100): Int {
        val cost = equivalentCoinCost.coerceAtLeast(50)
        return max(25, (cost * 0.3).roundToInt())
    }

    fun nextRewardedCoinAmount(watchCount: Int): Int {
        return ((watchCount.coerceAtLeast(0) + 1) * 250).coerceAtMost(750)
    }

    fun swordUpgradeCost(currentLevel: Int): Int {
        return 250 + currentLevel.coerceAtLeast(0) * 350
    }

    val DAILY_REWARDS = listOf(
        DailyRewardDef(1, "+200 Coins", "Day 1 Bonus", DailyRewardKind.COINS, coins = 200),
        DailyRewardDef(2, "+300 Coins", "Keep It Up", DailyRewardKind.COINS, coins = 300),
        DailyRewardDef(3, "Timber Titan", "Day 3 Exclusive Face", DailyRewardKind.EXCLUSIVE_FACE, coins = 0, fallbackCoins = 400, exclusiveFaceIndex = 35),
        DailyRewardDef(4, "+450 Coins", "Mid-Week Surge", DailyRewardKind.COINS, coins = 450),
        DailyRewardDef(5, "Emerald Reptile", "Day 5 Exclusive Face", DailyRewardKind.EXCLUSIVE_FACE, coins = 0, fallbackCoins = 600, exclusiveFaceIndex = 36),
        DailyRewardDef(6, "+600 Coins", "Almost There", DailyRewardKind.COINS, coins = 600),
        DailyRewardDef(7, "White Lion Boss", "Day 7 Exclusive Face", DailyRewardKind.EXCLUSIVE_FACE, coins = 0, fallbackCoins = 1000, exclusiveFaceIndex = 37)
    )

    fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun getDailyStreakStatus(profile: PlayerProfile, epochDay: Long = currentEpochDay()): DailyStreakStatus {
        val lastDay = profile.lastDailyClaimEpochDay
        val streak = profile.dailyStreakDay.coerceIn(0, 7)
        if (lastDay < 0L || streak == 0) {
            return DailyStreakStatus(
                currentDay = 1,
                canClaimToday = true,
                claimedDaysInCycle = 0,
                streakBroken = false
            )
        }
        if (lastDay >= epochDay) {
            return DailyStreakStatus(
                currentDay = streak.coerceIn(1, 7),
                canClaimToday = false,
                claimedDaysInCycle = streak,
                streakBroken = false
            )
        }
        val gap = epochDay - lastDay
        if (gap > 1L || streak >= 7) {
            return DailyStreakStatus(
                currentDay = 1,
                canClaimToday = true,
                claimedDaysInCycle = 0,
                streakBroken = gap > 1L && streak in 1..6
            )
        }
        return DailyStreakStatus(
            currentDay = (streak + 1).coerceIn(1, 7),
            canClaimToday = true,
            claimedDaysInCycle = streak,
            streakBroken = false
        )
    }

    fun claimDailyReward(profile: PlayerProfile, epochDay: Long = currentEpochDay()): DailyClaimResult? {
        val status = getDailyStreakStatus(profile, epochDay)
        if (!status.canClaimToday) return null
        val rewardDef = DAILY_REWARDS.first { it.day == status.currentDay }

        var next = profile.copy(
            dailyStreakDay = status.currentDay,
            lastDailyClaimEpochDay = epochDay
        )
        var coinsAwarded = 0
        var unlockedFaceIdx: Int? = null
        var unlockedSword: SwordSkinDef? = null
        val summaryText: String

        when (rewardDef.kind) {
            DailyRewardKind.COINS -> {
                coinsAwarded = rewardDef.coins
                next = next.copy(coins = next.coins + coinsAwarded)
                summaryText = "Day ${rewardDef.day} Streak: +%,d Coins!".format(coinsAwarded)
            }
            DailyRewardKind.EXCLUSIVE_FACE -> {
                val targetFace = rewardDef.exclusiveFaceIndex ?: 35
                if (targetFace !in next.unlockedFaces) {
                    unlockedFaceIdx = targetFace
                    next = next.copy(
                        unlockedFaces = next.unlockedFaces + targetFace,
                        customFace = next.customFace.copy(
                            enabled = true,
                            faceIndex = targetFace,
                            faceTint = "none"
                        )
                    )
                    summaryText = "Day ${rewardDef.day} Streak: Unlocked Exclusive ${rewardDef.title}!"
                } else {
                    coinsAwarded = rewardDef.fallbackCoins
                    next = next.copy(coins = next.coins + coinsAwarded)
                    summaryText = "Day ${rewardDef.day} Streak: ${rewardDef.title} Owned (+$coinsAwarded Coins)!"
                }
            }
            DailyRewardKind.NEW_FACE -> {
                val nextFace = (0 until FaceCustomizerCatalog.FACE_SHEET_SPEC.count)
                    .firstOrNull { it !in next.unlockedFaces }
                if (nextFace != null) {
                    unlockedFaceIdx = nextFace
                    val faceName = FaceCustomizerCatalog.FACE_SHAPES_META.getOrNull(nextFace)?.name ?: "Style #$nextFace"
                    next = next.copy(
                        unlockedFaces = next.unlockedFaces + nextFace,
                        customFace = next.customFace.copy(
                            enabled = true,
                            faceIndex = nextFace,
                            faceTint = FaceCustomizerCatalog.detectTintForFaceIndex(nextFace)
                        )
                    )
                    summaryText = "Day ${rewardDef.day} Streak: Unlocked $faceName Face!"
                } else {
                    coinsAwarded = rewardDef.fallbackCoins
                    next = next.copy(coins = next.coins + coinsAwarded)
                    summaryText = "Day ${rewardDef.day} Streak: All Faces Owned (+$coinsAwarded Coins)!"
                }
            }
            DailyRewardKind.NEW_SWORD -> {
                val nextSword = GameCatalog.SWORD_SKINS.firstOrNull { it.id !in next.unlockedSkins }
                if (nextSword != null) {
                    unlockedSword = nextSword
                    next = next.copy(
                        unlockedSkins = next.unlockedSkins + nextSword.id,
                        selectedSkin = nextSword.id
                    )
                    summaryText = "Day ${rewardDef.day} Streak: Unlocked & Equipped ${nextSword.name}!"
                } else {
                    coinsAwarded = rewardDef.fallbackCoins
                    next = next.copy(coins = next.coins + coinsAwarded)
                    summaryText = "Day ${rewardDef.day} Streak: All Swords Owned (+$coinsAwarded Coins)!"
                }
            }
        }

        return DailyClaimResult(
            profile = next,
            reward = rewardDef,
            coinsAwarded = coinsAwarded,
            unlockedFaceIndex = unlockedFaceIdx,
            unlockedSword = unlockedSword,
            summaryText = summaryText
        )
    }

    fun requiredAccountLevelForSword(tier: Int): Int {
        return when (tier.coerceAtLeast(1)) {
            1 -> 1
            2 -> 2
            3 -> 3
            4 -> 5
            5 -> 7
            6 -> 10
            7 -> 12
            8 -> 15
            9 -> 18
            10 -> 20
            11 -> 23
            12 -> 25
            13 -> 28
            14 -> 30
            15 -> 33
            16 -> 36
            17 -> 40
            18 -> 43
            19 -> 46
            else -> 50
        }
    }

    fun checkSwordUnlockEligibility(profile: PlayerProfile, skin: SwordSkinDef): SwordUnlockCheck {
        val reqLv = requiredAccountLevelForSword(skin.tier)
        val alreadyOwned = skin.id in profile.unlockedSkins || skin.unlockCoins == 0
        val idx = GameCatalog.SWORD_SKINS.indexOfFirst { it.id == skin.id }
        if (alreadyOwned || idx <= 0) {
            return SwordUnlockCheck(
                canUnlock = true,
                requiredAccountLevel = reqLv,
                previousSword = null,
                previousOwned = true,
                previousUpgraded = true,
                lockBadge = "",
                message = ""
            )
        }
        val prev = GameCatalog.SWORD_SKINS[idx - 1]
        val prevOwned = prev.id in profile.unlockedSkins || prev.unlockCoins == 0
        val prevUpgraded = (profile.swordUpgrades[prev.id] ?: 0) >= 1
        return when {
            !prevOwned -> SwordUnlockCheck(
                canUnlock = false,
                requiredAccountLevel = reqLv,
                previousSword = prev,
                previousOwned = false,
                previousUpgraded = prevUpgraded,
                lockBadge = "GET T${prev.tier}",
                message = "Unlock ${prev.name} first — swords unlock one by one!"
            )
            !prevUpgraded -> SwordUnlockCheck(
                canUnlock = false,
                requiredAccountLevel = reqLv,
                previousSword = prev,
                previousOwned = true,
                previousUpgraded = false,
                lockBadge = "UPG T${prev.tier}",
                message = "Upgrade ${prev.name} to LV.2 first to unlock ${skin.name}!"
            )
            profile.accountLevel < reqLv -> SwordUnlockCheck(
                canUnlock = false,
                requiredAccountLevel = reqLv,
                previousSword = prev,
                previousOwned = true,
                previousUpgraded = true,
                lockBadge = "LV $reqLv",
                message = "Level $reqLv required for ${skin.name}! You're LV.${profile.accountLevel} — fight or upgrade blades!"
            )
            else -> SwordUnlockCheck(
                canUnlock = true,
                requiredAccountLevel = reqLv,
                previousSword = prev,
                previousOwned = true,
                previousUpgraded = true,
                lockBadge = "",
                message = ""
            )
        }
    }

    fun advanceExactlyOneLevel(profile: PlayerProfile): PlayerProfile {
        val nextLv = (profile.accountLevel.coerceAtLeast(1) + 1).coerceAtMost(200)
        return profile.copy(
            accountLevel = nextLv,
            xp = getTotalXpForLevel(nextLv)
        )
    }

    fun computeTotalCustomizationValue(profile: PlayerProfile): Int {
        val faceTotal = profile.unlockedFaces
            .filter { it !in FaceCustomizerCatalog.STARTER_UNLOCKED_FACES }
            .sumOf { FaceCustomizerCatalog.getFaceCoinPrice(it) }
        val eyeTotal = profile.unlockedEyes
            .filter { it !in FaceCustomizerCatalog.STARTER_UNLOCKED_EYES }
            .sumOf { FaceCustomizerCatalog.getEyeCoinPrice(it) }
        val emojiTotal = profile.unlockedEmojis
            .filter { it !in FaceCustomizerCatalog.STARTER_UNLOCKED_EMOJIS }
            .sumOf { FaceCustomizerCatalog.getEmojiCoinPrice(it) }
        return faceTotal + eyeTotal + emojiTotal
    }

    fun computeCollectionBreakdown(profile: PlayerProfile): CollectionBreakdown {
        val customizationCoins = computeTotalCustomizationValue(profile)
        val skinCoins = GameCatalog.SWORD_SKINS.sumOf { skin ->
            if (skin.unlockCoins > 0 && skin.id in profile.unlockedSkins) skin.unlockCoins else 0
        }
        val mapCoins = GameCatalog.ARENA_MAPS.sumOf { map ->
            if (map.unlockCoins > 0 && map.id in profile.unlockedMaps) map.unlockCoins else 0
        }
        val charCoins = GameCatalog.CHARACTERS.sumOf { ch ->
            if (ch.unlockCoins > 0 && ch.id in profile.unlockedCharacters) ch.unlockCoins else 0
        }
        var upgradeCoins = 0
        for (upg in GameCatalog.SHOP_UPGRADES) {
            val lv = (profile.shopUpgrades[upg.id] ?: 0).coerceIn(0, upg.maxLevel)
            for (i in 0 until lv) {
                upgradeCoins += upg.coinCosts.getOrElse(i) { 0 }
            }
        }
        val totalCollectionValue = customizationCoins + skinCoins + mapCoins + charCoins + upgradeCoins
        val ownedFaces = (FaceCustomizerCatalog.STARTER_UNLOCKED_FACES + profile.unlockedFaces).size
        val ownedEyes = (FaceCustomizerCatalog.STARTER_UNLOCKED_EYES + profile.unlockedEyes).size
        val ownedEmojis = (FaceCustomizerCatalog.STARTER_UNLOCKED_EMOJIS + profile.unlockedEmojis).size
        val totalItemsMax = FaceCustomizerCatalog.FACE_SHEET_SPEC.count +
            FaceCustomizerCatalog.EYE_SHEET_SPEC.count +
            FaceCustomizerCatalog.MOUTH_SHEET_SPEC.count +
            GameCatalog.SWORD_SKINS.size +
            GameCatalog.ARENA_MAPS.size +
            GameCatalog.CHARACTERS.size
        val totalItemsOwned = ownedFaces + ownedEyes + ownedEmojis +
            max(1, profile.unlockedSkins.size) +
            max(1, profile.unlockedMaps.size) +
            max(1, profile.unlockedCharacters.size)

        return CollectionBreakdown(
            customizationCoins = customizationCoins,
            skinCoins = skinCoins,
            mapCoins = mapCoins,
            charCoins = charCoins,
            upgradeCoins = upgradeCoins,
            totalCollectionValue = totalCollectionValue,
            totalItemsOwned = totalItemsOwned,
            totalItemsMax = totalItemsMax,
            collectionPct = min(100, ((totalItemsOwned.toFloat() / totalItemsMax.toFloat()) * 100f).roundToInt()),
            collectionBaselineXp = (totalCollectionValue * 0.38).roundToInt()
        )
    }

    fun checkScoreUnlocks(profile: PlayerProfile): PlayerProfile {
        val nextChars = profile.unlockedCharacters.toMutableSet().apply {
            add("crimson_knight")
            for (ch in GameCatalog.CHARACTERS) {
                if (ch.unlockScore > 0 && profile.bestScore >= ch.unlockScore) add(ch.id)
            }
        }
        val nextSkins = profile.unlockedSkins.toMutableSet().apply {
            add("molten_edge")
            for (skin in GameCatalog.SWORD_SKINS) {
                if (skin.unlockScore > 0 && profile.bestScore >= skin.unlockScore) add(skin.id)
            }
        }
        val nextMaps = profile.unlockedMaps.filter { it in VALID_MAP_IDS }.toMutableSet().apply {
            add("default_arena")
        }

        val prelim = profile.copy(
            unlockedCharacters = nextChars,
            unlockedSkins = nextSkins,
            unlockedMaps = nextMaps
        )

        val lockedLv = profile.accountLevel.coerceIn(1, 200)
        val breakdown = computeCollectionBreakdown(prelim)
        val colValue = max(breakdown.totalCollectionValue, profile.collectionValue)
        var xp = max(profile.xp, getTotalXpForLevel(lockedLv))
        var level = max(lockedLv, computeLevelState(xp).level)

        val nextAch = profile.unlockedAchievements.toMutableSet()
        val newlyUnlocked = mutableListOf<AchievementDef>()
        var bonusCoins = 0
        var bonusXp = 0

        val evalProfile = prelim.copy(collectionValue = colValue, xp = xp, accountLevel = level)
        for (ach in GameCatalog.PROGRESSION_ACHIEVEMENTS) {
            val metricVal = when (ach.metric) {
                "bestKills" -> evalProfile.bestKills
                "maxBlades" -> evalProfile.maxBlades
                "totalBossKills" -> evalProfile.totalBossKills
                "bestTime" -> evalProfile.bestTime
                "bestScore" -> evalProfile.bestScore
                "totalPvpKills" -> evalProfile.totalPvpKills
                "collectionValue" -> evalProfile.collectionValue
                "accountLevel" -> evalProfile.accountLevel
                else -> 0
            }
            if (metricVal >= ach.target && ach.id !in nextAch) {
                nextAch.add(ach.id)
                bonusCoins += ach.rewardCoins
                bonusXp += ach.rewardXp
                newlyUnlocked.add(ach)
            }
        }

        xp = max(0, xp + bonusXp).coerceAtLeast(getTotalXpForLevel(lockedLv))
        level = max(lockedLv, computeLevelState(xp).level)

        val preAutoEquip = evalProfile.copy(
            coins = max(0, profile.coins + bonusCoins),
            xp = xp,
            accountLevel = level,
            unlockedAchievements = nextAch,
            newlyUnlockedAchievements = newlyUnlocked
        )
        return autoUnlockAndEquipSwordsForLevel(preAutoEquip).first
    }

    fun autoUnlockAndEquipSwordsForLevel(profile: PlayerProfile): Pair<PlayerProfile, SwordSkinDef?> {
        val level = profile.accountLevel.coerceAtLeast(1)
        val nextUnlocked = profile.unlockedSkins.toMutableSet()
        var newlyUnlockedTop: SwordSkinDef? = null
        for (skin in GameCatalog.SWORD_SKINS) {
            val reqLv = requiredAccountLevelForSword(skin.tier)
            if (level >= reqLv && skin.id !in nextUnlocked) {
                nextUnlocked.add(skin.id)
                if (newlyUnlockedTop == null || skin.tier > newlyUnlockedTop.tier) {
                    newlyUnlockedTop = skin
                }
            }
        }
        val nextSelected = newlyUnlockedTop?.id ?: profile.selectedSkin
        return profile.copy(
            unlockedSkins = nextUnlocked,
            selectedSkin = nextSelected
        ) to newlyUnlockedTop
    }

    fun normalizeAndReconcileProfile(raw: PlayerProfile): PlayerProfile {
        val equippedFaceAllowed = raw.customFace.enabled &&
            (!FaceCustomizerCatalog.isExclusiveFace(raw.customFace.faceIndex) || raw.customFace.faceIndex in raw.unlockedFaces)
        val faces = (FaceCustomizerCatalog.STARTER_UNLOCKED_FACES + raw.unlockedFaces +
            if (equippedFaceAllowed) setOf(raw.customFace.faceIndex) else emptySet())
        val eyes = (FaceCustomizerCatalog.STARTER_UNLOCKED_EYES + raw.unlockedEyes +
            if (raw.customFace.enabled) setOf(raw.customFace.eyeIndex) else emptySet())
        val emojis = (FaceCustomizerCatalog.STARTER_UNLOCKED_EMOJIS + raw.unlockedEmojis +
            if (raw.customFace.enabled) setOf(raw.customFace.mouthIndex) else emptySet())

        val normalized = raw.copy(
            username = sanitizeUsername(raw.username),
            coins = raw.coins.coerceAtLeast(0),
            xp = raw.xp.coerceAtLeast(0),
            maxBlades = raw.maxBlades.coerceAtLeast(2),
            selectedMap = if (raw.selectedMap in VALID_MAP_IDS) raw.selectedMap else "default_arena",
            selectedTileId = if (raw.selectedTileId in WorkshopDecorCatalog.VALID_TILE_IDS) raw.selectedTileId else "purple_marble",
            selectedCoinStyleId = if (raw.selectedCoinStyleId in WorkshopDecorCatalog.VALID_COIN_IDS) raw.selectedCoinStyleId else "classic_gold",
            selectedPropId = if (raw.selectedPropId in WorkshopDecorCatalog.VALID_PROP_IDS) raw.selectedPropId else "none_props",
            unlockedTiles = raw.unlockedTiles.filter { it in WorkshopDecorCatalog.VALID_TILE_IDS }.toSet() + setOf("purple_marble", "teal_marble"),
            unlockedCoinStyles = raw.unlockedCoinStyles + "classic_gold",
            unlockedProps = raw.unlockedProps + "none_props",
            unlockedFaces = faces,
            unlockedEyes = eyes,
            unlockedEmojis = emojis,
            unlockedTaunts = raw.unlockedTaunts + GameCatalog.TAUNT_OPTIONS.map { it.id }.toSet(),
            deathMessage = sanitizeDeathMessage(raw.deathMessage),
            coinTransactions = raw.coinTransactions.take(60)
        )
        return checkScoreUnlocks(normalized)
    }

    fun applyMatchRewards(profile: PlayerProfile, summary: MatchSummary): PlayerProfile {
        val prevLocked = profile.accountLevel.coerceIn(1, 200)
        val updated = profile.copy(
            matchesPlayed = profile.matchesPlayed + 1,
            coins = profile.coins + summary.coinsEarned.coerceAtLeast(0),
            xp = max(profile.xp + summary.xpEarned.coerceAtLeast(0), getTotalXpForLevel(prevLocked)),
            bestScore = max(profile.bestScore, summary.score),
            bestTime = max(profile.bestTime, summary.survivalTime.toInt()),
            bestKills = max(profile.bestKills, summary.kills),
            totalKills = profile.totalKills + summary.kills,
            totalBossKills = profile.totalBossKills + summary.bossKills,
            totalPvpKills = profile.totalPvpKills + summary.pvpKills,
            maxBlades = max(profile.maxBlades, summary.maxBlades)
        )
        return checkScoreUnlocks(updated)
    }
}
