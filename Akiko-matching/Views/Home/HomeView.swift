import SwiftUI

struct HomeView: View {
    @Environment(AppStore.self) private var store
    @State private var genreFilter: EventGenre?

    private var displayedEvents: [MatchEvent] {
        store.eventsMatchingTodayFreeSlots(genreFilter: genreFilter)
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                EventFeedView(
                    events: displayedEvents,
                    genreFilter: $genreFilter,
                    banner: AnyView(homeBanner),
                    scrollToTopTrigger: store.homeScrollToTopTrigger
                )
            }
            .neumorphicScreen()
            .navigationTitle("今日")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    @ViewBuilder
    private var homeBanner: some View {
        if let today = Weekday.from() {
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
