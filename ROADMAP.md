# Native roadmap

The alpha includes the project library, local settings and an experimental Hello compiler. Only the host path has been exercised. No delivery dates are committed.

1. **Device validation.** Test API 26 and recent ARM64 devices. Verify signing provider compatibility, installation and repeat builds, non-English UI, cancellation, low storage and process death. Capture real screenshots.
2. **Toolchain research.** Evaluate a redistributable Bionic AAPT2, SDK license flow and JVM or compiler alternatives. Track provenance, native dependencies, disk cost, offline operation and component upgrades.
3. **Containment.** Prototype a disposable isolated service, scoped input descriptors, bounded output and termination. Demonstrate that builds cannot access the network, keys or neighboring projects.
4. **Trusted Gradle fixture.** Only after containment, evaluate dependency caching, offline rebuilds and deterministic debug APK generation. Measure memory, heat, elapsed time and battery use.
5. **Wider project support.** Review variant detection, malicious archives, plugin policy, signing UX and recovery before opening imported builds. Production signing needs a separate key-management review.
