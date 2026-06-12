import UIKit

enum ProfileImageStore {
    private static var directory: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("ProfileImages", isDirectory: true)
    }

    static func save(_ data: Data, preferredFilename: String? = nil) -> String? {
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let filename = preferredFilename ?? "\(UUID().uuidString).jpg"
        let url = directory.appendingPathComponent(filename)
        guard (try? data.write(to: url)) != nil else { return nil }
        return filename
    }

    static func load(filename: String) -> UIImage? {
        let url = directory.appendingPathComponent(filename)
        guard let data = try? Data(contentsOf: url) else { return nil }
        return UIImage(data: data)
    }

    static func delete(filename: String?) {
        guard let filename else { return }
        let url = directory.appendingPathComponent(filename)
        try? FileManager.default.removeItem(at: url)
    }
}
