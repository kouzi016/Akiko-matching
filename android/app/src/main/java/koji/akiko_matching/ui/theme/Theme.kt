package koji.akiko_matching.ui.theme

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// MARK: - カラーパレット（NeumorphicTheme.swift と同じ値）

data class NeuPalette(
    val isDark: Boolean,
    val base: Color,
    val baseDark: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val highlight: Color,
    val shadow: Color,
    /** iOS の AccentColor アセット（ライト=accent / ダーク=accentSoft） */
    val tint: Color,
    // iOS システムカラー
    val systemRed: Color,
    val systemOrange: Color,
    val systemBlue: Color,
    val systemGreen: Color,
    val systemMint: Color,
    val systemPurple: Color,
    val systemPink: Color,
    val systemIndigo: Color,
    val systemGray: Color,
    val secondaryLabel: Color,
    val placeholder: Color,
    val separator: Color,
    /** .thickMaterial の近似 */
    val material: Color,
    val alertBackground: Color,
    val menuBackground: Color,
    val fill: Color
)

private fun rgb(r: Double, g: Double, b: Double, a: Double = 1.0) =
    Color(r.toFloat(), g.toFloat(), b.toFloat(), a.toFloat())

val LightPalette = NeuPalette(
    isDark = false,
    base = rgb(0.98, 0.97, 0.95),
    baseDark = rgb(0.91, 0.90, 0.88),
    surface = Color.White,
    textPrimary = rgb(0.08, 0.14, 0.24),
    textSecondary = rgb(0.42, 0.46, 0.52),
    highlight = Color.White,
    shadow = Color.Black.copy(alpha = 0.08f),
    tint = rgb(0.91, 0.22, 0.20),
    systemRed = Color(0xFFFF3B30),
    systemOrange = Color(0xFFFF9500),
    systemBlue = Color(0xFF007AFF),
    systemGreen = Color(0xFF34C759),
    systemMint = Color(0xFF00C7BE),
    systemPurple = Color(0xFFAF52DE),
    systemPink = Color(0xFFFF2D55),
    systemIndigo = Color(0xFF5856D6),
    systemGray = Color(0xFF8E8E93),
    secondaryLabel = Color(0x993C3C43),
    placeholder = Color(0x4D3C3C43),
    separator = Color(0x4A3C3C43),
    material = Color(0xEBF5F5F5),
    alertBackground = Color(0xF2F2F2F2),
    menuBackground = Color(0xF5F5F5F5),
    fill = Color(0x1F767680)
)

val DarkPalette = NeuPalette(
    isDark = true,
    base = rgb(0.08, 0.09, 0.11),
    baseDark = rgb(0.18, 0.20, 0.24),
    surface = rgb(0.13, 0.14, 0.17),
    textPrimary = rgb(0.92, 0.93, 0.95),
    textSecondary = rgb(0.66, 0.70, 0.76),
    highlight = rgb(0.22, 0.24, 0.28),
    shadow = Color.Black.copy(alpha = 0.34f),
    tint = rgb(1.00, 0.42, 0.34),
    systemRed = Color(0xFFFF453A),
    systemOrange = Color(0xFFFF9F0A),
    systemBlue = Color(0xFF0A84FF),
    systemGreen = Color(0xFF30D158),
    systemMint = Color(0xFF63E6E2),
    systemPurple = Color(0xFFBF5AF2),
    systemPink = Color(0xFFFF375F),
    systemIndigo = Color(0xFF5E5CE6),
    systemGray = Color(0xFF8E8E93),
    secondaryLabel = Color(0x99EBEBF5),
    placeholder = Color(0x4DEBEBF5),
    separator = Color(0x99545458),
    material = Color(0xEB2C2C2E),
    alertBackground = Color(0xF22C2C2E),
    menuBackground = Color(0xF52C2C2E),
    fill = Color(0x3D767680)
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

/** 現在のテーマ色へのアクセス（NeumorphicTheme.xxx と同じ感覚で使う） */
object Neu {
    val accent = rgb(0.91, 0.22, 0.20)
    val accentSoft = rgb(1.00, 0.42, 0.34)
    val freeSlot = rgb(0.00, 0.63, 0.58)
    val chat = rgb(0.07, 0.18, 0.34)
    val map = rgb(0.00, 0.54, 0.62)
    val warning = rgb(0.95, 0.54, 0.14)

    val p: NeuPalette
        @Composable @ReadOnlyComposable get() = LocalPalette.current

    val base: Color @Composable @ReadOnlyComposable get() = p.base
    val baseDark: Color @Composable @ReadOnlyComposable get() = p.baseDark
    val surface: Color @Composable @ReadOnlyComposable get() = p.surface
    val textPrimary: Color @Composable @ReadOnlyComposable get() = p.textPrimary
    val textSecondary: Color @Composable @ReadOnlyComposable get() = p.textSecondary
    val highlight: Color @Composable @ReadOnlyComposable get() = p.highlight
    val shadow: Color @Composable @ReadOnlyComposable get() = p.shadow
}

@Composable
fun NeuTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides if (dark) DarkPalette else LightPalette, content = content)
}

