package koji.akiko_matching.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.SFIcons
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConcave

// MARK: - テキスト・アイコン

@Composable
fun T(
    text: String,
    font: IOSFont = IOSFont.BODY,
    color: Color = Neu.textPrimary,
    modifier: Modifier = Modifier,
    weight: FontWeight? = null,
    italic: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    lineSpacing: Float = 0f
) {
    val base = font.style(weight)
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = if (lineSpacing > 0f) base.copy(lineHeight = (font.lineHeight + lineSpacing).let { androidx.compose.ui.unit.TextUnit(it, androidx.compose.ui.unit.TextUnitType.Sp) }) else base,
        fontStyle = if (italic) FontStyle.Italic else null,
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        textAlign = align
    )
}

/** SF Symbol 相当のアイコン。size はフォントサイズ（pt）基準 */
@Composable
fun SFIcon(name: String, size: Float = 17f, color: Color = Neu.textPrimary, modifier: Modifier = Modifier) {
    Icon(
        imageVector = SFIcons.of(name),
        contentDescription = null,
        tint = color,
        modifier = modifier.size((size * 1.15f).dp)
    )
}

/** SwiftUI の Label(title, systemImage:) */
@Composable
fun IconLabel(
    title: String,
    icon: String,
    font: IOSFont = IOSFont.BODY,
    color: Color = Neu.textPrimary,
    weight: FontWeight? = null,
    spacing: Dp = 6.dp,
    iconColor: Color = color,
    modifier: Modifier = Modifier
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing)) {
        SFIcon(icon, font.size, iconColor)
        T(title, font, color, weight = weight, maxLines = 1)
    }
}

// MARK: - ボタン（.buttonStyle(.plain) の押下時の半透明）

fun Modifier.iosClickable(enabled: Boolean = true, pressedAlpha: Float = 0.55f, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha by animateFloatAsState(if (pressed) pressedAlpha else 1f, tween(if (pressed) 0 else 180), label = "press")
    this
        .alpha(alpha)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
}

/** ナビゲーションバー等のテキストボタン */
@Composable
fun BarButton(title: String, color: Color = Neu.accent, bold: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    T(
        title,
        IOSFont.BODY,
        if (enabled) color else LocalPalette.current.systemGray.copy(alpha = 0.6f),
        weight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        modifier = Modifier.iosClickable(enabled, onClick = onClick).padding(vertical = 8.dp)
    )
}

@Composable
fun BarIconButton(icon: String, color: Color = Neu.textPrimary, size: Float = 19f, onClick: () -> Unit) {
    Box(Modifier.iosClickable(onClick = onClick).padding(6.dp), contentAlignment = Alignment.Center) {
        SFIcon(icon, size, color)
    }
}

// MARK: - NeumorphicButton

@Composable
fun NeumorphicButton(
    title: String,
    modifier: Modifier = Modifier,
    systemImage: String? = null,
    isProminent: Boolean = true,
    isDisabled: Boolean = false,
    action: () -> Unit
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    val bg = if (isProminent) {
        Modifier
            .iosShadow(Neu.accent.copy(alpha = 0.22f), 8.dp, 0.dp, 4.dp, shape)
            .background(Neu.accent, shape)
    } else {
        Modifier.background(p.surface, shape).border(1.dp, p.baseDark, shape)
    }
    val fg = if (isProminent) Color.White else p.textPrimary
    Row(
        modifier
            .fillMaxWidth()
            .alpha(if (isDisabled) 0.5f else 1f)
            .then(bg)
            .clip(shape)
            .iosClickable(!isDisabled, onClick = action)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (systemImage != null) {
            SFIcon(systemImage, 17f, fg)
            Spacer(Modifier.width(8.dp))
        }
        T(title, IOSFont.BODY, fg, weight = FontWeight.SemiBold, maxLines = 1)
    }
}

// MARK: - テキストフィールド

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    font: IOSFont = IOSFont.BODY,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = 1,
    secure: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    keyboardOptions: KeyboardOptions? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textColor: Color = Neu.textPrimary
) {
    val p = LocalPalette.current
    val style: TextStyle = font.style().copy(color = textColor)
    // キーボード表示時に入力欄をスクロールして見えるようにする
    val bringer = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, imeBottom) {
        if (focused && imeBottom > 0) {
            delay(30)
            bringer.bringIntoView()
        }
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .bringIntoViewRequester(bringer)
            .onFocusChanged { focused = it.isFocused }
            .then(modifier),
        textStyle = style,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        maxLines = if (singleLine) 1 else maxLines,
        cursorBrush = SolidColor(Neu.accent),
        visualTransformation = if (secure) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions ?: KeyboardOptions(
            keyboardType = if (secure) KeyboardType.Password else keyboardType,
            autoCorrectEnabled = !(secure || keyboardType == KeyboardType.Email)
        ),
        keyboardActions = keyboardActions,
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(placeholder, style = font.style(), color = p.placeholder, maxLines = 1)
                }
                inner()
            }
        }
    )
}

@Composable
fun NeumorphicTextField(
    placeholder: String,
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    vertical: Boolean = false,
    lineLimit: IntRange? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    PlainTextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = placeholder,
        singleLine = !vertical,
        minLines = lineLimit?.first ?: 1,
        maxLines = lineLimit?.last ?: if (vertical) Int.MAX_VALUE else 1,
        keyboardType = keyboardType,
        modifier = modifier
            .fillMaxWidth()
            .neumorphicConcave(12.dp)
            .padding(14.dp)
    )
}

@Composable
fun NeumorphicSecureField(placeholder: String, text: String, onTextChange: (String) -> Unit) {
    PlainTextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = placeholder,
        secure = true,
        modifier = Modifier
            .fillMaxWidth()
            .neumorphicConcave(12.dp)
            .padding(14.dp)
    )
}

