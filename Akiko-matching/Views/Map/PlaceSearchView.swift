import SwiftUI
import MapKit
import CoreLocation
import Combine

class PlaceSearchViewModel: NSObject, ObservableObject, MKLocalSearchCompleterDelegate {
    @Published var searchQuery = ""
    @Published var completions: [MKLocalSearchCompletion] = []
    
    private var completer: MKLocalSearchCompleter
    
    override init() {
        completer = MKLocalSearchCompleter()
        super.init()
        completer.delegate = self
        completer.resultTypes = [.pointOfInterest, .address]
    }
    
    func updateSearchQuery() {
        completer.queryFragment = searchQuery
    }
    
    func completerDidUpdateResults(_ completer: MKLocalSearchCompleter) {
        self.completions = completer.results
    }
    
    func completer(_ completer: MKLocalSearchCompleter, didFailWithError error: Error) {
        print("Error fetching completions: \(error)")
    }
    
    func fetchCoordinate(for completion: MKLocalSearchCompletion, result: @escaping (MKMapItem?) -> Void) {
        let request = MKLocalSearch.Request(completion: completion)
        let search = MKLocalSearch(request: request)
        search.start { response, error in
            guard let item = response?.mapItems.first else {
                result(nil)
                return
            }
            result(item)
        }
    }
}

struct PlaceSearchView: View {
    @Environment(\.dismiss) private var dismiss
    @StateObject private var viewModel = PlaceSearchViewModel()
    
    // 検索モード（場所を追加するか、詳細を開くか）
    var mode: Mode = .selection
    
    enum Mode {
        case selection // 投稿画面からの「場所を選択」
        case search    // 右上からの「検索（場所詳細を開く）」
    }
    
    var onSelect: ((String, Double, Double) -> Void)?
    
    @Environment(AppStore.self) private var store
    
