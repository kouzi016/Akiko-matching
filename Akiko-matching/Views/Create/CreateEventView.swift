import SwiftUI

struct CreateEventView: View {
    @Environment(AppStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    var editEvent: MatchEvent? // 追加: 編集モード用
    var initialLocationName: String?
    var initialLatitude: Double?
    var initialLongitude: Double?

    @State private var isToday = true
    @State private var selectedDate = Date()
    @State private var selectedWeekday: Weekday = Weekday.from() ?? .monday
    @State private var selectedPeriods: Set<Int> = []
    @State private var selectedGenres: Set<EventGenre> = []
    @State private var descriptionText = ""
    @State private var maxParticipants = 2
    @State private var isGuerrilla = false
    @State private var didPost = false
    @State private var isSubmitting = false
    @State private var errorMessage: String?
    
    // 場所
    @State private var locationName: String?
    @State private var latitude: Double?
    @State private var longitude: Double?
    @State private var showingPlaceSearch = false

    private let periods = Array(1...5)

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    slotSection
                    descriptionSection
                    locationSection
                    genreSection
                    participantSection

                    NeumorphicButton(
                        title: submitButtonTitle,
                        systemImage: "paperplane.fill",
                        isDisabled: !canPost || isSubmitting,
                        action: postEvent
                    )
                }
                .padding(20)
            }
            .neumorphicScreen()
            .navigationTitle(editEvent != nil ? "募集を編集" : "募集を投稿")
            .navigationBarTitleDisplayMode(.inline)
            .toolbarColorScheme(.light, for: .navigationBar)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("キャンセル") {
                        dismiss()
                    }
                    .foregroundStyle(NeumorphicTheme.accent)
                }
            }
            .onAppear {
                if let editEvent = editEvent {
                    isGuerrilla = editEvent.isGuerrilla
                    if let d = editEvent.eventDate {
                        isToday = Calendar.current.isDateInToday(d)
                        selectedDate = d
                    }
                    selectedWeekday = editEvent.weekday
                    selectedPeriods = Set(editEvent.periods.isEmpty ? [editEvent.period] : editEvent.periods)
                    selectedGenres = Set(editEvent.genres)
                    descriptionText = editEvent.description
                    maxParticipants = editEvent.maxParticipants
                    locationName = editEvent.locationName
                    latitude = editEvent.latitude
                    longitude = editEvent.longitude
                } else {
                    if let locName = initialLocationName {
                        locationName = locName
                        latitude = initialLatitude
                        longitude = initialLongitude
                    }
                    if let today = Weekday.from() {
                        selectedWeekday = today
                    }
                    syncPeriodToFreeSlot(for: selectedWeekday)
                }
            }
            .alert("投稿しました", isPresented: $didPost) {
                Button("OK") {
                    descriptionText = ""
                    selectedGenres = []
                    dismiss()
                }
            } message: {
                if isGuerrilla {
                    Text("ゲリラ募集（今から1時間）を公開しました！")
                } else {
                    let sorted = Array(selectedPeriods).sorted()
                    let strings = sorted.map { "\($0)限" }.joined(separator: "・")
                    Text("\(selectedWeekday.fullName) \(strings)の募集を公開しました。")
                }
            }
            .alert("保存できませんでした", isPresented: Binding(
                get: { errorMessage != nil },
                set: { if !$0 { errorMessage = nil } }
            )) {
                Button("OK", role: .cancel) { }
            } message: {
                Text(errorMessage ?? "時間をおいてもう一度お試しください。")
            }
            .sheet(isPresented: $showingPlaceSearch) {
                PlaceSearchView(mode: .selection) { name, lat, lon in
                    self.locationName = name
                    self.latitude = lat
                    self.longitude = lon
                }
            }
        }
    }

    // MARK: - Sections

    private var slotSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                NeumorphicSectionHeader(title: "いつ空いてる？")
                Spacer()
                Toggle("ゲリラ投稿", isOn: $isGuerrilla)
                    .tint(NeumorphicTheme.accent)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(NeumorphicTheme.textPrimary)
            }

            if isGuerrilla {
                Text("今から1時間だけ表示されます。")
                    .font(.caption)
                    .foregroundStyle(NeumorphicTheme.warning)
                    .padding(.bottom, 4)
            } else {
                VStack(alignment: .leading, spacing: 16) {
                    Text("日付")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)

                    HStack {
                        Button {
                            isToday = true
                            selectedDate = Date()
                            updateWeekdayFromDate()
                        } label: {
                            Text("今日")
                                .font(.subheadline.bold())
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .foregroundStyle(isToday ? Color.white : NeumorphicTheme.textPrimary)
                                .background(
                                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                                        .fill(isToday ? NeumorphicTheme.accent : NeumorphicTheme.base)
                                )
                        }
                        .buttonStyle(.plain)

                        Button {
                            isToday = false
                        } label: {
                            Text("日付を指定")
                                .font(.subheadline.bold())
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 10)
                                .foregroundStyle(!isToday ? Color.white : NeumorphicTheme.textPrimary)
                                .background(
                                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                                        .fill(!isToday ? NeumorphicTheme.accent : NeumorphicTheme.base)
                                )
                        }
                        .buttonStyle(.plain)
                    }

                    if !isToday {
                        DatePicker("日付を選択", selection: $selectedDate, displayedComponents: .date)
                            .datePickerStyle(.compact)
                            .onChange(of: selectedDate) { _, _ in
                                updateWeekdayFromDate()
                            }
                    }

                    Text("曜日: \(selectedWeekday.fullName)")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.accent)
                }

                VStack(alignment: .leading, spacing: 8) {
                    Text("時限")
                        .font(.caption)
                        .foregroundStyle(NeumorphicTheme.textSecondary)

                    PeriodPickerRow(
                        periods: periods,
                        selectedPeriods: $selectedPeriods,
                        isFreePeriod: { period in
                            store.isFree(weekday: selectedWeekday, period: period)
                        }
                    )

                    if store.freePeriods(for: selectedWeekday).isEmpty {
                        Text("この曜日の空きコマは未登録（マイページで設定）")
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    } else {
                        Label("緑色 = 登録済みの空きコマ", systemImage: "checkmark.circle.fill")
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.freeSlot)
                    }
                }
            }
        }
        .padding(18)
        .neumorphicConvex(cornerRadius: 20, padding: 0)
    }

    private var participantSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            NeumorphicSectionHeader(title: "人数", subtitle: "自分を含めた最大人数")

            Stepper(value: $maxParticipants, in: 2...10) {
                Text("最大 \(maxParticipants) 人")
                    .font(.body.weight(.medium))
                    .foregroundStyle(NeumorphicTheme.textPrimary)
            }
            .padding(.horizontal, 8)
        }
        .padding(18)
        .neumorphicConvex(cornerRadius: 20, padding: 0)
    }

    private var weekdayPicker: some View {
        HStack(spacing: 6) {
            ForEach(Weekday.allCases) { day in
                let isSelected = selectedWeekday == day
                Button {
                    selectedWeekday = day
                    syncPeriodToFreeSlot(for: day)
                } label: {
                    Text(day.shortName)
                        .font(.subheadline.weight(isSelected ? .bold : .medium))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .foregroundStyle(isSelected ? Color.white : NeumorphicTheme.textPrimary)
                        .background(
                            Group {
                                if isSelected {
                                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                                        .fill(NeumorphicTheme.accent)
                                } else {
                                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                                        .fill(NeumorphicTheme.base)
                                        .shadow(color: NeumorphicTheme.highlight, radius: 3, x: -2, y: -2)
                                        .shadow(color: NeumorphicTheme.shadow, radius: 3, x: 2, y: 2)
                                }
                            }
                        )
                }
                .buttonStyle(.plain)
            }
        }
    }

    private var genreSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            NeumorphicSectionHeader(title: "ジャンル", subtitle: "複数選択できます")
            
            VStack(spacing: 12) {
                ForEach(EventGenre.allCases) { genre in
                    GenreToggleRow(
                        genre: genre,
                        isOn: selectedGenres.contains(genre),
                        action: {
                            if selectedGenres.contains(genre) {
                                selectedGenres.remove(genre)
                            } else {
                                selectedGenres.insert(genre)
                            }
                        }
                    )
                }
            }
        }
        .padding(18)
        .neumorphicConvex(cornerRadius: 20, padding: 0)
    }

    private var locationSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                NeumorphicSectionHeader(title: "場所", subtitle: "任意")
                Spacer()
                if locationName != nil {
                    Button(action: {
                        locationName = nil
                        latitude = nil
                        longitude = nil
                    }) {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundStyle(.secondary)
                    }
                }
            }
            
            Button(action: {
                showingPlaceSearch = true
            }) {
                HStack {
                    Image(systemName: "mappin.and.ellipse")
                        .foregroundStyle(NeumorphicTheme.accent)
                    
                    if let locName = locationName {
                        Text(locName)
                            .foregroundStyle(NeumorphicTheme.textPrimary)
                    } else {
                        Text("場所を追加する...")
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                    
                    Spacer()
                    
                    Image(systemName: "chevron.right")
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }
                .padding(16)
                .neumorphicConcave(cornerRadius: 16, isActive: false)
            }
            .buttonStyle(.plain)
        }
        .padding(18)
        .neumorphicConvex(cornerRadius: 20, padding: 0)
    }

    private var descriptionSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            NeumorphicSectionHeader(title: "何をする？", subtitle: "募集の内容を自分の言葉で書きます")
            NeumorphicTextField(
                placeholder: "例：〇〇カフェに一緒に行ける人",
                text: $descriptionText,
                axis: .vertical,
                lineLimit: 3...6
            )
        }
        .padding(18)
        .neumorphicConvex(cornerRadius: 20, padding: 0)
    }

    private var canPost: Bool {
        (isGuerrilla || !selectedPeriods.isEmpty) &&
        !selectedGenres.isEmpty &&
        !descriptionText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    private var submitButtonTitle: String {
        if isSubmitting {
            return editEvent != nil ? "更新中..." : "投稿中..."
        }
        return editEvent != nil ? "更新する" : "投稿する"
    }

    private func syncPeriodToFreeSlot(for weekday: Weekday) {
        let free = store.freePeriods(for: weekday)
        if !selectedPeriods.isDisjoint(with: Set(free)) { return }
        if let first = free.first {
            selectedPeriods = [first]
        } else {
            selectedPeriods = []
        }
    }
    
    private func updateWeekdayFromDate() {
        if let w = Weekday.from(date: selectedDate) {
            selectedWeekday = w
            syncPeriodToFreeSlot(for: w)
        }
    }

    private func postEvent() {
        guard !isSubmitting else { return }
        isSubmitting = true
        errorMessage = nil

        if let edit = editEvent {
            var updated = edit
            updated.isGuerrilla = isGuerrilla
            updated.eventDate = isGuerrilla ? Date() : selectedDate
            updated.weekday = selectedWeekday
            
            let sortedPeriods = Array(selectedPeriods).sorted()
            updated.period = isGuerrilla ? 1 : (sortedPeriods.first ?? 1)
            updated.periods = isGuerrilla ? [] : sortedPeriods
            
            updated.genres = Array(selectedGenres)
            updated.description = descriptionText.trimmingCharacters(in: .whitespacesAndNewlines)
            updated.maxParticipants = maxParticipants
            updated.currentParticipants = min(edit.currentParticipants, maxParticipants)
            
            if isGuerrilla {
                updated.expireAt = Date().addingTimeInterval(60 * 60)
            } else if let eventDate = updated.eventDate {
                let calendar = Calendar.current
                updated.expireAt = calendar.date(bySettingHour: 23, minute: 59, second: 59, of: eventDate)
            }
            
            updated.locationName = locationName
            updated.latitude = latitude
            updated.longitude = longitude
            
            FirestoreManager.shared.updateEvent(updated) { error in
                isSubmitting = false
                if let error = error {
                    print("Error updating event: \(error)")
                    errorMessage = error.localizedDescription
                    return
                }
                didPost = true
            }
        } else {
            store.postEvent(
                eventDate: isGuerrilla ? Date() : selectedDate,
                weekday: selectedWeekday,
                periods: isGuerrilla ? [] : Array(selectedPeriods).sorted(),
                genres: Array(selectedGenres),
                description: descriptionText.trimmingCharacters(in: .whitespacesAndNewlines),
                maxParticipants: maxParticipants,
                isGuerrilla: isGuerrilla,
                locationName: locationName,
                latitude: latitude,
                longitude: longitude
            ) { error in
                isSubmitting = false
                if let error = error {
                    errorMessage = error.localizedDescription
                    return
                }
                didPost = true
            }
        }
    }
}

