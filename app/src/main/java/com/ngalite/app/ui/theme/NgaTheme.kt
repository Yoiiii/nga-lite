package com.ngalite.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class NgaStyleMode(val label: String, val subtitle: String) {
    EDITORIAL("纸墨编辑部", "暖纸底色 · 通栏极细分割"),
    PURE("纯净留白", "极简白卡片 · 清爽留白"),
    INK("静谧墨夜", "深炭护眼 · 暖金点缀")
}

@Immutable
data class NgaColors(
    val bg: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val dockBg: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val pillActiveBg: Color,
    val pillActiveInk: Color,
    val quoteBar: Color,
    val quoteBg: Color,
    val danger: Color,
    val success: Color,
    val isDark: Boolean,
    val useCardFeed: Boolean
)

val EditorialColors = NgaColors(
    bg = Color(0xFFFAF8F4),
    surface = Color(0xFFFAF8F4),
    surfaceSubtle = Color(0xFFF2EDE3),
    dockBg = Color(0xF0FFFDF9),
    hairline = Color(0x14261E14),
    hairlineStrong = Color(0x26261E14),
    ink = Color(0xFF1C1915),
    inkSecondary = Color(0xFF625B52),
    inkTertiary = Color(0xFF9C9489),
    accent = Color(0xFFA65D24),
    accentSoft = Color(0x1AA65D24),
    pillActiveBg = Color(0xFF1C1915),
    pillActiveInk = Color(0xFFFAF8F4),
    quoteBar = Color(0xFFC4A988),
    quoteBg = Color(0xFFF3EEE4),
    danger = Color(0xFFC04236),
    success = Color(0xFF2B7A52),
    isDark = false,
    useCardFeed = false
)

val PureColors = NgaColors(
    bg = Color(0xFFF5F6F8),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEFF1F5),
    dockBg = Color(0xF0FFFFFF),
    hairline = Color(0x100F172A),
    hairlineStrong = Color(0x1F0F172A),
    ink = Color(0xFF111318),
    inkSecondary = Color(0xFF5B6270),
    inkTertiary = Color(0xFF9199A8),
    accent = Color(0xFF111318),
    accentSoft = Color(0x12111318),
    pillActiveBg = Color(0xFF111318),
    pillActiveInk = Color(0xFFFFFFFF),
    quoteBar = Color(0xFFCBD5E1),
    quoteBg = Color(0xFFF8F9FB),
    danger = Color(0xFFDC2626),
    success = Color(0xFF059669),
    isDark = false,
    useCardFeed = true
)

val InkColors = NgaColors(
    bg = Color(0xFF0D0F12),
    surface = Color(0xFF13161B),
    surfaceSubtle = Color(0xFF1A1E26),
    dockBg = Color(0xF0161A21),
    hairline = Color(0x14FFFFFF),
    hairlineStrong = Color(0x24FFFFFF),
    ink = Color(0xFFEEF0F4),
    inkSecondary = Color(0xFF949DAB),
    inkTertiary = Color(0xFF636D7D),
    accent = Color(0xFFD49B54),
    accentSoft = Color(0x24D49B54),
    pillActiveBg = Color(0xFFEEF0F4),
    pillActiveInk = Color(0xFF0D0F12),
    quoteBar = Color(0xFF3D4554),
    quoteBg = Color(0xFF171B22),
    danger = Color(0xFFF06558),
    success = Color(0xFF34D399),
    isDark = true,
    useCardFeed = true
)

val LocalNgaColors = staticCompositionLocalOf { EditorialColors }

@Composable
fun NgaLiteTheme(
    styleMode: NgaStyleMode = NgaStyleMode.EDITORIAL,
    content: @Composable () -> Unit
) {
    val ngaColors = when (styleMode) {
        NgaStyleMode.EDITORIAL -> EditorialColors
        NgaStyleMode.PURE -> PureColors
        NgaStyleMode.INK -> InkColors
    }

    val m3Scheme = if (ngaColors.isDark) {
        darkColorScheme(
            primary = ngaColors.accent,
            onPrimary = ngaColors.pillActiveInk,
            background = ngaColors.bg,
            onBackground = ngaColors.ink,
            surface = ngaColors.surface,
            onSurface = ngaColors.ink,
            surfaceVariant = ngaColors.surfaceSubtle,
            onSurfaceVariant = ngaColors.inkSecondary,
            outline = ngaColors.hairlineStrong
        )
    } else {
        lightColorScheme(
            primary = ngaColors.accent,
            onPrimary = ngaColors.pillActiveInk,
            background = ngaColors.bg,
            onBackground = ngaColors.ink,
            surface = ngaColors.surface,
            onSurface = ngaColors.ink,
            surfaceVariant = ngaColors.surfaceSubtle,
            onSurfaceVariant = ngaColors.inkSecondary,
            outline = ngaColors.hairlineStrong
        )
    }

    CompositionLocalProvider(LocalNgaColors provides ngaColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content
        )
    }
}
