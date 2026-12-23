package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.WorkshopDecorCatalog
import com.example.ui.theme.*

internal enum class WorkshopTab(val id: String, val label: String, val icon: ImageVector) {
    FACES("faces", "Faces", Icons.Rounded.Face),
    SWORDS("swords", "Swords", Icons.Rounded.Colorize),
    DECOR("decor", "Arena", Icons.Rounded.GridView)
}

internal enum class WorkshopSubFilter(val icon: ImageVector, val contentDesc: String) {
    FIRST(Icons.Rounded.GridOn, "Primary"),
    SECOND(Icons.Rounded.MonetizationOn, "Secondary"),
    THIRD(Icons.Rounded.Park, "Tertiary"),
    FOURTH(Icons.Rounded.ChatBubbleOutline, "Taunt")
}

internal data class WorkshopCardItem(
    val key: String,
    val label: String,
    val metaBadge: String? = null,
    val isEquipped: Boolean,
    val isOwned: Boolean,
    val price: Int,
    val exclusiveDay: Int? = null,
    val lockedHint: String? = null
)

@Composable
internal fun WorkshopFolderTab(
    tab: WorkshopTab,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickSfx = LocalClickSound.current
    val tabShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        shape = tabShape,
        color = Color.Transparent,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(if (active) 48.dp else 40.dp)
            .testTag("workshop_tab_${tab.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(tabShape)
                .background(
                    if (active) {
                        Brush.verticalGradient(listOf(CardOwnedTop, WorkspaceBg))
                    } else {
                        Brush.verticalGradient(listOf(PanelBgBottom, WellBg))
                    }
                )
                .drawWithContent {
                    drawContent()
                    if (active) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.25f),
                            start = Offset(14f, 3f),
                            end = Offset(size.width - 14f, 3f),
                            strokeWidth = 2.5f
                        )
                    }
                }
                .border(
                    BorderStroke(
                        if (active) 2.5.dp else 2.dp,
                        if (active) GoldTrim else ComicInk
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
                color = if (active) WarmWhite else SubtleSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun WorkshopSubFilterButton(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    sizeDp: Int,
    tag: String,
    onClick: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    Surface(
        onClick = {
            clickSfx()
            onClick()
        },
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(sizeDp.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (selected) {
                        Brush.verticalGradient(listOf(CardOwnedTop, CardBgBottom))
                    } else {
                        Brush.verticalGradient(listOf(PanelBgMid, PanelBgBottom))
                    }
                )
                .border(
                    2.2.dp,
                    if (selected) GoldTrim else ComicInk,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = if (selected) GoldPrimary else MutedSlate,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun WorkshopGridCard(
    item: WorkshopCardItem,
    isPreviewed: Boolean,
    activeTab: WorkshopTab,
    activeSub: WorkshopSubFilter,
    atlas: SpriteAtlasManager,
    onClick: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    val cardShape = RoundedCornerShape(13.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .aspectRatio(1f)
            .then(
                when {
                    item.isEquipped -> Modifier.shadow(8.dp, cardShape, ambientColor = EmeraldTop, spotColor = EmeraldTop)
                    isPreviewed -> Modifier.shadow(6.dp, cardShape, ambientColor = GoldPrimary, spotColor = GoldPrimary)
                    else -> Modifier
                }
            )
            .clip(cardShape)
            .background(
                if (item.isOwned) {
                    Brush.verticalGradient(listOf(CardOwnedTop, CardOwnedBottom))
                } else {
                    Brush.verticalGradient(listOf(CardBg, CardBgBottom))
                }
            )
            .drawWithContent {
                drawContent()
                drawLine(
                    color = Color.White.copy(alpha = if (item.isOwned) 0.20f else 0.08f),
                    start = Offset(10f, 3f),
                    end = Offset(size.width - 10f, 3f),
                    strokeWidth = 2f
                )
            }
            .border(
                width = when {
                    item.isEquipped -> 2.8.dp
                    isPreviewed -> 2.5.dp
                    else -> 2.dp
                },
                color = when {
                    item.isEquipped -> EmeraldTop
                    isPreviewed -> GoldPrimary
                    else -> ComicInk
                },
                shape = cardShape
            )
            .clickable {
                clickSfx()
                onClick()
            }
            .testTag("workshop_item_${item.key}")
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (item.isOwned) 1f else 0.62f),
            contentAlignment = Alignment.Center
        ) {
            WorkshopCardIcon(
                tab = activeTab,
                sub = activeSub,
                itemKey = item.key,
                atlas = atlas
            )
        }

        if (item.isEquipped) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(EmeraldBottom)
                    .border(2.dp, EmeraldTop, CircleShape),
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
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(WellBg.copy(alpha = 0.92f))
                    .border(1.dp, ComicInk, RoundedCornerShape(7.dp))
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

@Composable
internal fun WorkshopCardIcon(
    tab: WorkshopTab,
    sub: WorkshopSubFilter,
    itemKey: String,
    atlas: SpriteAtlasManager
) {
    when (tab) {
        WorkshopTab.FACES -> {
            if (sub == WorkshopSubFilter.FOURTH) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = "Taunt",
                    tint = GoldPrimary,
                    modifier = Modifier.size(30.dp)
                )
            } else {
                val idx = itemKey.substringAfter("_").toIntOrNull() ?: 0
                val bmp = remember(sub, idx) {
                    when (sub) {
                        WorkshopSubFilter.FIRST -> atlas.getFaceCellBitmap(idx)
                        WorkshopSubFilter.SECOND -> atlas.getEyeCellBitmap(idx)
                        else -> atlas.getMouthCellBitmap(idx)
                    }.asImageBitmap()
                }
                Image(
                    bitmap = bmp,
                    contentDescription = itemKey,
                    modifier = Modifier.fillMaxSize(0.84f),
                    contentScale = ContentScale.Fit
                )
            }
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
            else -> PropStyleIcon(WorkshopDecorCatalog.findProp(itemKey), size = 44.dp)
        }
    }
}

@Composable
internal fun WorkshopTauntRowCard(
    item: WorkshopCardItem,
    isPreviewed: Boolean,
    onClick: () -> Unit
) {
    val clickSfx = LocalClickSound.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                when {
                    item.isEquipped -> Brush.verticalGradient(listOf(CardOwnedTop, CardOwnedBottom))
                    isPreviewed -> Brush.verticalGradient(listOf(CardBgHover, CardBg))
                    else -> Brush.verticalGradient(listOf(CardBg, CardBgBottom))
                }
            )
            .border(
                width = when {
                    item.isEquipped -> 2.4.dp
                    isPreviewed -> 2.2.dp
                    else -> 1.6.dp
                },
                color = when {
                    item.isEquipped -> EmeraldTop
                    isPreviewed -> GoldPrimary
                    else -> ComicInk
                },
                shape = shape
            )
            .clickable {
                clickSfx()
                onClick()
            }
            .testTag("workshop_item_${item.key}")
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ChatBubbleOutline,
            contentDescription = null,
            tint = when {
                item.isEquipped -> EmeraldTop
                isPreviewed -> GoldPrimary
                else -> TealAccent
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "\"${item.label}\"",
            fontFamily = PoetsenOneFontFamily,
            fontSize = 12.5.sp,
            color = if (item.isEquipped || isPreviewed) WarmWhite else MutedSlate,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (item.isEquipped) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(EmeraldBottom)
                    .border(1.5.dp, EmeraldTop, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = WarmWhite,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
