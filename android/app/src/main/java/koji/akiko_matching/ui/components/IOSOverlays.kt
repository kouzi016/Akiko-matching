package koji.akiko_matching.ui.components

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import koji.akiko_matching.model.DateUtil
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

// MARK: - Alert

enum class AlertRole { DEFAULT, CANCEL, DESTRUCTIVE }

data class AlertButton(val title: String, val role: AlertRole = AlertRole.DEFAULT, val action: () -> Unit = {})

@Composable
private fun DialogDim(amount: Float) {
    val view = LocalView.current
    LaunchedEffect(Unit) {
        (view.parent as? DialogWindowProvider)?.window?.apply {
            setDimAmount(amount)
            setWindowAnimations(0)
        }
    }
}

/** iOS の .alert(title, isPresented:) { buttons } message: { } */
@Composable
fun IOSAlert(
    visible: Boolean,
    title: String,
    message: String? = null,
    buttons: List<AlertButton> = listOf(AlertButton("OK", AlertRole.CANCEL)),
    onDismiss: () -> Unit
) {
    if (!visible) return
    val p = LocalPalette.current
    Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        DialogDim(0.2f)
        val scale = remember { Animatable(1.15f) }
        LaunchedEffect(Unit) { scale.animateTo(1f, tween(200)) }
        Column(
            Modifier
                .width(270.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .clip(RoundedCornerShape(14.dp))
                .background(p.alertBackground)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 19.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                T(title, IOSFont.HEADLINE, p.textPrimary, align = TextAlign.Center)
                if (message != null) T(message, IOSFont.FOOTNOTE, p.textPrimary, align = TextAlign.Center)
            }
            // iOS ではキャンセルが左（2つの場合）
            val ordered = if (buttons.size == 2) buttons.sortedBy { if (it.role == AlertRole.CANCEL) 0 else 1 } else buttons
            HDivider()
            if (ordered.size == 2) {
                Row(Modifier.fillMaxWidth().height(44.dp)) {
                    ordered.forEachIndexed { index, button ->
                        if (index == 1) VDivider(44.dp)
                        AlertButtonView(button, Modifier.weight(1f)) { button.action(); onDismiss() }
                    }
                }
            } else {
                // 3つ以上は縦並び、キャンセルは最後
                val vertical = ordered.sortedBy { if (it.role == AlertRole.CANCEL) 1 else 0 }
                vertical.forEachIndexed { index, button ->
                    if (index > 0) HDivider()
                    AlertButtonView(button, Modifier.fillMaxWidth()) { button.action(); onDismiss() }
                }
            }
        }
    }
}

@Composable
private fun AlertButtonView(button: AlertButton, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier.height(44.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        T(
            button.title,
            IOSFont.BODY,
            if (button.role == AlertRole.DESTRUCTIVE) p.systemRed else p.systemBlue,
            weight = if (button.role == AlertRole.CANCEL) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

// MARK: - Menu（プルダウン / コンテキストメニュー）

data class MenuItem(
    val title: String,
    val icon: String? = null,
    val destructive: Boolean = false,
    val action: () -> Unit
)

private class MenuPositionProvider(private val gapPx: Int, private val marginPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        // 右端を揃え、画面外に出ないようにする
        var x = anchorBounds.right - popupContentSize.width
        if (anchorBounds.center.x < windowSize.width / 2) x = anchorBounds.left
        x = x.coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
        var y = anchorBounds.bottom + gapPx
        if (y + popupContentSize.height > windowSize.height - marginPx) {
            y = anchorBounds.top - gapPx - popupContentSize.height
        }
        y = y.coerceAtLeast(marginPx)
        return IntOffset(x, y)
    }
}

@Composable
fun IOSMenuPopup(expanded: Boolean, onDismiss: () -> Unit, items: List<MenuItem>) {
    if (!expanded) return
    val p = LocalPalette.current
    val density = LocalDensity.current
    val provider = remember { MenuPositionProvider(with(density) { 6.dp.roundToPx() }, with(density) { 8.dp.roundToPx() }) }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        val scale = remember { Animatable(0.85f) }
        LaunchedEffect(Unit) { scale.animateTo(1f, tween(160)) }
        Column(
            Modifier
                .padding(12.dp)
                .width(250.dp)
                .graphicsLayer { scaleX = scale.value; scaleY = scale.value; alpha = ((scale.value - 0.85f) / 0.15f).coerceIn(0f, 1f) }
                .iosShadow(Color.Black.copy(alpha = 0.18f), 24.dp, 0.dp, 8.dp, RoundedCornerShape(13.dp))
                .clip(RoundedCornerShape(13.dp))
                .background(p.menuBackground)
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
        ) {
            items.forEachIndexed { index, item ->
                if (index > 0) HDivider()
                val color = if (item.destructive) p.systemRed else p.textPrimary
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clickable { onDismiss(); item.action() }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    T(item.title, IOSFont.BODY, color, modifier = Modifier.weight(1f))
                    if (item.icon != null) SFIcon(item.icon, 17f, color)
                }
            }
        }
    }
}

