import SwiftUI

enum RecruitingFilterMode {
    case matching
    case all
}

struct RecruitingView: View {
    @Environment(AppStore.self) private var store
    @State private var genreFilter: EventGenre?
    @State private var filterMode: RecruitingFilterMode = .matching

    private var displayedEvents: [MatchEvent] {
        switch filterMode {
        case .matching:
            return store.eventsInMyFreeSlots(genreFilter: genreFilter)
        case .all:
            return store.allEventsFiltered(genreFilter: genreFilter)
        }
    }

    var body: some View {
        NavigationStack {
            ZStack {
                VStack(spacing: 0) {
                    Picker("表示モード", selection: $filterMode) {
                        Text("マッチする募集").tag(RecruitingFilterMode.matching)
                        Text("すべての募集").tag(RecruitingFilterMode.all)
                    }
                    .pickerStyle(.segmented)
                    .padding(.horizontal, 20)
                    .padding(.top, 8)
                    .padding(.bottom, 4)

                    EventFeedView(
                        events: displayedEvents,
                        genreFilter: $genreFilter,
                        banner: filterMode == .matching ? AnyView(recruitingBanner) : nil,
                        showOpenChatButton: true
                    )
                }
            }
            .neumorphicScreen()
            .navigationTitle("募集中")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
        }
    }

    @ViewBuilder
    private var recruitingBanner: some View {
        if store.freePeriods.isEmpty {
            HStack(spacing: 8) {
                Image(systemName: "calendar.badge.plus")
                    .foregroundStyle(NeumorphicTheme.accent)
                Text("空きコマを登録すると、一致する募集がここに表示されます")
            }
            .font(.caption)
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(.horizontal, 20)
            .padding(.bottom, 4)
        } else {
            HStack(spacing: 8) {
                Image(systemName: "list.bullet")
                    .foregroundStyle(NeumorphicTheme.accent)
                Text("登録した空きコマ（\(store.freePeriods.count)コマ）と一致する募集（\(displayedEvents.count)件）")
            }
            .font(.caption)
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(.horizontal, 20)
            .padding(.bottom, 4)
        }
    }
}

#Preview {
    RecruitingView()
        .environment(AppStore())
}
