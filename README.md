# Simple Keyboard

A minimal, customizable Android keyboard (IME) written in Kotlin. No dependencies, no internet permission, no data collection.

## Features

- Russian and English layouts, two symbol pages
- Shift and Caps Lock (double tap), key repeat on hold
- Auto-capitalization: off / start of sentence / every word
- Long press: `е` gives `ё`, `ь` gives `ъ`, the globe key opens the keyboard picker
- Extra row: jump to start/end of text, move by one character, select all, copy, paste, cut (each action can be turned off)
- Full-size key hitboxes: no dead zones between keys
- Themes and custom colors (hex), key height, text size, corner radius, key spacing, key opacity
- Background photo with adjustable dimming
- Haptic feedback toggle

## Requirements

Android 7.0 (API 24) or newer.

To build locally instead: `gradle assembleDebug` (JDK 17, Gradle 8.9).

## Install

1. Install the APK (allow installation from unknown sources if asked).
2. Open **Simple Keyboard** and tap **Enable keyboard**, then turn it on in system settings.
3. Tap **Select Simple Keyboard** and choose it as the active keyboard.

## Project layout

```
app/src/main/java/com/example/simplekb/
  SimpleKeyboardService.kt   keyboard logic and layouts
  KeyboardRoot.kt            background drawing (color / photo)
  SettingsActivity.kt        settings screen
  Prefs.kt                   settings model and defaults
```

Layouts are plain strings at the top of `SimpleKeyboardService.kt`.
The app name is `app_name` in `app/src/main/res/values/strings.xml`.

## Signing and versions

Builds are signed with the debug key stored in `app/debug.keystore`, so every build can be
installed over the previous one. Because the key is in the repository, keep the repository
private (or move the key to GitHub Secrets) if you plan to distribute the APK.

Versions follow SemVer (`versionName` in `app/build.gradle.kts`, tags like `v0.2.0-alpha.1`).
Increase `versionCode` with every release.
