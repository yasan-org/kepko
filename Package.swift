// swift-tools-version: 6.0

import PackageDescription

let package = Package(
    name: "Kepko",
    platforms: [
        .macOS(.v12),
    ],
    products: [
        .library(name: "KepkoResource", targets: ["KepkoResource"]),
    ],
    targets: [
        .target(
            name: "KepkoResource",
            path: "native/swift/KepkoResource/Sources/KepkoResource",
            resources: [
                .process("Resources"),
            ]
        ),
    ]
)
