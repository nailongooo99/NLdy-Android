#!/bin/sh
# Compile the Kotlin/Java Android project with AGP + R8 Full and verify the signed APK.
set -eu
ROOT="$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)"
cd "$ROOT"
if ! command -v gradle >/dev/null 2>&1; then
    echo 'Gradle 8.9 is required. See README.md (GitHub Actions installs it automatically).' >&2
    exit 1
fi
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK" ]; then
    echo 'Set ANDROID_SDK_ROOT or ANDROID_HOME to your Android SDK path.' >&2
    exit 1
fi
VERSION="${NLDY_VERSION_NAME:-2.0.6}"
if [ -z "${NLDY_KEYSTORE:-}" ]; then
    echo 'Warning: using Android debug signing for a locally installable, optimized Release verification APK. Do NOT publish it.'
fi
gradle --no-daemon clean testReleaseUnitTest assembleRelease
mkdir -p build/distributions
APK="$(find build/outputs/apk/release -maxdepth 1 -name '*.apk' -type f | head -n 1)"
test -n "$APK"
test -s build/outputs/mapping/release/mapping.txt
cp "$APK" "build/distributions/NLdy-$VERSION.apk"
"$SDK/build-tools/35.0.0/apksigner" verify --verbose "build/distributions/NLdy-$VERSION.apk"
"$SDK/build-tools/35.0.0/zipalign" -c -v 4 "build/distributions/NLdy-$VERSION.apk"
echo "OK: build/distributions/NLdy-$VERSION.apk"
