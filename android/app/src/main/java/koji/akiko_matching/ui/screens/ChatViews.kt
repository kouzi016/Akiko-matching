package koji.akiko_matching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.model.ChatFilter
import koji.akiko_matching.model.ChatMessage
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.ChatThreadKind
import koji.akiko_matching.model.DateUtil
import koji.akiko_matching.model.OpenChatSlot
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.AlertRole
import koji.akiko_matching.ui.components.BarButton
import koji.akiko_matching.ui.components.BarIconButton
import koji.akiko_matching.ui.components.ChatFilterBar
import koji.akiko_matching.ui.components.ContentUnavailable
import koji.akiko_matching.ui.components.ContextMenuBox
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSMenu
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.LocalNavigator
import koji.akiko_matching.ui.components.LocalSheetDismiss
import koji.akiko_matching.ui.components.MenuItem
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NavigationDestination
import koji.akiko_matching.ui.components.PlainTextField
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.SheetDetent
import koji.akiko_matching.ui.components.SwipeAction
import koji.akiko_matching.ui.components.SwipeRow
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.UserAvatarView
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConcave
import koji.akiko_matching.ui.theme.neumorphicConvex

// MARK: - チャット一覧

@Composable
fun ChatListView() {
    NavStack {
        val p = LocalPalette.current
        var chatFilter by remember { mutableStateOf(ChatFilter.ALL) }
        var showOpenChatSheet by remember { mutableStateOf(false) }
        val threads = AppStore.visibleChatThreads(chatFilter)

        IOSScreen("チャット") {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.padding(vertical = 12.dp)) { ChatFilterBar(chatFilter) { chatFilter = it } }

                Box(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 8.dp)
                        .fillMaxWidth()
                        .neumorphicConcave(12.dp, isActive = false)
                        .iosClickable { showOpenChatSheet = true }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IconLabel("オープンチャットに参加", "person.3.fill", IOSFont.SUBHEADLINE, Neu.chat, weight = FontWeight.Medium)
                }

                if (threads.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SFIcon("bubble.left.and.bubble.right", 48f, p.textSecondary.copy(alpha = 0.6f))
                            T(
                                when (chatFilter) {
                                    ChatFilter.ALL -> "チャットはまだありません"
                                    ChatFilter.EVENT -> "募集チャットがありません"
                                    ChatFilter.OPEN_CHAT -> "空きコマチャットがありません"
                                },
                                IOSFont.HEADLINE, p.textPrimary
                            )
                            T(
                                when (chatFilter) {
                                    ChatFilter.ALL -> "募集の「参加」ボタンで募集チャット、オープンチャットで空きコマチャットが始まります。"
                                    ChatFilter.EVENT -> "募集中のイベントから「参加」をタップしてください。"
                                    ChatFilter.OPEN_CHAT -> "「オープンチャットに参加」から、自分の空きコマのグループに参加してください。"
                                },
                                IOSFont.SUBHEADLINE, p.textSecondary, align = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                        items(threads, key = { it.id }) { thread ->
                            val pinned = AppStore.isChatPinned(thread.id)
                            SwipeRow(
                                leading = listOf(
                                    SwipeAction(if (pinned) "ピン解除" else "ピン留め", if (pinned) "pin.slash.fill" else "pin.fill", Neu.warning) {
                                        AppStore.toggleChatPin(thread.id)
                                    }
                                ),
                                trailing = listOf(
                                    SwipeAction("削除", "trash.fill", p.systemRed) { AppStore.hideChatThread(thread.id) },
                                    SwipeAction("既読", "checkmark.circle.fill", Neu.chat) { AppStore.markThreadAsRead(thread.id) }
                                ),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            ) {
                                ContextMenuBox(
                                    items = listOf(
                                        MenuItem(if (pinned) "ピン留めを解除" else "ピン留め", if (pinned) "pin.slash.fill" else "pin.fill") {
                                            AppStore.toggleChatPin(thread.id)
                                        },
                                        MenuItem("既読にする", "checkmark.circle") { AppStore.markThreadAsRead(thread.id) },
                                        MenuItem("削除", "trash", destructive = true) { AppStore.hideChatThread(thread.id) }
                                    ),
                                    onClick = { AppStore.activeChatThread = thread }
                                ) {
                                    ChatRowView(thread)
                                }
                            }
                        }
                    }
                }
            }
        }

        NavigationDestination(AppStore.activeChatThread, { AppStore.activeChatThread = null }, tag = "active-chat") { thread ->
            ChatDetailView(threadID = thread.id)
        }
        IOSSheet(showOpenChatSheet, { showOpenChatSheet = false }) {
            OpenChatJoinSheet(onOpenGroupChat = { AppStore.activeChatThread = it })
        }
    }
}

