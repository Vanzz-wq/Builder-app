<picture>
  <source media="(prefers-reduced-motion: no-preference)" srcset="assets/banner.svg">
  <img src="assets/banner.png" width="100%" alt="BuilderApp — Android builds, phone first. 0.1.0 Developer Preview.">
</picture>

<p align="center">
  <a href="CHANGELOG.md"><img src="assets/version.svg" alt="Preview 0.1.0"></a>
  <a href="https://github.com/Vanzz-wq/Builder-app/actions/workflows/ci.yml"><img src="assets/ci.svg" alt="CI configured for Node 22 and 24"></a>
  <a href="LICENSE"><img src="assets/license.svg" alt="MIT license"></a>
</p>

<p align="center">
  <a href="#quick-start">Quick start</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#roadmap">Roadmap</a> ·
  <a href="#contributing">Contributing</a>
</p>

# BuilderApp

BuilderApp is an open-source project for developers who work from a phone. The goal is to let you select an Android project, leave the browser while a cloud worker compiles it, and return to download a debug APK.

**0.1.0 Developer Preview** includes a working dashboard and API health check. Project uploads, cloud workers and APK downloads are still planned.

## Inside the preview

<picture>
  <source media="(max-width: 600px)" srcset="assets/mobile.png">
  <img src="assets/desktop.png" width="100%" alt="Running BuilderApp dashboard with the API online and all four build stages marked Planned">
</picture>

[Mobile screenshot](assets/mobile.png) · [Desktop screenshot](assets/desktop.png)

- **Mobile dashboard** — Inspect the proposed build stages on a narrow screen without horizontal scrolling.
- **Live health check** — Select **Refresh** to query the Node.js service. A failed request or five-second timeout displays **Unavailable**.
- **Local development** — One Node.js process serves the dashboard and API. No Android SDK, cloud account or third-party runtime packages are required.

## Quick start

Use Node.js 22 or 24 with npm.

```sh
git clone https://github.com/Vanzz-wq/Builder-app.git
cd Builder-app
npm ci
npm test
npm start
```

Open [localhost:3000](http://localhost:3000). In a second terminal, check the API directly.

```sh
curl http://localhost:3000/api/health
```

A healthy web process returns HTTP 200 with `{"status":"ok","version":"0.1.0"}`. This endpoint measures only the web service.

<details>
<summary>Custom port and Docker</summary>

Set `PORT` in your environment or copy [.env.example](.env.example) to `.env` and run `node --env-file=.env server/index.js`.

To run the web preview in Docker, stop any local server using port 3000 first.

```sh
docker build -t builderapp:0.1.0 .
docker run --rm -p 127.0.0.1:3000:3000 builderapp:0.1.0
```

</details>

## Architecture

![Today the browser requests health JSON from Node.js. The planned queue will dispatch jobs to isolated SDK workers and store APKs temporarily.](assets/architecture.svg)

The [frontend](frontend/) requests health data from the [server](server/) on load and refresh. The server holds its public files in memory. There is no database or background job processing in this version.

### Planned build pipeline

<picture>
  <source media="(prefers-reduced-motion: no-preference)" srcset="assets/pipeline.svg">
  <img src="assets/pipeline.png" width="100%" alt="Planned stages in order — import a project, queue the job, compile with Gradle and download an APK">
</picture>

The proposed API would return a job ID for a specific source revision. A developer could then close the browser, reconnect and check that job without resubmitting the project.

### Cloud infrastructure requirements

| Planned resource | Why it matters |
| --- | --- |
| Android toolchain images | Pinned JDK and SDK versions keep large platform downloads off the phone and make builds reproducible. |
| Isolated compute | Gradle needs CPU, memory and scratch space. Project scripts can execute arbitrary code, so each job needs a disposable sandbox with resource limits and restricted network access. |
| Durable queue | Persist job state across disconnects, enforce quotas and recover when a worker disappears. |
| Temporary private storage | Let workers shut down before a phone reconnects. Check ownership, expire download links and delete artifacts on schedule. |

BuilderApp is seeking open-source cloud sponsorship for experiments with trusted sample projects. The first runs would measure build time, peak memory, disk use and cleanup costs to inform capacity estimates.

[Read the architecture and isolation plan](docs/architecture.md)

## Roadmap

1. **Trusted builds** — Compile the same sample on two clean workers and verify teardown.
2. **Private queue** — Add authentication, quotas, job status and recovery after worker loss.
3. **Artifact delivery** — Test owner-only access, link expiry and automatic deletion.
4. **External testing** — Review isolation, abuse controls and operating costs before accepting outside projects.

See the [development roadmap](ROADMAP.md) for milestone criteria. No release dates are committed.

## Contributing

Start with the [contribution guide](CONTRIBUTING.md) and [code of conduct](CODE_OF_CONDUCT.md). Mobile layout reports are especially useful. Include your device, browser, viewport width and steps to reproduce. Run `npm test` before submitting a change.

## Security

Keep the preview in a controlled environment. It has no authentication. Never share signing keys, tokens or private project files in an issue. Follow the [security policy](SECURITY.md) to report vulnerabilities privately.

---

<p align="center">
  <img src="assets/logo.svg" width="28" alt=""><br>
  <strong>BuilderApp</strong> · <a href="LICENSE">MIT license</a> · <a href="CHANGELOG.md">Changelog</a> · <a href="#builderapp">Back to top</a>
</p>
