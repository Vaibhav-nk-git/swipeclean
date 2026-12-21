import SwiftUI

enum MainTab: Hashable {
    case home
    case sort
    case bin
}

struct ContentView: View {
    @StateObject private var repository = MediaRepository()
    @State private var selectedTab: MainTab = .home
    @State private var previewItem: MediaItem?

    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        let scheme: ColorScheme = repository.isDarkMode ? .dark : .light
        let palette = AppPalette.current(for: scheme)

        Group {
            if !repository.isAuthorized {
                PermissionView(
                    status: repository.authorizationStatus,
                    onRequestAccess: {
                        Task { await repository.requestAccess() }
                    },
                    onOpenSettings: openAppSettings
                )
            } else if repository.showTour {
                TourView(onFinish: { repository.finishTour() })
            } else if let progress = repository.operationProgress {
                OperationProgressView(progress: progress) {
                    repository.dismissOperation()
                }
            } else {
                TabView(selection: $selectedTab) {
                    HomeView(
                        repository: repository,
                        onOpenSort: { kind in
                            repository.selectMediaKind(kind)
                            selectedTab = .sort
                        },
                        onOpenBin: {
                            selectedTab = .bin
                        },
                        onOpenSettings: openAppSettings
                    )
                    .tabItem {
                        Label("Home", systemImage: "house")
                    }
                    .tag(MainTab.home)

                    SortView(
                        repository: repository,
                        onOpenPreview: { item in previewItem = item },
                        onOpenBin: { selectedTab = .bin }
                    )
                    .tabItem {
                        Label("Sort", systemImage: "rectangle.stack")
                    }
                    .tag(MainTab.sort)

                    BinView(
                        repository: repository,
                        onOpenPreview: { item in previewItem = item },
                        onGoToSort: { selectedTab = .sort }
                    )
                    .tabItem {
                        Label("Bin", systemImage: "trash")
                    }
                    .badge(repository.overview.bin.count)
                    .tag(MainTab.bin)
                }
                .tint(palette.accent)
            }
        }
        .preferredColorScheme(scheme)
        .fullScreenCover(item: $previewItem) { item in
            PreviewView(item: item, repository: repository) {
                previewItem = nil
            }
            .preferredColorScheme(.dark)
        }
        .task {
            await repository.startIfAuthorized()
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                repository.refreshAuthorizationStatus()
                if repository.isAuthorized {
                    Task { await repository.syncWithPhotoLibrary() }
                }
            }
        }
    }

    private func openAppSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }
}
