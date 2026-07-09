import SwiftUI

struct ChatDetailView: View {
    @Environment(AppStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    let threadID: UUID

    @State private var draftText = ""
    @State private var selectedUserID: String?
    @State private var showingLeaveAlert = false
    @State private var showingEventInfo = false

    private var thread: ChatThread? {
        store.thread(with: threadID)
    }

    var body: some View {
        Group {
            if let thread {
                VStack(spacing: 0) {
                    messageList(thread: thread)

                    inputBar
                }
                .neumorphicScreen()
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .principal) {
                        HStack(spacing: 8) {
                            VStack(spacing: 2) {
                            if let thread = store.thread(with: threadID) {
                                let title = chatTitle(for: thread)
                                let sub = chatSubtitle(for: thread)
                                if thread.kind == .group {
                                    Text(title)
                                        .font(.headline)
                                        .foregroundStyle(NeumorphicTheme.textPrimary)
                                        .lineLimit(1)
                                    Text(sub)
                                        .font(.caption)
                                        .foregroundStyle(NeumorphicTheme.textSecondary)
                                        .lineLimit(1)
                                } else {
                                    Text(title)
                                        .font(.headline)
                                        .foregroundStyle(NeumorphicTheme.textPrimary)
                                        .lineLimit(1)
                                    Text(sub)
                                        .font(.caption)
                                        .foregroundStyle(NeumorphicTheme.textSecondary)
                                        .lineLimit(1)
                                }
                                }
                            }
                        }
                    }
                    ToolbarItem(placement: .topBarTrailing) {
                        HStack(spacing: 16) {
                            if thread.kind == .eventGroup {
                                Button {
                                    showingEventInfo = true
                                } label: {
                                    Image(systemName: "info.circle")
                                        .foregroundStyle(NeumorphicTheme.textPrimary)
                                }
                            }
                            Menu {
                                Button {
                                    store.toggleChatMute(threadID: threadID)
                                } label: {
                                    Label(
                                        store.isChatMuted(threadID: threadID) ? "通知ミュートを解除" : "通知をミュート",
                                        systemImage: store.isChatMuted(threadID: threadID) ? "bell.fill" : "bell.slash.fill"
                                    )
                                }

                                Button(role: .destructive) {
                                    showingLeaveAlert = true
                                } label: {
                                    Label("退会する", systemImage: "rectangle.portrait.and.arrow.right")
                                }
                            } label: {
                                Image(systemName: "ellipsis.circle")
                                    .foregroundStyle(NeumorphicTheme.textPrimary)
                            }
                        }
                    }
                }
                .alert("チャットから退会しますか？", isPresented: $showingLeaveAlert) {
                    Button("キャンセル", role: .cancel) { }
                    Button("退会する", role: .destructive) {
                        store.leaveChat(threadID: threadID)
                        dismiss()
                    }
                } message: {
                    Text("このチャットから退出します。再度参加するまでメッセージの送受信ができなくなります。")
                }
                .sheet(item: Binding(
                    get: { selectedUserID.map { StringIdentifiable(id: $0) } },
                    set: { selectedUserID = $0?.id }
                )) { identifiable in
                    UserProfileSheet(uid: identifiable.id)
                }
                .sheet(isPresented: $showingEventInfo) {
                    if let eventId = thread.eventId, let event = store.allEvents.first(where: { $0.id == eventId }) {
                        NavigationStack {
                            ScrollView {
                                EventCardView(event: event) {
                                    showingEventInfo = false
                                }
                                .padding(20)
                            }
                            .neumorphicScreen()
                            .navigationTitle("募集詳細")
                            .navigationBarTitleDisplayMode(.inline)
                            .toolbar {
                                ToolbarItem(placement: .topBarTrailing) {
                                    Button("閉じる") {
                                        showingEventInfo = false
                                    }
                                }
                            }
                        }
                        .presentationDetents([.medium, .large])
                        .onChange(of: store.selectedTab) { _, newValue in
                            if newValue == 2 {
                                // もしマップへ飛ぶボタンが押されたら、シートを閉じて元の画面もマップに切り替わるようにする
                                showingEventInfo = false
                                dismiss()
                            }
                        }
                    }
                }
            } else {
                ZStack {
                    ContentUnavailableView("チャットが見つかりません", systemImage: "exclamationmark.bubble")
                }
                .neumorphicScreen()
            }
        }
        .toolbar(.hidden, for: .tabBar)
        .onAppear {
            store.isTabBarHidden = true
            store.markThreadAsRead(id: threadID)
        }
        .onDisappear {
            store.isTabBarHidden = false
        }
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

