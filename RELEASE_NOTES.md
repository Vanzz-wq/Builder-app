![BuilderApp Native Android Foundation](assets/releases/native.png)

# v0.2.0-alpha.1 — Native Android Foundation

**Pre-release candidate · Source only · Pending maintainer review**

Your device. Your code. Your builds.

BuilderApp moves from a web prototype to a native Android project library and experimental APK compiler. This alpha is for developers testing local workflows. It cannot build imported Android Studio projects.

## What's new

- Kotlin, Compose and Material 3 replace the web interface. Choose system, dark or light appearance and English or Indonesian labels.
- Import a ZIP or folder through the Android picker. Inspect module hints and manage private copies.
- Room stores project metadata and build history. DataStore keeps preferences.
- Check ABI, Android version, storage, RAM and compatibility before starting a build.

## Experimental functionality

Hello translates a small activity declaration and editable text into DEX and binary XML. The app attempts debug signing and verification locally. Only verified APKs are eligible for export, sharing and installer handoff. Host fixture tests do not verify the Android Keystore or a running phone.

An optional R8 download is stored as verified data only. It cannot enable imported builds. Release signing, arbitrary Kotlin compilation, dependency resolution and Gradle execution are unavailable.

## Privacy and compatibility

Target devices are ARM64 phones and tablets running Android 8.0 (API 26) or later. Physical compatibility has not been confirmed. Use a disposable test device. The app needs no account or root and defaults to offline mode. App backup is disabled. Choose local document providers and remember that shared copies leave private storage. See the [privacy policy](https://github.com/Vanzz-wq/Builder-app/blob/main/PRIVACY.md).

## Build and install

Open the source in Android Studio with JDK 17, SDK Platform 35 and Build Tools 35.0.0. Initial dependency downloads may need internet access.

```sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Alternatively, run the app configuration in Android Studio. The output is BuilderApp itself. Use **Try Hello** to exercise the separate sample compiler.

## Known issues and next steps

Module detection is heuristic. Large imports and interrupted jobs need device testing. Cancellation occurs between stages. The SDK, AAPT2 and JVM require further Android compatibility and isolation work. The next milestone is repeatable ARM64 device testing before broader project support.

**Artifacts** — No release APK is attached. Debug builds use local signing identities. There is no published binary checksum.

### Local verification artifact

The clean host build produced `app/build/outputs/apk/debug/app-debug.apk` with SHA-256 `cc89ac1c0d6680507c9509986c5d4c693a0dd60fb4608aab4ade468068fc28c1`. This identifies only the local test build. Rebuilding with a different debug key changes the digest. Do not use this value to authenticate future release downloads.
