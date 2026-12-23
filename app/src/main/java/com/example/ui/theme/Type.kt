package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val KavoonFontFamily = FontFamily(
    Font(R.font.kavoon, FontWeight.Normal),
    Font(R.font.kavoon, FontWeight.Medium),
    Font(R.font.kavoon, FontWeight.SemiBold),
    Font(R.font.kavoon, FontWeight.Bold),
    Font(R.font.kavoon, FontWeight.ExtraBold),
    Font(R.font.kavoon, FontWeight.Black)
)

val FredokaFontFamily = KavoonFontFamily

val BoogalooFontFamily = FontFamily(
    Font(R.font.boogaloo, FontWeight.Normal),
    Font(R.font.boogaloo, FontWeight.Medium),
    Font(R.font.boogaloo, FontWeight.SemiBold),
    Font(R.font.boogaloo, FontWeight.Bold),
    Font(R.font.boogaloo, FontWeight.ExtraBold),
    Font(R.font.boogaloo, FontWeight.Black)
)

val PoetsenOneFontFamily = FontFamily(
    Font(R.font.poetsen_one, FontWeight.Normal),
    Font(R.font.poetsen_one, FontWeight.Medium),
    Font(R.font.poetsen_one, FontWeight.SemiBold),
    Font(R.font.poetsen_one, FontWeight.Bold),
    Font(R.font.poetsen_one, FontWeight.ExtraBold),
    Font(R.font.poetsen_one, FontWeight.Black)
)

val GoogleSansFontFamily = FontFamily(
    Font(R.font.google_sans, FontWeight.Normal),
    Font(R.font.google_sans, FontWeight.Medium),
    Font(R.font.google_sans, FontWeight.SemiBold),
    Font(R.font.google_sans, FontWeight.Bold),
    Font(R.font.google_sans, FontWeight.ExtraBold)
)

val RoadRageFontFamily = FontFamily(
    Font(R.font.road_rage, FontWeight.Normal)
)

val GeoFontFamily = FontFamily(
    Font(R.font.geo, FontWeight.Normal),
    Font(R.font.geo, FontWeight.Medium),
    Font(R.font.geo, FontWeight.SemiBold),
    Font(R.font.geo, FontWeight.Bold),
    Font(R.font.geo, FontWeight.ExtraBold)
)

val ChangaOneFontFamily = FontFamily(
    Font(R.font.changa_one, FontWeight.Normal),
    Font(R.font.changa_one, FontWeight.Medium),
    Font(R.font.changa_one, FontWeight.SemiBold),
    Font(R.font.changa_one, FontWeight.Bold),
    Font(R.font.changa_one, FontWeight.ExtraBold)
)

val AlfaSlabOneFontFamily = FontFamily(
    Font(R.font.alfa_slab_one, FontWeight.Normal),
    Font(R.font.alfa_slab_one, FontWeight.Medium),
    Font(R.font.alfa_slab_one, FontWeight.SemiBold),
    Font(R.font.alfa_slab_one, FontWeight.Bold),
    Font(R.font.alfa_slab_one, FontWeight.ExtraBold)
)

val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
    Font(R.font.dm_sans, FontWeight.ExtraBold)
)

val JakartaFontFamily = PoetsenOneFontFamily

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Bold),
    Font(R.font.jetbrains_mono, FontWeight.ExtraBold)
)

val OswaldFontFamily = FontFamily(
    Font(R.font.oswald, FontWeight.Normal),
    Font(R.font.oswald, FontWeight.Medium),
    Font(R.font.oswald, FontWeight.SemiBold),
    Font(R.font.oswald, FontWeight.Bold),
    Font(R.font.oswald, FontWeight.ExtraBold)
)

val Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = KavoonFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.5.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = KavoonFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = KavoonFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 21.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BoogalooFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PoetsenOneFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PoetsenOneFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 17.sp
    )
)
