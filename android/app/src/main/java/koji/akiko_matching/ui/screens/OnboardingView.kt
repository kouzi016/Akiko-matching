package koji.akiko_matching.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.ProfileImageStore
import koji.akiko_matching.model.AcademicYear
import koji.akiko_matching.model.Campus
import koji.akiko_matching.model.Faculty
import koji.akiko_matching.model.FreePeriod
import koji.akiko_matching.model.MBTI
import koji.akiko_matching.model.NotificationSettings
import koji.akiko_matching.ui.components.BarIconButton
import koji.akiko_matching.ui.components.FacultyPicker
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.IOSToggle
import koji.akiko_matching.ui.components.IconLabel
import koji.akiko_matching.ui.components.LocalNavigator
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NeumorphicButton
import koji.akiko_matching.ui.components.NeumorphicSectionHeader
import koji.akiko_matching.ui.components.NeumorphicTextField
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.TimetableGrid
import koji.akiko_matching.ui.components.ToggleTitleSubtitle
import koji.akiko_matching.ui.components.UserAvatarView
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu
import koji.akiko_matching.ui.theme.iosShadow
import koji.akiko_matching.ui.theme.neumorphicConcave
import koji.akiko_matching.ui.theme.neumorphicConvex

private enum class OnboardingStep {
    WELCOME, NICKNAME, AVATAR, ACADEMIC_YEAR, CAMPUS, FACULTY, MBTI, BIO, TIMETABLE, NOTIFICATION;

    val displayIndex: Int get() = ordinal + 1
}

@Composable
fun OnboardingView() {
    NavStack {
        OnboardingContent()
    }
}

