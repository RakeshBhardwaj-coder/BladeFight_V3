package com.example.ui.modals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.R
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun GeneralSettingsTab(
    settings: PlayerSettings,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onToggleMute: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clickSfx = LocalClickSound.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsToggleCard(
                icon = Icons.Rounded.MusicNote,
                iconTint = TealAccent,
                label = strings.music,
                isOn = settings.musicEnabled,
                onText = strings.on,
                offText = strings.off,
                tag = "settings_music_toggle",
                onToggle = { onUpdateSettings { it.copy(musicEnabled = !it.musicEnabled) } },
                modifier = Modifier.weight(1f)
            )
            SettingsToggleCard(
                icon = Icons.Rounded.VolumeUp,
                iconTint = ArcadeOrangeTop,
                label = strings.soundFx,
                isOn = settings.sfxEnabled,
                onText = strings.on,
                offText = strings.off,
                tag = "settings_sfx_toggle",
                onToggle = { onUpdateSettings { it.copy(sfxEnabled = !it.sfxEnabled) } },
                modifier = Modifier.weight(1f)
            )
            SettingsToggleCard(
                icon = Icons.Rounded.Vibration,
                iconTint = EmeraldTop,
                label = strings.vibration,
                isOn = settings.vibrationEnabled,
                onText = strings.on,
                offText = strings.off,
                tag = "settings_vibration_toggle",
                onToggle = { onUpdateSettings { it.copy(vibrationEnabled = !it.vibrationEnabled) } },
                modifier = Modifier.weight(1f)
            )
        }

        CartoonCard(
            goldTrim = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                VolumeSliderRow(
                    icon = Icons.Rounded.Tune,
                    label = "Master",
                    value = settings.masterVolume,
                    accentColor = GoldPrimary,
                    tag = "settings_master_volume_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } }
                )
                VolumeSliderRow(
                    icon = Icons.Rounded.MusicNote,
                    label = strings.music,
                    value = settings.musicVolume,
                    accentColor = TealAccent,
                    tag = "settings_music_volume_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                )
                VolumeSliderRow(
                    icon = Icons.Rounded.VolumeUp,
                    label = strings.soundFx,
                    value = settings.sfxVolume,
                    accentColor = ArcadeOrangeTop,
                    tag = "settings_sfx_volume_slider",
                    onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                    onValueChangeFinished = { clickSfx() }
                )
            }
        }

        val isMuted = !settings.musicEnabled && !settings.sfxEnabled
        ArcadeButton(
            onClick = onToggleMute,
            topColor = if (isMuted) CrimsonTop else EmeraldTop,
            bottomColor = if (isMuted) CrimsonBottom else EmeraldBottom,
            tag = "settings_mute_toggle",
            modifier = Modifier
                .widthIn(min = 216.dp)
                .height(48.dp)
        ) {
            Icon(
                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                contentDescription = if (isMuted) strings.unmuteAllAudio else strings.muteAllAudio,
                tint = if (isMuted) WarmWhite else EmeraldDarkText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isMuted) strings.unmuteAllAudio else strings.muteAllAudio,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 14.sp,
                color = if (isMuted) WarmWhite else EmeraldDarkText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VolumeSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    accentColor: Color,
    tag: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val pct = (value.coerceIn(0f, 1f) * 100f).roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.widthIn(min = 104.dp, max = 124.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(WellBg)
                    .border(1.5.dp, accentColor.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 13.sp,
                color = WarmWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = { onValueChange(it.coerceIn(0f, 1f)) },
            onValueChangeFinished = onValueChangeFinished,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = GoldPrimary,
                activeTrackColor = accentColor,
                inactiveTrackColor = WellBg,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .testTag(tag)
        )

        Box(
            modifier = Modifier
                .width(50.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WellBg)
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$pct%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                color = GoldPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingsToggleCard(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    isOn: Boolean,
    onText: String,
    offText: String,
    tag: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onToggle()
        },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(54.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(CardBg, CardBgBottom)))
                .border(2.2.dp, if (isOn) GoldTrim.copy(alpha = 0.65f) else ComicInk, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(WellBg)
                        .border(1.8.dp, iconTint.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
                }
                Text(
                    text = label,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 13.5.sp,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PillToggleBadge(isOn = isOn, onText = onText, offText = offText)
        }
    }
}

@Composable
private fun PillToggleBadge(
    isOn: Boolean,
    onText: String = "ON",
    offText: String = "OFF"
) {
    Box(
        modifier = Modifier
            .width(64.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    if (isOn) listOf(EmeraldTop, EmeraldBottom)
                    else listOf(CrimsonTop, CrimsonBottom)
                )
            )
            .border(2.dp, ComicInk, RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isOn) onText else offText,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = if (isOn) EmeraldDarkText else WarmWhite,
            maxLines = 1
        )
    }
}

