package koji.akiko_matching.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.ProfileImageStore
import koji.akiko_matching.data.UserService
import koji.akiko_matching.model.AcademicYear
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.Faculty
import koji.akiko_matching.model.FreePeriod
import koji.akiko_matching.model.MBTI
import koji.akiko_matching.model.UserProfile
import koji.akiko_matching.model.ChatFilter
import koji.akiko_matching.ui.components.ActivityIndicator
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.AlertRole
import koji.akiko_matching.ui.components.BarButton
import koji.akiko_matching.ui.components.BarIconButton
import koji.akiko_matching.ui.components.ContentUnavailable
import koji.akiko_matching.ui.components.FacultyPicker
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSSheet
import koji.akiko_matching.ui.components.IOSSwitch
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.LocalSheetDismiss
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NavigationLink
import koji.akiko_matching.ui.components.NeumorphicButton
import koji.akiko_matching.ui.components.NeumorphicSectionHeader
import koji.akiko_matching.ui.components.NeumorphicTextField
import koji.akiko_matching.ui.components.PlainTextField
import koji.akiko_matching.ui.components.ProfileAvatarView
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.TimetableGrid
import koji.akiko_matching.ui.components.UserAvatarView
import koji.akiko_matching.ui.components.VDivider
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConcave
import koji.akiko_matching.ui.theme.neumorphicConvex

// MARK: - 自分のプロフィール

