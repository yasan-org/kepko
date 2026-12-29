// swift-tools-version: 6.0

import PackageDescription

let package = Package(
    name: "Kepko",
    platforms: [
        .iOS(.v15),
        .macOS(.v12),
    ],
    products: [
        .library(name: "KepkoIcons", targets: ["KepkoIcons"]),
    ],
    targets: [
        .target(
            name: "KepkoIcons",
            path: "native/swift/KepkoIcons/Sources/KepkoIcons",
            resources: [
                .process("Resources"),
            ]
        ),
    ]
)
