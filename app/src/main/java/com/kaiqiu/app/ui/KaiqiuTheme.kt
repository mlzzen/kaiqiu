package com.kaiqiu.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ---------------------------------------------------------------------------
// Brand palette, adapted from kaiqiu-web/src/styles/theme.css
// ---------------------------------------------------------------------------

private val Brand50 = Color(0xFFECFDF5)
private val Brand100 = Color(0xFFD1FAE5)
private val Brand200 = Color(0xFFA7F3D0)
private val Brand300 = Color(0xFF6EE7B7)
private val Brand400 = Color(0xFF34D399)
private val Brand500 = Color(0xFF10B981)
private val Brand600 = Color(0xFF059669)
private val Brand700 = Color(0xFF047857)
private val Brand800 = Color(0xFF065F46)
private val Brand900 = Color(0xFF064E3B)

private val Ink50 = Color(0xFFF8FAFC)
private val Ink100 = Color(0xFFF1F5F9)
private val Ink200 = Color(0xFFE5EAF1)
private val Ink300 = Color(0xFFCBD5E1)
private val Ink400 = Color(0xFF94A3B8)
private val Ink500 = Color(0xFF64748B)
private val Ink600 = Color(0xFF475569)
private val Ink700 = Color(0xFF334155)
private val Ink800 = Color(0xFF1E293B)
private val Ink900 = Color(0xFF0F172A)

private val LightColors: ColorScheme = lightColorScheme(
    primary = Brand600,
    onPrimary = Color.White,
    primaryContainer = Brand50,
    onPrimaryContainer = Brand900,
    secondary = Ink700,
    onSecondary = Color.White,
    secondaryContainer = Ink100,
    onSecondaryContainer = Ink900,
    tertiary = Color(0xFF3B82F6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEFF6FF),
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF4F7FB),
    onBackground = Ink900,
    surface = Color.White,
    onSurface = Ink900,
    surfaceVariant = Ink50,
    onSurfaceVariant = Ink500,
    outline = Color(0xFFE4EAF2),
    outlineVariant = Color(0xFFEEF2F8),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFF1F2),
    onErrorContainer = Color(0xFF881337),
    scrim = Color(0x99000000),
).copy(
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE5EAF1),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE8EEF5),
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Brand500,
    onPrimary = Color(0xFF04231A),
    primaryContainer = Color(0xFF0D3B2E),
    onPrimaryContainer = Brand200,
    secondary = Ink300,
    onSecondary = Ink900,
    secondaryContainer = Color(0xFF1E2B45),
    onSecondaryContainer = Ink100,
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0B1D3A),
    tertiaryContainer = Color(0xFF172D4D),
    onTertiaryContainer = Color(0xFFBFDBFE),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131C2E),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF182339),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF26334D),
    outlineVariant = Color(0xFF1E2A42),
    error = Color(0xFFFB7185),
    onError = Color(0xFF3B0916),
    errorContainer = Color(0xFF3A1B26),
    onErrorContainer = Color(0xFFFFE4E6),
    scrim = Color(0xCC000000),
).copy(
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color(0xFF0B1220),
    surfaceContainerLow = Color(0xFF131C2E),
    surfaceContainer = Color(0xFF162034),
    surfaceContainerHigh = Color(0xFF1A263C),
    surfaceContainerHighest = Color(0xFF1E2B45),
    surfaceBright = Color(0xFF26334D),
    surfaceDim = Color(0xFF0B1220),
)

@Immutable
data class KaiqiuExtraColors(
    val brand: Color,
    val brandSoft: Color,
    val onBrandSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val success: Color,
    val successSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val gold: Color,
    val goldSoft: Color,
    val silver: Color,
    val bronze: Color,
    val background: Color,
    val card: Color,
    val softCard: Color,
    val divider: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val heroStart: Color,
    val heroEnd: Color,
)

private val LightExtraColors = KaiqiuExtraColors(
    brand = Brand600,
    brandSoft = Brand50,
    onBrandSoft = Brand700,
    info = Color(0xFF3B82F6),
    infoSoft = Color(0xFFEFF6FF),
    warning = Color(0xFFD97706),
    warningSoft = Color(0xFFFFFBEB),
    success = Brand600,
    successSoft = Brand50,
    danger = Color(0xFFE11D48),
    dangerSoft = Color(0xFFFFF1F2),
    gold = Color(0xFFD97706),
    goldSoft = Color(0xFFFEF3C7),
    silver = Color(0xFF64748B),
    bronze = Color(0xFFB45309),
    background = Color(0xFFF4F7FB),
    card = Color.White,
    softCard = Color(0xFFF8FAFC),
    divider = Color(0xFFE4EAF2),
    textMuted = Ink500,
    textSubtle = Ink400,
    heroStart = Brand700,
    heroEnd = Color(0xFF0F766E),
)

private val DarkExtraColors = KaiqiuExtraColors(
    brand = Brand500,
    brandSoft = Color(0xFF0D3B2E),
    onBrandSoft = Brand300,
    info = Color(0xFF60A5FA),
    infoSoft = Color(0xFF172D4D),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF33280F),
    success = Brand400,
    successSoft = Color(0xFF0D3B2E),
    danger = Color(0xFFFB7185),
    dangerSoft = Color(0xFF3A1B26),
    gold = Color(0xFFFBBF24),
    goldSoft = Color(0xFF3B2D0E),
    silver = Color(0xFF94A3B8),
    bronze = Color(0xFFF59E0B),
    background = Color(0xFF0B1220),
    card = Color(0xFF131C2E),
    softCard = Color(0xFF182339),
    divider = Color(0xFF26334D),
    textMuted = Color(0xFF94A3B8),
    textSubtle = Color(0xFF64748B),
    heroStart = Color(0xFF064E3B),
    heroEnd = Color(0xFF043C36),
)

val LocalKaiqiuColors = staticCompositionLocalOf { LightExtraColors }

val MaterialTheme.kaiqiuColors: KaiqiuExtraColors
    @Composable
    @ReadOnlyComposable
    get() = LocalKaiqiuColors.current

private val KaiqiuTypography = Typography().run {
    val sans = FontFamily.SansSerif
    copy(
        displayLarge = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 34.sp,
            lineHeight = 42.sp, letterSpacing = (-0.8).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 30.sp,
            lineHeight = 38.sp, letterSpacing = (-0.6).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 28.sp,
            lineHeight = 36.sp, letterSpacing = (-0.5).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 24.sp,
            lineHeight = 32.sp, letterSpacing = (-0.4).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 21.sp,
            lineHeight = 29.sp, letterSpacing = (-0.3).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
            lineHeight = 28.sp, letterSpacing = (-0.2).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
            lineHeight = 23.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 14.sp,
            lineHeight = 21.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp,
            lineHeight = 18.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            lineHeight = 20.sp, letterSpacing = 0.1.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 12.sp,
            lineHeight = 16.sp, letterSpacing = 0.1.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 11.sp,
            lineHeight = 15.sp, letterSpacing = 0.2.sp,
        ),
    )
}

private val KaiqiuShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun KaiqiuTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalKaiqiuColors provides if (darkTheme) DarkExtraColors else LightExtraColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = KaiqiuTypography,
            shapes = KaiqiuShapes,
            content = content,
        )
    }
}

/** Keeps status/navigation bar icons legible when the in-app theme differs from the system. */
@Composable
fun SystemBarsAppearance(darkTheme: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
