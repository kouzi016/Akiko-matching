import SwiftUI
import FirebaseAuth

struct EventCardView: View {
    @Environment(AppStore.self) private var store
    @Environment(\.openURL) private var openURL
    let event: MatchEvent
    var onJoin: () -> Void

    @State private var isShowingEdit = false
    @State private var showDeleteConfirm = false
    @State private var showUserProfile = false

    private var isMyEvent: Bool {
        let uid = Auth.auth().currentUser?.uid ?? AppStore.localUserId
        return event.hostId == uid
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top, spacing: 12) {
                Button(action: {
                    showUserProfile = true
                }) {
                    HStack(alignment: .top, spacing: 12) {
                        EventHostAvatarView(event: event, size: 52)

                        VStack(alignment: .leading, spacing: 2) {
                            Text(event.hostName)
                                .font(.headline)
                                .foregroundStyle(NeumorphicTheme.textPrimary)
                            HStack(alignment: .top, spacing: 4) {
                                if let mbti = event.hostMBTI {
                                    let isMatch = mbti.isHighlyCompatible(with: store.profile.mbti)
                                    if isMatch {
                                        Text(mbti.rawValue)
                                            .font(.caption2.weight(.bold))
                                            .padding(.horizontal, 6)
                                            .padding(.vertical, 3)
                                            .background(
                                                LinearGradient(colors: [NeumorphicTheme.accentSoft, NeumorphicTheme.accent], startPoint: .topLeading, endPoint: .bottomTrailing)
                                            )
                                            .foregroundStyle(.white)
                                            .clipShape(Capsule())
                                            .shadow(color: NeumorphicTheme.accent.opacity(0.5), radius: 3, x: 0, y: 0)
                                            .lineLimit(1)
                                            .layoutPriority(1)
                                    } else {
                                        Text(mbti.rawValue)
                                            .font(.caption2.weight(.regular))
                                            .padding(.horizontal, 4)
                                            .padding(.vertical, 2)
                                            .background(NeumorphicTheme.baseDark)
                                            .foregroundStyle(NeumorphicTheme.textSecondary)
                                            .clipShape(RoundedRectangle(cornerRadius: 4))
                                            .lineLimit(1)
                                            .layoutPriority(1)
                                    }
                                }
                            }
                        }
                    }
                }
                .buttonStyle(.plain)

                Spacer(minLength: 8)

                VStack(alignment: .trailing, spacing: 8) {
                    if isMyEvent {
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
                                .padding(.bottom, 4)
                        }
                    }

                    if !event.isGuerrilla {
                        Text(event.scheduleLabel)
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(NeumorphicTheme.accent)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 5)
                            .neumorphicConcave(cornerRadius: 10, isActive: false)
                    }
                }
            }

            HStack(spacing: 6) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(event.genres) { genre in
                            Label(genre.rawValue, systemImage: genre.icon)
                                .font(.caption2)
                                .lineLimit(1)
                                .fixedSize(horizontal: true, vertical: false)
                                .foregroundStyle(NeumorphicTheme.textSecondary)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .neumorphicConcave(cornerRadius: 8, isActive: false)
                        }
                    }
                }
                
                Spacer(minLength: 4)
                
                // 参加人数
                Text("\(event.currentParticipants) / \(event.maxParticipants) 人")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(event.isFull ? .red : NeumorphicTheme.textSecondary)
                    .lineLimit(1)
                    .fixedSize(horizontal: true, vertical: false)
            }
            
            if let locName = event.locationName {
                HStack(spacing: 8) {
                    HStack(spacing: 4) {
                        Image(systemName: "mappin.and.ellipse")
                            .foregroundStyle(NeumorphicTheme.accent)
                        Text(locName)
                            .font(.caption)
                            .foregroundStyle(NeumorphicTheme.textPrimary)
                    }
                    
                    if let lat = event.latitude, let lon = event.longitude {
                        Button {
                            if let url = URL(string: "maps://?q=\(lat),\(lon)") {
                                openURL(url)
                            }
                        } label: {
                            Text("マップで見る")
                                .font(.caption2.weight(.bold))
                                .foregroundStyle(.white)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 4)
                                .background(NeumorphicTheme.accent)
                                .clipShape(Capsule())
                        }
                        .buttonStyle(.plain)
                    }
                }
            }

            Text(event.description)
                .font(.body)
                .foregroundStyle(NeumorphicTheme.textPrimary)
                .fixedSize(horizontal: false, vertical: true)

            if !isMyEvent {
                Button(action: onJoin) {
                    HStack {
                        Image(systemName: "bubble.left.and.bubble.right.fill")
                        Text(event.isFull ? "満員" : "参加")
                            .fontWeight(.semibold)
                    }
                    .font(.subheadline)
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .background(
                        RoundedRectangle(cornerRadius: 12, style: .continuous)
                            .fill(
                                event.isFull ? 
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
                .disabled(event.isFull)
            }
        }
        .padding(16)
        .neumorphicConvex(cornerRadius: 18, padding: 0)
        .overlay(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .stroke(event.isGuerrilla ? NeumorphicTheme.accent : Color.clear, lineWidth: event.isGuerrilla ? 2 : 0)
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
                    }
                }
            }
        } message: {
            Text("この募集投稿を削除してもよろしいですか？")
        }
        .sheet(isPresented: $showUserProfile) {
            UserProfileSheet(uid: event.hostId)
        }
    }
}