@Composable
fun ProfileView() {
    val p = LocalPalette.current
    val context = LocalContext.current
    var isEditing by remember { mutableStateOf(false) }
    var draftNickname by remember { mutableStateOf("") }
    var draftFaculty by remember { mutableStateOf<Faculty?>(null) }
    var draftAcademicYear by remember { mutableStateOf<AcademicYear?>(null) }
    var draftCampus by remember { mutableStateOf<Campus?>(null) }
    var draftMBTI by remember { mutableStateOf<MBTI?>(null) }
    var draftBio by remember { mutableStateOf("") }
    var draftIsFreePeriodsPublic by remember { mutableStateOf(false) }
    var draftImageData by remember { mutableStateOf<ByteArray?>(null) }
    var didSave by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) draftImageData = ProfileImageStore.loadJpegData(context, uri)
    }

    fun loadDraft(profile: UserProfile) {
        draftNickname = profile.nickname
        draftFaculty = profile.faculty
        draftAcademicYear = profile.academicYear
        draftCampus = profile.campus
        draftMBTI = profile.mbti
        draftBio = profile.bio
        draftIsFreePeriodsPublic = profile.isFreePeriodsPublic ?: false
        draftImageData = null
    }

    LaunchedEffect(Unit) { loadDraft(AppStore.profile) }

    fun save() {
        AppStore.profile = AppStore.profile.copy(
            nickname = draftNickname.trim(),
            department = draftFaculty?.rawValue ?: "",
            academicYear = draftAcademicYear,
            campus = draftCampus,
            mbti = draftMBTI,
            bio = draftBio.trim(),
            isFreePeriodsPublic = draftIsFreePeriodsPublic
        )
        draftImageData?.let { AppStore.setProfileImage(it) }
        AppStore.syncStatsToProfile() // 公開設定が変わった可能性があるため同期する
        didSave = true
    }

    val profile = AppStore.profile
    val displayNickname = (if (isEditing) draftNickname else profile.nickname).trim().ifEmpty { "未設定" }
    val displayDepartment = if (isEditing) draftFaculty?.rawValue ?: "学部未選択" else profile.department.trim().ifEmpty { "学部未設定" }
    val displayAcademicYear = if (isEditing) draftAcademicYear?.rawValue ?: "学年未選択" else profile.academicYear?.rawValue ?: "学年未設定"
    val displayCampus = if (isEditing) draftCampus?.rawValue ?: "未選択" else profile.campus?.rawValue ?: "未設定"
    val displayMBTI = if (isEditing) draftMBTI?.rawValue ?: "未選択" else profile.mbti?.rawValue ?: "未設定"
    val displayBio = (if (isEditing) draftBio else profile.bio).trim().ifEmpty { "自己紹介がまだありません" }

    IOSScreen(
        "プロフィール",
        leading = if (isEditing) ({
            BarButton("キャンセル", Neu.accent) {
                isEditing = false
                draftImageData = null
            }
        }) else null
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // アバター
            Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isEditing && draftImageData != null) {
                        UserAvatarView(null, draftNickname, 110.dp, imageBytes = draftImageData)
                    } else {
                        ProfileAvatarView(110.dp, nickname = draftNickname)
                    }
                    AvatarRing(110.dp)
                }
                if (isEditing) {
                    IconLabel(
                        "プロフィール画像を選ぶ", "photo.on.rectangle.angled", IOSFont.SUBHEADLINE, Neu.accent, weight = FontWeight.Medium,
                        modifier = Modifier.iosClickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    if (profile.profileImageFilename != null || draftImageData != null) {
                        T("画像を削除", IOSFont.CAPTION, p.textSecondary, modifier = Modifier.iosClickable {
                            draftImageData = null
                            AppStore.removeProfileImage()
                        })
                    }
                }
                T(displayNickname, IOSFont.TITLE2, p.textPrimary, weight = FontWeight.SemiBold)
                T(displayDepartment, IOSFont.SUBHEADLINE, p.textSecondary)
            }

            if (isEditing) {
                Column(
                    Modifier.fillMaxWidth().neumorphicConvex(20.dp, 0.dp).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    NeumorphicSectionHeader("プロフィール編集", "この端末にのみ保存されます")
                    FieldLabel("ニックネーム")
                    NeumorphicTextField("ニックネーム", draftNickname, { draftNickname = it })
                    FieldLabel("学部")
                    FacultyPicker(draftFaculty) { draftFaculty = it }
                    FieldLabel("学年")
                    SelectionGrid(AcademicYear.entries, 2, { it.rawValue }, draftAcademicYear, 14, tintSelectedText = false) { draftAcademicYear = it }
                    FieldLabel("キャンパス")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Campus.entries.forEach { campus ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .neumorphicConcave(12.dp, isActive = draftCampus == campus)
                                    .iosClickable { draftCampus = campus }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { T(campus.rawValue, IOSFont.CAPTION, p.textPrimary, maxLines = 1) }
                        }
                    }
                    FieldLabel("MBTI")
                    SelectionGrid(MBTI.entries, 3, { it.rawValue }, draftMBTI, 14, tintSelectedText = false) { draftMBTI = it }
                    FieldLabel("自己紹介")
                    NeumorphicTextField("自己紹介を入力", draftBio, { draftBio = it }, vertical = true, lineLimit = 3..8)
                    FieldLabel("公開設定")
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        T("自分の空きコマを他の人に公開する", IOSFont.SUBHEADLINE, p.textPrimary, modifier = Modifier.weight(1f))
                        IOSSwitch(draftIsFreePeriodsPublic, { draftIsFreePeriodsPublic = it })
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ProfileBadge("building.columns.fill", "学部", displayDepartment, Modifier.weight(1f))
                        ProfileBadge("graduationcap.fill", "学年", displayAcademicYear, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ProfileBadge("map.fill", "キャンパス", displayCampus, Modifier.weight(1f))
                        ProfileBadge("brain.head.profile", "MBTI", displayMBTI, Modifier.weight(1f))
                    }
                }
                if (profile.bio.isNotEmpty()) {
                    Column(
                        Modifier.fillMaxWidth().neumorphicConvex(16.dp, 16.dp).padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SFIcon("text.quote", 17f, Neu.accent)
                            T("自己紹介", IOSFont.CAPTION2, p.textSecondary)
                        }
                        T(displayBio, IOSFont.BODY, p.textPrimary, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // 統計
            Row(
                Modifier.fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatItem("${AppStore.freePeriods.size}", "空きコマ", Modifier.weight(1f))
                VDivider(40.dp)
                StatItem("${AppStore.visibleChatThreads(ChatFilter.OPEN_CHAT).size}", "空きコマチャット", Modifier.weight(1f))
                VDivider(40.dp)
                StatItem("${AppStore.visibleChatThreads(ChatFilter.EVENT).size}", "募集チャット", Modifier.weight(1f))
            }

            if (isEditing) {
                NeumorphicButton("保存する", systemImage = "checkmark.circle.fill") { save() }
            } else {
                NeumorphicButton("プロフィールを編集", systemImage = "pencil", isProminent = false) {
                    loadDraft(AppStore.profile)
                    isEditing = true
                }
                NavigationLink(destination = { BlockListView() }) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .iosShadow(p.highlight, 4.dp, (-2).dp, (-2).dp, RoundedCornerShape(12.dp))
                            .iosShadow(p.shadow, 4.dp, 2.dp, 2.dp, RoundedCornerShape(12.dp))
                            .background(p.base, RoundedCornerShape(12.dp))
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconLabel("ブロックリストの管理", "person.crop.circle.badge.xmark", IOSFont.SUBHEADLINE, p.textSecondary)
                    }
                }
            }
        }
    }
    IOSAlert(didSave, "保存しました", null, listOf(AlertButton("OK") { isEditing = false })) { didSave = false }
}