@Composable
internal fun ArenaSetupTab(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit
) {
    val strings = LocalAppStrings.current
    val settings = profile.settings
    val clickSfx = LocalClickSound.current
    val tileDef = remember(profile.selectedTileId) { WorkshopDecorCatalog.findTile(profile.selectedTileId) }
    val coinDef = remember(profile.selectedCoinStyleId) { WorkshopDecorCatalog.findCoinStyle(profile.selectedCoinStyleId) }
    val propDef = remember(profile.selectedPropId) { WorkshopDecorCatalog.findProp(profile.selectedPropId) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT HUD CUSTOMIZATION CONTROLS
        Column(
            modifier = Modifier
                .weight(0.32f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.miniMapPosition,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 13.sp,
                    color = WarmWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.left,
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 12.sp,
                        color = if (settings.minimapOnLeft) GoldPrimary else SubtleSlate
                    )
                    ArcadeIconButton(
                        icon = Icons.Rounded.SwapHoriz,
                        contentDescription = strings.miniMapPosition,
                        onClick = { onUpdateSettings { it.copy(minimapOnLeft = !it.minimapOnLeft) } },
                        bgColor = TealDeep,
                        tint = WarmWhite,
                        borderColor = GoldTrim,
                        tag = "arena_minimap_swap_button"
                    )
                    Text(
                        text = strings.right,
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 12.sp,
                        color = if (!settings.minimapOnLeft) GoldPrimary else SubtleSlate
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.miniMapSize,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 13.sp,
                    color = WarmWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.0f to "x1", 1.2f to "x1.2", 1.5f to "x1.5").forEach { (scale, label) ->
                        val active = abs(settings.minimapScale - scale) < 0.08f
                        Surface(
                            onClick = {
                                clickSfx()
                                onUpdateSettings { it.copy(minimapScale = scale) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("arena_minimap_size_$label")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (active) Brush.verticalGradient(listOf(CardOwnedTop, CardOwnedBottom))
                                        else Brush.verticalGradient(listOf(CardBg, CardBgBottom))
                                    )
                                    .border(
                                        width = if (active) 2.2.dp else 1.8.dp,
                                        color = if (active) GoldTrim else ComicInk,
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = if (active) GoldPrimary else WarmWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactVisibilitySwitch(
                    label = strings.hudInterface,
                    isOn = settings.hudInterfaceEnabled,
                    tag = "arena_interface_toggle",
                    onToggle = { onUpdateSettings { it.copy(hudInterfaceEnabled = !it.hudInterfaceEnabled) } }
                )
                CompactVisibilitySwitch(
                    label = strings.overlay,
                    isOn = settings.arenaOverlayEnabled,
                    tag = "arena_overlay_toggle",
                    onToggle = { onUpdateSettings { it.copy(arenaOverlayEnabled = !it.arenaOverlayEnabled) } }
                )
            }
        }

        // RIGHT LIVE HUD PREVIEW WINDOW
        Box(
            modifier = Modifier
                .weight(0.68f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(WellBg)
                .border(2.5.dp, GoldTrim.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            WorkshopLivePreview(
                atlas = atlas,
                faceConfig = profile.customFace,
                swordSkinId = profile.selectedSkin,
                tileDef = tileDef,
                coinDef = coinDef,
                propDef = propDef,
                modifier = Modifier.fillMaxSize()
            )

            if (settings.arenaOverlayEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, ComicDeepShadow.copy(alpha = 0.45f))
                            )
                        )
                )
            }

            if (settings.hudInterfaceEnabled) {
                val mapSideAlign = if (settings.minimapOnLeft) Alignment.TopStart else Alignment.TopEnd
                val boardSideAlign = if (settings.minimapOnLeft) Alignment.TopEnd else Alignment.TopStart
                val previewRadarDp = (46f * settings.minimapScale.coerceIn(1.0f, 1.5f)).dp

                Column(
                    modifier = Modifier
                        .align(boardSideAlign)
                        .padding(8.dp)
                        .width(108.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(WellBg.copy(alpha = 0.85f))
                        .border(1.2.dp, GoldTrim.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Top players",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 8.5.sp,
                        color = GoldPrimary,
                        maxLines = 1
                    )
                    listOf("1. Rex" to "4,210", "2. Nova" to "3,890", "3. ${profile.username}" to "1,240").forEachIndexed { i, (n, s) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = n,
                                fontSize = 7.5.sp,
                                color = if (i == 2) GoldPrimary else WarmWhite,
                                fontWeight = if (i == 2) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = s,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 7.sp,
                                color = if (i == 2) GoldPrimary else MutedSlate
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(mapSideAlign)
                        .padding(8.dp),
                    horizontalAlignment = if (settings.minimapOnLeft) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WellBg.copy(alpha = 0.9f))
                            .border(1.2.dp, GoldTrim.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GoldCoinDot(size = 11.dp)
                        Text(
                            text = "%,d".format(profile.coins),
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 9.5.sp,
                            color = GoldPrimary,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(previewRadarDp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(WellBg.copy(alpha = 0.85f))
                            .border(1.5.dp, TealAccent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            drawLine(SubtleSlate.copy(alpha = 0.25f), Offset(cx, 0f), Offset(cx, size.height), 1f)
                            drawLine(SubtleSlate.copy(alpha = 0.25f), Offset(0f, cy), Offset(size.width, cy), 1f)
                            drawCircle(Color.White.copy(alpha = 0.75f), 1.8f, Offset(cx * 0.5f, cy * 0.6f))
                            drawCircle(Color.White.copy(alpha = 0.75f), 1.8f, Offset(cx * 1.45f, cy * 0.75f))
                            drawCircle(RoseDanger, 2.8f, Offset(cx * 1.35f, cy * 1.35f))
                            drawCircle(RoseDanger, 2.6f, Offset(cx * 0.62f, cy * 1.42f))
                            drawCircle(EmeraldTop, 3.6f, Offset(cx, cy))
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(CardOwnedTop, CardBgBottom)))
                            .border(1.5.dp, GoldTrim, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_magnet), contentDescription = null, tint = TealAccent, modifier = Modifier.size(14.dp))
                    }
                    listOf(
                        Icons.Rounded.Bolt,
                        Icons.Rounded.ZoomOutMap
                    ).forEach { ic ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(CardOwnedTop, CardBgBottom)))
                                .border(1.5.dp, GoldTrim, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = ic, contentDescription = null, tint = TealAccent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactVisibilitySwitch(
    label: String,
    isOn: Boolean,
    tag: String,
    onToggle: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onToggle()
        },
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(CardBg, CardBgBottom)))
                .border(2.dp, if (isOn) GoldTrim.copy(alpha = 0.65f) else ComicInk, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 12.5.sp,
                color = WarmWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            if (isOn) listOf(EmeraldTop, EmeraldBottom)
                            else listOf(PanelBgBottom, WellBg)
                        )
                    )
                    .border(1.5.dp, ComicInk, RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isOn) "ON" else "OFF",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp,
                    color = if (isOn) EmeraldDarkText else SubtleSlate,
                    maxLines = 1
                )
            }
        }
    }
}


