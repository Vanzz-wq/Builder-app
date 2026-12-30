<picture>
  <source media="(prefers-reduced-motion: no-preference)" srcset="assets/banner.svg">
  <img src="assets/banner.png" width="100%" alt="BuilderApp — Your device. Your code. Your builds.">
</picture>

[![Kotlin 2.1.20](https://img.shields.io/badge/Kotlin-2.1.20-177954)](gradle/libs.versions.toml)
[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-177954)](app/build.gradle.kts)
[![MIT](assets/license.svg)](LICENSE)
[![Android CI](https://github.com/Vanzz-wq/Builder-app/actions/workflows/ci.yml/badge.svg)](https://github.com/Vanzz-wq/Builder-app/actions/workflows/ci.yml)
[![Published release including pre-releases](https://img.shields.io/github/v/release/Vanzz-wq/Builder-app?include_prereleases&color=177954)](https://github.com/Vanzz-wq/Builder-app/releases)

# BuilderApp

**Your device. Your code. Your builds.**

BuilderApp is a native Kotlin Android app for working with local Android projects. The goal is to compile APKs on a phone without uploading source code.

**[v0.2.0-alpha.1 — Native Android Foundation](RELEASE_NOTES.md)** is a source preview. You can import and inspect projects. **Imported Gradle projects cannot be built yet.** A small experimental compiler targets the bundled Hello sample. Physical Android verification is pending. The release badge reflects published GitHub releases only.

[Build from source](#build-builderapp) · [Engine design](docs/architecture.md) · [Privacy](PRIVACY.md) · [Roadmap](ROADMAP.md)

## Working locally

- **Project library** — Copy a ZIP or folder through Android’s system picker. Inspect likely modules, literal package names and common variants. Rename the local entry, export a ZIP or delete the copy.
- **Build workspace** — Edit the Hello text, check compatibility, start a debug attempt and inspect stages and elapsed time. History offers export, sharing or Android installation for verified outputs.
- **Device controls** — Check ABI, Android version, available RAM and storage. Set a disk reserve, offline mode, theme and language. English and Indonesian are included.
- **Private by default** — No account, analytics, ads, remote builds or project sync. App backup is disabled. A user-selected export or recipient can move a copy outside app storage.

![Concept artwork only, showing Projects and the experimental Hello workspace](assets/concept.svg)

*Design concept. Device screenshots are pending.*

## Build BuilderApp

Use Android Studio Meerkat or a compatible version with JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Install the SDK through SDK Manager and review its license. Open the repository root, sync Gradle and run the **app** configuration, or use a terminal with `ANDROID_HOME` configured.

```sh
git clone https://github.com/Vanzz-wq/Builder-app.git
cd Builder-app
./gradlew assembleDebug
```

Windows users can use `gradlew.bat assembleDebug`. The debug APK is written to **`app/build/outputs/apk/debug/app-debug.apk`**. Install it from Android Studio or with `adb install -r app/build/outputs/apk/debug/app-debug.apk` on an authorized test device.

First-time setup and uncached build dependencies require internet access. After caching, try `./gradlew --offline assembleDebug`. Run `./gradlew test lintDebug` for host checks. Building BuilderApp itself does not establish on-device compilation support.

## Local compiler experiment

<picture>
  <source media="(prefers-reduced-motion: no-preference)" srcset="assets/pipeline.svg">
  <img src="assets/pipeline.png" width="100%" alt="Hello source to DEX and manifest, signing and verification">
</picture>

On an ARM64 device, choose **Try Hello**, enter optional text, keep **Debug APK** selected and tap **Build sample APK**. Check **History** for the actual result. The [two-line language](sample-projects/hello/main.builder) only defines an activity and a text literal. The sample needs no network, SDK download or root. It does not compile Kotlin source.

| Component | Compatibility in this alpha |
| --- | --- |
| Android | Minimum API 26, target 35. ARM64 only for the sample. Physical coverage pending. |
| Resources | At least 128 MiB available RAM and the selected free-space reserve (64 MiB by default) for sample admission. These thresholds are provisional. |
| dexlib2 and binary XML | Embedded code generation for Hello only |
| Signing and alignment | Android Keystore and apksig v2 path pending device tests. Host checks use zipalign. |
| D8 / R8 | Optional checksummed JAR cache only. Disable offline mode and request the download under Tools. |
| OpenJDK, Gradle, Kotlin compiler | No supported isolated runtime on stock Android in this version |
| SDK platforms and AAPT2 | No redistributed SDK or verified Bionic toolchain |
| Imported builds and release signing | Blocked, including when online |

## Architecture

![Compose connects to a ViewModel and Room. The Hello path produces a private APK from local source.](assets/architecture.svg)

Compose and Material 3 render state from a Kotlin ViewModel, coroutines and Flow. Room stores project metadata and attempts. DataStore persists preferences. Separate Kotlin modules handle compatibility, bounded storage, tool downloads and compilation. See [architecture and distribution research](docs/architecture.md) and the [verification procedure](docs/verification.md).

## Next steps

The next milestones are ARM64 validation, a sandboxed Android toolchain experiment and a trusted Gradle fixture. [Roadmap](ROADMAP.md) lists the gates before accepting executable projects.

Read [Contributing](CONTRIBUTING.md) for host and device checks and [Security](SECURITY.md) for private reporting. Never post private source or signing keys.

---

<img src="assets/logo.svg" width="24" alt=""> **BuilderApp** · [MIT](LICENSE) · [Changelog](CHANGELOG.md) · [Archived web prototype](https://github.com/Vanzz-wq/Builder-app/tree/legacy/web-preview)