@Composable
private fun AvatarRing(size: Dp) {
    val p = LocalPalette.current
    // iOS: Circle().stroke(base, lineWidth: 4) に影を付けたリング（中身を覆わない）
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val stroke = 4.dp.toPx()
        val r = this.size.minDimension / 2 - stroke / 2
        drawIntoCanvas { canvas ->
            fun ring(color: androidx.compose.ui.graphics.Color, dx: Float, dy: Float, blur: Float) {
                val paint = androidx.compose.ui.graphics.Paint()
                val fp = paint.asFrameworkPaint()
                fp.style = android.graphics.Paint.Style.STROKE
                fp.strokeWidth = stroke
                fp.color = color.toArgb()
                fp.isAntiAlias = true
                if (blur > 0f) fp.maskFilter = android.graphics.BlurMaskFilter(blur, android.graphics.BlurMaskFilter.Blur.NORMAL)
                canvas.drawCircle(center + androidx.compose.ui.geometry.Offset(dx, dy), r, paint)
            }
            val d = 4.dp.toPx()
            ring(p.highlight, -d, -d, 6.dp.toPx())
            ring(p.shadow, d, d, 6.dp.toPx())
            ring(p.base, 0f, 0f, 0f)
        }
    }
}

@Composable
private fun FieldLabel(text: String) = T(text, IOSFont.CAPTION, LocalPalette.current.textSecondary)

@Composable
fun ProfileBadge(icon: String, label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(
        modifier.neumorphicConvex(16.dp, 16.dp).padding(horizontal = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SFIcon(icon, 22f, Neu.accent)
        T(label, IOSFont.CAPTION2, p.textSecondary)
        T(value, IOSFont.SUBHEADLINE, p.textPrimary, weight = FontWeight.Bold, align = TextAlign.Center)
    }
}

@Composable
fun StatItem(value: String, label: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(value, IOSFont.TITLE2, Neu.accent, weight = FontWeight.Bold)
        T(label, IOSFont.CAPTION, p.textSecondary)
    }
}

// MARK: - 他ユーザーのプロフィール

