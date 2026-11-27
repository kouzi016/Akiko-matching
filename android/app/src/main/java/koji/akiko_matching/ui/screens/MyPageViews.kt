package koji.akiko_matching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.DemoDataSeeder
import koji.akiko_matching.model.AppAppearance
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.NotificationSettings
import koji.akiko_matching.model.Weekday
import koji.akiko_matching.model.currentUserId
import koji.akiko_matching.ui.components.ActivityIndicator
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.AlertRole
import koji.akiko_matching.ui.components.BarIconButton
import koji.akiko_matching.ui.components.HDivider
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSToggle
import koji.akiko_matching.ui.components.LocalNavigator
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NavigationDestination
import koji.akiko_matching.ui.components.NavigationLink
import koji.akiko_matching.ui.components.NeumorphicButton
import koji.akiko_matching.ui.components.NeumorphicSecureField
import koji.akiko_matching.ui.components.NeumorphicSectionHeader
import koji.akiko_matching.ui.components.NeumorphicTextField
import koji.akiko_matching.ui.components.ProfileAvatarView
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.SegmentedPicker
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.TimetableGrid
import koji.akiko_matching.ui.components.ToggleTitleSubtitle
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConvex

// MARK: - マイページ

@Composable
fun MyPageView() {
    NavStack {
        val p = LocalPalette.current
        val navigator = LocalNavigator.current
        var selectedThread by remember { mutableStateOf<ChatThread?>(null) }
        val uid = currentUserId()
        val myEvents = AppStore.firestoreEvents.filter { it.hostId == uid }.sortedByDescending { it.createdAt }

        IOSScreen("マイページ", trailing = {
            BarIconButton("gearshape.fill", p.textSecondary) { navigator?.push { SettingsView() } }
        }) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // プロフィールへの導線
                NavigationLink(destination = { ProfileView() }) {
                    Row(
                        Modifier.fillMaxWidth().neumorphicConvex(18.dp, 0.dp).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProfileAvatarView(56.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            T(AppStore.profile.nickname.trim().ifEmpty { "プロフィール未設定" }, IOSFont.HEADLINE, p.textPrimary)
                            T("プロフィールを見る・編集", IOSFont.CAPTION, p.textSecondary)
                        }
                        SFIcon("chevron.right", 12f, p.textSecondary)
                    }
                }

                // 自分の投稿
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    NeumorphicSectionHeader(
                        "自分の投稿",
                        if (myEvents.isEmpty()) "投稿するとここから確認・編集できます" else "${myEvents.size}件の募集中"
                    )
                    if (myEvents.isEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().neumorphicConvex(14.dp, 0.dp).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(Modifier.size(36.dp).background(Neu.accent.copy(alpha = 0.10f), CircleShape), contentAlignment = Alignment.Center) {
                                SFIcon("square.and.pencil", 16f, Neu.accent)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                T("まだ投稿がありません", IOSFont.SUBHEADLINE, p.textPrimary, weight = FontWeight.SemiBold)
                                T("右下の+から募集を作れます", IOSFont.CAPTION, p.textSecondary)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            myEvents.forEach { event ->
                                EventCardView(event) {
                                    AppStore.joinEventChat(event) { thread -> if (thread != null) selectedThread = thread }
                                }
                            }
                        }
                    }
                }

                // 空きコマ
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    NeumorphicSectionHeader("空きコマ登録", "月〜金 × 1〜5限（タップでオン/オフ）")
                    val today = Weekday.from()
                    if (today != null) {
                        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SFIcon("calendar", 15f, Neu.accent)
                            T("今日は${today.fullName}です", IOSFont.SUBHEADLINE, p.textSecondary)
                        }
                    } else {
                        T("土日はマッチング対象外です。平日の空きコマを登録しておきましょう。", IOSFont.CAPTION, p.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    Box(Modifier.neumorphicConvex(20.dp, 0.dp).padding(16.dp)) {
                        TimetableGrid(AppStore.freePeriods) { weekday, period -> AppStore.toggleFreePeriod(weekday, period) }
                    }
                    T(
                        "ホームは「今日」の空きコマと一致する募集、募集中は登録した全ての空きコマと一致する募集が表示されます。",
                        IOSFont.CAPTION, p.textSecondary, modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        NavigationDestination(selectedThread, { selectedThread = null }, tag = "mypage-chat") { thread ->
            ChatDetailView(threadID = thread.id)
        }
    }
}

// MARK: - 設定

@Composable
fun SettingsView() {
    IOSScreen("設定") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            NavigationLink(destination = { AppSettingsView() }) { SettingsRow("iphone", "アプリ設定", "バージョンやテーマなど") }
            NavigationLink(destination = { NotificationSettingsView() }) { SettingsRow("bell.fill", "通知設定", "お知らせの条件を変更") }
            NavigationLink(destination = { BlockListView() }) { SettingsRow("person.crop.circle.badge.xmark", "ブロックリスト", "ブロックしたユーザーを管理") }
            NavigationLink(destination = { DemoDataSettingsView() }) { SettingsRow("sparkles", "デモデータ", "発表用の募集とチャットを準備") }
            NavigationLink(destination = { AccountSettingsView() }) { SettingsRow("person.crop.circle.fill", "アカウント設定", "ログアウトや退会など") }
        }
    }
}

