package com.example.model

import kotlin.math.min

object GameConstants {
    const val INFINITE_ARENA = true
    const val ARENA_RADIUS = 4200f
    const val RADAR_RANGE = 2200f
    const val PICKUP_SPAWN_RADIUS = 1900f
    const val ENTITY_DESPAWN_RADIUS = 2900f
    const val BOT_RECENTER_RADIUS = 2400f
    const val MAX_ROOM_PARTICIPANTS = 10
    const val MATCH_DURATION_SECONDS = 480f
    const val ZONE_SHRINK_AT_REMAINING_SECONDS = 240f
    const val FINAL_SHOWDOWN_REMAINING_SECONDS = 120f
    const val SHARE_BASE_URL = "https://bladefight-io.web.app"
    const val PRIVACY_POLICY_URL = "https://gamezonedabhara.web.app/bladefight-privacy-policy.html"
    const val TERMS_URL = "https://gamezonedabhara.web.app/bladefight-terms.html"
    const val MATCHMAKING_HTTP_BASE = "https://bladefight-server.onrender.com"
}

data class ArenaMapDef(
    val id: String,
    val name: String,
    val theme: String,
    val bgPrimary: Long,
    val bgSecondary: Long,
    val tileLine: Long,
    val accentHex: Long,
    val glowHex: Long,
    val groundColor: Long,
    val borderColor: Long,
    val assetFile: String,
    val unlockCoins: Int,
    val unlockAds: Int
)

data class CharacterBonuses(
    val maxHp: Int,
    val speed: Float,
    val damageMult: Float,
    val startingSwords: Int,
    val critChance: Float
)

data class CharacterDef(
    val id: String,
    val name: String,
    val iconKey: String,
    val colorTheme: String,
    val portraitAsset: String?,
    val primaryColor: Long,
    val secondaryColor: Long,
    val visorColor: Long,
    val unlockScore: Int,
    val unlockCoins: Int,
    val unlockAds: Int,
    val bonuses: CharacterBonuses
)

data class VfxTheme(
    val id: String,
    val primaryHex: Long,
    val brightHex: Long,
    val deepHex: Long,
    val nitroStyle: String,
    val shieldStyle: String
)

data class SwordBonuses(
    val damageMult: Float,
    val sizeMult: Float,
    val rangeBonus: Float,
    val spinBonus: Float,
    val critBonus: Float
)

data class SwordSkinDef(
    val id: String,
    val tier: Int,
    val name: String,
    val iconKey: String,
    val bladeColor: Long,
    val edgeColor: Long,
    val coreColor: Long,
    val unlockScore: Int,
    val unlockCoins: Int,
    val unlockAds: Int,
    val bonuses: SwordBonuses
)

data class ShopUpgradeDef(
    val id: String,
    val name: String,
    val iconKey: String,
    val maxLevel: Int,
    val statBadge: String,
    val coinCosts: List<Int>,
    val adCosts: List<Int>
)

data class RunPerkDef(
    val id: String,
    val name: String,
    val tag: String,
    val maxStacks: Int,
    val accentHex: Long,
    val shortDesc: String
)

data class AchievementDef(
    val id: String,
    val name: String,
    val iconKey: String,
    val target: Int,
    val unit: String = "",
    val metric: String,
    val rewardCoins: Int,
    val rewardXp: Int = 50
)

data class TauntDef(
    val id: String,
    val text: String,
    val coinCost: Int
)

data class LoadoutBonuses(
    val character: CharacterDef,
    val skin: SwordSkinDef,
    val startingSwords: Int,
    val speed: Float,
    val damageMult: Float,
    val swordSizeMult: Float,
    val swordRangeBonus: Float,
    val spinBonus: Float,
    val critChance: Float
)

data class KillStreakMeta(
    val title: String,
    val tier: String
)

data class RankMeta(
    val name: String,
    val iconKey: String,
    val colorHex: Long
)

