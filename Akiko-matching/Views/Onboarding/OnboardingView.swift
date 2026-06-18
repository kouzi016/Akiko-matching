import PhotosUI
import SwiftUI
import UIKit

struct OnboardingView: View {
    @Environment(AppStore.self) private var store

    @State private var step: OnboardingStep = .welcome
    @State private var nickname = ""
    @State private var selectedAcademicYear: AcademicYear?
    @State private var selectedCampus: Campus?
    @State private var selectedFaculty: Faculty?
    @State private var selectedMBTI: MBTI?
    @State private var bio = ""
    @State private var selectedPhoto: PhotosPickerItem?
    @State private var avatarImageData: Data?
    @State private var draftFreePeriods: Set<FreePeriod> = []
    
    // Notifications
    @State private var notifyAllPosts: Bool = false
    @State private var notifySameDayFreePeriod: Bool = true
    @State private var notifyGuerrillaIfFree: Bool = true

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                progressHeader

                ScrollView {
                    VStack(spacing: 24) {
                        stepContent
                    }
                    .padding(24)
                }

                bottomButtons
            }
            .neumorphicScreen()
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink(destination: AccountDeletionView()) {
                        Image(systemName: "gearshape")
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                }
            }
            .onChange(of: selectedPhoto) { _, item in
                Task {
                    if let data = try? await item?.loadTransferable(type: Data.self) {
                        avatarImageData = data
                    }
                }
            }
        }
    }

    // MARK: - Progress

    private var progressHeader: some View {
        VStack(spacing: 12) {
            Text("初期設定")
                .font(.caption.weight(.semibold))
                .foregroundStyle(NeumorphicTheme.textSecondary)

            HStack(spacing: 6) {
                ForEach(OnboardingStep.settingSteps, id: \.self) { s in
                    Capsule()
                        .fill(s.rawValue <= step.rawValue ? NeumorphicTheme.accent : NeumorphicTheme.baseDark)
                        .frame(height: 4)
                        .shadow(color: NeumorphicTheme.shadow.opacity(0.2), radius: 2, x: 1, y: 1)
                }
            }
            .padding(.horizontal, 24)

            Text("ステップ \(step.displayIndex) / \(OnboardingStep.settingSteps.count)")
                .font(.caption2)
                .foregroundStyle(NeumorphicTheme.textSecondary)
        }
        .padding(.top, 16)
        .padding(.bottom, 8)
    }

    // MARK: - Steps

    @ViewBuilder
    private var stepContent: some View {
        switch step {
        case .welcome:
            welcomeStep
        case .nickname:
            nicknameStep
        case .avatar:
            avatarStep
        case .academicYear:
            academicYearStep
        case .campus:
            campusStep
        case .faculty:
            facultyStep
        case .mbti:
            mbtiStep
        case .bio:
            bioStep
        case .timetable:
            timetableStep
        case .notification:
            notificationStep
        }
    }

    private var welcomeStep: some View {
        VStack(spacing: 20) {
            Image(systemName: "graduationcap.fill")
                .font(.system(size: 56))
                .foregroundStyle(NeumorphicTheme.accent)

            Text("空きコマッチングへ\nようこそ")
                .font(.title2.weight(.bold))
                .foregroundStyle(NeumorphicTheme.textPrimary)
                .multilineTextAlignment(.center)

            Text("はじめにプロフィールと空きコマを設定します。\n1〜2分で完了できます。")
                .font(.body)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 32)
    }

    private var nicknameStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepTitle("ニックネーム", subtitle: "アプリ内で表示される名前です")

            NeumorphicTextField(placeholder: "例：あきこ", text: $nickname)
        }
    }

    private var avatarStep: some View {
        VStack(spacing: 20) {
            stepTitle("プロフィール画像", subtitle: "写真を選ぶか、あとから設定できます")

            ZStack {
                if let avatarImageData, let uiImage = UIImage(data: avatarImageData) {
                    Image(uiImage: uiImage)
                        .resizable()
                        .scaledToFill()
                        .frame(width: 120, height: 120)
                        .clipShape(Circle())
                } else {
                    UserAvatarView(imageFilename: nil, name: nickname.isEmpty ? "?" : nickname, size: 120)
                }
            }

            PhotosPicker(selection: $selectedPhoto, matching: .images) {
                Label("写真を選ぶ", systemImage: "photo.on.rectangle.angled")
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(NeumorphicTheme.accent)
                    .padding(.horizontal, 20)
                    .padding(.vertical, 12)
                    .neumorphicConcave(cornerRadius: 12, isActive: false)
            }

            if avatarImageData != nil {
                Button("写真をやり直す") {
                    avatarImageData = nil
                    selectedPhoto = nil
                }
                .font(.caption)
                .foregroundStyle(NeumorphicTheme.textSecondary)
            }
        }
    }
    
    private var academicYearStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepTitle("学年", subtitle: "現在の学年を選択してください")
            
            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                ForEach(AcademicYear.allCases) { year in
                    Button(action: { selectedAcademicYear = year }) {
                        Text(year.rawValue)
                            .font(.body.weight(.medium))
                            .padding(.vertical, 16)
                            .frame(maxWidth: .infinity)
                            .neumorphicConcave(cornerRadius: 12, isActive: selectedAcademicYear == year)
                            .foregroundStyle(selectedAcademicYear == year ? NeumorphicTheme.accent : NeumorphicTheme.textPrimary)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var campusStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepTitle("キャンパス", subtitle: "所属キャンパスを選択してください")

            ForEach(Campus.allCases) { campus in
                Button(action: { selectedCampus = campus }) {
                    HStack {
                        Text(campus.rawValue)
                        Spacer()
                        if selectedCampus == campus {
                            Image(systemName: "checkmark")
                                .foregroundStyle(NeumorphicTheme.accent)
                        }
                    }
                    .padding()
                    .neumorphicConcave(cornerRadius: 12, isActive: selectedCampus == campus)
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var facultyStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepTitle("学部", subtitle: "所属学部を選択してください")

            FacultyPicker(selection: $selectedFaculty)
        }
    }

    private var mbtiStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepTitle("MBTI", subtitle: "16タイプを選択（任意）")

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                ForEach(MBTI.allCases) { mbti in
                    Button(action: { selectedMBTI = mbti }) {
                        Text(mbti.rawValue)
                            .font(.body.weight(.medium))
                            .padding(.vertical, 14)
                            .frame(maxWidth: .infinity)
                            .neumorphicConcave(cornerRadius: 12, isActive: selectedMBTI == mbti)
                            .foregroundStyle(selectedMBTI == mbti ? NeumorphicTheme.accent : NeumorphicTheme.textPrimary)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    private var bioStep: some View {
        VStack(alignment: .leading, spacing: 16) {
            stepTitle("自己紹介", subtitle: "任意ですが、マッチングのきっかけになります")

            NeumorphicTextField(
                placeholder: "例：カフェ巡りが好きです",
                text: $bio,
                axis: .vertical,
                lineLimit: 3...6
            )
        }
    }

    private var timetableStep: some View {
        VStack(spacing: 16) {
            stepTitle("空きコマ", subtitle: "マッチングしたい時間を登録します")

            TimetableGrid(
                freePeriods: draftFreePeriods,
                onToggle: { weekday, period in
                    let slot = FreePeriod(weekday: weekday, period: period)
                    if draftFreePeriods.contains(slot) {
                        draftFreePeriods.remove(slot)
                    } else {
                        draftFreePeriods.insert(slot)
                    }
                }
            )
            .padding(16)
            .neumorphicConvex(cornerRadius: 20, padding: 0)
        }
    }

    private var notificationStep: some View {
        VStack(spacing: 24) {
            stepTitle("通知設定", subtitle: "新しい募集があった際のお知らせ設定です\n（後から変更できます）")
            
            VStack(spacing: 16) {
                Toggle(isOn: $notifySameDayFreePeriod) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("自分の空きコマの募集")
                            .font(.subheadline.weight(.semibold))
                        Text("今日のあなたの空きコマと同じ募集があったら通知します")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .tint(NeumorphicTheme.accent)
                
                Toggle(isOn: $notifyGuerrillaIfFree) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("ゲリラ募集")
                            .font(.subheadline.weight(.semibold))
                        Text("ゲリラ募集があった際に通知します")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .tint(NeumorphicTheme.accent)
                
                Toggle(isOn: $notifyAllPosts) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("すべての募集")
                            .font(.subheadline.weight(.semibold))
                        Text("どんな募集でも追加されたらすべて通知します")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                }
                .tint(NeumorphicTheme.accent)
            }
            .padding(20)
            .neumorphicConvex(cornerRadius: 16, padding: 0)
        }
    }

    private func stepTitle(_ title: String, subtitle: String) -> some View {
        NeumorphicSectionHeader(title: title, subtitle: subtitle)
    }

    // MARK: - Buttons

    private var bottomButtons: some View {
        HStack(spacing: 12) {
            if step != .welcome {
                Button("戻る") { goBack() }
                    .font(.body.weight(.medium))
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
                    .neumorphicConcave(cornerRadius: 14, isActive: false)
            }

            if step == .welcome {
                NeumorphicButton(title: "はじめる", systemImage: "arrow.right", action: goNext)
            } else if step == .notification {
                NeumorphicButton(
                    title: "設定を完了",
                    systemImage: "checkmark.circle.fill",
                    isDisabled: !canFinish,
                    action: finish
                )
            } else {
                NeumorphicButton(
                    title: "次へ",
                    systemImage: "arrow.right",
                    isDisabled: !canGoNext,
                    action: goNext
                )
            }
        }
        .padding(20)
    }

    // MARK: - Navigation

    private var canGoNext: Bool {
        switch step {
        case .nickname:
            return !nickname.trimmingCharacters(in: .whitespaces).isEmpty
        case .academicYear:
            return selectedAcademicYear != nil
        case .campus:
            return selectedCampus != nil
        case .faculty:
            return selectedFaculty != nil
        default:
            return true
        }
    }

    private var canFinish: Bool {
        !nickname.trimmingCharacters(in: .whitespaces).isEmpty && selectedCampus != nil && selectedFaculty != nil && selectedAcademicYear != nil
    }

    private func goNext() {
        guard let next = OnboardingStep(rawValue: step.rawValue + 1) else { return }
        withAnimation { step = next }
    }

    private func goBack() {
        guard let prev = OnboardingStep(rawValue: step.rawValue - 1) else { return }
        withAnimation { step = prev }
    }

    private func finish() {
        store.completeOnboarding(
            nickname: nickname,
            academicYear: selectedAcademicYear,
            faculty: selectedFaculty,
            campus: selectedCampus,
            mbti: selectedMBTI,
            bio: bio,
            imageData: avatarImageData,
            freePeriods: draftFreePeriods,
            notificationSettings: NotificationSettings(
                notifyAllPosts: notifyAllPosts,
                notifySameDayFreePeriod: notifySameDayFreePeriod,
                notifyGuerrillaIfFree: notifyGuerrillaIfFree
            )
        )
    }
}

// MARK: - Steps

private enum OnboardingStep: Int, CaseIterable, Hashable {
    case welcome = 0
    case nickname
    case avatar
    case academicYear
    case campus
    case faculty
    case mbti
    case bio
    case timetable
    case notification

    static var settingSteps: [OnboardingStep] {
        [.welcome, .nickname, .avatar, .academicYear, .campus, .faculty, .mbti, .bio, .timetable, .notification]
    }

    var displayIndex: Int {
        Self.settingSteps.firstIndex(of: self).map { $0 + 1 } ?? 1
    }
}

#Preview {
    OnboardingView()
        .environment(AppStore())
}
