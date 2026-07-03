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
