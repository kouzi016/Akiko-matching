import UIKit

enum AvatarImageGenerator {
    private static let palette: [UIColor] = [
        UIColor(red: 0.45, green: 0.55, blue: 0.75, alpha: 1),
        UIColor(red: 0.40, green: 0.65, blue: 0.55, alpha: 1),
        UIColor(red: 0.75, green: 0.50, blue: 0.55, alpha: 1),
        UIColor(red: 0.55, green: 0.48, blue: 0.72, alpha: 1),
        UIColor(red: 0.72, green: 0.58, blue: 0.42, alpha: 1),
        UIColor(red: 0.48, green: 0.62, blue: 0.68, alpha: 1)
    ]

    static func makeImage(name: String, seed: String, size: CGFloat = 200) -> UIImage {
        let initial = String(name.prefix(1)).uppercased()
        let color = palette[abs(seed.hashValue) % palette.count]
        let renderer = UIGraphicsImageRenderer(size: CGSize(width: size, height: size))

        return renderer.image { context in
            let rect = CGRect(origin: .zero, size: CGSize(width: size, height: size))
            context.cgContext.setFillColor(color.cgColor)
            context.cgContext.fillEllipse(in: rect)

            let attributes: [NSAttributedString.Key: Any] = [
                .font: UIFont.systemFont(ofSize: size * 0.42, weight: .semibold),
                .foregroundColor: UIColor.white
            ]
            let textSize = initial.size(withAttributes: attributes)
            let point = CGPoint(
                x: (size - textSize.width) / 2,
                y: (size - textSize.height) / 2
            )
            initial.draw(at: point, withAttributes: attributes)
        }
    }

    static func makeJPEGData(name: String, seed: String) -> Data? {
        makeImage(name: name, seed: seed).jpegData(compressionQuality: 0.85)
    }
}
