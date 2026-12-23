package com.example.ui.modals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.PlayerProfile
import com.example.model.PlayerSettings
import com.example.ui.theme.*

private enum class SettingsTab(
    val id: String,
    val icon: ImageVector,
    val hasBadge: Boolean = false
) {
    GENERAL("general", Icons.Rounded.Settings),
    ARENA("arena", Icons.Rounded.Map),
    LANGUAGE("language", Icons.Rounded.Language, hasBadge = true)
}

@Composable
fun SettingsModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    initialTab: String = "arena",
    onUpdateSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onToggleMute: () -> Unit,
    onAddCoins: () -> Unit,
    onRestorePurchases: () -> Unit = {},
    onPrivacyPolicy: () -> Unit,
    onTermsOfService: () -> Unit = {},
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    val startTab = remember(initialTab) {
        SettingsTab.entries.firstOrNull { it.id == initialTab } ?: SettingsTab.ARENA
    }
    var activeTab by remember(startTab) { mutableStateOf(startTab) }
    val settings = profile.settings
    val clickSfx = LocalClickSound.current

    fun tabLabel(tab: SettingsTab): String = when (tab) {
        SettingsTab.GENERAL -> strings.tabGeneral
        SettingsTab.ARENA -> strings.tabArena
        SettingsTab.LANGUAGE -> strings.tabLanguage
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ModalBackdrop)
            .clickable(enabled = true, onClick = onClose)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.94f)
                .widthIn(max = 880.dp)
                .heightIn(max = 500.dp)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. TOP BAR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioDisplayTitle(
                        text = strings.settings,
                        fontSize = 23.sp,
                        color = GoldPrimary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioCoinPill(
                            coins = profile.coins,
                            onAddCoins = onAddCoins,
                            addTag = "settings_add_coins_button"
                        )
                        StudioCloseButton(
                            onClick = onClose,
                            contentDescription = strings.close,
                            tag = "settings_close_button"
                        )
                    }
                }

                // 2. FOLDER TABS + WORKSPACE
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
                            val label = tabLabel(tab)
                            val tabShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .weight(if (isSelected) 1.45f else 1f)
                                    .height(if (isSelected) 48.dp else 42.dp)
                                    .clip(tabShape)
                                    .background(
                                        if (isSelected) Brush.verticalGradient(listOf(CardOwnedTop, WorkspaceBg))
                                        else Brush.verticalGradient(listOf(PanelBgBottom, WellBg))
                                    )
                                    .drawWithContent {
                                        drawContent()
                                        if (isSelected) {
                                            drawLine(
                                                color = Color.White.copy(alpha = 0.25f),
                                                start = Offset(12f, 3f),
                                                end = Offset(size.width - 12f, 3f),
                                                strokeWidth = 2.5f
                                            )
                                        }
                                    }
                                    .border(
                                        width = if (isSelected) 2.5.dp else 2.dp,
                                        color = if (isSelected) GoldTrim else ComicInk,
                                        shape = tabShape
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
                                            contentDescription = label,
                                            tint = if (isSelected) GoldPrimary else MutedSlate,
                                            modifier = Modifier.size(if (isSelected) 22.dp else 20.dp)
                                        )
                                        if (tab.hasBadge && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .offset(x = 3.dp, y = (-2).dp)
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(RoseDanger)
                                                    .border(1.5.dp, ComicInk, CircleShape)
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Text(
                                            text = label,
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(WorkspaceBg)
                            .border(2.2.dp, GoldTrim.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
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
                            SettingsTab.LANGUAGE -> LanguageSocialTab(
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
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
