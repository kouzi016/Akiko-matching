import SwiftUI

struct ChatFilterBar: View {
    @Binding var selectedFilter: ChatFilter

    var body: some View {
        HStack(spacing: 10) {
            ForEach(ChatFilter.allCases) { filter in
                let isSelected = selectedFilter == filter
                Button {
                    selectedFilter = filter
                } label: {
                    Text(filter.rawValue)
                        .font(.subheadline.weight(.medium))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .foregroundStyle(isSelected ? Color.white : NeumorphicTheme.textPrimary)
                        .background(
                            Group {
                                if isSelected {
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .fill(NeumorphicTheme.accent)
                                } else {
                                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                                        .fill(NeumorphicTheme.base)
                                        .shadow(color: NeumorphicTheme.highlight, radius: 4, x: -3, y: -3)
                                        .shadow(color: NeumorphicTheme.shadow, radius: 4, x: 3, y: 3)
                                }
                            }
                        )
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 20)
    }
}
