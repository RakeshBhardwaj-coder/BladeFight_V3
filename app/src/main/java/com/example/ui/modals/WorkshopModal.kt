package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.theme.*

// Royal Blue Workshop palette (local cohesive theme tokens)
private val RoyalBackdrop = Color(0xD8061430)
private val RoyalPanelTop = Color(0xFF1D4CA8)
private val RoyalPanelBottom = Color(0xFF102A66)
private val RoyalWorkspaceBg = Color(0xFF163D8C)
private val RoyalTabActiveTop = Color(0xFF3A79F0)
private val RoyalTabActiveBottom = Color(0xFF163D8C)
private val RoyalTabInactive = Color(0xFF0E265B)
private val RoyalSubRailBg = Color(0xFF0E2556)
private val RoyalCardOwnedTop = Color(0xFF4F92FF)
private val RoyalCardOwnedBottom = Color(0xFF2860D0)
private val RoyalCardLockedTop = Color(0xFF1C3566)
private val RoyalCardLockedBottom = Color(0xFF112349)
private val RoyalInk = Color(0xFF08142E)
private val RoyalCoinPillBg = Color(0xFF08142C)
private val RoyalPlusBlueTop = Color(0xFF38BDF8)
private val RoyalPlusBlueBottom = Color(0xFF0284C7)
private val RoyalCloseOrangeTop = Color(0xFFFF9B2E)
private val RoyalCloseOrangeBottom = Color(0xFFEA580C)
private val RoyalGlowGreen = Color(0xFF4ADE80)
private val RoyalGlowGreenDeep = Color(0xFF16A34A)
private val RoyalRightPanelBg = Color(0xFF0F285E)

private enum class WorkshopTab(val id: String, val label: String, val icon: ImageVector) {
    FACES("faces", "Faces", Icons.Rounded.Face),
    SWORDS("swords", "Swords", Icons.Rounded.Colorize),
    DECOR("decor", "Arena Decor", Icons.Rounded.GridView)
}

private enum class WorkshopSubFilter(val icon: ImageVector, val contentDesc: String) {
    FIRST(Icons.Rounded.GridOn, "Primary"),
    SECOND(Icons.Rounded.MonetizationOn, "Secondary"),
    THIRD(Icons.Rounded.Park, "Tertiary")
}

private data class WorkshopCardItem(
    val key: String,
    val label: String,
    val isEquipped: Boolean,
    val isOwned: Boolean,
    val price: Int,
    val exclusiveDay: Int? = null,
    val lockedHint: String? = null
)

