import SwiftUI
import MapKit

struct PlaceDetailView: View {
    @Environment(\.dismiss) private var dismiss
    var mapItem: MKMapItem? = nil
    var campusFacility: CampusFacility? = nil
    
    private var itemName: String {
        campusFacility?.name ?? mapItem?.name ?? "不明な場所"
    }
    
    private var itemCoordinate: CLLocationCoordinate2D {
        campusFacility?.coordinate ?? mapItem?.placemark.coordinate ?? CLLocationCoordinate2D(latitude: 34.4, longitude: 132.7)
    }
    
    private var itemTitle: String? {
        if let facility = campusFacility {
            return "\(facility.campus.rawValue) - \(facility.type.rawValue)"
        }
        return mapItem?.placemark.title
    }
    
    @State private var showingCreateEvent = false
    
    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                // 地図表示
                Map(initialPosition: .region(MKCoordinateRegion(
                    center: itemCoordinate,
                    latitudinalMeters: 500,
                    longitudinalMeters: 500
                ))) {
                    Marker(itemName, coordinate: itemCoordinate)
                }
                .frame(height: 200)
                .clipShape(RoundedRectangle(cornerRadius: 16))
                .padding(.horizontal, 20)
                .padding(.top, 20)
                
                VStack(alignment: .leading, spacing: 12) {
                    Text(itemName)
                        .font(.title2.weight(.bold))
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                    
                    if let title = itemTitle {
                        Text(title)
                            .font(.subheadline)
                            .foregroundStyle(NeumorphicTheme.textSecondary)
                    }
                    
                    if let facility = campusFacility {
                        if let hours = facility.businessHours {
                            HStack(alignment: .top, spacing: 8) {
                                Image(systemName: "clock.fill")
                                    .foregroundStyle(NeumorphicTheme.accent)
                                Text("営業時間: \(hours)")
                                    .font(.subheadline)
                                    .foregroundStyle(NeumorphicTheme.textPrimary)
                            }
                        }
                        if let note = facility.note {
                            HStack(alignment: .top, spacing: 8) {
                                Image(systemName: "info.circle.fill")
                                    .foregroundStyle(NeumorphicTheme.accent)
                                Text(note)
                                    .font(.subheadline)
                                    .foregroundStyle(NeumorphicTheme.textPrimary)
                            }
                        }
                    }
                    
                    HStack(spacing: 12) {
                        if let phone = mapItem?.phoneNumber {
                            Button(action: {
                                let cleanNumber = phone.components(separatedBy: CharacterSet.decimalDigits.inverted).joined()
                                if let url = URL(string: "tel://\(cleanNumber)") {
                                    UIApplication.shared.open(url)
                                }
                            }) {
                                HStack {
                                    Image(systemName: "phone.fill")
                                    Text(phone)
                                }
                                .font(.subheadline.weight(.medium))
                                .foregroundStyle(NeumorphicTheme.accent)
                                .padding(.vertical, 8)
                                .padding(.horizontal, 16)
                                .background(NeumorphicTheme.base)
                                .clipShape(Capsule())
                                .shadow(color: NeumorphicTheme.shadow.opacity(0.1), radius: 3, x: 2, y: 2)
                                .shadow(color: NeumorphicTheme.highlight.opacity(0.3), radius: 3, x: -2, y: -2)
                            }
                        }
                        
                        if let url = mapItem?.url {
                            Link(destination: url) {
                                HStack {
                                    Image(systemName: "globe")
                                    Text("Webサイト")
                                }
                                .font(.subheadline.weight(.medium))
                                .foregroundStyle(NeumorphicTheme.accent)
                                .padding(.vertical, 8)
                                .padding(.horizontal, 16)
                                .background(NeumorphicTheme.base)
                                .clipShape(Capsule())
                                .shadow(color: NeumorphicTheme.shadow.opacity(0.1), radius: 3, x: 2, y: 2)
                                .shadow(color: NeumorphicTheme.highlight.opacity(0.3), radius: 3, x: -2, y: -2)
                            }
                        }
                    }
                    .padding(.top, 4)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 20)
                
                Spacer()
                
                VStack(spacing: 12) {
                    Button(action: {
                        if let item = mapItem {
                            item.openInMaps()
                        } else if let facility = campusFacility {
                            let placemark = MKPlacemark(coordinate: facility.coordinate)
                            let item = MKMapItem(placemark: placemark)
                            item.name = facility.name
                            item.openInMaps()
                        }
                    }) {
                        HStack {
                            Image(systemName: "map.fill")
                            Text("Apple Mapで開く")
                                .fontWeight(.medium)
                        }
                        .font(.headline)
                        .foregroundStyle(NeumorphicTheme.accent)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 16)
                        .background(NeumorphicTheme.base)
                        .clipShape(RoundedRectangle(cornerRadius: 16))
                        .shadow(color: NeumorphicTheme.shadow.opacity(0.2), radius: 5, x: 3, y: 3)
                        .shadow(color: NeumorphicTheme.highlight.opacity(0.5), radius: 5, x: -3, y: -3)
                    }
                    .buttonStyle(.plain)
                    
                    Button(action: {
                        showingCreateEvent = true
                    }) {
                        HStack {
                            Image(systemName: "plus.circle.fill")
                            Text("ここで募集する")
                                .fontWeight(.semibold)
                        }
                        .font(.headline)
                        .foregroundStyle(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 16)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(LinearGradient(colors: [NeumorphicTheme.accentSoft, NeumorphicTheme.accent], startPoint: .topLeading, endPoint: .bottomTrailing))
                        )
                        .shadow(color: NeumorphicTheme.accent.opacity(0.3), radius: 8, x: 0, y: 4)
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 32)
            }
            .neumorphicScreen()
            .navigationTitle("スポット詳細")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("閉じる") { dismiss() }
                }
            }
            .fullScreenCover(isPresented: $showingCreateEvent) {
                CreateEventView(initialLocationName: itemName, initialLatitude: itemCoordinate.latitude, initialLongitude: itemCoordinate.longitude)
            }
        }
    }
}