    // 東広島キャンパスをデフォルト位置とする
    @State private var position: MapCameraPosition = .region(MKCoordinateRegion(
        center: CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715),
        latitudinalMeters: 2000,
        longitudinalMeters: 2000
    ))
    
    @State private var searchQuery = ""
    @State private var activeQuickSearch: String?
    @State private var searchResults: [MKMapItem] = []
    @State private var campusSearchResults: [CampusFacility] = []
    @State private var selectedCampusFilter: CampusType?
    @State private var isChangingCampusProgrammatically = false
    @State private var hasMovedMapSinceSearch = false
    
    enum PlaceItemSelection: Hashable {
        case place(MKMapItem)
        case campusFacility(CampusFacility)
        
        var name: String {
            switch self {
            case .place(let item): return item.name ?? "不明な場所"
            case .campusFacility(let facility): return facility.name
            }
        }
        
        var coordinate: CLLocationCoordinate2D {
            switch self {
            case .place(let item): return item.placemark.coordinate
            case .campusFacility(let facility): return facility.coordinate
            }
        }
        
        var titleText: String? {
            switch self {
            case .place(let item): return item.placemark.title
            case .campusFacility(let facility): return facility.type.rawValue
            }
        }
    }
    @State private var selectedItem: PlaceItemSelection?
    @State private var visibleRegion: MKCoordinateRegion?
    @State private var showWideAreaAlert = false
    @Namespace var mapScope

    private var currentLocationBottomPadding: CGFloat {
        selectedItem == nil ? 180 : 130
    }

    private var shouldShowSearchThisAreaButton: Bool {
        selectedItem == nil &&
        hasMovedMapSinceSearch &&
        activeQuickSearch != "キャンパス" &&
        (activeQuickSearch != nil || !searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
    }
    
    var body: some View {
        NavigationStack {
            ZStack(alignment: .bottom) {
                Map(position: $position, selection: $selectedItem, scope: mapScope) {
                    if !campusSearchResults.isEmpty {
                        ForEach(campusSearchResults) { facility in
                            Marker(facility.name, systemImage: iconForFacility(facility.type), coordinate: facility.coordinate)
                                .tint(colorForFacility(facility.type))
                                .tag(PlaceItemSelection.campusFacility(facility))
                        }
                    } else {
                        ForEach(searchResults, id: \.self) { item in
                            Marker(item.name ?? "検索結果", coordinate: item.placemark.coordinate)
                                .tint(.red)
                                .tag(PlaceItemSelection.place(item))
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
                    } else if activeQuickSearch != nil || !searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        hasMovedMapSinceSearch = true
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
                        .padding(.top, 112)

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
                
                // 選択された場所のポップアップ
                if let selection = selectedItem {
                    VStack(alignment: .leading, spacing: 12) {
                        Text(selection.name)
                            .font(.headline)
                            .foregroundStyle(NeumorphicTheme.textPrimary)
                        
                        if let title = selection.titleText {
                            Text(title)
                                .font(.caption)
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                        }
                        
                        Button(action: {
                            if mode == .selection {
                                onSelect?(selection.name, selection.coordinate.latitude, selection.coordinate.longitude)
                                dismiss()
                            } else {
                                // 検索モードの時は詳細シートを開くフラグを立てる（今回はそのまま表示するだけにしていますが必要なら拡張）
                                // 今回の依頼は「場所を追加する」からの動線なので、詳細に飛ぶ場合は既存のシートを活用するか、ここでは一旦選択ボタンのみ表示。
                                // すでに検索タブから来ている場合のために、一応選択ボタンを「詳細を見る」にするなどの工夫ができますが、今回はMapTabがあるので基本selectionで呼ばれます。
                            }
                        }) {
                            Text(mode == .selection ? "この場所を選択" : "詳細を見る")
                                .fontWeight(.bold)
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 12)
                                .foregroundStyle(.white)
                                .background(NeumorphicTheme.accent)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                        }
                    }
                    .padding(16)
                    .background(.ultraThinMaterial)
                    .cornerRadius(20)
                    .overlay(
                        RoundedRectangle(cornerRadius: 20)
                            .stroke(Color.white.opacity(0.3), lineWidth: 1)
                    )
                    .shadow(color: Color.black.opacity(0.15), radius: 10, x: 0, y: 5)
                    .padding(16)
                    .padding(.bottom, 20)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                } else {
                    // 下部の検索UI
                    VStack(spacing: 12) {
                        campusShortcutBar

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 12) {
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
                                    searchResults = []
                                    selectedItem = nil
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
                        .padding(.bottom, 8)
                    }
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .ignoresSafeArea(edges: .top)
            .navigationTitle("場所を検索")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("キャンセル") {
                        dismiss()
                    }
                }
            }
            .onAppear {
                selectedCampusFilter = selectedCampusFilter ?? store.profile.campus.map(campusType(for:)) ?? .higashiHiroshima
                if let campus = store.profile.campus {
                    let coordinate: CLLocationCoordinate2D
                    switch campus {
                    case .higashiHiroshima: coordinate = CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715)
                    case .kasumi: coordinate = CLLocationCoordinate2D(latitude: 34.380, longitude: 132.478)
                    case .higashiSenda: coordinate = CLLocationCoordinate2D(latitude: 34.381, longitude: 132.457)
                    }
                    position = .region(MKCoordinateRegion(center: coordinate, latitudinalMeters: 2000, longitudinalMeters: 2000))
                }
            }
            .sheet(isPresented: Binding(
                get: { mode == .search && selectedItem != nil },
                set: { if !$0 { selectedItem = nil } }
            )) {
                if let selection = selectedItem {
                    switch selection {
                    case .place(let item):
                        PlaceDetailView(mapItem: item)
                    case .campusFacility(let facility):
                        PlaceDetailView(campusFacility: facility)
                    }
                }
            }
            .alert("検索範囲が広すぎます", isPresented: $showWideAreaAlert) {
                Button("OK", role: .cancel) { }
            } message: {
                Text("もう少し地図をズームしてから検索してください。")
            }
        }
    }
    
    private func quickSearchButton(title: String, icon: String) -> some View {
        let isSelected = activeQuickSearch == title
        return Button(action: {
            if isSelected {
                activeQuickSearch = nil
                searchResults = []
                campusSearchResults = []
                selectedItem = nil
                hasMovedMapSinceSearch = false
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
        if query == "キャンパス" {
            activeQuickSearch = "キャンパス"
            selectedCampusFilter = selectedCampusFilter ?? store.profile.campus.map(campusType(for:)) ?? .higashiHiroshima
            if let campus = selectedCampusFilter {
                showCampus(campus)
            } else {
                refreshCampusResultsForVisibleRegion()
            }
            searchResults = []
            selectedItem = nil
            hasMovedMapSinceSearch = false
            return
        }
        
        if ["カフェ", "レストラン", "公園"].contains(query) {
            activeQuickSearch = query
        } else {
            activeQuickSearch = nil
        }
        campusSearchResults = []
        
        let request = MKLocalSearch.Request()
        request.naturalLanguageQuery = query
        
        let searchRegion: MKCoordinateRegion
        // 表示中のマップ範囲があればそこを、なければ現在のキャンパス周辺を検索範囲にする
        if let region = visibleRegion {
            searchRegion = region
        } else if let campus = store.profile.campus {
            let coordinate: CLLocationCoordinate2D
            switch campus {
            case .higashiHiroshima: coordinate = CLLocationCoordinate2D(latitude: 34.405, longitude: 132.715)
            case .kasumi: coordinate = CLLocationCoordinate2D(latitude: 34.380, longitude: 132.478)
            case .higashiSenda: coordinate = CLLocationCoordinate2D(latitude: 34.381, longitude: 132.457)
            }
            searchRegion = MKCoordinateRegion(center: coordinate, latitudinalMeters: 3000, longitudinalMeters: 3000)
        } else {
            return
        }
        
        // 広すぎる場合は警告
        if searchRegion.span.latitudeDelta > 0.1 || searchRegion.span.longitudeDelta > 0.1 {
            showWideAreaAlert = true
            searchQuery = ""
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
                
                searchResults = response.mapItems.filter { item in
                    let lat = item.placemark.coordinate.latitude
                    let lon = item.placemark.coordinate.longitude
                    return abs(lat - centerLat) <= deltaLat && abs(lon - centerLon) <= deltaLon
                }
                hasMovedMapSinceSearch = false
            }
        }
    }

    private func rerunSearchInVisibleArea() {
        let trimmed = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        let query = trimmed.isEmpty ? activeQuickSearch ?? "" : trimmed
        guard !query.isEmpty else { return }
        searchQuery = trimmed
        selectedItem = nil
        performSearch(query: query)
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
        } else if let activeQuickSearch, !activeQuickSearch.isEmpty {
            performSearch(query: searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? activeQuickSearch : searchQuery)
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

    private func campusType(for campus: Campus) -> CampusType {
        switch campus {
        case .higashiHiroshima: return .higashiHiroshima
        case .kasumi: return .kasumi
        case .higashiSenda: return .higashiSenda
        }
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
