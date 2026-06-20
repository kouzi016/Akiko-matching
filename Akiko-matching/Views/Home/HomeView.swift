import SwiftUI

private enum HomeFeedMode: String, CaseIterable, Identifiable {
    case today = "今日"
    case allDays = "すべての日"

    var id: String { rawValue }
}

struct HomeView: View {
    @Environment(AppStore.self) private var store
    @State private var genreFilter: EventGenre?
    @State private var feedMode: HomeFeedMode = .today

    private var displayedEvents: [MatchEvent] {
        switch feedMode {
        case .today:
            return store.eventsMatchingTodayFreeSlots(genreFilter: genreFilter)
        case .allDays:
            return store.eventsInMyFreeSlots(genreFilter: genreFilter)
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("表示", selection: $feedMode) {
                    ForEach(HomeFeedMode.allCases) { mode in
                        Text(mode.rawValue).tag(mode)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.horizontal, 20)
                .padding(.top, 12)
                .padding(.bottom, 4)

                EventFeedView(
                    events: displayedEvents,
                    genreFilter: $genreFilter,
                    banner: AnyView(homeBanner),
                    scrollToTopTrigger: store.homeScrollToTopTrigger
                )
            }
            .neumorphicScreen()
            .navigationTitle(feedMode.rawValue)
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
        }
    }

    @ViewBuilder
    private var homeBanner: some View {
        if feedMode == .allDays {
            bannerText(
                icon: "calendar",
                title: "すべての日",
                message: "自分の空きコマに合う募集を表示中"
            )
        } else if let today = Weekday.from() {
            let periods = store.freePeriods(for: today)
            if periods.isEmpty {
                bannerText(
                    icon: "calendar.badge.plus",
                    title: "\(today.fullName)の空きコマ",
                    message: "未登録"
                )
            } else {
                let periodText = periods.map { "\($0)限" }.joined(separator: "・")
                bannerText(
                    icon: "clock.badge.checkmark",
                    title: "\(today.fullName)の空きコマ",
                    message: periodText
                )
            }
        } else {
            bannerText(
                icon: "calendar.badge.exclamationmark",
                title: "週末",
                message: "平日の空きコマを登録しておきましょう"
            )
        }
    }

    private func bannerText(icon: String, title: String, message: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icon)
                .font(.headline)
                .foregroundStyle(NeumorphicTheme.freeSlot)
                .frame(width: 36, height: 36)
                .background(NeumorphicTheme.freeSlot.opacity(0.10))
                .clipShape(Circle())
            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                Text(message)
                    .font(.headline)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
            }
            Spacer()
        }
        .padding(14)
        .neumorphicConvex(cornerRadius: 14, padding: 0)
        .padding(.horizontal, 20)
        .padding(.bottom, 8)
    }
}

#Preview {
    HomeView()
        .environment(AppStore())
}
