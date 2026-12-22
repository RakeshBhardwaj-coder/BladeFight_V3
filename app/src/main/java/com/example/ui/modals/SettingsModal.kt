package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.ui.theme.*
import kotlin.math.min

// Cohesive royal blue settings palette matching WorkshopModal
private val SetBackdrop = Color(0xD8061430)
private val SetPanelTop = Color(0xFF1E4FA8)
private val SetPanelBottom = Color(0xFF0E2964)
private val SetInnerBorder = Color(0xFF60A5FA)
private val SetWorkspaceBg = Color(0xFF163D8C)
private val SetTabActiveTop = Color(0xFF3E7FF5)
private val SetTabActiveBottom = Color(0xFF163D8C)
private val SetTabInactive = Color(0xFF0E265B)
private val SetCardBgTop = Color(0xFF13316E)
private val SetCardBgBottom = Color(0xFF0B1F49)
private val SetCoinPillBg = Color(0xFF08142C)
private val SetBlueBtnTop = Color(0xFF38BDF8)
private val SetBlueBtnBottom = Color(0xFF0284C7)
private val SetCloseTop = Color(0xFFFF9B2E)
private val SetCloseBottom = Color(0xFFEA580C)
private val SetGreenOnTop = Color(0xFF4ADE80)
private val SetGreenOnBottom = Color(0xFF16A34A)
private val SetRedOffTop = Color(0xFFEF4444)
private val SetRedOffBottom = Color(0xFF991B1B)
private val SetSlateTop = Color(0xFF475569)
private val SetSlateBottom = Color(0xFF1E293B)

private enum class SettingsTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val hasBadge: Boolean = false
) {
    GENERAL("general", "General", Icons.Rounded.Settings),
    ARENA("arena", "Arena", Icons.Rounded.Map),
    CONTROLS("controls", "Controls", Icons.Rounded.SportsEsports, hasBadge = true),
    LANGUAGE("language", "Social", Icons.Rounded.Language, hasBadge = true)
}

private val SUPPORTED_LANGUAGES = listOf("English", "Hindi", "Spanish", "Portuguese", "French")

