# Security

Report vulnerabilities privately using GitHub Security Advisories if enabled. Otherwise open a minimal issue requesting a private contact without disclosing exploit details. Share the affected commit, Android API and ABI, sanitized reproduction steps and impact privately. Never attach private projects, credentials, tokens or unredacted build logs.

Only the latest native development branch is under active development. The archived web prototype is unsupported. This alpha has no production security assurance.

Gradle projects may contain arbitrary executable code. BuilderApp does not start imported wrappers, evaluate scripts, load plugins or execute cached JARs. Static inspection can be incomplete. Review the full source before executing any project elsewhere. Use trusted providers. Limits cover 4,096 entries, 32 path segments and 128 MiB of extracted file data per import. They do not cap CPU time, provider latency or total storage across imports.

The built-in Hello compiler handles only a fixed grammar. It runs inside the app process without a separate security sandbox. Never reuse the sample key for production. Android package installation requires explicit user action and may require granting permission to install unknown apps. Revoke it when finished.


Pocket forwards one Kotlin source file to a local Termux worker only after confirmation. The worker uses its own copy of the reviewed project, an offline Gradle invocation and a bounded output channel. No security sandbox protects other Termux files from a compromised compiler. Do not grant Termux access to sensitive data. Do not install generated code you have not reviewed. APK verification confirms integrity and signer identity, not safety. The worker is trusted, and a digest alone does not prove that it compiled the intended source.
