import SwiftUI
import FirebaseAuth

struct AccountDeletionView: View {
    @Environment(AppStore.self) private var store
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var showConfirmAlert = false
    
    var body: some View {
        VStack(spacing: 24) {
            Image(systemName: "exclamationmark.triangle.fill")
                .font(.system(size: 64))
                .foregroundStyle(.red)
                .padding(.top, 40)
            
            Text("アカウントを削除しますか？")
                .font(.title2.bold())
                .foregroundStyle(NeumorphicTheme.textPrimary)
            
            VStack(alignment: .leading, spacing: 12) {
                Text("・削除すると、プロフィール、登録した空きコマ、投稿した募集などのデータがすべて消去されます。")
                Text("・この操作は取り消すことができません。")
                Text("・再登録する場合も、以前のデータは引き継がれません。")
            }
            .font(.callout)
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(.horizontal, 24)
            
            Spacer()
            
            if isLoading {
                ProgressView()
            } else {
                Button {
                    showConfirmAlert = true
                } label: {
                    Text("アカウントを削除する")
                        .font(.headline)
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 16)
                        .background(
                            RoundedRectangle(cornerRadius: 14, style: .continuous)
                                .fill(Color.red)
                                .shadow(color: NeumorphicTheme.shadow, radius: 5, x: 2, y: 2)
                        )
                }
                .padding(.horizontal, 24)
                .padding(.bottom, 32)
            }
            
            if let error = errorMessage {
                Text(error)
                    .font(.caption)
                    .foregroundStyle(.red)
                    .padding(.horizontal, 24)
            }
        }
        .neumorphicScreen()
        .navigationTitle("アカウント削除")
        .navigationBarTitleDisplayMode(.inline)
        .alert("最終確認", isPresented: $showConfirmAlert) {
            Button("キャンセル", role: .cancel) { }
            Button("削除する", role: .destructive) {
                deleteAccount()
            }
        } message: {
            Text("本当にアカウントを削除してもよろしいですか？この操作は取り消せません。")
        }
    }
    
    private func deleteAccount() {
        guard let user = Auth.auth().currentUser else {
            errorMessage = "ログイン情報が見つかりません。"
            return
        }
        
        isLoading = true
        errorMessage = nil
        
        user.delete { error in
            isLoading = false
            if let error = error as NSError? {
                if error.code == AuthErrorCode.requiresRecentLogin.rawValue {
                    errorMessage = "セキュリティ保護のため、一度ログアウトして再度ログインしてからお試しください。"
                } else {
                    errorMessage = error.localizedDescription
                }
            } else {
                // 削除成功時、ローカルデータもクリアする
                store.reset()
                // ContentViewの監視により自動的にログイン画面へ戻る
            }
        }
    }
}

#Preview {
    NavigationStack {
        AccountDeletionView()
            .environment(AppStore())
    }
}