    private func messageList(thread: ChatThread) -> some View {
        ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(spacing: 12) {
                    ForEach(Array(thread.messages.enumerated()), id: \.element.id) { index, message in
                        if shouldShowDateSeparator(at: index, in: thread.messages) {
                            MessageDateSeparator(date: message.sentAt)
                                .id("date-\(message.id.uuidString)")
                        }

                        MessageBubble(message: message, thread: thread, onAvatarTap: { uid in
                            selectedUserID = uid
                        }, onUnsend: {
                            store.unsendMessage(threadID: threadID, messageID: message.id)
                        })
                        .id(message.id)
                    }
                }
                .padding(20)
            }
            .onChange(of: thread.messages.count) { _, _ in
                if let lastID = thread.messages.last?.id {
                    withAnimation {
                        proxy.scrollTo(lastID, anchor: .bottom)
                    }
                }
            }
        }
    }

    private func shouldShowDateSeparator(at index: Int, in messages: [ChatMessage]) -> Bool {
        guard messages.indices.contains(index) else { return false }
        guard index > 0 else { return true }

        let calendar = Calendar.current
        return !calendar.isDate(messages[index].sentAt, inSameDayAs: messages[index - 1].sentAt)
    }

    private var inputBar: some View {
        HStack(spacing: 10) {
            TextField("メッセージ", text: $draftText, axis: .vertical)
                .lineLimit(1...4)
                .padding(12)
                .neumorphicConcave(cornerRadius: 14)
                .foregroundStyle(NeumorphicTheme.textPrimary)

            Button(action: send) {
                Image(systemName: "paperplane.fill")
                    .font(.body)
                    .foregroundStyle(.white)
                    .frame(width: 44, height: 44)
                    .background(
                        Circle()
                            .fill(NeumorphicTheme.accent)
                            .shadow(color: NeumorphicTheme.shadow.opacity(0.3), radius: 3, x: 2, y: 2)
                    )
            }
            .disabled(draftText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            .opacity(draftText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? 0.5 : 1)
        }
        .padding(16)
        .background(NeumorphicTheme.base)
    }

    private func send() {
        store.sendMessage(threadID: threadID, text: draftText)
        draftText = ""
    }
}


struct StringIdentifiable: Identifiable {
    let id: String
}

private struct MessageDateSeparator: View {
    let date: Date

    private var title: String {
        let calendar = Calendar.current
        if calendar.isDateInToday(date) {
            return "今日"
        }
        if calendar.isDateInYesterday(date) {
            return "昨日"
        }

        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "ja_JP")
        formatter.calendar = calendar
        formatter.dateFormat = calendar.isDate(date, equalTo: Date(), toGranularity: .year) ? "M月d日" : "yyyy年M月d日"
        return formatter.string(from: date)
    }

    var body: some View {
        Text(title)
            .font(.caption.weight(.semibold))
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(.horizontal, 14)
            .padding(.vertical, 6)
            .background(
                Capsule()
                    .fill(Color.white.opacity(0.78))
                    .shadow(color: NeumorphicTheme.shadow.opacity(0.12), radius: 3, x: 2, y: 2)
            )
            .padding(.vertical, 4)
    }
}

private struct MessageBubble: View {
    let message: ChatMessage
    let thread: ChatThread
    let onAvatarTap: (String) -> Void
    let onUnsend: () -> Void
    
    private var timeString: String {
        let formatter = DateFormatter()
        formatter.dateFormat = "HH:mm"
        return formatter.string(from: message.sentAt)
    }

    private var avatarFilename: String? {
        if message.isFromMe { return nil }
        if message.senderId == thread.partnerMemberId {
            return thread.partnerProfileImageFilename
        }
        return nil
    }

    var body: some View {
        HStack(alignment: .bottom, spacing: 8) {
            if message.isFromMe {
                Spacer(minLength: 40)
                
                Text(timeString)
                    .font(.caption2)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                
                bubbleContent
                    .contextMenu {
                        if !(message.isDeleted ?? false) {
                            Button(role: .destructive, action: onUnsend) {
                                Label("送信を取り消す", systemImage: "trash")
                            }
                        }
                    }
            } else {
                Button {
                    onAvatarTap(message.senderId)
                } label: {
                    UserAvatarView(
                        imageFilename: avatarFilename,
                        name: message.senderName,
                        size: 36
                    )
                }
                .buttonStyle(.plain)
                
                VStack(alignment: .leading, spacing: 2) {
                    if thread.kind == .group {
                        Text(message.senderName)
                            .font(.caption2)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                    
                    HStack(alignment: .bottom, spacing: 4) {
                        bubbleContent
                        
                        Text(timeString)
                            .font(.caption2)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                }
                
                Spacer(minLength: 40)
            }
        }
    }
    
    @ViewBuilder
    private var bubbleContent: some View {
        if message.isDeleted == true {
            Text("送信を取り消しました")
                .font(.body)
                .italic()
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .background(bubbleBackground)
                .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        } else {
            Text(message.text)
                .font(.body)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .foregroundStyle(message.isFromMe ? Color.white : NeumorphicTheme.textPrimary)
                .background(bubbleBackground)
                .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
        }
    }

    @ViewBuilder
    private var bubbleBackground: some View {
        if message.isFromMe {
            if message.isDeleted == true {
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(NeumorphicTheme.baseDark)
                    .shadow(color: NeumorphicTheme.shadow.opacity(0.1), radius: 3, x: 2, y: 2)
            } else {
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(
                        LinearGradient(
                            colors: [NeumorphicTheme.accentSoft, NeumorphicTheme.accent],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
            }
        } else {
            if message.isDeleted == true {
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(NeumorphicTheme.baseDark)
                    .shadow(color: NeumorphicTheme.shadow.opacity(0.1), radius: 3, x: 2, y: 2)
            } else {
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(Color.white) // 明確な吹き出し色
                    .shadow(color: NeumorphicTheme.shadow.opacity(0.3), radius: 3, x: 2, y: 2)
            }
        }
    }
}

#Preview {
    NavigationStack {
        ChatDetailView(threadID: UUID())
    }
    .environment(AppStore())
}
