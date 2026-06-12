import SwiftUI

struct FacultyPicker: View {
    @Binding var selection: Faculty?

    var body: some View {
        Menu {
            Button("未選択") { selection = nil }
            ForEach(Faculty.allCases) { faculty in
                Button(faculty.rawValue) { selection = faculty }
            }
        } label: {
            HStack {
                Text(selection?.rawValue ?? "学部を選択")
                    .foregroundStyle(selection == nil ? NeumorphicTheme.textSecondary : NeumorphicTheme.textPrimary)
                Spacer()
                Image(systemName: "chevron.down")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(NeumorphicTheme.textSecondary)
            }
            .padding(14)
            .neumorphicConcave(cornerRadius: 12)
        }
    }
}
