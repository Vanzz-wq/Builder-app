![BuilderApp](assets/banner.png)

# v0.2.0-alpha.3 — Native workspace

**Pre-release draft · Physical ARM64 testing pending**

Your device. Your code. Your builds.

## What changed

- Drag across four floating destinations or tap the separate Settings button. Use the clock on Home or Build to open history.
- Create a local Pocket project, or search and sort imported projects. Review module compatibility before starting a build.
- Follow observed compiler and signing stages. Search, copy or export timestamped logs from the console.
- Open an attempt to check its duration, verification outcome and APK details. Inspect the checksum before exporting or sharing.
- Follow the setup guide in English or Indonesian. Manage the optional R8 cache independently of the Termux worker.
- Explore local project files and preview text without executing imported scripts.
- Choose glass quality, reduce spring motion and read code in bundled JetBrains Mono.

## Interface

![Floating navigation recording](assets/screens/dock.gif)


![Pocket configuration on the test host](assets/screens/build.png)

[Home](assets/screens/home.png) · [Tools](assets/screens/tools.png) · [Tablet settings](assets/screens/tablet.png)

Captured from MainActivity with Robolectric native graphics. The host fails the ARM64 check, so compilation is disabled.

## Install and test

For the signed release build, verify the APK against SHA256SUMS.txt, open it on the phone and follow the Android installer. The debug build below uses a different key. To test this revision, use JDK 17, SDK 35 and Build Tools 35.0.0. Run the following from the source root.

```sh
./gradlew test lint assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Android requires matching signing certificates for updates. Export projects and artifacts before uninstalling a conflicting build. Uninstalling removes private history and local debug keys.

## Scope and privacy

Use Android 8 or newer. The experimental builders require ARM64. Try **Projects → + → Hello** offline, or follow [the physical testing guide](docs/device-testing.md) for Pocket. Pocket needs a matching local Termux checkout, an SDK platform and online dependency setup before offline builds. General Gradle recipes and release signing remain unavailable.

BuilderApp does not upload projects or collect analytics. Confirming a Pocket build sends one Kotlin file to Termux on the same device. Shared and exported copies are controlled by the destination. Logs can contain file names and compiler diagnostics. Review them before sharing.

Host tests cannot validate Android Keystore, Termux document grants, process survival or package installation on physical hardware.
