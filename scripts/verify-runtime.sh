#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(git rev-parse --show-toplevel 2>/dev/null || pwd)"
cd "$REPO_ROOT"

MODE="${1:---all}"
BASE_REF="${2:-origin/main}"
APP_ID="com.brink.podcast"
MAIN_ACTIVITY="${APP_ID}/.MainActivity"
OUT_DIR="app/build/verification"

run_static() {
    echo "==> [1/3] Running guardrails, Detekt, Android Lint, and Debug Assemble"
    bash scripts/check-ui-guardrails.sh "$BASE_REF"
    ./gradlew :app:detektDebug :app:lintDebug :app:assembleDebug --no-daemon
}

run_unit() {
    echo "==> [2/3] Running JVM unit tests"
    ./gradlew :app:testDebugUnitTest --no-daemon
}

run_snapshots() {
    echo "==> [3/3] Running Roborazzi visual snapshot verification"
    ./gradlew :app:verifyRoborazziDebug --no-daemon
}

run_device() {
    echo "==> Running adb runtime + gfxinfo verification"
    if ! command -v adb >/dev/null 2>&1; then
        echo "ERROR: adb not found on PATH." >&2
        exit 1
    fi
    if ! adb get-state >/dev/null 2>&1; then
        echo "ERROR: No connected Android device or emulator." >&2
        exit 1
    fi
    mkdir -p "$OUT_DIR"
    ./gradlew :app:installDebug --no-daemon
    adb shell dumpsys gfxinfo "$APP_ID" reset >/dev/null
    adb shell am start -W -n "$MAIN_ACTIVITY"
    sleep 3
    adb shell dumpsys gfxinfo "$APP_ID" framestats > "${OUT_DIR}/gfxinfo-framestats.txt"
    adb exec-out screencap -p > "${OUT_DIR}/launch-screen.png"
    echo "==> Saved runtime artifacts to ${OUT_DIR}/"
}

case "$MODE" in
    --static)
        run_static
        ;;
    --unit)
        run_unit
        ;;
    --snapshots)
        run_snapshots
        ;;
    --device)
        run_device
        ;;
    --all)
        run_static
        run_unit
        run_snapshots
        ;;
    *)
        echo "Usage: bash scripts/verify-runtime.sh [--all|--static|--unit|--snapshots|--device] [base-ref]" >&2
        exit 2
        ;;
esac
