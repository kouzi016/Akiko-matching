package koji.akiko_matching.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import koji.akiko_matching.model.newUUID
import koji.akiko_matching.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SheetDetent { MEDIUM, LARGE }

/** シート内から「閉じる」を呼ぶための dismiss（SwiftUI の @Environment(\.dismiss) 相当） */
val LocalSheetDismiss = staticCompositionLocalOf<() -> Unit> { {} }
val LocalInSheet = staticCompositionLocalOf { false }

@Stable
class SheetEntry(val id: String) {
    var content by mutableStateOf<@Composable () -> Unit>({})
    var detents by mutableStateOf(listOf(SheetDetent.LARGE))
    var showDragIndicator by mutableStateOf(false)
    var fullScreen by mutableStateOf(false)
    var onDismiss by mutableStateOf({})
    /** 呼び出し側が visible=false にした（アニメーションして閉じる） */
    var requestClose by mutableStateOf(false)
}

/** アプリのルートに置いて、全シートを同じウィンドウ内に重ねて描画する */
object SheetHostState {
    val entries = mutableStateListOf<SheetEntry>()
}

/**
 * iOS の .sheet。下からスライドし、下方向のドラッグで閉じる。
 * detents に MEDIUM を含む場合は半分の高さで表示し、上へドラッグで全画面になる。
 * Dialog ウィンドウを使わずアプリのウィンドウ内に描画する（キーボードや切り欠きの扱いを安定させるため）。
 */
@Composable
fun IOSSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    detents: List<SheetDetent> = listOf(SheetDetent.LARGE),
    showDragIndicator: Boolean = false,
    fullScreen: Boolean = false,
    content: @Composable () -> Unit
) {
    val entry = remember { SheetEntry(newUUID()) }
    SideEffect {
        entry.content = content
        entry.detents = detents
        entry.showDragIndicator = showDragIndicator
        entry.fullScreen = fullScreen
        entry.onDismiss = onDismiss
    }
    LaunchedEffect(visible) {
        if (visible) {
            entry.requestClose = false
            if (SheetHostState.entries.none { it.id == entry.id }) SheetHostState.entries.add(entry)
        } else if (SheetHostState.entries.any { it.id == entry.id }) {
            entry.requestClose = true
        }
    }
    DisposableEffect(Unit) {
        onDispose { SheetHostState.entries.removeAll { it.id == entry.id } }
    }
}

/** iOS の .fullScreenCover */
@Composable
fun IOSFullScreenCover(visible: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    IOSSheet(visible = visible, onDismiss = onDismiss, fullScreen = true, content = content)
}

@Composable
fun SheetHost() {
    SheetHostState.entries.forEach { entry ->
        key(entry.id) { SheetFrame(entry) }
    }
}

@Composable
private fun SheetFrame(entry: SheetEntry) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val fullScreen = entry.fullScreen
    val detents = entry.detents
    val isTop = SheetHostState.entries.lastOrNull()?.id == entry.id

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val statusBar = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
        val topGap = if (fullScreen) 0.dp else statusBar + 10.dp
        val sheetHeight = maxHeight - topGap
        val sheetHeightPx = with(density) { sheetHeight.toPx() }
        val mediumOffsetPx = if (!fullScreen && detents.contains(SheetDetent.MEDIUM)) sheetHeightPx * 0.5f else 0f
        val restOffset = if (detents.firstOrNull() == SheetDetent.MEDIUM) mediumOffsetPx else 0f
        val canGoLarge = detents.contains(SheetDetent.LARGE)
        val minOffset = if (canGoLarge) 0f else mediumOffsetPx

        val offset = remember { Animatable(sheetHeightPx) }
        val scope = rememberCoroutineScope()
        val dim = ((1f - offset.value / sheetHeightPx).coerceIn(0f, 1f)) * if (fullScreen) 0f else 0.25f
        var closing by remember { mutableStateOf(false) }

        fun finishClose(userInitiated: Boolean) {
            SheetHostState.entries.removeAll { it.id == entry.id }
            if (userInitiated) entry.onDismiss()
        }

        fun animateClose(userInitiated: Boolean) {
            if (closing) return
            closing = true
            scope.launch {
                offset.animateTo(sheetHeightPx, tween(260))
                finishClose(userInitiated)
            }
        }

        LaunchedEffect(Unit) { offset.animateTo(restOffset, tween(320)) }
        LaunchedEffect(entry.requestClose) { if (entry.requestClose) animateClose(userInitiated = false) }

        fun settle(velocity: Float) {
            val current = offset.value
            scope.launch {
                val dismissThreshold = if (mediumOffsetPx > 0f && restOffset > 0f) mediumOffsetPx + sheetHeightPx * 0.15f else sheetHeightPx * 0.25f
                when {
                    !fullScreen && (current > dismissThreshold || velocity > 2200f) -> animateClose(userInitiated = true)
                    mediumOffsetPx > 0f && canGoLarge -> {
                        val target = if (velocity < -800f || current < mediumOffsetPx / 2) 0f else mediumOffsetPx
                        offset.animateTo(target, tween(250))
                    }
                    else -> offset.animateTo(minOffset, tween(250))
                }
            }
        }

        val connection = remember(sheetHeightPx, minOffset, fullScreen) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // 上スクロールでまずシートを上げる（ミディアム表示時）
                    if (available.y < 0 && offset.value > minOffset && source == NestedScrollSource.UserInput) {
                        val new = (offset.value + available.y).coerceAtLeast(minOffset)
                        val consumed = new - offset.value
                        scope.launch { offset.snapTo(new) }
                        return Offset(0f, consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    // 一番上までスクロールした状態で下に引くとシートが下がる
                    if (fullScreen) return Offset.Zero
                    if (available.y > 0 && source == NestedScrollSource.UserInput) {
                        scope.launch { offset.snapTo(offset.value + available.y) }
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (offset.value != restOffset && offset.value != 0f) {
                        settle(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        BackHandler(enabled = isTop && !closing) {
            if (fullScreen) finishClose(userInitiated = true) else animateClose(userInitiated = true)
        }

        // 背面の減光（タップは背面に通さない）
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dim))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(sheetHeight)
                .offset { IntOffset(0, offset.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = if (fullScreen) 0.dp else 10.dp, topEnd = if (fullScreen) 0.dp else 10.dp))
                .background(p.base)
                .nestedScroll(connection)
                .draggable(
                    orientation = Orientation.Vertical,
                    enabled = !fullScreen,
                    state = rememberDraggableState { delta ->
                        scope.launch { offset.snapTo((offset.value + delta).coerceAtLeast(minOffset)) }
                    },
                    onDragStopped = { velocity -> settle(velocity) }
                )
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars).only(WindowInsetsSides.Bottom))
            ) {
                CompositionLocalProvider(
                    LocalSheetDismiss provides {
                        if (fullScreen) finishClose(userInitiated = true) else animateClose(userInitiated = true)
                    },
                    LocalInSheet provides !fullScreen
                ) {
                    entry.content()
                }
                if (entry.showDragIndicator) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 5.dp)
                            .size(36.dp, 5.dp)
                            .background(p.systemGray.copy(alpha = 0.5f), RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