// MARK: - iOS の Dynamic Type（Large）相当のフォント

enum class IOSFont(val size: Float, val lineHeight: Float, val weight: FontWeight) {
    LARGE_TITLE(34f, 41f, FontWeight.Normal),
    TITLE(28f, 34f, FontWeight.Normal),
    TITLE2(22f, 28f, FontWeight.Normal),
    TITLE3(20f, 25f, FontWeight.Normal),
    HEADLINE(17f, 22f, FontWeight.SemiBold),
    BODY(17f, 22f, FontWeight.Normal),
    CALLOUT(16f, 21f, FontWeight.Normal),
    SUBHEADLINE(15f, 20f, FontWeight.Normal),
    FOOTNOTE(13f, 18f, FontWeight.Normal),
    CAPTION(12f, 16f, FontWeight.Normal),
    CAPTION2(11f, 13f, FontWeight.Normal);

    fun style(weight: FontWeight? = null) = TextStyle(
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = weight ?: this.weight,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
    )
}

// MARK: - 影（SwiftUI の .shadow(color:radius:x:y:) 相当）

fun Modifier.iosShadow(
    color: Color,
    radius: Dp,
    x: Dp = 0.dp,
    y: Dp = 0.dp,
    shape: Shape = RoundedCornerShape(0.dp)
): Modifier = drawBehind {
    if (color.alpha == 0f) return@drawBehind
    val outline: Outline = shape.createOutline(size, layoutDirection, this)
    drawIntoCanvas { canvas ->
        val paint = Paint()
        val fp = paint.asFrameworkPaint()
        fp.color = color.toArgb()
        val r = radius.toPx()
        if (r > 0f) fp.maskFilter = BlurMaskFilter(r, BlurMaskFilter.Blur.NORMAL)
        translate(x.toPx(), y.toPx()) {
            canvas.drawOutline(outline, paint)
        }
    }
}

// MARK: - 浮遊ガラス（カード・ボタン）

fun Modifier.neumorphicConvex(cornerRadius: Dp = 16.dp, padding: Dp = 16.dp): Modifier = composed {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    this
        .iosShadow(p.shadow, 10.dp, 0.dp, 4.dp, shape)
        .background(p.surface, shape)
        .border(1.dp, p.baseDark.copy(alpha = p.baseDark.alpha * 0.8f), shape)
        .padding(padding)
}

// MARK: - インセットガラス（選択中・入力欄）

fun Modifier.neumorphicConcave(cornerRadius: Dp = 12.dp, isActive: Boolean = true): Modifier = composed {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    this
        .background(if (isActive) Neu.accent.copy(alpha = 0.08f) else p.surface, shape)
        .border(
            if (isActive) 1.5.dp else 1.dp,
            if (isActive) Neu.accent.copy(alpha = 0.45f) else p.baseDark,
            shape
        )
}

fun Modifier.neumorphicScreen(): Modifier = composed {
    background(LocalPalette.current.base)
}

/** iOS の Color.opacity と同じ */
fun Color.opacity(value: Double): Color = copy(alpha = alpha * value.toFloat())

/** オフセット付き Offset のヘルパー */
fun offsetOf(x: Float, y: Float) = Offset(x, y)
