import SwiftUI

struct UserProfileSheet: View {
    let uid: String
    
    @State private var profile: UserProfile?
    @State private var isLoading = true
    @State private var errorMessage: String?
    
    @Environment(\.dismiss) private var dismiss
    @Environment(AppStore.self) private var store
    
    @State private var showBlockAlert = false
    @State private var showReportSheet = false
    @State private var showReportSuccess = false
    
    var body: some View {
        NavigationStack {
            VStack {
                if isLoading {
                    ProgressView()
                        .scaleEffect(1.5)
                } else if let errorMessage = errorMessage {
                    ContentUnavailableView(
                        "エラー",
                        systemImage: "exclamationmark.triangle",
                        description: Text(errorMessage)
                    )
                } else if let profile = profile {
                    ScrollView {
                        VStack(spacing: 24) {
                            UserAvatarView(imageFilename: profile.profileImageFilename, name: profile.nickname, size: 100)
                                .padding(.top, 24)
                            
                            VStack(spacing: 8) {
                                Text(profile.nickname)
                                    .font(.title2.bold())
                                    .foregroundStyle(NeumorphicTheme.textPrimary)
                            }
                            
                            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 16) {
                                profileBadge(icon: "building.columns.fill", label: "学部", value: profile.department)
                                if let academicYear = profile.academicYear {
                                    profileBadge(icon: "graduationcap.fill", label: "学年", value: academicYear.rawValue)
                                }
                                if let campus = profile.campus {
                                    profileBadge(icon: "map.fill", label: "キャンパス", value: campus.rawValue)
                                }
                                if let mbti = profile.mbti {
                                    profileBadge(icon: "brain.head.profile", label: "MBTI", value: mbti.rawValue)
                                }
                            }
                            .padding(.horizontal, 20)
                            
                            // Stats
                            if profile.freePeriodsCount != nil || profile.joinedChatsCount != nil {
                                HStack(spacing: 0) {
                                    if let freeCount = profile.freePeriodsCount {
                                        statItem(value: "\(freeCount)", label: "空きコマ")
                                    }
                                    if profile.freePeriodsCount != nil && profile.joinedChatsCount != nil {
                                        Divider().frame(height: 40)
                                    }
                                    if let chatCount = profile.joinedChatsCount {
                                        statItem(value: "\(chatCount)", label: "募集中")
                                    }
                                }
                                .padding(.vertical, 16)
                                .neumorphicConvex(cornerRadius: 16, padding: 0)
                                .padding(.horizontal, 20)
                            }
                            
                            if !profile.bio.isEmpty {
                                VStack(alignment: .leading, spacing: 8) {
                                    Text("ひとこと")
                                        .font(.caption.bold())
                                        .foregroundStyle(NeumorphicTheme.textSecondary)
                                    
                                    Text(profile.bio)
                                        .font(.body)
                                        .foregroundStyle(NeumorphicTheme.textPrimary)
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                }
                                .padding(20)
                                .neumorphicConvex(cornerRadius: 16)
                                .padding(.horizontal, 20)
                            }
                            
                            if let publicPeriods = profile.publicFreePeriods, !publicPeriods.isEmpty {
                                VStack(alignment: .leading, spacing: 12) {
                                    Text("公開中の空きコマ")
                                        .font(.caption.bold())
                                        .foregroundStyle(NeumorphicTheme.textSecondary)
                                    
                                    let periods = Set(publicPeriods.map { FreePeriod(weekday: $0.weekday, period: $0.period) })
                                    TimetableGrid(freePeriods: periods, isReadOnly: true)
                                }
                                .padding(20)
                                .neumorphicConvex(cornerRadius: 16)
                                .padding(.horizontal, 20)
                            }
                            
                            Spacer()
                        }
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(NeumorphicTheme.base.ignoresSafeArea())
            .navigationTitle("プロフィール")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    HStack(spacing: 14) {
                        Button {
                            showReportSheet = true
                        } label: {
                            Image(systemName: "flag.fill")
                                .foregroundStyle(.orange)
                        }

                        Button(role: .destructive) {
                            showBlockAlert = true
                        } label: {
                            Image(systemName: "hand.raised.fill")
                                .foregroundStyle(.red)
                        }
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("閉じる") { dismiss() }
                }
            }
            .sheet(isPresented: $showReportSheet) {
                ReportUserSheet(uid: uid) { reason, completion in
                    store.reportUser(id: uid, reason: reason) { error in
                        completion(error)
                        if error == nil {
                            showReportSheet = false
                            showReportSuccess = true
                        }
                    }
                }
            }
            .alert("ユーザーをブロック", isPresented: $showBlockAlert) {
                Button("キャンセル", role: .cancel) { }
                Button("ブロックする", role: .destructive) {
                    store.blockUser(id: uid)
                    dismiss()
                }
            } message: {
                Text("このユーザーの投稿が一覧に表示されなくなります。")
            }
            .alert("通報を送信しました", isPresented: $showReportSuccess) {
                Button("OK", role: .cancel) { }
            } message: {
                Text("運営が内容を確認します。")
            }
            .onAppear {
                fetchProfile()
            }
        }
    }
    
    private func fetchProfile() {
        UserService.shared.fetchProfile(uid: uid) { result in
            isLoading = false
            switch result {
            case .success(let p):
                self.profile = p
            case .failure(let error):
                self.errorMessage = error.localizedDescription
            }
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
}

private struct ReportUserSheet: View {
    let uid: String
    let onSubmit: (String, @escaping (Error?) -> Void) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var reason = ""
    @State private var isSubmitting = false
    @State private var errorMessage: String?

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 16) {
                Text("通報理由")
                    .font(.headline)
                    .foregroundStyle(NeumorphicTheme.textPrimary)

                TextEditor(text: $reason)
                    .frame(minHeight: 160)
                    .padding(10)
                    .background(NeumorphicTheme.surface)
                    .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .stroke(NeumorphicTheme.baseDark, lineWidth: 1)
                    )

                Text("迷惑行為、不適切な投稿、なりすましなど、運営に確認してほしい内容を書いてください。")
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)

                if let errorMessage {
                    Text(errorMessage)
                        .font(.caption)
                        .foregroundStyle(.red)
                }

                Spacer()
            }
            .padding(20)
            .neumorphicScreen()
            .navigationTitle("ユーザーを通報")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("キャンセル") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(isSubmitting ? "送信中..." : "送信") {
                        submit()
                    }
                    .disabled(reason.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || isSubmitting)
                }
            }
        }
    }

    private func submit() {
        isSubmitting = true
        errorMessage = nil
        onSubmit(reason) { error in
            isSubmitting = false
            if let error {
                errorMessage = error.localizedDescription
            }
        }
    }
}