object GameCatalog {
    val ARENA_MAPS = listOf(
        ArenaMapDef("default_arena", "Battle Arena", "Blank", 0xFF0B111E, 0xFF111827, 0xFF1E293B, 0xFF38BDF8, 0xFF7DD3FC, 0xFF101828, 0xFF334155, "", 0, 0)
    )

    val CHARACTERS = listOf(
        CharacterDef("crimson_knight", "Crimson Devil", "flame", "crimson", null, 0xFFDC2626, 0xFF94A3B8, 0xFFFBBF24, 0, 0, 0, CharacterBonuses(130, 315f, 1.0f, 2, 0.10f)),
        CharacterDef("frost_warden", "Frost Warden", "snowflake", "sky", "images/char_frost_warden_1795857455185.jpg", 0xFF0284C7, 0xFFE0F2FE, 0xFF38BDF8, 1500, 1500, 1, CharacterBonuses(135, 335f, 1.12f, 2, 0.14f)),
        CharacterDef("pyro_templar", "Pyro Templar", "flame", "amber", null, 0xFFEA580C, 0xFFFEF3C7, 0xFFF97316, 0, 5000, 2, CharacterBonuses(155, 322f, 1.24f, 3, 0.16f)),
        CharacterDef("shadow_reaper", "Shadow Reaper", "skull", "violet", "images/char_shadow_reaper_1795857455087.jpg", 0xFF6D28D9, 0xFF1E293B, 0xFFC084FC, 4500, 14000, 3, CharacterBonuses(145, 332f, 1.38f, 3, 0.28f)),
        CharacterDef("storm_valkyrie", "Storm Valkyrie", "zap", "cyan", null, 0xFF0891B2, 0xFFF8FAFC, 0xFF22D3EE, 8000, 32000, 4, CharacterBonuses(165, 342f, 1.52f, 4, 0.24f)),
        CharacterDef("void_warlord", "Void Warlord", "crown", "rose", null, 0xFFBE123C, 0xFF0F172A, 0xFFF43F5E, 0, 75000, 5, CharacterBonuses(190, 352f, 1.70f, 5, 0.34f))
    )

    val VFX_THEMES = mapOf(
        "crimson" to VfxTheme("crimson", 0xFFEF4444, 0xFFFCA5A5, 0xFF7F1D1D, "trident", "spiked_demon"),
        "sky" to VfxTheme("sky", 0xFF38BDF8, 0xFFE0F2FE, 0xFF0369A1, "frost_shard", "crystal_prism"),
        "amber" to VfxTheme("amber", 0xFFF97316, 0xFFFDE68A, 0xFF9A3412, "twin_forge", "templar_bastion"),
        "violet" to VfxTheme("violet", 0xFFA855F7, 0xFFE9D5FF, 0xFF581C87, "void_wings", "lunar_rune"),
        "cyan" to VfxTheme("cyan", 0xFF06B6D4, 0xFFCFFAFE, 0xFF0E7490, "storm_chevron", "valkyrie_wings"),
        "rose" to VfxTheme("rose", 0xFFF43F5E, 0xFFFECDD3, 0xFF881337, "nova_flare", "warlord_star"),
        "emerald" to VfxTheme("emerald", 0xFF10B981, 0xFFA7F3D0, 0xFF065F46, "cyclone_spiral", "emerald_turbine"),
        "yellow" to VfxTheme("yellow", 0xFFFACC15, 0xFFFEF9C3, 0xFFA16207, "solar_bolt", "sunburst_hex"),
        "gold" to VfxTheme("gold", 0xFFFDE047, 0xFFFEFCE8, 0xFFCA8A04, "solar_bolt", "sunburst_hex")
    )

