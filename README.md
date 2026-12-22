# SwipeClean

SwipeClean is a native photo and video cleaner (Android in Kotlin/Compose, iOS in `ios/` with SwiftUI/PhotoKit) for freeing storage one item at a time.

- **Swipe right** to keep an item (never shown again).
- **Swipe left** to move it straight to the Recycle Bin (`MediaStore.IS_TRASHED = 1` on Android; in-app Bin on iOS).
- **Recycle Bin** is the only place files are permanently deleted, one item at a time, with live progress and no system pop-up dialogs on Android.

## Download (Android & iOS)

> **Why isn't this on the App Store or Play Store?** Apple wants **$99/year** 🍎💸 and Google wants **$25** 🤖💸 — currently operating on a budget of **$0.00 and vibes**.

Grab the latest **`SwipeClean.apk`** (Android 11+) or **`SwipeClean.ipa`** (iOS 17+) from [**Releases**](https://github.com/Vaibhav-nk-git/swipeclean/releases/latest) — full step-by-step install instructions for both Android and iPhone are right on the release page (no GitHub login required).

For building from source on iOS, see [ios/README.md](ios/README.md).

## Features

- **Home**: calm overview with Photos and Videos progress cards, a Recycle Bin summary, a dark/light mode toggle (dark by default), and a `?` button to replay the tour.
- **3-step guided tour**: explains Home, swiping (`KEEP` / `DELETE`), and safe Bin deletion on first entry.
- **Sort**: uncropped `.fit` deck with next-card peek, bold `KEEP` / `DELETE` stamps, parent-space fast-swipe protection, Trash / Skip / Keep buttons, unlimited Undo with reverse-swipe animation (no noisy bottom popups), clear remaining counter, and labeled per-type sort order (Newest first for photos, Largest first for videos).
- **Preview**: full-screen pinch-to-zoom & pan for photos and Media3 ExoPlayer controls for videos.
- **Bin**: 3-column thumbnail grid with long-press multi-select, Select all, Restore, and single-confirmation permanent deletion.
- **Live progress**: runs one item at a time in an application-scoped coroutine (survives navigation and rotation), keeps the screen awake, supports Cancel, and lets you retry failed items.
- **Sync**: MediaStore scan on launch plus a debounced `ContentObserver` for external changes.
- **Typography & themes**: bundled `Plus Jakarta Sans` + `Inter` fonts (tabular numerals) and polished dark/light themes (dark mode default).

## Build from the command line

Requirements:
- JDK 17
- Android SDK (platform 37.1, build-tools 37.0.0)

```bash
./build.sh
```

This runs `./gradlew --no-daemon assembleDebug testDebugUnitTest` and copies the signed debug APK to `output/SwipeClean.apk`.

To run lint:

```bash
./gradlew --no-daemon lintDebug
```

## Install on your phone

### Option 1: Install via `adb`

```bash
adb install -r output/SwipeClean.apk
```

### Option 2: Sideload directly

1. Copy `output/SwipeClean.apk` to your Android device.
2. Open it in your file manager and allow **Install unknown apps** if prompted.
3. Tap **Install**.

## Granting All-Files Access

SwipeClean is a personal, sideloaded app that uses `MANAGE_EXTERNAL_STORAGE` so it can trash, restore, and permanently delete media silently without Android's per-batch confirmation pop-ups.

1. Launch **SwipeClean**.
2. On the onboarding screen, tap **Open settings**.
3. Turn on **Allow access to manage all files**.
4. Return to SwipeClean — it automatically detects the permission and starts scanning your library.

On Android 14+, if you also enabled **Select photos** partial access, Home displays a banner with an **Allow full access** button so you can switch to full library access.
