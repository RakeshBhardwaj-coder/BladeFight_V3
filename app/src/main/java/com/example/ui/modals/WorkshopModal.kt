package com.example.ui.modals

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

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
    onBuyProp: (ArenaPropDef) -> Unit,
    onSelectTaunt: (TauntDef) -> Unit = {}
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

    var draftFace by remember(profile.customFace) { mutableStateOf(profile.customFace.copy(enabled = true)) }
    var previewSwordId by remember(profile.selectedSkin) { mutableStateOf(profile.selectedSkin) }
    var previewTileId by remember(profile.selectedTileId) { mutableStateOf(profile.selectedTileId) }
    var previewCoinId by remember(profile.selectedCoinStyleId) { mutableStateOf(profile.selectedCoinStyleId) }
    var previewPropId by remember(profile.selectedPropId) { mutableStateOf(profile.selectedPropId) }
    var previewTauntId by remember(profile.deathMessage) {
        mutableStateOf(
            GameCatalog.TAUNT_OPTIONS.find { it.text == profile.deathMessage }?.id
                ?: GameCatalog.TAUNT_OPTIONS.first().id
        )
    }

    val cards: List<WorkshopCardItem> = remember(activeTab, activeSub, profile) {
        when (activeTab) {
            WorkshopTab.FACES -> when (activeSub) {
                WorkshopSubFilter.FIRST -> (0 until FaceCustomizerCatalog.TOTAL_FACE_COUNT).map { idx ->
                    val ex = FaceCustomizerCatalog.getExclusiveFace(idx)
                    val meta = FaceCustomizerCatalog.FACE_SHAPES_META.getOrNull(idx)
                    WorkshopCardItem(
                        key = "face_$idx",
                        label = ex?.name ?: meta?.name ?: "Face ${idx + 1}",
                        metaBadge = ex?.let { "DAY ${it.streakDay} BOSS" } ?: "FACE SHAPE",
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
                        metaBadge = "EYES",
                        isEquipped = profile.customFace.eyeIndex == idx,
                        isOwned = idx in profile.unlockedEyes,
                        price = FaceCustomizerCatalog.getEyeCoinPrice(idx)
                    )
                }
                WorkshopSubFilter.THIRD -> (0 until FaceCustomizerCatalog.MOUTH_SHEET_SPEC.count).map { idx ->
                    WorkshopCardItem(
                        key = "mouth_$idx",
                        label = "Expr ${idx + 1}",
                        metaBadge = "EXPRESSION",
                        isEquipped = profile.customFace.mouthIndex == idx,
                        isOwned = idx in profile.unlockedEmojis,
                        price = FaceCustomizerCatalog.getEmojiCoinPrice(idx)
                    )
                }
                WorkshopSubFilter.FOURTH -> GameCatalog.TAUNT_OPTIONS.map { taunt ->
                    WorkshopCardItem(
                        key = "taunt_${taunt.id}",
                        label = taunt.text,
                        metaBadge = "TAUNT",
                        isEquipped = profile.deathMessage == taunt.text,
                        isOwned = true,
                        price = 0
                    )
                }
            }
            WorkshopTab.SWORDS -> {
                val filtered = when (activeSub) {
                    WorkshopSubFilter.FIRST -> GameCatalog.SWORD_SKINS
                    WorkshopSubFilter.SECOND -> GameCatalog.SWORD_SKINS.filter { it.tier <= 10 }
                    else -> GameCatalog.SWORD_SKINS.filter { it.tier > 10 }
                }
                filtered.map { skin ->
                    val owned = skin.id in profile.unlockedSkins || skin.unlockCoins == 0
                    val swordLv = profile.swordUpgrades[skin.id] ?: 0
                    val dmgPct = ((skin.bonuses.damageMult - 1f) * 100f).roundToInt() + swordLv * 8
                    val check = if (!owned) ProgressionSystem.checkSwordUnlockEligibility(profile, skin) else null
                    WorkshopCardItem(
                        key = skin.id,
                        label = skin.name,
                        metaBadge = "T${skin.tier} · +$dmgPct% DMG",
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
                        metaBadge = "ARENA FLOOR",
                        isEquipped = profile.selectedTileId == tile.id,
                        isOwned = tile.id in profile.unlockedTiles || tile.unlockCoins == 0,
                        price = tile.unlockCoins
                    )
                }
                WorkshopSubFilter.SECOND -> WorkshopDecorCatalog.COIN_STYLES.map { coin ->
                    WorkshopCardItem(
                        key = coin.id,
                        label = coin.name,
                        metaBadge = "COIN DROP",
                        isEquipped = profile.selectedCoinStyleId == coin.id,
                        isOwned = coin.id in profile.unlockedCoinStyles || coin.unlockCoins == 0,
                        price = coin.unlockCoins
                    )
                }
                WorkshopSubFilter.THIRD -> WorkshopDecorCatalog.ARENA_PROPS.map { prop ->
                    WorkshopCardItem(
                        key = prop.id,
                        label = prop.name,
                        metaBadge = "ARENA PROP",
                        isEquipped = profile.selectedPropId == prop.id,
                        isOwned = prop.id in profile.unlockedProps || prop.unlockCoins == 0,
                        price = prop.unlockCoins
                    )
                }
                WorkshopSubFilter.FOURTH -> emptyList()
            }
        }
    }

    val previewItemKey = when (activeTab) {
        WorkshopTab.FACES -> when (activeSub) {
            WorkshopSubFilter.FIRST -> "face_${draftFace.faceIndex}"
            WorkshopSubFilter.SECOND -> "eye_${draftFace.eyeIndex}"
            WorkshopSubFilter.THIRD -> "mouth_${draftFace.mouthIndex}"
            WorkshopSubFilter.FOURTH -> "taunt_$previewTauntId"
        }
        WorkshopTab.SWORDS -> previewSwordId
        WorkshopTab.DECOR -> when (activeSub) {
            WorkshopSubFilter.FIRST -> previewTileId
            WorkshopSubFilter.SECOND -> previewCoinId
            else -> previewPropId
        }
    }

    val focusedCard = cards.find { it.key == previewItemKey } ?: cards.firstOrNull()
    val previewTileDef = remember(previewTileId) { WorkshopDecorCatalog.findTile(previewTileId) }
    val previewCoinDef = remember(previewCoinId) { WorkshopDecorCatalog.findCoinStyle(previewCoinId) }
    val previewPropDef = remember(previewPropId) { WorkshopDecorCatalog.findProp(previewPropId) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ModalBackdrop)
            .clickable(enabled = true, onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val isShort = maxHeight < 380.dp

        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = if (isShort) 7.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isShort) 6.dp else 8.dp)
            ) {
                // 1. TOP BAR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ui_workshop),
                            contentDescription = "Workshop",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(if (isShort) 30.dp else 36.dp)
                        )
                        StudioDisplayTitle(
                            text = "Workshop",
                            fontSize = if (isShort) 21.sp else 25.sp,
                            color = GoldPrimary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioCoinPill(
                            coins = profile.coins,
                            onAddCoins = onAddCoins,
                            addTag = "workshop_add_coins_button"
                        )
                        StudioCloseButton(
                            onClick = onClose,
                            contentDescription = "Close Workshop",
                            tag = "workshop_close_button"
                        )
                    }
                }

                // 2. FOLDER-STYLE TABS + WORKSPACE
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = if (isShort) 54.dp else 62.dp, end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        WorkshopTab.entries.forEach { tab ->
                            val active = activeTab == tab
                            WorkshopFolderTab(
                                tab = tab,
                                active = active,
                                onClick = {
                                    activeTab = tab
                                    activeSub = WorkshopSubFilter.FIRST
                                },
                                modifier = Modifier.weight(if (active) 1.18f else 0.96f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(WorkspaceBg)
                            .border(2.2.dp, GoldTrim.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Sub-Filter Strip
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WellBg)
                                .border(2.dp, ComicInk, RoundedCornerShape(14.dp))
                                .padding(5.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val subIcons = when (activeTab) {
                                WorkshopTab.FACES -> listOf(
                                    Triple(WorkshopSubFilter.FIRST, Icons.Rounded.Face, "Faces"),
                                    Triple(WorkshopSubFilter.SECOND, Icons.Rounded.Visibility, "Eyes"),
                                    Triple(WorkshopSubFilter.THIRD, Icons.Rounded.SentimentSatisfiedAlt, "Mouth"),
                                    Triple(WorkshopSubFilter.FOURTH, Icons.Rounded.ChatBubbleOutline, "Taunt")
                                )
                                WorkshopTab.SWORDS -> listOf(
                                    Triple(WorkshopSubFilter.FIRST, Icons.Rounded.GridView, "All Swords"),
                                    Triple(WorkshopSubFilter.SECOND, Icons.Rounded.Shield, "Core"),
                                    Triple(WorkshopSubFilter.THIRD, Icons.Rounded.AutoAwesome, "Mythic")
                                )
                                WorkshopTab.DECOR -> listOf(
                                    Triple(WorkshopSubFilter.FIRST, Icons.Rounded.GridOn, "Floor Tiles"),
                                    Triple(WorkshopSubFilter.SECOND, Icons.Rounded.MonetizationOn, "Coins"),
                                    Triple(WorkshopSubFilter.THIRD, Icons.Rounded.Park, "Props")
                                )
                            }
                            subIcons.forEachIndexed { idx, (filter, iconVec, desc) ->
                                WorkshopSubFilterButton(
                                    icon = iconVec,
                                    description = desc,
                                    selected = activeSub == filter,
                                    sizeDp = if (isShort) 48 else 52,
                                    tag = "workshop_sub_${activeTab.id}_$idx",
                                    onClick = { activeSub = filter }
                                )
                            }
                        }

                        // Center Live Preview (65% width)
                        Box(
                            modifier = Modifier
                                .weight(0.65f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(WellBg)
                                .border(2.5.dp, GoldTrim.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        ) {
                            WorkshopLivePreview(
                                atlas = atlas,
                                faceConfig = draftFace,
                                swordSkinId = previewSwordId,
                                tileDef = previewTileDef,
                                coinDef = previewCoinDef,
                                propDef = previewPropDef
                            )

                            if (activeTab == WorkshopTab.FACES && activeSub == WorkshopSubFilter.FOURTH) {
                                val previewTauntText = GameCatalog.TAUNT_OPTIONS
                                    .find { it.id == previewTauntId }?.text ?: profile.deathMessage
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(WellBg.copy(alpha = 0.94f))
                                        .border(2.2.dp, GoldTrim, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Taunt Preview",
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "\"$previewTauntText\"",
                                        fontFamily = PoetsenOneFontFamily,
                                        fontSize = 14.sp,
                                        color = GoldPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Top-left preview name + stat/category pill
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(WellBg.copy(alpha = 0.88f))
                                        .border(1.8.dp, TealAccent.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(TealAccent)
                                    )
                                    Text(
                                        text = focusedCard?.label ?: "Live Preview",
                                        fontFamily = PoetsenOneFontFamily,
                                        fontSize = 12.sp,
                                        color = WarmWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                focusedCard?.metaBadge?.let { badge ->
                                    Text(
                                        text = badge,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp,
                                        color = GoldPrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(WellBg.copy(alpha = 0.88f))
                                            .border(1.2.dp, GoldTrim.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Right Selection Panel (35% width)
                        Column(
                            modifier = Modifier
                                .weight(0.35f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(PanelBgBottom)
                                .border(2.2.dp, ComicInk, RoundedCornerShape(16.dp))
                                .padding(7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (activeTab == WorkshopTab.FACES && activeSub == WorkshopSubFilter.FOURTH) {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    contentPadding = PaddingValues(2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    items(cards, key = { it.key }) { item ->
                                        WorkshopTauntRowCard(
                                            item = item,
                                            isPreviewed = item.key == previewItemKey,
                                            onClick = {
                                                previewTauntId = item.key.removePrefix("taunt_")
                                            }
                                        )
                                    }
                                }
                            } else {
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
                                        WorkshopGridCard(
                                            item = item,
                                            isPreviewed = item.key == previewItemKey,
                                            activeTab = activeTab,
                                            activeSub = activeSub,
                                            atlas = atlas,
                                            onClick = {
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
                                                            else -> draftFace.copy(enabled = true, mouthIndex = idx)
                                                        }
                                                    }
                                                    WorkshopTab.SWORDS -> previewSwordId = item.key
                                                    WorkshopTab.DECOR -> when (activeSub) {
                                                        WorkshopSubFilter.FIRST -> previewTileId = item.key
                                                        WorkshopSubFilter.SECOND -> previewCoinId = item.key
                                                        else -> previewPropId = item.key
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }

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
                                            WorkshopTab.FACES -> {
                                                if (activeSub == WorkshopSubFilter.FOURTH) {
                                                    val tauntId = t.key.removePrefix("taunt_")
                                                    GameCatalog.TAUNT_OPTIONS.find { it.id == tauntId }?.let(onSelectTaunt)
                                                } else {
                                                    onSelectFaceConfig(draftFace.copy(enabled = true))
                                                }
                                            }
                                            WorkshopTab.SWORDS -> onSelectSword(t.key)
                                            WorkshopTab.DECOR -> when (activeSub) {
                                                WorkshopSubFilter.FIRST -> onSelectTile(t.key)
                                                WorkshopSubFilter.SECOND -> onSelectCoinStyle(t.key)
                                                else -> onSelectProp(t.key)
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
                                                else -> onBuyProp(WorkshopDecorCatalog.findProp(t.key))
                                            }
                                        }
                                    }
                                },
                                enabled = !isEquipped && (isOwned || (exDay == null && (target?.lockedHint != null || profile.coins >= price))),
                                topColor = when {
                                    isEquipped -> EmeraldTop
                                    isOwned -> TealAccent
                                    else -> GoldPrimary
                                },
                                bottomColor = when {
                                    isEquipped -> EmeraldBottom
                                    isOwned -> TealDeep
                                    else -> GoldAmber
                                },
                                horizontalPadding = 10.dp,
                                tag = "workshop_action_button",
                                modifier = Modifier
                                    .fillMaxWidth(0.94f)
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
}
