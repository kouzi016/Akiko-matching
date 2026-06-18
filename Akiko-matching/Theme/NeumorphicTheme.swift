import SwiftUI

// MARK: - カラーパレット

enum NeumorphicTheme {
    static let base = Color(red: 0.96, green: 0.97, blue: 0.98)
    static let baseDark = Color(red: 0.90, green: 0.92, blue: 0.94)
    static let surface = Color.white
    static let accent = Color(red: 0.70, green: 0.12, blue: 0.18)
    static let accentSoft = Color(red: 0.88, green: 0.30, blue: 0.36)
    static let textPrimary = Color(red: 0.12, green: 0.14, blue: 0.18)
    static let textSecondary = Color(red: 0.42, green: 0.46, blue: 0.52)
    static let highlight = Color.white
    static let shadow = Color.black.opacity(0.08)
    static let freeSlot = Color(red: 0.12, green: 0.55, blue: 0.36)
    static let chat = Color(red: 0.12, green: 0.38, blue: 0.72)
    static let map = Color(red: 0.00, green: 0.48, blue: 0.55)
    static let warning = Color(red: 0.88, green: 0.43, blue: 0.08)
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

// MARK: - 浮遊ガラス（カード・ボタン）

struct NeumorphicConvexStyle: ViewModifier {
    var cornerRadius: CGFloat = 16
    var padding: CGFloat = 0

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(NeumorphicTheme.surface)
                    .overlay(
                        RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                            .stroke(NeumorphicTheme.baseDark.opacity(0.8), lineWidth: 1)
                    )
                    .shadow(color: NeumorphicTheme.shadow, radius: 10, x: 0, y: 4)
            )
    }
}

// MARK: - インセットガラス（選択中・入力欄）

struct NeumorphicConcaveStyle: ViewModifier {
    var cornerRadius: CGFloat = 12
    var isActive: Bool = true

    func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(isActive ? NeumorphicTheme.accent.opacity(0.08) : NeumorphicTheme.surface)
                    .overlay(
                        RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                            .stroke(isActive ? NeumorphicTheme.accent.opacity(0.45) : NeumorphicTheme.baseDark, lineWidth: isActive ? 1.5 : 1)
                    )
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
                .fill(NeumorphicTheme.accent)
                .shadow(color: NeumorphicTheme.accent.opacity(0.22), radius: 8, x: 0, y: 4)
        } else {
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(NeumorphicTheme.surface)
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(NeumorphicTheme.baseDark, lineWidth: 1)
                )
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
