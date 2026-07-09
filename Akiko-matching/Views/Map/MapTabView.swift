import SwiftUI
import MapKit
import CoreLocation

struct MapTabView: View {
    @Environment(AppStore.self) private var store
    
    // 東広島キャンパスをデフォルト位置とする
    @State private var position: MapCameraPosition = .region(MKCoordinateRegion(
        center: CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715),
        latitudinalMeters: 2000,
        longitudinalMeters: 2000
    ))
    
    @State private var showOpenChatSheet = false
    @State private var selectedGroupThread: ChatThread?
    @State private var searchQuery = ""
    @State private var activeQuickSearch = "募集中"
    @State private var lastSearchQuery = "募集中"
    @State private var searchResults: [MKMapItem] = []
    @State private var campusSearchResults: [CampusFacility] = []
    @State private var selectedCampusFilter: CampusType?
    @State private var eventGenreFilter: EventGenre?
    @State private var onlyMatchingFreeSlots = false
    
    enum MapItemSelection: Hashable {
        case event(MatchEvent)
        case place(MKMapItem)
        case campusFacility(CampusFacility)
    }
    @State private var selectedItem: MapItemSelection?
    @State private var visibleRegion: MKCoordinateRegion?
    @State private var showWideAreaAlert = false
    @State private var hasMovedMapSinceSearch = false
    @State private var isChangingCampusProgrammatically = false
    @Namespace var mapScope
    
    var eventsWithLocation: [MatchEvent] {
        store.firestoreEvents.filter { event in
            guard event.latitude != nil && event.longitude != nil else { return false }
            guard !store.blockedUserIDs.contains(event.hostId) && !store.blockedByIDs.contains(event.hostId) else { return false }
            guard isEventCurrentlyVisible(event) else { return false }

            if let eventGenreFilter {
                guard event.genres.contains(eventGenreFilter) else { return false }
            }

            if onlyMatchingFreeSlots {
                guard matchesMyFreeSlots(event) else { return false }
            }

            return true
        }
        .sorted { $0.createdAt > $1.createdAt }
    }

    private var isShowingEventMarkers: Bool {
        activeQuickSearch == "募集中" && campusSearchResults.isEmpty && searchResults.isEmpty
    }

    private var currentLocationBottomPadding: CGFloat {
        if selectedItem != nil { return 220 }
        return activeQuickSearch == "募集中" ? 330 : 210
    }

    private var shouldShowSearchThisAreaButton: Bool {
        selectedItem == nil &&
        hasMovedMapSinceSearch &&
        lastSearchQuery != "募集中" &&
        activeQuickSearch != "キャンパス"
    }
    
    var body: some View {
        NavigationStack {
            ZStack(alignment: .bottom) {
                Map(position: $position, selection: $selectedItem, scope: mapScope) {
                    if !campusSearchResults.isEmpty {
                        ForEach(campusSearchResults) { facility in
                            Marker(facility.name, systemImage: iconForFacility(facility.type), coordinate: facility.coordinate)
                                .tint(colorForFacility(facility.type))
                                .tag(MapItemSelection.campusFacility(facility))
                        }
                    } else if isShowingEventMarkers {
                        ForEach(eventsWithLocation) { event in
                            if let lat = event.latitude, let lon = event.longitude {
                                Marker(event.hostName + "の募集", coordinate: CLLocationCoordinate2D(latitude: lat, longitude: lon))
                                    .tint(NeumorphicTheme.accent)
                                    .tag(MapItemSelection.event(event))
                            }
                        }
                    } else {
                        // 検索結果のピン
                        ForEach(searchResults, id: \.self) { item in
                            Marker(item.name ?? "検索結果", coordinate: item.placemark.coordinate)
                                .tint(.red)
                                .tag(MapItemSelection.place(item))
                        }
                    }
                }
                .mapControls {
                    MapCompass()
                    MapScaleView()
                }
                .mapScope(mapScope)
                .onMapCameraChange(frequency: .onEnd) { context in
                    visibleRegion = context.region
                    if activeQuickSearch == "キャンパス" {
                        if isChangingCampusProgrammatically {
                            isChangingCampusProgrammatically = false
                        } else {
                            refreshCampusResultsForVisibleRegion()
                        }
                    }
                    if lastSearchQuery != "募集中" && activeQuickSearch != "キャンパス" {
                        hasMovedMapSinceSearch = true
                    }
                }
                .onChange(of: store.selectedMapLat) { _, newLat in
                    if let lat = newLat, let lon = store.selectedMapLon {
                        position = .region(MKCoordinateRegion(
                            center: CLLocationCoordinate2D(latitude: lat, longitude: lon),
                            latitudinalMeters: 300,
                            longitudinalMeters: 300
                        ))
                        // Reset so it only fires once
                        store.selectedMapLat = nil
                        store.selectedMapLon = nil
                        hasMovedMapSinceSearch = false
                    }
                }

                if shouldShowSearchThisAreaButton {
                    VStack {
                        Button {
                            rerunSearchInVisibleArea()
                        } label: {
                            Label("この範囲で検索", systemImage: "magnifyingglass")
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(NeumorphicTheme.accent)
                                .padding(.horizontal, 16)
                                .padding(.vertical, 10)
                                .background(.thickMaterial)
                                .clipShape(Capsule())
                                .shadow(color: Color.black.opacity(0.15), radius: 8, x: 0, y: 3)
                        }
                        .buttonStyle(.plain)
                        .padding(.top, 148)

                        Spacer()
                    }
                    .transition(.move(edge: .top).combined(with: .opacity))
                }
                
                // 現在地ボタン
                VStack {
                    Spacer()
                    HStack {
                        Spacer()
                        Button {
                            let manager = CLLocationManager()
                            if manager.authorizationStatus == .notDetermined {
                                manager.requestWhenInUseAuthorization()
                            }
                            position = .userLocation(fallback: .automatic)
                        } label: {
                            Image(systemName: "location.fill")
                                .font(.title3)
                                .foregroundStyle(NeumorphicTheme.accent)
                                .padding(12)
                                .background(.thickMaterial)
                                .clipShape(Circle())
                                .shadow(color: Color.black.opacity(0.15), radius: 5, x: 0, y: 2)
                        }
                        .padding(.trailing, 20)
                        .padding(.bottom, currentLocationBottomPadding)
                    }
                }
                
                // イベントが選択された時のポップアップカード
                if let selection = selectedItem {
                    switch selection {
                    case .event(let event):
                        EventCardView(event: event) {
                            store.joinEventChat(for: event) { thread in
                                if let thread = thread {
                                    selectedGroupThread = thread
                                }
                            }
                        }
                        .shadow(color: Color.black.opacity(0.15), radius: 10, x: 0, y: 5)
                        .padding(16)
                        .padding(.bottom, 60) // タブバーの分
                        .transition(.move(edge: .bottom).combined(with: .opacity))
                    case .place(let item):
                        // 場所が選択されたらシートを開く
                        Color.clear
                            .sheet(isPresented: Binding(
                                get: { selectedItem == .place(item) },
                                set: { if !$0 { selectedItem = nil } }
                            )) {
                                PlaceDetailView(mapItem: item)
                            }
                    case .campusFacility(let facility):
                        Color.clear
                            .sheet(isPresented: Binding(
                                get: { selectedItem == .campusFacility(facility) },
                                set: { if !$0 { selectedItem = nil } }
                            )) {
                                PlaceDetailView(campusFacility: facility)
                            }
                    }
                } else {
                    // 下部の検索UI (選択されていない時だけ表示)
                    VStack(spacing: 12) {
                        campusShortcutBar

                        if activeQuickSearch == "募集中" {
                            eventMatchFilterButton
                            eventGenreFilterBar
                        }

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 12) {
                                quickSearchButton(title: "募集中", icon: "person.2.fill")
                                quickSearchButton(title: "キャンパス", icon: "graduationcap.fill")
                                quickSearchButton(title: "カフェ", icon: "cup.and.saucer.fill")
                                quickSearchButton(title: "レストラン", icon: "fork.knife")
                                quickSearchButton(title: "公園", icon: "leaf.fill")
                            }
                            .padding(.horizontal, 20)
                        }
                        
                        HStack {
                            Image(systemName: "magnifyingglass")
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                            TextField("場所を検索...", text: $searchQuery)
                                .onSubmit {
                                    rerunSearchInVisibleArea()
                                }
                                .submitLabel(.search)

                            Button {
                                rerunSearchInVisibleArea()
                            } label: {
                                Image(systemName: "magnifyingglass.circle.fill")
                                    .font(.title3)
                                    .foregroundStyle(NeumorphicTheme.accent)
                            }
                            .buttonStyle(.plain)
                            
                            if !searchQuery.isEmpty {
                                Button(action: {
                                    searchQuery = ""
                                }) {
                                    Image(systemName: "xmark.circle.fill")
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }
                        .padding(12)
                        .background(.thickMaterial)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                        .shadow(color: Color.black.opacity(0.15), radius: 10, x: 0, y: 5)
                        .padding(.horizontal, 20)
                        .padding(.bottom, 16) // タブバーのすぐ上に配置
                    }
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .ignoresSafeArea(edges: .top)
            .navigationTitle("マップ")
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(item: $selectedGroupThread) { thread in
                ChatDetailView(threadID: thread.id)
            }
            .onAppear {
                selectedCampusFilter = selectedCampusFilter ?? store.profile.campus.map(campusType(for:)) ?? .higashiHiroshima
                performSearch(query: activeQuickSearch)

                // 初回にキャンパスに応じた位置に移動（今回は簡易的に東広島、余裕があれば設定に合わせる）
                if let campus = store.profile.campus {
                    let coordinate: CLLocationCoordinate2D
                    switch campus {
                    case .higashiHiroshima:
                        coordinate = CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715)
                    case .kasumi:
                        coordinate = CLLocationCoordinate2D(latitude: 34.380, longitude: 132.478)
                    case .higashiSenda:
                        coordinate = CLLocationCoordinate2D(latitude: 34.381, longitude: 132.457)
                    }
                    position = .region(MKCoordinateRegion(center: coordinate, latitudinalMeters: 2000, longitudinalMeters: 2000))
                }
            }
            .alert("検索範囲が広すぎます", isPresented: $showWideAreaAlert) {
                Button("OK", role: .cancel) { }
            } message: {
                Text("もう少し地図をズームしてから検索してください。")
            }
            .onChange(of: store.firestoreEvents) { oldEvents, newEvents in
                if case .event(let currentEvent) = selectedItem {
                    if !newEvents.contains(where: { $0.id == currentEvent.id }) {
                        selectedItem = nil
                    }
                }
            }
        }
    }
    
    private func quickSearchButton(title: String, icon: String) -> some View {
        let isSelected = activeQuickSearch == title
        return Button(action: {
            if isSelected {
                activeQuickSearch = "募集中"
                searchResults = []
                campusSearchResults = []
                selectedItem = nil
                performSearch(query: activeQuickSearch)
            } else {
                activeQuickSearch = title
                performSearch(query: title)
            }
        }) {
            HStack {
                Image(systemName: icon)
                Text(title)
            }
            .font(.caption.weight(.medium))
            .foregroundStyle(isSelected ? .white : NeumorphicTheme.textPrimary)
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            .background(isSelected ? AnyShapeStyle(NeumorphicTheme.accent) : AnyShapeStyle(.thickMaterial))
            .clipShape(Capsule())
            .shadow(color: Color.black.opacity(0.15), radius: 5, x: 0, y: 2)
        }
    }

    private var campusShortcutBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(orderedCampusTypes, id: \.self) { campus in
                    campusShortcutButton(campus)
                }
            }
            .padding(.horizontal, 20)
        }
    }

    private var orderedCampusTypes: [CampusType] {
        let allCampuses: [CampusType] = [.higashiHiroshima, .kasumi, .higashiSenda]
        let preferredCampus = store.profile.campus.map(campusType(for:))

        guard let preferredCampus else { return allCampuses }
        return [preferredCampus] + allCampuses.filter { $0 != preferredCampus }
    }

    private func campusShortcutButton(_ campus: CampusType) -> some View {
        let isSelected = selectedCampusFilter == campus

        return Button {
            jumpToCampus(campus)
        } label: {
            Text(campus.shortName)
                .font(.caption.weight(.semibold))
                .foregroundStyle(isSelected ? Color.white : NeumorphicTheme.textPrimary)
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .background(isSelected ? AnyShapeStyle(NeumorphicTheme.accent) : AnyShapeStyle(.thickMaterial))
                .clipShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private var eventGenreFilterBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                mapGenreFilterButton(title: "すべて", icon: "mappin.and.ellipse", isSelected: eventGenreFilter == nil) {
                    eventGenreFilter = nil
                    selectedItem = nil
                }

                ForEach(EventGenre.allCases) { genre in
                    mapGenreFilterButton(title: genre.rawValue, icon: genre.icon, isSelected: eventGenreFilter == genre) {
                        eventGenreFilter = eventGenreFilter == genre ? nil : genre
                        selectedItem = nil
                    }
                }
            }
            .padding(.horizontal, 20)
        }
    }

    private var eventMatchFilterButton: some View {
        Button {
            onlyMatchingFreeSlots.toggle()
            selectedItem = nil
        } label: {
            HStack(spacing: 8) {
                Image(systemName: onlyMatchingFreeSlots ? "checkmark.circle.fill" : "circle")
                    .foregroundStyle(onlyMatchingFreeSlots ? NeumorphicTheme.freeSlot : NeumorphicTheme.textSecondary)

                VStack(alignment: .leading, spacing: 2) {
                    Text("自分の空きコマに合う募集だけ")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                    Text(onlyMatchingFreeSlots ? "オン" : "オフ")
                        .font(.caption2)
                        .foregroundStyle(NeumorphicTheme.textSecondary)
                }

                Spacer()
            }
            .padding(12)
            .background(.thickMaterial)
            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
        .padding(.horizontal, 20)
    }

    private func mapGenreFilterButton(title: String, icon: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 5) {
                Image(systemName: icon)
                Text(title)
            }
            .font(.caption.weight(.semibold))
            .foregroundStyle(isSelected ? Color.white : NeumorphicTheme.textPrimary)
            .padding(.horizontal, 12)
            .padding(.vertical, 7)
            .background(isSelected ? AnyShapeStyle(NeumorphicTheme.accent) : AnyShapeStyle(.thickMaterial))
            .clipShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private func matchesMyFreeSlots(_ event: MatchEvent) -> Bool {
        if event.isGuerrilla {
            return true
        }

        guard !store.freePeriods.isEmpty else { return false }

        if !event.periods.isEmpty {
            return event.periods.allSatisfy { period in
                store.freePeriods.contains(FreePeriod(weekday: event.weekday, period: period))
            }
        }

        return store.freePeriods.contains(FreePeriod(weekday: event.weekday, period: event.period))
    }

    private func isEventCurrentlyVisible(_ event: MatchEvent, now: Date = Date()) -> Bool {
        if let expireAt = event.expireAt, expireAt < now {
            return false
        }

        guard !event.isGuerrilla, let eventDate = event.eventDate else {
            return true
        }

        return Calendar.current.startOfDay(for: eventDate) >= Calendar.current.startOfDay(for: now)
    }
    
    private func iconForFacility(_ type: CampusFacilityType) -> String {
        switch type {
        case .faculty: return "building.2.fill"
        case .cafeteria: return "fork.knife"
        case .shop: return "bag.fill"
        case .library: return "books.vertical.fill"
        case .gym: return "figure.run"
        case .ground: return "sportscourt.fill"
        case .support: return "pencil"
        case .hall: return "music.mic"
        case .other: return "mappin.and.ellipse"
        }
    }
    
    private func colorForFacility(_ type: CampusFacilityType) -> Color {
        switch type {
        case .faculty: return .blue
        case .cafeteria: return .orange
        case .shop: return .purple
        case .library: return .green
        case .gym: return .red
        case .ground: return .mint
        case .support: return .pink
        case .hall: return .indigo
        case .other: return .gray
        }
    }
    
    private func performSearch(query: String) {
        let trimmedQuery = query.trimmingCharacters(in: .whitespacesAndNewlines)
        lastSearchQuery = trimmedQuery

        if query == "募集中" {
            activeQuickSearch = "募集中"
            campusSearchResults = []
            searchResults = []
            selectedItem = nil
            hasMovedMapSinceSearch = false
            return
        }

        if query == "キャンパス" {
            activeQuickSearch = "キャンパス"
            searchResults = []
            selectedItem = nil
            selectedCampusFilter = selectedCampusFilter ?? store.profile.campus.map(campusType(for:)) ?? .higashiHiroshima
            if let campus = selectedCampusFilter {
                showCampus(campus)
            } else {
                refreshCampusResultsForVisibleRegion()
            }
            hasMovedMapSinceSearch = false
            return
        }

        if let localResults = localCampusSearchResults(for: query), !localResults.isEmpty {
            activeQuickSearch = query
            campusSearchResults = localResults
            searchResults = []
            selectedItem = nil
            focusFirstCampusResult()
            hasMovedMapSinceSearch = false
            return
        }
        
        if ["カフェ", "レストラン", "公園"].contains(query) {
            activeQuickSearch = query
        } else {
            activeQuickSearch = ""
        }
        campusSearchResults = []
        
        let request = MKLocalSearch.Request()
        let mapQuery = mapSearchQuery(for: query)
        request.naturalLanguageQuery = mapQuery
        
        let searchRegion: MKCoordinateRegion
        // 表示中のマップ範囲があればそこを、なければ現在のキャンパス周辺を検索範囲にする
        if let region = visibleRegion {
            searchRegion = region
        } else if let campus = store.profile.campus {
            let coordinate: CLLocationCoordinate2D
            switch campus {
            case .higashiHiroshima:
                coordinate = CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715)
            case .kasumi:
                coordinate = CLLocationCoordinate2D(latitude: 34.380, longitude: 132.478)
            case .higashiSenda:
                coordinate = CLLocationCoordinate2D(latitude: 34.381, longitude: 132.457)
            }
            searchRegion = MKCoordinateRegion(center: coordinate, latitudinalMeters: 3000, longitudinalMeters: 3000)
        } else {
            return
        }
        
        // 広すぎる場合は警告
        if searchRegion.span.latitudeDelta > 0.1 || searchRegion.span.longitudeDelta > 0.1 {
            showWideAreaAlert = true
            activeQuickSearch = "募集中"
            lastSearchQuery = "募集中"
            searchResults = []
            campusSearchResults = []
            return
        }
        
        request.region = searchRegion
        
        let search = MKLocalSearch(request: request)
        search.start { response, error in
            if let response = response {
                // 検索範囲内にあるものだけを厳密にフィルタリングする
                let centerLat = searchRegion.center.latitude
                let centerLon = searchRegion.center.longitude
                let deltaLat = searchRegion.span.latitudeDelta / 2.0
                let deltaLon = searchRegion.span.longitudeDelta / 2.0
                
                let boundedResults = response.mapItems.filter { item in
                    let lat = item.placemark.coordinate.latitude
                    let lon = item.placemark.coordinate.longitude
                    return abs(lat - centerLat) <= deltaLat && abs(lon - centerLon) <= deltaLon
                }

                searchResults = rankMapResults(
                    boundedResults,
                    originalQuery: query,
                    mapQuery: mapQuery,
                    center: searchRegion.center
                )
                hasMovedMapSinceSearch = false
            }
        }
    }

    private func rerunSearchInVisibleArea() {
        let trimmed = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        let query = trimmed.isEmpty ? activeQuickSearch : trimmed
        guard !query.isEmpty else { return }
        searchQuery = trimmed
        selectedItem = nil
        performSearch(query: query)
    }

    private func campusFacilities() -> [CampusFacility] {
        if activeQuickSearch == "キャンパス" {
            if let selectedCampusFilter {
                return CampusData.facilities.filter { $0.campus == selectedCampusFilter }
            }

            return campusFacilities(in: visibleRegion)
        }

        guard let campus = store.profile.campus else { return CampusData.facilities }
        return CampusData.facilities.filter { $0.campus == campusType(for: campus) }
    }

    private func campusFacilities(in region: MKCoordinateRegion?) -> [CampusFacility] {
        guard let region else {
            return CampusData.facilities
        }

        let centerLat = region.center.latitude
        let centerLon = region.center.longitude
        let deltaLat = region.span.latitudeDelta / 2.0
        let deltaLon = region.span.longitudeDelta / 2.0

        let visibleFacilities = CampusData.facilities.filter { facility in
            abs(facility.latitude - centerLat) <= deltaLat &&
            abs(facility.longitude - centerLon) <= deltaLon
        }

        return visibleFacilities.isEmpty ? CampusData.facilities : visibleFacilities
    }

    private func selectCampus(_ campus: CampusType) {
        selectedCampusFilter = campus
        activeQuickSearch = "キャンパス"
        searchResults = []
        selectedItem = nil
        showCampus(campus)
    }

    private func jumpToCampus(_ campus: CampusType) {
        let region = MKCoordinateRegion(
            center: campus.centerCoordinate,
            latitudinalMeters: campus.defaultMapSpanMeters,
            longitudinalMeters: campus.defaultMapSpanMeters
        )
        selectedCampusFilter = campus
        selectedItem = nil
        visibleRegion = region
        position = .region(region)

        if activeQuickSearch == "キャンパス" {
            showCampus(campus)
        } else if activeQuickSearch != "募集中" {
            let query = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? activeQuickSearch : searchQuery
            if !query.isEmpty {
                performSearch(query: query)
            }
        }
    }

    private func showCampus(_ campus: CampusType) {
        campusSearchResults = CampusData.facilities.filter { $0.campus == campus }
        isChangingCampusProgrammatically = true
        position = .region(MKCoordinateRegion(
            center: campus.centerCoordinate,
            latitudinalMeters: campus.defaultMapSpanMeters,
            longitudinalMeters: campus.defaultMapSpanMeters
        ))
        hasMovedMapSinceSearch = false
    }

    private func refreshCampusResultsForVisibleRegion() {
        selectedCampusFilter = nil
        searchResults = []
        selectedItem = nil
        campusSearchResults = campusFacilities(in: visibleRegion)
        hasMovedMapSinceSearch = false
    }

    private func localCampusSearchResults(for query: String) -> [CampusFacility]? {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }

        let normalizedQuery = normalize(trimmed)
        let facilities = campusFacilities()

        if shouldUseMapSearch(for: normalizedQuery) {
            return nil
        }

        let matches = facilities
            .map { facility in
                (facility: facility, score: localFacilityScore(facility, normalizedQuery: normalizedQuery))
            }
            .filter { $0.score > 0 }
            .sorted { lhs, rhs in
                if lhs.score != rhs.score { return lhs.score > rhs.score }
                return lhs.facility.name < rhs.facility.name
            }
            .map(\.facility)

        return matches.isEmpty ? nil : matches
    }

    private func localFacilityScore(_ facility: CampusFacility, normalizedQuery: String) -> Int {
        let names = [facility.name] + aliases(for: facility)
        var bestScore = 0

        for name in names {
            let normalizedName = normalize(name)
            if normalizedName == normalizedQuery {
                bestScore = max(bestScore, 100)
            } else if normalizedName.hasPrefix(normalizedQuery) {
                bestScore = max(bestScore, 80)
            } else if normalizedName.contains(normalizedQuery) {
                bestScore = max(bestScore, 60)
            }
        }

        return bestScore
    }

    private func shouldUseMapSearch(for normalizedQuery: String) -> Bool {
        let mapSearchTerms = [
            "カフェ", "cafe", "喫茶店",
            "レストラン", "restaurant",
            "食堂", "ご飯", "ごはん", "飯", "食事",
            "コンビニ", "conveniencestore",
            "本屋", "bookstore",
            "病院", "hospital",
            "薬局", "pharmacy"
        ]
        return mapSearchTerms.contains { normalize($0) == normalizedQuery }
    }

    private func mapSearchQuery(for query: String) -> String {
        switch normalize(query) {
        case normalize("カフェ"), normalize("喫茶店"):
            return "cafe"
        case normalize("レストラン"), normalize("ご飯"), normalize("ごはん"), normalize("飯"), normalize("食事"), normalize("食堂"):
            return "restaurant"
        case normalize("コンビニ"):
            return "convenience store"
        case normalize("本屋"):
            return "bookstore"
        case normalize("病院"):
            return "hospital"
        case normalize("薬局"):
            return "pharmacy"
        default:
            return query
        }
    }

    private func rankMapResults(
        _ items: [MKMapItem],
        originalQuery: String,
        mapQuery: String,
        center: CLLocationCoordinate2D
    ) -> [MKMapItem] {
        let normalizedOriginal = normalize(originalQuery)
        let normalizedMapQuery = normalize(mapQuery)
        let centerLocation = CLLocation(latitude: center.latitude, longitude: center.longitude)

        return items.sorted { lhs, rhs in
            let lhsScore = mapResultScore(
                lhs,
                normalizedOriginal: normalizedOriginal,
                normalizedMapQuery: normalizedMapQuery,
                centerLocation: centerLocation
            )
            let rhsScore = mapResultScore(
                rhs,
                normalizedOriginal: normalizedOriginal,
                normalizedMapQuery: normalizedMapQuery,
                centerLocation: centerLocation
            )

            if lhsScore != rhsScore { return lhsScore > rhsScore }
            return (lhs.name ?? "") < (rhs.name ?? "")
        }
    }

    private func mapResultScore(
        _ item: MKMapItem,
        normalizedOriginal: String,
        normalizedMapQuery: String,
        centerLocation: CLLocation
    ) -> Double {
        var score = 0.0
        let normalizedName = normalize(item.name ?? "")

        if !normalizedOriginal.isEmpty {
            if normalizedName == normalizedOriginal {
                score += 120
            } else if normalizedName.hasPrefix(normalizedOriginal) {
                score += 90
            } else if normalizedName.contains(normalizedOriginal) {
                score += 70
            }
        }

        if normalizedMapQuery != normalizedOriginal && !normalizedMapQuery.isEmpty {
            if normalizedName.contains(normalizedMapQuery) {
                score += 35
            }
        }

        if item.url != nil { score += 6 }
        if item.phoneNumber != nil { score += 4 }

        let itemLocation = CLLocation(
            latitude: item.placemark.coordinate.latitude,
            longitude: item.placemark.coordinate.longitude
        )
        let distance = centerLocation.distance(from: itemLocation)
        score += max(0, 50 - (distance / 60))

        return score
    }

    private func aliases(for facility: CampusFacility) -> [String] {
        switch facility.name {
        case "北1食堂(理食)":
            return ["理食", "理学部食堂", "北1", "北一", "北一食堂", "北1レストラン"]
        case "北1レストラン":
            return ["理食レストラン", "北1", "北一", "北一レストラン"]
        case "東食堂(工食)":
            return ["工食", "工学部食堂", "東食", "東食堂"]
        case "西2食堂(総食)":
            return ["総食", "総合科学部食堂", "西2", "西二", "西二食堂"]
        case "北2食堂(教食)":
            return ["教食", "教育学部食堂", "北2", "北二", "北二食堂"]
        case "大学会館食堂":
            return ["大食", "大学会館", "会館食堂"]
        case "マーメイドカフェ":
            return ["マメカフェ", "マーメイド"]
        case "中央図書館":
            return ["中央", "中図", "図書館"]
        case "西図書館":
            return ["西図", "図書館"]
        case "東図書館":
            return ["東図", "図書館"]
        case "MIRAI CREA":
            return ["ミライ", "ミライクリエ", "mirai", "miraicrea"]
        case "サタケメモリアルホール":
            return ["サタケ", "メモリアル", "サタケホール"]
        case "学生プラザ":
            return ["学プラ", "プラザ"]
        default:
            return []
        }
    }

    private func normalize(_ text: String) -> String {
        text
            .lowercased()
            .replacingOccurrences(of: " ", with: "")
            .replacingOccurrences(of: "　", with: "")
            .replacingOccurrences(of: "(", with: "")
            .replacingOccurrences(of: ")", with: "")
            .replacingOccurrences(of: "（", with: "")
            .replacingOccurrences(of: "）", with: "")
    }

    private func campusType(for campus: Campus) -> CampusType {
        switch campus {
        case .higashiHiroshima: return .higashiHiroshima
        case .kasumi: return .kasumi
        case .higashiSenda: return .higashiSenda
        }
    }

    private func focusFirstCampusResult() {
        guard let facility = campusSearchResults.first else { return }
        position = .region(MKCoordinateRegion(
            center: facility.coordinate,
            latitudinalMeters: 900,
            longitudinalMeters: 900
        ))
    }
}

private extension CampusType {
    var shortName: String {
        switch self {
        case .higashiHiroshima: return "東広島"
        case .kasumi: return "霞"
        case .higashiSenda: return "東千田"
        }
    }

    var centerCoordinate: CLLocationCoordinate2D {
        switch self {
        case .higashiHiroshima:
            return CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715)
        case .kasumi:
            return CLLocationCoordinate2D(latitude: 34.380, longitude: 132.478)
        case .higashiSenda:
            return CLLocationCoordinate2D(latitude: 34.381, longitude: 132.457)
        }
    }

    var defaultMapSpanMeters: CLLocationDistance {
        switch self {
        case .higashiHiroshima: return 2200
        case .kasumi, .higashiSenda: return 900
        }
    }
}
