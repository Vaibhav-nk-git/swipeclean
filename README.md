# SwipeClean

SwipeClean is a native Android app for freeing storage by sorting your photo and video library one item at a time.

- **Swipe right** to keep an item (never shown again).
- **Swipe left** to move it straight to the Recycle Bin (`MediaStore.IS_TRASHED = 1`).
- **Recycle Bin** is the only place files are permanently deleted, one item at a time, with live progress and no system pop-up dialogs.

## Features

- **Home**: calm overview with Photos and Videos progress cards and a Recycle Bin summary.
- **Sort**: smooth swipe deck with next-card peek, drag tints/icons, Trash / Skip / Keep buttons, unlimited Undo backed by Room (`action_log`), per-type sort order (Newest first for photos, Largest first for videos), and a one-time dismissible hint.
- **Preview**: full-screen pinch-to-zoom & pan for photos and Media3 ExoPlayer controls for videos.
- **Bin**: 3-column thumbnail grid with long-press multi-select, Select all, Restore, and single-confirmation permanent deletion.
- **Live progress**: runs one item at a time in an application-scoped coroutine (survives navigation and rotation), keeps the screen awake, supports Cancel, and lets you retry failed items.
- **Sync**: MediaStore scan on launch plus a debounced `ContentObserver` for external changes.
- **Light & dark themes**: follows the system theme with a calm neutral palette and one slate-teal accent.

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
