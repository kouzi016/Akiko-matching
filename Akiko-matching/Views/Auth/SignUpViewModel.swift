import Foundation
import Combine
import FirebaseAuth

@MainActor
class SignUpViewModel: ObservableObject {
    static let universityEmailDomain = "@hiroshima-u.ac.jp"

    @Published var email = ""
    @Published var password = ""
    @Published var errorMessage: String?
    @Published var showError = false
    @Published var isSignUpSuccessful = false
    @Published var isLoading = false

    var normalizedEmail: String {
        email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
    }

    var isUniversityEmail: Bool {
        normalizedEmail.hasSuffix(Self.universityEmailDomain)
    }
    
    func signUp(allowAnyDomain: Bool = false) {
        let normalizedEmail = self.normalizedEmail
        
        guard allowAnyDomain || isUniversityEmail else {
            errorMessage = "広島大学のメールアドレス（\(Self.universityEmailDomain)）で登録してください"
            showError = true
            return
        }
        
        // パスワードの入力チェック (Firebaseのデフォルト要件は6文字以上)
        guard password.count >= 6 else {
            errorMessage = "パスワードは6文字以上で入力してください"
            showError = true
            return
        }
        
        isLoading = true
        
        Auth.auth().createUser(withEmail: normalizedEmail, password: password) { [weak self] authResult, error in
            guard let self = self else { return }
            self.isLoading = false
            
            if let error = error {
                self.errorMessage = error.localizedDescription
                self.showError = true
                return
            }
            
            // 確認メールを送信
            authResult?.user.sendEmailVerification { error in
                if let error = error {
                    self.errorMessage = "確認メールの送信に失敗しました: \(error.localizedDescription)"
                    self.showError = true
                    return
                }
                
                // 登録・メール送信成功時
                self.isSignUpSuccessful = true
            }
        }
    }
}
