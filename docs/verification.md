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
