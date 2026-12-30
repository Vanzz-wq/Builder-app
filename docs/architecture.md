# Architecture

## Running today

A single Node.js process serves an explicit list of dashboard files and SVGs from memory. The browser requests `GET /api/health` on load and refresh. A failed response or five-second timeout displays Unavailable. There is no persistence, authentication, project ingestion or background execution.

- `frontend/` contains HTML, CSS and browser JavaScript.
- `server/index.js` starts the listener. `server/app.js` owns routing.
- `tests/` exercises HTTP behavior against an ephemeral local port.
- `workers/` records the proposed execution boundary.

## Proposed build lifecycle

1. **Submit** — Authenticate the requester, check repository access and pin a source revision. Return a job ID so closing a mobile browser does not cancel a build.
2. **Queue** — Persist jobs separately from the web process. Bound concurrency and per-account usage to prevent bursts from exhausting compute. Track leases so an interrupted worker can be detected. Retry infrastructure failures within a limit and report compilation errors directly.
3. **Provision** — Start a disposable sandbox with a pinned JDK, Android SDK platforms and build tools. These large, version-sensitive installations consume phone storage and bandwidth. Reusing a trusted base image across cloud hosts avoids a full installation per job.
4. **Compile** — Gradle resolves dependencies, compiles code and packages resources. Remote CPU, RAM and scratch disk keep this work off the phone. Build scripts can execute arbitrary code. Require strong isolation, restricted network access, time and resource limits, and no shared writable caches or host credentials. Destroy the workspace even on failure.
5. **Deliver** — Copy only validated outputs into private object storage. This decouples worker teardown from download time. Check ownership before issuing short-lived links. Expire objects independently of links and verify deletion to limit cost and exposure.

## Validation before public access

Start with trusted fixtures. Verify isolation across jobs, cancellation, recovery after worker loss, denial of cross-account downloads and deletion after expiry. The preview Dockerfile packages the web process only. It provides no sandbox for untrusted builds.
