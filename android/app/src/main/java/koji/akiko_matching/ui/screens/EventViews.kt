package koji.akiko_matching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.FirestoreManager
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.DateUtil
import koji.akiko_matching.model.EventGenre
import koji.akiko_matching.model.MBTI
import koji.akiko_matching.model.MatchEvent
import koji.akiko_matching.model.currentUserId
import koji.akiko_matching.ui.components.ActivityIndicator
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.AlertRole
import koji.akiko_matching.ui.components.EventHostAvatarView
import koji.akiko_matching.ui.components.GenreFilterBar
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSMenu
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.MenuItem
import koji.akiko_matching.ui.components.NavigationDestination
import koji.akiko_matching.ui.components.PachinkoFlashView
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.components.openInMaps
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConvex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date

// MARK: - 募集カード

@Composable
fun EventCardView(event: MatchEvent, modifier: Modifier = Modifier, onJoin: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    var isShowingEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showUserProfile by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val uid = currentUserId()
    val isMyEvent = event.hostId == uid
    val hasJoined = isMyEvent || event.participantIDs.contains(uid)
    val isJoinDisabled = !isMyEvent && event.isFull && !hasJoined
    val joinButtonTitle = when {
        isMyEvent || hasJoined -> "チャットへ"
        event.isFull -> "満員"
        else -> "参加"
    }
    val hasMapLocation = event.latitude != null && event.longitude != null
    val cardShape = RoundedCornerShape(14.dp)

    Column(
        modifier
            .fillMaxWidth()
            .neumorphicConvex(14.dp, 0.dp)
            .then(if (event.isGuerrilla) Modifier.border(1.5.dp, Neu.warning.copy(alpha = 0.55f), cardShape) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (event.isGuerrilla) {
                    IconLabel("今から1時間", "bolt.fill", IOSFont.CAPTION, Neu.warning, weight = FontWeight.Bold)
                }
                T(event.description, IOSFont.HEADLINE, p.textPrimary, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(8.dp))
            if (isMyEvent) {
                IOSMenu(
                    listOf(
                        MenuItem("編集", "pencil") { isShowingEdit = true },
                        MenuItem("削除", "trash", destructive = true) { showDeleteConfirm = true }
                    )
                ) {
                    Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        SFIcon("ellipsis", 20f, p.textSecondary)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!event.isGuerrilla) {
                InfoPill("clock.fill", event.scheduleLabel, Neu.accent, Modifier.weight(1f, fill = false))
            }
            event.locationName?.let {
                InfoPill("mappin.and.ellipse", it, Neu.map, Modifier.weight(1f, fill = false))
            }
            InfoPill(
                "person.2.fill", "${event.currentParticipants}/${event.maxParticipants}",
                if (event.isFull) p.systemRed else p.textSecondary
            )
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            event.genres.forEach { GenreChip(it) }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f, fill = false).iosClickable { showUserProfile = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EventHostAvatarView(event, 36.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    T(event.hostName, IOSFont.SUBHEADLINE, p.textPrimary, weight = FontWeight.SemiBold, maxLines = 1)
                    T(event.hostDepartment, IOSFont.CAPTION, p.textSecondary, maxLines = 1)
                }
            }
            Spacer(Modifier.weight(1f).width(8.dp))
            event.hostMBTI?.let { MbtiBadge(it) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val btnShape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .weight(1f)
                    .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.25f), 4.dp, 2.dp, 2.dp, btnShape)
                    .background(
                        if (isJoinDisabled) Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.5f), Color.Gray))
                        else Brush.linearGradient(listOf(Neu.accentSoft, Neu.accent)),
                        btnShape
                    )
                    .clip(btnShape)
                    .iosClickable(!isJoinDisabled, onClick = onJoin)
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SFIcon("bubble.left.and.bubble.right.fill", 15f, Color.White)
                Spacer(Modifier.width(8.dp))
                T(joinButtonTitle, IOSFont.SUBHEADLINE, Color.White, weight = FontWeight.SemiBold)
            }

            if (hasMapLocation) {
                Box(
                    Modifier
                        .size(48.dp, 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Neu.accent.copy(alpha = 0.12f))
                        .iosClickable {
                            openInMaps(context, event.latitude!!, event.longitude!!, event.locationName ?: event.description)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SFIcon("map.fill", 15f, Neu.accent)
                }
            }
        }
    }

    IOSSheet(isShowingEdit, { isShowingEdit = false }) {
        CreateEventView(editEvent = event)
    }
    IOSAlert(
        showDeleteConfirm, "投稿の削除", "この募集投稿を削除してもよろしいですか？",
        listOf(
            AlertButton("キャンセル", AlertRole.CANCEL),
            AlertButton("削除する", AlertRole.DESTRUCTIVE) {
                FirestoreManager.deleteEvent(event.id) { error ->
                    if (error != null) errorMessage = error.localizedMessage
                }
            }
        )
    ) { showDeleteConfirm = false }
    IOSAlert(errorMessage != null, "削除できませんでした", errorMessage ?: "時間をおいてもう一度お試しください。") { errorMessage = null }
    IOSSheet(showUserProfile, { showUserProfile = false }) {
        UserProfileSheet(uid = event.hostId)
    }
}

