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

## Helper Scripts

Three Bash scripts live in `scripts/` and wrap common workflows.

| Script | Purpose |
|--------|---------|
| `scripts/build_and_install.sh` | Run unit tests → build debug APK → run instrumented tests → install on device |
| `scripts/no_test_build_and_install.sh` | Build debug APK → install on device (skips all tests) |
| `scripts/release.sh` | Interactive release tool: bump version, run tests, build signed APK, create git tag |

### `scripts/build_and_install.sh`

```bash
// scripts/build_and_install.sh, lines 7-18
echo "==> Running unit tests..."
./gradlew test

echo "==> Building debug APK..."
./gradlew assembleDebug

echo "==> Running instrumented tests on device..."
./gradlew connectedAndroidTest

echo "==> Installing on connected device..."
./gradlew installDebug
```

### `scripts/release.sh`

The release script is interactive. It:

1. Warns if there are uncommitted changes and asks whether to continue.
2. Sets up `keystore.properties` if it does not exist (prompts for keystore path and passwords, and can generate a new keystore with `keytool`).
3. Asks whether to bump the version (patch / minor / major / manual / none).
4. Runs unit tests and, if a device is connected, instrumented tests. Both can be skipped with `--skip-tests`.
5. Builds `assembleRelease` and renames the APK to `my-vehicles_<version>.apk`.
6. Creates and annotates a git tag `v<version>` (skip with `--no-tag`).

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
