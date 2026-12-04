---
name: cmp-release-ios
description: Build and ship the iOS app WITHOUT a Mac using GitHub Actions macOS runners, XcodeGen, fastlane match and TestFlight. Use for iOS builds, signing, TestFlight, App Store submission, unsigned IPAs, or iOS-only build failures.
---

# iOS release (no Mac)

Source of truth: `docs/RELEASE-IOS.md`. Pipeline: Gradle builds `Shared.framework` → XcodeGen generates `iosApp.xcodeproj` from `iosApp/project.yml` → fastlane `match` signs → `build_app` → TestFlight.

## Decision
- **No Apple Developer account yet** → run workflow **iOS unsigned IPA** (proves the build, gives an IPA for AltStore/Sideloadly). Cannot reach TestFlight/App Store.
- **Have the paid account ($99/yr)** → one-time setup in `docs/RELEASE-IOS.md`, then every tag `vX.Y.Z` pushes a TestFlight build.

## Debug loop (no Mac)
1. Push → CI job `ios-compile` (Kotlin/Native link) must pass.
2. Run **iOS unsigned IPA**; read the xcodebuild log in Actions; fix; repeat.
3. Kotlin iOS code (`iosMain`) was written blind: first real-device test must exercise camera/gallery, scan (`compressToJpeg`), settings persistence.

## App Review gates
Guideline 5.1.2(i) consent dialog before first scan (already implemented, do not remove); reviewer notes must include a demo API key; privacy policy URL; age rating; Info.plist camera/photo strings (already in `project.yml`).

## Never
Commit `.p8`, `.p12`, profiles. Change `BUNDLE_ID` after first upload.
