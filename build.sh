#!/bin/sh
# Compile the Kotlin/Java Android project with AGP + R8 Full and verify the signed APK.
set -eu
ROOT="$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)"
cd "$ROOT"
# Prefer the exact Gradle version pinned by the COUI reference.
GRADLE=./gradlew
SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [ -z "$SDK" ]; then
    echo 'Set ANDROID_SDK_ROOT or ANDROID_HOME to your Android SDK path.' >&2
    exit 1
fi
# Fail early with actionable instructions rather than an opaque AGP error.
if [ ! -f "$SDK/platforms/android-37.0/android.jar" ]; then
    echo 'Missing Android SDK Platform 37.0. Install: sdkmanager --channel=3 "platforms;android-37.0" "build-tools;37.0.0"' >&2
    exit 1
fi
for tool in aapt2 apksigner zipalign; do
    if [ ! -x "$SDK/build-tools/37.0.0/$tool" ]; then
        printf 'Missing Build Tools 37.0.0: %s. Install: sdkmanager --channel=3 "build-tools;37.0.0"\n' "$tool" >&2
        exit 1
    fi
done
VERSION="${NLDY_VERSION_NAME:-2.0.6}"
if [ -z "${NLDY_KEYSTORE:-}" ]; then
    echo 'Warning: using Android debug signing for a locally installable, optimized Release verification APK. Do NOT publish it.'
fi
sh "$GRADLE" --no-daemon clean testReleaseUnitTest assembleRelease
mkdir -p build/distributions
APK="$(find build/outputs/apk/release -maxdepth 1 -name '*.apk' -type f | head -n 1)"
test -n "$APK"
test -s build/outputs/mapping/release/mapping.txt
cp "$APK" "build/distributions/NLdy-$VERSION.apk"
"$SDK/build-tools/37.0.0/apksigner" verify --verbose "build/distributions/NLdy-$VERSION.apk"
"$SDK/build-tools/37.0.0/zipalign" -c -v 4 "build/distributions/NLdy-$VERSION.apk"
echo "OK: build/distributions/NLdy-$VERSION.apk"
