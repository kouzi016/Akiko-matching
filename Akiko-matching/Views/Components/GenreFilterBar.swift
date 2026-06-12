import SwiftUI

struct GenreFilterBar: View {
    @Binding var selectedGenre: EventGenre?

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                FilterChip(title: "すべて", isSelected: selectedGenre == nil) {
                    selectedGenre = nil
                }
                ForEach(EventGenre.allCases) { genre in
                    FilterChip(
                        title: genre.rawValue,
                        systemImage: genre.icon,
                        isSelected: selectedGenre == genre
                    ) {
                        selectedGenre = selectedGenre == genre ? nil : genre
                    }
                }
            }
            .padding(.horizontal, 20)
        }
    }
}

private struct FilterChip: View {
    let title: String
    var systemImage: String?
    let isSelected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 4) {
                if let systemImage {
                    Image(systemName: systemImage)
                        .font(.caption)
                }
                Text(title)
                    .font(.subheadline.weight(.medium))
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 9)
            .foregroundStyle(isSelected ? Color.white : NeumorphicTheme.textPrimary)
            .background(chipBackground)
            .clipShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private var chipBackground: some View {
        if isSelected {
            Capsule()
                .fill(
                    LinearGradient(
                        colors: [NeumorphicTheme.accentSoft, NeumorphicTheme.accent],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .shadow(color: NeumorphicTheme.shadow.opacity(0.3), radius: 3, x: 2, y: 2)
        } else {
            Capsule()
                .fill(NeumorphicTheme.base)
                .shadow(color: NeumorphicTheme.highlight, radius: 4, x: -3, y: -3)
                .shadow(color: NeumorphicTheme.shadow, radius: 4, x: 3, y: 3)
        }
    }
}
