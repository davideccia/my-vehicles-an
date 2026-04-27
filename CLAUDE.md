# CLAUDE.md

## Project Overview
- **Type**: Android Kotlin app with Jetpack Compose
- **Module**: Single-module (`app/`)
- **Min SDK**: 35 | **Target SDK**: 36

## Commands
```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run tests
./gradlew test

# Run instrumented tests (requires emulator/device)
./gradlew connectedAndroidTest

# Clean build
./gradlew clean

# Dependency updates
./gradlew dependencyUpdates
```

## Key Files
- `app/build.gradle.kts` - App module config
- `gradle/libs.versions.toml` - Version catalog (dependencies)
- `gradle.properties` - JVM args (2GB heap), Kotlin code style

## Tech Stack
- Kotlin 2.2.10 with Compose compiler plugin
- Jetpack Compose BOM 2025.12.00
- Material 3 with adaptive navigation suite
- AndroidX lifecycle-runtime-ktx 2.6.1