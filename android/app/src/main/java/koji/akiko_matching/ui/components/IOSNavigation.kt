package koji.akiko_matching.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import koji.akiko_matching.model.newUUID
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import kotlinx.coroutines.launch

private val IOSEasing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)

@Stable
class NavEntry(
    val id: String,
    val tag: String?,
    val onPopped: (() -> Unit)?,
    val content: @Composable () -> Unit
) {
    var title by mutableStateOf<String?>(null)
    val offset = Animatable(0f)
}

@Stable
class Navigator {
    val entries = mutableStateListOf<NavEntry>()
    var widthPx = 1080f
    internal var animate: (suspend (NavEntry, Boolean) -> Unit)? = null
    internal var launcher: ((suspend () -> Unit) -> Unit)? = null

    val depth: Int get() = entries.size

    /** NavigationLink / navigationDestination による push */
    fun push(tag: String? = null, onPopped: (() -> Unit)? = null, content: @Composable () -> Unit) {
        val entry = NavEntry(newUUID(), tag, onPopped, content)
        entries.add(entry)
        launcher?.invoke {
            entry.offset.snapTo(widthPx)
            entry.offset.animateTo(0f, tween(350, easing = IOSEasing))
        }
    }

    fun pop() {
        val entry = entries.lastOrNull() ?: return
        launcher?.invoke {
            entry.offset.animateTo(widthPx, tween(300, easing = IOSEasing))
            entries.remove(entry)
            entry.onPopped?.invoke()
        }
    }

    fun popTo(tag: String) {
        val index = entries.indexOfFirst { it.tag == tag }
        if (index < 0) return
        while (entries.size > index) {
            val e = entries.removeAt(entries.size - 1)
            e.onPopped?.invoke()
        }
    }

    fun popToRoot() {
        while (entries.isNotEmpty()) {
            val e = entries.removeAt(entries.size - 1)
            e.onPopped?.invoke()
        }
    }

    fun contains(tag: String) = entries.any { it.tag == tag }
}

val LocalNavigator = staticCompositionLocalOf<Navigator?> { null }

/** MainTabView で表示中のタブかどうか（非表示タブのスタックは戻る操作を受け取らない） */
val LocalTabActive = androidx.compose.runtime.compositionLocalOf { true }
private val LocalNavEntry = staticCompositionLocalOf<NavEntry?> { null }
private val LocalRootTitle = staticCompositionLocalOf<(String) -> Unit> { {} }

/** SwiftUI の NavigationStack。全画面を合成したまま保持するので戻っても状態が残る */
@Composable
fun NavStack(modifier: Modifier = Modifier, root: @Composable () -> Unit) {
    val navigator = remember { Navigator() }
    val scope = rememberCoroutineScope()
    var rootTitle by remember { mutableStateOf<String?>(null) }
    SideEffect { navigator.launcher = { block -> scope.launch { block() } } }

    // 表示中のタブのスタックだけが戻る操作を受け取る
    BackHandler(enabled = navigator.entries.isNotEmpty() && LocalTabActive.current) { navigator.pop() }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = with(LocalDensity.current) { maxWidth.toPx() }
        navigator.widthPx = w
        CompositionLocalProvider(LocalNavigator provides navigator) {
            val top = navigator.entries.lastOrNull()
            // ルート画面
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = if (top != null && navigator.entries.size == 1) -(w - top.offset.value) * 0.3f else if (top != null) -w * 0.3f else 0f
                    }
                    .blockTouchesIf(navigator.entries.isNotEmpty())
            ) {
                CompositionLocalProvider(LocalNavEntry provides null, LocalRootTitle provides { rootTitle = it }) {
                    root()
                }
            }
            navigator.entries.forEachIndexed { index, entry ->
                key(entry.id) {
                    val isTop = index == navigator.entries.lastIndex
                    val above = navigator.entries.getOrNull(index + 1)
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = entry.offset.value + if (above != null) -(w - above.offset.value) * 0.3f else 0f
                                shadowElevation = if (isTop && entry.offset.value > 0f) 12f else 0f
                            }
                            .blockTouchesIf(!isTop)
                    ) {
                        CompositionLocalProvider(LocalNavEntry provides entry) {
                            entry.content()
                        }
                    }
                }
            }
        }
        // 戻るボタンのラベル用にルートタイトルを保持
        navigatorRootTitles[navigator] = rootTitle
    }
}

private val navigatorRootTitles = java.util.WeakHashMap<Navigator, String?>()

/** 非表示の画面へのタッチを無効化する */
fun Modifier.blockTouchesIf(block: Boolean): Modifier =
    if (!block) this else this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            }
        }
    }

/**
 * SwiftUI の .navigationDestination(item:)。item が非 null になると push、戻ると onClear が呼ばれる
 */
