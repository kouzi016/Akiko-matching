import PhotosUI
import SwiftUI
import UIKit

struct ProfileView: View {
    @Environment(AppStore.self) private var store

    @State private var isEditing = false
    @State private var draftNickname = ""
    @State private var draftFaculty: Faculty?
    @State private var draftAcademicYear: AcademicYear?
    @State private var draftCampus: Campus?
    @State private var draftMBTI: MBTI?
    @State private var draftBio = ""
    @State private var draftIsFreePeriodsPublic = false
    @State private var selectedPhoto: PhotosPickerItem?
    @State private var draftImageData: Data?
    @State private var didSave = false

    var body: some View {
        ScrollView {
            VStack(spacing: 24) {
                avatarSection

                if isEditing {
                    editForm
                } else {
                    displaySections
                }

                statsCard

                if isEditing {
                    NeumorphicButton(title: "保存する", systemImage: "checkmark.circle.fill", action: save)
                } else {
                    NeumorphicButton(title: "プロフィールを編集", systemImage: "pencil", isProminent: false) {
                        startEditing()
                    }
                    
                    blockListLink
                }
            }
            .padding(20)
        }
        .neumorphicScreen()
        .navigationTitle("プロフィール")
        .navigationBarTitleDisplayMode(.inline)
        .toolbarColorScheme(.light, for: .navigationBar)
        .toolbar {
            if isEditing {
                ToolbarItem(placement: .cancellationAction) {
                    Button("キャンセル") {
                        isEditing = false
                        draftImageData = nil
                    }
                    .foregroundStyle(NeumorphicTheme.accent)
                }
            }
        }
        .onChange(of: selectedPhoto) { _, item in
            Task {
                if let data = try? await item?.loadTransferable(type: Data.self) {
                    draftImageData = data
                }
            }
        }
        .alert("保存しました", isPresented: $didSave) {
            Button("OK") { isEditing = false }
        }
        .onAppear {
            loadDraft(from: store.profile)
        }
    }
    
