<picture>
  <source media="(prefers-reduced-motion: no-preference)" srcset="assets/banner.svg">
  <img src="assets/banner.png" width="100%" alt="BuilderApp — Your device. Your code. Your builds.">
</picture>

[![Kotlin 2.1.20](https://img.shields.io/badge/Kotlin-2.1.20-177954)](gradle/libs.versions.toml)
[![Android API 26+](https://img.shields.io/badge/Android-API%2026%2B-177954)](app/build.gradle.kts)
[![MIT](assets/license.svg)](LICENSE)
[![Android CI on main](https://github.com/Vanzz-wq/Builder-app/actions/workflows/ci.yml/badge.svg?branch=main&event=push)](https://github.com/Vanzz-wq/Builder-app/actions/workflows/ci.yml)
[![Published release including pre-releases](https://img.shields.io/github/v/release/Vanzz-wq/Builder-app?include_prereleases&color=177954)](https://github.com/Vanzz-wq/Builder-app/releases)

# BuilderApp

**Your device. Your code. Your builds.**

BuilderApp is a native Kotlin Android app for working with local Android projects. The goal is to compile APKs on a phone without uploading source code.

**[v0.2.0-alpha.3 — Native workspace](RELEASE_NOTES.md)** is in development. Slide across the floating dock to switch between Home, Projects, Build and Tools. The separate round button opens Settings. Open the clock on Home or Build to inspect previous attempts.

**Pocket** is the first supported imported Gradle project. It compiles a real Kotlin activity with a fixed build recipe in Termux and returns the unsigned APK to BuilderApp for signing. **The pipeline has passed host tests. No physical Android build has been verified.** Other Gradle and Android Gradle Plugin projects remain inspection-only.

[Physical phone setup](docs/device-testing.md) · [Build from source](#build-builderapp) · [Engine design](docs/architecture.md) · [Privacy](PRIVACY.md)

## Install the previous published build (v0.2.0-alpha.2)

For the redesigned interface, [build this revision](#build-builderapp). Use matching app and worker revisions.

[Download signed APK](https://github.com/Vanzz-wq/Builder-app/releases/download/v0.2.0-alpha.2/BuilderApp-v0.2.0-alpha.2.apk) · [Source ZIP](https://github.com/Vanzz-wq/Builder-app/releases/download/v0.2.0-alpha.2/BuilderApp-v0.2.0-alpha.2-source.zip) · [SHA-256 checksums](https://github.com/Vanzz-wq/Builder-app/releases/download/v0.2.0-alpha.2/SHA256SUMS.txt)

Use an ARM64 Android 8.0+ test device. Verify the download against the checksums, open the APK and follow Android’s installation prompt. If prompted, allow installation from your chosen app only for this install. Revoke the permission afterward.

**Upgrading from a development build?** Android cannot update an app signed with a different key. Export projects and APKs before uninstalling a conflicting debug build. Uninstalling deletes private files, build history and local signing keys.

The APK includes the app and samples. Pocket also requires [local Termux setup](docs/device-testing.md). No cloud account is needed.

## Working locally

- **Project library** — Copy a ZIP or folder through Android’s system picker. Inspect likely modules, literal package names and common variants. Browse the private copy with **Files**, preview text, rename the local entry, export a ZIP or delete the copy.
- **Build workspace** — Check the local worker, start a Pocket debug build and inspect Gradle output and elapsed time. History offers export, sharing or Android installation for verified outputs.
- **Device controls** — Check ABI, Android version, available RAM and storage. Set a disk reserve, offline mode, theme and language. English and Indonesian are included.
- **Private by default** — No account, analytics, ads, remote builds or project sync. App backup is disabled. A user-selected export or recipient can move a copy outside app storage.

### Floating workspace

<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="assets/screens/home.png">
  <img src="assets/screens/dock.gif" width="560" alt="Dragging the selection from Home to Tools, interrupting the return spring, then returning Home">
</picture>

This recording uses real Compose pointer input and rendered frames, cropped to the dock. The test canvas uses the lightweight glass fallback. On compatible Android 13+ hardware, an AGSL lens refracts the content underneath the dock. **Settings → Glass quality** lets you choose adaptive glass, frost or solid surfaces. **Reduce motion** removes dock overshoot and page transitions.

Inter and JetBrains Mono are bundled locally under the [Inter](app/src/main/assets/inter.txt) and [JetBrains Mono](app/src/main/assets/jetbrainsmono.txt) SIL Open Font Licenses.

<p>
  <img src="assets/screens/home.png" width="32%" alt="Dark phone home with the ARM64 requirement and import actions">
  <img src="assets/screens/build.png" width="32%" alt="Pocket debug configuration on an unsupported host">
  <img src="assets/screens/tools.png" width="32%" alt="Bundled tools and Termux requirements">
</p>

[Light tablet layout](assets/screens/tablet.png) · [Reproduce these captures](docs/verification.md#compose-interface)

These are native Compose renders of MainActivity using Robolectric. The test host lacks ARM64 support, so Build is disabled. No device compilation is pictured.

Use **Projects → + → Pocket** to create a private copy of the Kotlin sample. Open the project to check its recipe. A module marked *Inspection only* can still be exported. **Tools → Environment setup** explains how to prepare Termux. The optional R8 download is independent of the worker.

For a finished attempt, open **History → Build details → View logs** to search, copy or export its output. Log timestamps reflect when BuilderApp observed each line. Check for private paths before sharing logs.

## Build BuilderApp

[Android CI checks and APK downloads](docs/verification.md#android-ci-audit) · [Manual release procedure](docs/verification.md#release-controls)

Use Android Studio Meerkat or a compatible version with JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Install the SDK through SDK Manager and review its license. Open the repository root, sync Gradle and run the **app** configuration, or use a terminal with `ANDROID_HOME` configured.

```sh
git clone https://github.com/Vanzz-wq/Builder-app.git
cd Builder-app
./gradlew assembleDebug
```

Windows users can use `gradlew.bat assembleDebug`. The debug APK is written to **`app/build/outputs/apk/debug/app-debug.apk`**. Install it from Android Studio or with `adb install -r app/build/outputs/apk/debug/app-debug.apk` on an authorized test device.

For an unsigned release build, run `./gradlew assembleRelease`. Find the result at `app/build/outputs/apk/release/app-release-unsigned.apk`. [Sign your own build](https://developer.android.com/build/building-cmdline#sign_cmdline) before installing. The published APK uses a dedicated alpha certificate. Its private key is excluded from the source.

First-time setup and uncached build dependencies require internet access. After caching, try `./gradlew --offline assembleDebug`. Run `./gradlew test lintDebug` for host checks. Building BuilderApp itself does not establish on-device compilation support.

## Compile Kotlin locally

1. Follow the [ARM64 testing guide](docs/device-testing.md) to provision Termux, SDK 35 and the verified dependencies. Only setup needs a connection.
2. Start the local worker, then choose **Tools → Local worker → Check worker** and select **Termux → BuilderApp**.
3. Use **Projects → + → Save Pocket ZIP**. Optionally edit [MainActivity.kt](sample-projects/pocket/src/main/kotlin/MainActivity.kt), leaving the rest of the project intact. Import the ZIP or folder.
4. Tap the project name, then choose **Build → Debug APK → Build APK**. Confirm the transfer of this single source file to Termux on your device. Select the worker folder again.
5. Open **History** for the real compiler log, errors or verified APK. Inspect all code before installing.

The worker uses a reviewed Gradle recipe with Kotlin 2.1.20, Android resource linking, D8 and alignment. Imported scripts, wrappers and plugins are never executed. See the [actual host build log](docs/host-build.txt) for the compiler error and success paths.

## Built-in Hello experiment

<picture>
  <source media="(prefers-reduced-motion: no-preference)" srcset="assets/pipeline.svg">
  <img src="assets/pipeline.png" width="100%" alt="Hello source to DEX and manifest, signing and verification">
</picture>

On an ARM64 device, choose **Projects → + → Hello**, enter optional text, keep **Debug APK** selected and tap **Build APK**. Check **History** for the actual result. The [two-line language](sample-projects/hello/main.builder) only defines an activity and a text literal. The sample needs no network, SDK download or root. It does not compile Kotlin source.

| Component | Compatibility in this alpha |
| --- | --- |
| Android | Minimum API 26, target 35. ARM64 only for the sample. Physical coverage pending. |
| Resources | Pocket requires 1.5 GiB available RAM and 1 GiB free storage. Hello requires 128 MiB available RAM and the selected disk reserve. |
| dexlib2 and binary XML | Embedded code generation for Hello only |
| Signing and alignment | Android Keystore and apksig v2 path pending device tests. Host checks use zipalign. |
| D8 / R8 | Pocket resolves D8 8.9.35 during setup. The optional Tools cache is independent. |
| OpenJDK, Gradle, Kotlin compiler | Termux OpenJDK 21 and Gradle with a pinned JVM compiler. Device validation pending. |
| SDK platforms and AAPT2 | User-supplied SDK 35 and Termux ARM64 AAPT2 and zipalign |
| Imported builds and release signing | Pocket debug only. No release signing. |

## Architecture

![Compose connects to a ViewModel and Room. The Pocket path produces a private APK from local source.](assets/architecture.svg)

Compose and Material 3 render state from a Kotlin ViewModel, coroutines and Flow. Room stores project metadata and attempts. DataStore persists preferences. Separate Kotlin modules handle compatibility, bounded storage, tool downloads and compilation. See [architecture and distribution research](docs/architecture.md) and the [verification procedure](docs/verification.md).

## Next steps

The next milestones are ARM64 validation, stronger isolation and broader Gradle support. [Roadmap](ROADMAP.md) lists the gates before accepting executable projects.

Read [Contributing](CONTRIBUTING.md) for host and device checks and [Security](SECURITY.md) for private reporting. Never post private source or signing keys.

---

<img src="assets/logo.svg" width="24" alt=""> **BuilderApp** · [MIT](LICENSE) · [Changelog](CHANGELOG.md) · [Archived web prototype](https://github.com/Vanzz-wq/Builder-app/tree/legacy/web-preview)
