import SwiftUI

struct PachinkoFlashView: View {
    @Binding var isShowing: Bool
    var hideForToday: (() -> Void)? = nil
    
    @State private var flashOpacity: Double = 0
    @State private var textScale: CGFloat = 0.1
    @State private var isAnimating = false
    @State private var rotationAngle: Double = -15
    @State private var flashColor: Color = .red
    
    var body: some View {
        ZStack {
            if isShowing {
                // 激しいフラッシュエフェクト
                ZStack {
                    RadialGradient(gradient: Gradient(colors: [flashColor, .yellow, .black]), center: .center, startRadius: 20, endRadius: 800)
                        .opacity(flashOpacity)
                        .ignoresSafeArea()
                    
                    // ストロボ効果
                    Color.white.opacity(isAnimating ? 0.8 : 0.0)
                        .ignoresSafeArea()
                }
                .allowsHitTesting(false)
                .onAppear {
                    triggerHaptics()
                    
                    // 激しいフラッシュ（点滅）
                    withAnimation(Animation.linear(duration: 0.05).repeatCount(40, autoreverses: true)) {
                        flashOpacity = 1.0
                    }
                    
                    // 文字の強烈な飛び出し
                    withAnimation(.spring(response: 0.25, dampingFraction: 0.3, blendDuration: 0)) {
                        textScale = 1.6
                    }
                    
                    // しばらくして消える
                    DispatchQueue.main.asyncAfter(deadline: .now() + 2.5) {
                        withAnimation(.easeOut(duration: 0.5)) {
                            flashOpacity = 0
                            isShowing = false
                        }
                    }
                }
                
                VStack(spacing: -10) {
                    Text("激アツ!!!")
                        .font(.system(size: 80, weight: .black, design: .default))
                        .italic()
                        .foregroundStyle(
                            LinearGradient(colors: [.yellow, .white, .yellow], startPoint: .top, endPoint: .bottom)
                        )
                        .shadow(color: .red, radius: 20, x: 0, y: 0)
                        .shadow(color: .orange, radius: 10, x: 0, y: 0)
                        .scaleEffect(textScale)
                        .rotationEffect(.degrees(rotationAngle))
                        .offset(x: isAnimating ? -15 : 15, y: isAnimating ? 15 : -15)
                    
                    Text("確定")
                        .font(.system(size: 110, weight: .black, design: .rounded))
                        .foregroundStyle(
                            LinearGradient(colors: [.red, .pink, .purple], startPoint: .topLeading, endPoint: .bottomTrailing)
                        )
                        .overlay(
                            Text("確定")
                                .font(.system(size: 110, weight: .black, design: .rounded))
                                .foregroundColor(.clear)
                                .shadow(color: .white, radius: 5)
                        )
                        .shadow(color: .yellow, radius: 40)
                        .scaleEffect(textScale * 1.2)
                        .rotationEffect(.degrees(-rotationAngle))
                        .offset(x: isAnimating ? 20 : -20, y: isAnimating ? -20 : 20)

                    Text("ゲリラ募集 発見！")
                        .font(.title.weight(.black))
                        .foregroundColor(.white)
                        .padding(.top, 40)
                        .shadow(color: .red, radius: 15)
                        .scaleEffect(textScale * 0.8)
                }
                .allowsHitTesting(false)
                .onAppear {
                    // バイブレーションのような激しい揺れ
                    withAnimation(Animation.linear(duration: 0.05).repeatForever()) {
                        isAnimating.toggle()
                        rotationAngle = isAnimating ? 10 : -10
                    }
                    
                    // 虹色フラッシュシミュレーション
                    Timer.scheduledTimer(withTimeInterval: 0.08, repeats: true) { timer in
                        if !isShowing { timer.invalidate() }
                        flashColor = [.red, .blue, .green, .purple, .orange, .pink, .cyan].randomElement() ?? .red
                    }
                }
                
                VStack {
                    Spacer()
                    if let hideAction = hideForToday {
                        Button(action: {
                            hideAction()
                            withAnimation(.easeOut(duration: 0.3)) {
                                flashOpacity = 0
                                isShowing = false
                            }
                        }) {
                            Text("今日は一日表示しない")
                                .font(.footnote.bold())
                                .foregroundColor(.white)
                                .padding(.horizontal, 16)
                                .padding(.vertical, 8)
                                .background(Color.black.opacity(0.6))
                                .clipShape(Capsule())
                                .overlay(Capsule().stroke(Color.white.opacity(0.5), lineWidth: 1))
                        }
                        .padding(.bottom, 50)
                        // This allows the button to be tappable even if the ZStack background isn't hit-tested, 
                        // but actually ZStack currently has allowsHitTesting(false) on the whole view.
                        // We will remove allowsHitTesting(false) from the main view and put it on the effects.
                    }
                }
            }
        }
    }
    
    private func triggerHaptics() {
        // 脳汁ハプティックフィードバック連打
        let heavy = UIImpactFeedbackGenerator(style: .heavy)
        let rigid = UIImpactFeedbackGenerator(style: .rigid)
        heavy.prepare()
        rigid.prepare()
        
        var count = 0
        Timer.scheduledTimer(withTimeInterval: 0.08, repeats: true) { timer in
            if count % 2 == 0 {
                heavy.impactOccurred()
            } else {
                rigid.impactOccurred()
            }
            count += 1
            if count > 30 || !isShowing {
                timer.invalidate()
            }
        }
        
        let notification = UINotificationFeedbackGenerator()
        DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) {
            notification.notificationOccurred(.success)
        }
    }
}

#Preview {
    PachinkoFlashView(isShowing: .constant(true))
}
