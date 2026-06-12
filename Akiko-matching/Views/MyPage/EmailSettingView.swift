import SwiftUI
import FirebaseAuth

struct EmailSettingView: View {
    @State private var newEmail: String = ""
    @State private var isLoading: Bool = false
    @State private var errorMessage: String?
    @State private var showSuccessAlert: Bool = false
    
    private let currentEmail = Auth.auth().currentUser?.email ?? "未設定"
    
    var body: some View {
        VStack(alignment: .leading, spacing: 24) {
            VStack(alignment: .leading, spacing: 8) {
                Text("現在のメールアドレス")
                    .font(.subheadline)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                Text(currentEmail)
                    .font(.body)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
            }
            .padding(.horizontal, 24)
            .padding(.top, 24)
            
            VStack(spacing: 16) {
                NeumorphicTextField(placeholder: "新しいメールアドレス", text: $newEmail)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            }
            .padding(.horizontal, 24)
            
            if isLoading {
                ProgressView()
                    .frame(maxWidth: .infinity)
            } else {
                NeumorphicButton(title: "変更確認メールを送信", isDisabled: newEmail.isEmpty) {
                    updateEmail()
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
        .navigationTitle("メールアドレス変更")
        .navigationBarTitleDisplayMode(.inline)
        .alert("メールを送信しました", isPresented: $showSuccessAlert) {
            Button("OK", role: .cancel) {
                newEmail = ""
            }
        } message: {
            Text("新しいメールアドレス宛に確認メールを送信しました。メール内のリンクをクリックして変更を完了してください。")
        }
    }
    
    private func updateEmail() {
        // guard newEmail.hasSuffix("@hiroshima-u.ac.jp") else {
        //     errorMessage = "広島大学のメールアドレスのみ登録可能です。"
        //     return
        // }
        
        guard let user = Auth.auth().currentUser else {
            errorMessage = "ログイン情報が見つかりません。"
            return
        }
        
        isLoading = true
        errorMessage = nil
        
        user.sendEmailVerification(beforeUpdatingEmail: newEmail) { error in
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
        EmailSettingView()
    }
}
