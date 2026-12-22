package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LeaderboardEntryEntity
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun ShopModal(
    profile: PlayerProfile,
    onClaimCoins: () -> Unit,
    onBuyWithCoins: (ShopUpgradeDef) -> Unit,
    onWatchAdBoost: (ShopUpgradeDef) -> Unit,
    onClose: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        ModalFrame(
            title = "Coins & Boosts",
            icon = Icons.Rounded.Bolt,
            coins = profile.coins,
            onClose = onClose
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isLandscape) 2 else 1),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Coin Section
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CartoonCard(
                        bgColor = Color(0xFF23392E),
                        borderColor = GoldPrimary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WellBg)
                                        .border(2.dp, GoldPrimary, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GoldCoinDot(size = 26.dp)
                                }
                                val nextReward = ProgressionSystem.nextRewardedCoinAmount(profile.rewardedWatchCount)
                                Column {
                                    Text(
                                        text = "Coins",
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = WarmWhite,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "+$nextReward",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = GoldPrimary
                                    )
                                }
                            }

                            val nextAdCoins = ProgressionSystem.nextRewardedCoinAmount(profile.rewardedWatchCount)
                            ArcadeButton(
                                onClick = onClaimCoins,
                                topColor = GoldPrimary,
                                bottomColor = GoldAmber,
                                tag = "shop_rewarded_coins_button",
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = "Watch Ad",
                                    tint = GoldDarkText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                GoldCoinDot(size = 15.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "+$nextAdCoins",
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = GoldDarkText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 2. Power Boost Section Header
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FlashOn,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Power Boost",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WarmWhite
                        )
                    }
                }

                // 3. Power Boost Grid (2x2 Landscape / 1x1 Portrait)
                items(GameCatalog.SHOP_UPGRADES, key = { it.id }) { upg ->
                    val lv = profile.shopUpgrades[upg.id] ?: 0
                    val isMax = lv >= upg.maxLevel
                    val coinCost = upg.coinCosts.getOrElse(lv) { 0 }
                    val (statIcon, statTint) = powerBoostVisuals(upg.id)

                    CartoonCard(
                        borderColor = if (isMax) GoldPrimary else ComicInk,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(11.dp)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WellBg)
                                        .border(2.dp, statTint, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = statIcon,
                                        contentDescription = upg.name,
                                        tint = statTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = upg.name,
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = WarmWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (step in 1..upg.maxLevel) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(if (step <= lv) statTint else WellBg)
                                                    .border(1.dp, ComicInk, RoundedCornerShape(4.dp))
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EmeraldTop.copy(alpha = 0.16f))
                                        .border(1.5.dp, EmeraldTop, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = upg.statBadge,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = EmeraldTop,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (isMax) {
                                ArcadeButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Maxed",
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "MAX",
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = GoldPrimary
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ArcadeButton(
                                        onClick = { onBuyWithCoins(upg) },
                                        enabled = profile.coins >= coinCost,
                                        topColor = GoldPrimary,
                                        bottomColor = GoldAmber,
                                        tag = "boost_coins_${upg.id}",
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        GoldCoinDot(size = 15.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "$coinCost",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = GoldDarkText,
                                            maxLines = 1
                                        )
                                    }

                                    ArcadeButton(
                                        onClick = { onWatchAdBoost(upg) },
                                        topColor = SkyTop,
                                        bottomColor = SkyBottom,
                                        tag = "boost_ad_${upg.id}",
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayCircle,
                                            contentDescription = "Watch Ad",
                                            tint = WarmWhite,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Watch Ad",
                                            fontFamily = FredokaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = WarmWhite,
                                            maxLines = 1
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

private fun powerBoostVisuals(upgradeId: String): Pair<ImageVector, Color> = when (upgradeId) {
    "forge" -> Icons.Rounded.LocalFireDepartment to ArcadeOrangeTop
    "blades" -> Icons.Rounded.Hardware to SkyTop
    "boots" -> Icons.Rounded.Speed to EmeraldTop
    else -> Icons.Rounded.Bolt to VioletAccent
}

@Composable
fun LeaderboardModal(
    profile: PlayerProfile,
    entries: List<LeaderboardEntryEntity>,
    onClose: () -> Unit
) {
    // Rank strictly by highest account level (winner = highest level); kills displayed for show only
    val rankedPlayers = remember(entries) {
        entries
            .groupBy { it.playerName }
            .values
            .map { playerRows ->
                playerRows.maxWith(compareBy<LeaderboardEntryEntity> { it.accountLevel }.thenBy { it.kills })
            }
            .sortedWith(compareByDescending<LeaderboardEntryEntity> { it.accountLevel }.thenByDescending { it.kills })
    }

    ModalFrame(
        title = "High Score",
        subtitle = "Online Players · Highest Level Wins",
        icon = Icons.Rounded.EmojiEvents,
        onClose = onClose
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (rankedPlayers.isEmpty()) {
                item {
                    CartoonWell(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(
                            text = "No online players synced yet. Connect online to see real players ranked by level!",
                            fontSize = 14.sp,
                            color = MutedSlate,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(rankedPlayers) { idx, row ->
                    val isWinner = idx == 0
                    CartoonCard(
                        bgColor = if (isWinner) Color(0xFF312A16) else CardBg,
                        borderColor = if (isWinner) GoldPrimary else ComicInk,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isWinner) GoldPrimary else WellBg)
                                        .border(2.dp, ComicInk, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isWinner) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Winner", tint = GoldDarkText, modifier = Modifier.size(20.dp))
                                    } else {
                                        Text(
                                            text = "#${idx + 1}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = WarmWhite
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = row.playerName,
                                        fontFamily = FredokaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = if (isWinner) GoldPrimary else WarmWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isWinner) {
                                        Text(
                                            text = "WINNER",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.sp,
                                            color = EmeraldTop
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(WellBg)
                                        .border(1.5.dp, if (isWinner) GoldPrimary else SkyTop, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "LV.${row.accountLevel}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                        color = if (isWinner) GoldPrimary else SkyTop
                                    )
                                }
                                Text(
                                    text = "${row.kills}K",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MutedSlate
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
