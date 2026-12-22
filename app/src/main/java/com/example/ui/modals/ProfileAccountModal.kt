package com.example.ui.modals

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.PlayerProfile
import com.example.model.ProgressionSystem
import com.example.ui.components.tutorialTarget
import com.example.ui.theme.*

@Composable
fun ProfileAccountModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    onLogin: (String) -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit
) {
    val levelState = remember(profile.xp) { ProgressionSystem.computeLevelState(profile.xp) }
    val faceBmp = remember(profile.customFace) {
        atlas.getCustomFaceBitmap(profile.customFace, 180).asImageBitmap()
    }
    var nameDraft by remember(profile.username) { mutableStateOf(profile.username) }
    var isInputFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val accentColor by animateColorAsState(
        targetValue = if (profile.isLoggedIn) EmeraldTop else GoldPrimary,
        animationSpec = tween(320),
        label = "account_accent"
    )
    val accentBottom = if (profile.isLoggedIn) EmeraldBottom else GoldAmber
    val trimmedDraft = nameDraft.trim()
    val effectiveName = trimmedDraft.ifEmpty { profile.username }
    val canSubmit = effectiveName.isNotBlank()

    val submitLogin = {
        if (canSubmit) {
            focusManager.clearFocus()
            onLogin(effectiveName)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD8050811), Color(0xE8080D1A))
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 560.dp
        val maxCardWidth = if (isWide) 640.dp else 420.dp
        val cardShape = RoundedCornerShape(26.dp)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxCardWidth)
                .heightIn(max = maxHeight * 0.94f)
                .shadow(28.dp, cardShape, ambientColor = Color.Black, spotColor = accentColor.copy(alpha = 0.35f))
                .clip(cardShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF1B2742), Color(0xFF101829), Color(0xFF0B1120)),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 700f)
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.26f),
                            accentColor.copy(alpha = 0.40f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = cardShape
                )
                .clickable(enabled = false) {}
        ) {
            // Subtle atmospheric glow + diagonal light sheen backdrop
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * if (isWide) 0.22f else 0.5f, size.height * 0.16f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SkyTop.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.88f),
                        radius = size.maxDimension * 0.48f
                    )
                )
                // Fine top hairline bevel
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(28f, 1.5f),
                    end = Offset(size.width - 28f, 1.5f),
                    strokeWidth = 2f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isWide) 22.dp else 18.dp, vertical = if (isWide) 16.dp else 18.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accentColor.copy(alpha = 0.25f), accentColor.copy(alpha = 0.08f))
                                    )
                                )
                                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (profile.isLoggedIn) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Fighter Account",
                                fontFamily = GoogleSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = WarmWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (profile.isLoggedIn) "Profile synced on this device" else "Sign in to claim your arena tag",
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = SubtleSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("profile_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = MutedSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(if (isWide) 14.dp else 18.dp))

                if (isWide) {
                    // Landscape / Tablet split showcase layout
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountIdentityPanel(
                            profile = profile,
                            faceBmp = faceBmp,
                            levelProgressPct = levelState.progressPct.toFloat(),
                            xpIntoLevel = levelState.xpIntoLevel,
                            xpNeededForNext = levelState.xpNeededForNext,
                            accentColor = accentColor,
                            accentBottom = accentBottom,
                            modifier = Modifier.weight(1.02f)
                        )
                        // Subtle vertical hairline divider
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(190.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)
                                    )
                                )
                        )
                        AccountAuthForm(
                            profile = profile,
                            nameDraft = nameDraft,
                            onNameChange = { nameDraft = it.take(18) },
                            isInputFocused = isInputFocused,
                            onFocusChanged = { isInputFocused = it },
                            accentColor = accentColor,
                            canSubmit = canSubmit,
                            onSubmit = submitLogin,
                            onLogout = onLogout,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    // Portrait stacked layout
                    AccountIdentityPanel(
                        profile = profile,
                        faceBmp = faceBmp,
                        levelProgressPct = levelState.progressPct.toFloat(),
                        xpIntoLevel = levelState.xpIntoLevel,
                        xpNeededForNext = levelState.xpNeededForNext,
                        accentColor = accentColor,
                        accentBottom = accentBottom,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)
                                )
                            )
                    )
                    Spacer(Modifier.height(16.dp))
                    AccountAuthForm(
                        profile = profile,
                        nameDraft = nameDraft,
                        onNameChange = { nameDraft = it.take(18) },
                        isInputFocused = isInputFocused,
                        onFocusChanged = { isInputFocused = it },
                        accentColor = accentColor,
                        canSubmit = canSubmit,
                        onSubmit = submitLogin,
                        onLogout = onLogout,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountIdentityPanel(
    profile: PlayerProfile,
    faceBmp: androidx.compose.ui.graphics.ImageBitmap,
    levelProgressPct: Float,
    xpIntoLevel: Int,
    xpNeededForNext: Int,
    accentColor: Color,
    accentBottom: Color,
    modifier: Modifier = Modifier
) {
    val targetFraction = (levelProgressPct / 100f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.85f),
        label = "account_xp_bar"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Avatar Medallion + Level Shield
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(accentColor.copy(alpha = 0.34f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0E1626))
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(listOf(accentColor, accentBottom, GoldPrimary)),
                        shape = CircleShape
                    )
                    .padding(3.dp)
            ) {
                Image(
                    bitmap = faceBmp,
                    contentDescription = profile.username,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            // Level Badge Pill overlapping bottom-right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 2.dp)
                    .shadow(6.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(GoldPrimary, GoldAmber)))
                    .border(2.dp, Color(0xFF0E1626), RoundedCornerShape(10.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Lv. ${profile.accountLevel}",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 11.sp,
                    color = GoldDarkText
                )
            }
        }

        // Status Pill + Fighter Name
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.38f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = if (profile.isLoggedIn) "ONLINE ACCOUNT" else "GUEST MODE",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = accentColor
                )
            }
            Text(
                text = if (profile.isLoggedIn) profile.username else "Guest Fighter",
                fontFamily = GoogleSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = WarmWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Sleek XP Rail
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LEVEL PROGRESS",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    color = SubtleSlate
                )
                Text(
                    text = "$xpIntoLevel / $xpNeededForNext XP",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = MutedSlate
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0A101D))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            ) {
                if (animatedFraction > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction.coerceIn(0.05f, 1f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(EmeraldBottom, accentColor, GoldPrimary)
                                )
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }

        // Clean Glass Stats Strip (Matches & Kills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountStatChip(
                icon = Icons.Rounded.SportsEsports,
                iconTint = SkyTop,
                label = "MATCHES",
                value = "${profile.matchesPlayed}",
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(Color.White.copy(alpha = 0.10f))
            )
            AccountStatChip(
                icon = Icons.Rounded.LocalFireDepartment,
                iconTint = ArcadeOrangeTop,
                label = "KILLS",
                value = "${profile.totalKills}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AccountStatChip(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(7.dp))
        Column {
            Text(
                text = value,
                fontFamily = GoogleSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = WarmWhite
            )
            Text(
                text = label,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp,
                color = SubtleSlate
            )
        }
    }
}

