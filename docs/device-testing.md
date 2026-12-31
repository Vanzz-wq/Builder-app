# Test Pocket on a physical ARM64 Android phone

This is a device test plan. The worker and the Kotlin build have been exercised on a Linux host. A phone result has **not** been recorded. No root, remote build machine, TCP listener or Termux command permission is required.

## 1. Prepare a test device

Install the matching BuilderApp debug build using the [source instructions](../README.md#build-builderapp). Use an ARM64 device running Android 8+ with at least 1.5 GiB of available RAM and 1 GiB free after setup. Allow several GiB for installation and dependency caches. These gates are provisional.

Install **Termux** from a [supported upstream channel](https://github.com/termux/termux-app#installation) with package ID `com.termux`. Use a clean profile without private keys or other secrets. Termux is a second trusted local app. Review the [worker](../tools/termux/worker.py) before using it. Never run instructions from an imported project.

In Termux, while online, install packages and check out the **same revision** as BuilderApp. Substitute the actual reviewed commit ID.

```sh
pkg update
pkg install git python openjdk-21 gradle aapt curl unzip
git clone https://github.com/Vanzz-wq/Builder-app.git
cd Builder-app
git checkout REVIEWED_COMMIT_ID
java -version
gradle --version
aapt2 version
command -v zipalign
```

Select OpenJDK 21 if several JDKs are present. Termux package versions roll. Record `pkg list-installed` for the relevant packages. Gradle 8.11.1 is the host reference. A different Gradle version on Android needs validation.

## 2. Supply the SDK and cache dependencies

Use a licensed Android SDK Platform 35 revision 2 `android.jar` that includes framework resources. No SDK is redistributed. Review the [Android SDK terms](https://developer.android.com/studio/terms) first. Only if you accept and can comply, you can fetch the platform directly from Google on your phone. Alternatively, use your existing licensed installation and set the absolute path to the JAR. Keep it in Termux private storage.

```sh
mkdir -p "$HOME/.builderapp-sdk"
export BUILDER_ANDROID_JAR="$HOME/.builderapp-sdk/android.jar"
(
  set -e
  cd "$HOME/.builderapp-sdk"
  curl -fL https://dl.google.com/android/repository/platform-35_r02.zip -o platform.zip
  echo '0988cacad01b38a18a47bac14a0695f246bc76c1b06c0eeb8eb0dc825ab0c8e0  platform.zip' | sha256sum -c -
  unzip -p platform.zip android-35/android.jar > android.jar
  echo '4566663c3876e022b4fa4ced8c8697c4ab1688267f090114fd92d027b32e619b  android.jar' | sha256sum -c -
)
```

Stop on any error. These hashes identify the files used in host testing. They are not publisher signatures. Export the variable again in each new shell.

```sh
python tools/termux/worker.py doctor
python tools/termux/worker.py setup
```

Doctor checks Android, CPU, available disk, SDK entries, Java, Gradle, AAPT2 and zipalign. Setup explicitly resolves the pinned Kotlin compiler, standard library and D8 from Maven Central and Google Maven with Gradle checksum verification. It sends no project source. The optional R8 cache inside BuilderApp is separate and unnecessary for Pocket.

## 3. Run the offline test

1. Enable airplane mode and disable Wi-Fi. In Termux, run `python tools/termux/worker.py serve`. Wait for **Ready**. Keep the session alive, preferably in split screen. No storage permission or `allow-external-apps` setting is needed.
2. In BuilderApp, leave offline mode on. Choose **Tools → Local worker → Check worker**, then **Termux → BuilderApp → Use this folder** in Android's picker. The correct folder is `$HOME/BuilderApp` in Termux, separate from the repository. Do not select Downloads or your home directory.
3. Use **Projects → + → Save Pocket ZIP**. Import it with **Import project → ZIP archive**, then tap the project name and **Build**. Alternatively, import a clean Pocket folder. Only `src/main/kotlin/MainActivity.kt` may change, up to 64 KiB. Leave the other five files byte-for-byte intact. Save your changes before reimporting.
4. Select the Pocket module and **Debug APK → Build APK**. Review the warning and choose the same worker folder. Observe actual Gradle output. The clock button on Home and Build opens **History**, which holds a bounded log, elapsed time and any verified output.
5. If successful, export the APK locally and use **Install**. If Android requests the unknown-app permission, grant only for this test, return and tap Install again. Revoke it afterward. Check that the activity opens with the expected text. Never install unreviewed code.
6. Change the text to a unique string, reimport, compile and reinstall. A new visible string verifies source changes. Repeat with a deliberate Kotlin syntax error. Expect file and line diagnostics with no installable result. Change `build.gradle` and confirm rejection before source transfer. Exercise cancellation and verify there is no successful artifact.
7. Stop the worker with Ctrl+C. Check `~/BuilderApp` and Termux temporary storage for leftover jobs after interruptions. Clear the dedicated cache `~/.builderapp-gradle` manually if desired. Clearing BuilderApp data does not clear Termux.

## Troubleshooting

| Symptom | Action |
| --- | --- |
| Missing or stale worker | Check the selected provider and device clock. Keep Termux active. Only one job is accepted at a time. If the provider is absent, use a compatible Termux distribution. |
| Missing ELF tool or linker failure | Use ARM64 Termux packages and inspect `command -v aapt2 zipalign`. Do not copy desktop binaries into app storage. |
| Missing dependencies offline | Run setup explicitly on a trusted network with the same revision and Gradle version. Never bypass verification on a checksum mismatch. |
| Gradle native services or JVM fails | Record Java and Gradle versions, device and first failure. The worker disables native services and file watching. Android process policies and Termux package differences remain unverified. |
| Exit 137, killed daemon or timeout | Free memory, keep Termux in foreground and check Android background limits. Stop the session if a child process outlives cancellation. |
| Signing or installer failure | Check Keystore support, disk space and Android install restrictions. A host-signed Pocket install has a different key. Remove that disposable fixture before testing. |

Record commit, device model, ABI, API, Termux distribution and package versions, available memory, network state, elapsed time, APK SHA-256 and launch result. Redact source, private paths and identifiers before sharing diagnostics. A host build or a successful Gradle log alone cannot establish a passing phone test.
