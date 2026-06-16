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
    @State private var searchResults: [MKMapItem] = []
    @State private var campusSearchResults: [CampusFacility] = []
    
    enum MapItemSelection: Hashable {
        case event(MatchEvent)
        case place(MKMapItem)
        case campusFacility(CampusFacility)
    }
    @State private var selectedItem: MapItemSelection?
    @State private var visibleRegion: MKCoordinateRegion?
    @State private var showWideAreaAlert = false
    @Namespace var mapScope
    
    var eventsWithLocation: [MatchEvent] {
        store.firestoreEvents.filter { $0.latitude != nil && $0.longitude != nil }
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
                    } else if searchResults.isEmpty {
                        ForEach(eventsWithLocation) { event in
                            if let lat = event.latitude, let lon = event.longitude {
                                Marker(event.hostName + "の募集", coordinate: CLLocationCoordinate2D(latitude: lat, longitude: lon))
                                    .tint(.red)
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
                    }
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
                        .padding(.bottom, 140)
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
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 12) {
                                quickSearchButton(title: "カフェ", icon: "cup.and.saucer.fill")
                                quickSearchButton(title: "レストラン", icon: "fork.knife")
                                quickSearchButton(title: "公園", icon: "leaf.fill")
                                quickSearchButton(title: "キャンパス", icon: "graduationcap.fill")
                            }
                            .padding(.horizontal, 20)
                        }
                        
                        HStack {
                            Image(systemName: "magnifyingglass")
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                            TextField("場所を検索...", text: $searchQuery)
                                .onSubmit {
                                    performSearch(query: searchQuery)
                                }
                                .submitLabel(.search)
                            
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
        let isSelected = searchQuery == title
        return Button(action: {
            if isSelected {
                searchQuery = ""
                searchResults = []
                campusSearchResults = []
                selectedItem = nil
            } else {
                searchQuery = title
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
            campusSearchResults = CampusData.facilities
            searchResults = []
            return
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
            searchQuery = "" // ジャンル選択などの場合は解除する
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
            }
        }
    }
}
