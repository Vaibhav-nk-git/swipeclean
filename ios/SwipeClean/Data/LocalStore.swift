import Foundation

struct StoreSnapshot: Codable, Sendable {
    var items: [MediaItem] = []
    var actionLog: [ActionLogEntry] = []
    var nextLogId: Int64 = 1
}

/// Thread-safe, atomic local persistence backed by Application Support JSON files.
actor LocalStore {
    private let fileURL: URL
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    init() {
        let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
        let dir = appSupport.appendingPathComponent("SwipeClean", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        self.fileURL = dir.appendingPathComponent("state.json")
    }

    func load() -> StoreSnapshot {
        guard let data = try? Data(contentsOf: fileURL),
              let snapshot = try? decoder.decode(StoreSnapshot.self, from: data) else {
            return StoreSnapshot()
        }
        return snapshot
    }

    func save(_ snapshot: StoreSnapshot) {
        guard let data = try? encoder.encode(snapshot) else { return }
        try? data.write(to: fileURL, options: .atomic)
    }
}
