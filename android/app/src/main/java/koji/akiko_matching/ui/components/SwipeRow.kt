package koji.akiko_matching.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import koji.akiko_matching.ui.theme.IOSFont
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class SwipeAction(val title: String, val icon: String, val color: Color, val action: () -> Unit)

/** SwiftUI の .swipeActions(edge:) 相当（フルスワイプなし） */
@Composable
fun SwipeRow(
    leading: List<SwipeAction> = emptyList(),
    trailing: List<SwipeAction> = emptyList(),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val buttonWidthPx = with(density) { 74.dp.toPx() }
    val leadingWidth = buttonWidthPx * leading.size
    val trailingWidth = buttonWidthPx * trailing.size
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun close() = scope.launch { offset.animateTo(0f, tween(220)) }

    Box(modifier) {
        // 背景のアクションボタン
        Row(Modifier.matchParentSize().clip(RoundedCornerShape(16.dp))) {
            if (offset.value > 0f) {
                leading.forEach { action ->
                    SwipeButton(action, Modifier.width(with(density) { (offset.value / leading.size).toDp() })) {
                        close()
                        action.action()
                    }
                }
            }
            Box(Modifier.weight(1f))
            if (offset.value < 0f) {
                trailing.reversed().forEach { action ->
                    SwipeButton(action, Modifier.width(with(density) { (-offset.value / trailing.size).toDp() })) {
                        close()
                        action.action()
                    }
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val new = (offset.value + delta).coerceIn(-trailingWidth * 1.2f, leadingWidth * 1.2f)
                            offset.snapTo(new)
                        }
                    },
                    onDragStopped = { velocity ->
                        val v = offset.value
                        val target = when {
                            v > leadingWidth * 0.5f || (v > 0 && velocity > 800f) -> leadingWidth
                            v < -trailingWidth * 0.5f || (v < 0 && velocity < -800f) -> -trailingWidth
                            else -> 0f
                        }
                        offset.animateTo(target, tween(220))
                    }
                )
        ) {
            content()
            if (offset.value != 0f) {
                // 開いている時はタップで閉じる
                Box(Modifier.matchParentSize().iosClickable(pressedAlpha = 1f) { close() })
            }
        }
    }
}

@Composable
private fun SwipeButton(action: SwipeAction, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxHeight()
            .background(action.color)
            .iosClickable(pressedAlpha = 0.8f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SFIcon(action.icon, 17f, Color.White)
            T(action.title, IOSFont.CAPTION, Color.White, weight = FontWeight.Medium, maxLines = 1)
        }
    }
}
