# Verification scope

## Host

The wrapper uses Gradle 8.11.1. Its JAR SHA-256 is `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046`. Compare it with [Gradle's published checksum](https://services.gradle.org/distributions/gradle-8.11.1-wrapper.jar.sha256). The distribution checksum is pinned in the wrapper properties.

With JDK 17 and Android Build Tools 35.0.0, run the following on Linux or macOS after the initial online setup.

```sh
./gradlew --offline assembleDebug test lintDebug
tools="$ANDROID_HOME/build-tools/35.0.0"
for apk in app/build/outputs/apk/debug/app-debug.apk core/buildengine/build/sample/hello.apk
do
  "$tools/apksigner" verify --verbose "$apk" || exit 1
  "$tools/zipalign" -c 4 "$apk" || exit 1
  "$tools/aapt" dump badging "$apk" || exit 1
done
"$tools/dexdump" -d core/buildengine/build/sample/hello.apk
```

The host fixture's package is `dev.builderapp.hello`. The launcher should be `dev.builderapp.hello.Hello`. Inspect the emitted instructions for the text literal and calls to setText and setContentView. The test uses a random local key. Do not distribute its keystore or use the fixture as a release.

## Physical device gate

No physical-device result is recorded for this alpha. Follow the [device checklist](../CONTRIBUTING.md#device-checklist). Keep a separate record for each phone with the commit, OEM, Android API, primary ABI, free memory, free space, offline setting, exact input and observed result.

A passing on-device experiment requires an APK produced by **the installed BuilderApp** in airplane mode, a verified signature, a successful system install and a visible, newly chosen text literal. Change the text and repeat to check signing continuity. Installing the host fixture cannot satisfy this gate. Remove any host fixture first because its test certificate differs.

## Pocket host integration

Use JDK 17, Gradle 8.11.1, Python 3.10+ and SDK Build Tools 35.0.0. Run from the repository root. Gradle resolves only the pinned worker dependencies during the first command that calls it. BuilderApp itself must already have its dependencies cached for the offline step.

```sh
export BUILDER_ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
./gradlew -p sample-projects/pocket resolveTools
./gradlew -p sample-projects/pocket --offline assembleDebug
python3 tools/termux/test_worker.py
./gradlew --offline -PpocketApk=sample-projects/pocket/build/unsigned.apk clean test lintDebug assembleDebug
file=core/buildengine/build/sample/pocket.apk
apksigner verify --verbose "$file"
zipalign -c -v 4 "$file"
aapt dump badging "$file"
dexdump -d "$file" | grep 'Compiled from Kotlin'
```

The Python harness invokes the actual worker build function and requires the Gradle executable on PATH. It compiles valid and invalid input using temporary directories. The [captured output](host-build.txt) shows both cases. The Gradle test property feeds the host-built unsigned Pocket APK through the same Kotlin structure checks, signing and signature verification code used by BuilderApp with a disposable test key.

These tests exclude the Android-only preflight, document-provider grants, Keystore, installation and actual device execution. Follow the [physical device guide](device-testing.md) to exercise those boundaries. Do not count a Linux build as a phone result.

## Android CI audit

Of the 20 historical runs examined for `ci.yml`, 12 ran Android CI and eight belonged to the archived web project. There were two different failure points.

- Older checkout actions tried to fetch an unrecognized 64-character ref. [The failing tag job](https://github.com/Vanzz-wq/Builder-app/actions/runs/52807085357) stopped before Java setup. The repository uses SHA-256 Git objects. Checkout v7.0.1 detects that format. CI prints the object format and verifies the checked-out commit against the event SHA, including the merge commit for a pull request.
- [The latest failed main run](https://github.com/Vanzz-wq/Builder-app/actions/runs/52808980053/job/163465516300) passed checkout. Pocket failed at `:resolveTools` because strict dependency verification lacked the transitive [coroutines BOM 1.8.0 POM digest](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-bom/1.8.0/kotlinx-coroutines-bom-1.8.0.pom.sha256). A clean Gradle cache reproduced it. The repair adds the Maven Central digest without changing compiler versions or relaxing verification. Recheck from an empty Gradle home when updating dependencies.

The Linux runner uses JDK 17, the repository’s Gradle 8.11.1 wrapper, AGP 8.9.2, Kotlin and Compose compiler 2.1.20, KSP 2.1.20-1.0.32, SDK Platform 35 and Build Tools 35.0.0. The worker test also resolves Gradle through that wrapper. No conditional success is allowed for tests, lint or artifact verification.

CI runs for pushes to main, pull requests targeting main and manual dispatch. Documentation, issue-template and presentation-only changes are excluded from automatic builds. The main badge reports push runs on main. For a PR, inspect its own checks. The web prototype remains on its legacy branch.

Download the **BuilderApp-debug** artifact from a successful Android CI run within 14 days. Extract it and run `sha256sum -c SHA256SUMS.txt` in that directory. The debug signer is ephemeral. The upload contains the app APK and its checksum only. GitHub runs repository fixtures, never end-user projects. This does not test ARM64, Android Keystore, SAF permissions or installation. Follow the [phone test plan](device-testing.md) separately.

## Release controls

Update the version code, version name and matching release notes before dispatching **Prepare Android pre-release** on main. It calls the same CI checks, runs release lint and assembly, and retains an unsigned APK for seven days. The separate write-enabled job only prepares a draft for a new version. It rejects existing releases. Signing credentials stay outside Actions. Download the unsigned artifact, align and sign it privately, verify its signer and alignment, then attach the signed APK and checksums to the draft for review. No automatic publishing or debug APK distribution through Releases.

## Compose interface

Run `./gradlew :app:testDebugUnitTest --rerun-tasks` with JDK 17. The first run also downloads the Robolectric Android runtime from Maven Central. The tests launch MainActivity using Android native graphics on the host. Look in `app/build/screens/` for the unedited render captures.

- Android 14, 390 × 844 dp, dark. Skip the introduction, create Pocket from bundled assets, open its details, select the build configuration, verify the release blocker and switch to Indonesian.
- Android 15, 840 × 1024 dp, light. Open Settings through the floating button and instantiate the AGSL lens.

To record a dock gesture and measure CPU draw time, run the following commands from the repository root.

```sh
BUILDER_CAPTURE=1 ./gradlew :app:testDebugUnitTest --tests '*StudioTest*' --rerun
ffmpeg -framerate 125/6 -i app/build/gesture/%03d.png -filter_complex 'crop=780:210:0:1478,scale=600:-1:flags=lanczos,split[a][b];[a]palettegen[p];[b][p]paletteuse=dither=bayer' -loop 0 -y assets/screens/dock.gif
```

The phone test advances Compose by 48 ms between samples, interrupts a spring and checks the selected destination. The PNG files are real software-canvas captures. The draw samples in `app/build/gesture/times-ns.txt` exclude input, layout and PNG encoding. They measure Robolectric overhead and software drawing, not device refresh rate. In the initial 64-frame capture at 780 × 1688 pixels, the host software draw took 50.7 ms at the median and 101.3 ms at the 95th percentile (nearest rank). The canvas bypasses hardware layer replay. Frame capture is driven by the test clock.

On Android hardware, use System Trace / FrameTimeline during repeated scrolling and dock drags. Compare Adaptive and Solid on 60 and 120 Hz displays against 16.7 and 8.3 ms budgets. Check for missed frames and excess GPU work. Verify that underlying scrolling content bends while labels remain sharp, including after rotation.

The host reports its own ABI and storage values. No project is compiled for these screenshots. They do not exercise an emulator, a physical device, the document provider, package installer or Android Keystore.

Before signing a release, repeat the navigation with large fonts, TalkBack, animation scale zero, gesture and three-button navigation. Rotate during a build, cancel a worker job and inspect history. Follow the [ARM64 procedure](device-testing.md) for signed output and offline worker checks.

On shared GitHub runners, the verification task sets `-PciGraphics` to resolve the Robolectric group and its Android test runtimes through Google's Maven Central mirror. This keeps large graphics downloads separate from the normal Maven Central endpoint. Ordinary local builds, the Pocket recipe and the Android app do not use this setting.
