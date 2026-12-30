# Native roadmap

The alpha supports the Hello experiment and a reviewed Kotlin Gradle project called Pocket. Only host execution has been verified.

1. **Physical ARM64 gate.** Verify Termux, the picker, offline operation, signing, cancellation and repeated installation with a changed text literal. Record exact versions and resource usage.
2. **Reliability.** Handle interrupted jobs, orphan cleanup and low memory. Test Android background limits and Gradle version changes. Add bilingual remediation for more compiler failures.
3. **Project coverage.** Evaluate reviewed resource sets, multiple Kotlin source files, Java interop and fixed Android Gradle Plugin fixtures. Preserve offline resolution and dependency review.
4. **Isolation.** Demonstrate a disposable compiler environment with constrained storage, network and process access before evaluating third-party plugins or executing arbitrary Gradle logic.
5. **Distribution.** Review runtime licenses, release-key custody and reproducibility separately before supporting production signing.

No delivery dates or universal device support are promised.