@Composable
private fun OnboardingContent() {
    val p = LocalPalette.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var nickname by remember { mutableStateOf("") }
    var selectedAcademicYear by remember { mutableStateOf<AcademicYear?>(null) }
    var selectedCampus by remember { mutableStateOf<Campus?>(null) }
    var selectedFaculty by remember { mutableStateOf<Faculty?>(null) }
    var selectedMBTI by remember { mutableStateOf<MBTI?>(null) }
    var bio by remember { mutableStateOf("") }
    var avatarImageData by remember { mutableStateOf<ByteArray?>(null) }
    var draftFreePeriods by remember { mutableStateOf(setOf<FreePeriod>()) }
    var notifyAllPosts by remember { mutableStateOf(false) }
    var notifySameDayFreePeriod by remember { mutableStateOf(true) }
    var notifyGuerrillaIfFree by remember { mutableStateOf(true) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarImageData = ProfileImageStore.loadJpegData(context, uri)
    }

    val canGoNext = when (step) {
        OnboardingStep.NICKNAME -> nickname.isNotBlank()
        OnboardingStep.ACADEMIC_YEAR -> selectedAcademicYear != null
        OnboardingStep.CAMPUS -> selectedCampus != null
        OnboardingStep.FACULTY -> selectedFaculty != null
        else -> true
    }
    val canFinish = nickname.isNotBlank() && selectedCampus != null && selectedFaculty != null && selectedAcademicYear != null

    fun goNext() {
        OnboardingStep.entries.getOrNull(step.ordinal + 1)?.let { step = it }
    }

    fun goBack() {
        OnboardingStep.entries.getOrNull(step.ordinal - 1)?.let { step = it }
    }

    fun finish() {
        AppStore.completeOnboarding(
            nickname = nickname,
            academicYear = selectedAcademicYear,
            faculty = selectedFaculty,
            campus = selectedCampus,
            mbti = selectedMBTI,
            bio = bio,
            imageData = avatarImageData,
            freePeriods = draftFreePeriods,
            notificationSettings = NotificationSettings(notifyAllPosts, notifySameDayFreePeriod, notifyGuerrillaIfFree)
        )
    }

    IOSScreen(
        "",
        trailing = {
            BarIconButton("gearshape", p.textSecondary) { navigator?.push { AccountDeletionView() } }
        }
    ) {
        Column(Modifier.fillMaxSize().imePadding()) {
            // Progress
            Column(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                T("初期設定", IOSFont.CAPTION, p.textSecondary, weight = FontWeight.SemiBold)
                Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OnboardingStep.entries.forEach { s ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(4.dp)
                                .iosShadow(p.shadow.copy(alpha = p.shadow.alpha * 0.2f), 2.dp, 1.dp, 1.dp, RoundedCornerShape(50))
                                .background(if (s.ordinal <= step.ordinal) Neu.accent else p.baseDark, RoundedCornerShape(50))
                        )
                    }
                }
                T("ステップ ${step.displayIndex} / ${OnboardingStep.entries.size}", IOSFont.CAPTION2, p.textSecondary)
            }

            AnimatedContent(
                step,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
                modifier = Modifier.weight(1f),
                label = "step"
            ) { current ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    when (current) {
                        OnboardingStep.WELCOME -> Column(
                            Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            SFIcon("graduationcap.fill", 56f, Neu.accent)
                            T("空きコマッチングへ\nようこそ", IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold, align = TextAlign.Center)
                            T("はじめにプロフィールと空きコマを設定します。\n1〜2分で完了できます。", IOSFont.BODY, p.textSecondary, align = TextAlign.Center)
                        }

                        OnboardingStep.NICKNAME -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("ニックネーム", "アプリ内で表示される名前です")
                            NeumorphicTextField("例：あきこ", nickname, { nickname = it })
                        }

                        OnboardingStep.AVATAR -> Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            NeumorphicSectionHeader("プロフィール画像", "写真を選ぶか、あとから設定できます", Modifier.fillMaxWidth())
                            UserAvatarView(null, if (nickname.isEmpty()) "?" else nickname, 120.dp, imageBytes = avatarImageData)
                            Box(
                                Modifier
                                    .neumorphicConcave(12.dp, isActive = false)
                                    .iosClickable {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                IconLabel("写真を選ぶ", "photo.on.rectangle.angled", IOSFont.SUBHEADLINE, Neu.accent, weight = FontWeight.Medium)
                            }
                            if (avatarImageData != null) {
                                T("写真をやり直す", IOSFont.CAPTION, p.textSecondary, modifier = Modifier.iosClickable { avatarImageData = null })
                            }
                        }

                        OnboardingStep.ACADEMIC_YEAR -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("学年", "現在の学年を選択してください")
                            SelectionGrid(AcademicYear.entries, 2, { it.rawValue }, selectedAcademicYear, 16) { selectedAcademicYear = it }
                        }

                        OnboardingStep.CAMPUS -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("キャンパス", "所属キャンパスを選択してください")
                            Campus.entries.forEach { campus ->
                                val isSel = selectedCampus == campus
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .neumorphicConcave(12.dp, isActive = isSel)
                                        .iosClickable { selectedCampus = campus }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    T(campus.rawValue, IOSFont.BODY, p.textPrimary, modifier = Modifier.weight(1f))
                                    if (isSel) SFIcon("checkmark", 17f, Neu.accent)
                                }
                            }
                        }

                        OnboardingStep.FACULTY -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("学部", "所属学部を選択してください")
                            FacultyPicker(selectedFaculty) { selectedFaculty = it }
                        }

                        OnboardingStep.MBTI -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("MBTI", "16タイプを選択（任意）")
                            SelectionGrid(MBTI.entries, 3, { it.rawValue }, selectedMBTI, 14) { selectedMBTI = it }
                        }

                        OnboardingStep.BIO -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("自己紹介", "任意ですが、マッチングのきっかけになります")
                            NeumorphicTextField("例：カフェ巡りが好きです", bio, { bio = it }, vertical = true, lineLimit = 3..6)
                        }

                        OnboardingStep.TIMETABLE -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            NeumorphicSectionHeader("空きコマ", "マッチングしたい時間を登録します")
                            Box(Modifier.neumorphicConvex(20.dp, 0.dp).padding(16.dp)) {
                                TimetableGrid(draftFreePeriods) { weekday, period ->
                                    val slot = FreePeriod(weekday, period)
                                    draftFreePeriods = if (draftFreePeriods.contains(slot)) draftFreePeriods - slot else draftFreePeriods + slot
                                }
                            }
                        }

                        OnboardingStep.NOTIFICATION -> Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            NeumorphicSectionHeader("通知設定", "新しい募集があった際のお知らせ設定です\n（後から変更できます）")
                            Column(
                                Modifier.neumorphicConvex(16.dp, 0.dp).padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                IOSToggle(notifySameDayFreePeriod, { notifySameDayFreePeriod = it }) {
                                    ToggleTitleSubtitle("自分の空きコマの募集", "今日のあなたの空きコマと同じ募集があったら通知します")
                                }
                                IOSToggle(notifyGuerrillaIfFree, { notifyGuerrillaIfFree = it }) {
                                    ToggleTitleSubtitle("ゲリラ募集", "ゲリラ募集があった際に通知します")
                                }
                                IOSToggle(notifyAllPosts, { notifyAllPosts = it }) {
                                    ToggleTitleSubtitle("すべての募集", "どんな募集でも追加されたらすべて通知します")
                                }
                            }
                        }
                    }
                }
            }

            // Buttons
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step != OnboardingStep.WELCOME) {
                    Box(
                        Modifier
                            .weight(1f)
                            .neumorphicConcave(14.dp, isActive = false)
                            .iosClickable { goBack() }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        T("戻る", IOSFont.BODY, p.textSecondary, weight = FontWeight.Medium)
                    }
                }
                Box(Modifier.weight(1f)) {
                    when (step) {
                        OnboardingStep.WELCOME -> NeumorphicButton("はじめる", systemImage = "arrow.right") { goNext() }
                        OnboardingStep.NOTIFICATION -> NeumorphicButton("設定を完了", systemImage = "checkmark.circle.fill", isDisabled = !canFinish) { finish() }
                        else -> NeumorphicButton("次へ", systemImage = "arrow.right", isDisabled = !canGoNext) { goNext() }
                    }
                }
            }
        }
    }
}

/** LazyVGrid 風の選択グリッド（学年・MBTI） */
@Composable
fun <T> SelectionGrid(
    items: List<T>,
    columns: Int,
    label: (T) -> String,
    selected: T?,
    verticalPadding: Int,
    tintSelectedText: Boolean = true,
    onSelect: (T) -> Unit
) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { item ->
                    val isSel = selected == item
                    Box(
                        Modifier
                            .weight(1f)
                            .neumorphicConcave(12.dp, isActive = isSel)
                            .iosClickable { onSelect(item) }
                            .padding(vertical = verticalPadding.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        T(label(item), IOSFont.BODY, if (isSel && tintSelectedText) Neu.accent else p.textPrimary, weight = FontWeight.Medium)
                    }
                }
                repeat(columns - rowItems.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
