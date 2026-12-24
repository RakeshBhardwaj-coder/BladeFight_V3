package com.example.ui.modals

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.SpriteAtlasManager
import com.example.model.PlayerProfile
import com.example.model.ProgressionSystem
import com.example.ui.components.tutorialTarget
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProfileAccountModal(
    profile: PlayerProfile,
    atlas: SpriteAtlasManager,
    authLoading: Boolean = false,
    authError: String? = null,
    authNotice: String? = null,
    onEmailSignIn: (String, String) -> Unit = { _, _ -> },
    onEmailSignUp: (String, String, String) -> Unit = { _, _, _ -> },
    onForgotPassword: (String) -> Unit = {},
    onSaveName: (String) -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    val levelState = remember(profile.xp) { ProgressionSystem.computeLevelState(profile.xp) }
    val faceBmp by produceState(
        initialValue = atlas.getDefaultSmileyBitmap().asImageBitmap(),
        key1 = profile.customFace
    ) {
        value = withContext(Dispatchers.Default) {
            atlas.getCustomFaceBitmap(profile.customFace, 180).asImageBitmap()
        }
    }
    var nameDraft by remember(profile.username) { mutableStateOf(profile.username) }
    var isInputFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val accentColor by animateColorAsState(
        targetValue = if (profile.isLoggedIn) TealAccent else GoldPrimary,
        animationSpec = tween(280),
        label = "account_accent"
    )
    val effectiveName = nameDraft.trim().ifEmpty { profile.username }
    val canSaveName = effectiveName.isNotBlank()

    val submitName = {
        if (canSaveName) {
            focusManager.clearFocus()
            onSaveName(effectiveName)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ModalBackdrop)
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
        val maxCardWidth = if (isWide) 660.dp else 430.dp

        CartoonPanel(
            goldTrim = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxCardWidth)
                .heightIn(max = maxHeight * 0.94f)
                .clickable(enabled = false) {}
        ) {
            // Top Beveled Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WellBg.copy(alpha = 0.72f))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.verticalGradient(listOf(CardOwnedTop, CardBgBottom)))
                            .border(2.2.dp, GoldTrim, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (profile.isLoggedIn) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        StudioDisplayTitle(
                            text = strings.fighterAccount,
                            fontSize = if (isWide) 21.sp else 18.sp,
                            color = GoldPrimary
                        )
                        val headerSub = if (profile.isLoggedIn) {
                            strings.emailSignedInSub
                        } else {
                            strings.accountSecuredSub
                        }
                        Text(
                            text = headerSub,
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 11.5.sp,
                            color = MutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                StudioCloseButton(
                    onClick = onClose,
                    contentDescription = strings.close,
                    tag = "profile_close_button"
                )
            }

            HorizontalDivider(thickness = 2.dp, color = GoldTrim.copy(alpha = 0.55f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isWide) 20.dp else 16.dp, vertical = 16.dp)
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountIdentityPanel(
                            profile = profile,
                            faceBmp = faceBmp,
                            levelProgressPct = levelState.progressPct.toFloat(),
                            xpIntoLevel = levelState.xpIntoLevel,
                            xpNeededForNext = levelState.xpNeededForNext,
                            accentColor = accentColor,
                            modifier = Modifier.weight(1.02f)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(190.dp)
                                .background(GoldTrim.copy(alpha = 0.25f))
                        )
                        AccountAuthForm(
                            profile = profile,
                            nameDraft = nameDraft,
                            onNameChange = { nameDraft = it.take(18) },
                            isInputFocused = isInputFocused,
                            onFocusChanged = { isInputFocused = it },
                            accentColor = accentColor,
                            authLoading = authLoading,
                            authError = authError,
                            authNotice = authNotice,
                            canSaveName = canSaveName,
                            onEmailSignIn = onEmailSignIn,
                            onEmailSignUp = onEmailSignUp,
                            onForgotPassword = onForgotPassword,
                            onSaveName = submitName,
                            onLogout = onLogout,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    AccountIdentityPanel(
                        profile = profile,
                        faceBmp = faceBmp,
                        levelProgressPct = levelState.progressPct.toFloat(),
                        xpIntoLevel = levelState.xpIntoLevel,
                        xpNeededForNext = levelState.xpNeededForNext,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(thickness = 1.5.dp, color = GoldTrim.copy(alpha = 0.28f))
                    Spacer(Modifier.height(14.dp))
                    AccountAuthForm(
                        profile = profile,
                        nameDraft = nameDraft,
                        onNameChange = { nameDraft = it.take(18) },
                        isInputFocused = isInputFocused,
                        onFocusChanged = { isInputFocused = it },
                        accentColor = accentColor,
                        authLoading = authLoading,
                        authError = authError,
                        authNotice = authNotice,
                        canSaveName = canSaveName,
                        onEmailSignIn = onEmailSignIn,
                        onEmailSignUp = onEmailSignUp,
                        onForgotPassword = onForgotPassword,
                        onSaveName = submitName,
                        onLogout = onLogout,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun effectiveDisplayName(draft: String, fallback: String): String {
    return draft.trim().ifBlank { fallback }
}

@Composable
private fun AccountIdentityPanel(
    profile: PlayerProfile,
    faceBmp: ImageBitmap,
    levelProgressPct: Float,
    xpIntoLevel: Int,
    xpNeededForNext: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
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
        // Avatar Medallion + Overlapping Gold Level Badge
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .shadow(8.dp, CircleShape, ambientColor = ComicDeepShadow, spotColor = ComicDeepShadow)
                    .clip(CircleShape)
                    .background(WellBg)
                    .border(3.dp, accentColor, CircleShape)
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
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 6.dp, y = 2.dp)
                    .shadow(4.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(GoldPrimary, GoldAmber)))
                    .border(2.dp, ComicInk, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LV.${profile.accountLevel}",
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 11.5.sp,
                    color = GoldDarkText
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(WellBg)
                    .border(1.5.dp, accentColor.copy(alpha = 0.78f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                val badgeText = if (profile.isLoggedIn) {
                    strings.emailAccountBadge
                } else {
                    strings.guestModeBadge
                }
                Text(
                    text = badgeText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = accentColor
                )
            }
            Text(
                text = if (profile.isLoggedIn) profile.username else strings.guestFighter,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 21.sp,
                color = WarmWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (profile.isLoggedIn && profile.email.isNotBlank()) {
                Text(
                    text = profile.email,
                    fontFamily = DmSansFontFamily,
                    fontSize = 11.5.sp,
                    color = MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // XP Progress Track
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.levelProgress,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = SubtleSlate
                )
                Text(
                    text = "$xpIntoLevel / $xpNeededForNext XP",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = GoldPrimary
                )
            }
            CartoonWell(
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                if (animatedFraction > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction.coerceIn(0.06f, 1f))
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(TealDeep, TealAccent, GoldPrimary)))
                    )
                }
            }
        }

        // Stats Strip
        CartoonCard(
            goldTrim = false,
            borderColor = ComicInk,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccountStatChip(
                    icon = Icons.Rounded.SportsEsports,
                    iconTint = TealAccent,
                    label = strings.matches,
                    value = "${profile.matchesPlayed}",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(30.dp)
                        .background(GoldTrim.copy(alpha = 0.35f))
                )
                AccountStatChip(
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = ArcadeOrangeTop,
                    label = strings.kills,
                    value = "${profile.totalKills}",
                    modifier = Modifier.weight(1f)
                )
            }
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
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(7.dp))
        Column {
            Text(
                text = value,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 16.sp,
                color = WarmWhite
            )
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                color = MutedSlate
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
    authLoading: Boolean,
    authError: String?,
    authNotice: String?,
    canSaveName: Boolean,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onSaveName: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val clickSfx = LocalClickSound.current
    val focusManager = LocalFocusManager.current
    val fieldBorderColor by animateColorAsState(
        targetValue = if (isInputFocused) GoldTrim else ComicInk,
        animationSpec = tween(200),
        label = "name_field_border"
    )
    var createMode by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf(profile.email) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Fighter Tag field + inline Save icon button
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.fighterTag,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    color = GoldPrimary
                )
                Text(
                    text = "${nameDraft.length}/18",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    color = SubtleSlate
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CartoonWell(
                    shape = RoundedCornerShape(14.dp),
                    borderColor = fieldBorderColor,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AlternateEmail,
                            contentDescription = null,
                            tint = if (isInputFocused) GoldPrimary else TealAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (nameDraft.isEmpty()) {
                                Text(
                                    text = strings.enterFighterName,
                                    fontFamily = PoetsenOneFontFamily,
                                    fontSize = 12.5.sp,
                                    color = SubtleSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = nameDraft,
                                onValueChange = onNameChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = OswaldFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = WarmWhite
                                ),
                                cursorBrush = SolidColor(accentColor),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { onSaveName() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { onFocusChanged(it.isFocused) }
                                    .testTag("profile_name_input")
                            )
                        }
                        if (nameDraft.isNotEmpty()) {
                            IconButton(onClick = {
                                clickSfx()
                                onNameChange("")
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.Cancel,
                                    contentDescription = "Clear",
                                    tint = MutedSlate,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
                ArcadeIconButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = strings.saveFighterTag,
                    onClick = onSaveName,
                    enabled = canSaveName,
                    bgColor = if (canSaveName) TealDeep else CardBg,
                    tint = if (canSaveName) WarmWhite else SubtleSlate,
                    borderColor = if (canSaveName) GoldTrim else ComicInk,
                    tag = "profile_save_name_button"
                )
            }
        }

        // Inline Auth Error Banner
        if (!authError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CrimsonBottom.copy(alpha = 0.25f))
                    .border(1.5.dp, RoseDanger.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = RoseDanger,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = authError,
                    fontFamily = DmSansFontFamily,
                    fontSize = 11.5.sp,
                    color = WarmWhite,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Inline Auth Success Notice Banner
        if (!authNotice.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldBottom.copy(alpha = 0.25f))
                    .border(1.5.dp, EmeraldTop.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MarkEmailRead,
                    contentDescription = null,
                    tint = EmeraldTop,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = authNotice,
                    fontFamily = DmSansFontFamily,
                    fontSize = 11.5.sp,
                    color = WarmWhite,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!profile.isLoggedIn) {
            // Mode Switch: Sign In vs Create Account
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(WellBg)
                    .border(1.8.dp, ComicInk, RoundedCornerShape(12.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to strings.signInTab, true to strings.createAccountTab).forEach { (isCreate, label) ->
                    val selected = createMode == isCreate
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (selected) Brush.verticalGradient(listOf(TealAccent, TealDeep))
                                else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                            .clickable(enabled = !authLoading) {
                                clickSfx()
                                createMode = isCreate
                            }
                            .testTag(if (isCreate) "auth_mode_signup_tab" else "auth_mode_signin_tab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = PoetsenOneFontFamily,
                            fontSize = 12.5.sp,
                            color = if (selected) TealDarkText else MutedSlate,
                            maxLines = 1
                        )
                    }
                }
            }

            // Email Field
            CartoonWell(
                shape = RoundedCornerShape(13.dp),
                borderColor = ComicInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Email,
                        contentDescription = strings.emailAddress,
                        tint = TealAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (emailInput.isEmpty()) {
                            Text(
                                text = strings.emailAddress,
                                fontFamily = DmSansFontFamily,
                                fontSize = 13.sp,
                                color = SubtleSlate,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it.take(80) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = WarmWhite
                            ),
                            cursorBrush = SolidColor(TealAccent),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_email_input")
                        )
                    }
                }
            }

            // Password Field
            CartoonWell(
                shape = RoundedCornerShape(13.dp),
                borderColor = ComicInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.passwordLabel,
                        tint = GoldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (passwordInput.isEmpty()) {
                            Text(
                                text = strings.passwordLabel,
                                fontFamily = DmSansFontFamily,
                                fontSize = 13.sp,
                                color = SubtleSlate,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it.take(64) },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            textStyle = TextStyle(
                                fontFamily = DmSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = WarmWhite
                            ),
                            cursorBrush = SolidColor(GoldPrimary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    if (!authLoading) {
                                        if (createMode) onEmailSignUp(emailInput, passwordInput, effectiveDisplayName(nameDraft, profile.username))
                                        else onEmailSignIn(emailInput, passwordInput)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_password_input")
                        )
                    }
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = MutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!createMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !authLoading) {
                                clickSfx()
                                focusManager.clearFocus()
                                onForgotPassword(emailInput)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("profile_forgot_password_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.forgotPassword,
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = TealAccent,
                            textDecoration = TextDecoration.Underline
                        )
                    }
                }
            }

            // Primary Email Auth Action Button
            ArcadeButton(
                onClick = {
                    focusManager.clearFocus()
                    if (createMode) {
                        onEmailSignUp(emailInput, passwordInput, effectiveDisplayName(nameDraft, profile.username))
                    } else {
                        onEmailSignIn(emailInput, passwordInput)
                    }
                },
                enabled = !authLoading,
                topColor = EmeraldTop,
                bottomColor = EmeraldBottom,
                borderColor = GoldTrim,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tutorialTarget("profile_login_button")
                    .testTag("profile_email_submit_button")
            ) {
                if (authLoading) {
                    CircularProgressIndicator(
                        color = EmeraldDarkText,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.signingIn,
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 14.sp,
                        color = EmeraldDarkText,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = if (createMode) Icons.Rounded.PersonAdd else Icons.Rounded.Login,
                        contentDescription = null,
                        tint = EmeraldDarkText,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (createMode) strings.createAccountAction else strings.signInWithEmail,
                        fontFamily = PoetsenOneFontFamily,
                        fontSize = 14.sp,
                        color = EmeraldDarkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!profile.loginBonusClaimed) {
                        Spacer(Modifier.width(7.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GoldPrimary)
                                .border(1.5.dp, ComicInk, RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            GoldCoinDot(size = 11.dp)
                            Text(
                                text = "+${PlayerProfile.LOGIN_BONUS_COINS}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = GoldDarkText
                            )
                        }
                    }
                }
            }
        } else {
            // Verified Signed-In Banner
            ArcadeButton(
                onClick = onSaveName,
                enabled = canSaveName && !authLoading,
                topColor = EmeraldTop,
                bottomColor = EmeraldBottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .tutorialTarget("profile_login_button")
                    .testTag("profile_login_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = EmeraldDarkText,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = strings.saveFighterTag,
                    fontFamily = PoetsenOneFontFamily,
                    fontSize = 14.sp,
                    color = EmeraldDarkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Sign Out Button
        ArcadeButton(
            onClick = onLogout,
            enabled = profile.isLoggedIn && !authLoading,
            topColor = if (profile.isLoggedIn) CrimsonTop else CardBg,
            bottomColor = if (profile.isLoggedIn) CrimsonBottom else WellBg,
            tag = "profile_logout_button",
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Logout,
                contentDescription = null,
                tint = if (profile.isLoggedIn) WarmWhite else SubtleSlate,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (profile.isLoggedIn) strings.signOut else strings.currentlyGuest,
                fontFamily = PoetsenOneFontFamily,
                fontSize = 13.5.sp,
                color = if (profile.isLoggedIn) WarmWhite else SubtleSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
