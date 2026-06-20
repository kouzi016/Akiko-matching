import SwiftUI

struct BlockListView: View {
    struct BlockedUser: Identifiable {
        let id: String
        let profile: UserProfile
    }

    @Environment(AppStore.self) private var store
    @State private var blockedUsers: [BlockedUser] = []
    @State private var isLoading = true
    @State private var selectedProfileUser: BlockedUser?
    @State private var pendingUnblockUser: BlockedUser?
    
    var body: some View {
        ZStack {
            if isLoading {
                ProgressView("読み込み中...")
            } else if blockedUsers.isEmpty {
                ContentUnavailableView("ブロックしたユーザーはいません", systemImage: "person.crop.circle.badge.xmark")
            } else {
                List {
                    ForEach(blockedUsers) { user in
                        HStack {
                            Button {
                                selectedProfileUser = user
                            } label: {
                                HStack(spacing: 12) {
                                    avatar(for: user)

                                    VStack(alignment: .leading) {
                                        Text(user.profile.nickname)
                                            .font(.headline)
                                            .foregroundColor(NeumorphicTheme.textPrimary)
                                        Text(user.profile.department)
                                            .font(.caption)
                                            .foregroundColor(NeumorphicTheme.textSecondary)
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                            
                            Spacer()
                            
                            Button(action: {
                                pendingUnblockUser = user
                            }) {
                                Text("解除")
                                    .font(.footnote)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 6)
                                    .background(NeumorphicTheme.accent.opacity(0.1))
                                    .foregroundColor(NeumorphicTheme.accent)
                                    .clipShape(Capsule())
                            }
                            .buttonStyle(PlainButtonStyle())
                        }
                        .padding(.vertical, 4)
                        .listRowBackground(Color.clear)
                    }
                }
                .scrollContentBackground(.hidden)
            }
        }
        .neumorphicScreen().listStyle(PlainListStyle())
        .navigationTitle("ブロックリスト")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            loadBlockedUsers()
        }
        .sheet(item: $selectedProfileUser) { user in
            UserProfileSheet(uid: user.id)
        }
        .alert("ブロックを解除しますか？", isPresented: Binding(
            get: { pendingUnblockUser != nil },
            set: { if !$0 { pendingUnblockUser = nil } }
        )) {
            Button("キャンセル", role: .cancel) {
                pendingUnblockUser = nil
            }
            Button("解除する", role: .destructive) {
                if let user = pendingUnblockUser {
                    unblock(user: user)
                }
                pendingUnblockUser = nil
            }
        } message: {
            Text("解除すると、このユーザーの募集が再び表示される可能性があります。")
        }
    }

    @ViewBuilder
    private func avatar(for user: BlockedUser) -> some View {
        if let filename = user.profile.profileImageFilename,
           let uiImage = ProfileImageStore.load(filename: filename) {
            Image(uiImage: uiImage)
                .resizable()
                .scaledToFill()
                .frame(width: 40, height: 40)
                .clipShape(Circle())
        } else {
            Image(systemName: "person.circle.fill")
                .resizable()
                .frame(width: 40, height: 40)
                .foregroundColor(.gray)
        }
    }
    
    private func loadBlockedUsers() {
        let uids = Array(store.blockedUserIDs)
        guard !uids.isEmpty else {
            self.blockedUsers = []
            self.isLoading = false
            return
        }
        
        self.isLoading = true
        var fetched: [BlockedUser] = []
        let group = DispatchGroup()
        
        for uid in uids {
            group.enter()
            UserService.shared.fetchProfile(uid: uid) { result in
                DispatchQueue.main.async {
                    switch result {
                    case .success(let profile):
                        fetched.append(BlockedUser(id: uid, profile: profile))
                    case .failure(let error):
                        print("Failed to fetch blocked user \(uid): \(error)")
                    }
                    group.leave()
                }
            }
        }
        
        group.notify(queue: .main) {
            self.blockedUsers = fetched
            self.isLoading = false
        }
    }
    
    private func unblock(user: BlockedUser) {
        store.unblockUser(id: user.id)
        if let index = blockedUsers.firstIndex(where: { $0.id == user.id }) {
            blockedUsers.remove(at: index)
        }
    }
}
