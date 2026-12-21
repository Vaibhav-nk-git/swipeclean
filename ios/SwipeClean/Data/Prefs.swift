import Foundation

final class Prefs {
    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    var themeMode: ThemeMode {
        get {
            guard let raw = defaults.string(forKey: Keys.themeMode),
                  let mode = ThemeMode(rawValue: raw) else {
                return .dark // Dark mode by default, matching Android
            }
            return mode
        }
        set { defaults.set(newValue.rawValue, forKey: Keys.themeMode) }
    }

    var isTourCompleted: Bool {
        get { defaults.bool(forKey: Keys.tourCompleted) }
        set { defaults.set(newValue, forKey: Keys.tourCompleted) }
    }

    var lastMediaKind: MediaKind {
        get {
            guard let raw = defaults.string(forKey: Keys.lastMediaKind),
                  let kind = MediaKind(rawValue: raw) else {
                return .photo
            }
            return kind
        }
        set { defaults.set(newValue.rawValue, forKey: Keys.lastMediaKind) }
    }

    func sortOrder(for kind: MediaKind) -> SortOrder {
        let key = (kind == .photo) ? Keys.photoSortOrder : Keys.videoSortOrder
        guard let raw = defaults.string(forKey: key),
              let order = SortOrder(rawValue: raw) else {
            return SortOrder.defaultOrder(for: kind)
        }
        return order
    }

    func setSortOrder(_ order: SortOrder, for kind: MediaKind) {
        let key = (kind == .photo) ? Keys.photoSortOrder : Keys.videoSortOrder
        defaults.set(order.rawValue, forKey: key)
    }

    var isSortHintDismissed: Bool {
        get { defaults.bool(forKey: Keys.sortHintDismissed) }
        set { defaults.set(newValue, forKey: Keys.sortHintDismissed) }
    }

    private enum Keys {
        static let themeMode = "theme_mode"
        static let tourCompleted = "tour_completed"
        static let lastMediaKind = "last_media_kind"
        static let photoSortOrder = "photo_sort_order"
        static let videoSortOrder = "video_sort_order"
        static let sortHintDismissed = "sort_hint_dismissed"
    }
}
