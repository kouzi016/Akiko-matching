import SwiftUI
import FirebaseAuth

struct EmailVerificationView: View {
    @Binding var isEmailVerified: Bool
    
    @State private var isChecking = false
    @State private var errorMessage: String?
    @State private var showError = false
    @State private var alertTitle = "お知らせ"
    
    var body: some View {
        NavigationStack {
            VStack(spacing: 30) {
                Image(systemName: "envelope.badge.fill")
                    .font(.system(size: 80))
                    .foregroundStyle(NeumorphicTheme.accent)
                
                VStack(spacing: 12) {
                    Text("確認メールを送信しました")
                        .font(.title2.bold())
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                    
                    Text("ご登録いただいたメールアドレスに確認用リンクを送信しました。\nメールを開き、リンクをタップして認証を完了してください。")
                        .font(.body)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal)
                }
                
                VStack(spacing: 16) {
                    NeumorphicButton(
                        title: "認証を完了したか確認",
                        systemImage: "arrow.clockwise",
                        isProminent: true,
                        isDisabled: isChecking
                    ) {
                        checkVerification()
                    }
                    
                    NeumorphicButton(
                        title: "確認メールを再送信",
                        systemImage: "paperplane",
                        isProminent: false,
                        isDisabled: isChecking
                    ) {
                        resendEmail()
                    }
                    
                    Button(action: signOut) {
                        Text("別のアカウントで登録し直す")
                            .font(.callout)
                            .foregroundStyle(.red)
                            .padding(.top, 8)
                    }
                }
                .padding(.horizontal, 24)
                .padding(.top, 20)
                
                Spacer()
            }
            .padding(.top, 60)
            .neumorphicScreen()
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink(destination: AccountDeletionView()) {
                        Image(systemName: "gearshape")
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                }
            }
            .alert(alertTitle, isPresented: $showError) {
                Button("OK", role: .cancel) { }
            } message: {
                Text(errorMessage ?? "エラーが発生しました")
            }
            .onAppear {
                checkVerificationSilently()
            }
        }
    }
    
    private func signOut() {
        do {
            try Auth.auth().signOut()
            // ContentViewの addStateDidChangeListener が検知して自動で SignUpView に戻ります
        } catch {
            alertTitle = "エラー"
            errorMessage = "ログアウトに失敗しました: \(error.localizedDescription)"
            showError = true
        }
    }
    
    private func checkVerification() {
        isChecking = true
        Auth.auth().currentUser?.reload { error in
            isChecking = false
            if let error = error {
                alertTitle = "エラー"
                errorMessage = error.localizedDescription
                showError = true
                return
            }
            
            if Auth.auth().currentUser?.isEmailVerified == true {
                Auth.auth().currentUser?.getIDTokenForcingRefresh(true) { _, _ in
                    isEmailVerified = true
                }
            } else {
                alertTitle = "未完了"
                errorMessage = "まだ認証が完了していません。メール内のリンクをタップしてください。"
                showError = true
            }
        }
    }
    
    private func checkVerificationSilently() {
        Auth.auth().currentUser?.reload { _ in
            if Auth.auth().currentUser?.isEmailVerified == true {
                Auth.auth().currentUser?.getIDTokenForcingRefresh(true) { _, _ in
                    isEmailVerified = true
                }
            }
        }
    }
    
    private func resendEmail() {
        isChecking = true
        Auth.auth().currentUser?.sendEmailVerification { error in
            isChecking = false
            if let error = error {
                alertTitle = "エラー"
                errorMessage = error.localizedDescription
                showError = true
            } else {
                alertTitle = "送信完了"
                errorMessage = "確認メールを再送信しました。迷惑メールフォルダもご確認ください。"
                showError = true
            }
        }
    }
}

#Preview {
    EmailVerificationView(isEmailVerified: .constant(false))
}
