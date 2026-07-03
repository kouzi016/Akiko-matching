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
                        .foregroundStyle(NeumorphicTheme.chat)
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
                    List {
                        ForEach(filteredThreads) { thread in
                            Button {
                                bindableStore.activeChatThread = thread
                            } label: {
                                ChatRowView(thread: thread)
                            }
                            .buttonStyle(.plain)
                            .listRowSeparator(.hidden)
                            .listRowInsets(EdgeInsets(top: 6, leading: 20, bottom: 6, trailing: 20))
                            .listRowBackground(Color.clear)
                            .swipeActions(edge: .leading, allowsFullSwipe: false) {
                                Button {
                                    store.toggleChatPin(threadID: thread.id)
                                } label: {
                                    Label(
                                        store.isChatPinned(threadID: thread.id) ? "ピン解除" : "ピン留め",
                                        systemImage: store.isChatPinned(threadID: thread.id) ? "pin.slash.fill" : "pin.fill"
                                    )
                                }
                                .tint(NeumorphicTheme.warning)
                            }
                            .swipeActions(edge: .trailing, allowsFullSwipe: false) {
                                Button(role: .destructive) {
                                    store.hideChatThread(id: thread.id)
                                } label: {
                                    Label("削除", systemImage: "trash")
                                }

                                Button {
                                    store.markThreadAsRead(id: thread.id)
                                } label: {
                                    Label("既読", systemImage: "checkmark.circle.fill")
                                }
                                .tint(NeumorphicTheme.chat)
                            }
                            .contextMenu {
                                Button {
                                    store.toggleChatPin(threadID: thread.id)
                                } label: {
                                    Label(
                                        store.isChatPinned(threadID: thread.id) ? "ピン留めを解除" : "ピン留め",
                                        systemImage: store.isChatPinned(threadID: thread.id) ? "pin.slash.fill" : "pin.fill"
                                    )
                                }

                                Button {
                                    store.markThreadAsRead(id: thread.id)
                                } label: {
                                    Label("既読にする", systemImage: "checkmark.circle")
                                }

                                Button(role: .destructive) {
                                    store.hideChatThread(id: thread.id)
                                } label: {
                                    Label("削除", systemImage: "trash")
                                }
                            }
                        }
                    }
                    .listStyle(.plain)
                    .scrollContentBackground(.hidden)
                }
            }
            .neumorphicScreen()
            .navigationTitle("チャット")
            .navigationBarTitleDisplayMode(.inline)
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

    private var unreadCount: Int {
        store.unreadCount(for: thread)
    }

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
                    .fill((thread.kind == .group ? NeumorphicTheme.freeSlot : NeumorphicTheme.chat).opacity(0.10))
                    .frame(width: 52, height: 52)
                Image(systemName: thread.iconName)
                    .font(.headline)
                    .foregroundStyle(thread.kind == .group ? NeumorphicTheme.freeSlot : NeumorphicTheme.chat)
            }

            HStack(alignment: .top, spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(chatTitle(for: thread))
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                        .lineLimit(1)

                    Text(thread.kind == .group ? "空きコマ" : "募集")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(thread.kind == .group ? NeumorphicTheme.freeSlot : NeumorphicTheme.chat)

                    Text(chatSubtitle(for: thread))
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                        .lineLimit(1)

                    Text(thread.lastMessagePreview)
                        .font(.subheadline)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                        .lineLimit(1)
                }

                Spacer(minLength: 8)

                VStack(alignment: .trailing, spacing: 8) {
                    Text(thread.lastMessageDate, style: .time)
                        .font(.caption2)
                        .foregroundStyle(NeumorphicTheme.textSecondary)

                    HStack(spacing: 5) {
                        if store.isChatPinned(threadID: thread.id) {
                            Image(systemName: "pin.fill")
                                .font(.caption2)
                                .foregroundStyle(NeumorphicTheme.warning)
                        }

                        if store.isChatMuted(threadID: thread.id) {
                            Image(systemName: "bell.slash.fill")
                                .font(.caption2)
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                        }
                    }
                    .frame(height: 12)

                    if unreadCount > 0 {
                        Text(unreadCount > 99 ? "99+" : "\(unreadCount)")
                            .font(.caption2.weight(.bold))
                            .foregroundStyle(.white)
                            .frame(minWidth: 22, minHeight: 22)
                            .padding(.horizontal, unreadCount > 99 ? 6 : 0)
                            .background(Capsule().fill(NeumorphicTheme.accent))
                            .accessibilityLabel("未読\(unreadCount)件")
                    }
                }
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