    val SWORD_SKINS = listOf(
        SwordSkinDef("molten_edge", 1, "Bronze Broadsword", "swords", 0xFFD6B08C, 0xFFF59E0B, 0xFF38BDF8, 0, 0, 0, SwordBonuses(1.00f, 1.00f, 0f, 0.00f, 0.00f)),
        SwordSkinDef("silver_cutlass", 2, "Silver Cutlass", "swords", 0xFFE2E8F0, 0xFF94A3B8, 0xFFFBBF24, 0, 300, 1, SwordBonuses(1.07f, 1.04f, 2f, 0.20f, 0.02f)),
        SwordSkinDef("glacial_fang", 3, "Glacier Tooth", "snowflake", 0xFFBAE6FD, 0xFF38BDF8, 0xFF0284C7, 1000, 800, 1, SwordBonuses(1.14f, 1.08f, 4f, 0.30f, 0.04f)),
        SwordSkinDef("venom_fang", 4, "Venom Fang", "skull", 0xFF86EFAC, 0xFF22C55E, 0xFF15803D, 0, 1600, 1, SwordBonuses(1.20f, 1.11f, 5f, 0.40f, 0.05f)),
        SwordSkinDef("ember_serpent", 5, "Obsidian Ripper", "skull", 0xFF475569, 0xFFA855F7, 0xFF3B0764, 0, 2800, 2, SwordBonuses(1.26f, 1.14f, 7f, 0.50f, 0.06f)),
        SwordSkinDef("gilded_steel", 6, "Gilded Steel Edge", "shield", 0xFFCBD5E1, 0xFFFBBF24, 0xFF38BDF8, 0, 4500, 2, SwordBonuses(1.33f, 1.17f, 8f, 0.60f, 0.07f)),
        SwordSkinDef("seafoam_rune", 7, "Seafoam Rune Edge", "zap", 0xFF5EEAD4, 0xFF2DD4BF, 0xFF0F766E, 0, 7000, 2, SwordBonuses(1.40f, 1.20f, 10f, 0.65f, 0.08f)),
        SwordSkinDef("aquamarine_guard", 8, "Aqua Guardian", "shield", 0xFF67E8F9, 0xFF06B6D4, 0xFFFBBF24, 0, 10500, 2, SwordBonuses(1.46f, 1.23f, 11f, 0.72f, 0.09f)),
        SwordSkinDef("storm_caller", 9, "Crystal Azure", "snowflake", 0xFFE0F2FE, 0xFF38BDF8, 0xFF1D4ED8, 3000, 15000, 3, SwordBonuses(1.53f, 1.26f, 13f, 0.80f, 0.10f)),
        SwordSkinDef("emerald_gale", 10, "Emerald Gale", "zap", 0xFF86EFAC, 0xFF10B981, 0xFF047857, 0, 21000, 3, SwordBonuses(1.60f, 1.29f, 14f, 0.90f, 0.11f)),
        SwordSkinDef("royal_gold", 11, "Royal Gold Blade", "crown", 0xFFFEF08A, 0xFFF59E0B, 0xFF10B981, 0, 29000, 3, SwordBonuses(1.67f, 1.32f, 16f, 0.95f, 0.12f)),
        SwordSkinDef("shadow_great", 12, "Shadow Greatsword", "skull", 0xFF334155, 0xFF9333EA, 0xFF0F172A, 0, 40000, 3, SwordBonuses(1.74f, 1.35f, 17f, 1.02f, 0.13f)),
        SwordSkinDef("void_cleaver", 13, "Amethyst Rune", "award", 0xFFD8B4FE, 0xFFA855F7, 0xFF6B21A8, 6000, 55000, 4, SwordBonuses(1.82f, 1.38f, 19f, 1.10f, 0.14f)),
        SwordSkinDef("ice_rune", 14, "Frost Rune Claymore", "snowflake", 0xFFBAE6FD, 0xFF60A5FA, 0xFF0369A1, 0, 75000, 4, SwordBonuses(1.90f, 1.41f, 20f, 1.18f, 0.15f)),
        SwordSkinDef("storm_lightning", 15, "Storm Lightning", "zap", 0xFFE2E8F0, 0xFFC084FC, 0xFF7E22CE, 0, 100000, 4, SwordBonuses(1.98f, 1.44f, 22f, 1.26f, 0.16f)),
        SwordSkinDef("voidflare_scimitar", 16, "Voidflare Scimitar", "flame", 0xFFC084FC, 0xFF9333EA, 0xFF3B0764, 0, 135000, 4, SwordBonuses(2.06f, 1.47f, 23f, 1.35f, 0.17f)),
        SwordSkinDef("astral_nova", 17, "Astral Nova Blade", "flame", 0xFFE9D5FF, 0xFF818CF8, 0xFF38BDF8, 0, 175000, 5, SwordBonuses(2.15f, 1.50f, 25f, 1.45f, 0.18f)),
        SwordSkinDef("celestial_gold", 18, "Solar Winged Claymore", "crown", 0xFFFEF08A, 0xFFF59E0B, 0xFFFFFFFF, 0, 225000, 5, SwordBonuses(2.24f, 1.53f, 26f, 1.55f, 0.20f)),
        SwordSkinDef("blazing_inferno", 19, "Blazing Fire Sword", "flame", 0xFFFEF08A, 0xFFF97316, 0xFFDC2626, 0, 285000, 5, SwordBonuses(2.34f, 1.56f, 28f, 1.65f, 0.22f)),
        SwordSkinDef("magma_doomblade", 20, "Magma Doomblade", "crown", 0xFFFDBA74, 0xFFEF4444, 0xFF7F1D1D, 0, 350000, 6, SwordBonuses(2.45f, 1.62f, 30f, 1.80f, 0.25f))
    )

