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
                    filterHeader

                    Picker("表示モード", selection: $filterMode) {
                        Text("空きコマ一致").tag(RecruitingFilterMode.matching)
                        Text("すべて").tag(RecruitingFilterMode.all)
                    }
                    .pickerStyle(.segmented)
                    .padding(.horizontal, 20)
                    .padding(.top, 8)
                    .padding(.bottom, 4)

                    EventFeedView(
                        events: displayedEvents,
                        genreFilter: $genreFilter,
                        banner: filterMode == .matching ? AnyView(recruitingBanner) : nil,
                        showOpenChatButton: true,
                        scrollToTopTrigger: store.recruitingScrollToTopTrigger
                    )
                }
            }
            .neumorphicScreen()
            .navigationTitle("探す")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
        }
    }

    private var filterHeader: some View {
        HStack(spacing: 10) {
            Image(systemName: "line.3.horizontal.decrease.circle.fill")
                .foregroundStyle(NeumorphicTheme.accent)
            VStack(alignment: .leading, spacing: 2) {
                Text("絞り込み")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                Text(filterDescription)
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.textSecondary)
                    .lineLimit(1)
            }
            Spacer()
        }
        .padding(.horizontal, 20)
        .padding(.top, 12)
    }

    private var filterDescription: String {
        let modeText = filterMode == .matching ? "自分の空きコマに一致" : "すべての募集"
        if let genreFilter {
            return "\(modeText) · \(genreFilter.rawValue)"
        }
        return "\(modeText) · 全ジャンル"
    }

    @ViewBuilder
    private var recruitingBanner: some View {
        if store.freePeriods.isEmpty {
            HStack(spacing: 8) {
                Image(systemName: "calendar.badge.plus")
                    .foregroundStyle(NeumorphicTheme.freeSlot)
                Text("空きコマ未登録")
            }
            .font(.caption.weight(.semibold))
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .neumorphicConvex(cornerRadius: 14, padding: 0)
            .padding(.horizontal, 20)
            .padding(.bottom, 8)
        } else {
            HStack(spacing: 8) {
                Image(systemName: "list.bullet")
                    .foregroundStyle(NeumorphicTheme.freeSlot)
                Text("空きコマ \(store.freePeriods.count)コマ · 募集 \(displayedEvents.count)件")
            }
            .font(.caption.weight(.semibold))
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .neumorphicConvex(cornerRadius: 14, padding: 0)
            .padding(.horizontal, 20)
            .padding(.bottom, 8)
        }
    }
}

#Preview {
    RecruitingView()
        .environment(AppStore())
}
