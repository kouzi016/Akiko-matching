import SwiftUI

struct OpenChatJoinSheet: View {
    @Environment(AppStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    var onOpenGroupChat: (ChatThread) -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    if store.joinableOpenChatSlots.isEmpty {
                        emptyState
                    } else {
                        Text("参加したい空きコマのオープンチャットを選んでください。同じコマの学生だけが参加できます。")
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                            .frame(maxWidth: .infinity, alignment: .leading)

                        ForEach(store.joinableOpenChatSlots) { slot in
                            OpenChatSlotRow(
                                slot: slot,
                                isJoined: store.isJoinedOpenChat(slot: slot),
                                onJoin: { joinAndOpen(slot) },
                                onOpen: { open(slot) }
                            )
                        }
                    }
                }
                .padding(20)
            }
            .neumorphicScreen()
            .navigationTitle("オープンチャット")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("閉じる") { dismiss() }
                        .foregroundStyle(NeumorphicTheme.accent)
                }
            }
        }
    }

    private var emptyState: some View {
        VStack(spacing: 12) {
            Image(systemName: "calendar.badge.plus")
                .font(.largeTitle)
                .foregroundStyle(NeumorphicTheme.textSecondary)
            Text("空きコマが未登録です")
                .font(.headline)
                .foregroundStyle(NeumorphicTheme.textPrimary)
            Text("マイページで空きコマを登録すると、オープンチャットに参加できます。")
                .font(.subheadline)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .multilineTextAlignment(.center)
        }
        .padding(.vertical, 40)
    }

    private func joinAndOpen(_ slot: OpenChatSlot) {
        store.joinOpenChat(slot: slot) { thread in
            if let thread = thread {
                dismiss()
                onOpenGroupChat(thread)
            }
        }
    }

    private func open(_ slot: OpenChatSlot) {
        if let thread = store.chatThreads.first(where: { $0.kind == .group && $0.openChatSlot == slot }) {
            dismiss()
            onOpenGroupChat(thread)
        }
    }
}

private struct OpenChatSlotRow: View {
    @Environment(AppStore.self) private var store
    let slot: OpenChatSlot
    let isJoined: Bool
    let onJoin: () -> Void
    let onOpen: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Image(systemName: "person.3.fill")
                    .foregroundStyle(NeumorphicTheme.accent)
                VStack(alignment: .leading, spacing: 2) {
                    Text(slot.displayTitle)
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                    Text("同じ空きコマのグループチャット")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }
                Spacer()
                if isJoined {
                    Label("参加中", systemImage: "checkmark.circle.fill")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(NeumorphicTheme.freeSlot)
                }
            }

            HStack(spacing: 10) {
                if isJoined {
                    Button(action: onOpen) {
                        Text("チャットを開く")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .foregroundStyle(NeumorphicTheme.accent)
                            .neumorphicConcave(cornerRadius: 10, isActive: false)
                    }
                    .buttonStyle(.plain)

                    Button {
                        store.leaveOpenChat(slot: slot)
                    } label: {
                        Text("退出")
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                } else {
                    Button(action: onJoin) {
                        Text("参加する")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .foregroundStyle(.white)
                            .background(
                                RoundedRectangle(cornerRadius: 10, style: .continuous)
                                    .fill(NeumorphicTheme.accent)
                            )
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .padding(16)
        .neumorphicConvex(cornerRadius: 16, padding: 0)
    }
}
