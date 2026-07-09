import SwiftUI
import FirebaseAuth

struct SettingsView: View {
    var body: some View {
        ScrollView {
            VStack(spacing: 24) {
                
                // アプリ設定
                NavigationLink(destination: AppSettingsView()) {
                    SettingsRow(icon: "iphone", title: "アプリ設定", subtitle: "バージョンやテーマなど")
                }
                
                // 通知設定
                NavigationLink(destination: NotificationSettingsView()) {
                    SettingsRow(icon: "bell.fill", title: "通知設定", subtitle: "お知らせの条件を変更")
                }

                // ブロックリスト
                NavigationLink(destination: BlockListView()) {
                    SettingsRow(icon: "person.crop.circle.badge.xmark", title: "ブロックリスト", subtitle: "ブロックしたユーザーを管理")
                }

                // デモデータ
                NavigationLink(destination: DemoDataSettingsView()) {
                    SettingsRow(icon: "sparkles", title: "デモデータ", subtitle: "発表用の募集とチャットを準備")
                }
                
                // アカウント設定
                NavigationLink(destination: AccountSettingsView()) {
                    SettingsRow(icon: "person.crop.circle.fill", title: "アカウント設定", subtitle: "ログアウトや退会など")
                }
                
            }
            .padding(20)
        }
        .neumorphicScreen()
        .navigationTitle("設定")
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct SettingsRow: View {
    let icon: String
    let title: String
    let subtitle: String
    
    var body: some View {
        HStack(spacing: 16) {
            Image(systemName: icon)
                .font(.title2)
                .foregroundStyle(NeumorphicTheme.accent)
                .frame(width: 32)
            
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.headline)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
            }
            
            Spacer()
            
            Image(systemName: "chevron.right")
                .foregroundStyle(NeumorphicTheme.textSecondary)
        }
        .padding(16)
        .neumorphicConvex(cornerRadius: 16, padding: 0)
    }
}

struct AppSettingsView: View {
    @Environment(AppStore.self) private var store
    @AppStorage("isGuerrillaEffectEnabled") private var isGuerrillaEffectEnabled = true

    var body: some View {
        @Bindable var bindableStore = store

        ScrollView {
            VStack(spacing: 20) {
                VStack(alignment: .leading, spacing: 14) {
                    NeumorphicSectionHeader(
                        title: "テーマ",
                        subtitle: "アプリの表示モードを選べます"
                    )

                    Picker("テーマ", selection: $bindableStore.appAppearance) {
                        ForEach(AppAppearance.allCases) { appearance in
                            Text(appearance.rawValue).tag(appearance)
                        }
                    }
                    .pickerStyle(.segmented)
                }
                .padding(20)
                .neumorphicConvex(cornerRadius: 16, padding: 0)

                VStack(alignment: .leading, spacing: 14) {
                    NeumorphicSectionHeader(
                        title: "演出",
                        subtitle: "アプリ内の表示演出を選べます"
                    )

                    Toggle(isOn: $isGuerrillaEffectEnabled) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("ゲリラ確定演出")
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(NeumorphicTheme.textPrimary)
                            Text("ゲリラ募集を見つけた時の確定演出を表示します")
                                .font(.caption)
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                        }
                    }
                    .tint(NeumorphicTheme.accent)
                }
                .padding(20)
                .neumorphicConvex(cornerRadius: 16, padding: 0)

                VStack(spacing: 12) {
                    Image(systemName: "info.circle")
                        .font(.largeTitle)
                        .foregroundStyle(NeumorphicTheme.accent)
                    Text("空きコマッチング")
                        .font(.headline)
                    Text("バージョン 1.0.0")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                    Text("作成者：セブンシェイクシャックデリバリー保育園")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                        .multilineTextAlignment(.center)
                }
                .frame(maxWidth: .infinity)
                .padding(32)
                .neumorphicConvex(cornerRadius: 16, padding: 0)
            }
            .padding(20)
        }
        .neumorphicScreen()
        .navigationTitle("アプリ設定")
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct DemoDataSettingsView: View {
    @State private var isSeeding = false
    @State private var isDeleting = false
    @State private var statusMessage: String?
    @State private var errorMessage: String?
    @State private var showingDeleteAlert = false

    private var isWorking: Bool {
        isSeeding || isDeleting
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                VStack(alignment: .leading, spacing: 14) {
                    NeumorphicSectionHeader(
                        title: "現在のDBに投入",
                        subtitle: "募集、オープンチャット、チャット履歴、デモ用プロフィールを固定IDで作成します"
                    )

                    NeumorphicButton(
                        title: isSeeding ? "投入中..." : "デモデータを投入",
                        systemImage: "square.and.arrow.down",
                        isDisabled: isWorking
                    ) {
                        seedDemoData()
                    }

                    NeumorphicButton(
                        title: isDeleting ? "削除中..." : "デモデータを削除",
                        systemImage: "trash",
                        isProminent: false,
                        isDisabled: isWorking
                    ) {
                        showingDeleteAlert = true
                    }

                    if isWorking {
                        ProgressView()
                            .frame(maxWidth: .infinity)
                    }

                    if let statusMessage {
                        Text(statusMessage)
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }

                    if let errorMessage {
                        Text(errorMessage)
                            .font(.caption)
                            .foregroundStyle(.red)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
                .padding(20)
                .neumorphicConvex(cornerRadius: 16, padding: 0)
            }
            .padding(20)
        }
        .neumorphicScreen()
        .navigationTitle("デモデータ")
        .navigationBarTitleDisplayMode(.inline)
        .alert("デモデータを削除しますか？", isPresented: $showingDeleteAlert) {
            Button("キャンセル", role: .cancel) { }
            Button("削除する", role: .destructive) {
                deleteDemoData()
            }
        } message: {
            Text("固定IDで作成した発表用データを現在のDBから削除します。")
        }
    }

    private func seedDemoData() {
        isSeeding = true
        statusMessage = nil
        errorMessage = nil

        DemoDataSeeder.shared.seed { result in
            isSeeding = false

            switch result {
            case .success(let seedResult):
                statusMessage = "投入しました: 募集 \(seedResult.eventCount)件、チャット \(seedResult.chatThreadCount)件、プロフィール \(seedResult.profileCount)件"
                if let profileWarning = seedResult.profileWarning {
                    errorMessage = "プロフィール投入のみ失敗しました: \(profileWarning)"
                }
            case .failure(let error):
                errorMessage = error.localizedDescription
            }
        }
    }

    private func deleteDemoData() {
        isDeleting = true
        statusMessage = nil
        errorMessage = nil

        DemoDataSeeder.shared.deleteSeededData { result in
            isDeleting = false

            switch result {
            case .success(let deleteResult):
                statusMessage = "削除しました: 募集 \(deleteResult.eventCount)件、チャット \(deleteResult.chatThreadCount)件、プロフィール \(deleteResult.profileCount)件"
                if let profileWarning = deleteResult.profileWarning {
                    errorMessage = "プロフィール削除のみ失敗しました: \(profileWarning)"
                }
            case .failure(let error):
                errorMessage = error.localizedDescription
            }
        }
    }
}