    private var blockListLink: some View {
        NavigationLink(destination: BlockListView()) {
            HStack {
                Image(systemName: "person.crop.circle.badge.xmark")
                Text("ブロックリストの管理")
            }
            .font(.subheadline)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity)
            .background(NeumorphicTheme.base)
            .foregroundColor(NeumorphicTheme.textSecondary)
            .clipShape(RoundedRectangle(cornerRadius: 12))
            .shadow(color: NeumorphicTheme.highlight, radius: 4, x: -2, y: -2)
            .shadow(color: NeumorphicTheme.shadow, radius: 4, x: 2, y: 2)
        }
    }

    // MARK: - アバター

    private var avatarSection: some View {
        VStack(spacing: 12) {
            ZStack {
                if isEditing, let draftImageData, let uiImage = UIImage(data: draftImageData) {
                    Image(uiImage: uiImage)
                        .resizable()
                        .scaledToFill()
                        .frame(width: 110, height: 110)
                        .clipShape(Circle())
                        .overlay { avatarRing }
                } else {
                    ProfileAvatarView(size: 110, nickname: draftNickname)
                        .overlay { avatarRing }
                }
            }

            if isEditing {
                PhotosPicker(selection: $selectedPhoto, matching: .images) {
                    Label("プロフィール画像を選ぶ", systemImage: "photo.on.rectangle.angled")
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(NeumorphicTheme.accent)
                }

                if store.profile.profileImageFilename != nil || draftImageData != nil {
                    Button("画像を削除") {
                        draftImageData = nil
                        selectedPhoto = nil
                        store.removeProfileImage()
                    }
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                }
            }

            Text(displayNickname)
                .font(.title2.weight(.semibold))
                .foregroundStyle(NeumorphicTheme.textPrimary)

            Text(displayDepartment)
                .font(.subheadline)
                .foregroundStyle(NeumorphicTheme.textSecondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
    }

    private var avatarRing: some View {
        Circle()
            .stroke(NeumorphicTheme.base, lineWidth: 4)
            .shadow(color: NeumorphicTheme.highlight, radius: 6, x: -4, y: -4)
            .shadow(color: NeumorphicTheme.shadow, radius: 6, x: 4, y: 4)
    }

    // MARK: - 表示
    
    private var displayCard: some View {
        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 16) {
            profileBadge(icon: "building.columns.fill", label: "学部", value: displayDepartment)
            profileBadge(icon: "map.fill", label: "キャンパス", value: displayCampus)
            profileBadge(icon: "brain.head.profile", label: "MBTI", value: displayMBTI)
            
            if !store.profile.bio.isEmpty {
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        Image(systemName: "text.quote")
                            .foregroundStyle(NeumorphicTheme.accent)
                        Text("自己紹介")
                            .font(.caption2)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                    Text(displayBio)
                        .font(.subheadline)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(16)
                .neumorphicConvex(cornerRadius: 16)
                // Gridの中で2列をぶち抜くために gridCellColumns を使いたいが、LazyVGridのiOS14+標準では難しいので
                // VStackか、別の形で配置する方がいい。
                // したがって、自己紹介だけ別枠にする。
            }
        }
    }
    
    // Gridの制約を避けるため、一旦 displayCard を複数セクションに分ける。
    @ViewBuilder
    private var displaySections: some View {
        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 16) {
            profileBadge(icon: "building.columns.fill", label: "学部", value: displayDepartment)
            profileBadge(icon: "graduationcap.fill", label: "学年", value: displayAcademicYear)
            profileBadge(icon: "map.fill", label: "キャンパス", value: displayCampus)
            profileBadge(icon: "brain.head.profile", label: "MBTI", value: displayMBTI)
        }
        
        if !store.profile.bio.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Image(systemName: "text.quote")
                        .foregroundStyle(NeumorphicTheme.accent)
                    Text("自己紹介")
                        .font(.caption2)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }
                Text(displayBio)
                    .font(.body)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            .padding(20)
            .neumorphicConvex(cornerRadius: 16)
        }
    }
    
    private func profileBadge(icon: String, label: String, value: String) -> some View {
        VStack(spacing: 8) {
            Image(systemName: icon)
                .font(.title2)
                .foregroundStyle(NeumorphicTheme.accent)
            
            Text(label)
                .font(.caption2)
                .foregroundStyle(NeumorphicTheme.textSecondary)
            
            Text(value)
                .font(.subheadline.bold())
                .foregroundStyle(NeumorphicTheme.textPrimary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 16)
        .padding(.horizontal, 8)
        .neumorphicConvex(cornerRadius: 16)
    }

    // MARK: - 編集

    private var editForm: some View {
        VStack(alignment: .leading, spacing: 16) {
            NeumorphicSectionHeader(title: "プロフィール編集", subtitle: "この端末にのみ保存されます")

            fieldLabel("ニックネーム")
            NeumorphicTextField(placeholder: "ニックネーム", text: $draftNickname)

            fieldLabel("学部")
            FacultyPicker(selection: $draftFaculty)
            
            fieldLabel("学年")
            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                ForEach(AcademicYear.allCases) { year in
                    Button(action: { draftAcademicYear = year }) {
                        Text(year.rawValue)
                            .font(.body.weight(.medium))
                            .padding(.vertical, 14)
                            .frame(maxWidth: .infinity)
                            .neumorphicConcave(cornerRadius: 12, isActive: draftAcademicYear == year)
                    }
                    .buttonStyle(.plain)
                }
            }

            fieldLabel("キャンパス")
            HStack {
                ForEach(Campus.allCases) { campus in
                    Button(action: { draftCampus = campus }) {
                        Text(campus.rawValue)
                            .font(.caption)
                            .padding(.vertical, 8)
                            .frame(maxWidth: .infinity)
                            .neumorphicConcave(cornerRadius: 12, isActive: draftCampus == campus)
                    }
                    .buttonStyle(.plain)
                }
            }

            fieldLabel("MBTI")
            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                ForEach(MBTI.allCases) { mbti in
                    Button(action: { draftMBTI = mbti }) {
                        Text(mbti.rawValue)
                            .font(.body.weight(.medium))
                            .padding(.vertical, 14)
                            .frame(maxWidth: .infinity)
                            .neumorphicConcave(cornerRadius: 12, isActive: draftMBTI == mbti)
                    }
                    .buttonStyle(.plain)
                }
            }

            fieldLabel("自己紹介")
            NeumorphicTextField(
                placeholder: "自己紹介を入力",
                text: $draftBio,
                axis: .vertical,
                lineLimit: 3...8
            )
            
            fieldLabel("公開設定")
            Toggle("自分の空きコマを他の人に公開する", isOn: $draftIsFreePeriodsPublic)
                .font(.subheadline)
                .foregroundStyle(NeumorphicTheme.textPrimary)
                .tint(NeumorphicTheme.accent)
                .padding(.vertical, 8)
        }
        .padding(20)
        .neumorphicConvex(cornerRadius: 20, padding: 0)
    }

    private func fieldLabel(_ text: String) -> some View {
        Text(text)
            .font(.caption)
            .foregroundStyle(NeumorphicTheme.textSecondary)
    }

    // MARK: - 統計

    private var statsCard: some View {
        HStack(spacing: 0) {
            statItem(value: "\(store.freePeriods.count)", label: "空きコマ")
            Divider().frame(height: 40)
            statItem(value: "\(store.visibleChatThreads(filter: .openChat).count)", label: "空きコマチャット")
            Divider().frame(height: 40)
            statItem(value: "\(store.visibleChatThreads(filter: .event).count)", label: "募集チャット")
        }
        .padding(.vertical, 16)
        .neumorphicConvex(cornerRadius: 16, padding: 0)
    }

    private func statItem(value: String, label: String) -> some View {
        VStack(spacing: 4) {
            Text(value)
                .font(.title2.weight(.bold))
                .foregroundStyle(NeumorphicTheme.accent)
            Text(label)
                .font(.caption)
                .foregroundStyle(NeumorphicTheme.textSecondary)
        }
        .frame(maxWidth: .infinity)
    }

    // MARK: - Helpers

    private var displayNickname: String {
        let n = (isEditing ? draftNickname : store.profile.nickname).trimmingCharacters(in: .whitespaces)
        return n.isEmpty ? "未設定" : n
    }

    private var displayDepartment: String {
        if isEditing {
            return draftFaculty?.rawValue ?? "学部未選択"
        }
        let d = store.profile.department.trimmingCharacters(in: .whitespaces)
        return d.isEmpty ? "学部未設定" : d
    }

    private var displayAcademicYear: String {
        if isEditing {
            return draftAcademicYear?.rawValue ?? "学年未選択"
        }
        return store.profile.academicYear?.rawValue ?? "学年未設定"
    }

    private var displayCampus: String {
        if isEditing {
            return draftCampus?.rawValue ?? "未選択"
        }
        return store.profile.campus?.rawValue ?? "未設定"
    }

    private var displayMBTI: String {
        if isEditing {
            return draftMBTI?.rawValue ?? "未選択"
        }
        return store.profile.mbti?.rawValue ?? "未設定"
    }

    private var displayBio: String {
        let b = (isEditing ? draftBio : store.profile.bio).trimmingCharacters(in: .whitespacesAndNewlines)
        return b.isEmpty ? "自己紹介がまだありません" : b
    }

    private func loadDraft(from profile: UserProfile) {
        draftNickname = profile.nickname
        draftFaculty = profile.faculty
        draftAcademicYear = profile.academicYear
        draftCampus = profile.campus
        draftMBTI = profile.mbti
        draftBio = profile.bio
        draftIsFreePeriodsPublic = profile.isFreePeriodsPublic ?? false
        draftImageData = nil
    }

    private func startEditing() {
        loadDraft(from: store.profile)
        isEditing = true
    }

    private func save() {
        store.profile.nickname = draftNickname.trimmingCharacters(in: .whitespaces)
        store.profile.department = draftFaculty?.rawValue ?? ""
        store.profile.academicYear = draftAcademicYear
        store.profile.campus = draftCampus
        store.profile.mbti = draftMBTI
        store.profile.bio = draftBio.trimmingCharacters(in: .whitespacesAndNewlines)
        store.profile.isFreePeriodsPublic = draftIsFreePeriodsPublic

        if let draftImageData {
            store.setProfileImage(data: draftImageData)
        }
        
        store.syncStatsToProfile() // 公開設定が変わった可能性があるため同期する

        didSave = true
    }
}

#Preview {
    NavigationStack {
        ProfileView()
    }
    .environment(AppStore())
}