@Composable
fun UserProfileSheet(uid: String) {
    val p = LocalPalette.current
    val dismiss = LocalSheetDismiss.current
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showBlockAlert by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }
    var showReportSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        UserService.fetchProfile(uid) { result ->
            isLoading = false
            result.onSuccess { profile = it }
            result.onFailure { errorMessage = it.localizedMessage }
        }
    }

    NavStack {
        IOSScreen(
            "プロフィール",
            leading = {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BarIconButton("flag.fill", p.systemOrange) { showReportSheet = true }
                    BarIconButton("hand.raised.fill", p.systemRed) { showBlockAlert = true }
                }
            },
            trailing = { BarButton("閉じる") { dismiss() } }
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val pr = profile
                when {
                    isLoading -> ActivityIndicator(size = 30.dp)
                    errorMessage != null -> ContentUnavailable("エラー", "exclamationmark.triangle", errorMessage)
                    pr != null -> Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Box(Modifier.padding(top = 24.dp)) { UserAvatarView(pr.profileImageFilename, pr.nickname, 100.dp) }
                        T(pr.nickname, IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold)

                        val badges = buildList {
                            add(Triple("building.columns.fill", "学部", pr.department))
                            pr.academicYear?.let { add(Triple("graduationcap.fill", "学年", it.rawValue)) }
                            pr.campus?.let { add(Triple("map.fill", "キャンパス", it.rawValue)) }
                            pr.mbti?.let { add(Triple("brain.head.profile", "MBTI", it.rawValue)) }
                        }
                        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            badges.chunked(2).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                    row.forEach { (icon, label, value) -> ProfileBadge(icon, label, value, Modifier.weight(1f)) }
                                    if (row.size == 1) Box(Modifier.weight(1f))
                                }
                            }
                        }

                        if (pr.freePeriodsCount != null || pr.joinedChatsCount != null) {
                            Row(
                                Modifier.padding(horizontal = 20.dp).fillMaxWidth().neumorphicConvex(16.dp, 0.dp).padding(vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pr.freePeriodsCount?.let { StatItem("$it", "空きコマ", Modifier.weight(1f)) }
                                if (pr.freePeriodsCount != null && pr.joinedChatsCount != null) VDivider(40.dp)
                                pr.joinedChatsCount?.let { StatItem("$it", "募集中", Modifier.weight(1f)) }
                            }
                        }

                        if (pr.bio.isNotEmpty()) {
                            Column(
                                Modifier.padding(horizontal = 20.dp).fillMaxWidth().neumorphicConvex(16.dp, 16.dp).padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                T("ひとこと", IOSFont.CAPTION, p.textSecondary, weight = FontWeight.Bold)
                                T(pr.bio, IOSFont.BODY, p.textPrimary, modifier = Modifier.fillMaxWidth())
                            }
                        }

                        val publicPeriods = pr.publicFreePeriods
                        if (!publicPeriods.isNullOrEmpty()) {
                            Column(
                                Modifier.padding(horizontal = 20.dp).fillMaxWidth().neumorphicConvex(16.dp, 16.dp).padding(4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                T("公開中の空きコマ", IOSFont.CAPTION, p.textSecondary, weight = FontWeight.Bold)
                                TimetableGrid(publicPeriods.map { FreePeriod(it.weekday, it.period) }.toSet(), isReadOnly = true)
                            }
                        }
                        Box(Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    IOSSheet(showReportSheet, { showReportSheet = false }) {
        ReportUserSheet { reason, completion ->
            AppStore.reportUser(uid, reason) { error ->
                completion(error)
                if (error == null) {
                    showReportSheet = false
                    showReportSuccess = true
                }
            }
        }
    }
    IOSAlert(
        showBlockAlert, "ユーザーをブロック", "このユーザーの投稿が一覧に表示されなくなります。",
        listOf(AlertButton("キャンセル", AlertRole.CANCEL), AlertButton("ブロックする", AlertRole.DESTRUCTIVE) {
            AppStore.blockUser(uid)
            dismiss()
        })
    ) { showBlockAlert = false }
    IOSAlert(showReportSuccess, "通報を送信しました", "運営が内容を確認します。") { showReportSuccess = false }
}

@Composable
private fun ReportUserSheet(onSubmit: (String, (Exception?) -> Unit) -> Unit) {
    val p = LocalPalette.current
    val dismiss = LocalSheetDismiss.current
    var reason by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    NavStack {
        IOSScreen(
            "ユーザーを通報",
            leading = { BarButton("キャンセル") { dismiss() } },
            trailing = {
                BarButton(if (isSubmitting) "送信中..." else "送信", bold = true, enabled = reason.isNotBlank() && !isSubmitting) {
                    isSubmitting = true
                    errorMessage = null
                    onSubmit(reason) { error ->
                        isSubmitting = false
                        if (error != null) errorMessage = error.localizedMessage
                    }
                }
            }
        ) {
            Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                T("通報理由", IOSFont.HEADLINE, p.textPrimary)
                PlainTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = "",
                    singleLine = false,
                    minLines = 6,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surface)
                        .border(1.dp, p.baseDark, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                )
                T("迷惑行為、不適切な投稿、なりすましなど、運営に確認してほしい内容を書いてください。", IOSFont.CAPTION, p.textSecondary)
                errorMessage?.let { T(it, IOSFont.CAPTION, p.systemRed) }
            }
        }
    }
}

