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
VERSION="${NLDY_VERSION_NAME:-2.0.7}"
if [ -z "${NLDY_KEYSTORE:-}" ]; then
    echo 'Warning: using Android debug signing for a locally installable, optimized Release verification APK. Do NOT publish it.'
fi
# Both store-distributed APKs must pass their OWN real JVM test and R8 release build.
sh "$GRADLE" --no-daemon clean testFullReleaseUnitTest testCompatReleaseUnitTest assembleFullRelease assembleCompatRelease
mkdir -p build/distributions

package_variant() {
    flavor="$1"
    min_api="$2"
    destination="$3"
    # Refuse ambiguous/missing APK outputs or an absent R8 mapping.
    set -- "build/outputs/apk/$flavor/release/"*.apk
    if [ "$#" -ne 1 ] || [ ! -f "$1" ]; then
        echo "Expected exactly one signed $flavor Release APK." >&2
        return 1
    fi
    test -s "build/outputs/mapping/${flavor}Release/mapping.txt"
    cp "$1" "$destination"
    "$SDK/build-tools/37.0.0/apksigner" verify --verbose "$destination"
    "$SDK/build-tools/37.0.0/zipalign" -c -v 4 "$destination"
    # Validate the merged APK manifest, not just the declared Gradle minSdk.
    if ! badging=$("$SDK/build-tools/37.0.0/aapt2" dump badging "$destination"); then
        echo "ERROR: $flavor APK manifest inspection failed: $destination" >&2
        return 1
    fi
    # AAPT2 renamed sdkVersion to minSdkVersion. Accept both exact field names.
    if ! printf '%s\n' "$badging" | grep -Fqx -e "minSdkVersion:'$min_api'" -e "sdkVersion:'$min_api'"; then
        echo "ERROR: $flavor APK must declare minSdk $min_api: $destination" >&2
        printf '%s\n' "$badging" | grep -E '^(minSdkVersion|sdkVersion):' >&2 || true
        return 1
    fi
    if ! printf '%s\n' "$badging" | grep -Eq "^package: name='ink[.]pengfei[.]douyin'([[:space:]]|$)"; then
        echo "ERROR: $flavor APK has an unexpected application ID: $destination" >&2
        printf '%s\n' "$badging" | grep '^package:' >&2 || true
        return 1
    fi
    echo "OK: $destination (minSdk $min_api)"
}

# Keep the traditional filename for the full material release.
package_variant full 33 "build/distributions/NLdy-$VERSION.apk"
package_variant compat 23 "build/distributions/NLdy-$VERSION-compat.apk"
