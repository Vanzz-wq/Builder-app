![BuilderApp — Mobile-first Android builds in the cloud](assets/banner.svg)

# BuilderApp

**0.1.0 Developer Preview** · [MIT](LICENSE) · [Roadmap](ROADMAP.md)

BuilderApp aims to let developers request an Android build from a phone and download a debug APK without installing a local toolchain.

**Available today** — A responsive dashboard serves a live API health check and a labeled walkthrough of the proposed build pipeline. Refresh checks the Node.js service again.

**Planned** — Project submission, accounts, queueing, isolated Android builds and expiring downloads. This preview cannot compile an APK. Please keep source files and signing keys on your own device.

## Run locally

Use Node.js 22 or 24 with npm. No Android SDK, credentials or cloud account are needed.

```sh
git clone https://github.com/Vanzz-wq/Builder-app.git
cd Builder-app
npm ci
npm test
npm start
```

Open [the dashboard](http://localhost:3000) or run `curl http://localhost:3000/api/health`. A healthy service returns HTTP 200 with `{"status":"ok","version":"0.1.0"}`. This checks only the web process.

Set `PORT` in the environment to change the default. To use a file, copy `.env.example` to `.env` and run `node --env-file=.env server/index.js`.

### Docker

```sh
docker build -t builderapp:0.1.0 .
docker run --rm -p 127.0.0.1:3000:3000 builderapp:0.1.0
```

## Why cloud infrastructure?

A phone can submit a request over a low-bandwidth connection once repository import exists. A remote worker can keep the Android SDK close to the CPU, memory and disk needed by Gradle. A queue can limit concurrent work, and short-lived storage can let a phone reconnect after compilation.

BuilderApp is seeking open-source cloud sponsorship to prototype this infrastructure with controlled sample projects. The first experiments would measure build time, peak memory, disk usage and cleanup costs before considering public workloads.

Read the [architecture and isolation plan](docs/architecture.md), [contribution guide](CONTRIBUTING.md), [security policy](SECURITY.md) and [changelog](CHANGELOG.md).
