#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "==> Running unit tests..."
./gradlew test

echo "==> Building debug APK..."
./gradlew assembleDebug

echo "==> Running instrumented tests on device..."
./gradlew connectedAndroidTest

echo "==> Installing on connected device..."
./gradlew installDebug

echo "==> Done."
