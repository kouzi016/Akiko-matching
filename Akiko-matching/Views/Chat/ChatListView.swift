import SwiftUI

struct ChatListView: View {
    @Environment(AppStore.self) private var store
    @State private var chatFilter: ChatFilter = .all
    @State private var showOpenChatSheet = false

    private var filteredThreads: [ChatThread] {
        store.visibleChatThreads(filter: chatFilter)
    }

    var body: some View {
        @Bindable var bindableStore = store
        NavigationStack {
            VStack(spacing: 0) {
                ChatFilterBar(selectedFilter: $chatFilter)
                    .padding(.vertical, 12)

                Button {
                    showOpenChatSheet = true
                } label: {
                    Label("オープンチャットに参加", systemImage: "person.3.fill")
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(NeumorphicTheme.accent)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .neumorphicConcave(cornerRadius: 12, isActive: false)
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 20)
                .padding(.bottom, 8)

                if filteredThreads.isEmpty {
                    emptyState
                } else {
                    ScrollView {
                        LazyVStack(spacing: 12) {
                            ForEach(filteredThreads) { thread in
                                Button {
                                    bindableStore.activeChatThread = thread
                                } label: {
                                    ChatRowView(thread: thread)
                                }
                                .buttonStyle(.plain)
                                .contextMenu {
                                    Button(role: .destructive) {
                                        store.hideChatThread(id: thread.id)
                                    } label: {
                                        Label("削除", systemImage: "trash")
                                    }
                                }
                            }
                        }
                        .padding(20)
                    }
                }
            }
            .neumorphicScreen()
            .navigationTitle("チャット")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
            .navigationDestination(item: $bindableStore.activeChatThread) { thread in
                ChatDetailView(threadID: thread.id)
            }
            .sheet(isPresented: $showOpenChatSheet) {
                OpenChatJoinSheet { thread in
                    bindableStore.activeChatThread = thread
                }
            }
        }
    }

    private var emptyState: some View {
        VStack(spacing: 16) {
            Image(systemName: "bubble.left.and.bubble.right")
                .font(.system(size: 48))
                .foregroundStyle(NeumorphicTheme.textSecondary.opacity(0.6))
            Text(emptyTitle)
                .font(.headline)
                .foregroundStyle(NeumorphicTheme.textPrimary)
            Text(emptyMessage)
                .font(.subheadline)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 32)
        }
        .frame(maxHeight: .infinity)
    }

    private var emptyTitle: String {
        switch chatFilter {
        case .all: return "チャットはまだありません"
        case .event: return "募集チャットがありません"
        case .openChat: return "空きコマチャットがありません"
        }
    }

    private var emptyMessage: String {
        switch chatFilter {
        case .all:
            return "募集の「参加」ボタンで募集チャット、オープンチャットで空きコマチャットが始まります。"
        case .event:
            return "募集中のイベントから「参加」をタップしてください。"
        case .openChat:
            return "「オープンチャットに参加」から、自分の空きコマのグループに参加してください。"
        }
    }
}

private struct ChatRowView: View {
    @Environment(AppStore.self) private var store
    let thread: ChatThread

    private func chatTitle(for thread: ChatThread) -> String {
        if thread.kind == .eventGroup,
           let eventId = thread.eventId,
           let event = store.allEvents.first(where: { $0.id == eventId }) {
            return event.description.isEmpty ? thread.displayTitle : event.description
        }
        return thread.displayTitle
    }

    private func chatSubtitle(for thread: ChatThread) -> String {
        if thread.kind == .eventGroup,
           let eventId = thread.eventId,
           let event = store.allEvents.first(where: { $0.id == eventId }) {
            return "\(event.scheduleLabel) · \(event.primaryGenre.rawValue)"
        }
        return thread.subtitle
    }

    var body: some View {
        HStack(spacing: 14) {
            ZStack {
                Circle()
                    .fill(NeumorphicTheme.base)
                    .frame(width: 52, height: 52)
                    .shadow(color: NeumorphicTheme.highlight, radius: 4, x: -3, y: -3)
                    .shadow(color: NeumorphicTheme.shadow, radius: 4, x: 3, y: 3)
                Image(systemName: thread.iconName)
                    .font(.headline)
                    .foregroundStyle(NeumorphicTheme.accent)
            }

            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text(chatTitle(for: thread))
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                        .lineLimit(1)
                    Spacer()
                    Text(thread.lastMessageDate, style: .time)
                        .font(.caption2)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }

                Text(thread.kind == .group ? "空きコマ" : "募集")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(thread.kind == .group ? NeumorphicTheme.freeSlot : NeumorphicTheme.accent)

                Text(chatSubtitle(for: thread))
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                    .lineLimit(1)

                Text(thread.lastMessagePreview)
                    .font(.subheadline)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                    .lineLimit(1)
            }
        }
        .padding(14)
        .neumorphicConvex(cornerRadius: 16, padding: 0)
    }
}

#Preview {
    ChatListView()
        .environment(AppStore())
}