    val SHOP_UPGRADES = listOf(
        ShopUpgradeDef("boots", "Move Speed", "speed", 5, "+8% SPD", listOf(350, 1300, 4000, 10500, 26000), listOf(1, 1, 2, 3, 4)),
        ShopUpgradeDef("shield", "Defense Shield", "shield", 5, "+0.8s SHD", listOf(450, 1600, 4800, 12500, 29000), listOf(1, 1, 2, 3, 4)),
        ShopUpgradeDef("tempo", "Speed Timing", "timer", 5, "+4s BST", listOf(400, 1500, 4500, 12000, 28000), listOf(1, 1, 2, 3, 4)),
        ShopUpgradeDef("magnet", "Magnet Power", "magnet", 5, "+22% MAG", listOf(350, 1400, 4200, 11000, 26000), listOf(1, 1, 2, 3, 4)),
        ShopUpgradeDef("blades", "Start Blades", "swords", 3, "+1 BLD", listOf(800, 4500, 18000), listOf(1, 2, 4)),
        ShopUpgradeDef("forge", "Spin Speed", "flame", 5, "+10% SPN", listOf(400, 1500, 4500, 12000, 30000), listOf(1, 1, 2, 3, 4))
    )

    val RUN_PERKS = listOf(
        RunPerkDef("vampiric_edge", "Vampiric Edge", "LEECH", 3, 0xFFFB7185, "Kills restore +1 blade & +30 Nitro"),
        RunPerkDef("gale_dash", "Gale Dash", "DASH+", 3, 0xFF38BDF8, "-32% Dash CD & +18% move speed"),
        RunPerkDef("titan_reach", "Titan Reach", "REACH", 3, 0xFFFBBF24, "+16% orbit radius & sword size"),
        RunPerkDef("tempest_spin", "Tempest Spin", "SPIN+", 3, 0xFFA855F7, "+22% blade spin speed"),
        RunPerkDef("bounty_magnet", "Treasure Magnet", "GREED", 3, 0xFF34D399, "+35% XP/coins & wider pickup radius"),
        RunPerkDef("aegis_counter", "Aegis Parry", "AEGIS", 2, 0xFF60A5FA, "Wider parry window & +2.5s kill shield")
    )

    val RUN_PERK_OFFER_LEVELS = setOf(2, 4, 6, 9, 12, 16)

