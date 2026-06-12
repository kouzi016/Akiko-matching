import SwiftUI

// MARK: - カラーパレット

enum NeumorphicTheme {
    static let base = Color(red: 0.88, green: 0.91, blue: 0.94)
    static let baseDark = Color(red: 0.82, green: 0.85, blue: 0.89)
    static let accent = Color(red: 0.45, green: 0.55, blue: 0.75)
    static let accentSoft = Color(red: 0.55, green: 0.65, blue: 0.82)
    static let textPrimary = Color(red: 0.25, green: 0.30, blue: 0.38)
    static let textSecondary = Color(red: 0.45, green: 0.50, blue: 0.58)
    static let highlight = Color.white.opacity(0.85)
    static let shadow = Color(red: 0.65, green: 0.70, blue: 0.78).opacity(0.55)
    static let freeSlot = Color(red: 0.40, green: 0.65, blue: 0.55)
}

// MARK: - 画面背景

struct NeumorphicScreenBackground: ViewModifier {
    func body(content: Content) -> some View {
        content
            .background(NeumorphicTheme.base.ignoresSafeArea())
    }
}

extension View {
    func neumorphicScreen() -> some View {
        modifier(NeumorphicScreenBackground())
    }
}

// MARK: - 凸（カード・ボタン）

struct NeumorphicConvexStyle: ViewModifier {
    var cornerRadius: CGFloat = 16
    var padding: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(NeumorphicTheme.base)
                    .shadow(color: NeumorphicTheme.highlight, radius: 6, x: -5, y: -5)
                    .shadow(color: NeumorphicTheme.shadow, radius: 6, x: 5, y: 5)
            )
    }
}

// MARK: - 凹（選択中・入力欄）

struct NeumorphicConcaveStyle: ViewModifier {
    var cornerRadius: CGFloat = 12
    var isActive: Bool = true

    func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(isActive ? NeumorphicTheme.baseDark : NeumorphicTheme.base)
                    .overlay(
                        RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                            .stroke(
                                LinearGradient(
                                    colors: [
                                        NeumorphicTheme.shadow.opacity(isActive ? 0.35 : 0),
                                        NeumorphicTheme.highlight.opacity(isActive ? 0.5 : 0)
                                    ],
                                    startPoint: .topLeading,
                                    endPoint: .bottomTrailing
                                ),
                                lineWidth: isActive ? 1.5 : 0
                            )
                    )
                    .shadow(color: NeumorphicTheme.shadow.opacity(isActive ? 0.25 : 0), radius: 3, x: 2, y: 2)
                    .shadow(color: NeumorphicTheme.highlight.opacity(isActive ? 0.4 : 0), radius: 3, x: -2, y: -2)
            )
    }
}

extension View {
    func neumorphicConvex(cornerRadius: CGFloat = 16, padding: CGFloat = 16) -> some View {
        modifier(NeumorphicConvexStyle(cornerRadius: cornerRadius, padding: padding))
    }

    func neumorphicConcave(cornerRadius: CGFloat = 12, isActive: Bool = true) -> some View {
        modifier(NeumorphicConcaveStyle(cornerRadius: cornerRadius, isActive: isActive))
    }
}

// MARK: - ボタン

struct NeumorphicButton: View {
    let title: String
    var systemImage: String?
    var isProminent: Bool = true
    var isDisabled: Bool = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                if let systemImage {
                    Image(systemName: systemImage)
                }
                Text(title)
                    .fontWeight(.semibold)
            }
            .font(.body)
            .foregroundStyle(isProminent ? Color.white : NeumorphicTheme.textPrimary)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
            .background(buttonBackground)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .buttonStyle(.plain)
        .disabled(isDisabled)
        .opacity(isDisabled ? 0.5 : 1)
    }

    @ViewBuilder
    private var buttonBackground: some View {
        if isProminent {
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [NeumorphicTheme.accentSoft, NeumorphicTheme.accent],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .shadow(color: NeumorphicTheme.highlight, radius: 4, x: -3, y: -3)
                .shadow(color: NeumorphicTheme.shadow, radius: 4, x: 3, y: 3)
        } else {
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(NeumorphicTheme.base)
                .shadow(color: NeumorphicTheme.highlight, radius: 5, x: -4, y: -4)
                .shadow(color: NeumorphicTheme.shadow, radius: 5, x: 4, y: 4)
        }
    }
}

// MARK: - テキストフィールド

struct NeumorphicTextField: View {
    let placeholder: String
    @Binding var text: String
    var axis: Axis = .horizontal
    var lineLimit: ClosedRange<Int>?

    var body: some View {
        Group {
            if let lineLimit {
                TextField(placeholder, text: $text, axis: axis)
                    .lineLimit(lineLimit)
            } else {
                TextField(placeholder, text: $text, axis: axis)
            }
        }
        .padding(14)
        .neumorphicConcave(cornerRadius: 12)
        .foregroundStyle(NeumorphicTheme.textPrimary)
    }
}

// MARK: - セクション見出し

struct NeumorphicSectionHeader: View {
    let title: String
    var subtitle: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.headline)
                .foregroundStyle(NeumorphicTheme.textPrimary)
            if let subtitle {
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
