# Contributing

Read the [code of conduct](CODE_OF_CONDUCT.md) and [architecture notes](docs/architecture.md). Start a focused branch from main. Use Kotlin and keep new UI text available in English and Indonesian. Preserve the offline default. Explain any network access, native library or new redistribution requirements in the pull request.

Follow the [setup guide](README.md#build-builderapp) and run the following from the repository root.

```sh
./gradlew test lintDebug assembleDebug
```

Core tests cover compatibility gates, ZIP handling, cache policy and the host compiler fixture. Inspect the fixture with Build Tools 35.0.0 using `apksigner verify --verbose`, `aapt dump badging` and `zipalign -c 4` on `core/buildengine/build/sample/hello.apk`.

## Device checklist

1. Record device, ABI, API and commit. Test large fonts, both languages, themes, rotation and the wide layout.
2. In airplane mode, import a disposable ZIP and tree. Rename, export, reopen and delete. Confirm non-Pocket builds and release signing are blocked.
3. On ARM64, change Hello text and attempt a debug build. Record real errors. Verify any output independently, install through the system prompt and check the displayed text. Repeat with a second string.
4. Test cancellation and low storage. Confirm no incomplete output is offered. Check that offline mode prevents downloads. Test explicit tool download, verification, repair and removal separately.

Report host checks separately from phone results. Avoid uploading personal data. Follow [SECURITY.md](SECURITY.md) for sensitive issues.

For Pocket, follow the [host integration checks](docs/verification.md#pocket-host-integration) and [physical device guide](docs/device-testing.md). Never relax recipe verification just to make an import pass.