    val PROGRESSION_ACHIEVEMENTS = listOf(
        AchievementDef("first_blood", "Slayer", "skull", 25, "", "bestKills", 100, 50),
        AchievementDef("blade_collector", "Armory", "swords", 8, "", "maxBlades", 200, 50),
        AchievementDef("boss_slayer", "Titan", "crown", 3, "", "totalBossKills", 350, 50),
        AchievementDef("survivor_3m", "Survivor", "clock", 180, "s", "bestTime", 300, 50),
        AchievementDef("endless_legend", "Legend", "trophy", 5000, "", "bestScore", 600, 50),
        AchievementDef("arena_champion", "Champion", "shield", 10, "", "totalPvpKills", 450, 50),
        AchievementDef("collector_starter", "Collector", "smile", 500, "", "collectionValue", 150, 100),
        AchievementDef("collector_vault", "Archivist", "award", 3000, "", "collectionValue", 500, 350),
        AchievementDef("level_5", "Rising Blade", "award", 5, "", "accountLevel", 250, 150),
        AchievementDef("level_12", "Grandmaster", "crown", 12, "", "accountLevel", 750, 450)
    )

    val TAUNT_OPTIONS = listOf(
        TauntDef("too_slow", "Too slow!", 0),
        TauntDef("easy", "Easy!", 0),
        TauntDef("too_easy", "Too easy!", 0),
        TauntDef("free_blades", "Thanks for the free blades!", 0),
        TauntDef("next_round", "See you in the next round!", 0),
        TauntDef("close_one", "That was a close one!", 0),
        TauntDef("next_spawn", "Better luck next spawn!", 0),
        TauntDef("did_that_hurt", "Did that hurt?", 0),
        TauntDef("practice_perfect", "Practice makes perfect!", 0),
        TauntDef("slice_dice", "Slice, dice, and done!", 0),
        TauntDef("well_played", "Well played!", 0),
        TauntDef("great_fight", "Great fight!", 0),
        TauntDef("goodbye", "Goodbye!", 0),
        TauntDef("catch_me", "Catch me if you can!", 0),
        TauntDef("so_close", "So close!", 0),
        TauntDef("what_a_match", "What a match!", 0),
        TauntDef("dropped_something", "Oops! You dropped something!", 0),
        TauntDef("respect", "Respect!", 0)
    )

    val BOT_NAMES = listOf(
        "Kaelen", "Vexx99", "RivenBlade", "NovaStrike", "Mira_K",
        "Thorne", "Zeph7", "KiraX", "DanteV", "LyraMoon",
        "Soren_X", "AshValk", "Draven9", "NyxShadow", "OrionBlade",
        "ShadowFox", "Blaze_07", "AlexPlayz", "Kairo24", "Samurai77",
        "Phoenix_99", "GhostRider", "CyberWolf", "ViperX", "DragonSlayer",
        "Striker7", "NeonKnight", "Ronin42", "ThunderFox", "FrostBite",
        "BladeMaster", "TitanV", "Eclipse9", "ValkyrieX", "StormRider"
    )

    private val KILL_CALLOUTS = listOf(
        "WOW! AMAZING!",
        "FANTASTIC SLAY!",
        "AWESOME STRIKE!",
        "BRILLIANT BLADE!",
        "SUPERB! KEEP GOING!",
        "UNSTOPPABLE!"
    )

    fun resolvePlayerColorTheme(characterId: String?, colorThemeOverride: String? = null): VfxTheme {
        val overrideKey = colorThemeOverride?.trim()?.lowercase().orEmpty()
        if (overrideKey.isNotEmpty()) {
            VFX_THEMES[overrideKey]?.let { return it }
        }
        val ch = CHARACTERS.find { it.id == characterId }
        if (ch != null) {
            VFX_THEMES[ch.colorTheme]?.let { return it }
        }
        return VFX_THEMES.getValue("crimson")
    }

