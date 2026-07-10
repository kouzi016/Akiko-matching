import SwiftUI
import FirebaseAuth

struct EventFeedView: View {
    @Environment(AppStore.self) private var store

    let events: [MatchEvent]
    @Binding var genreFilter: EventGenre?
    var banner: AnyView?
    var showOpenChatButton: Bool = false
    var scrollToTopTrigger: UUID?

    @State private var selectedDirectThread: ChatThread?
    @State private var selectedGroupThread: ChatThread?
    @State private var showOpenChatSheet = false
    
    // 脳汁演出用ステート
    @State private var showPachinkoEffect = false
    @State private var seenGuerrillaIDs: Set<UUID> = []
    @AppStorage("isGuerrillaEffectEnabled") private var isGuerrillaEffectEnabled = true
    @AppStorage("hideGuerrillaEffectDate") private var hideGuerrillaEffectDate: String = ""
    private let seenGuerrillaIDsKey = "seenGuerrillaEffectEventIDs"

    private var guerrillaEvents: [MatchEvent] {
        events.filter { $0.isGuerrilla }
    }

    private var normalEvents: [MatchEvent] {
        events.filter { !$0.isGuerrilla }
    }

    var body: some View {
        ZStack {
            VStack(spacing: 0) {
                GenreFilterBar(selectedGenre: $genreFilter)
                    .padding(.vertical, 12)

                if showOpenChatButton {
                    openChatProminentButton
                }

                if let banner {
                    banner
                }

                if events.isEmpty {
                    emptyState
                } else {
                    ScrollViewReader { proxy in
                        ScrollView {
                            VStack(spacing: 24) {
                                Color.clear
                                    .frame(height: 0)
                                    .id("feedTop")

                                if !guerrillaEvents.isEmpty {
                                    guerrillaSection
                                }

                                LazyVStack(spacing: 14) {
                                    ForEach(normalEvents) { event in
                                        EventCardView(event: event) {
                                            store.joinEventChat(for: event) { thread in
                                                if let thread = thread {
                                                    selectedGroupThread = thread
                                                }
                                            }
                                        }
                                    }
                                }
                                .padding(.horizontal, 20)
                            }
                            .padding(.bottom, 20)
                            .padding(.top, 8)
                        }
                        .refreshable {
                            store.setupFirestore()
                        }
                        .onChange(of: scrollToTopTrigger) { _, _ in
                            withAnimation(.easeInOut) {
                                proxy.scrollTo("feedTop", anchor: .top)
                            }
                        }
                    }
                }
            }
            .navigationDestination(item: $selectedDirectThread) { thread in
                ChatDetailView(threadID: thread.id)
            }
            .navigationDestination(item: $selectedGroupThread) { thread in
                ChatDetailView(threadID: thread.id)
            }
            .sheet(isPresented: $showOpenChatSheet) {
                OpenChatJoinSheet { thread in
                    selectedGroupThread = thread
                }
            }
            .onAppear {
                loadSeenGuerrillaIDs()
                checkGuerrilla()
            }
            .onChange(of: events) { _, _ in checkGuerrilla() }
            .onChange(of: isGuerrillaEffectEnabled) { _, isEnabled in
                if !isEnabled {
                    showPachinkoEffect = false
                } else {
                    hideGuerrillaEffectDate = ""
                    checkGuerrilla()
                }
            }

            // 先バレ・脳汁演出
            PachinkoFlashView(isShowing: $showPachinkoEffect) {
                let formatter = DateFormatter()
                formatter.dateFormat = "yyyy-MM-dd"
                hideGuerrillaEffectDate = formatter.string(from: Date())
            }
        }
        .neumorphicScreen()
    }

    private func checkGuerrilla() {
        guard isGuerrillaEffectEnabled else { return }

        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        let todayString = formatter.string(from: Date())
        
        if hideGuerrillaEffectDate == todayString {
            return
        }
        
        let currentUserId = Auth.auth().currentUser?.uid ?? AppStore.localUserId
        var foundNewGuerrilla = false

        for event in guerrillaEvents {
            if event.hostId == currentUserId { continue }
            if !seenGuerrillaIDs.contains(event.id) {
                seenGuerrillaIDs.insert(event.id)
                foundNewGuerrilla = true
            }
        }

        if foundNewGuerrilla {
            saveSeenGuerrillaIDs()
            showPachinkoEffect = true
        }
    }

    private func loadSeenGuerrillaIDs() {
        let ids = UserDefaults.standard.stringArray(forKey: seenGuerrillaIDsKey) ?? []
        seenGuerrillaIDs = Set(ids.compactMap { UUID(uuidString: $0) })
    }

    private func saveSeenGuerrillaIDs() {
        UserDefaults.standard.set(seenGuerrillaIDs.map(\.uuidString), forKey: seenGuerrillaIDsKey)
    }

    private var guerrillaSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Image(systemName: "bolt.fill")
                    .foregroundStyle(NeumorphicTheme.warning)
                Text("今すぐ参加できる募集")
                    .font(.headline)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
            }
            .padding(.horizontal, 20)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 16) {
                    ForEach(guerrillaEvents) { event in
                        EventCardView(event: event) {
                            store.joinEventChat(for: event) { thread in
                                if let thread = thread {
                                    selectedGroupThread = thread
                                }
                            }
                        }
                        .frame(width: 300) // 横スクロール用に幅を固定
                    }
                }
                .padding(.horizontal, 24)
                .padding(.vertical, 16)
            }
            .scrollClipDisabled()
        }
    }

    private var openChatProminentButton: some View {
        Button {
            showOpenChatSheet = true
        } label: {
            HStack(spacing: 12) {
                Image(systemName: "person.3.fill")
                    .font(.title3)
                    .foregroundStyle(NeumorphicTheme.chat)
                VStack(alignment: .leading, spacing: 2) {
                    Text("オープンチャットに参加")
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                    Text("自分の空きコマのグループチャットを選んで参加")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }
                Spacer()
                Image(systemName: "chevron.right")
                    .foregroundStyle(NeumorphicTheme.textSecondary)
            }
            .padding(16)
            .neumorphicConvex(cornerRadius: 14, padding: 0)
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 20)
        .padding(.bottom, 8)
    }

    private var emptyState: some View {
        VStack(spacing: 16) {
            Image(systemName: "person.2.slash")
                .font(.system(size: 48))
                .foregroundStyle(NeumorphicTheme.textSecondary.opacity(0.6))
            Text("募集がありません")
                .font(.headline)
                .foregroundStyle(NeumorphicTheme.textPrimary)
            Text(emptyDescription)
                .font(.subheadline)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .multilineTextAlignment(.center)
        }
        .padding(32)
        .frame(maxHeight: .infinity)
    }

    private var emptyDescription: String {
        if genreFilter != nil {
            return "ジャンルフィルターを変更するか、条件に合う募集を待ちましょう。"
        }
        return "まだ募集が投稿されていません。"
    }
}
