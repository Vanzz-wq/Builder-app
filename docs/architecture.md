# Native architecture

The repository wrapper builds BuilderApp on a development host. The app offers two independent local experiments. **Hello** assembles a two-line language in the app process. **Pocket** builds real Kotlin through a second local Android application, Termux. No project is sent to a build server.

## How Pocket builds

1. Compose screens collect Flow state from the Studio ViewModel. Android's storage picker imports a bounded copy into private storage. Room stores metadata and build history. DataStore stores preferences.
2. Static module detection does not evaluate Gradle. The selected module must match the bundled [Pocket Gradle project](../sample-projects/pocket). BuilderApp checks five fixed files and permits one editable Kotlin file. Extra source files are rejected. Wrappers, plugins, local properties and other root files are never forwarded.
3. After explicit confirmation, a temporary Storage Access Framework grant targets only the Termux documents provider and its BuilderApp directory. No full storage access, command service or network socket is used. A recently updated worker status is required. The app writes a random job ID, Kotlin input and request marker. Termux runs under its own Android UID.
4. The [worker](../tools/termux/worker.py) stages the source with a trusted local copy of the Gradle project in a fresh temporary directory. It launches a fixed argument list with offline dependency resolution, one worker, file watching disabled and no persistent daemon. Gradle may fork a single-use JVM. The worker limits Gradle, Kotlin and D8 heaps separately to 384, 512 and 768 MiB. These are not total resource quotas.
5. The [recipe](../sample-projects/pocket/build.gradle) compiles resources with AAPT2, links the manifest against SDK 35, compiles Kotlin 2.1.20, packages bytecode, runs D8 8.9.35 with the runtime dependencies, stores the entries and aligns the ZIP. This is a custom Android Gradle project. Android Gradle Plugin builds, product flavors, additional modules, native dependencies and user-defined Gradle tasks are unsupported.
6. The worker retains the last 32 KiB of combined compiler output. Exit zero, a new unsigned APK and a matching transfer digest are required. BuilderApp checks size, expected ZIP entries, package, activity and absence of requested permissions, signs with a separate Android Keystore debug key and verifies the APK v2 signature. A checksum detects transfer errors. It cannot authenticate a compromised worker.
7. Cancellation signals the worker, which kills the Gradle process group. The worker has a ten-minute limit and the app waits up to eleven minutes. Android can kill either process. Escaped children, interrupted transfers and private cache remnants require device testing. There is no durable scheduler.

## Toolchain sources and licenses

| Component | Source and constraints |
| --- | --- |
| OpenJDK | [Termux OpenJDK 21](https://github.com/termux/termux-packages/tree/master/packages/openjdk-21) depends on Android-specific spawn and shared-memory libraries. Check GPLv2 and applicable Classpath Exception notices for the installed distribution. ART alone cannot run desktop Gradle. |
| Gradle | [Termux package](https://github.com/termux/termux-packages/tree/master/packages/gradle), Apache 2.0 with third-party notices. The app never launches an imported wrapper. |
| Kotlin | [JetBrains compiler and stdlib](https://github.com/JetBrains/kotlin), Apache 2.0. The worker resolves the pinned JVM compiler from Maven Central instead of relying on the rolling Termux Kotlin package. |
| AAPT2 and zipalign | [Android tools port](https://github.com/termux/android-build-tools) via the [Termux aapt package](https://github.com/termux/termux-packages/tree/master/packages/aapt), Apache 2.0. Requires ARM64 Bionic-compatible binaries and native dependencies including libc++, PNG and zlib. |
| D8 | [R8 from Google Maven](https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.9.35/r8-8.9.35.jar), BSD-style upstream license with third-party notices. Pocket uses Gradle's verified dependency cache. The legacy Tools download is an independent inert cache. |
| Android SDK | Supply licensed platform 35 stubs and resources under the [SDK terms](https://developer.android.com/studio/terms). No platform or build-tools archive is redistributed. |
| Signing | Android Keystore and Android's apksig library (Apache 2.0). No production signing or key export. |

The dependency [verification file](../sample-projects/pocket/gradle/verification-metadata.xml) contains hashes recorded from the resolved repositories. Review provenance and applicable license notices on updates. The app does not bundle a JDK, native Termux executable, compiler distribution or SDK. Review runtime dependency licenses before distributing generated APKs.

Android 10+ [restricts execution in writable app directories](https://developer.android.com/about/versions/10/behavior-changes-10#execute-permission). BuilderApp does not attempt to execute downloaded binaries. Termux must supply a functioning local environment. Its UID is separate from BuilderApp but the compiler can access Termux data. Use a clean profile and trusted inputs. This is not a sandbox for arbitrary builds.

## Hello

The bundled [Hello fixture](../sample-projects/hello/main.builder) uses dexlib2 and a binary XML writer without a Kotlin compiler. A cooperative 60-second timeout applies between stages. Its success gives no evidence about Pocket, Termux or arbitrary projects.
