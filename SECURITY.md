# Security

Report vulnerabilities privately using GitHub Security Advisories if enabled. Otherwise open a minimal issue requesting a private contact without disclosing exploit details. Share the affected commit, Android API and ABI, sanitized reproduction steps and impact privately. Never attach private projects, credentials, tokens or unredacted build logs.

Only the latest native development branch is under active development. The archived web prototype is unsupported. This alpha has no production security assurance.

Gradle projects may contain arbitrary executable code. BuilderApp does not start imported wrappers, evaluate scripts, load plugins or execute cached JARs. Static inspection can be incomplete. Review the full source before executing any project elsewhere. Use trusted providers. Limits cover 4,096 entries, 32 path segments and 128 MiB of extracted file data per import. They do not cap CPU time, provider latency or total storage across imports.

The compiler handles only a fixed grammar. It runs inside the app process without a separate security sandbox. Never reuse the sample key for production. Android package installation requires explicit user action and may require granting permission to install unknown apps. Revoke it when finished.
