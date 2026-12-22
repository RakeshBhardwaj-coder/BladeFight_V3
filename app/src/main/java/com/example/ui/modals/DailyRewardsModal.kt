package com.example.ui.modals

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.components.tutorialTarget
import com.example.ui.theme.*

@Composable
fun DailyRewardsModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onClaimDailyReward: () -> Unit,
    onClose: () -> Unit
) {
    val streakStatus = remember(profile.dailyStreakDay, profile.lastDailyClaimEpochDay) {
        ProgressionSystem.getDailyStreakStatus(profile)
    }
    val day3FaceBmp = remember { atlas.getFaceCellBitmap(35).asImageBitmap() }
    val day5FaceBmp = remember { atlas.getFaceCellBitmap(36).asImageBitmap() }
    val day7FaceBmp = remember { atlas.getFaceCellBitmap(37).asImageBitmap() }
    val previewSword = remember(profile.unlockedSkins) {
        GameCatalog.SWORD_SKINS.firstOrNull { it.id !in profile.unlockedSkins }
            ?: GameCatalog.SWORD_SKINS.last()
    }
    val previewSwordBmp = remember(previewSword.id) {
        atlas.getSwordBitmap(previewSword.id).asImageBitmap()
    }

    ModalFrame(
        title = "7-Day Streak",
        subtitle = if (streakStatus.streakBroken) {
            "Streak missed — starting fresh from Day 1!"
        } else {
            "Day 1/2/4/6: Coins · Day 3 Wood, Day 5 Reptile, Day 7 Lion!"
        },
        icon = Icons.Rounded.CardGiftcard,
        coins = profile.coins,
        onClose = onClose
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Days 1..6 in 2 clean rows of 3 cards
            for (rowIndex in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (colIndex in 0..2) {
                        val reward = ProgressionSystem.DAILY_REWARDS[rowIndex * 3 + colIndex]
                        val cardBmp = when (reward.exclusiveFaceIndex) {
                            35 -> day3FaceBmp
                            36 -> day5FaceBmp
                            37 -> day7FaceBmp
                            else -> day3FaceBmp
                        }
                        DailyDayCard(
                            reward = reward,
                            status = streakStatus,
                            previewFaceBmp = cardBmp,
                            previewSwordBmp = previewSwordBmp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Day 7 Grand Finale Full-Width Card (Exclusive White Lion Boss Face)
            val day7 = ProgressionSystem.DAILY_REWARDS.last()
            val day7Claimed = !streakStatus.canClaimToday && streakStatus.claimedDaysInCycle >= 7
            val day7Ready = streakStatus.canClaimToday && streakStatus.currentDay == 7
            CartoonCard(
                bgColor = when {
                    day7Ready -> Color(0xFF3E310B)
                    day7Claimed -> Color(0xFF193529)
                    else -> Color(0xFF1E293B)
                },
                borderColor = when {
                    day7Ready -> GoldPrimary
                    day7Claimed -> EmeraldTop
                    else -> ComicInk
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(WellBg)
                                .border(2.dp, GoldPrimary, RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = day7FaceBmp,
                                contentDescription = day7.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Column {
                            Text(
                                text = "DAY 7 EXCLUSIVE BOSS FACE",
                                fontFamily = FredokaFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = day7.title,
                                fontFamily = ChangaOneFontFamily,
                                fontSize = 21.sp,
                                color = WarmWhite
                            )
                            Text(
                                text = "Keep your 7-day streak unbroken!",
                                fontSize = 11.sp,
                                color = MutedSlate
                            )
                        }
                    }

                    if (day7Claimed) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldTop)
                                .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "CLAIMED",
                                fontFamily = FredokaFontFamily,
                                fontSize = 11.sp,
                                color = EmeraldDarkText
                            )
                        }
                    } else if (day7Ready) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(GoldPrimary)
                                .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "READY!",
                                fontFamily = FredokaFontFamily,
                                fontSize = 11.sp,
                                color = GoldDarkText
                            )
                        }
                    }
                }
            }

            // Primary Claim CTA: custom glossy yellow CLAIM button when ready
            if (streakStatus.canClaimToday) {
                val todayReward = ProgressionSystem.DAILY_REWARDS[streakStatus.currentDay - 1]
                val claimClickSfx = LocalClickSound.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = "Day ${todayReward.day}: ${todayReward.title}",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = GoldPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .width(156.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                claimClickSfx()
                                onClaimDailyReward()
                            }
                            .tutorialTarget("daily_claim_button")
                            .testTag("daily_claim_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.example.R.drawable.btn_ui_claim),
                            contentDescription = "Claim Day ${todayReward.day} Reward",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                ArcadeButton(
                    onClick = onClaimDailyReward,
                    enabled = false,
                    topColor = CardBgHover,
                    bottomColor = CardBg,
                    tag = "daily_claim_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .tutorialTarget("daily_claim_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Claimed Today · Return Tomorrow!",
                        fontFamily = FredokaFontFamily,
                        fontSize = 15.sp,
                        color = MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyDayCard(
    reward: DailyRewardDef,
    status: DailyStreakStatus,
    previewFaceBmp: androidx.compose.ui.graphics.ImageBitmap,
    previewSwordBmp: androidx.compose.ui.graphics.ImageBitmap,
    modifier: Modifier = Modifier
) {
    val isClaimed = reward.day <= status.claimedDaysInCycle
    val isTodayReady = status.canClaimToday && reward.day == status.currentDay

    val isExclusive = reward.kind == DailyRewardKind.EXCLUSIVE_FACE || reward.kind == DailyRewardKind.NEW_FACE
    val bg = when {
        isTodayReady -> Color(0xFF3E310B)
        isClaimed -> Color(0xFF193529)
        reward.kind != DailyRewardKind.COINS -> Color(0xFF1B2B45)
        else -> CardBg
    }
    val border = when {
        isTodayReady -> GoldPrimary
        isClaimed -> EmeraldTop
        isExclusive -> SkyTop
        reward.kind == DailyRewardKind.NEW_SWORD -> ArcadeOrangeTop
        else -> ComicInk
    }

    CartoonCard(
        bgColor = bg,
        borderColor = border,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "DAY ${reward.day}",
                    fontFamily = FredokaFontFamily,
                    fontSize = 11.sp,
                    color = if (isTodayReady) GoldPrimary else if (isClaimed) EmeraldTop else MutedSlate
                )
                if (isClaimed) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Claimed",
                        tint = EmeraldTop,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WellBg)
                    .border(1.5.dp, ComicInk, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (reward.kind) {
                    DailyRewardKind.EXCLUSIVE_FACE, DailyRewardKind.NEW_FACE -> Image(
                        bitmap = previewFaceBmp,
                        contentDescription = reward.title,
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Fit
                    )
                    DailyRewardKind.NEW_SWORD -> Image(
                        bitmap = previewSwordBmp,
                        contentDescription = "New Sword",
                        modifier = Modifier.size(36.dp),
                        contentScale = ContentScale.Fit
                    )
                    DailyRewardKind.COINS -> Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary)
                            .border(2.dp, GoldDarkText, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$",
                            fontFamily = ChangaOneFontFamily,
                            fontSize = 16.sp,
                            color = GoldDarkText
                        )
                    }
                }
            }

            Text(
                text = reward.title,
                fontFamily = ChangaOneFontFamily,
                fontSize = 14.sp,
                color = when {
                    isTodayReady -> GoldPrimary
                    isExclusive -> SkyTop
                    reward.kind == DailyRewardKind.NEW_SWORD -> ArcadeOrangeTop
                    else -> WarmWhite
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = reward.subtitle,
                fontSize = 10.sp,
                color = SubtleSlate,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
