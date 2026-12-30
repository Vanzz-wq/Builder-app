![BuilderApp Local Kotlin Builds](assets/releases/native.png)

# v0.2.0-alpha.2 — Local Kotlin Builds

**Android pre-release · Physical device validation pending**

Your device. Your code. Your builds.

## What's new

Pocket is a minimal Android Gradle project with a real Kotlin activity. BuilderApp can export its sources, validate an imported copy and pass the editable Kotlin file to a local Termux worker. The worker compiles resources and Kotlin, runs D8, packages the APK and aligns it. BuilderApp checks the returned archive and signs it with a dedicated Android Keystore debug key.

The original Hello experiment remains available without Termux. The new path uses a separate toolchain and signing identity.

## Install the APK

Download **BuilderApp-v0.2.0-alpha.2.apk** from the release assets. Verify its SHA-256 before installing on an ARM64 Android 8+ test device. If replacing a differently signed development build, export your projects and APKs before uninstalling it. Uninstalling removes private app data and local signing keys.

- APK SHA-256 `f7153314012f39e3e44d11706218a70bf68fed1d1fc907b6b0456d26649aa6f7`
- Signing certificate SHA-256 `37510bcfee095b2a6165615921a397a49699f7828a646b498b31c04a981e925b`

**BuilderApp-v0.2.0-alpha.2-source.zip** contains the complete project, README and Gradle Wrapper. **SHA256SUMS.txt** covers all three downloadable files.

## Build and test

Use JDK 17, SDK Platform 35 and Build Tools 35.0.0 to build BuilderApp.

```sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Follow the [phone setup guide](https://github.com/Vanzz-wq/Builder-app/blob/v0.2.0-alpha.2/docs/device-testing.md) for ARM64 Termux, OpenJDK, Gradle, AAPT2 and licensed SDK stubs. Setup downloads missing dependencies. Worker builds always request Gradle offline mode. The sample requires Android API 26+, at least 1.5 GiB available RAM and 1 GiB free storage after setup.

## Verification and limits

Valid Kotlin and a deliberate syntax error were tested with the worker on Linux. Android SDK tools verified the host-generated Pocket APK signature, alignment and launcher. No physical phone result is claimed. Android process restrictions, provider compatibility and Keystore behavior still require testing.

The app supports one reviewed recipe and one editable Kotlin file. Pocket supports debug builds only. Arbitrary Gradle scripts and Android Gradle Plugin projects remain blocked. No cloud compiler or account is involved. After confirmation, Termux receives local source and can retain logs or temporary files after interruption. Treat it as a trusted app.

The next milestone is a repeatable offline ARM64 build and install with a changed text literal.
