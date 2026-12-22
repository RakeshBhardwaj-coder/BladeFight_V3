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
    val pattern: String, // "grid", "checker", "meadow", "sand", "magma", "frost"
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
            id = "obsidian_grid",
            name = "Slate Grid",
            baseColor = 0xFF101828,
            altColor = 0xFF142038,
            lineColor = 0xFF2B4168,
            borderColor = 0xFF3B82F6,
            pattern = "grid",
            unlockCoins = 0
        ),
        ArenaTileDef(
            id = "royal_cobalt",
            name = "Royal Check",
            baseColor = 0xFF15316B,
            altColor = 0xFF1D438F,
            lineColor = 0xFF3B82F6,
            borderColor = 0xFFFFD426,
            pattern = "checker",
            unlockCoins = 120
        ),
        ArenaTileDef(
            id = "emerald_meadow",
            name = "Sky Meadow",
            baseColor = 0xFF14533C,
            altColor = 0xFF1C6B4E,
            lineColor = 0xFF34D399,
            borderColor = 0xFF10B981,
            pattern = "meadow",
            unlockCoins = 180
        ),
        ArenaTileDef(
            id = "sand_temple",
            name = "Sun Temple",
            baseColor = 0xFF5A4224,
            altColor = 0xFF6E522E,
            lineColor = 0xFFF59E0B,
            borderColor = 0xFFFFD426,
            pattern = "sand",
            unlockCoins = 260
        ),
        ArenaTileDef(
            id = "frost_marble",
            name = "Frost Tile",
            baseColor = 0xFF1E3A5F,
            altColor = 0xFF2B5282,
            lineColor = 0xFF7DD3FC,
            borderColor = 0xFF38BDF8,
            pattern = "frost",
            unlockCoins = 380
        ),
        ArenaTileDef(
            id = "magma_slate",
            name = "Lava Stone",
            baseColor = 0xFF3B1A24,
            altColor = 0xFF4F2230,
            lineColor = 0xFFF97316,
            borderColor = 0xFFEF4444,
            pattern = "magma",
            unlockCoins = 500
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