@Composable
private fun InfoPill(icon: String, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        SFIcon(icon, 12f, color)
        T(text, IOSFont.CAPTION, color, weight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun GenreChip(genre: EventGenre) {
    val p = LocalPalette.current
    Row(
        Modifier
            .background(p.base, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SFIcon(genre.icon, 11f, p.textSecondary)
        T(genre.rawValue, IOSFont.CAPTION2, p.textSecondary, weight = FontWeight.Medium)
    }
}

@Composable
private fun MbtiBadge(mbti: MBTI) {
    val p = LocalPalette.current
    val isMatch = mbti.isHighlyCompatible(AppStore.profile.mbti)
    Box(
        Modifier
            .background(if (isMatch) Neu.accent else p.base, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        T(mbti.rawValue, IOSFont.CAPTION2, if (isMatch) Color.White else p.textSecondary, weight = FontWeight.Bold)
    }
}

// MARK: - 募集フィード

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventFeedView(
    events: List<MatchEvent>,
    genreFilter: EventGenre?,
    onGenreFilterChange: (EventGenre?) -> Unit,
    banner: (@Composable () -> Unit)? = null,
    showOpenChatButton: Boolean = false,
    scrollToTopTrigger: String? = null
) {
    val p = LocalPalette.current
    var selectedGroupThread by remember { mutableStateOf<ChatThread?>(null) }
    var showOpenChatSheet by remember { mutableStateOf(false) }
    var showPachinkoEffect by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val guerrillaEvents = events.filter { it.isGuerrilla }
    val normalEvents = events.filter { !it.isGuerrilla }

    fun join(event: MatchEvent) {
        AppStore.joinEventChat(event) { thread -> if (thread != null) selectedGroupThread = thread }
    }

    // 先バレ・脳汁演出
    fun checkGuerrilla() {
        if (!AppStore.isGuerrillaEffectEnabled) return
        val today = DateUtil.format(Date(), "yyyy-MM-dd")
        if (AppStore.hideGuerrillaEffectDate == today) return
        val uid = currentUserId()
        val seen = AppStore.seenGuerrillaIDs.toMutableSet()
        var found = false
        for (event in guerrillaEvents) {
            if (event.hostId == uid) continue
            if (seen.add(event.id)) found = true
        }
        if (found) {
            AppStore.seenGuerrillaIDs = seen
            showPachinkoEffect = true
        }
    }

    LaunchedEffect(events) { checkGuerrilla() }
    LaunchedEffect(AppStore.isGuerrillaEffectEnabled) {
        if (!AppStore.isGuerrillaEffectEnabled) showPachinkoEffect = false
    }
    var firstTrigger by remember { mutableStateOf(true) }
    LaunchedEffect(scrollToTopTrigger) {
        if (firstTrigger) {
            firstTrigger = false
        } else if (events.isNotEmpty()) {
            scrollState.animateScrollTo(0)
        }
    }

    Box(Modifier.fillMaxSize().background(p.base)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.padding(vertical = 12.dp)) {
                GenreFilterBar(genreFilter, onGenreFilterChange)
            }
            if (showOpenChatButton) OpenChatProminentButton { showOpenChatSheet = true }
            banner?.invoke()

            if (events.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SFIcon("person.2.slash", 48f, p.textSecondary.copy(alpha = 0.6f))
                        T("募集がありません", IOSFont.HEADLINE, p.textPrimary)
                        T(
                            if (genreFilter != null) "ジャンルフィルターを変更するか、条件に合う募集を待ちましょう。" else "まだ募集が投稿されていません。",
                            IOSFont.SUBHEADLINE, p.textSecondary, align = TextAlign.Center
                        )
                    }
                }
            } else {
                val pullState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        isRefreshing = true
                        AppStore.setupFirestore()
                        scope.launch {
                            delay(700)
                            isRefreshing = false
                        }
                    },
                    state = pullState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    indicator = {
                        val fraction = pullState.distanceFraction
                        if (isRefreshing || fraction > 0f) {
                            Box(
                                Modifier.align(Alignment.TopCenter).padding(top = (8 + 24 * fraction.coerceAtMost(1f)).dp)
                            ) {
                                ActivityIndicator(size = 24.dp)
                            }
                        }
                    }
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        if (guerrillaEvents.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    Modifier.padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SFIcon("bolt.fill", 17f, Neu.warning)
                                    T("今すぐ参加できる募集", IOSFont.HEADLINE, p.textPrimary)
                                }
                                Row(
                                    Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 24.dp, vertical = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    guerrillaEvents.forEach { event ->
                                        androidx.compose.runtime.key(event.id) {
                                            EventCardView(event, Modifier.width(300.dp)) { join(event) }
                                        }
                                    }
                                }
                            }
                        }
                        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            normalEvents.forEach { event ->
                                androidx.compose.runtime.key(event.id) {
                                    EventCardView(event) { join(event) }
                                }
                            }
                        }
                    }
                }
            }
        }

        PachinkoFlashView(
            isShowing = showPachinkoEffect,
            onFinished = { showPachinkoEffect = false },
            hideForToday = { AppStore.hideGuerrillaEffectDate = DateUtil.format(Date(), "yyyy-MM-dd") }
        )
    }

    NavigationDestination(selectedGroupThread, { selectedGroupThread = null }, tag = "feed-chat") { thread ->
        ChatDetailView(threadID = thread.id)
    }
    IOSSheet(showOpenChatSheet, { showOpenChatSheet = false }) {
        OpenChatJoinSheet(onOpenGroupChat = { selectedGroupThread = it })
    }
}

@Composable
private fun OpenChatProminentButton(onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .neumorphicConvex(14.dp, 0.dp)
            .iosClickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SFIcon("person.3.fill", 20f, Neu.chat)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            T("オープンチャットに参加", IOSFont.HEADLINE, p.textPrimary)
            T("自分の空きコマのグループチャットを選んで参加", IOSFont.CAPTION, p.textSecondary)
        }
        SFIcon("chevron.right", 17f, p.textSecondary)
    }
}
