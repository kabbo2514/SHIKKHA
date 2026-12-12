package com.nctb.learn.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Tokens ported 1:1 from Shikkha (Shikkha-edu-v.0.0.3.html).
 * The prototype ships its dark palette in `html.dk`; that is the look we ship:
 *
 *   --bg #0B1310  --card #131E19  --ink #EDF3EA  --muted #8FA196  --line #22322B
 *   --green #0E3B2E  --lime #C6F24E  --orange #FF7A3D  --red #D9482B
 *   nav / explain / dark tile #1B2A23, soft fills #22322B
 */

val Green = Color(0xFF0E3B2E)
val Green2 = Color(0xFF165442)
val Lime = Color(0xFFC6F24E)
val Orange = Color(0xFFFF7A3D)
val Red = Color(0xFFD9482B)

val Bg = Color(0xFF0B1310)
val CardBg = Color(0xFF131E19)
val Ink = Color(0xFFEDF3EA)
val Muted = Color(0xFF8FA196)
val Line = Color(0xFF22322B)
val Surface3 = Color(0xFF22322B) // --soft / unselected fills
val NavBg = Color(0xFF1B2A23)    // nav, explain, .tile.dark
val OrangeSoft = Color(0xFF3A2418)
val OrangeInk = Color(0xFFFFA070)

// Light palette from the same file's :root block. The demo ships both themes
// and a Dark mode switch, so the app does too.
val BgLight = Color(0xFFF4F3EE)
val CardLight = Color(0xFFFFFFFF)
val InkLight = Color(0xFF10190F)
val MutedLight = Color(0xFF6B7468)
val LineLight = Color(0xFFE4E3DB)
val SoftLight = Color(0xFFEFEEE6)

// Older screens still reference these names; keep them on-palette so every
// inner screen inherits the new look instead of drifting back to blue.
val Blue = Green2
val Blue600 = Green2
val BlueDeep = Green
val Emerald = Lime
val Amber = Orange
val Rose = Red
val Violet = Lime

private val AppColors = darkColorScheme(
    primary = Lime,
    onPrimary = Green,
    primaryContainer = Green2,
    onPrimaryContainer = Lime,
    secondary = Lime,
    onSecondary = Green,
    secondaryContainer = Surface3,
    onSecondaryContainer = Ink,
    tertiary = Orange,
    onTertiary = Color(0xFF1A0E06),
    tertiaryContainer = OrangeSoft,
    onTertiaryContainer = OrangeInk,
    background = Bg,
    onBackground = Ink,
    surface = CardBg,
    onSurface = Ink,
    surfaceVariant = Surface3,
    onSurfaceVariant = Muted,
    outline = Line,
    outlineVariant = Line,
    error = Red,
    onError = Color.White,
    errorContainer = Color(0xFF3D2420),
    onErrorContainer = Color(0xFFFFB4A4)
)

private val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color(0xFFF4F3EE),
    primaryContainer = Color(0xFFE9F7C2),
    onPrimaryContainer = Green,
    secondary = Green2,
    onSecondary = Color.White,
    secondaryContainer = SoftLight,
    onSecondaryContainer = InkLight,
    tertiary = Orange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE9DD),
    onTertiaryContainer = Color(0xFF8A4A2A),
    background = BgLight,
    onBackground = InkLight,
    surface = CardLight,
    onSurface = InkLight,
    surfaceVariant = SoftLight,
    onSurfaceVariant = MutedLight,
    outline = LineLight,
    outlineVariant = LineLight,
    error = Red,
    onError = Color.White
)

/** Tokens the Material scheme has no slot for. */
@Immutable
data class AppTones(
    val bg: Color = Bg,
    val card: Color = CardBg,
    val ink: Color = Ink,
    val ink2: Color = Ink,
    val muted: Color = Muted,
    val faint: Color = Color(0xFF6A7B72),
    val line: Color = Line,
    val lineStrong: Color = Color(0xFF2A3A33),
    val surface2: Color = Color(0xFF101A16),
    val surface3: Color = Surface3,
    val soft: Color = Surface3,
    val nav: Color = NavBg,
    val green: Color = Green,
    val green2: Color = Green2,
    val lime: Color = Lime,
    val orange: Color = Orange,
    val red: Color = Red,
    val isDark: Boolean = true,
    // In dark mode primary buttons are lime with dark-green text; in light mode
    // they are green with light text, exactly like the demo's .btn.primary.
    val primaryBtn: Color = Lime,
    val onPrimaryBtn: Color = Green
)

val DarkTones = AppTones()

val LightTones = AppTones(
    bg = BgLight,
    card = CardLight,
    ink = InkLight,
    ink2 = InkLight,
    muted = MutedLight,
    faint = Color(0xFF8A9284),
    line = LineLight,
    lineStrong = Color(0xFFD6D5CB),
    surface2 = Color(0xFFFBFAF6),
    surface3 = SoftLight,
    soft = SoftLight,
    nav = Green,
    isDark = false,
    primaryBtn = Green,
    onPrimaryBtn = Color(0xFFF4F3EE)
)

val LocalTones = staticCompositionLocalOf { DarkTones }

val tones: AppTones
    @Composable @ReadOnlyComposable get() = LocalTones.current

/** Brand tints, alpha-blended like the reference's *-soft tokens. */
fun soft(color: Color): Color = color.copy(alpha = 0.12f)

/** The reference sets font-family on <body>, so every style starts from Geist. */
private fun ui(style: TextStyle): TextStyle = style.copy(fontFamily = Geist)

private val AppTypography = Typography(
    displaySmall = ui(TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.8).sp
    )),
    headlineLarge = ui(TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 29.sp, letterSpacing = (-0.8).sp
    )),
    headlineMedium = ui(TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.6).sp
    )),
    headlineSmall = ui(TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.3).sp
    )),
    titleLarge = ui(TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = (-0.2).sp
    )),
    titleMedium = ui(TextStyle(
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.1).sp
    )),
    titleSmall = ui(TextStyle(
        fontWeight = FontWeight.Medium, fontSize = 13.5.sp, lineHeight = 19.sp
    )),
    bodyLarge = ui(TextStyle(fontSize = 14.5.sp, lineHeight = 22.sp)),
    bodyMedium = ui(TextStyle(fontSize = 13.5.sp, lineHeight = 21.sp)),
    bodySmall = ui(TextStyle(fontSize = 11.5.sp, lineHeight = 17.sp)),
    labelLarge = ui(TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)),
    labelMedium = ui(TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp)),
    labelSmall = ui(TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.9.sp))
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NctbTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTones provides if (darkTheme) DarkTones else LightTones) {
        MaterialTheme(
            colorScheme = if (darkTheme) AppColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes
        ) {
            // Any Text without an explicit style also gets the reference face.
            ProvideTextStyle(AppTypography.bodyLarge, content)
        }
    }
}