@Composable
fun <T : Any> NavigationDestination(item: T?, onClear: () -> Unit, tag: String = "dest", content: @Composable (T) -> Unit) {
    val navigator = LocalNavigator.current ?: return
    var pushedFor by remember { mutableStateOf<T?>(null) }
    val entryTag = remember { "$tag-${newUUID()}" }
    LaunchedEffect(item) {
        if (item != null && pushedFor == null) {
            pushedFor = item
            val captured = item
            navigator.push(entryTag, onPopped = {
                pushedFor = null
                onClear()
            }) { content(captured) }
        } else if (item == null && pushedFor != null) {
            if (navigator.entries.lastOrNull()?.tag == entryTag) navigator.pop() else navigator.popTo(entryTag)
        }
    }
}

// MARK: - 画面（ナビゲーションバー付き）

/**
 * .navigationTitle + .navigationBarTitleDisplayMode(.inline) + .toolbar の組み合わせ
 */
@Composable
fun IOSScreen(
    title: String,
    modifier: Modifier = Modifier,
    showsNavBar: Boolean = true,
    backgroundColor: Color = LocalPalette.current.base,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    principal: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val entry = LocalNavEntry.current
    val setRootTitle = LocalRootTitle.current
    SideEffect {
        if (entry != null) entry.title = title else setRootTitle(title)
    }
    val inSheet = LocalInSheet.current
    Column(modifier.fillMaxSize().background(backgroundColor)) {
        if (showsNavBar) {
            IOSNavBar(title, inSheet, leading, trailing, principal)
        } else if (!inSheet) {
            Box(Modifier.windowInsetsPadding(WindowInsets.statusBars))
        }
        Box(Modifier.fillMaxWidth().weight(1f)) { content() }
    }
}

@Composable
private fun IOSNavBar(
    title: String,
    inSheet: Boolean,
    leading: (@Composable RowScope.() -> Unit)?,
    trailing: (@Composable RowScope.() -> Unit)?,
    principal: (@Composable () -> Unit)?
) {
    val p = LocalPalette.current
    val navigator = LocalNavigator.current
    val entry = LocalNavEntry.current
    val canGoBack = entry != null && navigator != null
    val backTitle: String? = if (canGoBack && navigator != null) {
        val idx = navigator.entries.indexOf(entry)
        val prev = if (idx > 0) navigator.entries[idx - 1].title else navigatorRootTitles[navigator]
        prev?.takeIf { it.length <= 8 } ?: "戻る"
    } else null

    Column(
        Modifier
            .fillMaxWidth()
            .background(p.base)
            .then(if (inSheet) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars))
    ) {
        // 中央のタイトルは左右のボタンと重ならない幅に収める（UINavigationBar と同じ）
        androidx.compose.ui.layout.Layout(
            content = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canGoBack && leading == null) {
                        Row(
                            Modifier.iosClickable { navigator?.pop() }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBackIos, null, tint = Neu.accent, modifier = Modifier.height(20.dp))
                            if (backTitle != null) T(backTitle, IOSFont.BODY, Neu.accent, maxLines = 1)
                        }
                    }
                    leading?.invoke(this)
                }
                Row(verticalAlignment = Alignment.CenterVertically) { trailing?.invoke(this) }
                Box(contentAlignment = Alignment.Center) {
                    if (principal != null) principal() else T(title, IOSFont.HEADLINE, p.textPrimary, maxLines = 1)
                }
            },
            modifier = Modifier.fillMaxWidth().height(if (inSheet) 56.dp else 44.dp).padding(horizontal = 16.dp)
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val lead = measurables[0].measure(loose)
            val trail = measurables[1].measure(loose)
            val side = maxOf(lead.width, trail.width)
            val gap = 8.dp.roundToPx()
            val titleMax = (constraints.maxWidth - 2 * (side + if (side > 0) gap else 0)).coerceAtLeast(0)
            val center = measurables[2].measure(loose.copy(maxWidth = titleMax))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val h = constraints.maxHeight
                lead.placeRelative(0, (h - lead.height) / 2)
                trail.placeRelative(constraints.maxWidth - trail.width, (h - trail.height) / 2)
                center.placeRelative((constraints.maxWidth - center.width) / 2, (h - center.height) / 2)
            }
        }
        if (!inSheet) HDivider()
    }
}

/** NavigationLink { destination } label: { } */
@Composable
fun NavigationLink(modifier: Modifier = Modifier, destination: @Composable () -> Unit, label: @Composable () -> Unit) {
    val navigator = LocalNavigator.current
    Box(modifier.iosClickable { navigator?.push(content = destination) }) { label() }
}

/** 画面表示・非表示のコールバック（onAppear / onDisappear） */
@Composable
fun OnAppear(onDisappear: () -> Unit = {}, onAppear: () -> Unit) {
    DisposableEffect(Unit) {
        onAppear()
        onDispose { onDisappear() }
    }
}

@Composable
fun BoldBarButton(title: String, onClick: () -> Unit) = BarButton(title, Neu.accent, bold = true, onClick = onClick)

@Suppress("unused")
private val unusedWeight = FontWeight.Normal
