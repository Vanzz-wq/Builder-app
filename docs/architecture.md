# Native architecture

BuilderApp has two distinct build paths. The Gradle wrapper builds BuilderApp on a development host. On Android, the **Hello** experiment uses a small Kotlin compiler for a fixed two-line language. No host tools are copied into the phone.

![Compose, ViewModel and Room above the sample compiler](../assets/architecture.svg)

## Boundaries

- **app** holds the Compose screens, theme, English and Indonesian labels, Storage Access Framework launchers and Android integrations. Screens share a ViewModel and collect lifecycle-aware flows. They stay in one Android module to keep the early navigation and resource model simple.
- **core/common** evaluates ABI, API, storage, RAM, variant and project policy. These are preconditions, not evidence of device compatibility.
- **core/security** validates names and counts bytes as they are written. **core/storage** manages ZIP streams and scans scripts for literal metadata. Files live below generated IDs in private storage. Room tracks project names, timestamps and sample attempts. Preferences use DataStore.
- **core/toolchain** manages one pinned, inert R8 cache entry. **core/buildengine** produces the experimental APK. AndroidKeyStore signing credentials are acquired only by the Android integration. The JVM test generates its own disposable PKCS12 fixture.

## Sample path

The bundled [source](../sample-projects/hello/main.builder) declares an activity name and a text literal. The compiler emits constructor and onCreate instructions with dexlib2, serializes binary XML, compresses both entries, signs with apksig and checks the v2 signature before moving the result into private storage. The sample contains no native libraries or uncompressed entries. Host CI checks alignment with zipalign. There is no general resource compiler or Kotlin source parser.

A single foreground job runs on an IO dispatcher. Cancellation and the 60-second timeout are cooperative at stage boundaries. A Keystore or library call may finish first. Memory and disk gates are admission checks, not hard quotas. Process death may interrupt imports or leave private temporary files. There is no durable background scheduler.

## Android toolchain investigation

| Component | Evidence and decision |
| --- | --- |
| OpenJDK | The [Termux port](https://github.com/termux/termux-packages/tree/master/packages/openjdk-17) depends on Android-specific spawn and shared-memory libraries and a particular prefix. ART is not the desktop JVM. No embedded JDK. |
| Gradle and Kotlin | [Gradle](https://github.com/termux/termux-packages/tree/master/packages/gradle) and [Kotlin](https://github.com/termux/termux-packages/tree/master/packages/kotlin) packages rely on a JVM. Native services, subprocesses, memory and daemon lifetimes require separate testing. No daemon or wrapper is started. |
| SDK platforms | android.jar supplies compile stubs, not a runtime. Any future provisioner must present the applicable [SDK terms](https://developer.android.com/studio/terms), record acceptance and respect redistribution restrictions. No SDK archive is bundled. |
| AAPT2 and alignment | [Android build tools port](https://github.com/termux/android-build-tools) and [package recipe](https://github.com/termux/termux-packages/tree/master/packages/aapt) are candidates. ARM64 Bionic linkage and dependencies including libc++, PNG, expat and zlib must be audited. Desktop glibc binaries cannot be assumed to run. |
| D8 / R8 | [Google Maven](https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.9.35/r8-8.9.35.jar) provides JVM bytecode. The optional 18,012,736-byte cache uses a SHA-256 pinned from the upstream artifact, not an independent signature. A new pin requires code review. Reinstall repairs the same version. Never dynamically load this JAR. |
| Signing | apksig and AndroidKeyStore require device verification, including non-exportable RSA keys and provider support. No release keys, import or release signing. |

Android 10+ [restricts execution from writable app directories](https://developer.android.com/about/versions/10/behavior-changes-10#execute-permission). A future native backend would need reviewed APK-packaged ARM64 libraries and an isolated process with explicit file descriptors, no project-wide credentials, bounded output, timeouts and termination on cancellation. A separate process under the same UID alone would not isolate secrets. Until verified, all imported scripts are blocked, including offline. Never bypass platform restrictions or request root.
