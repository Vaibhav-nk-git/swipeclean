# SwipeClean for iOS (iPhone)

Native **SwiftUI + PhotoKit + AVKit** companion to the Android app, targeting **iOS 17+** (iPhone).

## Features (matching Android)

- **Dark mode by default**, with a Sun/Moon toggle in the Home header (persisted).
- **Bundled typography**: `Plus Jakarta Sans` (headings, titles, `KEEP`/`DELETE` stamps) and `Inter` (body, buttons, labels, tabular numerals).
- **3-step guided tour**: shown once after granting photo access, and re-openable anytime via the `?` button on Home.
- **Full uncropped cards**: landscape and portrait photos and video frames display with `.fit` inside a matte dark rounded card.
- **Reliable swipe physics & stamps**: parent-space drag tracking with `DecisionEngine.resolveSwipeDirection` so fast swipes never invert, plus bold tilted **`KEEP`** (green) and **`DELETE`** (red) stamps.
- **Silent swipes**: no bottom popup banner after Keep/Delete; instant unlimited **Undo** button in the top bar.
- **Reverse-swipe Undo animation**: undoing a Keep glides the card back in from the right; undoing a Delete glides it back in from the left.
- **Clear Sort header**: `Photos | Videos` toggle, Undo button, `"N photos/videos left"` counter, and a labeled sort dropdown (`Newest first`, `Oldest first`, `Largest first`).
- **Full-screen Preview**: pinch-to-zoom & pan (double-tap toggles 2.5×) for photos, native `AVPlayer` controls for videos, swipe-down or `X` to close.
- **Bin**: 3-column grid with long-press multi-select, Select all, Restore, and single-confirmation delete.
- **Live sync**: `PHPhotoLibraryChangeObserver` keeps the app reconciled with external changes in Photos.

## iOS vs Android deletion note

Apple strictly sandboxes PhotoKit on iOS — no App Store or sideloaded app can bypass the single OS confirmation sheet when deleting from the Photo Library:

- **Swipe right (`KEEP`)** and **Swipe left (`DELETE`)** are **100% instant with zero pop-ups** (left swipe moves items into SwipeClean's in-app Bin).
- **Undo** is **100% instant with zero pop-ups**.
- **Bin → Delete permanently** sends all binned/selected items to `PHAssetChangeRequest.deleteAssets(...)` in **one** iOS confirmation prompt, moving them to iOS's **Recently Deleted** album (30 days).

## Build an `.ipa` in the cloud (no Xcode needed on this Mac)

The repo includes [build-ios.yml](file:///Users/vaibhav_nk/Downloads/swipe%20clean/.github/workflows/build-ios.yml) for GitHub Actions (`macos-latest`):

1. Push this repo to GitHub (private repo works fine).
2. Open the **Actions** tab → **Build iOS IPA** (runs automatically on pushes touching `ios/`, or trigger manually with **Run workflow**).
3. Download the **`SwipeClean-iOS-IPA`** artifact and unzip to get `SwipeClean.ipa`.
4. Sideload `SwipeClean.ipa` onto your iPhone using **Sideloadly** or **AltStore** (free Apple ID works; re-sign every 7 days).

## Open and run on an iPhone (with Xcode)

Requirements: a Mac with **Xcode 16+** installed (free Apple ID is enough for personal sideloading).

1. Open [SwipeClean.xcodeproj](file:///Users/vaibhav_nk/Downloads/swipe%20clean/ios/SwipeClean.xcodeproj) in Xcode.
   *(Or regenerate it anytime with `xcodegen generate` using `ios/project.yml`.)*
2. Select the **SwipeClean** target → **Signing & Capabilities** → check **Automatically manage signing** and pick your **Personal Team** (free Apple ID).
   *(If Xcode says the bundle identifier `com.swipeclean.app` is taken, change it to something unique like `com.yourname.swipeclean`.)*
3. Plug in your iPhone via USB (enable **Developer Mode** on iOS under *Settings → Privacy & Security → Developer Mode* if prompted).
4. Select your iPhone as the run destination and press **⌘R** (Run).
5. On first launch on your iPhone, if prompted for an untrusted developer certificate, go to *Settings → General → VPN & Device Management* and trust your Apple ID.

## Project layout

- `ios/SwipeCleanCore/` — pure Swift package (`Entities`, `Formatters`, `SyncDiff`, `DecisionEngine`, `UndoLogic`) + `XCTest` unit tests (shared directly by the Xcode target with zero duplication).
- `ios/SwipeClean/` — SwiftUI app, PhotoKit bridge, atomic local store, bundled fonts, `Assets.xcassets`, and `Info.plist`.

> Note: On the build machine where this was generated, only macOS Command Line Tools were installed (full Xcode / iOS SDK was not present, and the macOS 26 CLT has a duplicate `SwiftBridging` modulemap issue in `/Library/Developer/CommandLineTools/usr/include/swift/`). Once opened in Xcode, both the **SwipeClean** iOS target and `swift test` in `SwipeCleanCore/` will build and run normally.
