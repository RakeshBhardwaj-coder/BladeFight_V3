package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.tutorialTarget
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun ModalFrame(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    coins: Int? = null,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8090D16))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 430.dp
        val maxModalH = maxHeight * 0.94f

        CartoonPanel(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .heightIn(max = maxModalH)
                .clickable(enabled = false) {}
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x66101521))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardBg)
                            .border(2.dp, ComicInk, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompact) 19.sp else 21.sp,
                            color = WarmWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (coins != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(WellBg)
                                .border(2.dp, ComicInk, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            GoldCoinDot(size = 16.dp)
                            Text("%,d".format(coins), fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, fontWeight = FontWeight.Black, color = GoldPrimary)
                        }
                    }
                    ArcadeIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = onClose,
                        tag = "modal_close_button"
                    )
                }
            }

            HorizontalDivider(thickness = 2.5.dp, color = ComicInk)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(14.dp),
                content = content
            )
        }
    }
}

@Composable
fun ArenasModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onSelectMap: (String) -> Unit,
    onUnlockWithCoins: (ArenaMapDef) -> Unit,
    onUnlockWithReward: (ArenaMapDef) -> Unit,
    onAddCoinsWithAd: () -> Unit,
    onClose: () -> Unit
) {
    ModalFrame(
        title = "Battle Arenas",
        subtitle = "Choose your battleground theme",
        icon = Icons.Rounded.Map,
        coins = profile.coins,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Owned: ${profile.unlockedMaps.size}/${GameCatalog.ARENA_MAPS.size}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = GoldPrimary
            )
            val nextAdCoins = ProgressionSystem.nextRewardedCoinAmount(profile.rewardedWatchCount)
            ArcadeButton(
                onClick = onAddCoinsWithAd,
                topColor = GoldPrimary,
                bottomColor = GoldAmber,
                tag = "arenas_add_coins_ad_button",
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = GoldDarkText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                GoldCoinDot(size = 15.dp)
                Spacer(Modifier.width(4.dp))
                Text("Watch Ad +$nextAdCoins", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = GoldDarkText, maxLines = 1)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
        ) {
            items(GameCatalog.ARENA_MAPS, key = { it.id }) { map ->
                val unlocked = map.id in profile.unlockedMaps || map.unlockCoins == 0
                val selected = profile.selectedMap == map.id
                val adDone = profile.adProgress["map_${map.id}"] ?: 0
                val texBmp = remember(map.id) { atlas.getArenaPatternBitmap(map.id)?.asImageBitmap() }

                CartoonCard(
                    borderColor = if (selected) GoldPrimary else ComicInk,
                    bgColor = if (selected) CardBgHover else CardBg
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(map.bgPrimary))
                                .border(2.dp, Color(map.borderColor), RoundedCornerShape(12.dp))
                        ) {
                            if (texBmp != null) {
                                Image(
                                    bitmap = texBmp,
                                    contentDescription = map.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Text(
                                text = map.theme,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = WarmWhite,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC101521))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = map.name,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = WarmWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (unlocked) {
                            ArcadeButton(
                                onClick = { onSelectMap(map.id) },
                                topColor = if (selected) EmeraldTop else CardBgHover,
                                bottomColor = if (selected) EmeraldBottom else CardBg,
                                tag = "select_arena_${map.id}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tutorialTarget("select_arena_${map.id}")
                            ) {
                                Text(
                                    text = if (selected) "Selected" else "Select",
                                    fontFamily = FredokaFontFamily,
                                    fontSize = 14.sp,
                                    color = if (selected) EmeraldDarkText else WarmWhite
                                )
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ArcadeButton(
                                    onClick = { onUnlockWithCoins(map) },
                                    enabled = profile.coins >= map.unlockCoins,
                                    topColor = GoldPrimary,
                                    bottomColor = GoldAmber,
                                    horizontalPadding = 6.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    GoldCoinDot(size = 13.dp)
                                    Spacer(Modifier.width(3.dp))
                                    Text("${map.unlockCoins}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = GoldDarkText, maxLines = 1)
                                }
                                ArcadeButton(
                                    onClick = { onUnlockWithReward(map) },
                                    topColor = SkyTop,
                                    bottomColor = SkyBottom,
                                    horizontalPadding = 6.dp,
                                    tag = "watch_ad_arena_${map.id}",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch Ad", tint = WarmWhite, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    val adLabel = if (map.unlockAds > 1) "Ad $adDone/${map.unlockAds}" else "Watch Ad"
                                    Text(adLabel, fontFamily = FredokaFontFamily, fontSize = 11.sp, color = WarmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
fun SwordsArmoryModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onSelectSkin: (String) -> Unit,
    onUnlockWithCoins: (SwordSkinDef) -> Unit,
    onUnlockWithAd: (SwordSkinDef) -> Unit,
    onUpgradeSword: (SwordSkinDef) -> Unit,
    onUpgradeSwordWithAd: (SwordSkinDef) -> Unit,
    onShowLockedMessage: (String) -> Unit,
    onAddCoinsWithAd: () -> Unit,
    onClose: () -> Unit
) {
    val nextAdCoins = ProgressionSystem.nextRewardedCoinAmount(profile.rewardedWatchCount)
    val nextLockedSword = remember(profile.unlockedSkins) {
        GameCatalog.SWORD_SKINS.firstOrNull { it.id !in profile.unlockedSkins && it.unlockCoins > 0 }
    }

    ModalFrame(
        title = "Sword Armory",
        subtitle = "Upgrade & unlock blades one by one",
        icon = Icons.Rounded.Hardware,
        coins = profile.coins,
        onClose = onClose
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Owned: ${profile.unlockedSkins.size}/${GameCatalog.SWORD_SKINS.size} · LV.${profile.accountLevel}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = GoldPrimary,
                maxLines = 1
            )
            ArcadeButton(
                onClick = onAddCoinsWithAd,
                topColor = GoldPrimary,
                bottomColor = GoldAmber,
                tag = "armory_add_coins_ad_button",
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = GoldDarkText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                GoldCoinDot(size = 14.dp)
                Spacer(Modifier.width(4.dp))
                Text("+$nextAdCoins", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = GoldDarkText, maxLines = 1)
            }
        }

        // Compact Next Blade mastery goal bar (keeps player motivated!)
        if (nextLockedSword != null) {
            val goal = ProgressionSystem.checkSwordUnlockEligibility(profile, nextLockedSword)
            val prevLvDone = goal.previousUpgraded
            val acctLvDone = profile.accountLevel >= goal.requiredAccountLevel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WellBg)
                    .border(2.dp, if (goal.canUnlock) EmeraldTop else ComicInk, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (goal.canUnlock) Icons.Rounded.LockOpen else Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = if (goal.canUnlock) EmeraldTop else GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (goal.canUnlock) "READY: ${nextLockedSword.name}" else "NEXT: ${nextLockedSword.name}",
                        fontFamily = FredokaFontFamily,
                        fontSize = 12.sp,
                        color = if (goal.canUnlock) EmeraldTop else WarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    goal.previousSword?.let { prev ->
                        Text(
                            text = if (prevLvDone) "✓ T${prev.tier} LV.2" else "T${prev.tier} LV.2",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (prevLvDone) EmeraldTop else RoseDanger,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xAA0B111E))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (acctLvDone) "✓ LV.${goal.requiredAccountLevel}" else "LV.${profile.accountLevel}/${goal.requiredAccountLevel}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = if (acctLvDone) EmeraldTop else GoldPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xAA0B111E))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 178.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
        ) {
            items(GameCatalog.SWORD_SKINS, key = { it.id }) { skin ->
                val unlocked = skin.id in profile.unlockedSkins || skin.unlockCoins == 0
                val selected = profile.selectedSkin == skin.id
                val swordLv = profile.swordUpgrades[skin.id] ?: 0
                val upgradeCost = ProgressionSystem.swordUpgradeCost(swordLv)
                val canAffordUpgrade = profile.coins >= upgradeCost
                val unlockCheck = ProgressionSystem.checkSwordUnlockEligibility(profile, skin)
                val reqAccountLv = unlockCheck.requiredAccountLevel
                val swordBmp = remember(skin.id) { atlas.getSwordBitmap(skin.id).asImageBitmap() }

                CartoonCard(
                    borderColor = when {
                        selected -> EmeraldTop
                        !unlocked && !unlockCheck.canUnlock -> Color(0xFF334155)
                        !unlocked && unlockCheck.canUnlock -> GoldPrimary
                        else -> ComicInk
                    },
                    bgColor = when {
                        selected -> CardBgHover
                        !unlocked && !unlockCheck.canUnlock -> Color(0xFF141C2B)
                        else -> CardBg
                    }
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WellBg)
                                    .border(
                                        2.dp,
                                        if (!unlocked && !unlockCheck.canUnlock) Color(0xFF475569) else Color(skin.edgeColor),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = swordBmp,
                                    contentDescription = skin.name,
                                    alpha = if (!unlocked && !unlockCheck.canUnlock) 0.45f else 1f,
                                    modifier = Modifier.size(48.dp)
                                )
                                if (!unlocked && !unlockCheck.canUnlock) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color(0xDD0B111E))
                                            .padding(vertical = 1.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "LV.$reqAccountLv",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = GoldPrimary
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (unlocked) "TIER ${skin.tier} · LV.${swordLv + 1}" else "TIER ${skin.tier} · REQ LV.$reqAccountLv",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (!unlocked && !unlockCheck.canUnlock) SubtleSlate else Color(skin.edgeColor),
                                    maxLines = 1
                                )
                                Text(skin.name, fontFamily = FredokaFontFamily, fontSize = 15.sp, color = WarmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val dmgPct = ((skin.bonuses.damageMult - 1f) * 100f).roundToInt() + swordLv * 8
                                Text("+$dmgPct% DMG · +${skin.bonuses.rangeBonus.toInt()} Rng", fontSize = 11.sp, color = MutedSlate)
                            }
                        }

                        if (unlocked) {
                            // Clear prominent Upgrade Cost strip so players always see exactly how many coins are needed
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WellBg)
                                    .border(
                                        1.5.dp,
                                        if (canAffordUpgrade) GoldPrimary.copy(alpha = 0.7f) else RoseDanger.copy(alpha = 0.6f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Upgrade Cost",
                                    fontFamily = FredokaFontFamily,
                                    fontSize = 11.5.sp,
                                    color = MutedSlate,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    GoldCoinDot(size = 14.dp)
                                    Text(
                                        text = "%,d".format(upgradeCost),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (canAffordUpgrade) GoldPrimary else RoseDanger,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Strictly two balanced options side by side: Equip (green) and Upgrade / Watch Ad
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ArcadeButton(
                                    onClick = { onSelectSkin(skin.id) },
                                    topColor = EmeraldTop,
                                    bottomColor = EmeraldBottom,
                                    horizontalPadding = 6.dp,
                                    tag = "equip_sword_${skin.id}",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = if (selected) "Equipped" else "Equip",
                                        fontFamily = FredokaFontFamily,
                                        fontSize = 12.5.sp,
                                        color = EmeraldDarkText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (canAffordUpgrade) {
                                    ArcadeButton(
                                        onClick = { onUpgradeSword(skin) },
                                        topColor = GoldPrimary,
                                        bottomColor = GoldAmber,
                                        horizontalPadding = 6.dp,
                                        tag = "upgrade_sword_${skin.id}",
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Upgrade, contentDescription = null, tint = GoldDarkText, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "Upgrade",
                                            fontFamily = FredokaFontFamily,
                                            fontSize = 12.sp,
                                            color = GoldDarkText,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    // Short on coins -> bright Watch Ad upgrade button
                                    ArcadeButton(
                                        onClick = { onUpgradeSwordWithAd(skin) },
                                        topColor = SkyTop,
                                        bottomColor = SkyBottom,
                                        horizontalPadding = 6.dp,
                                        tag = "upgrade_sword_ad_${skin.id}",
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch Ad to Upgrade", tint = WarmWhite, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "Watch Ad",
                                            fontFamily = FredokaFontFamily,
                                            fontSize = 11.5.sp,
                                            color = WarmWhite,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else if (!unlockCheck.canUnlock) {
                            // Locked sequentially or by account level -> clear clickable lock card with exact reason
                            ArcadeButton(
                                onClick = { onShowLockedMessage(unlockCheck.message) },
                                topColor = Color(0xFF334155),
                                bottomColor = Color(0xFF1E293B),
                                horizontalPadding = 6.dp,
                                tag = "locked_sword_${skin.id}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = "Locked", tint = GoldPrimary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                val lockLabel = when {
                                    !unlockCheck.previousOwned -> "Unlock ${unlockCheck.previousSword?.name ?: "Prev"} First"
                                    !unlockCheck.previousUpgraded -> "Upgrade T${unlockCheck.previousSword?.tier} to LV.2 First"
                                    else -> "Need Level $reqAccountLv"
                                }
                                Text(
                                    text = lockLabel,
                                    fontFamily = FredokaFontFamily,
                                    fontSize = 11.sp,
                                    color = GoldPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            // Eligible next blade: Coin price beside Watch Ad button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ArcadeButton(
                                    onClick = { onUnlockWithCoins(skin) },
                                    enabled = profile.coins >= skin.unlockCoins,
                                    topColor = GoldPrimary,
                                    bottomColor = GoldAmber,
                                    horizontalPadding = 6.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    GoldCoinDot(size = 13.dp)
                                    Spacer(Modifier.width(3.dp))
                                    Text("${skin.unlockCoins}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = GoldDarkText, maxLines = 1)
                                }
                                ArcadeButton(
                                    onClick = { onUnlockWithAd(skin) },
                                    topColor = SkyTop,
                                    bottomColor = SkyBottom,
                                    horizontalPadding = 6.dp,
                                    tag = "watch_ad_sword_${skin.id}",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch Ad", tint = WarmWhite, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Watch Ad", fontFamily = FredokaFontFamily, fontSize = 11.sp, color = WarmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
