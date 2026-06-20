import Foundation
import Combine
import FirebaseAuth

@MainActor
class LoginViewModel: ObservableObject {
    @Published var email = ""
    @Published var password = ""
    @Published var errorMessage: String?
    @Published var showError = false
    @Published var isLoading = false
    
    func login() {
        let normalizedEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        
        guard !normalizedEmail.isEmpty, !password.isEmpty else {
            errorMessage = "メールアドレスとパスワードを入力してください"
            showError = true
            return
        }
        
        isLoading = true
        
        Auth.auth().signIn(withEmail: normalizedEmail, password: password) { [weak self] authResult, error in
            guard let self = self else { return }
            self.isLoading = false
            
            if let error = error {
                self.errorMessage = error.localizedDescription
                self.showError = true
                return
            }
            
            // ログイン成功時は ContentView の監視が反応し、
            // isEmailVerified が false の場合は自動的に EmailVerificationView へ飛びます
        }
    }
}
