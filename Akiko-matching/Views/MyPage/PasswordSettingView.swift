import SwiftUI
import FirebaseAuth

struct PasswordSettingView: View {
    @State private var newPassword = ""
    @State private var confirmPassword = ""
    @State private var isLoading = false
    @State private var errorMessage: String?
    @State private var showSuccessAlert = false
    @Environment(\.dismiss) private var dismiss
    
    var body: some View {
        VStack(spacing: 24) {
            VStack(spacing: 16) {
                SecureField("新しいパスワード (6文字以上)", text: $newPassword)
                    .padding(14)
                    .neumorphicConcave(cornerRadius: 12)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                
                SecureField("新しいパスワード（確認用）", text: $confirmPassword)
                    .padding(14)
                    .neumorphicConcave(cornerRadius: 12)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
            }
            .padding(.horizontal, 24)
            .padding(.top, 24)
            
            if isLoading {
                ProgressView()
            } else {
                NeumorphicButton(
                    title: "パスワードを変更",
                    isDisabled: newPassword.isEmpty || confirmPassword.isEmpty
                ) {
                    updatePassword()
                }
                .padding(.horizontal, 24)
            }
            
            if let error = errorMessage {
                Text(error)
                    .font(.caption)
                    .foregroundStyle(.red)
                    .padding(.horizontal, 24)
            }
            
            Spacer()
        }
        .neumorphicScreen()
        .navigationTitle("パスワード変更")
        .navigationBarTitleDisplayMode(.inline)
        .alert("変更完了", isPresented: $showSuccessAlert) {
            Button("OK", role: .cancel) {
                dismiss()
            }
        } message: {
            Text("パスワードを変更しました。")
        }
    }
    
    private func updatePassword() {
        guard newPassword == confirmPassword else {
            errorMessage = "パスワードが一致しません。"
            return
        }
        guard newPassword.count >= 6 else {
            errorMessage = "パスワードは6文字以上で入力してください。"
            return
        }
        
        guard let user = Auth.auth().currentUser else {
            errorMessage = "ログイン情報が見つかりません。"
            return
        }
        
        isLoading = true
        errorMessage = nil
        
        user.updatePassword(to: newPassword) { error in
            isLoading = false
            if let error = error as NSError? {
                if error.code == AuthErrorCode.requiresRecentLogin.rawValue {
                    errorMessage = "セキュリティ保護のため、一度ログアウトして再度ログインしてからお試しください。"
                } else {
                    errorMessage = error.localizedDescription
                }
            } else {
                showSuccessAlert = true
            }
        }
    }
}

#Preview {
    NavigationStack {
        PasswordSettingView()
    }
}
