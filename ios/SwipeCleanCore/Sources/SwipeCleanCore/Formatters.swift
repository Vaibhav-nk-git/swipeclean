import Foundation

public enum Formatters {
    public static func formatBytes(_ bytes: Int64) -> String {
        let safe = max(bytes, 0)
        if safe < 1024 { return "\(safe) B" }
        let kb = Double(safe) / 1024.0
        if kb < 1024.0 { return String(format: "%.0f KB", kb) }
        let mb = kb / 1024.0
        if mb < 1024.0 {
            return mb >= 100.0 ? String(format: "%.0f MB", mb) : String(format: "%.1f MB", mb)
        }
        let gb = mb / 1024.0
        return String(format: "%.2f GB", gb)
    }

    public static func formatDuration(_ seconds: TimeInterval) -> String {
        let total = max(Int(seconds.rounded(.down)), 0)
        let hours = total / 3600
        let minutes = (total % 3600) / 60
        let secs = total % 60
        if hours > 0 {
            return String(format: "%d:%02d:%02d", hours, minutes, secs)
        }
        return String(format: "%d:%02d", minutes, secs)
    }

    public static func formatDate(_ epochSeconds: TimeInterval, now: Date = Date(), calendar: Calendar = .current) -> String {
        guard epochSeconds > 0 else { return "" }
        let date = Date(timeIntervalSince1970: epochSeconds)
        let formatter = DateFormatter()
        formatter.locale = .current
        let sameYear = calendar.component(.year, from: date) == calendar.component(.year, from: now)
        formatter.dateFormat = sameYear ? "MMM d" : "MMM d, yyyy"
        return formatter.string(from: date)
    }

    public static func itemCountLabel(_ count: Int, singular: String = "item", plural: String? = nil) -> String {
        let resolvedPlural = plural ?? "\(singular)s"
        return count == 1 ? "1 \(singular)" : "\(count) \(resolvedPlural)"
    }
}
