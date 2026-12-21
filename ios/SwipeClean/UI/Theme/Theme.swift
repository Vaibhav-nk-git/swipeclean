import SwiftUI

struct AppPalette {
    let background: Color
    let surface: Color
    let surfaceSubtle: Color
    let outline: Color
    let textPrimary: Color
    let textSecondary: Color
    let accent: Color
    let accentSoft: Color
    let onAccent: Color
    let keep: Color
    let keepSoft: Color
    let trash: Color
    let trashSoft: Color
    let warning: Color
    let warningSoft: Color

    static let light = AppPalette(
        background: Color(hex: 0xF6F5F2),
        surface: Color(hex: 0xFFFFFF),
        surfaceSubtle: Color(hex: 0xECEAE4),
        outline: Color(hex: 0xE0DDD6),
        textPrimary: Color(hex: 0x191816),
        textSecondary: Color(hex: 0x635F58),
        accent: Color(hex: 0x2B5B6C),
        accentSoft: Color(hex: 0xE4EEF1),
        onAccent: .white,
        keep: Color(hex: 0x25754A),
        keepSoft: Color(hex: 0xE2F1E8),
        trash: Color(hex: 0xB9382C),
        trashSoft: Color(hex: 0xF9E5E3),
        warning: Color(hex: 0x8C581D),
        warningSoft: Color(hex: 0xF8EFE2)
    )

    static let dark = AppPalette(
        background: Color(hex: 0x10100F),
        surface: Color(hex: 0x191917),
        surfaceSubtle: Color(hex: 0x252421),
        outline: Color(hex: 0x312F2B),
        textPrimary: Color(hex: 0xF2F0EC),
        textSecondary: Color(hex: 0xA39E96),
        accent: Color(hex: 0x7FB7C8),
        accentSoft: Color(hex: 0x1B2C32),
        onAccent: Color(hex: 0x0D1E24),
        keep: Color(hex: 0x5EC289),
        keepSoft: Color(hex: 0x182B20),
        trash: Color(hex: 0xEE7467),
        trashSoft: Color(hex: 0x311B19),
        warning: Color(hex: 0xE2AD6B),
        warningSoft: Color(hex: 0x2D2418)
    )

    static func current(for scheme: ColorScheme) -> AppPalette {
        scheme == .dark ? .dark : .light
    }
}

enum Spacing {
    static let xxs: CGFloat = 4
    static let xs: CGFloat = 8
    static let sm: CGFloat = 12
    static let md: CGFloat = 16
    static let lg: CGFloat = 24
    static let xl: CGFloat = 32
}

enum Radii {
    static let chip: CGFloat = 8
    static let button: CGFloat = 12
    static let thumbnail: CGFloat = 12
    static let card: CGFloat = 16
    static let deckCard: CGFloat = 20
}

enum AppFont {
    static func headline() -> Font {
        .custom("PlusJakartaSans-Bold", size: 28)
    }

    static func title() -> Font {
        .custom("PlusJakartaSans-SemiBold", size: 18)
    }

    static func body() -> Font {
        .custom("Inter-Regular", size: 15)
    }

    static func label() -> Font {
        .custom("Inter-Medium", size: 13).monospacedDigit()
    }

    static func caption() -> Font {
        .custom("Inter-Regular", size: 12).monospacedDigit()
    }

    static func stamp(size: CGFloat = 24) -> Font {
        .custom("PlusJakartaSans-ExtraBold", size: size)
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }
}