struct NotificationSettingsView: View {
    @Environment(AppStore.self) private var store
    
    @State private var notifyAllPosts: Bool = false
    @State private var notifySameDayFreePeriod: Bool = true
    @State private var notifyGuerrillaIfFree: Bool = true
    
    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                VStack(spacing: 16) {
                    Toggle(isOn: Binding(get: { notifySameDayFreePeriod }, set: { val in
                        notifySameDayFreePeriod = val
                        saveSettings()
                    })) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("自分の空きコマの募集")
                                .font(.subheadline.weight(.semibold))
                            Text("今日のあなたの空きコマと同じ募集があったら通知します")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .tint(NeumorphicTheme.accent)
                    
                    Divider()
                    
                    Toggle(isOn: Binding(get: { notifyGuerrillaIfFree }, set: { val in
                        notifyGuerrillaIfFree = val
                        saveSettings()
                    })) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("ゲリラ募集")
                                .font(.subheadline.weight(.semibold))
                            Text("ゲリラ募集があった際に通知します")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .tint(NeumorphicTheme.accent)
                    
                    Divider()
                    
                    Toggle(isOn: Binding(get: { notifyAllPosts }, set: { val in
                        notifyAllPosts = val
                        saveSettings()
                    })) {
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
            .padding(20)
        }
        .neumorphicScreen()
        .navigationTitle("通知設定")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            let settings = store.profile.notificationSettings ?? NotificationSettings()
            notifyAllPosts = settings.notifyAllPosts
            notifySameDayFreePeriod = settings.notifySameDayFreePeriod
            notifyGuerrillaIfFree = settings.notifyGuerrillaIfFree
        }
    }
    
    private func saveSettings() {
        store.profile.notificationSettings = NotificationSettings(
            notifyAllPosts: notifyAllPosts,
            notifySameDayFreePeriod: notifySameDayFreePeriod,
            notifyGuerrillaIfFree: notifyGuerrillaIfFree
        )
    }
}

struct AccountSettingsView: View {
    @Environment(AppStore.self) private var store
    @State private var showingLogoutAlert = false
    
    var body: some View {
        ScrollView {
            VStack(spacing: 24) {
                // ログアウト
                Button(role: .destructive) {
                    showingLogoutAlert = true
                } label: {
                    HStack {
                        Spacer()
                        Text("ログアウト")
                            .font(.headline)
                        Spacer()
                    }
                    .padding(16)
                    .background(Color.red.opacity(0.1))
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                }
                
                // アカウント削除（既存のAccountDeletionViewへ）
                NavigationLink(destination: AccountDeletionView()) {
                    HStack {
                        Spacer()
                        Text("アカウントを削除する")
                            .font(.headline)
                            .foregroundStyle(.red)
                        Spacer()
                    }
                    .padding(16)
                    .background(Color.red.opacity(0.1))
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                }
            }
            .padding(20)
        }
        .neumorphicScreen()
        .navigationTitle("アカウント設定")
        .navigationBarTitleDisplayMode(.inline)
        .alert("ログアウト", isPresented: $showingLogoutAlert) {
            Button("キャンセル", role: .cancel) { }
            Button("ログアウト", role: .destructive) {
                logout()
            }
        } message: {
            Text("本当にログアウトしますか？")
        }
    }
    
    private func logout() {
        try? Auth.auth().signOut()
        store.reset()
        // AppDelegate / SceneDelegate レベルで状態をリセットするか、ContentView で判定させる
    }
}
