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
