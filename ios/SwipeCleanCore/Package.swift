// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "SwipeCleanCore",
    platforms: [
        .iOS(.v17),
        .macOS(.v14),
    ],
    products: [
        .library(name: "SwipeCleanCore", targets: ["SwipeCleanCore"]),
    ],
    targets: [
        .target(name: "SwipeCleanCore"),
        .testTarget(
            name: "SwipeCleanCoreTests",
            dependencies: ["SwipeCleanCore"]
        ),
    ]
)
