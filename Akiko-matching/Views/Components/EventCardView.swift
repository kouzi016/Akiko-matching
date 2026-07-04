import SwiftUI
import FirebaseAuth
import MapKit

struct EventCardView: View {
    @Environment(AppStore.self) private var store
    let event: MatchEvent
    var onJoin: () -> Void

    @State private var isShowingEdit = false
    @State private var showDeleteConfirm = false
    @State private var showUserProfile = false
    @State private var errorMessage: String?

    private var isMyEvent: Bool {
        event.hostId == currentUserId
    }

    private var currentUserId: String {
        Auth.auth().currentUser?.uid ?? AppStore.localUserId
    }

    private var hasJoined: Bool {
        isMyEvent || event.participantIDs.contains(currentUserId)
    }

    private var isJoinDisabled: Bool {
        !isMyEvent && event.isFull && !hasJoined
    }

    private var joinButtonTitle: String {
        if isMyEvent { return "チャットへ" }
        if hasJoined { return "チャットへ" }
        return event.isFull ? "満員" : "参加"
    }

    private var hasMapLocation: Bool {
        event.latitude != nil && event.longitude != nil
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .top, spacing: 10) {
                VStack(alignment: .leading, spacing: 8) {
                    if event.isGuerrilla {
                        Label("今から1時間", systemImage: "bolt.fill")
                            .font(.caption.weight(.bold))
                            .foregroundStyle(NeumorphicTheme.warning)
                    }

                    Text(event.description)
                        .font(.headline.weight(.semibold))
                        .foregroundStyle(NeumorphicTheme.textPrimary)
                        .fixedSize(horizontal: false, vertical: true)
                }

                Spacer(minLength: 8)

                if isMyEvent {
                    editMenu
                }
            }

            HStack(spacing: 8) {
                if !event.isGuerrilla {
                    infoPill(icon: "clock.fill", text: event.scheduleLabel, color: NeumorphicTheme.accent)
                }

                if let locName = event.locationName {
                    infoPill(icon: "mappin.and.ellipse", text: locName, color: NeumorphicTheme.map)
                }

                infoPill(icon: "person.2.fill", text: "\(event.currentParticipants)/\(event.maxParticipants)", color: event.isFull ? .red : NeumorphicTheme.textSecondary)
            }
            .lineLimit(1)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    ForEach(event.genres) { genre in
                        genreChip(genre)
                    }
                }
            }

            HStack(spacing: 12) {
                Button {
                    showUserProfile = true
                } label: {
                    HStack(spacing: 10) {
                        EventHostAvatarView(event: event, size: 36)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(event.hostName)
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(NeumorphicTheme.textPrimary)
                                .lineLimit(1)
                            Text(event.hostDepartment)
                                .font(.caption)
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                                .lineLimit(1)
                        }
                    }
                }
                .buttonStyle(.plain)

                Spacer(minLength: 8)

                if let mbti = event.hostMBTI {
                    mbtiBadge(mbti)
                }
            }

            HStack(spacing: 10) {
                joinButton

                if hasMapLocation {
                    mapButton
                }
            }
        }
        .padding(16)
        .neumorphicConvex(cornerRadius: 14, padding: 0)
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(event.isGuerrilla ? NeumorphicTheme.warning.opacity(0.55) : Color.clear, lineWidth: event.isGuerrilla ? 1.5 : 0)
        )
        .sheet(isPresented: $isShowingEdit) {
            CreateEventView(editEvent: event)
        }
        .alert("投稿の削除", isPresented: $showDeleteConfirm) {
            Button("キャンセル", role: .cancel) { }
            Button("削除する", role: .destructive) {
                FirestoreManager.shared.deleteEvent(eventId: event.id) { error in
                    if let error = error {
                        print("Error deleting event: \(error)")
                        errorMessage = error.localizedDescription
                    }
                }
            }
        } message: {
            Text("この募集投稿を削除してもよろしいですか？")
        }
        .alert("削除できませんでした", isPresented: Binding(
            get: { errorMessage != nil },
            set: { if !$0 { errorMessage = nil } }
        )) {
            Button("OK", role: .cancel) { }
        } message: {
            Text(errorMessage ?? "時間をおいてもう一度お試しください。")
        }
        .sheet(isPresented: $showUserProfile) {
            UserProfileSheet(uid: event.hostId)
        }
    }

    private var editMenu: some View {
        Menu {
            Button("編集", systemImage: "pencil") {
                isShowingEdit = true
            }
            Button("削除", systemImage: "trash", role: .destructive) {
                showDeleteConfirm = true
            }
        } label: {
            Image(systemName: "ellipsis")
                .font(.title3)
                .foregroundStyle(NeumorphicTheme.textSecondary)
                .frame(width: 32, height: 32)
        }
    }

    private var joinButton: some View {
        Button(action: onJoin) {
            HStack {
                Image(systemName: "bubble.left.and.bubble.right.fill")
                Text(joinButtonTitle)
                    .fontWeight(.semibold)
            }
            .font(.subheadline)
            .foregroundStyle(.white)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(
                        isJoinDisabled ?
                        LinearGradient(colors: [.gray.opacity(0.5), .gray], startPoint: .topLeading, endPoint: .bottomTrailing) :
                        LinearGradient(
                            colors: [NeumorphicTheme.accentSoft, NeumorphicTheme.accent],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .shadow(color: NeumorphicTheme.shadow.opacity(0.25), radius: 4, x: 2, y: 2)
            )
        }
        .buttonStyle(.plain)
        .disabled(isJoinDisabled)
    }

    private var mapButton: some View {
        Button(action: openEventInAppleMaps) {
            Image(systemName: "map.fill")
                .font(.subheadline.weight(.bold))
                .foregroundStyle(NeumorphicTheme.accent)
                .frame(width: 48, height: 44)
                .background(NeumorphicTheme.accent.opacity(0.12))
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
    }

    private func openEventInAppleMaps() {
        if let lat = event.latitude, let lon = event.longitude {
            let placemark = MKPlacemark(coordinate: CLLocationCoordinate2D(latitude: lat, longitude: lon))
            let item = MKMapItem(placemark: placemark)
            item.name = event.locationName ?? event.description
            item.openInMaps()
        }
    }

    private func infoPill(icon: String, text: String, color: Color) -> some View {
        Label(text, systemImage: icon)
            .font(.caption.weight(.semibold))
            .foregroundStyle(color)
            .padding(.horizontal, 9)
            .padding(.vertical, 6)
            .background(color.opacity(0.10))
            .clipShape(Capsule())
    }

    private func genreChip(_ genre: EventGenre) -> some View {
        Label(genre.rawValue, systemImage: genre.icon)
            .font(.caption2.weight(.medium))
            .foregroundStyle(NeumorphicTheme.textSecondary)
            .padding(.horizontal, 9)
            .padding(.vertical, 5)
            .background(NeumorphicTheme.base)
            .clipShape(Capsule())
    }

    private func mbtiBadge(_ mbti: MBTI) -> some View {
        let isMatch = mbti.isHighlyCompatible(with: store.profile.mbti)

        return Text(mbti.rawValue)
            .font(.caption2.weight(.bold))
            .foregroundStyle(isMatch ? Color.white : NeumorphicTheme.textSecondary)
            .padding(.horizontal, 8)
            .padding(.vertical, 5)
            .background(isMatch ? NeumorphicTheme.accent : NeumorphicTheme.base)
            .clipShape(Capsule())
    }
}