    fun computeLoadoutBonuses(characterId: String, skinId: String, shopUpgrades: Map<String, Int>): LoadoutBonuses {
        val charCfg = CHARACTERS.find { it.id == characterId } ?: CHARACTERS.first()
        val skinCfg = SWORD_SKINS.find { it.id == skinId } ?: SWORD_SKINS.first()
        val forgeLv = (shopUpgrades["forge"] ?: 0).coerceIn(0, 5)
        val bladesLv = (shopUpgrades["blades"] ?: 0).coerceIn(0, 3)
        val bootsLv = (shopUpgrades["boots"] ?: 0).coerceIn(0, 5)
        val critLv = (shopUpgrades["crit"] ?: 0).coerceIn(0, 5)

        return LoadoutBonuses(
            character = charCfg,
            skin = skinCfg,
            startingSwords = charCfg.bonuses.startingSwords + bladesLv,
            speed = charCfg.bonuses.speed * (1f + bootsLv * 0.10f),
            damageMult = charCfg.bonuses.damageMult * skinCfg.bonuses.damageMult * (1f + forgeLv * 0.15f),
            swordSizeMult = skinCfg.bonuses.sizeMult,
            swordRangeBonus = skinCfg.bonuses.rangeBonus,
            spinBonus = skinCfg.bonuses.spinBonus,
            critChance = min(0.75f, charCfg.bonuses.critChance + skinCfg.bonuses.critBonus + critLv * 0.10f)
        )
    }

    fun getKillGratitude(
        kills: Int,
        combo: Int = 1,
        isBoss: Boolean = false,
        isKing: Boolean = false
    ): String = when {
        isBoss -> "BOSS DOWN! LEGENDARY!"
        isKing -> "CROWN TAKEN! UNSTOPPABLE!"
        combo >= 5 -> "WOW! MEGA KILL! INSANE!"
        combo == 4 -> "UNBELIEVABLE! QUADRA KILL!"
        combo == 3 -> "WOW! TRIPLE KILL! AMAZING!"
        combo == 2 -> "AWESOME! DOUBLE KILL!"
        kills >= 10 -> "GODLIKE! YOU RULE THE ARENA!"
        else -> KILL_CALLOUTS[((kills.coerceAtLeast(1) - 1) % KILL_CALLOUTS.size)]
    }

    fun getKillStreakMeta(
        combo: Int = 1,
        totalKills: Int = 1,
        isFirstBlood: Boolean = false,
        isKing: Boolean = false,
        isBoss: Boolean = false
    ): KillStreakMeta = when {
        isKing -> KillStreakMeta("KING SLAIN!", "king")
        isBoss -> KillStreakMeta("BOSS ELIMINATED!", "boss")
        combo >= 6 -> KillStreakMeta("SAVAGE STREAK!", "legendary")
        combo == 5 -> KillStreakMeta("MEGA KILL!", "legendary")
        combo == 4 -> KillStreakMeta("QUADRA KILL!", "epic")
        combo == 3 -> KillStreakMeta("TRIPLE KILL!", "epic")
        combo == 2 -> KillStreakMeta("DOUBLE KILL!", "rare")
        isFirstBlood -> KillStreakMeta("FIRST BLOOD!", "first")
        totalKills >= 10 -> KillStreakMeta("GODLIKE!", "legendary")
        totalKills >= 7 -> KillStreakMeta("UNSTOPPABLE!", "epic")
        totalKills >= 5 -> KillStreakMeta("RAMPAGE!", "rare")
        else -> KillStreakMeta("ELIMINATED!", "kill")
    }

    fun getRankMeta(score: Int, bossKills: Int = 0): RankMeta = when {
        score >= 10000 || bossKills >= 10 -> RankMeta("Immortal", "crown", 0xFFF59E0B)
        score >= 6000 || bossKills >= 5 -> RankMeta("Master", "flame", 0xFFFB7185)
        score >= 3000 || bossKills >= 2 -> RankMeta("Knight", "swords", 0xFF38BDF8)
        score >= 1200 -> RankMeta("Sentinel", "shield", 0xFF34D399)
        else -> RankMeta("Recruit", "award", 0xFF94A3B8)
    }

    fun getStreakTierInfo(streak: Int): Pair<String, Long>? = when {
        streak >= 8 -> "IMMORTAL" to 0xFFF43F5E
        streak >= 5 -> "DOMINATING" to 0xFFA855F7
        streak >= 3 -> "RAMPAGE" to 0xFFF97316
        streak >= 2 -> "ON FIRE" to 0xFFFBBF24
        else -> null
    }
}