@Composable
fun SettingsModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    initialTab: String = "arena",
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onToggleMute: () -> Unit,
    onAddCoins: () -> Unit,
    onRestorePurchases: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onTermsOfService: () -> Unit = {},
    onClose: () -> Unit
) {
    val startTab = remember(initialTab) {
        SettingsTab.entries.firstOrNull { it.id == initialTab } ?: SettingsTab.ARENA
    }
    var activeTab by remember(startTab) { mutableStateOf(startTab) }
    val settings = profile.settings
    val clickSfx = LocalClickSound.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SetBackdrop)
            .clickable(enabled = true, onClick = {})
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        // Centered royal blue rounded panel with subtle watermark & lighter blue inner border
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.94f)
                .widthIn(max = 880.dp)
                .heightIn(max = 500.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(SetPanelTop, SetPanelBottom)))
                .border(2.5.dp, SetInnerBorder.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
        ) {
            // Subtle arena watermark pattern
            Canvas(modifier = Modifier.fillMaxSize().alpha(0.08f)) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.54f
                val r = min(size.width, size.height) * 0.42f
                drawCircle(Color.White, radius = r, center = Offset(cx, cy), style = Stroke(4f))
                drawCircle(Color.White, radius = r * 0.65f, center = Offset(cx, cy), style = Stroke(3f))
                drawLine(Color.White, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2f)
                drawLine(Color.White, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 2f)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. TOP BAR: Yellow "Settings" left; dark coin pill + blue "+" + orange "X" right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Settings",
                        fontFamily = AlfaSlabOneFontFamily,
                        fontSize = 22.sp,
                        color = GoldPrimary,
                        maxLines = 1
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Dark coin pill with "+" button
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SetCoinPillBg)
                                .border(1.5.dp, Color(0xFF3B82F6), RoundedCornerShape(999.dp))
                                .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GoldCoinDot(size = 18.dp)
                            Text(
                                text = "%,d".format(profile.coins),
                                fontFamily = PoetsenOneFontFamily,
                                fontSize = 14.sp,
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
                                    .size(30.dp)
                                    .testTag("settings_add_coins_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Brush.verticalGradient(listOf(SetBlueBtnTop, SetBlueBtnBottom)))
                                        .border(1.5.dp, WarmWhite.copy(alpha = 0.85f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add Coins",
                                        tint = WarmWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Glossy orange X close button
                        Surface(
                            onClick = {
                                clickSfx()
                                onClose()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_close_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.verticalGradient(listOf(SetCloseTop, SetCloseBottom)))
                                    .border(2.dp, WarmWhite, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Settings",
                                    tint = WarmWhite,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                // 2. FOLDER TABS (Top of Workspace)
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        SettingsTab.entries.forEach { tab ->
                            val isSelected = activeTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(if (isSelected) 1.45f else 1f)
                                    .height(if (isSelected) 48.dp else 42.dp)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                    .background(
                                        if (isSelected) Brush.verticalGradient(listOf(SetTabActiveTop, SetTabActiveBottom))
                                        else Brush.verticalGradient(listOf(SetTabInactive, Color(0xFF0A1D47)))
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) SetInnerBorder else Color(0x4493C5FD),
                                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                                    )
                                    .clickable {
                                        clickSfx()
                                        activeTab = tab
                                    }
                                    .testTag("settings_tab_${tab.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Box {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = tab.label,
                                            tint = if (isSelected) GoldPrimary else Color(0xFF93C5FD),
                                            modifier = Modifier.size(if (isSelected) 22.dp else 20.dp)
                                        )
                                        if (tab.hasBadge && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 3.dp, y = (-2).dp)
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFEF4444))
                                                    .border(1.dp, WarmWhite, CircleShape)
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Text(
                                            text = tab.label,
                                            fontFamily = PoetsenOneFontFamily,
                                            fontSize = 14.sp,
                                            color = GoldPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. ACTIVE WORKSPACE CONTENT
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp, topEnd = 12.dp, topStart = 12.dp))
                            .background(SetWorkspaceBg)
                            .border(2.dp, SetInnerBorder.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        when (activeTab) {
                            SettingsTab.GENERAL -> GeneralSettingsTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                                onToggleMute = onToggleMute
                            )
                            SettingsTab.ARENA -> ArenaSetupTab(
                                profile = profile,
                                atlas = atlas,
                                onUpdateSettings = onUpdateSettings
                            )
                            SettingsTab.CONTROLS -> ControlsSettingsTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings
                            )
                            SettingsTab.LANGUAGE -> LanguageSocialTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                                onRestorePurchases = onRestorePurchases,
                                onPrivacyPolicy = onPrivacyPolicy,
                                onTermsOfService = onTermsOfService
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralSettingsTab(
    settings: PlayerSettings,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onToggleMute: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 2x2 Grid of Audio & Feedback Pill Toggle Cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsToggleCard(
                icon = Icons.Rounded.MusicNote,
                iconTint = SkyTop,
                label = "Music",
                isOn = settings.musicEnabled,
                onText = "ON",
                offText = "OFF",
                tag = "settings_music_toggle",
                onToggle = { onUpdateSettings { it.copy(musicEnabled = !it.musicEnabled) } },
                modifier = Modifier.weight(1f)
            )
            SettingsToggleCard(
                icon = Icons.Rounded.VolumeUp,
                iconTint = ArcadeOrangeTop,
                label = "Sound FX",
                isOn = settings.sfxEnabled,
                onText = "ON",
                offText = "OFF",
                tag = "settings_sfx_toggle",
                onToggle = { onUpdateSettings { it.copy(sfxEnabled = !it.sfxEnabled) } },
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsToggleCard(
                icon = Icons.Rounded.Vibration,
                iconTint = EmeraldTop,
                label = "Vibration",
                isOn = settings.vibrationEnabled,
                onText = "ON",
                offText = "OFF",
                tag = "settings_vibration_toggle",
                onToggle = { onUpdateSettings { it.copy(vibrationEnabled = !it.vibrationEnabled) } },
                modifier = Modifier.weight(1f)
            )
            SettingsToggleCard(
                icon = Icons.Rounded.AutoAwesome,
                iconTint = GoldPrimary,
                label = "Graphics",
                isOn = !settings.reducedParticles,
                onText = "HIGH",
                offText = "LOW",
                tag = "settings_graphics_toggle",
                onToggle = { onUpdateSettings { it.copy(reducedParticles = !it.reducedParticles) } },
                modifier = Modifier.weight(1f)
            )
        }

        // Quick Mute/Unmute bar for accessibility & existing test tags
        val isMuted = !settings.musicEnabled && !settings.sfxEnabled
        Surface(
            onClick = onToggleMute,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .widthIn(min = 210.dp)
                .height(48.dp)
                .testTag("settings_mute_toggle")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            if (isMuted) listOf(SetRedOffTop, SetRedOffBottom)
                            else listOf(SetGreenOnTop, SetGreenOnBottom)
                        )
                    )
                    .border(2.dp, WarmWhite.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = if (isMuted) "Unmute Audio" else "Mute Audio",
                    tint = WarmWhite,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isMuted) "Unmute All Audio" else "Mute All Audio",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 14.sp,
                    color = WarmWhite,
                    maxLines = 1
                )
            }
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
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = modifier
            .height(64.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(SetCardBgTop, SetCardBgBottom)))
                .border(1.5.dp, Color(0x5593C5FD), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp),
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
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.2f))
                        .border(1.5.dp, iconTint.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
                }
                Text(
                    text = label,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 14.5.sp,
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
                    if (isOn) listOf(SetGreenOnTop, SetGreenOnBottom)
                    else listOf(SetRedOffTop, SetRedOffBottom)
                )
            )
            .border(1.5.dp, WarmWhite.copy(alpha = 0.9f), RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isOn) onText else offText,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = WarmWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun ArenaSetupTab(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit
) {
    val settings = profile.settings
    val clickSfx = LocalClickSound.current
    val tileDef = remember(profile.selectedTileId) { WorkshopDecorCatalog.findTile(profile.selectedTileId) }
    val coinDef = remember(profile.selectedCoinStyleId) { WorkshopDecorCatalog.findCoinStyle(profile.selectedCoinStyleId) }
    val propDef = remember(profile.selectedPropId) { WorkshopDecorCatalog.findProp(profile.selectedPropId) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT HUD CUSTOMIZATION CONTROLS (30% Width)
        Column(
            modifier = Modifier
                .weight(0.32f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mini-map position swap
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Mini-map position",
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
                        text = "Left",
                        fontFamily = DmSansFontFamily,
                        fontWeight = if (settings.minimapOnLeft) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (settings.minimapOnLeft) GoldPrimary else WarmWhite.copy(alpha = 0.65f)
                    )
                    Surface(
                        onClick = {
                            clickSfx()
                            onUpdateSettings { it.copy(minimapOnLeft = !it.minimapOnLeft) }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("arena_minimap_swap_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(SetBlueBtnTop, SetBlueBtnBottom)))
                                .border(2.dp, WarmWhite, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Swap Mini-map Side",
                                tint = WarmWhite,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = "Right",
                        fontFamily = DmSansFontFamily,
                        fontWeight = if (!settings.minimapOnLeft) FontWeight.ExtraBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (!settings.minimapOnLeft) GoldPrimary else WarmWhite.copy(alpha = 0.65f)
                    )
                }
            }

            // Mini-map size selector (x1, x1.2, x1.5)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Mini-map size",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 13.sp,
                    color = WarmWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1.0f to "x1", 1.2f to "x1.2", 1.5f to "x1.5").forEach { (scale, label) ->
                        val active = kotlin.math.abs(settings.minimapScale - scale) < 0.08f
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
                                        if (active) Brush.verticalGradient(listOf(SetTabActiveTop, SetBlueBtnBottom))
                                        else Brush.verticalGradient(listOf(SetCardBgTop, SetCardBgBottom))
                                    )
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) WarmWhite else Color(0x5593C5FD),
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

            // Vertical Visibility Switches: Interface & Overlay
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactVisibilitySwitch(
                    label = "Interface",
                    isOn = settings.hudInterfaceEnabled,
                    tag = "arena_interface_toggle",
                    onToggle = { onUpdateSettings { it.copy(hudInterfaceEnabled = !it.hudInterfaceEnabled) } }
                )
                CompactVisibilitySwitch(
                    label = "Overlay",
                    isOn = settings.arenaOverlayEnabled,
                    tag = "arena_overlay_toggle",
                    onToggle = { onUpdateSettings { it.copy(arenaOverlayEnabled = !it.arenaOverlayEnabled) } }
                )
            }
        }

        // RIGHT LIVE HUD PREVIEW WINDOW (70% Width)
        Box(
            modifier = Modifier
                .weight(0.68f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF071121))
                .border(2.5.dp, Color(0xFF0B1C3D), RoundedCornerShape(16.dp))
        ) {
            // Live rotating player face + single ring of equipped swords + floor tile + coins
            WorkshopLivePreview(
                atlas = atlas,
                faceConfig = profile.customFace,
                swordSkinId = profile.selectedSkin,
                tileDef = tileDef,
                coinDef = coinDef,
                propDef = propDef,
                modifier = Modifier.fillMaxSize()
            )

            // Optional subtle arena edge vignette/lighting overlay
            if (settings.arenaOverlayEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color(0x66040A18))
                            )
                        )
                )
            }

            // Dynamic HUD mockup elements (toggled by Interface switch)
            if (settings.hudInterfaceEnabled) {
                val mapSideAlign = if (settings.minimapOnLeft) Alignment.TopStart else Alignment.TopEnd
                val boardSideAlign = if (settings.minimapOnLeft) Alignment.TopEnd else Alignment.TopStart
                val previewRadarDp = (46f * settings.minimapScale.coerceIn(1.0f, 1.5f)).dp

                // Mock Leaderboard ("Top players")
                Column(
                    modifier = Modifier
                        .align(boardSideAlign)
                        .padding(8.dp)
                        .width(104.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x88081224))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Top players",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        color = WarmWhite.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                    listOf("1. Rex" to "4,210", "2. Nova" to "3,890", "3. ${profile.username}" to "1,240").forEachIndexed { i, (n, s) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = n,
                                fontSize = 7.5.sp,
                                color = if (i == 2) GoldPrimary else WarmWhite.copy(alpha = 0.88f),
                                fontWeight = if (i == 2) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = s,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 7.sp,
                                color = if (i == 2) GoldPrimary else WarmWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Coin Counter + Resizable Square Mini-map
                Column(
                    modifier = Modifier
                        .align(mapSideAlign)
                        .padding(8.dp),
                    horizontalAlignment = if (settings.minimapOnLeft) Alignment.Start else Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC081224))
                            .border(1.dp, Color(0x6693C5FD), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GoldCoinDot(size = 11.dp)
                        Text(
                            text = "%,d".format(profile.coins),
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 9.5.sp,
                            color = WarmWhite,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(previewRadarDp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xB8071121))
                            .border(1.5.dp, Color(0x9993C5FD), RoundedCornerShape(6.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            drawLine(Color(0x3094A3B8), Offset(cx, 0f), Offset(cx, size.height), 1f)
                            drawLine(Color(0x3094A3B8), Offset(0f, cy), Offset(size.width, cy), 1f)
                            // Mock enemy red dots & pickup white dots
                            drawCircle(Color.White.copy(alpha = 0.7f), 1.8f, Offset(cx * 0.5f, cy * 0.6f))
                            drawCircle(Color.White.copy(alpha = 0.7f), 1.8f, Offset(cx * 1.45f, cy * 0.75f))
                            drawCircle(Color(0xFFEF4444), 2.8f, Offset(cx * 1.35f, cy * 1.35f))
                            drawCircle(Color(0xFFEF4444), 2.6f, Offset(cx * 0.62f, cy * 1.42f))
                            // Local green player dot
                            drawCircle(Color(0xFF22C55E), 3.6f, Offset(cx, cy))
                        }
                    }
                }

                // Bottom-Center Mini Power-Up Buttons (Magnet, Speed, Zoom)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Icons.Rounded.Attractions,
                        Icons.Rounded.Bolt,
                        Icons.Rounded.ZoomOutMap
                    ).forEach { ic ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(Color(0xFF1D4CA8), Color(0xFF0A204C))))
                                .border(1.5.dp, Color(0xFF60A5FA), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = ic, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(14.dp))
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
            .height(48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(SetCardBgTop, SetCardBgBottom)))
                .border(1.5.dp, Color(0x5593C5FD), RoundedCornerShape(12.dp))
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
                            if (isOn) listOf(SetGreenOnTop, SetGreenOnBottom)
                            else listOf(Color(0xFF334155), Color(0xFF1E293B))
                        )
                    )
                    .border(1.5.dp, WarmWhite.copy(alpha = 0.85f), RoundedCornerShape(999.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isOn) "ON" else "OFF",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp,
                    color = WarmWhite,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ControlsSettingsTab(
    settings: PlayerSettings,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Horizontal Bar labeled "Controls" with Floating / Fixed Joystick radio buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(SetCardBgTop, SetCardBgBottom)))
                .border(1.5.dp, Color(0x6693C5FD), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                Text(
                    text = "Controls",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 16.sp,
                    color = WarmWhite,
                    maxLines = 1
                )
            }

            Spacer(Modifier.weight(1f))

            ControlRadioOption(
                label = "Floating Joystick",
                selected = !settings.fixedJoystick,
                tag = "controls_floating_radio",
                onClick = { onUpdateSettings { it.copy(fixedJoystick = false) } }
            )
            ControlRadioOption(
                label = "Fixed Joystick",
                selected = settings.fixedJoystick,
                tag = "controls_fixed_radio",
                onClick = { onUpdateSettings { it.copy(fixedJoystick = true) } }
            )
        }

        // Visual control reference row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ControlHintCard(
                icon = Icons.Rounded.TouchApp,
                title = "Left Side Touch",
                desc = "Hold for Speed Boost\nDouble-tap for Drift Dash",
                tint = ArcadeOrangeTop,
                modifier = Modifier.weight(1f)
            )
            ControlHintCard(
                icon = Icons.Rounded.RadioButtonChecked,
                title = "Right Side Joystick",
                desc = if (settings.fixedJoystick) "Locked to bottom-right corner" else "Appears wherever your thumb touches",
                tint = SkyTop,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ControlRadioOption(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
            .height(50.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        if (selected) listOf(SetGreenOnTop, SetGreenOnBottom)
                        else listOf(Color(0xFF1E40AF), Color(0xFF172554))
                    )
                )
                .border(
                    width = if (selected) 2.dp else 1.5.dp,
                    color = if (selected) WarmWhite else Color(0x6693C5FD),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = WarmWhite,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 13.5.sp,
                color = WarmWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ControlHintCard(
    icon: ImageVector,
    title: String,
    desc: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SetCardBgBottom.copy(alpha = 0.85f))
            .border(1.dp, Color(0x4493C5FD), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = PoetsenOneFontFamily, fontSize = 13.sp, color = WarmWhite, maxLines = 1)
            Text(desc, fontFamily = DmSansFontFamily, fontSize = 11.5.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp)
        }
    }
}

