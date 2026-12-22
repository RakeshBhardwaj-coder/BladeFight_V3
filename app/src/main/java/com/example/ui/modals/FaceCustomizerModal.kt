package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun FaceCustomizerModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onPurchaseBundle: (CustomFaceConfig, Int?, Int?, Int?, Int) -> Unit,
    onSaveCustomFace: (CustomFaceConfig) -> Unit,
    onEquipTaunt: (TauntDef) -> Unit,
    onPurchaseTaunt: (TauntDef) -> Unit,
    onClaimFreeCoins: () -> Unit,
    onClose: () -> Unit
) {
    var draft by remember(profile.customFace) { mutableStateOf(profile.customFace) }
    var activeTab by remember { mutableStateOf("faces") }

    val previewBmp = remember(draft) {
        atlas.getCustomFaceBitmap(draft.copy(enabled = true), 220).asImageBitmap()
    }

    val isFaceUnlocked = draft.faceIndex in profile.unlockedFaces
    val isEyeUnlocked = draft.eyeIndex in profile.unlockedEyes
    val isEmojiUnlocked = draft.mouthIndex in profile.unlockedEmojis

    val facePrice = if (isFaceUnlocked) 0 else FaceCustomizerCatalog.getFaceCoinPrice(draft.faceIndex)
    val eyePrice = if (isEyeUnlocked) 0 else FaceCustomizerCatalog.getEyeCoinPrice(draft.eyeIndex)
    val emojiPrice = if (isEmojiUnlocked) 0 else FaceCustomizerCatalog.getEmojiCoinPrice(draft.mouthIndex)
    val bundleCost = facePrice + eyePrice + emojiPrice
    val allUnlocked = isFaceUnlocked && isEyeUnlocked && isEmojiUnlocked
    val nextAdCoins = ProgressionSystem.nextRewardedCoinAmount(profile.rewardedWatchCount)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        val exclusiveFaceDef = FaceCustomizerCatalog.getExclusiveFace(draft.faceIndex)
        val isExclusiveFaceLocked = !isFaceUnlocked && exclusiveFaceDef != null

        ModalFrame(
            title = "Face Studio",
            subtitle = "38 Faces · 20 Eyes · 25 Expressions",
            icon = Icons.Rounded.Face,
            coins = profile.coins,
            onClose = onClose
        ) {
            val previewAndControls: @Composable (Modifier) -> Unit = { mod ->
                CartoonCard(modifier = mod) {
                    Column(
                        modifier = Modifier
                            .padding(10.dp)
                            .fillMaxWidth()
                            .then(if (isLandscape) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CartoonWell(modifier = Modifier.size(if (isLandscape) 86.dp else 90.dp)) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = "Face Preview",
                                    modifier = Modifier.fillMaxSize().padding(6.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Tint Swatches (with 48dp accessible hit box around inner circle)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    FaceCustomizerCatalog.FACE_TINT_OPTIONS.forEach { tint ->
                                        val selectedTint = draft.faceTint == tint.id
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable { draft = draft.copy(enabled = true, faceTint = tint.id) }
                                                .padding(3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(tint.colorHex?.let { Color(it) } ?: Color(0xFF475569))
                                                    .border(if (selectedTint) 3.dp else 1.5.dp, if (selectedTint) GoldPrimary else ComicInk, CircleShape)
                                            )
                                        }
                                    }
                                }

                                // Eye Scale Slider
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Eye Scale", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                                        Text("${(draft.eyeScale * 100).roundToInt()}%", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = GoldPrimary)
                                    }
                                    Slider(
                                        value = draft.eyeScale,
                                        onValueChange = { draft = draft.copy(enabled = true, eyeScale = it) },
                                        valueRange = 0.72f..1.30f,
                                        colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = ArcadeOrangeTop)
                                    )
                                }
                            }
                        }

                        // Equal-size, balanced action buttons: Mix, Unlock, Watch Ad (or Mix & Equip)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArcadeButton(
                                onClick = {
                                    val rf = Random.nextInt(FaceCustomizerCatalog.FACE_SHEET_SPEC.count)
                                    val re = Random.nextInt(FaceCustomizerCatalog.EYE_SHEET_SPEC.count)
                                    val rm = Random.nextInt(FaceCustomizerCatalog.MOUTH_SHEET_SPEC.count)
                                    draft = draft.copy(
                                        enabled = true,
                                        faceIndex = rf,
                                        eyeIndex = re,
                                        mouthIndex = rm,
                                        faceTint = FaceCustomizerCatalog.detectTintForFaceIndex(rf)
                                    )
                                },
                                topColor = SkyTop,
                                bottomColor = SkyBottom,
                                horizontalPadding = 6.dp,
                                tag = "mix_face_button",
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Casino, contentDescription = "Mix", tint = WarmWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Mix",
                                    fontFamily = FredokaFontFamily,
                                    fontSize = 12.sp,
                                    color = WarmWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isExclusiveFaceLocked) {
                                ArcadeButton(
                                    onClick = {},
                                    enabled = false,
                                    topColor = Color(0xFF28354E),
                                    bottomColor = CardBg,
                                    horizontalPadding = 8.dp,
                                    tag = "exclusive_streak_badge",
                                    modifier = Modifier
                                        .weight(1.6f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Day ${exclusiveFaceDef!!.streakDay} Streak Reward",
                                        fontFamily = FredokaFontFamily,
                                        fontSize = 12.sp,
                                        color = GoldPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else if (!allUnlocked) {
                                ArcadeButton(
                                    onClick = {
                                        onPurchaseBundle(
                                            draft,
                                            if (!isFaceUnlocked) draft.faceIndex else null,
                                            if (!isEyeUnlocked) draft.eyeIndex else null,
                                            if (!isEmojiUnlocked) draft.mouthIndex else null,
                                            bundleCost
                                        )
                                    },
                                    enabled = profile.coins >= bundleCost,
                                    topColor = GoldPrimary,
                                    bottomColor = GoldAmber,
                                    horizontalPadding = 6.dp,
                                    tag = "buy_face_bundle",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    GoldCoinDot(size = 12.dp)
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$bundleCost",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        color = GoldDarkText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                ArcadeButton(
                                    onClick = onClaimFreeCoins,
                                    topColor = EmeraldTop,
                                    bottomColor = EmeraldBottom,
                                    horizontalPadding = 6.dp,
                                    tag = "face_add_coins_ad_button",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch Ad", tint = EmeraldDarkText, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "+$nextAdCoins",
                                        fontFamily = FredokaFontFamily,
                                        fontSize = 12.sp,
                                        color = EmeraldDarkText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                ArcadeButton(
                                    onClick = { onSaveCustomFace(draft.copy(enabled = true)) },
                                    topColor = EmeraldTop,
                                    bottomColor = EmeraldBottom,
                                    horizontalPadding = 6.dp,
                                    tag = "equip_face_button",
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = "Equip",
                                        fontFamily = FredokaFontFamily,
                                        fontSize = 13.sp,
                                        color = EmeraldDarkText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val tabsAndGrid: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category Tabs
                    CartoonWell(modifier = Modifier.fillMaxWidth().padding(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("faces" to "Faces", "eyes" to "Eyes", "mouths" to "Emoji", "taunts" to "Taunts").forEach { (id, label) ->
                                val active = activeTab == id
                                ArcadeButton(
                                    onClick = { activeTab = id },
                                    topColor = if (active) ArcadeOrangeTop else CardBg,
                                    bottomColor = if (active) ArcadeOrangeBottom else CardBg,
                                    horizontalPadding = 4.dp,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(label, fontFamily = FredokaFontFamily, fontSize = 12.sp, color = WarmWhite, maxLines = 1)
                                }
                            }
                        }
                    }

                    // Smoothly scrollable grid / taunts filling remaining height
                    if (activeTab == "taunts") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GameCatalog.TAUNT_OPTIONS.forEach { taunt ->
                                val unlocked = taunt.id in profile.unlockedTaunts || taunt.coinCost == 0
                                val equipped = profile.deathMessage == taunt.text
                                CartoonCard(
                                    borderColor = if (equipped) GoldPrimary else ComicInk,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "\"${taunt.text}\"",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = WarmWhite,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        if (unlocked) {
                                            ArcadeButton(
                                                onClick = { onEquipTaunt(taunt) },
                                                topColor = if (equipped) EmeraldTop else CardBgHover,
                                                bottomColor = if (equipped) EmeraldBottom else CardBg
                                            ) {
                                                Text(
                                                    text = if (equipped) "Equipped" else "Equip",
                                                    fontFamily = FredokaFontFamily,
                                                    fontSize = 13.sp,
                                                    color = if (equipped) EmeraldDarkText else WarmWhite
                                                )
                                            }
                                        } else {
                                            ArcadeButton(
                                                onClick = { onPurchaseTaunt(taunt) },
                                                enabled = profile.coins >= taunt.coinCost,
                                                topColor = GoldPrimary,
                                                bottomColor = GoldAmber
                                            ) {
                                                GoldCoinDot(size = 14.dp)
                                                Spacer(Modifier.width(4.dp))
                                                Text("${taunt.coinCost}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = GoldDarkText)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val count = when (activeTab) {
                            "faces" -> FaceCustomizerCatalog.TOTAL_FACE_COUNT
                            "eyes" -> FaceCustomizerCatalog.EYE_SHEET_SPEC.count
                            else -> FaceCustomizerCatalog.MOUTH_SHEET_SPEC.count
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 62.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(count) { idx ->
                                val bmp = remember(activeTab, idx) {
                                    when (activeTab) {
                                        "faces" -> atlas.getFaceCellBitmap(idx)
                                        "eyes" -> atlas.getEyeCellBitmap(idx)
                                        else -> atlas.getMouthCellBitmap(idx)
                                    }.asImageBitmap()
                                }
                                val selected = when (activeTab) {
                                    "faces" -> draft.faceIndex == idx
                                    "eyes" -> draft.eyeIndex == idx
                                    else -> draft.mouthIndex == idx
                                }
                                val unlocked = when (activeTab) {
                                    "faces" -> idx in profile.unlockedFaces
                                    "eyes" -> idx in profile.unlockedEyes
                                    else -> idx in profile.unlockedEmojis
                                }
                                val exclusiveMeta = if (activeTab == "faces") FaceCustomizerCatalog.getExclusiveFace(idx) else null
                                val price = when (activeTab) {
                                    "faces" -> FaceCustomizerCatalog.getFaceCoinPrice(idx)
                                    "eyes" -> FaceCustomizerCatalog.getEyeCoinPrice(idx)
                                    else -> FaceCustomizerCatalog.getEmojiCoinPrice(idx)
                                }

                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) CardBgHover else CardBg)
                                        .border(
                                            2.5.dp,
                                            when {
                                                selected -> GoldPrimary
                                                exclusiveMeta != null -> SkyTop
                                                else -> ComicInk
                                            },
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            draft = when (activeTab) {
                                                "faces" -> draft.copy(
                                                    enabled = true,
                                                    faceIndex = idx,
                                                    faceTint = if (exclusiveMeta != null) "none" else draft.faceTint
                                                )
                                                "eyes" -> draft.copy(enabled = true, eyeIndex = idx)
                                                else -> draft.copy(enabled = true, mouthIndex = idx)
                                            }
                                        }
                                        .padding(4.dp)
                                ) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = exclusiveMeta?.name ?: "$activeTab #$idx",
                                        modifier = Modifier.fillMaxSize().alpha(if (unlocked) 1f else 0.72f),
                                        contentScale = ContentScale.Fit
                                    )
                                    if (!unlocked && exclusiveMeta != null) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xEE111827))
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("DAY ${exclusiveMeta.streakDay}", fontFamily = FredokaFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldPrimary, maxLines = 1)
                                        }
                                    } else if (!unlocked && price > 0) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xDD101521))
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            GoldCoinDot(size = 10.dp)
                                            Spacer(Modifier.width(3.dp))
                                            Text("$price", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = GoldPrimary, maxLines = 1, overflow = TextOverflow.Clip)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp)
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    previewAndControls(Modifier.weight(0.45f).fillMaxHeight())
                    tabsAndGrid(Modifier.weight(0.55f).fillMaxHeight())
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    previewAndControls(Modifier.fillMaxWidth())
                    tabsAndGrid(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}