@Composable
fun WorkshopModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    initialTab: String = "decor",
    onAddCoins: () -> Unit,
    onClose: () -> Unit,
    onSelectFaceConfig: (CustomFaceConfig) -> Unit,
    onPurchaseFaceBundle: (CustomFaceConfig, Int?, Int?, Int?, Int) -> Unit,
    onSelectSword: (String) -> Unit,
    onBuySword: (SwordSkinDef) -> Unit,
    onSelectTile: (String) -> Unit,
    onBuyTile: (ArenaTileDef) -> Unit,
    onSelectCoinStyle: (String) -> Unit,
    onBuyCoinStyle: (CoinStyleDef) -> Unit,
    onSelectProp: (String) -> Unit,
    onBuyProp: (ArenaPropDef) -> Unit
) {
    val startTab = remember(initialTab) {
        when (initialTab) {
            "faces" -> WorkshopTab.FACES
            "swords" -> WorkshopTab.SWORDS
            else -> WorkshopTab.DECOR
        }
    }

    var activeTab by remember(startTab) { mutableStateOf(startTab) }
    var activeSub by remember(startTab) { mutableStateOf(WorkshopSubFilter.FIRST) }

    // Draft preview state (updates live preview instantly when tapping any card)
    var draftFace by remember(profile.customFace) { mutableStateOf(profile.customFace.copy(enabled = true)) }
    var previewSwordId by remember(profile.selectedSkin) { mutableStateOf(profile.selectedSkin) }
    var previewTileId by remember(profile.selectedTileId) { mutableStateOf(profile.selectedTileId) }
    var previewCoinId by remember(profile.selectedCoinStyleId) { mutableStateOf(profile.selectedCoinStyleId) }
    var previewPropId by remember(profile.selectedPropId) { mutableStateOf(profile.selectedPropId) }

    val clickSfx = LocalClickSound.current

    // Build dynamic item cards for the current tab + sub-filter
    val cards: List<WorkshopCardItem> = remember(activeTab, activeSub, profile) {
        when (activeTab) {
            WorkshopTab.FACES -> when (activeSub) {
                WorkshopSubFilter.FIRST -> (0 until FaceCustomizerCatalog.TOTAL_FACE_COUNT).map { idx ->
                    val ex = FaceCustomizerCatalog.getExclusiveFace(idx)
                    val meta = FaceCustomizerCatalog.FACE_SHAPES_META.getOrNull(idx)
                    WorkshopCardItem(
                        key = "face_$idx",
                        label = ex?.name ?: meta?.name ?: "Face ${idx + 1}",
                        isEquipped = profile.customFace.faceIndex == idx,
                        isOwned = idx in profile.unlockedFaces,
                        price = FaceCustomizerCatalog.getFaceCoinPrice(idx),
                        exclusiveDay = ex?.streakDay
                    )
                }
                WorkshopSubFilter.SECOND -> (0 until FaceCustomizerCatalog.EYE_SHEET_SPEC.count).map { idx ->
                    WorkshopCardItem(
                        key = "eye_$idx",
                        label = "Eyes ${idx + 1}",
                        isEquipped = profile.customFace.eyeIndex == idx,
                        isOwned = idx in profile.unlockedEyes,
                        price = FaceCustomizerCatalog.getEyeCoinPrice(idx)
                    )
                }
                WorkshopSubFilter.THIRD -> (0 until FaceCustomizerCatalog.MOUTH_SHEET_SPEC.count).map { idx ->
                    WorkshopCardItem(
                        key = "mouth_$idx",
                        label = "Expr ${idx + 1}",
                        isEquipped = profile.customFace.mouthIndex == idx,
                        isOwned = idx in profile.unlockedEmojis,
                        price = FaceCustomizerCatalog.getEmojiCoinPrice(idx)
                    )
                }
            }
            WorkshopTab.SWORDS -> {
                val filtered = when (activeSub) {
                    WorkshopSubFilter.FIRST -> GameCatalog.SWORD_SKINS
                    WorkshopSubFilter.SECOND -> GameCatalog.SWORD_SKINS.filter { it.tier <= 10 }
                    WorkshopSubFilter.THIRD -> GameCatalog.SWORD_SKINS.filter { it.tier > 10 }
                }
                filtered.map { skin ->
                    val owned = skin.id in profile.unlockedSkins || skin.unlockCoins == 0
                    val check = if (!owned) ProgressionSystem.checkSwordUnlockEligibility(profile, skin) else null
                    WorkshopCardItem(
                        key = skin.id,
                        label = skin.name,
                        isEquipped = profile.selectedSkin == skin.id,
                        isOwned = owned,
                        price = skin.unlockCoins,
                        lockedHint = check?.takeIf { !it.canUnlock }?.message
                    )
                }
            }
            WorkshopTab.DECOR -> when (activeSub) {
                WorkshopSubFilter.FIRST -> WorkshopDecorCatalog.FLOOR_TILES.map { tile ->
                    WorkshopCardItem(
                        key = tile.id,
                        label = tile.name,
                        isEquipped = profile.selectedTileId == tile.id,
                        isOwned = tile.id in profile.unlockedTiles || tile.unlockCoins == 0,
                        price = tile.unlockCoins
                    )
                }
                WorkshopSubFilter.SECOND -> WorkshopDecorCatalog.COIN_STYLES.map { coin ->
                    WorkshopCardItem(
                        key = coin.id,
                        label = coin.name,
                        isEquipped = profile.selectedCoinStyleId == coin.id,
                        isOwned = coin.id in profile.unlockedCoinStyles || coin.unlockCoins == 0,
                        price = coin.unlockCoins
                    )
                }
                WorkshopSubFilter.THIRD -> WorkshopDecorCatalog.ARENA_PROPS.map { prop ->
                    WorkshopCardItem(
                        key = prop.id,
                        label = prop.name,
                        isEquipped = profile.selectedPropId == prop.id,
                        isOwned = prop.id in profile.unlockedProps || prop.unlockCoins == 0,
                        price = prop.unlockCoins
                    )
                }
            }
        }
    }

    val previewItemKey = when (activeTab) {
        WorkshopTab.FACES -> when (activeSub) {
            WorkshopSubFilter.FIRST -> "face_${draftFace.faceIndex}"
            WorkshopSubFilter.SECOND -> "eye_${draftFace.eyeIndex}"
            WorkshopSubFilter.THIRD -> "mouth_${draftFace.mouthIndex}"
        }
        WorkshopTab.SWORDS -> previewSwordId
        WorkshopTab.DECOR -> when (activeSub) {
            WorkshopSubFilter.FIRST -> previewTileId
            WorkshopSubFilter.SECOND -> previewCoinId
            WorkshopSubFilter.THIRD -> previewPropId
        }
    }

    val focusedCard = cards.find { it.key == previewItemKey } ?: cards.firstOrNull()

    val previewTileDef = remember(previewTileId) { WorkshopDecorCatalog.findTile(previewTileId) }
    val previewCoinDef = remember(previewCoinId) { WorkshopDecorCatalog.findCoinStyle(previewCoinId) }
    val previewPropDef = remember(previewPropId) { WorkshopDecorCatalog.findProp(previewPropId) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalBackdrop)
            .clickable(enabled = true, onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 380.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black, spotColor = Color.Black)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(RoyalPanelTop, RoyalPanelBottom)))
                .border(3.5.dp, RoyalInk, RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(horizontal = 12.dp, vertical = if (isShort) 7.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp)
        ) {
            // 1. TOP BAR: Left yellow "Workshop" title | Right dark coin pill + blue "+" + orange "X"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Text(
                        text = "Workshop",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 22.sp else 26.sp,
                        color = RoyalInk,
                        modifier = Modifier.offset(x = 2.dp, y = 2.5.dp)
                    )
                    Text(
                        text = "Workshop",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = if (isShort) 22.sp else 26.sp,
                        color = GoldPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Dark coin pill with coin icon, balance, and blue "+" button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(RoyalCoinPillBg)
                            .border(2.5.dp, RoyalInk, RoundedCornerShape(26.dp))
                            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        GoldCoinDot(size = 20.dp)
                        Text(
                            text = "%,d".format(profile.coins),
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 15.sp,
                            color = WarmWhite,
                            maxLines = 1
                        )
                        Surface(
                            onClick = {
                                clickSfx()
                                onAddCoins()
                            },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("workshop_add_coins_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Brush.verticalGradient(listOf(RoyalPlusBlueTop, RoyalPlusBlueBottom)))
                                    .border(2.dp, RoyalInk, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Coins",
                                    tint = WarmWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Orange "X" close button
                    Surface(
                        onClick = {
                            clickSfx()
                            onClose()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("workshop_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(RoyalCloseOrangeTop, RoyalCloseOrangeBottom)))
                                .border(2.5.dp, RoyalInk, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Workshop",
                                tint = WarmWhite,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            // 2. FOLDER-STYLE TABS + WORKSPACE
            Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                // 3 folder-style tabs (active pops up taller in lighter blue and merges with workspace)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = if (isShort) 54.dp else 62.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    WorkshopTab.entries.forEach { tab ->
                        val active = activeTab == tab
                        val tabShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                        Surface(
                            onClick = {
                                clickSfx()
                                activeTab = tab
                                activeSub = WorkshopSubFilter.FIRST
                            },
                            shape = tabShape,
                            color = Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(if (active) 48.dp else 40.dp)
                                .weight(if (active) 1.18f else 0.96f)
                                .testTag("workshop_tab_${tab.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(tabShape)
                                    .background(
                                        if (active) {
                                            Brush.verticalGradient(listOf(RoyalTabActiveTop, RoyalTabActiveBottom))
                                        } else {
                                            Brush.verticalGradient(listOf(RoyalTabInactive, RoyalTabInactive))
                                        }
                                    )
                                    .border(
                                        BorderStroke(
                                            if (active) 2.5.dp else 2.dp,
                                            if (active) Color(0xFF7CB4FF) else RoyalInk
                                        ),
                                        tabShape
                                    )
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (active) GoldPrimary else MutedSlate,
                                    modifier = Modifier.size(if (active) 20.dp else 17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    fontFamily = PoetsenOneFontFamily,
                                    fontSize = if (active) 14.sp else 12.5.sp,
                                    color = if (active) WarmWhite else Color(0xFF9FB8E8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Main Workspace Body (connected under the folder tabs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(RoyalWorkspaceBg)
                        .border(2.5.dp, Color(0xFF5D9BFF), RoundedCornerShape(18.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Sub-Filter Strip: 3 vertical square icon buttons
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RoyalSubRailBg)
                            .border(2.dp, RoyalInk, RoundedCornerShape(14.dp))
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val subIcons = when (activeTab) {
                            WorkshopTab.FACES -> listOf(
                                Icons.Rounded.Face to "Faces",
                                Icons.Rounded.Visibility to "Eyes",
                                Icons.Rounded.SentimentSatisfiedAlt to "Mouth"
                            )
                            WorkshopTab.SWORDS -> listOf(
                                Icons.Rounded.GridView to "All Swords",
                                Icons.Rounded.Shield to "Core",
                                Icons.Rounded.AutoAwesome to "Mythic"
                            )
                            WorkshopTab.DECOR -> listOf(
                                Icons.Rounded.GridOn to "Floor Tiles",
                                Icons.Rounded.MonetizationOn to "Coins",
                                Icons.Rounded.Park to "Props"
                            )
                        }
                        WorkshopSubFilter.entries.forEachIndexed { idx, filter ->
                            val selected = activeSub == filter
                            val (iconVec, desc) = subIcons[idx]
                            Surface(
                                onClick = {
                                    clickSfx()
                                    activeSub = filter
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(if (isShort) 48.dp else 52.dp)
                                    .testTag("workshop_sub_${activeTab.id}_$idx")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) {
                                                Brush.verticalGradient(listOf(RoyalTabActiveTop, Color(0xFF2152B8)))
                                            } else {
                                                Brush.verticalGradient(listOf(Color(0xFF173672), Color(0xFF112958)))
                                            }
                                        )
                                        .border(
                                            2.dp,
                                            if (selected) GoldPrimary else RoyalInk,
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = desc,
                                        tint = if (selected) GoldPrimary else Color(0xFF9DB9EE),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Center Live Preview (65% width)
                    Box(
                        modifier = Modifier
                            .weight(0.65f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A162D))
                            .border(2.5.dp, RoyalInk, RoundedCornerShape(16.dp))
                    ) {
                        WorkshopLivePreview(
                            atlas = atlas,
                            faceConfig = draftFace,
                            swordSkinId = previewSwordId,
                            tileDef = previewTileDef,
                            coinDef = previewCoinDef,
                            propDef = previewPropDef
                        )

                        // Subtle top-left live preview badge
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xCC09152B))
                                .border(1.5.dp, Color(0xFF4B84E8), RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGlowGreen)
                            )
                            Text(
                                text = focusedCard?.label ?: "Live Preview",
                                fontFamily = PoetsenOneFontFamily,
                                fontSize = 11.5.sp,
                                color = WarmWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Selection Panel (35% width): 2-column grid + Bottom action button
                    Column(
                        modifier = Modifier
                            .weight(0.35f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(RoyalRightPanelBg)
                            .border(2.dp, RoyalInk, RoundedCornerShape(16.dp))
                            .padding(7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(cards, key = { it.key }) { item ->
                                val isPreviewed = item.key == previewItemKey
                                val cardShape = RoundedCornerShape(13.dp)
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .then(
                                            if (item.isEquipped) {
                                                Modifier.shadow(8.dp, cardShape, ambientColor = RoyalGlowGreen, spotColor = RoyalGlowGreen)
                                            } else Modifier
                                        )
                                        .clip(cardShape)
                                        .background(
                                            if (item.isOwned) {
                                                Brush.verticalGradient(listOf(RoyalCardOwnedTop, RoyalCardOwnedBottom))
                                            } else {
                                                Brush.verticalGradient(listOf(RoyalCardLockedTop, RoyalCardLockedBottom))
                                            }
                                        )
                                        .border(
                                            width = when {
                                                item.isEquipped -> 3.dp
                                                isPreviewed -> 2.5.dp
                                                else -> 2.dp
                                            },
                                            color = when {
                                                item.isEquipped -> RoyalGlowGreen
                                                isPreviewed -> GoldPrimary
                                                else -> RoyalInk
                                            },
                                            shape = cardShape
                                        )
                                        .clickable {
                                            clickSfx()
                                            when (activeTab) {
                                                WorkshopTab.FACES -> {
                                                    val idx = item.key.substringAfter("_").toIntOrNull() ?: 0
                                                    draftFace = when (activeSub) {
                                                        WorkshopSubFilter.FIRST -> draftFace.copy(
                                                            enabled = true,
                                                            faceIndex = idx,
                                                            faceTint = if (FaceCustomizerCatalog.isExclusiveFace(idx)) "none" else draftFace.faceTint
                                                        )
                                                        WorkshopSubFilter.SECOND -> draftFace.copy(enabled = true, eyeIndex = idx)
                                                        WorkshopSubFilter.THIRD -> draftFace.copy(enabled = true, mouthIndex = idx)
                                                    }
                                                }
                                                WorkshopTab.SWORDS -> previewSwordId = item.key
                                                WorkshopTab.DECOR -> when (activeSub) {
                                                    WorkshopSubFilter.FIRST -> previewTileId = item.key
                                                    WorkshopSubFilter.SECOND -> previewCoinId = item.key
                                                    WorkshopSubFilter.THIRD -> previewPropId = item.key
                                                }
                                            }
                                        }
                                        .testTag("workshop_item_${item.key}")
                                        .padding(4.dp)
                                ) {
                                    // Item Visual Icon
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .alpha(if (item.isOwned) 1f else 0.56f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        WorkshopCardIcon(
                                            tab = activeTab,
                                            sub = activeSub,
                                            itemKey = item.key,
                                            atlas = atlas
                                        )
                                    }

                                    // Green checkmark badge for Equipped/Selected card
                                    if (item.isEquipped) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(RoyalGlowGreenDeep)
                                                .border(2.dp, RoyalGlowGreen, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = WarmWhite,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    } else if (!item.isOwned) {
                                        // Dimmed locked badge with coin icon and price tag
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(Color(0xDD071226))
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (item.exclusiveDay != null) {
                                                Text(
                                                    text = "Day ${item.exclusiveDay}",
                                                    fontFamily = PoetsenOneFontFamily,
                                                    fontSize = 9.5.sp,
                                                    color = GoldPrimary,
                                                    maxLines = 1
                                                )
                                            } else {
                                                GoldCoinDot(size = 11.dp)
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "${item.price}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.sp,
                                                    color = GoldPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Centered Bottom Action Button: "Selected", "Equip", or "Buy [Price]"
                        val target = focusedCard
                        val isEquipped = target?.isEquipped == true
                        val isOwned = target?.isOwned == true
                        val price = target?.price ?: 0
                        val exDay = target?.exclusiveDay

                        ArcadeButton(
                            onClick = {
                                val t = target ?: return@ArcadeButton
                                when {
                                    isEquipped -> Unit
                                    isOwned -> when (activeTab) {
                                        WorkshopTab.FACES -> onSelectFaceConfig(draftFace.copy(enabled = true))
                                        WorkshopTab.SWORDS -> onSelectSword(t.key)
                                        WorkshopTab.DECOR -> when (activeSub) {
                                            WorkshopSubFilter.FIRST -> onSelectTile(t.key)
                                            WorkshopSubFilter.SECOND -> onSelectCoinStyle(t.key)
                                            WorkshopSubFilter.THIRD -> onSelectProp(t.key)
                                        }
                                    }
                                    exDay != null -> Unit
                                    else -> when (activeTab) {
                                        WorkshopTab.FACES -> {
                                            val idx = t.key.substringAfter("_").toIntOrNull() ?: 0
                                            onPurchaseFaceBundle(
                                                draftFace.copy(enabled = true),
                                                if (activeSub == WorkshopSubFilter.FIRST) idx else null,
                                                if (activeSub == WorkshopSubFilter.SECOND) idx else null,
                                                if (activeSub == WorkshopSubFilter.THIRD) idx else null,
                                                price
                                            )
                                        }
                                        WorkshopTab.SWORDS -> {
                                            GameCatalog.SWORD_SKINS.find { it.id == t.key }?.let(onBuySword)
                                        }
                                        WorkshopTab.DECOR -> when (activeSub) {
                                            WorkshopSubFilter.FIRST -> onBuyTile(WorkshopDecorCatalog.findTile(t.key))
                                            WorkshopSubFilter.SECOND -> onBuyCoinStyle(WorkshopDecorCatalog.findCoinStyle(t.key))
                                            WorkshopSubFilter.THIRD -> onBuyProp(WorkshopDecorCatalog.findProp(t.key))
                                        }
                                    }
                                }
                            },
                            enabled = !isEquipped && (isOwned || (exDay == null && (target?.lockedHint != null || profile.coins >= price))),
                            topColor = when {
                                isEquipped -> RoyalGlowGreen
                                isOwned -> RoyalTabActiveTop
                                else -> GoldPrimary
                            },
                            bottomColor = when {
                                isEquipped -> RoyalGlowGreenDeep
                                isOwned -> Color(0xFF1D4ED8)
                                else -> GoldAmber
                            },
                            horizontalPadding = 10.dp,
                            tag = "workshop_action_button",
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .height(48.dp)
                        ) {
                            when {
                                isEquipped -> {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldDarkText, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Selected", fontFamily = PoetsenOneFontFamily, fontSize = 14.sp, color = EmeraldDarkText, maxLines = 1)
                                }
                                isOwned -> {
                                    Text("Equip", fontFamily = PoetsenOneFontFamily, fontSize = 14.5.sp, color = WarmWhite, maxLines = 1)
                                }
                                exDay != null -> {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Day $exDay Streak", fontFamily = PoetsenOneFontFamily, fontSize = 12.5.sp, color = GoldPrimary, maxLines = 1)
                                }
                                else -> {
                                    GoldCoinDot(size = 15.dp)
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Buy $price",
                                        fontFamily = PoetsenOneFontFamily,
                                        fontSize = 13.5.sp,
                                        color = GoldDarkText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkshopCardIcon(
    tab: WorkshopTab,
    sub: WorkshopSubFilter,
    itemKey: String,
    atlas: SpriteAtlasManager
) {
    when (tab) {
        WorkshopTab.FACES -> {
            val idx = itemKey.substringAfter("_").toIntOrNull() ?: 0
            val bmp = remember(sub, idx) {
                when (sub) {
                    WorkshopSubFilter.FIRST -> atlas.getFaceCellBitmap(idx)
                    WorkshopSubFilter.SECOND -> atlas.getEyeCellBitmap(idx)
                    WorkshopSubFilter.THIRD -> atlas.getMouthCellBitmap(idx)
                }.asImageBitmap()
            }
            Image(
                bitmap = bmp,
                contentDescription = itemKey,
                modifier = Modifier.fillMaxSize(0.84f),
                contentScale = ContentScale.Fit
            )
        }
        WorkshopTab.SWORDS -> {
            val bmp = remember(itemKey) { atlas.getSwordBitmap(itemKey).asImageBitmap() }
            Image(
                bitmap = bmp,
                contentDescription = itemKey,
                modifier = Modifier.fillMaxSize(0.84f),
                contentScale = ContentScale.Fit
            )
        }
        WorkshopTab.DECOR -> when (sub) {
            WorkshopSubFilter.FIRST -> TileSwatchIcon(WorkshopDecorCatalog.findTile(itemKey), size = 44.dp)
            WorkshopSubFilter.SECOND -> CoinStyleIcon(WorkshopDecorCatalog.findCoinStyle(itemKey), size = 44.dp)
            WorkshopSubFilter.THIRD -> PropStyleIcon(WorkshopDecorCatalog.findProp(itemKey), size = 44.dp)
        }
    }
}
