import SwiftUI

struct MainTabView: View {
    init() {
        let appearance = UITabBarAppearance()
        appearance.configureWithOpaqueBackground()
        appearance.backgroundColor = UIColor(NeumorphicTheme.surface)

        appearance.stackedLayoutAppearance.normal.iconColor = UIColor(NeumorphicTheme.textSecondary)
        appearance.stackedLayoutAppearance.normal.titleTextAttributes = [
            .foregroundColor: UIColor(NeumorphicTheme.textSecondary)
        ]
        appearance.stackedLayoutAppearance.selected.iconColor = UIColor(NeumorphicTheme.accent)
        appearance.stackedLayoutAppearance.selected.titleTextAttributes = [
            .foregroundColor: UIColor(NeumorphicTheme.accent)
        ]

        UITabBar.appearance().standardAppearance = appearance
        UITabBar.appearance().scrollEdgeAppearance = appearance

        let navAppearance = UINavigationBarAppearance()
        navAppearance.configureWithOpaqueBackground()
        navAppearance.backgroundColor = UIColor(NeumorphicTheme.base)
        navAppearance.titleTextAttributes = [.foregroundColor: UIColor(NeumorphicTheme.textPrimary)]
        navAppearance.largeTitleTextAttributes = [.foregroundColor: UIColor(NeumorphicTheme.textPrimary)]

        UINavigationBar.appearance().standardAppearance = navAppearance
        UINavigationBar.appearance().scrollEdgeAppearance = navAppearance
        UINavigationBar.appearance().compactAppearance = navAppearance
    }

    @Environment(AppStore.self) private var store
    @State private var isShowingCreate = false

    var body: some View {
        ZStack(alignment: .bottom) {
            TabView(selection: selectedTabBinding) {
                HomeView()
                    .tabItem {
                        Label("ホーム", systemImage: "house.fill")
                    }
                    .tag(0)

                RecruitingView()
                    .tabItem {
                        Label("探す", systemImage: "magnifyingglass")
                    }
                    .tag(1)

                MapTabView()
                    .tabItem {
                        Label("マップ", systemImage: "map.fill")
                    }
                    .tag(2)

                ChatListView()
                    .tabItem {
                        Label("チャット", systemImage: "bubble.left.and.bubble.right.fill")
                    }
                    .badge(store.totalUnreadCount > 0 ? store.totalUnreadCount : 0)
                    .tag(3)

                MyPageView()
                    .tabItem {
                        Label("マイページ", systemImage: "person.crop.circle")
                    }
                    .tag(4)
            }
            .tint(NeumorphicTheme.accent)

            if !store.isTabBarHidden && (store.selectedTab == 0 || store.selectedTab == 1) {
                VStack {
                    Spacer()
                    HStack {
                        Spacer()
                        Button {
                            isShowingCreate = true
                        } label: {
                            Image(systemName: "plus")
                                .font(.system(size: 26, weight: .bold))
                                .foregroundColor(.white)
                                .frame(width: 64, height: 64)
                                .background(
                                    NeumorphicTheme.accent
                                )
                                .clipShape(Circle())
                                .shadow(color: NeumorphicTheme.accent.opacity(0.28), radius: 10, x: 0, y: 5)
                        }
                        .padding(.trailing, 20)
                        .padding(.bottom, 70) // タブバーの上に浮かせる
                    }
                }
            }
        }
        .sheet(isPresented: $isShowingCreate) {
            CreateEventView()
        }
        .onReceive(NotificationCenter.default.publisher(for: NSNotification.Name("OpenChatThread"))) { notification in
            if let threadIdString = notification.object as? String,
               let threadId = UUID(uuidString: threadIdString) {
                // スレッドを見つけて activeChatThread にセット
                if let target = store.chatThreads.first(where: { $0.id == threadId }) {
                    store.activeChatThread = target
                } else {
                    store.activeChatThread = ChatThread(
                        id: threadId,
                        kind: .group,
                        openChatSlot: nil,
                        eventId: nil,
                        participantIDs: [],
                        partnerMemberId: nil,
                        partnerName: "",
                        partnerDepartment: "",
                        partnerProfileImageFilename: nil,
                        subtitle: "",
                        messages: [],
                        createdAt: Date()
                    )
                }
                // チャットタブに切り替え
                store.selectedTab = 3
            }
        }
        .onReceive(NotificationCenter.default.publisher(for: NSNotification.Name("ReplyChatThread"))) { notification in
            if let dict = notification.object as? [String: String],
               let threadIdString = dict["threadId"],
               let threadId = UUID(uuidString: threadIdString),
               let text = dict["text"] {
                store.sendMessage(threadID: threadId, text: text)
            }
        }
    }

    private var selectedTabBinding: Binding<Int> {
        Binding(
            get: { store.selectedTab },
            set: { newValue in
                if store.selectedTab == newValue {
                    switch newValue {
                    case 0:
                        store.homeScrollToTopTrigger = UUID()
                    case 1:
                        store.recruitingScrollToTopTrigger = UUID()
                    default:
                        break
                    }
                }

                store.selectedTab = newValue
            }
        )
    }
}

#Preview {
    MainTabView()
        .environment(AppStore())
}
