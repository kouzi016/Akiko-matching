import SwiftUI

struct RecruitingView: View {
    @Environment(AppStore.self) private var store
    @State private var genreFilter: EventGenre?
    @State private var dateFilter: EventDateFilter = .all
    @State private var selectedDate = Date()
    @State private var availabilityFilter: EventAvailabilityFilter = .all
    @State private var campusFilter: EventCampusFilter = .myCampus
    @State private var didApplyDefaultCampusFilter = false
    @State private var showFilterSheet = false

    private var displayedEvents: [MatchEvent] {
        store.filteredEvents(
            genreFilter: genreFilter,
            dateFilter: dateFilter,
            availabilityFilter: availabilityFilter,
            campusFilter: campusFilter
        )
    }

    var body: some View {
        NavigationStack {
            ZStack {
                VStack(spacing: 0) {
                    filterHeader

                    EventFeedView(
                        events: displayedEvents,
                        genreFilter: $genreFilter,
                        banner: AnyView(recruitingBanner),
                        showOpenChatButton: true,
                        scrollToTopTrigger: store.recruitingScrollToTopTrigger
                    )
                }
            }
            .neumorphicScreen()
            .navigationTitle("探す")
            .navigationBarTitleDisplayMode(.inline)
            .onAppear {
                applyDefaultCampusFilterIfNeeded()
            }
            .sheet(isPresented: $showFilterSheet) {
                filterSheet
                    .presentationDetents([.medium, .large])
                    .presentationDragIndicator(.visible)
            }
        }
    }

    private var filterHeader: some View {
        HStack(spacing: 12) {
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
            Button {
                showFilterSheet = true
            } label: {
                Label("絞り込み", systemImage: "line.3.horizontal.decrease.circle.fill")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(NeumorphicTheme.accent)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 8)
                    .background(NeumorphicTheme.accent.opacity(0.10))
                    .clipShape(Capsule())
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 20)
        .padding(.top, 12)
        .padding(.bottom, 4)
    }

    private var filterDescription: String {
        let campusText = campusFilter.label(profileCampus: store.profile.campus)
        let dateText = dateFilter.label
        let availabilityText = availabilityFilter.rawValue
        if let genreFilter {
            return "\(campusText) · \(dateText) · \(availabilityText) · \(genreFilter.rawValue)"
        }
        return "\(campusText) · \(dateText) · \(availabilityText)"
    }

    @ViewBuilder
    private var recruitingBanner: some View {
        HStack(spacing: 8) {
            Image(systemName: "list.bullet")
                .foregroundStyle(NeumorphicTheme.freeSlot)
            Text("\(filterDescription) · \(displayedEvents.count)件")
                .lineLimit(2)
        }
        .font(.caption.weight(.semibold))
        .foregroundStyle(NeumorphicTheme.textSecondary)
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .neumorphicConvex(cornerRadius: 14, padding: 0)
        .padding(.horizontal, 20)
        .padding(.bottom, 8)
    }

    private var filterSheet: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 22) {
                    filterSection(title: "日付") {
                        HStack(spacing: 8) {
                            filterChip("本日", isSelected: dateFilter == .today) {
                                dateFilter = .today
                            }
                            filterChip("日付を指定", isSelected: isSpecificDateFilter) {
                                dateFilter = .specific(selectedDate)
                            }
                            filterChip("すべて", isSelected: dateFilter == .all) {
                                dateFilter = .all
                            }
                        }

                        if isSpecificDateFilter {
                            DatePicker("日付", selection: $selectedDate, in: Date()..., displayedComponents: .date)
                                .datePickerStyle(.compact)
                                .onChange(of: selectedDate) { _, newValue in
                                    dateFilter = .specific(newValue)
                                }
                        }
                    }

                    filterSection(title: "空きコマ") {
                        HStack(spacing: 8) {
                            ForEach(EventAvailabilityFilter.allCases) { filter in
                                filterChip(filter.rawValue, isSelected: availabilityFilter == filter) {
                                    availabilityFilter = filter
                                }
                            }
                        }
                    }

                    filterSection(title: "キャンパス") {
                        campusFilterChips
                    }
                }
                .padding(20)
            }
            .neumorphicScreen()
            .navigationTitle("絞り込み")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("完了") {
                        showFilterSheet = false
                    }
                }
            }
        }
    }

    private var isSpecificDateFilter: Bool {
        if case .specific = dateFilter { return true }
        return false
    }

    private var campusFilterChips: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(orderedCampusFilters, id: \.id) { filter in
                    filterChip(filter.label(profileCampus: store.profile.campus), isSelected: campusFilter == filter) {
                        campusFilter = filter
                    }
                }
            }
        }
    }

    private var orderedCampusFilters: [EventCampusFilter] {
        let campuses = orderedCampuses.map { EventCampusFilter.campus($0) }
        return campuses + [.all]
    }

    private var orderedCampuses: [Campus] {
        let all = Campus.allCases
        guard let campus = store.profile.campus else { return all }
        return [campus] + all.filter { $0 != campus }
    }

    private func filterSection<Content: View>(title: String, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(NeumorphicTheme.textSecondary)
            content()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .neumorphicConvex(cornerRadius: 16, padding: 0)
    }

    private func filterChip(_ title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.caption.weight(.semibold))
                .foregroundStyle(isSelected ? Color.white : NeumorphicTheme.textPrimary)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(isSelected ? AnyShapeStyle(NeumorphicTheme.accent) : AnyShapeStyle(NeumorphicTheme.base))
                .clipShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private func applyDefaultCampusFilterIfNeeded() {
        guard !didApplyDefaultCampusFilter else { return }
        didApplyDefaultCampusFilter = true

        if let campus = store.profile.campus {
            campusFilter = .campus(campus)
        } else {
            campusFilter = .all
        }
    }
}

#Preview {
    RecruitingView()
        .environment(AppStore())
}
