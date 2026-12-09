#!/usr/bin/env bash
set -euo pipefail

echo "=== 1. Assemble Debug APK ==="
gradle :app:assembleDebug

echo "=== 2. Run Unit, Reproducibility, Calibration, StoryGraph, VoiceAudit & Robolectric 360x640 Tests ==="
gradle :app:testDebugUnitTest

echo "=== 3. Report Debug APK Size ==="
if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
  ls -lh app/build/outputs/apk/debug/app-debug.apk
fi
