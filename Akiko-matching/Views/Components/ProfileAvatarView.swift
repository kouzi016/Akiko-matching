import SwiftUI

struct ProfileAvatarView: View {
    @Environment(AppStore.self) private var store
    var size: CGFloat = 56
    var nickname: String?
    var imageFilename: String?

    var body: some View {
        UserAvatarView(
            imageFilename: imageFilename ?? store.profile.profileImageFilename,
            name: nickname ?? store.profile.nickname,
            size: size
        )
    }
}