// MARK: - ブロックリスト

private data class BlockedUser(val id: String, val profile: UserProfile)

@Composable
fun BlockListView() {
    val p = LocalPalette.current
    var blockedUsers by remember { mutableStateOf(listOf<BlockedUser>()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedProfileUser by remember { mutableStateOf<BlockedUser?>(null) }
    var pendingUnblockUser by remember { mutableStateOf<BlockedUser?>(null) }

    LaunchedEffect(Unit) {
        val uids = AppStore.blockedUserIDs.toList()
        if (uids.isEmpty()) {
            blockedUsers = emptyList()
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val fetched = mutableListOf<BlockedUser>()
        var remaining = uids.size
        uids.forEach { uid ->
            UserService.fetchProfile(uid) { result ->
                result.onSuccess { fetched.add(BlockedUser(uid, it)) }
                remaining -= 1
                if (remaining == 0) {
                    blockedUsers = fetched.toList()
                    isLoading = false
                }
            }
        }
    }

    IOSScreen("ブロックリスト") {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                isLoading -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActivityIndicator()
                    T("読み込み中...", IOSFont.SUBHEADLINE, p.secondaryLabel)
                }
                blockedUsers.isEmpty() -> ContentUnavailable("ブロックしたユーザーはいません", "person.crop.circle.badge.xmark")
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(blockedUsers, key = { it.id }) { user ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                Modifier.weight(1f).iosClickable { selectedProfileUser = user },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val bitmap = user.profile.profileImageFilename?.let { ProfileImageStore.load(it) }
                                if (bitmap != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap.asImageBitmap(), null,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.size(40.dp).clip(CircleShape)
                                    )
                                } else {
                                    SFIcon("person.circle.fill", 35f, Color.Gray)
                                }
                                Column {
                                    T(user.profile.nickname, IOSFont.HEADLINE, p.textPrimary)
                                    T(user.profile.department, IOSFont.CAPTION, p.textSecondary)
                                }
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Neu.accent.copy(alpha = 0.1f))
                                    .iosClickable { pendingUnblockUser = user }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) { T("解除", IOSFont.FOOTNOTE, Neu.accent) }
                        }
                        Box(Modifier.padding(start = 20.dp)) { koji.akiko_matching.ui.components.HDivider() }
                    }
                }
            }
        }
    }

    IOSSheet(selectedProfileUser != null, { selectedProfileUser = null }) {
        selectedProfileUser?.let { UserProfileSheet(uid = it.id) }
    }
    IOSAlert(
        pendingUnblockUser != null, "ブロックを解除しますか？", "解除すると、このユーザーの募集が再び表示される可能性があります。",
        listOf(
            AlertButton("キャンセル", AlertRole.CANCEL),
            AlertButton("解除する", AlertRole.DESTRUCTIVE) {
                pendingUnblockUser?.let { user ->
                    AppStore.unblockUser(user.id)
                    blockedUsers = blockedUsers.filter { it.id != user.id }
                }
            }
        )
    ) { pendingUnblockUser = null }
}
