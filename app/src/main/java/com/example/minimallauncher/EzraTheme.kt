package com.example.minimallauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class EzraGlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassModal: Color,
    val borderTopLeft: Color,
    val borderBottomRight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentEmerald: Color,
    val accentGold: Color,
    val accentTeal: Color,
    val dangerSoft: Color
)

val MidnightGlassPalette = EzraGlassPalette(
    isDark = true,
    bgTop = Color(0xFF041014),
    bgBottom = Color(0xFF0B232B),
    glassSurface = Color(0x8C11272F),
    glassSurfaceElevated = Color(0xA616333D),
    glassModal = Color(0xEB0B1D24),
    borderTopLeft = Color(0x4DFFFFFF),
    borderBottomRight = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF5F7FA),
    textSecondary = Color(0xFFA3BDC4),
    accentEmerald = Color(0xFF4ADE80),
    accentGold = Color(0xFFFBBF24),
    accentTeal = Color(0xFF2DD4BF),
    dangerSoft = Color(0xFFF87171)
)

val DawnGlassPalette = EzraGlassPalette(
    isDark = false,
    bgTop = Color(0xFFE6F0F2),
    bgBottom = Color(0xFFF7F4EC),
    glassSurface = Color(0xA6FFFFFF),
    glassSurfaceElevated = Color(0xCCFFFFFF),
    glassModal = Color(0xF2F9FBFD),
    borderTopLeft = Color(0xB3FFFFFF),
    borderBottomRight = Color(0x260F2E36),
    textPrimary = Color(0xFF0F2128),
    textSecondary = Color(0xFF4B6770),
    accentEmerald = Color(0xFF15803D),
    accentGold = Color(0xFFB45309),
    accentTeal = Color(0xFF0F766E),
    dangerSoft = Color(0xFFDC2626)
)

val LocalEzraGlass = compositionLocalOf { MidnightGlassPalette }

@Composable
fun Modifier.ezraGlassCard(
    cornerRadius: Dp = 20.dp,
    elevated: Boolean = false
): Modifier {
    val g = LocalEzraGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val fill = if (elevated) g.glassSurfaceElevated else g.glassSurface
    return this
        .clip(shape)
        .background(fill)
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(g.borderTopLeft, g.borderBottomRight)),
            shape = shape
        )
}

@Composable
fun ezraAmbientBackgroundBrush(): Brush {
    val g = LocalEzraGlass.current
    return Brush.verticalGradient(listOf(g.bgTop, g.bgBottom))
}
