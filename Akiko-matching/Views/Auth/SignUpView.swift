import SwiftUI

struct SignUpView: View {
    @StateObject private var viewModel = SignUpViewModel()
    @Environment(\.dismiss) private var dismiss
    @Binding var isShowingLogin: Bool
    
    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                Text("アカウント登録")
                    .font(.largeTitle.bold())
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                    .padding(.top, 40)
                    .padding(.bottom, 20)
                
                VStack(spacing: 16) {
                    // メールアドレス入力
                    NeumorphicTextField(
                        placeholder: "メールアドレス",
                        text: $viewModel.email
                    )
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()

                    HStack(spacing: 6) {
                        Image(systemName: viewModel.isUniversityEmail ? "checkmark.circle.fill" : "info.circle")
                            .foregroundStyle(viewModel.isUniversityEmail ? NeumorphicTheme.accent : NeumorphicTheme.textSecondary)
                        Text("広島大学メール（\(SignUpViewModel.universityEmailDomain)）で登録してください")
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                        Spacer()
                    }
                    
                    // パスワード入力
                    SecureField("パスワード (6文字以上)", text: $viewModel.password)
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
                        title: "登録 (Sign Up)",
                        isDisabled: viewModel.email.isEmpty || viewModel.password.isEmpty
                    ) {
                        viewModel.signUp()
                    }
                    .padding(.horizontal, 24)

                    Button {
                        viewModel.signUp(allowAnyDomain: true)
                    } label: {
                        Text("テスト用アカウント作成")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                            .padding(.top, 8)
                    }
                    .disabled(viewModel.email.isEmpty || viewModel.password.isEmpty)
                }
                
                Button(action: {
                    isShowingLogin = true
                }) {
                    Text("既にアカウントをお持ちの方はこちら")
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
    SignUpView(isShowingLogin: .constant(false))
}
