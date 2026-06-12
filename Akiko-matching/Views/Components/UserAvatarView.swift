import SwiftUI
import UIKit

/// 任意ユーザーのアバター（画像ファイル or イニシャル）
struct UserAvatarView: View {
    var imageFilename: String?
    var name: String
    var size: CGFloat = 48

    var body: some View {
        ZStack {
            Circle()
                .fill(NeumorphicTheme.base)
                .frame(width: size, height: size)
                .shadow(color: NeumorphicTheme.highlight, radius: size * 0.06, x: -size * 0.04, y: -size * 0.04)
                .shadow(color: NeumorphicTheme.shadow, radius: size * 0.06, x: size * 0.04, y: size * 0.04)

            if let imageFilename, let uiImage = ProfileImageStore.load(filename: imageFilename) {
                Image(uiImage: uiImage)
                    .resizable()
                    .scaledToFill()
                    .frame(width: size, height: size)
                    .clipShape(Circle())
            } else {
                Text(initial)
                    .font(.system(size: size * 0.38, weight: .semibold, design: .rounded))
                    .foregroundStyle(NeumorphicTheme.accent)
            }
        }
    }

    private var initial: String {
        let trimmed = name.trimmingCharacters(in: .whitespaces)
        guard !trimmed.isEmpty else { return "?" }
        return String(trimmed.prefix(1)).uppercased()
    }
}

/// 募集イベントの投稿者アバター
struct EventHostAvatarView: View {
    let event: MatchEvent
    var size: CGFloat = 48

    var body: some View {
        UserAvatarView(
            imageFilename: event.hostProfileImageFilename,
            name: event.hostName,
            size: size
        )
    }
}
