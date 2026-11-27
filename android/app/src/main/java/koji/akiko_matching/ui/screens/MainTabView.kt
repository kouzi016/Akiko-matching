package koji.akiko_matching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.model.newUUID
import koji.akiko_matching.ui.components.CountBadge
import koji.akiko_matching.ui.components.HDivider
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.blockTouchesIf
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow

private data class TabItem(val title: String, val icon: String)

private val tabs = listOf(
    TabItem("ホーム", "house.fill"),
    TabItem("探す", "magnifyingglass"),
    TabItem("マップ", "map.fill"),
    TabItem("チャット", "bubble.left.and.bubble.right.fill"),
    TabItem("マイページ", "person.crop.circle")
)

private val TAB_BAR_HEIGHT = 49.dp

@Composable
fun MainTabView() {
    var isShowingCreate by remember { mutableStateOf(false) }
    // 一度表示したタブは合成したまま保持する（iOS の TabView と同様に状態が残る）
    val visited = remember { mutableStateListOf(AppStore.selectedTab) }
    if (!visited.contains(AppStore.selectedTab)) visited.add(AppStore.selectedTab)
    val tabBarVisible = !AppStore.isTabBarHidden

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                tabs.indices.forEach { index ->
                    if (visited.contains(index)) {
                        val selected = AppStore.selectedTab == index
                        Box(
                            Modifier
                                .fillMaxSize()
                                .zIndex(if (selected) 1f else 0f)
                                .then(if (selected) Modifier else Modifier.offset(x = 10000.dp))
                                .blockTouchesIf(!selected)
                        ) {
                            androidx.compose.runtime.CompositionLocalProvider(koji.akiko_matching.ui.components.LocalTabActive provides selected) {
                                when (index) {
                                    0 -> HomeView()
                                    1 -> RecruitingView()
                                    2 -> MapTabView()
                                    3 -> ChatListView()
                                    4 -> MyPageView()
                                }
                            }
                        }
                    }
                }
            }
            if (tabBarVisible) TabBar()
        }

        if (tabBarVisible && (AppStore.selectedTab == 0 || AppStore.selectedTab == 1)) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = TAB_BAR_HEIGHT + 21.dp)
                    .zIndex(2f)
                    .size(64.dp)
                    .iosShadow(Neu.accent.copy(alpha = 0.28f), 10.dp, 0.dp, 5.dp, CircleShape)
                    .background(Neu.accent, CircleShape)
                    .clip(CircleShape)
                    .iosClickable { isShowingCreate = true },
                contentAlignment = Alignment.Center
            ) {
                SFIcon("plus", 24f, Color.White)
            }
        }
    }

    IOSSheet(isShowingCreate, { isShowingCreate = false }) {
        CreateEventView()
    }
}

@Composable
private fun TabBar() {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.surface)) {
        HDivider()
        Row(Modifier.fillMaxWidth().height(TAB_BAR_HEIGHT).navigationBarsPaddingNone()) {
            tabs.forEachIndexed { index, tab ->
                val selected = AppStore.selectedTab == index
                val color = if (selected) Neu.accent else p.textSecondary
                Box(
                    Modifier
                        .weight(1f)
                        .height(TAB_BAR_HEIGHT)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (AppStore.selectedTab == index) {
                                // タブ再タップで一覧トップへスクロール
                                when (index) {
                                    0 -> AppStore.homeScrollToTopTrigger = newUUID()
                                    1 -> AppStore.recruitingScrollToTopTrigger = newUUID()
                                }
                            }
                            AppStore.selectedTab = index
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Box {
                            SFIcon(tab.icon, 21f, color)
                            if (index == 3) {
                                val unread = AppStore.totalUnreadCount
                                if (unread > 0) {
                                    CountBadge(unread, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-4).dp))
                                }
                            }
                        }
                        T(tab.title, IOSFont.CAPTION2, color, weight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding())
    }
}

private fun Modifier.navigationBarsPaddingNone(): Modifier = this