@Composable
private fun LanguageSocialTab(
    settings: PlayerSettings,
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onRestorePurchases: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onTermsOfService: () -> Unit
) {
    var langMenuOpen by remember { mutableStateOf(false) }
    val clickSfx = LocalClickSound.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Language Selector Pill Button with globe icon + dropdown arrow
        Box {
            Surface(
                onClick = {
                    clickSfx()
                    langMenuOpen = true
                },
                shape = RoundedCornerShape(999.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .widthIn(min = 240.dp)
                    .height(54.dp)
                    .testTag("settings_language_button")
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.verticalGradient(listOf(SetBlueBtnTop, SetBlueBtnBottom)))
                        .border(2.dp, WarmWhite, RoundedCornerShape(999.dp))
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = "Language", tint = WarmWhite, modifier = Modifier.size(24.dp))
                    Text(
                        text = settings.language,
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 16.sp,
                        color = WarmWhite,
                        maxLines = 1
                    )
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = "Select Language", tint = WarmWhite, modifier = Modifier.size(24.dp))
                }
            }

            DropdownMenu(
                expanded = langMenuOpen,
                onDismissRequest = { langMenuOpen = false }
            ) {
                SUPPORTED_LANGUAGES.forEach { lang ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = lang,
                                fontFamily = DmSansFontFamily,
                                fontWeight = if (lang == settings.language) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        onClick = {
                            langMenuOpen = false
                            onUpdateSettings { it.copy(language = lang) }
                        }
                    )
                }
            }
        }

        // Bottom Account & Legal Buttons: Restore Purchases, Privacy Policy & Terms
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            Surface(
                onClick = {
                    clickSfx()
                    onRestorePurchases()
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .weight(1.1f)
                    .height(50.dp)
                    .testTag("settings_restore_purchases_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(SetBlueBtnTop, Color(0xFF1D4ED8))))
                        .border(1.5.dp, WarmWhite.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = WarmWhite, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Restore Purchases",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 12.5.sp,
                        color = WarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    clickSfx()
                    onPrivacyPolicy()
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("settings_privacy_policy_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(SetSlateTop, SetSlateBottom)))
                        .border(1.5.dp, Color(0x8894A3B8), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Privacy Policy",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 12.5.sp,
                        color = WarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    clickSfx()
                    onTermsOfService()
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .weight(0.9f)
                    .height(50.dp)
                    .testTag("settings_terms_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.verticalGradient(listOf(SetSlateTop, SetSlateBottom)))
                        .border(1.5.dp, Color(0x8894A3B8), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Terms",
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 12.5.sp,
                        color = WarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
