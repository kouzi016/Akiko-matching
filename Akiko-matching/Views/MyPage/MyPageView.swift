import SwiftUI
import FirebaseAuth

struct MyPageView: View {
    @Environment(AppStore.self) private var store
    @State private var selectedThread: ChatThread?

    private var myEvents: [MatchEvent] {
        let uid = Auth.auth().currentUser?.uid ?? AppStore.localUserId
        return store.firestoreEvents
            .filter { $0.hostId == uid }
            .sorted { $0.createdAt > $1.createdAt }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    profileLinkCard
                    myPostsSection

                    timetableSection
                }
                .padding(20)
            }
            .neumorphicScreen()
            .navigationTitle("マイページ")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink(destination: SettingsView()) {
                        Image(systemName: "gearshape.fill")
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                }
            }
            .navigationDestination(item: $selectedThread) { thread in
                ChatDetailView(threadID: thread.id)
            }
        }
    }

    // MARK: - プロフィールへの導線

    private var profileLinkCard: some View {
        NavigationLink {
            ProfileView()
        } label: {
            HStack(spacing: 16) {
                ProfileAvatarView(size: 56)

                VStack(alignment: .leading, spacing: 4) {
                    Text(profileNickname)
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                    Text("プロフィールを見る・編集")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }

                Spacer()

                Image(systemName: "chevron.right")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(NeumorphicTheme.textSecondary)
            }
            .padding(16)
            .neumorphicConvex(cornerRadius: 18, padding: 0)
        }
        .buttonStyle(.plain)
    }

    // MARK: - 自分の投稿

    private var myPostsSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                NeumorphicSectionHeader(
                    title: "自分の投稿",
                    subtitle: myEvents.isEmpty ? "投稿するとここから確認・編集できます" : "\(myEvents.count)件の募集中"
                )

                Spacer()
            }

            if myEvents.isEmpty {
                HStack(spacing: 12) {
                    Image(systemName: "square.and.pencil")
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.accent)
                        .frame(width: 36, height: 36)
                        .background(NeumorphicTheme.accent.opacity(0.10))
                        .clipShape(Circle())

                    VStack(alignment: .leading, spacing: 3) {
                        Text("まだ投稿がありません")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(NeumorphicTheme.textPrimary)
                        Text("右下の+から募集を作れます")
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }

                    Spacer()
                }
                .padding(14)
                .neumorphicConvex(cornerRadius: 14, padding: 0)
            } else {
                LazyVStack(spacing: 12) {
                    ForEach(myEvents) { event in
                        EventCardView(event: event) {
                            store.joinEventChat(for: event) { thread in
                                if let thread {
                                    selectedThread = thread
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // MARK: - 空きコマ

    private var timetableSection: some View {
        VStack(alignment: .leading, spacing: 16) {
            NeumorphicSectionHeader(
                title: "空きコマ登録",
                subtitle: "月〜金 × 1〜5限（タップでオン/オフ）"
            )

            if let today = Weekday.from() {
                HStack(spacing: 8) {
                    Image(systemName: "calendar")
                        .foregroundStyle(NeumorphicTheme.accent)
                    Text("今日は\(today.fullName)です")
                        .font(.subheadline)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }
                .padding(.horizontal, 4)
            } else {
                Text("土日はマッチング対象外です。平日の空きコマを登録しておきましょう。")
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                    .padding(.horizontal, 4)
            }

            TimetableGrid(
                freePeriods: store.freePeriods,
                onToggle: { weekday, period in
                    store.toggleFreePeriod(weekday: weekday, period: period)
                }
            )
            .padding(16)
            .neumorphicConvex(cornerRadius: 20, padding: 0)

            Text("ホームは「今日」の空きコマと一致する募集、募集中は登録した全ての空きコマと一致する募集が表示されます。")
                .font(.caption)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .padding(.horizontal, 4)
        }
    }

    private var profileNickname: String {
        let n = store.profile.nickname.trimmingCharacters(in: .whitespaces)
        return n.isEmpty ? "プロフィール未設定" : n
    }
}

#Preview {
    MyPageView()
        .environment(AppStore())
}