/** SwiftUI の Menu { items } label: { } */
@Composable
fun IOSMenu(items: List<MenuItem>, modifier: Modifier = Modifier, label: @Composable () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(Modifier.iosClickable { expanded = true }) { label() }
        IOSMenuPopup(expanded, { expanded = false }, items)
    }
}

/** SwiftUI の .contextMenu（長押しでメニュー） */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContextMenuBox(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Box(modifier) {
        Box(
            Modifier.combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onClick?.invoke() },
                onLongClick = if (enabled && items.isNotEmpty()) {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        expanded = true
                    }
                } else null
            )
        ) { content() }
        IOSMenuPopup(expanded, { expanded = false }, items)
    }
}

// MARK: - DatePicker(.compact)

@Composable
fun IOSCompactDatePicker(label: String, date: Date, minDate: Date?, onChange: (Date) -> Unit) {
    val p = LocalPalette.current
    var showing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        T(label, IOSFont.BODY, p.textPrimary, modifier = Modifier.weight(1f))
        Box(
            Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(p.fill)
                .iosClickable { showing = true }
                .padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            T(DateUtil.format(date, "yyyy/MM/dd"), IOSFont.BODY, if (showing) Neu.accent else p.textPrimary)
        }
    }
    if (showing) {
        Dialog(onDismissRequest = { showing = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            DialogDim(0.15f)
            CalendarGrid(date, minDate) {
                onChange(it)
                showing = false
            }
        }
    }
}

@Composable
private fun CalendarGrid(selected: Date, minDate: Date?, onSelect: (Date) -> Unit) {
    val p = LocalPalette.current
    var month by remember {
        mutableStateOf(Calendar.getInstance().apply { time = selected; set(Calendar.DAY_OF_MONTH, 1) })
    }
    val minStart = minDate?.let { DateUtil.startOfDay(it) }
    Column(
        Modifier
            .width(340.dp)
            .iosShadow(Color.Black.copy(alpha = 0.15f), 20.dp, 0.dp, 6.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(p.surface)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T(
                "${month.get(Calendar.YEAR)}年${month.get(Calendar.MONTH) + 1}月",
                IOSFont.HEADLINE, p.textPrimary, modifier = Modifier.weight(1f)
            )
            T("‹", IOSFont.TITLE, Neu.accent, modifier = Modifier.iosClickable {
                month = (month.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            }.padding(horizontal = 14.dp))
            T("›", IOSFont.TITLE, Neu.accent, modifier = Modifier.iosClickable {
                month = (month.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            }.padding(horizontal = 14.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row {
            listOf("日", "月", "火", "水", "木", "金", "土").forEach {
                T(it, IOSFont.CAPTION, p.secondaryLabel, weight = FontWeight.SemiBold, align = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        val firstWeekday = month.get(Calendar.DAY_OF_WEEK) - 1
        val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = firstWeekday + daysInMonth
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row {
                for (c in 0 until 7) {
                    val day = r * 7 + c - firstWeekday + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (day in 1..daysInMonth) {
                            val d = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day) }.time
                            val enabled = minStart == null || DateUtil.startOfDay(d) >= minStart
                            val isSel = DateUtil.isSameDay(d, selected)
                            val isToday = DateUtil.isToday(d)
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) Neu.accent.copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable(enabled = enabled) { onSelect(d) },
                                contentAlignment = Alignment.Center
                            ) {
                                T(
                                    "$day", IOSFont.TITLE3,
                                    when {
                                        !enabled -> p.placeholder
                                        isSel || isToday -> Neu.accent
                                        else -> p.textPrimary
                                    },
                                    weight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Gap(size: Dp) = Spacer(Modifier.size(size))