@Composable
private fun SettingsRow(icon: String, title: String, subtitle: String) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) { SFIcon(icon, 22f, Neu.accent) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            T(title, IOSFont.HEADLINE, p.textPrimary)
            T(subtitle, IOSFont.CAPTION, p.textSecondary)
        }
        SFIcon("chevron.right", 17f, p.textSecondary)
    }
}

@Composable
fun AppSettingsView() {
    val p = LocalPalette.current
    IOSScreen("アプリ設定") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NeumorphicSectionHeader("テーマ", "アプリの表示モードを選べます")
                SegmentedPicker(AppAppearance.entries, AppStore.appAppearance, { it.rawValue }) { AppStore.appAppearance = it }
            }
            Column(Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NeumorphicSectionHeader("演出", "アプリ内の表示演出を選べます")
                IOSToggle(AppStore.isGuerrillaEffectEnabled, {
                    AppStore.isGuerrillaEffectEnabled = it
                    if (it) AppStore.hideGuerrillaEffectDate = ""
                }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        T("ゲリラ確定演出", IOSFont.SUBHEADLINE, p.textPrimary, weight = FontWeight.SemiBold)
                        T("ゲリラ募集を見つけた時の確定演出を表示します", IOSFont.CAPTION, p.textSecondary)
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SFIcon("info.circle", 34f, Neu.accent)
                T("空きコマッチング", IOSFont.HEADLINE, p.textPrimary)
                T("バージョン 1.0.0", IOSFont.SUBHEADLINE, p.secondaryLabel)
                T("作成者：セブンシェイクシャックデリバリー保育園", IOSFont.CAPTION, p.textSecondary, align = TextAlign.Center)
            }
        }
    }
}

@Composable
fun DemoDataSettingsView() {
    val p = LocalPalette.current
    var isSeeding by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showingDeleteAlert by remember { mutableStateOf(false) }
    val isWorking = isSeeding || isDeleting

    fun seed() {
        isSeeding = true
        statusMessage = null
        errorMessage = null
        DemoDataSeeder.seed { result ->
            isSeeding = false
            result.onSuccess {
                statusMessage = "投入しました: 募集 ${it.eventCount}件、チャット ${it.chatThreadCount}件、プロフィール ${it.profileCount}件"
                it.profileWarning?.let { w -> errorMessage = "プロフィール投入のみ失敗しました: $w" }
            }
            result.onFailure { errorMessage = it.localizedMessage }
        }
    }

    fun delete() {
        isDeleting = true
        statusMessage = null
        errorMessage = null
        DemoDataSeeder.deleteSeededData { result ->
            isDeleting = false
            result.onSuccess {
                statusMessage = "削除しました: 募集 ${it.eventCount}件、チャット ${it.chatThreadCount}件、プロフィール ${it.profileCount}件"
                it.profileWarning?.let { w -> errorMessage = "プロフィール削除のみ失敗しました: $w" }
            }
            result.onFailure { errorMessage = it.localizedMessage }
        }
    }

    IOSScreen("デモデータ") {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Column(Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NeumorphicSectionHeader("現在のDBに投入", "募集、オープンチャット、チャット履歴、デモ用プロフィールを固定IDで作成します")
                NeumorphicButton(if (isSeeding) "投入中..." else "デモデータを投入", systemImage = "square.and.arrow.down", isDisabled = isWorking) { seed() }
                NeumorphicButton(if (isDeleting) "削除中..." else "デモデータを削除", systemImage = "trash", isProminent = false, isDisabled = isWorking) {
                    showingDeleteAlert = true
                }
                if (isWorking) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ActivityIndicator() }
                statusMessage?.let { T(it, IOSFont.CAPTION, p.textSecondary, modifier = Modifier.fillMaxWidth()) }
                errorMessage?.let { T(it, IOSFont.CAPTION, p.systemRed, modifier = Modifier.fillMaxWidth()) }
            }
        }
    }
    IOSAlert(
        showingDeleteAlert, "デモデータを削除しますか？", "固定IDで作成した発表用データを現在のDBから削除します。",
        listOf(AlertButton("キャンセル", AlertRole.CANCEL), AlertButton("削除する", AlertRole.DESTRUCTIVE) { delete() })
    ) { showingDeleteAlert = false }
}