@Composable
internal fun LanguageSocialTab(
    settings: PlayerSettings,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onPrivacyPolicy: () -> Unit,
    onTermsOfService: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clickSfx = LocalClickSound.current
    val selectedOption = remember(settings.language) {
        SUPPORTED_LANGUAGE_OPTIONS.firstOrNull { it.code == settings.language }
            ?: SUPPORTED_LANGUAGE_OPTIONS.first()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header strip displaying currently active language
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = strings.selectLanguage,
                    tint = GoldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.selectLanguage,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 14.sp,
                    color = WarmWhite
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(WellBg)
                    .border(1.5.dp, TealAccent.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("settings_language_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = selectedOption.nativeLabel,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 12.sp,
                    color = GoldPrimary,
                    maxLines = 1
                )
                Text(
                    text = selectedOption.countryTag,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = TealAccent
                )
            }
        }

        // Scrollable grid of all 28 country languages
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 132.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(SUPPORTED_LANGUAGE_OPTIONS, key = { it.code }) { option ->
                val active = option.code == settings.language
                Surface(
                    onClick = {
                        clickSfx()
                        onUpdateSettings { it.copy(language = option.code) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .testTag("settings_lang_${option.code.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.verticalGradient(
                                    if (active) listOf(TealAccent, TealDeep)
                                    else listOf(CardBg, CardBgBottom)
                                )
                            )
                            .border(
                                width = if (active) 2.2.dp else 1.5.dp,
                                color = if (active) GoldTrim else ComicInk,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.nativeLabel,
                                fontFamily = PoetsenOneFontFamily,
                                fontSize = 12.5.sp,
                                color = if (active) WarmWhite else WarmWhite.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = option.countryTag,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (active) GoldPrimary else MutedSlate,
                                maxLines = 1
                            )
                        }
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Legal links (Restore Purchases removed)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            ArcadeButton(
                onClick = onPrivacyPolicy,
                topColor = CardBgHover,
                bottomColor = CardBgBottom,
                horizontalPadding = 12.dp,
                tag = "settings_privacy_policy_button",
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = TealAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.privacyPolicy,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 13.sp,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            ArcadeButton(
                onClick = onTermsOfService,
                topColor = CardBgHover,
                bottomColor = CardBgBottom,
                horizontalPadding = 12.dp,
                tag = "settings_terms_button",
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.terms,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 13.sp,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