@Composable
private fun AccountAuthForm(
    profile: PlayerProfile,
    nameDraft: String,
    onNameChange: (String) -> Unit,
    isInputFocused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    accentColor: Color,
    canSubmit: Boolean,
    onSubmit: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fieldBorderColor by animateColorAsState(
        targetValue = if (isInputFocused) accentColor else Color.White.copy(alpha = 0.14f),
        animationSpec = tween(200),
        label = "name_field_border"
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fighter Name Input
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FIGHTER TAG",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp,
                    color = MutedSlate
                )
                Text(
                    text = "${nameDraft.length}/18",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.5.sp,
                    color = SubtleSlate
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A101D))
                    .border(
                        width = if (isInputFocused) 1.8.dp else 1.dp,
                        color = fieldBorderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AlternateEmail,
                    contentDescription = null,
                    tint = if (isInputFocused) accentColor else SubtleSlate,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (nameDraft.isEmpty()) {
                        Text(
                            text = "Enter your fighter name",
                            fontFamily = DmSansFontFamily,
                            fontSize = 14.sp,
                            color = SubtleSlate.copy(alpha = 0.65f)
                        )
                    }
                    BasicTextField(
                        value = nameDraft,
                        onValueChange = onNameChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = GoogleSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = WarmWhite
                        ),
                        cursorBrush = SolidColor(accentColor),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { onFocusChanged(it.isFocused) }
                            .testTag("profile_name_input")
                    )
                }
                if (nameDraft.isNotEmpty()) {
                    IconButton(onClick = { onNameChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = "Clear name",
                            tint = SubtleSlate.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Primary Sign In / Save CTA
        val primaryTop = if (canSubmit) EmeraldTop else Color(0xFF334155)
        val primaryBottom = if (canSubmit) Color(0xFF059669) else Color(0xFF1E293B)
        Surface(
            onClick = onSubmit,
            enabled = canSubmit,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .shadow(
                    elevation = if (canSubmit) 10.dp else 0.dp,
                    shape = RoundedCornerShape(14.dp),
                    ambientColor = EmeraldBottom,
                    spotColor = EmeraldTop.copy(alpha = 0.45f)
                )
                .tutorialTarget("profile_login_button")
                .testTag("profile_login_button")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(primaryTop, primaryBottom)))
                    .border(
                        width = 1.dp,
                        color = if (canSubmit) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Soft upper gloss
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (profile.isLoggedIn) Icons.Rounded.CheckCircle else Icons.Rounded.Login,
                        contentDescription = null,
                        tint = if (canSubmit) Color(0xFF022C22) else SubtleSlate,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = if (profile.isLoggedIn) "Save & Stay Signed In" else "Sign In as Fighter",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (canSubmit) Color(0xFF022C22) else SubtleSlate
                    )
                    if (!profile.loginBonusClaimed) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GoldPrimary)
                                .border(1.5.dp, Color(0xFF022C22), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "+${PlayerProfile.LOGIN_BONUS_COINS}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = GoldDarkText
                            )
                        }
                    }
                }
            }
        }

        // Secondary Log Out Control (Refined outlined pill — never cheap flat gray)
        Surface(
            onClick = onLogout,
            enabled = profile.isLoggedIn,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_logout_button")
        ) {
            val roseAlpha = if (profile.isLoggedIn) 0.14f else 0.04f
            val borderAlpha = if (profile.isLoggedIn) 0.42f else 0.10f
            val contentColor = if (profile.isLoggedIn) RoseDanger else SubtleSlate.copy(alpha = 0.55f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RoseDanger.copy(alpha = roseAlpha))
                    .border(
                        width = 1.dp,
                        color = if (profile.isLoggedIn) RoseDanger.copy(alpha = borderAlpha) else Color.White.copy(alpha = borderAlpha),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Logout,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (profile.isLoggedIn) "Log Out to Guest" else "Currently in Guest Mode",
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = contentColor
                    )
                }
            }
        }
    }
}