// MARK: - ジャンルトグル

private struct GenreToggleRow: View {
    let genre: EventGenre
    let isOn: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                Label(genre.rawValue, systemImage: genre.icon)
                    .foregroundStyle(NeumorphicTheme.textPrimary)
                Spacer()
                Image(systemName: isOn ? "checkmark.circle.fill" : "circle")
                    .foregroundStyle(isOn ? NeumorphicTheme.accent : NeumorphicTheme.textSecondary)
            }
            .padding(12)
            .neumorphicConcave(cornerRadius: 12, isActive: isOn)
        }
        .buttonStyle(.plain)
    }
}

// MARK: - 時限選択

private struct PeriodPickerRow: View {
    let periods: [Int]
    @Binding var selectedPeriods: Set<Int>
    let isFreePeriod: (Int) -> Bool

    var body: some View {
        HStack(spacing: 8) {
            ForEach(periods, id: \.self) { period in
                let isFree = isFreePeriod(period)
                let isSelected = selectedPeriods.contains(period)

                Button {
                        if isSelected {
                            selectedPeriods.remove(period)
                    } else {
                        if selectedPeriods.isEmpty {
                            selectedPeriods.insert(period)
                        } else if selectedPeriods.count == 1 {
                            let current = selectedPeriods.first!
                            if abs(current - period) == 1 {
                                selectedPeriods.insert(period)
                            } else {
                                // 連続していない場合は、新しく選んだ1コマのみにする
                                selectedPeriods = [period]
                            }
                        } else {
                            // 既に2コマ選択されている場合は、新しく選んだ1コマのみにする
                            selectedPeriods = [period]
                        }
                    }
                } label: {
                    Text("\(period)限")
                        .font(.subheadline.weight(isSelected ? .bold : .medium))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                        .foregroundStyle(foreground(isFree: isFree, isSelected: isSelected))
                        .background(cellBackground(isFree: isFree, isSelected: isSelected))
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                }
                .buttonStyle(.plain)
            }
        }
    }

    @ViewBuilder
    private func cellBackground(isFree: Bool, isSelected: Bool) -> some View {
        if isSelected {
            RoundedRectangle(cornerRadius: 10, style: .continuous)
                .fill(isFree ? NeumorphicTheme.freeSlot : NeumorphicTheme.accent)
        } else if isFree {
            RoundedRectangle(cornerRadius: 10, style: .continuous)
                .fill(NeumorphicTheme.freeSlot.opacity(0.08))
                .overlay(
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .stroke(NeumorphicTheme.freeSlot.opacity(0.6), lineWidth: 1.5)
                )
        } else {
            RoundedRectangle(cornerRadius: 10, style: .continuous)
                .fill(NeumorphicTheme.surface)
                .overlay(
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .stroke(NeumorphicTheme.baseDark, lineWidth: 1)
                )
        }
    }

    private func foreground(isFree: Bool, isSelected: Bool) -> Color {
        if isSelected { return .white }
        if isFree { return NeumorphicTheme.freeSlot }
        return NeumorphicTheme.textPrimary
    }
}

#Preview {
    CreateEventView()
        .environment(AppStore())
}