@Composable
fun NotificationSettingsView() {
    var settings by remember { mutableStateOf(AppStore.profile.notificationSettings ?: NotificationSettings()) }

    fun save(new: NotificationSettings) {
        settings = new
        AppStore.profile = AppStore.profile.copy(notificationSettings = new)
    }

    IOSScreen("通知設定") {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Column(Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                IOSToggle(settings.notifySameDayFreePeriod, { save(settings.copy(notifySameDayFreePeriod = it)) }) {
                    ToggleTitleSubtitle("自分の空きコマの募集", "今日のあなたの空きコマと同じ募集があったら通知します")
                }
                HDivider()
                IOSToggle(settings.notifyGuerrillaIfFree, { save(settings.copy(notifyGuerrillaIfFree = it)) }) {
                    ToggleTitleSubtitle("ゲリラ募集", "ゲリラ募集があった際に通知します")
                }
                HDivider()
                IOSToggle(settings.notifyAllPosts, { save(settings.copy(notifyAllPosts = it)) }) {
                    ToggleTitleSubtitle("すべての募集", "どんな募集でも追加されたらすべて通知します")
                }
            }
        }
    }
}

@Composable
fun AccountSettingsView() {
    val p = LocalPalette.current
    var showingLogoutAlert by remember { mutableStateOf(false) }
    IOSScreen("アカウント設定") {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.systemRed.copy(alpha = 0.1f))
                    .iosClickable { showingLogoutAlert = true }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) { T("ログアウト", IOSFont.HEADLINE, p.systemRed) }
            NavigationLink(destination = { AccountDeletionView() }) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.systemRed.copy(alpha = 0.1f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) { T("アカウントを削除する", IOSFont.HEADLINE, p.systemRed) }
            }
        }
    }
    IOSAlert(
        showingLogoutAlert, "ログアウト", "本当にログアウトしますか？",
        listOf(AlertButton("キャンセル", AlertRole.CANCEL), AlertButton("ログアウト", AlertRole.DESTRUCTIVE) {
            FirebaseAuth.getInstance().signOut()
            AppStore.reset()
        })
    ) { showingLogoutAlert = false }
}

// MARK: - アカウント削除

@Composable
fun AccountDeletionView() {
    val p = LocalPalette.current
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showConfirmAlert by remember { mutableStateOf(false) }

    fun deleteAccount() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            errorMessage = "ログイン情報が見つかりません。"
            return
        }
        isLoading = true
        errorMessage = null
        user.delete().addOnCompleteListener { task ->
            isLoading = false
            val error = task.exception
            if (error != null) {
                errorMessage = if (error is FirebaseAuthRecentLoginRequiredException) {
                    "セキュリティ保護のため、一度ログアウトして再度ログインしてからお試しください。"
                } else error.localizedMessage
            } else {
                // 削除成功時、ローカルデータもクリアする
                AppStore.reset()
            }
        }
    }

    IOSScreen("アカウント削除") {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            SFIcon("exclamationmark.triangle.fill", 64f, p.systemRed, Modifier.padding(top = 40.dp))
            T("アカウントを削除しますか？", IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold)
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T("・削除すると、プロフィール、登録した空きコマ、投稿した募集などのデータがすべて消去されます。", IOSFont.CALLOUT, p.textSecondary)
                T("・この操作は取り消すことができません。", IOSFont.CALLOUT, p.textSecondary)
                T("・再登録する場合も、以前のデータは引き継がれません。", IOSFont.CALLOUT, p.textSecondary)
            }
            Spacer(Modifier.weight(1f))
            if (isLoading) {
                ActivityIndicator()
            } else {
                Box(
                    Modifier
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp)
                        .fillMaxWidth()
                        .iosShadow(p.shadow, 5.dp, 2.dp, 2.dp, RoundedCornerShape(14.dp))
                        .background(p.systemRed, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .iosClickable { showConfirmAlert = true }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) { T("アカウントを削除する", IOSFont.HEADLINE, androidx.compose.ui.graphics.Color.White) }
            }
            errorMessage?.let { T(it, IOSFont.CAPTION, p.systemRed, modifier = Modifier.padding(horizontal = 24.dp)) }
        }
    }
    IOSAlert(
        showConfirmAlert, "最終確認", "本当にアカウントを削除してもよろしいですか？この操作は取り消せません。",
        listOf(AlertButton("キャンセル", AlertRole.CANCEL), AlertButton("削除する", AlertRole.DESTRUCTIVE) { deleteAccount() })
    ) { showConfirmAlert = false }
}