// MARK: - セクション見出し

@Composable
fun NeumorphicSectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(title, IOSFont.HEADLINE, Neu.textPrimary)
        if (subtitle != null) T(subtitle, IOSFont.CAPTION, Neu.textSecondary)
    }
}

// MARK: - Toggle（UISwitch）

@Composable
fun IOSSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, tint: Color = Neu.accent) {
    val p = LocalPalette.current
    val track by animateColorAsState(if (checked) tint else p.fill.copy(alpha = if (p.isDark) 0.32f else 0.16f).compositeOver(p.baseDark), label = "track")
    val offset by animateFloatAsState(if (checked) 20f else 0f, spring(dampingRatio = 0.8f, stiffness = 600f), label = "thumb")
    Box(
        Modifier
            .size(51.dp, 31.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onCheckedChange(!checked) }
            .padding(2.dp)
    ) {
        Box(
            Modifier
                .offset(x = offset.dp)
                .size(27.dp)
                .iosShadow(Color.Black.copy(alpha = 0.18f), 4.dp, 0.dp, 2.dp, CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

private fun Color.compositeOver(background: Color): Color {
    val a = alpha + background.alpha * (1 - alpha)
    if (a == 0f) return Color.Transparent
    return Color(
        (red * alpha + background.red * background.alpha * (1 - alpha)) / a,
        (green * alpha + background.green * background.alpha * (1 - alpha)) / a,
        (blue * alpha + background.blue * background.alpha * (1 - alpha)) / a,
        a
    )
}

/** SwiftUI の Toggle(isOn:) { label } */
@Composable
fun IOSToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, label: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = label)
        Spacer(Modifier.width(8.dp))
        IOSSwitch(checked, onCheckedChange)
    }
}

@Composable
fun ToggleTitleSubtitle(title: String, subtitle: String, titleColor: Color = Neu.textPrimary) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(title, IOSFont.SUBHEADLINE, titleColor, weight = FontWeight.SemiBold)
        T(subtitle, IOSFont.CAPTION, LocalPalette.current.secondaryLabel)
    }
}

// MARK: - Picker(.segmented)

@Composable
fun <T> SegmentedPicker(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(p.fill)
            .padding(2.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(28.dp)
                    .then(
                        if (isSelected) Modifier
                            .iosShadow(Color.Black.copy(alpha = 0.12f), 4.dp, 0.dp, 2.dp, RoundedCornerShape(7.dp))
                            .background(if (p.isDark) Color(0xFF636366) else Color.White, RoundedCornerShape(7.dp))
                        else Modifier
                    )
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                T(label(option), IOSFont.FOOTNOTE, p.textPrimary, weight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

// MARK: - Stepper

@Composable
fun IOSStepper(value: Int, range: IntRange, onValueChange: (Int) -> Unit, label: @Composable () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { label() }
        Row(
            Modifier
                .size(94.dp, 32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(p.fill),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val canDec = value > range.first
            val canInc = value < range.last
            Box(
                Modifier.weight(1f).height(32.dp).iosClickable(canDec) { onValueChange(value - 1) },
                contentAlignment = Alignment.Center
            ) { T("−", IOSFont.TITLE3, if (canDec) p.textPrimary else p.placeholder) }
            Box(Modifier.width(1.dp).height(18.dp).background(p.separator))
            Box(
                Modifier.weight(1f).height(32.dp).iosClickable(canInc) { onValueChange(value + 1) },
                contentAlignment = Alignment.Center
            ) { T("+", IOSFont.TITLE3, if (canInc) p.textPrimary else p.placeholder) }
        }
    }
}

// MARK: - ProgressView（UIActivityIndicatorView）

@Composable
fun ActivityIndicator(modifier: Modifier = Modifier, size: Dp = 20.dp, color: Color = LocalPalette.current.systemGray) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val step by transition.animateFloat(
        0f, 8f,
        infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart),
        label = "step"
    )
    val px = with(LocalDensity.current) { size.toPx() }
    Canvas(modifier.size(size)) {
        val current = step.toInt()
        for (i in 0 until 8) {
            val alpha = 1f - (((current - i) + 8) % 8) / 8f * 0.85f
            rotate(i * 45f) {
                drawLine(
                    color.copy(alpha = alpha),
                    Offset(center.x, center.y - px * 0.22f),
                    Offset(center.x, center.y - px * 0.46f),
                    strokeWidth = px * 0.1f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

// MARK: - ContentUnavailableView

@Composable
fun ContentUnavailable(title: String, icon: String, description: String? = null, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(
        modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SFIcon(icon, 44f, p.systemGray)
        Spacer(Modifier.height(4.dp))
        T(title, IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold, align = TextAlign.Center)
        if (description != null) T(description, IOSFont.SUBHEADLINE, p.secondaryLabel, align = TextAlign.Center)
    }
}

// MARK: - Divider

@Composable
fun HDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(0.5.dp).background(LocalPalette.current.separator))
}

@Composable
fun VDivider(height: Dp) {
    Box(Modifier.width(0.5.dp).height(height).background(LocalPalette.current.separator))
}

/** 未読バッジ等に使う赤丸（iOS の .badge） */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val text = if (count > 99) "99+" else "$count"
    Box(
        modifier
            .height(18.dp)
            .background(LocalPalette.current.systemRed, RoundedCornerShape(50))
            .padding(horizontal = if (text.length > 1) 5.dp else 0.dp)
            .then(if (text.length == 1) Modifier.width(18.dp) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        T(text, IOSFont.CAPTION2, Color.White, weight = FontWeight.Medium, maxLines = 1)
    }
}
