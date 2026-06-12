import SwiftUI

/// 空きコマ登録グリッド（行=時限、列=曜日）
struct TimetableGrid: View {
    let freePeriods: Set<FreePeriod>
    var isReadOnly: Bool = false
    var onToggle: ((Weekday, Int) -> Void)? = nil

    private let weekdays = Weekday.allCases
    private let periods = Array(1...5)

    var body: some View {
        VStack(spacing: 6) {
            // ヘッダー行：曜日
            HStack(spacing: 6) {
                Color.clear.frame(width: 40, height: 32)
                ForEach(weekdays) { weekday in
                    Text(weekday.shortName)
                        .font(.caption.weight(.bold))
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 32)
                }
            }

            // データ行：時限ごと
            ForEach(periods, id: \.self) { period in
                HStack(spacing: 6) {
                    Text("\(period)限")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                        .frame(width: 40, height: 48)

                    ForEach(weekdays) { weekday in
                        TimetableCell(
                            isOn: freePeriods.contains(FreePeriod(weekday: weekday, period: period)),
                            isReadOnly: isReadOnly,
                            action: { onToggle?(weekday, period) }
                        )
                        .accessibilityLabel("\(weekday.fullName)\(period)限")
                        .accessibilityValue(
                            freePeriods.contains(FreePeriod(weekday: weekday, period: period)) ? "空き" : "予定あり"
                        )
                    }
                }
            }
        }
    }
}

private struct TimetableCell: View {
    let isOn: Bool
    let isReadOnly: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            cellContent
        }
        .buttonStyle(.plain)
        .disabled(isReadOnly)
    }
    
    private var cellContent: some View {
            ZStack {
                RoundedRectangle(cornerRadius: 10, style: .continuous)
                    .fill(NeumorphicTheme.base)
                    .frame(height: 48)
                    .modifier(CellShadowModifier(isOn: isOn))

                if isOn {
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .fill(NeumorphicTheme.freeSlot.opacity(0.25))
                        .frame(height: 48)

                    Image(systemName: "checkmark")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(NeumorphicTheme.freeSlot)
                }
            }
            .frame(maxWidth: .infinity)
    }
}

private struct CellShadowModifier: ViewModifier {
    let isOn: Bool

    func body(content: Content) -> some View {
        if isOn {
            content
                .overlay(
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .stroke(NeumorphicTheme.freeSlot.opacity(0.5), lineWidth: 1)
                )
                .shadow(color: NeumorphicTheme.shadow.opacity(0.2), radius: 2, x: 1, y: 1)
                .shadow(color: NeumorphicTheme.highlight.opacity(0.3), radius: 2, x: -1, y: -1)
        } else {
            content
                .shadow(color: NeumorphicTheme.highlight, radius: 4, x: -3, y: -3)
                .shadow(color: NeumorphicTheme.shadow, radius: 4, x: 3, y: 3)
        }
    }
}

#Preview {
    TimetableGrid(freePeriods: [FreePeriod(weekday: .thursday, period: 3)]) { _, _ in }
        .padding()
        .neumorphicScreen()
}
