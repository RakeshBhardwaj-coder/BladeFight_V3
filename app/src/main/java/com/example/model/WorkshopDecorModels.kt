package com.example.model

/**
 * Equippable Arena Decor items for the Workshop panel.
 * Sub-categories: Floor Tiles, Coins, Props.
 */
data class ArenaTileDef(
    val id: String,
    val name: String,
    val baseColor: Long,
    val altColor: Long,
    val lineColor: Long,
    val borderColor: Long,
    val pattern: String, // "teal_marble", "bubbles", "emerald_geo", "cosmic_space", "grid", "checker", "meadow", "sand", "magma", "frost"
    val unlockCoins: Int
)

data class CoinStyleDef(
    val id: String,
    val name: String,
    val primaryColor: Long,
    val rimColor: Long,
    val highlightColor: Long,
    val shape: String, // "coin", "diamond", "star", "orb", "hex", "crown"
    val unlockCoins: Int
)

data class ArenaPropDef(
    val id: String,
    val name: String,
    val primaryColor: Long,
    val accentColor: Long,
    val kind: String, // "none", "banners", "lanterns", "pillars", "crystals", "braziers"
    val unlockCoins: Int
)

object WorkshopDecorCatalog {
    val FLOOR_TILES = listOf(
        ArenaTileDef(
            id = "purple_marble",
            name = "Royal Purple",
            baseColor = 0xFF281956,
            altColor = 0xFF3E287C,
            lineColor = 0xFF6242B0,
            borderColor = 0xFFA78BFA,
            pattern = "purple_marble",
            unlockCoins = 0
        ),
        ArenaTileDef(
            id = "crimson_marble",
            name = "Crimson Marble",
            baseColor = 0xFF470818,
            altColor = 0xFF6B0F26,
            lineColor = 0xFF9A1B3C,
            borderColor = 0xFFFB7185,
            pattern = "crimson_marble",
            unlockCoins = 100
        ),
        ArenaTileDef(
            id = "teal_marble",
            name = "Teal Marble",
            baseColor = 0xFF065664,
            altColor = 0xFF0C7484,
            lineColor = 0xFF149CAE,
            borderColor = 0xFF2DD4BF,
            pattern = "teal_marble",
            unlockCoins = 0
        ),
        ArenaTileDef(
            id = "blue_marble",
            name = "Royal Blue",
            baseColor = 0xFF09214D,
            altColor = 0xFF113575,
            lineColor = 0xFF1E52A8,
            borderColor = 0xFF38BDF8,
            pattern = "blue_marble",
            unlockCoins = 120
        ),
        ArenaTileDef(
            id = "green_marble",
            name = "Forest Green",
            baseColor = 0xFF0B3509,
            altColor = 0xFF145210,
            lineColor = 0xFF25801D,
            borderColor = 0xFF4ADE80,
            pattern = "green_marble",
            unlockCoins = 150
        ),
        ArenaTileDef(
            id = "slate_marble",
            name = "Slate Stone",
            baseColor = 0xFF1E2835,
            altColor = 0xFF2E3C4E,
            lineColor = 0xFF4A5D75,
            borderColor = 0xFF94A3B8,
            pattern = "slate_marble",
            unlockCoins = 150
        )
    )

    val COIN_STYLES = listOf(
        CoinStyleDef(
            id = "classic_gold",
            name = "Gold Coin",
            primaryColor = 0xFFFFD426,
            rimColor = 0xFFD97706,
            highlightColor = 0xFFFFFBEB,
            shape = "coin",
            unlockCoins = 0
        ),
        CoinStyleDef(
            id = "emerald_gem",
            name = "Emerald Gem",
            primaryColor = 0xFF34D399,
            rimColor = 0xFF047857,
            highlightColor = 0xFFD1FAE5,
            shape = "diamond",
            unlockCoins = 100
        ),
        CoinStyleDef(
            id = "ruby_star",
            name = "Ruby Star",
            primaryColor = 0xFFFB7185,
            rimColor = 0xFFBE123C,
            highlightColor = 0xFFFFE4E6,
            shape = "star",
            unlockCoins = 160
        ),
        CoinStyleDef(
            id = "sapphire_orb",
            name = "Sky Orb",
            primaryColor = 0xFF38BDF8,
            rimColor = 0xFF0369A1,
            highlightColor = 0xFFE0F2FE,
            shape = "orb",
            unlockCoins = 240
        ),
        CoinStyleDef(
            id = "amethyst_hex",
            name = "Mystic Hex",
            primaryColor = 0xFFC084FC,
            rimColor = 0xFF7E22CE,
            highlightColor = 0xFFF3E8FF,
            shape = "hex",
            unlockCoins = 340
        ),
        CoinStyleDef(
            id = "royal_crown_coin",
            name = "Crown Token",
            primaryColor = 0xFFFEF08A,
            rimColor = 0xFFCA8A04,
            highlightColor = 0xFFFFFFFF,
            shape = "crown",
            unlockCoins = 480
        )
    )

    val ARENA_PROPS = listOf(
        ArenaPropDef(
            id = "none_props",
            name = "Clean Ring",
            primaryColor = 0xFF3B82F6,
            accentColor = 0xFF93C5FD,
            kind = "none",
            unlockCoins = 0
        ),
        ArenaPropDef(
            id = "royal_banners",
            name = "Banners",
            primaryColor = 0xFF2563EB,
            accentColor = 0xFFFFD426,
            kind = "banners",
            unlockCoins = 120
        ),
        ArenaPropDef(
            id = "glow_lanterns",
            name = "Lanterns",
            primaryColor = 0xFFF59E0B,
            accentColor = 0xFFFEF08A,
            kind = "lanterns",
            unlockCoins = 190
        ),
        ArenaPropDef(
            id = "relic_pillars",
            name = "Pillars",
            primaryColor = 0xFF64748B,
            accentColor = 0xFFCBD5E1,
            kind = "pillars",
            unlockCoins = 280
        ),
        ArenaPropDef(
            id = "sky_crystals",
            name = "Crystals",
            primaryColor = 0xFF38BDF8,
            accentColor = 0xFFE0F2FE,
            kind = "crystals",
            unlockCoins = 380
        ),
        ArenaPropDef(
            id = "gold_braziers",
            name = "Braziers",
            primaryColor = 0xFFEA580C,
            accentColor = 0xFFFFD426,
            kind = "braziers",
            unlockCoins = 520
        )
    )

    val VALID_TILE_IDS = FLOOR_TILES.map { it.id }.toSet()
    val VALID_COIN_IDS = COIN_STYLES.map { it.id }.toSet()
    val VALID_PROP_IDS = ARENA_PROPS.map { it.id }.toSet()

    fun findTile(id: String): ArenaTileDef =
        FLOOR_TILES.find { it.id == id } ?: FLOOR_TILES.first()

    fun findCoinStyle(id: String): CoinStyleDef =
        COIN_STYLES.find { it.id == id } ?: COIN_STYLES.first()

    fun findProp(id: String): ArenaPropDef =
        ARENA_PROPS.find { it.id == id } ?: ARENA_PROPS.first()
}