private fun chatTitle(thread: ChatThread): String {
    if (thread.kind == ChatThreadKind.EVENT_GROUP && thread.eventId != null) {
        AppStore.allEvents.firstOrNull { it.id == thread.eventId }?.let { event ->
            return event.description.ifEmpty { thread.displayTitle }
        }
    }
    return thread.displayTitle
}

private fun chatSubtitle(thread: ChatThread): String {
    if (thread.kind == ChatThreadKind.EVENT_GROUP && thread.eventId != null) {
        AppStore.allEvents.firstOrNull { it.id == thread.eventId }?.let { event ->
            return "${event.scheduleLabel} · ${event.primaryGenre.rawValue}"
        }
    }
    return thread.subtitle
}

@Composable
private fun ChatRowView(thread: ChatThread) {
    val p = LocalPalette.current
    val unreadCount = AppStore.unreadCount(thread)
    val kindColor = if (thread.kind == ChatThreadKind.GROUP) Neu.freeSlot else Neu.chat

    Row(
        Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).background(kindColor.copy(alpha = 0.10f), CircleShape), contentAlignment = Alignment.Center) {
            SFIcon(thread.iconName, 17f, kindColor)
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                T(chatTitle(thread), IOSFont.HEADLINE, p.textPrimary, maxLines = 1)
                T(if (thread.kind == ChatThreadKind.GROUP) "空きコマ" else "募集", IOSFont.CAPTION2, kindColor, weight = FontWeight.SemiBold)
                T(chatSubtitle(thread), IOSFont.CAPTION, p.textSecondary, maxLines = 1)
                T(thread.lastMessagePreview, IOSFont.SUBHEADLINE, p.textSecondary, maxLines = 1)
            }
            Spacer(Modifier.size(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T(DateUtil.format(thread.lastMessageDate, "H:mm"), IOSFont.CAPTION2, p.textSecondary)
                Row(Modifier.height(12.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (AppStore.isChatPinned(thread.id)) SFIcon("pin.fill", 10f, Neu.warning)
                    if (AppStore.isChatMuted(thread.id)) SFIcon("bell.slash.fill", 10f, p.textSecondary)
                }
                if (unreadCount > 0) {
                    val text = if (unreadCount > 99) "99+" else "$unreadCount"
                    Box(
                        Modifier
                            .heightIn(min = 22.dp)
                            .widthIn(min = 22.dp)
                            .background(Neu.accent, RoundedCornerShape(50))
                            .padding(horizontal = if (unreadCount > 99) 6.dp else 0.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        T(text, IOSFont.CAPTION2, Color.White, weight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// MARK: - チャット詳細

@Composable
fun ChatDetailView(threadID: String) {
    val p = LocalPalette.current
    val navigator = LocalNavigator.current
    var draftText by remember { mutableStateOf("") }
    var selectedUserID by remember { mutableStateOf<String?>(null) }
    var showingLeaveAlert by remember { mutableStateOf(false) }
    var showingEventInfo by remember { mutableStateOf(false) }
    val thread = AppStore.thread(threadID)

    DisposableEffect(Unit) {
        AppStore.isTabBarHidden = true
        AppStore.markThreadAsRead(threadID)
        onDispose { AppStore.isTabBarHidden = false }
    }

    if (thread == null) {
        IOSScreen("") {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContentUnavailable("チャットが見つかりません", "exclamationmark.bubble")
            }
        }
        return
    }

    IOSScreen(
        "",
        principal = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                T(chatTitle(thread), IOSFont.HEADLINE, p.textPrimary, maxLines = 1)
                T(chatSubtitle(thread), IOSFont.CAPTION, p.textSecondary, maxLines = 1)
            }
        },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (thread.kind == ChatThreadKind.EVENT_GROUP) {
                    BarIconButton("info.circle", p.textPrimary) { showingEventInfo = true }
                }
                val muted = AppStore.isChatMuted(threadID)
                IOSMenu(
                    listOf(
                        MenuItem(if (muted) "通知ミュートを解除" else "通知をミュート", if (muted) "bell.fill" else "bell.slash.fill") {
                            AppStore.toggleChatMute(threadID)
                        },
                        MenuItem("退会する", "rectangle.portrait.and.arrow.right", destructive = true) { showingLeaveAlert = true }
                    )
                ) {
                    Box(Modifier.padding(6.dp)) { EllipsisCircle(p.textPrimary) }
                }
            }
        }
    ) {
        Column(Modifier.fillMaxSize().imePadding()) {
            val listState = rememberLazyListState()
            val messages = thread.messages
            LaunchedEffect(messages.size) {
                if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages.size, key = { messages[it].id }) { index ->
                    val message = messages[index]
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (index == 0 || !DateUtil.isSameDay(message.sentAt, messages[index - 1].sentAt)) {
                            MessageDateSeparator(message)
                        }
                        MessageBubble(
                            message, thread,
                            onAvatarTap = { selectedUserID = it },
                            onUnsend = { AppStore.unsendMessage(threadID, message.id) }
                        )
                    }
                }
            }

            // 入力欄
            val canSend = draftText.isNotBlank()
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.base)
                    .navigationBarsPadding()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlainTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = "メッセージ",
                    singleLine = false,
                    minLines = 1,
                    maxLines = 4,
                    modifier = Modifier.weight(1f).neumorphicConcave(14.dp).padding(12.dp)
                )
                Box(
                    Modifier
                        .size(44.dp)
                        .alpha(if (canSend) 1f else 0.5f)
                        .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.3f), 3.dp, 2.dp, 2.dp, CircleShape)
                        .background(Neu.accent, CircleShape)
                        .clip(CircleShape)
                        .iosClickable(canSend) {
                            AppStore.sendMessage(threadID, draftText)
                            draftText = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SFIcon("paperplane.fill", 16f, Color.White)
                }
            }
        }
    }

    IOSAlert(
        showingLeaveAlert, "チャットから退会しますか？",
        "このチャットから退出します。再度参加するまでメッセージの送受信ができなくなります。",
        listOf(
            AlertButton("キャンセル", AlertRole.CANCEL),
            AlertButton("退会する", AlertRole.DESTRUCTIVE) {
                AppStore.leaveChat(threadID)
                navigator?.pop()
            }
        )
    ) { showingLeaveAlert = false }

    IOSSheet(selectedUserID != null, { selectedUserID = null }) {
        selectedUserID?.let { UserProfileSheet(uid = it) }
    }

    val event = thread.eventId?.let { id -> AppStore.allEvents.firstOrNull { it.id == id } }
    IOSSheet(showingEventInfo && event != null, { showingEventInfo = false }, detents = listOf(SheetDetent.MEDIUM, SheetDetent.LARGE)) {
        val dismiss = LocalSheetDismiss.current
        if (event != null) {
            NavStack {
                IOSScreen("募集詳細", trailing = { BarButton("閉じる") { dismiss() } }) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                        EventCardView(event) { dismiss() }
                    }
                }
            }
        }
    }
}

