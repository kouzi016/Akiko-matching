import SwiftUI

// MARK: - カラーパレット

enum NeumorphicTheme {
    static let base = dynamicColor(
        light: UIColor(red: 0.98, green: 0.97, blue: 0.95, alpha: 1),
        dark: UIColor(red: 0.08, green: 0.09, blue: 0.11, alpha: 1)
    )
    static let baseDark = dynamicColor(
        light: UIColor(red: 0.91, green: 0.90, blue: 0.88, alpha: 1),
        dark: UIColor(red: 0.18, green: 0.20, blue: 0.24, alpha: 1)
    )
    static let surface = dynamicColor(
        light: .white,
        dark: UIColor(red: 0.13, green: 0.14, blue: 0.17, alpha: 1)
    )
    static let accent = Color(red: 0.91, green: 0.22, blue: 0.20)
    static let accentSoft = Color(red: 1.00, green: 0.42, blue: 0.34)
    static let textPrimary = dynamicColor(
        light: UIColor(red: 0.08, green: 0.14, blue: 0.24, alpha: 1),
        dark: UIColor(red: 0.92, green: 0.93, blue: 0.95, alpha: 1)
    )
    static let textSecondary = dynamicColor(
        light: UIColor(red: 0.42, green: 0.46, blue: 0.52, alpha: 1),
        dark: UIColor(red: 0.66, green: 0.70, blue: 0.76, alpha: 1)
    )
    static let highlight = dynamicColor(
        light: .white,
        dark: UIColor(red: 0.22, green: 0.24, blue: 0.28, alpha: 1)
    )
    static let shadow = dynamicColor(
        light: UIColor.black.withAlphaComponent(0.08),
        dark: UIColor.black.withAlphaComponent(0.34)
    )
    static let freeSlot = Color(red: 0.00, green: 0.63, blue: 0.58)
    static let chat = Color(red: 0.07, green: 0.18, blue: 0.34)
    static let map = Color(red: 0.00, green: 0.54, blue: 0.62)
    static let warning = Color(red: 0.95, green: 0.54, blue: 0.14)

    private static func dynamicColor(light: UIColor, dark: UIColor) -> Color {
        Color(UIColor { traitCollection in
            traitCollection.userInterfaceStyle == .dark ? dark : light
        })
    }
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
