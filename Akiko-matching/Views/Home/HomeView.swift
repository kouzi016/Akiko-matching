import SwiftUI

struct HomeView: View {
    @Environment(AppStore.self) private var store
    @State private var genreFilter: EventGenre?

    private var matchedEvents: [MatchEvent] {
        store.eventsMatchingTodayFreeSlots(genreFilter: genreFilter)
    }

    var body: some View {
        NavigationStack {
            EventFeedView(
                events: matchedEvents,
                genreFilter: $genreFilter,
                banner: AnyView(homeBanner)
            )
            .navigationTitle("ホーム")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
        }
    }

    @ViewBuilder
    private var homeBanner: some View {
        if let today = Weekday.from() {
            let periods = store.freePeriods(for: today)
            if periods.isEmpty {
                bannerText(
                    icon: "calendar.badge.plus",
                    message: "今日（\(today.fullName)）の空きコマが未登録です。マイページで設定してください。"
                )
            } else {
                let periodText = periods.map { "\($0)限" }.joined(separator: "・")
                bannerText(
                    icon: "clock.badge.checkmark",
                    message: "今日の空き（\(periodText)）と一致する募集 · 「参加」で個人チャット"
                )
            }
        } else {
            bannerText(
                icon: "calendar.badge.exclamationmark",
                message: "土日はホームに募集は表示されません。平日の空きコマを登録しておきましょう。"
            )
        }
    }

    private func bannerText(icon: String, message: String) -> some View {
        HStack(spacing: 8) {
            Image(systemName: icon)
                .foregroundStyle(NeumorphicTheme.accent)
            Text(message)
        }
        .font(.caption)
        .foregroundStyle(NeumorphicTheme.textSecondary)
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 20)
        .padding(.bottom, 4)
    }
}

#Preview {
    HomeView()
        .environment(AppStore())
}