// MARK: - メールアドレス変更（iOS 版と同様に画面のみ用意）

@Composable
fun EmailSettingView() {
    val p = LocalPalette.current
    var newEmail by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSuccessAlert by remember { mutableStateOf(false) }
    val currentEmail = FirebaseAuth.getInstance().currentUser?.email ?: "未設定"

    IOSScreen("メールアドレス変更") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                T("現在のメールアドレス", IOSFont.SUBHEADLINE, p.textSecondary)
                T(currentEmail, IOSFont.BODY, p.textPrimary)
            }
            Box(Modifier.padding(horizontal = 24.dp)) {
                NeumorphicTextField("新しいメールアドレス", newEmail, { newEmail = it }, keyboardType = KeyboardType.Email)
            }
            if (isLoading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ActivityIndicator() }
            } else {
                NeumorphicButton("変更確認メールを送信", Modifier.padding(horizontal = 24.dp), isDisabled = newEmail.isEmpty()) {
                    val user = FirebaseAuth.getInstance().currentUser
                    if (user == null) {
                        errorMessage = "ログイン情報が見つかりません。"
                        return@NeumorphicButton
                    }
                    isLoading = true
                    errorMessage = null
                    user.verifyBeforeUpdateEmail(newEmail.trim().lowercase()).addOnCompleteListener { task ->
                        isLoading = false
                        val error = task.exception
                        if (error != null) {
                            errorMessage = if (error is FirebaseAuthRecentLoginRequiredException) {
                                "セキュリティ保護のため、一度ログアウトして再度ログインしてからお試しください。"
                            } else error.localizedMessage
                        } else showSuccessAlert = true
                    }
                }
            }
            errorMessage?.let { T(it, IOSFont.CAPTION, p.systemRed, modifier = Modifier.padding(horizontal = 24.dp)) }
        }
    }
    IOSAlert(
        showSuccessAlert, "メールを送信しました",
        "新しいメールアドレス宛に確認メールを送信しました。メール内のリンクをクリックして変更を完了してください。",
        listOf(AlertButton("OK", AlertRole.CANCEL) { newEmail = "" })
    ) { showSuccessAlert = false }
}

// MARK: - パスワード変更（iOS 版と同様に画面のみ用意）

@Composable
fun PasswordSettingView() {
    val p = LocalPalette.current
    val navigator = LocalNavigator.current
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSuccessAlert by remember { mutableStateOf(false) }

    IOSScreen("パスワード変更") {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NeumorphicSecureField("新しいパスワード (6文字以上)", newPassword) { newPassword = it }
                NeumorphicSecureField("新しいパスワード（確認用）", confirmPassword) { confirmPassword = it }
            }
            if (isLoading) {
                ActivityIndicator()
            } else {
                NeumorphicButton("パスワードを変更", Modifier.padding(horizontal = 24.dp), isDisabled = newPassword.isEmpty() || confirmPassword.isEmpty()) {
                    when {
                        newPassword != confirmPassword -> errorMessage = "パスワードが一致しません。"
                        newPassword.length < 6 -> errorMessage = "パスワードは6文字以上で入力してください。"
                        else -> {
                            val user = FirebaseAuth.getInstance().currentUser
                            if (user == null) {
                                errorMessage = "ログイン情報が見つかりません。"
                            } else {
                                isLoading = true
                                errorMessage = null
                                user.updatePassword(newPassword).addOnCompleteListener { task ->
                                    isLoading = false
                                    val error = task.exception
                                    if (error != null) {
                                        errorMessage = if (error is FirebaseAuthRecentLoginRequiredException) {
                                            "セキュリティ保護のため、一度ログアウトして再度ログインしてからお試しください。"
                                        } else error.localizedMessage
                                    } else showSuccessAlert = true
                                }
                            }
                        }
                    }
                }
            }
            errorMessage?.let { T(it, IOSFont.CAPTION, p.systemRed, modifier = Modifier.padding(horizontal = 24.dp)) }
        }
    }
    IOSAlert(
        showSuccessAlert, "変更完了", "パスワードを変更しました。",
        listOf(AlertButton("OK", AlertRole.CANCEL) { navigator?.pop() })
    ) { showSuccessAlert = false }
}