@Composable
private fun EllipsisCircle(color: Color) {
    Box(
        Modifier
            .size(22.dp)
            .background(Color.Transparent, CircleShape)
            .then(Modifier.clip(CircleShape)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Color.Transparent).then(
            Modifier.padding(0.dp)
        ))
        androidx.compose.foundation.Canvas(Modifier.size(22.dp)) {
            drawCircle(color, radius = size.minDimension / 2 - 1.5.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx()))
            val r = 1.6.dp.toPx()
            val cy = size.height / 2
            listOf(-5.5f, 0f, 5.5f).forEach { dx ->
                drawCircle(color, r, androidx.compose.ui.geometry.Offset(size.width / 2 + dx.dp.toPx(), cy))
            }
        }
    }
}

@Composable
private fun MessageDateSeparator(message: ChatMessage) {
    val p = LocalPalette.current
    val date = message.sentAt
    val title = when {
        DateUtil.isToday(date) -> "今日"
        DateUtil.isYesterday(date) -> "昨日"
        DateUtil.isSameYear(date, java.util.Date()) -> DateUtil.format(date, "M月d日")
        else -> DateUtil.format(date, "yyyy年M月d日")
    }
    Box(
        Modifier
            .padding(vertical = 4.dp)
            .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.12f), 3.dp, 2.dp, 2.dp, RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.78f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        T(title, IOSFont.CAPTION, p.textSecondary, weight = FontWeight.SemiBold)
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, thread: ChatThread, onAvatarTap: (String) -> Unit, onUnsend: () -> Unit) {
    val p = LocalPalette.current
    val time = DateUtil.format(message.sentAt, "HH:mm")
    val avatarFilename = if (!message.isFromMe && message.senderId == thread.partnerMemberId) thread.partnerProfileImageFilename else null

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (message.isFromMe) {
            Spacer(Modifier.weight(1f).widthIn(min = 40.dp))
            T(time, IOSFont.CAPTION2, p.textSecondary)
            ContextMenuBox(
                items = if (message.isDeleted != true) listOf(MenuItem("送信を取り消す", "trash", destructive = true) { onUnsend() }) else emptyList(),
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                BubbleContent(message)
            }
        } else {
            Box(Modifier.iosClickable { onAvatarTap(message.senderId) }) {
                UserAvatarView(avatarFilename, message.senderName, 36.dp)
            }
            Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (thread.kind == ChatThreadKind.GROUP) T(message.senderName, IOSFont.CAPTION2, p.textSecondary)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f, fill = false)) { BubbleContent(message) }
                    T(time, IOSFont.CAPTION2, p.textSecondary)
                }
            }
            Spacer(Modifier.widthIn(min = 40.dp).size(40.dp, 1.dp))
        }
    }
}

