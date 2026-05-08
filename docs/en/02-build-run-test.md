# 02 — Build, Run, Test

> See also: [01 — Overview](01-overview.md), [11 — Dependencies](11-dependencies.md).

This chapter is a recipe book for a developer who has not used Gradle (≈ a JVM-world build tool,
roughly equivalent to npm + webpack on the Node side, but for Java/Kotlin/Android) before.

## Prerequisites

- JDK 11 or higher (Gradle's `compileOptions` targets Java 11 — `app/build.gradle.kts:64-67`).
- Android SDK with platform 36 installed.
- An attached device or running emulator for the install/instrumentation scripts.
- Optional: a `keystore.properties` file at the repository root for signing release builds (see
  *Signing* below). Without it, the release build is unsigned.

The first invocation of `./gradlew` downloads the Gradle distribution declared in
`gradle/wrapper/gradle-wrapper.properties`; this is normal.

## Common Gradle commands

```bash
./gradlew assembleDebug                      # builds app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease                    # builds the release APK (signed if keystore present)
./gradlew test                               # JVM unit tests (no device needed)
./gradlew connectedAndroidTest               # instrumented tests on a real device/emulator
./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"   # single test class
./gradlew clean                              # delete app/build/
./gradlew dependencyUpdates                  # report newer versions of declared dependencies
```

## Helper scripts

| Script | What it does |
|--------|--------------|
| `scripts/build_and_install.sh` | Build the debug APK, run unit tests, install on the connected device. |
| `scripts/no_test_build_and_install.sh` | Same as above but skips the test step. |
| `scripts/release.sh` | Bumps `versionName`/`versionCode`, creates a git tag, builds a release APK. |

These are convenience wrappers; everything they do can be reproduced with the raw Gradle commands
above.

## Signing

`app/build.gradle.kts:9-47` reads four keys from `keystore.properties` at the repository root:
`storeFile`, `storePassword`, `keyAlias`, `keyPassword`. The release `signingConfig` is only
registered when **all four** are present and the file exists. If any are missing, the
`assembleRelease` task still succeeds but produces an unsigned APK. The keystore file
(`release.jks`) is checked in; the `.properties` file holds the passwords and **must not** be
distributed.

## Build types

| Build type | Suffix | Minify | Signing |
|------------|--------|--------|---------|
| `debug` | `-debug` appended to `versionName` | off | debug keystore (auto) |
| `release` | none | off (`isMinifyEnabled = false`) | release config if available |

ProGuard/R8 rules live in `app/proguard-rules.pro` but are not active in either build type.

## BuildConfig

`buildFeatures { buildConfig = true }` (`app/build.gradle.kts:68-71`) generates
`BuildConfig.VERSION_NAME` at compile time. `BackupRepository` reads it (line 46) to negotiate
payload compatibility with the remote agent — see [09 — External Integrations](09-external-integrations.md).

## Tests

Unit tests live under `app/src/test/`; instrumented tests under `app/src/androidTest/`. The
project ships with one trivial example of each (`ExampleUnitTest`, `ExampleInstrumentedTest`) —
the production code is not covered by tests and there is no CI configuration in the repository.
