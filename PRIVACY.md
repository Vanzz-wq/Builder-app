# Privacy in the native alpha

BuilderApp has no accounts, analytics, tracking, ads, cloud compiler, remote storage or update polling. Its own build path has no network fallback.

**Local data.** ZIP and folder imports copy files into private internal storage. Room holds project labels, IDs, timestamps and sample history including stage logs and errors. DataStore holds settings. APKs stay under the private artifacts directory. The sample uses an Android Keystore key. Hardware backing varies. The app excludes its data from Android backup and requests transfer exclusions. No separate database encryption is provided. OEM transfer behavior, compromised devices and screenshots are outside its control.

**Network.** Offline mode defaults to on. Enabling network access alone starts no request. The Tools download action retrieves a fixed R8 JAR from Google Maven over HTTPS. The server can see connection metadata such as IP address. No project identifiers, files or logs are included. The downloader checks the pinned size and SHA-256. The sample never requires the JAR. Building BuilderApp with Gradle on a development machine is separate and may download uncached dependencies.

**Sharing.** The system picker requests local-only providers. Provider behavior can vary. Pick a local destination and check its sync settings. ZIP exports include all imported files, potentially credentials. Explicit export, share or installation gives a copy or temporary read access to the chosen provider, app or system installer. Recipients may transmit their copy independently.

**Removal.** Delete project copies in Projects, individual APKs and logs in History, and the optional cache in Tools. Clearing app data or uninstalling removes private data and can invalidate the signing key. Originals, exports and separately installed apps are unaffected.
