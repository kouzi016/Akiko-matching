import SwiftUI

struct LoginView: View {
    @StateObject private var viewModel = LoginViewModel()
    @Binding var isShowingLogin: Bool
    
    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                Text("ログイン")
                    .font(.largeTitle.bold())
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                    .padding(.top, 40)
                    .padding(.bottom, 20)
                
                VStack(spacing: 16) {
                    NeumorphicTextField(
                        placeholder: "メールアドレス",
                        text: $viewModel.email
                    )
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    
                    SecureField("パスワード", text: $viewModel.password)
                        .padding(14)
                        .neumorphicConcave(cornerRadius: 12)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                }
                .padding(.horizontal, 24)
                
                Spacer().frame(height: 16)
                
                if viewModel.isLoading {
                    ProgressView()
                        .progressViewStyle(CircularProgressViewStyle(tint: NeumorphicTheme.accent))
                        .scaleEffect(1.5)
                } else {
                    NeumorphicButton(
                        title: "ログイン",
                        isDisabled: viewModel.email.isEmpty || viewModel.password.isEmpty
                    ) {
                        viewModel.login()
                    }
                    .padding(.horizontal, 24)
                }
                
                Button(action: {
                    isShowingLogin = false
                }) {
                    Text("アカウントをお持ちでない方はこちら")
                        .font(.callout)
                        .foregroundStyle(NeumorphicTheme.accent)
                        .underline()
                }
                .padding(.top, 16)
                
                Spacer()
            }
            .neumorphicScreen()
            .alert("エラー", isPresented: $viewModel.showError) {
                Button("OK", role: .cancel) { }
            } message: {
                Text(viewModel.errorMessage ?? "不明なエラーが発生しました。")
            }
        }
    }
}

#Preview {
    LoginView(isShowingLogin: .constant(true))
}
