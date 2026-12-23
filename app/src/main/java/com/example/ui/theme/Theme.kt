package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BladeFightColorScheme = darkColorScheme(
    primary = ArcadeOrangeTop,
    onPrimary = WarmWhite,
    secondary = GoldPrimary,
    onSecondary = GoldDarkText,
    tertiary = TealAccent,
    onTertiary = TealDarkText,
    background = ArenaBg,
    onBackground = WarmWhite,
    surface = CardBg,
    onSurface = WarmWhite,
    surfaceVariant = PanelBgMid,
    onSurfaceVariant = MutedSlate,
    error = RoseDanger,
    outline = ComicInk
)

@Composable
fun BladeFightTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BladeFightColorScheme,
        typography = Typography,
        content = content
    )
}
