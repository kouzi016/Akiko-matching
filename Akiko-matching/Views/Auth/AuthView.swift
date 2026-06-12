import SwiftUI

enum AuthState {
    case welcome
    case selection
    case login
    case signup
}

struct AuthView: View {
    @State private var authState: AuthState = .welcome
    @State private var isShowingLogin = false // For LoginView/SignUpView backward compatibility binding
    
    var body: some View {
        Group {
            switch authState {
            case .welcome:
                WelcomeView(authState: $authState)
            case .selection:
                AuthSelectionView(authState: $authState)
            case .login:
                LoginView(isShowingLogin: Binding(
                    get: { true },
                    set: { isLogin in
                        authState = isLogin ? .login : .signup
                    }
                ))
            case .signup:
                SignUpView(isShowingLogin: Binding(
                    get: { false },
                    set: { isLogin in
                        authState = isLogin ? .login : .signup
                    }
                ))
            }
        }
        .animation(.easeInOut(duration: 0.3), value: authState)
    }
}

// MARK: - Welcome View

struct WelcomeView: View {
    @Binding var authState: AuthState
    
    var body: some View {
        VStack(spacing: 32) {
            Spacer()
            
            Image(systemName: "calendar.badge.clock")
                .font(.system(size: 80))
                .foregroundStyle(NeumorphicTheme.accent)
                .padding(.bottom, 16)
            
            Text("空きコマッチングへ\nようこそ！")
                .font(.largeTitle.bold())
                .multilineTextAlignment(.center)
                .foregroundStyle(NeumorphicTheme.textPrimary)
                .lineSpacing(8)
            
            Text("同じ空きコマの友達を見つけて\n充実したキャンパスライフを送りましょう")
                .font(.body)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 32)
            
            Spacer()
            
            NeumorphicButton(title: "始める", isDisabled: false) {
                withAnimation {
                    authState = .selection
                }
            }
            .padding(.horizontal, 32)
            .padding(.bottom, 40)
        }
        .neumorphicScreen()
    }
}

// MARK: - Auth Selection View

struct AuthSelectionView: View {
    @Binding var authState: AuthState
    
    var body: some View {
        VStack(spacing: 32) {
            Spacer()
            
            Text("どちらで始めますか？")
                .font(.title2.bold())
                .foregroundStyle(NeumorphicTheme.textPrimary)
            
            VStack(spacing: 20) {
                NeumorphicButton(title: "アカウントを新しく作成", isDisabled: false) {
                    withAnimation {
                        authState = .signup
                    }
                }
                
                Button(action: {
                    withAnimation {
                        authState = .login
                    }
                }) {
                    Text("既にアカウントをお持ちの方（ログイン）")
                        .font(.body.weight(.medium))
                        .foregroundStyle(NeumorphicTheme.accent)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 16)
                        .neumorphicConvex(cornerRadius: 14)
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 32)
            
            Spacer()
        }
        .neumorphicScreen()
    }
}

#Preview {
    AuthView()
}