@Composable
private fun BubbleContent(message: ChatMessage) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val deleted = message.isDeleted == true
    val bg = when {
        deleted -> Modifier
            .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.1f), 3.dp, 2.dp, 2.dp, shape)
            .background(p.baseDark, shape)
        message.isFromMe -> Modifier.background(Brush.linearGradient(listOf(Neu.accentSoft, Neu.accent)), shape)
        else -> Modifier
            .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.3f), 3.dp, 2.dp, 2.dp, shape)
            .background(Color.White, shape) // 明確な吹き出し色
    }
    Box(bg.clip(shape).padding(horizontal = 14.dp, vertical = 10.dp)) {
        if (deleted) {
            T("送信を取り消しました", IOSFont.BODY, p.textSecondary, italic = true)
        } else {
            T(message.text, IOSFont.BODY, if (message.isFromMe) Color.White else p.textPrimary)
        }
    }
}

// MARK: - オープンチャット参加シート

@Composable
fun OpenChatJoinSheet(onOpenGroupChat: (ChatThread) -> Unit) {
    val p = LocalPalette.current
    val dismiss = LocalSheetDismiss.current

    fun joinAndOpen(slot: OpenChatSlot) {
        AppStore.joinOpenChat(slot) { thread ->
            if (thread != null) {
                dismiss()
                onOpenGroupChat(thread)
            }
        }
    }

    fun open(slot: OpenChatSlot) {
        AppStore.chatThreads.firstOrNull { it.kind == ChatThreadKind.GROUP && it.openChatSlot == slot }?.let {
            dismiss()
            onOpenGroupChat(it)
        }
    }

    NavStack {
        IOSScreen("オープンチャット", leading = { BarButton("閉じる", Neu.accent) { dismiss() } }) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val slots = AppStore.joinableOpenChatSlots
                if (slots.isEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SFIcon("calendar.badge.plus", 34f, p.textSecondary)
                        T("空きコマが未登録です", IOSFont.HEADLINE, p.textPrimary)
                        T("マイページで空きコマを登録すると、オープンチャットに参加できます。", IOSFont.SUBHEADLINE, p.textSecondary, align = TextAlign.Center)
                    }
                } else {
                    T("参加したい空きコマのオープンチャットを選んでください。同じコマの学生だけが参加できます。", IOSFont.CAPTION, p.textSecondary)
                    slots.forEach { slot ->
                        val isJoined = AppStore.isJoinedOpenChat(slot)
                        Column(
                            Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SFIcon("person.3.fill", 17f, Neu.accent)
                                T(slot.displayTitle, IOSFont.HEADLINE, p.textPrimary, modifier = Modifier.weight(1f))
                                if (isJoined) IconLabel("参加中", "checkmark.circle.fill", IOSFont.CAPTION, Neu.freeSlot, weight = FontWeight.SemiBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isJoined) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .neumorphicConcave(10.dp, isActive = false)
                                            .iosClickable { open(slot) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        T("チャットを開く", IOSFont.SUBHEADLINE, Neu.accent, weight = FontWeight.SemiBold)
                                    }
                                    T("退出", IOSFont.CAPTION, p.textSecondary, modifier = Modifier.iosClickable { AppStore.leaveOpenChat(slot) })
                                } else {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Neu.accent)
                                            .iosClickable { joinAndOpen(slot) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        T("参加する", IOSFont.SUBHEADLINE, Color.White, weight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
