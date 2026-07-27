# 02 — Build, Run & Test

> See also: [01 — Overview](01-overview.md) | [11 — Dependencies](11-dependencies.md)

## Prerequisites

- **Android Studio Meerkat (2024.1)** or newer, or a terminal with the Android SDK installed.
- **JDK 11** on `PATH` (or configured in Android Studio).
- An Android device or emulator running **API 35 or higher** for instrumented tests and installation.

## Gradle Commands

Gradle (≈ the JVM-world build tool that compiles, packages, and tests Android projects) is invoked via the `./gradlew` wrapper script in the repository root. You never need to install Gradle separately.

| Command | What it does |
|---------|-------------|
| `./gradlew assembleDebug` | Compile and package a debug APK |
| `./gradlew assembleRelease` | Compile and package a signed release APK (requires `keystore.properties`) |
| `./gradlew test` | Run all JVM unit tests |
| `./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"` | Run a single test class |
| `./gradlew connectedAndroidTest` | Run instrumented tests on a connected device or emulator |
| `./gradlew installDebug` | Install the debug APK on the connected device |
| `./gradlew clean` | Delete all build output |
| `./gradlew dependencyUpdates` | Check for newer versions of all dependencies |

## Makefile

The root `Makefile` wraps the common workflows. Run `make help` for the target list.

| Target | Purpose |
|--------|---------|
| `make build-install` | Run unit tests → build debug APK → run instrumented tests → install on device |
| `make quick-install` | Build debug APK → install on device (skips all tests) |
| `make release` | Interactive release: bump version, run tests, build signed APK, create git tag |
| `make debug` / `make release-apk` | `assembleDebug` / `assembleRelease` |
| `make test` / `make connected-test` | Unit tests / instrumented tests |
| `make install` / `make clean` / `make deps-updates` | Thin `./gradlew` wrappers |

### `make release`

The release target is interactive. It:

1. Warns if there are uncommitted changes and asks whether to continue.
2. Sets up `keystore.properties` if it does not exist (prompts for keystore path and passwords, and can generate a new keystore with `keytool`).
3. Asks whether to bump the version (patch / minor / major / manual / none).
4. Runs unit tests and, if a device is connected, instrumented tests. Both can be skipped with `SKIP_TESTS=1`.
5. Builds `assembleRelease` and renames the APK to `my-vehicles_<version>.apk`.
6. Creates and annotates a git tag `v<version>` (skip with `NO_TAG=1`).

## Release Signing

Release builds require a `keystore.properties` file at the repository root (not committed to version control):

```
storeFile=/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

`app/build.gradle.kts` reads this file and wires it into the `release` signing configuration. If the file is absent, release builds are unsigned.

## Build Configuration

`app/build.gradle.kts` enables `BuildConfig` (≈ a generated Kotlin object that exposes build-time constants such as `VERSION_NAME` to runtime code):

```kotlin
// app/build.gradle.kts, lines 69-72
buildFeatures {
    compose = true
    buildConfig = true
}
```

`BuildConfig` is enabled so that constants such as `VERSION_NAME` are accessible at runtime. Note: the backup agent's version negotiation uses `DB_SCHEMA_VERSION` (the Room schema integer) rather than `VERSION_NAME`. See [09 — External Integrations](09-external-integrations.md).

## Test Types

| Type | Command | Notes |
|------|---------|-------|
| Unit tests | `./gradlew test` | Run on the JVM; no Android device needed. Cover ViewModel logic and repository calculations. |
| Instrumented tests | `./gradlew connectedAndroidTest` | Run on a real device or emulator. Test Room DAOs and repositories against an in-memory database. Includes `AttachmentRepositoryTest` (file copy, single-file replacement, deletion, export) and `AttachmentViewModelTest` (add/remove/export delegation, error emission). |

## Debug vs Release

The debug build appends `-debug` to `versionName` (e.g. `1.4.0-debug`). Minification (`isMinifyEnabled`) is currently disabled for release builds. The debug APK is suitable for day-to-day development; use the release APK when distributing to users.
